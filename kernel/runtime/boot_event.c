static bool ksu_module_mounted __read_mostly = false;
static bool ksu_boot_completed __read_mostly = false;

void on_post_fs_data(void)
{
	static bool done = false;
	if (done) {
		pr_info("on_post_fs_data already done\n");
		return;
	}
	done = true;
	pr_info("on_post_fs_data!\n");

	ksu_load_allow_list();

	// Sanity check for safe mode only needs early-boot input samples.
	ksu_stop_input_hook_runtime();

	// retry forced features which failed at second stage
	ksu_feature_apply_forced();

	ksu_dbg_log("post_fs_data: appid=%d", ksu_get_manager_appid());

	/*
	 * The manager is usually not crowned yet, and without an appid it
	 * can never obtain the driver fd, so ksud may never be installed
	 * and boot_completed may never arrive. Queue a deferred scan;
	 * setresuid triggers retry it if /data is not ready yet.
	 */
	ksu_request_manager_scan(false);
}

extern void ext4_unregister_sysfs(struct super_block *sb);
int nuke_ext4_sysfs(const char *mnt)
{
	struct path path;
	int err = kern_path(mnt, 0, &path);
	if (err) {
		pr_err("nuke path err: %d\n", err);
		return err;
	}

	struct super_block *sb = path.dentry->d_inode->i_sb;
	const char *name = sb->s_type->name;
	if (strcmp(name, "ext4") != 0) {
		pr_info("nuke but module aren't mounted\n");
		path_put(&path);
		return -EINVAL;
	}

	ext4_unregister_sysfs(sb);
	path_put(&path);
	return 0;
}

void on_module_mounted(void)
{
	pr_info("on_module_mounted!\n");
	ksu_module_mounted = true;
}

void on_boot_completed(void)
{
	ksu_boot_completed = true;
	pr_info("on_boot_completed!\n");
	ksu_dbg_log("boot_completed: appid=%d", ksu_get_manager_appid());
	/*
	 * Always run the full scan: it crowns a manager that is not
	 * known yet (including an additional one next to an already
	 * crowned manager) and drops crowns for uninstalled ones. When
	 * every installed manager is already crowned the scan skips the
	 * /data/app walk, so this stays cheap.
	 */
	track_throne(false);
#ifdef CONFIG_KSU_HOSTSREDIRECT
	ksu_hostsredirect_init();
#endif
}
