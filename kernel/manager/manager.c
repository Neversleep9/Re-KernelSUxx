/*
 * Crowned manager appids.
 *
 * More than one manager app can be installed at the same time (for
 * example the official package next to one of the extra manager
 * packages), and each of them has to pass the permission checks, get
 * the driver fd on setresuid and stay exempt from module umount. The
 * old single appid slot crowned whichever manager the scan found
 * first and left the others locked out.
 *
 * The set lives on an RCU list. Readers (is_manager() and friends)
 * walk it under rcu_read_lock() without taking any lock, so the
 * setresuid hook and the supercall checks stay cheap. Writers are
 * serialized by a spinlock and, like the old single-slot setter, run
 * under ksu_uid_policy_mutex so a policy snapshot never observes a
 * manager change without the generation bump that announces it.
 * Removed nodes are freed with kfree_rcu() once no reader can still
 * be walking past them.
 */

struct ksu_manager_node {
	uid_t appid;
	u8 signature_index;
	struct list_head list;
	struct rcu_head rcu;
};

static LIST_HEAD(ksu_manager_list);
static DEFINE_SPINLOCK(ksu_manager_list_lock);

static bool ksu_manager_appid_sane(uid_t appid)
{
	/* KSU_INVALID_APPID is -1, which is out of range as a uid_t. */
	return appid < KSU_PER_USER_RANGE;
}

bool ksu_is_manager_appid(uid_t appid)
{
	struct ksu_manager_node *pos;
	bool found = false;

	if (!ksu_manager_appid_sane(appid))
		return false;

	rcu_read_lock();
	list_for_each_entry_rcu(pos, &ksu_manager_list, list) {
		if (pos->appid == appid) {
			found = true;
			break;
		}
	}
	rcu_read_unlock();

	return found;
}

bool ksu_has_manager(void)
{
	bool empty;

	rcu_read_lock();
	empty = list_empty_careful(&ksu_manager_list);
	rcu_read_unlock();

	return !empty;
}

int ksu_manager_count(void)
{
	struct ksu_manager_node *pos;
	int count = 0;

	rcu_read_lock();
	list_for_each_entry_rcu(pos, &ksu_manager_list, list)
		count++;
	rcu_read_unlock();

	return count;
}

uid_t ksu_get_manager_appid(void)
{
	struct ksu_manager_node *pos;
	uid_t appid = KSU_INVALID_APPID;

	rcu_read_lock();
	list_for_each_entry_rcu(pos, &ksu_manager_list, list) {
		appid = pos->appid;
		break;
	}
	rcu_read_unlock();

	return appid;
}

int ksu_get_manager_appids(uid_t *out, int max)
{
	struct ksu_manager_node *pos;
	int count = 0;

	if (!out || max <= 0)
		return 0;

	rcu_read_lock();
	list_for_each_entry_rcu(pos, &ksu_manager_list, list) {
		if (count >= max)
			break;
		out[count++] = pos->appid;
	}
	rcu_read_unlock();

	return count;
}

int ksu_get_manager_signature_index(uid_t appid)
{
	struct ksu_manager_node *pos;
	int index = -ENODATA;

	if (!ksu_manager_appid_sane(appid))
		return -ENODATA;

	rcu_read_lock();
	list_for_each_entry_rcu(pos, &ksu_manager_list, list) {
		if (pos->appid == appid) {
			/* Copy it out before dropping the RCU lock: the
			 * node can be unregistered and freed right after. */
			index = READ_ONCE(pos->signature_index);
			break;
		}
	}
	rcu_read_unlock();

	return index;
}

/* Caller holds ksu_uid_policy_mutex; wake policy readers afterwards. */
static void ksu_manager_set_changed(void)
{
	ksu_uid_policy_changed();
	mutex_unlock(&ksu_uid_policy_mutex);
	ksu_uid_policy_notify();
}

bool ksu_register_manager(uid_t appid, u8 signature_index)
{
	struct ksu_manager_node *pos, *node;
	int count = 0;
	bool changed = false;

	if (!ksu_manager_appid_sane(appid))
		return false;
	if (ksu_is_manager_appid(appid))
		return false;

	/* GFP_ATOMIC keeps the allocation out of the policy mutex; the
	 * mutex itself means callers still have to be sleepable. */
	node = kzalloc(sizeof(*node), GFP_ATOMIC);
	if (!node) {
		pr_err("manager: cannot allocate node for appid %d\n", appid);
		return false;
	}
	node->appid = appid;
	node->signature_index = signature_index;

	mutex_lock(&ksu_uid_policy_mutex);
	spin_lock(&ksu_manager_list_lock);
	list_for_each_entry(pos, &ksu_manager_list, list) {
		if (pos->appid == appid) {
			/* Another scan crowned it first. Refresh the
			 * recorded certificate in case the app was
			 * replaced by a differently signed build; the
			 * manager set itself did not change. */
			WRITE_ONCE(pos->signature_index, signature_index);
			goto out_unlock;
		}
		count++;
	}
	if (count >= KSU_MAX_MANAGERS) {
		pr_warn("manager: refusing appid %d, already %d managers\n",
			appid, count);
		goto out_unlock;
	}
	list_add_tail_rcu(&node->list, &ksu_manager_list);
	node = NULL;
	changed = true;

out_unlock:
	spin_unlock(&ksu_manager_list_lock);
	if (changed)
		ksu_manager_set_changed();
	else
		mutex_unlock(&ksu_uid_policy_mutex);
	kfree(node);
	return changed;
}

bool ksu_unregister_manager(uid_t appid)
{
	struct ksu_manager_node *pos, *tmp;
	bool changed = false;

	if (!ksu_manager_appid_sane(appid))
		return false;

	mutex_lock(&ksu_uid_policy_mutex);
	spin_lock(&ksu_manager_list_lock);
	list_for_each_entry_safe(pos, tmp, &ksu_manager_list, list) {
		if (pos->appid == appid) {
			list_del_rcu(&pos->list);
			kfree_rcu(pos, rcu);
			changed = true;
			break;
		}
	}
	spin_unlock(&ksu_manager_list_lock);

	if (changed)
		ksu_manager_set_changed();
	else
		mutex_unlock(&ksu_uid_policy_mutex);
	return changed;
}

void ksu_unregister_all_managers(void)
{
	struct ksu_manager_node *pos, *tmp;
	bool changed = false;

	mutex_lock(&ksu_uid_policy_mutex);
	spin_lock(&ksu_manager_list_lock);
	list_for_each_entry_safe(pos, tmp, &ksu_manager_list, list) {
		list_del_rcu(&pos->list);
		kfree_rcu(pos, rcu);
		changed = true;
	}
	spin_unlock(&ksu_manager_list_lock);

	if (changed)
		ksu_manager_set_changed();
	else
		mutex_unlock(&ksu_uid_policy_mutex);
}

void ksu_set_manager_appid(uid_t appid)
{
	struct ksu_manager_node *pos, *tmp, *node = NULL;

	if (appid == (uid_t)KSU_INVALID_APPID) {
		ksu_unregister_all_managers();
		return;
	}
	if (!ksu_manager_appid_sane(appid))
		return;
	if (ksu_manager_count() == 1 && ksu_is_manager_appid(appid))
		return;

	node = kzalloc(sizeof(*node), GFP_ATOMIC);
	if (!node) {
		pr_err("manager: cannot allocate node for appid %d\n", appid);
		return;
	}
	node->appid = appid;
	node->signature_index = KSU_MANAGER_SIG_UNKNOWN;

	mutex_lock(&ksu_uid_policy_mutex);
	spin_lock(&ksu_manager_list_lock);
	/* Re-check under the lock: the set may have settled meanwhile. */
	if (!list_empty(&ksu_manager_list) &&
	    list_is_singular(&ksu_manager_list) &&
	    list_first_entry(&ksu_manager_list, struct ksu_manager_node,
			     list)->appid == appid) {
		spin_unlock(&ksu_manager_list_lock);
		mutex_unlock(&ksu_uid_policy_mutex);
		kfree(node);
		return;
	}
	list_for_each_entry_safe(pos, tmp, &ksu_manager_list, list) {
		list_del_rcu(&pos->list);
		kfree_rcu(pos, rcu);
	}
	list_add_tail_rcu(&node->list, &ksu_manager_list);
	spin_unlock(&ksu_manager_list_lock);

	ksu_manager_set_changed();
}
