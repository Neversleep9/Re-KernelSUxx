#include <linux/jiffies.h>
#include <linux/workqueue.h>

static DEFINE_MUTEX(throne_tracker_mutex);

#define DATA_PATH_LEN 384 // 384 is enough for /data/app/<package>/base.apk

// extendable manager support
#define extra_manager_apk(tgt, name) ({			\
	static_assert(__builtin_constant_p(name));	\
	static_assert(DATA_PATH_LEN > sizeof(name));	\
	!strncmp(tgt, name, sizeof(name));		\
})
#define is_kowsu_apk(tgt) extra_manager_apk(tgt, "com.kowx712.supermanager")
#define is_midorisu_apk(tgt) extra_manager_apk(tgt, "com.midori.supermanager")
#define test_extra_pkgs(tgt) (is_kowsu_apk(tgt) || is_midorisu_apk(tgt))

#define SYSTEM_PACKAGES_LIST_PATH "/data/system/packages.list"

struct uid_data {
	struct list_head list;
	u32 uid;
	char package[KSU_MAX_PACKAGE_NAME];
};

static bool is_manager_package(const char *pkg)
{
	return test_extra_pkgs(pkg) ||
	       strncmp(pkg, KSU_PACKAGE_NAME, sizeof(KSU_PACKAGE_NAME)) == 0;
}

/*
 * Crown the manager that owns this base.apk, if it is not crowned
 * already. The package comes from the apk directory name and the uid
 * from packages.list, so with several managers installed each one is
 * crowned under its own appid instead of whichever package the old
 * single-slot code happened to find first. Crowning still requires
 * the apk to verify against a known manager certificate.
 */
static void crown_manager(const char *apk, struct list_head *uid_data)
{
	char dirpath[DATA_PATH_LEN];
	char pkg[KSU_MAX_PACKAGE_NAME];
	struct uid_data *np;
	char *slash;
	u8 signature_index = KSU_MANAGER_SIG_UNKNOWN;

	strscpy(dirpath, apk, DATA_PATH_LEN);
	slash = strrchr(dirpath, '/');
	if (!slash)
		return;
	*slash = '\0';

	if (get_pkg_from_apk_dir_path(pkg, dirpath) < 0 ||
	    !is_manager_package(pkg))
		return;

	list_for_each_entry(np, uid_data, list) {
		if (strncmp(np->package, pkg, KSU_MAX_PACKAGE_NAME) != 0)
			continue;

		if (ksu_is_manager_appid(np->uid % PER_USER_RANGE))
			return;

		if (!is_manager_apk((char *)apk, &signature_index)) {
			pr_info("manager apk %s failed signature check\n", apk);
			ksu_dbg_log("scan: apk %s is_manager=0", apk);
			return;
		}

		pr_info("Crowning manager: %s uid=%d signature=%d\n", pkg,
			np->uid, signature_index);
		ksu_dbg_log("crown %s uid=%d sig=%d", pkg, np->uid,
			    signature_index);
		ksu_register_manager(np->uid % PER_USER_RANGE,
				     signature_index);
		return;
	}

	pr_info("manager package %s not in packages.list, skip crowning\n",
		pkg);
}

struct data_path {
	char dirpath[DATA_PATH_LEN];
	int depth;
	struct list_head list;
};

struct my_dir_context {
	struct dir_context ctx;
	struct list_head *data_path_list;
	char *parent_dir;
	void *private_data;
	int depth;
};
// https://docs.kernel.org/filesystems/porting.html
// filldir_t (readdir callbacks) calling conventions have changed. Instead of returning 0 or -E... it returns bool now. false means "no more" (as -E... used to) and true - "keep going" (as 0 in old calling conventions). Rationale: callers never looked at specific -E... values anyway. -> iterate_shared() instances require no changes at all, all filldir_t ones in the tree converted.
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 1, 0)
#define FILLDIR_RETURN_TYPE bool
#define FILLDIR_ACTOR_CONTINUE true
#define FILLDIR_ACTOR_STOP false
#else
#define FILLDIR_RETURN_TYPE int
#define FILLDIR_ACTOR_CONTINUE 0
#define FILLDIR_ACTOR_STOP -EINVAL
#endif

static bool maybe_manager_apk_dir(const char *path)
{
	_Static_assert(sizeof(KSU_PACKAGE_NAME) < KSU_MAX_PACKAGE_NAME, "KSU_PACKAGE_NAME too long!");
	char pkg[KSU_MAX_PACKAGE_NAME];
	if (get_pkg_from_apk_dir_path(pkg, path) < 0) {
		pr_err("Failed to get package name from apk dir path: %s\n", path);
		ksu_dbg_log("crown: pkg derive failed for %s", path);
		return false;
	}

	return is_manager_package(pkg);
}

#if LINUX_VERSION_CODE >= KERNEL_VERSION(3,19,0)
#define MY_ACTOR_CTX_ARG struct dir_context *ctx
#else
#define MY_ACTOR_CTX_ARG void *ctx_void
#endif

static FILLDIR_RETURN_TYPE my_actor(MY_ACTOR_CTX_ARG, const char *name, int namelen, loff_t off, u64 ino,
									unsigned int d_type)
{
#if LINUX_VERSION_CODE < KERNEL_VERSION(3,19,0)
	struct dir_context *ctx = (struct dir_context *)ctx_void;
#endif
	struct my_dir_context *my_ctx = container_of(ctx, struct my_dir_context, ctx);

	// we put the apk path we collected here
	char *candidate_path = (char *)my_ctx->private_data;

	char dirpath[DATA_PATH_LEN];

	if (!strncmp(name, "..", namelen) || !strncmp(name, ".", namelen))
		return FILLDIR_ACTOR_CONTINUE; // Skip "." and ".."

	if (d_type == DT_DIR && namelen >= 8 && !strncmp(name, "vmdl", 4) && !strncmp(name + namelen - 4, ".tmp", 4)) {
		pr_info("Skipping directory: %.*s\n", namelen, name);
		return FILLDIR_ACTOR_CONTINUE; // Skip staging package
	}

	if (snprintf(dirpath, DATA_PATH_LEN, "%s/%.*s", my_ctx->parent_dir, namelen, name) >= DATA_PATH_LEN) {
		pr_err("Path too long: %s/%.*s\n", my_ctx->parent_dir, namelen, name);
		return FILLDIR_ACTOR_CONTINUE;
	}

	if (d_type == DT_DIR && my_ctx->depth > 0) {
		struct data_path *data = kzalloc(sizeof(struct data_path), GFP_KERNEL);

		if (!data) {
			pr_err("Failed to allocate memory for %s\n", dirpath);
			return FILLDIR_ACTOR_CONTINUE;
		}

		strscpy(data->dirpath, dirpath, DATA_PATH_LEN);
		data->depth = my_ctx->depth - 1;
		list_add_tail(&data->list, my_ctx->data_path_list);

		return FILLDIR_ACTOR_CONTINUE;
	}

	// now put this on candidate_path
	if (d_type == DT_REG && namelen == 8 && !memcmp(name, "base.apk", 8)) {
		if (maybe_manager_apk_dir(my_ctx->parent_dir))
			snprintf(candidate_path, DATA_PATH_LEN, "%s/%.*s", my_ctx->parent_dir, namelen, name);
		// As soon as we met the base.apk, we can stop
		return FILLDIR_ACTOR_STOP;
	}

	return FILLDIR_ACTOR_CONTINUE;
}

// compat: https://elixir.bootlin.com/linux/v3.9/source/include/linux/fs.h#L771
#if LINUX_VERSION_CODE >= KERNEL_VERSION(3,9,0)
#define ksu_get_magic(x) ((x)->f_inode->i_sb->s_magic)
#else
#define ksu_get_magic(x) ((x)->f_path.dentry->d_inode->i_sb->s_magic)
#endif

/*
 * Walk /data/app looking for manager base.apks. Every known manager
 * package found is crowned, so the walk no longer stops at the first
 * candidate: with several managers installed, stopping early would
 * leave the rest uncrowned. Signature checks only run for candidate
 * directories whose package is a known manager package and whose
 * appid is not crowned yet, so the extra work over the old scan is
 * the directory walk itself.
 */
static noinline void search_manager(const char *path, int depth, struct list_head *uid_data)
{
	struct list_head data_path_list;
	INIT_LIST_HEAD(&data_path_list);
	unsigned long data_app_magic = 0;

	char *memory __offstack(sizeof(struct data_path) + DATA_PATH_LEN);

	// First depth
	struct data_path *data = (struct data_path *)memory;
	strscpy(data->dirpath, path, DATA_PATH_LEN);
	data->depth = depth;
	list_add_tail(&data->list, &data_path_list);

	// we put the apk path we collected here
	char *candidate_path = memory + sizeof(struct data_path);
	candidate_path[0] = 0;

	while (!list_empty(&data_path_list)) {
		struct data_path *pos = list_first_entry(&data_path_list,
							 struct data_path, list);
		struct my_dir_context ctx = { .ctx.actor = my_actor,
					      .data_path_list = &data_path_list,
					      .parent_dir = pos->dirpath,
					      .private_data = candidate_path,
					      .depth = pos->depth };
		struct file *file;

		list_del(&pos->list);
		candidate_path[0] = 0;

		file = ksu_filp_open_nonotify(pos->dirpath, O_RDONLY | O_NOFOLLOW | O_NOATIME | O_DIRECTORY);
		if (IS_ERR(file)) {
			pr_err("Failed to open directory: %s, err: %ld\n", pos->dirpath, PTR_ERR(file));
			ksu_dbg_log("scan: open dir %s failed: %ld",
				    pos->dirpath, PTR_ERR(file));
			goto next;
		}

		// grab magic on first folder, which is /data/app
		if (!data_app_magic) {
			if (ksu_get_magic(file)) {
				data_app_magic = ksu_get_magic(file);
				pr_info("%s: dir: %s got magic! 0x%lx\n", __func__, pos->dirpath, data_app_magic);
			} else {
				filp_close(file, NULL);
				goto next;
			}
		}

		if (ksu_get_magic(file) != data_app_magic) {
			pr_info("%s: skip: %s magic: 0x%lx expected: 0x%lx\n", __func__, pos->dirpath, ksu_get_magic(file), data_app_magic);
			filp_close(file, NULL);
			goto next;
		}

		iterate_dir(file, &ctx.ctx);
		filp_close(file, NULL);

		if (candidate_path[0])
			crown_manager(candidate_path, uid_data);

	next:
		if (pos != data)
			kfree(pos);
	}
}

static bool is_uid_exist(uid_t uid, char *package, void *data)
{
	struct list_head *list = (struct list_head *)data;
	struct uid_data *np;

	bool exist = false;
	list_for_each_entry (np, list, list) {
		if (np->uid == uid % PER_USER_RANGE && strncmp(np->package, package, KSU_MAX_PACKAGE_NAME) == 0) {
			exist = true;
			break;
		}
	}
	return exist;
}

static int read_package_uid(struct file *fp, loff_t line_start, loff_t line_end, struct list_head *uid_list)
{
	/* Keep the complete package and u32 UID, but ignore optional trailing fields. */
	char buf[KSU_MAX_PACKAGE_NAME + 12];
	size_t len = min_t(loff_t, line_end - line_start, sizeof(buf) - 1);
	ssize_t count = kernel_read(fp, buf, len, &line_start);
	struct uid_data *data;
	char *tmp, *package, *uid;
	u32 res;

	if (count < 0)
		return count;
	if ((size_t)count != len || !len || memchr(buf, '\0', len))
		return -EINVAL;
	buf[len] = '\0';

	tmp = buf;
	package = strsep(&tmp, " \t\r");
	while (tmp && (*tmp == ' ' || *tmp == '\t'))
		tmp++;
	uid = strsep(&tmp, " \t\r");
	/* A truncated prefix must contain the delimiter after the complete UID. */
	if (!package || !*package || strlen(package) >= KSU_MAX_PACKAGE_NAME || !uid || !*uid ||
		(!tmp && line_start < line_end) || kstrtou32(uid, 10, &res))
		return -EINVAL;

	data = kzalloc(sizeof(*data), GFP_KERNEL);
	if (!data)
		return -ENOMEM;
	data->uid = res;
	strscpy(data->package, package, sizeof(data->package));
	list_add_tail(&data->list, uid_list);
	return 0;
}

static void throne_tracker_fn(bool prune_only)
{
	struct file *fp = filp_open(SYSTEM_PACKAGES_LIST_PATH, O_RDONLY, 0);
	if (IS_ERR(fp)) {
		pr_err("%s: open " SYSTEM_PACKAGES_LIST_PATH " failed: %ld\n", __func__, PTR_ERR(fp));
		ksu_dbg_log("scan: open packages.list failed: %ld", PTR_ERR(fp));
		return;
	}

	struct list_head uid_list;
	INIT_LIST_HEAD(&uid_list);

	char chr = 0;
	loff_t pos = 0;
	loff_t line_start = 0;
	bool parse_ok = true;
	for (;;) {
		ssize_t count = kernel_read(fp, &chr, sizeof(chr), &pos);
		if (count < 0) {
			parse_ok = false;
			break; // read error: the list is incomplete
		}
		if (count == 0 && pos == line_start)
			break; // normal EOF
		if (count > 0 && chr != '\n')
			continue;

		/* Do not read into the next record, including for two-field shared UIDs. */
		int rc = read_package_uid(fp, line_start, count > 0 ? pos - 1 : pos, &uid_list);
		if (rc) {
			pr_err("update_uid: invalid package record at offset %lld: %d\n", (long long)line_start, rc);
			parse_ok = false;
			break;
		}
		line_start = pos;
		if (count == 0)
			break; // the final record need not end with a newline
	}
	filp_close(fp, 0);

	/*
	 * A truncated parse (allocation or format error) yields an incomplete uid
	 * list. Acting on it could revoke the fixed manager by mistake and prune
	 * allowlist entries for apps that simply were not parsed yet, so bail out
	 * and leave the previous state untouched.
	 */
	if (!parse_ok) {
		pr_warn("%s: incomplete packages list, skipping manager check and prune\n", __func__);
		goto out;
	}

	// now update uid list
	struct uid_data *np;
	struct uid_data *n;

	if (prune_only)
		goto prune;

	/*
	 * Reconcile the crowned set with the manager packages that are
	 * actually installed. A crowned appid whose package is gone (or
	 * whose uid changed, which looks the same from here) is dropped,
	 * and any installed manager package that is not crowned yet
	 * needs a /data/app scan to verify and crown it. Managers that
	 * stay installed keep their crown without a rescan, exactly like
	 * the old single-slot uid-unchanged fast path.
	 */
	uid_t present[KSU_MAX_MANAGERS];
	uid_t crowned[KSU_MAX_MANAGERS];
	int present_count = 0;
	int crowned_count;
	bool need_rescan = false;
	int i, j;

	list_for_each_entry(np, &uid_list, list) {
		if (!is_manager_package(np->package))
			continue;
		if (present_count < KSU_MAX_MANAGERS)
			present[present_count++] = np->uid % PER_USER_RANGE;
		if (!ksu_is_manager_appid(np->uid % PER_USER_RANGE))
			need_rescan = true;
	}

	if (!present_count) {
		if (ksu_dbg_scan_verbose())
			ksu_dbg_log("scan: manager not in packages.list (appid=%d)",
				    ksu_get_manager_appid());
		if (ksu_has_manager()) {
			pr_info("manager is uninstalled, invalidate it!\n");
			ksu_unregister_all_managers();
		}
		goto prune;
	}

	crowned_count = ksu_get_manager_appids(crowned, KSU_MAX_MANAGERS);
	for (i = 0; i < crowned_count; i++) {
		for (j = 0; j < present_count; j++) {
			if (crowned[i] == present[j])
				break;
		}
		if (j == present_count) {
			pr_info("manager appid %d no longer installed, invalidate it!\n",
				crowned[i]);
			ksu_unregister_manager(crowned[i]);
		}
	}

	if (!need_rescan) {
		pr_info("manager uid unchanged, skip search!\n");
		goto prune;
	}

	pr_info("Searching manager " KSU_PACKAGE_NAME "...\n");
	search_manager("/data/app", 2, &uid_list);
	pr_info("Search manager finished\n");
	if (ksu_dbg_scan_verbose())
		ksu_dbg_log("scan: search done, appid=%d managers=%d",
			    ksu_get_manager_appid(), ksu_manager_count());

prune:
	// then prune the allowlist
	ksu_prune_allowlist(is_uid_exist, &uid_list);
out:
	// free uid_list
	list_for_each_entry_safe (np, n, &uid_list, list) {
		list_del(&np->list);
		kfree(np);
	}	
}

/*
 * Every scan runs on one dedicated unbound workqueue. Callers only set a
 * pending flag and queue the shared work item, so hooks never do VFS work
 * and never spawn a kthread per rescan. A full scan always wins over a
 * prune-only request: throne_tracker_fn() prunes after a full scan too.
 * Requests that arrive while a scan is running stay pending and are
 * picked up by the next pass of the work function, so the last
 * packages.list write is never lost.
 */
static void ksu_throne_scan_work_fn(struct work_struct *work);
static DECLARE_WORK(ksu_throne_scan_work, ksu_throne_scan_work_fn);
static struct workqueue_struct *ksu_throne_wq;
static DEFINE_SPINLOCK(ksu_throne_scan_lock);
static bool ksu_throne_pending_full;
static bool ksu_throne_pending_prune;
static unsigned long ksu_throne_scan_last;
static bool ksu_throne_scan_last_valid;
static unsigned int ksu_throne_scan_attempts;

static void ksu_throne_queue(bool prune_only)
{
	unsigned long flags;

	spin_lock_irqsave(&ksu_throne_scan_lock, flags);
	if (prune_only)
		ksu_throne_pending_prune = true;
	else
		ksu_throne_pending_full = true;
	spin_unlock_irqrestore(&ksu_throne_scan_lock, flags);

	queue_work(ksu_throne_wq ?: system_unbound_wq, &ksu_throne_scan_work);
}

/*
 * Wait for the packages.list rename to settle, but only for a bounded
 * time. The old kthread waited forever, holding the tracker mutex, so a
 * stuck .tmp file or a not-yet-decrypted /data blocked every later scan.
 * On timeout the scan runs anyway: it either reads the previous list or
 * fails to open it, and the next trigger retries.
 */
#define KSU_THRONE_STABLE_TRIES 100

static void ksu_throne_wait_stable(void)
{
	int i;

	for (i = 0; i < KSU_THRONE_STABLE_TRIES; i++) {
		if (!is_file_existing("/data/system/packages.list.tmp") &&
		    is_file_stable(SYSTEM_PACKAGES_LIST_PATH))
			return;
		if (IS_ENABLED(CONFIG_KSU_DEBUG))
			pr_info("throne_tracker: rename not finished! retry!\n");
		msleep(20);
	}
	pr_info("throne_tracker: packages.list not stable, scanning anyway\n");
}

static void ksu_throne_run_scan(bool prune_only)
{
	/*
	 * The worker must not keep root creds after the scan, and the scan
	 * itself needs them to read packages.list and /data/app, so borrow
	 * ksu_cred for the duration and revert before returning to the pool.
	 */
	const struct cred *saved = NULL;

	// lessen that window where user opens manager right away, yet its not crowned
	set_user_nice(current, -10);

	if (ksu_cred)
		saved = override_creds(ksu_cred);

	mutex_lock(&throne_tracker_mutex);
	ksu_throne_wait_stable();
	// kworker runs in nullfs since 7.3+
#ifdef scoped_with_init_fs
	scoped_with_init_fs()
		throne_tracker_fn(prune_only);
#else
	throne_tracker_fn(prune_only);
#endif
	mutex_unlock(&throne_tracker_mutex);

	if (saved)
		revert_creds(saved);
}

static void ksu_throne_scan_work_fn(struct work_struct *work)
{
	for (;;) {
		unsigned long flags;
		bool prune_only;

		spin_lock_irqsave(&ksu_throne_scan_lock, flags);
		if (!ksu_throne_pending_full && !ksu_throne_pending_prune) {
			spin_unlock_irqrestore(&ksu_throne_scan_lock, flags);
			return;
		}
		prune_only = !ksu_throne_pending_full;
		ksu_throne_pending_full = false;
		ksu_throne_pending_prune = false;
		spin_unlock_irqrestore(&ksu_throne_scan_lock, flags);

		ksu_throne_run_scan(prune_only);
	}
}

void track_throne(bool prune_only)
{
	ksu_throne_queue(prune_only);
}

/*
 * A scan walks /data/app and verifies APK signatures until it finds the
 * manager, so it is not cheap. The packages.list rename trigger is rare
 * (boot, install, uninstall) and is only rate limited. The extra triggers
 * added here - post-fs-data and zygote forks before the manager is known -
 * are additionally capped, so a device without a manager installed does
 * not keep sweeping /data/app for the whole uptime.
 */
#define KSU_THRONE_SCAN_INTERVAL (5 * HZ)
#define KSU_THRONE_SCAN_MAX_EXTRA_ATTEMPTS 8

/*
 * Ask for a manager scan from a context that must not do VFS work itself
 * (the setresuid hook runs on the critical path of every app fork).
 *
 * Crowning only happens once the manager can be identified, and the
 * normal paths that identify it can all be unreachable on a fresh
 * install: boot_completed needs ksud, ksud needs the manager to hold
 * the driver fd, and the fd is only installed for a crowned manager.
 * Deferring the scan keeps the hooks cheap and lets an early trigger
 * crown the manager instead of leaving the driver deadlocked.
 *
 * Nothing here runs once a manager is known, so kernels where
 * crowning already works are unaffected beyond one cheap check. A
 * second manager installed later is crowned by the rename observer,
 * which keeps calling track_throne() directly since a packages.list
 * write must also rescan and prune after crowning.
 */
void ksu_request_manager_scan(bool from_rename)
{
	unsigned long flags;
	bool queue = false;

	if (ksu_is_manager_appid_valid())
		return;

	spin_lock_irqsave(&ksu_throne_scan_lock, flags);
	if (!from_rename &&
	    ksu_throne_scan_attempts >= KSU_THRONE_SCAN_MAX_EXTRA_ATTEMPTS)
		goto out;
	if (ksu_throne_scan_last_valid &&
	    !time_after(jiffies, ksu_throne_scan_last + KSU_THRONE_SCAN_INTERVAL))
		goto out;

	ksu_throne_scan_last = jiffies;
	ksu_throne_scan_last_valid = true;
	if (!from_rename)
		ksu_throne_scan_attempts++;
	queue = true;
out:
	spin_unlock_irqrestore(&ksu_throne_scan_lock, flags);

	if (queue)
		ksu_throne_queue(false);
}

void __init ksu_throne_tracker_init()
{
	ksu_throne_wq = alloc_workqueue("pkg_scan", WQ_UNBOUND | WQ_MEM_RECLAIM, 1);
	if (!ksu_throne_wq)
		pr_err("throne_tracker: workqueue alloc failed, using system wq\n");
}

void __exit ksu_throne_tracker_exit()
{
	if (ksu_throne_wq) {
		destroy_workqueue(ksu_throne_wq);
		ksu_throne_wq = NULL;
	}
}
