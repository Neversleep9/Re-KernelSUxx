// SPDX-License-Identifier: GPL-2.0-only
/*
 * Copyright (C) 2026 \xx
 *
 * This file is a downstream extension and NOT affiliated, endorsed by,
 * or maintained by the official KernelSU developers.
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License version 2 as
 * published by the Free Software Foundation.
 *
 */

#ifndef __KSU_H_MANUAL_HOOKS
#define __KSU_H_MANUAL_HOOKS

/*
 * Entry points for manual / SUSFS-inline integration.
 *
 * A kernel tree that carries the call sites itself (classic manual
 * integration, or the SUSFS inline patch set) calls these from:
 *
 *   fs/exec.c             ksu_handle_execveat(&fd, &filename, &argv,
 *                                            &envp, &flags)
 *   fs/open.c             ksu_handle_faccessat(&dfd, &filename, &mode,
 *                                              &flags)  [flags may be NULL]
 *   fs/stat.c             ksu_handle_stat(&dfd, &filename, &flags)
 *                         ksu_handle_newfstat_ret(&fd, &statbuf)
 *                         ksu_handle_fstat64_ret(&fd, &statbuf)
 *                         ksu_handle_vfs_fstat(fd, &stat.size)  [SUSFS]
 *   kernel/reboot.c       ksu_handle_sys_reboot(magic1, magic2, cmd, &arg)
 *   kernel/sys.c          ksu_handle_setresuid(ruid, euid, suid)
 *                         before commit_creds, only when
 *                         CONFIG_KSU_MANUAL_HOOK_AUTO_SETUID_HOOK=n
 *   fs/read_write.c       ksu_handle_sys_read(fd, &buf, &count)
 *                         only when AUTO_INITRC_HOOK=n
 *   drivers/input/input.c ksu_handle_input_handle_event(&type, &code,
 *                                                       &value)
 *                         only when AUTO_INPUT_HOOK=n
 *
 * The three auto hooks keep their LSM/input_handler implementation and
 * turn the matching manual entry point into a no-op, so a tree may
 * carry the call site either way without double-hooking. Turning an
 * auto hook off also disables the LSM/input_handler side.
 *
 * CONFIG_KSU_HOOK_CHECK greps the tree for these call sites at build
 * time (tools/manual_hook_check.mk).
 */

#if defined(CONFIG_KSU_MANUAL_HOOK) && \
	!defined(CONFIG_KSU_MANUAL_HOOK_AUTO_SETUID_HOOK)
#define KSU_SETUID_HOOK_MANUAL 1
#endif
#if defined(CONFIG_KSU_MANUAL_HOOK) && \
	!defined(CONFIG_KSU_MANUAL_HOOK_AUTO_INITRC_HOOK)
#define KSU_INITRC_HOOK_MANUAL 1
#endif
#if defined(CONFIG_KSU_MANUAL_HOOK) && \
	!defined(CONFIG_KSU_MANUAL_HOOK_AUTO_INPUT_HOOK)
#define KSU_INPUT_HOOK_MANUAL 1
#endif

struct filename;
struct stat;
struct stat64;

int ksu_handle_setresuid(uid_t ruid, uid_t euid, uid_t suid);
int ksu_handle_sys_read(unsigned int fd, char __user **buf_ptr,
			size_t *count_ptr);
int ksu_handle_input_handle_event(unsigned int *type, unsigned int *code,
				  int *value);
void ksu_handle_vfs_fstat(int fd, loff_t *kstat_size_ptr);
void ksu_handle_newfstat_ret(unsigned int *fd,
			     struct stat __user **statbuf_ptr);
#if defined(__ARCH_WANT_STAT64) || defined(__ARCH_WANT_COMPAT_STAT64)
void ksu_handle_fstat64_ret(unsigned long *fd,
			    struct stat64 __user **statbuf_ptr);
#endif
int ksu_handle_sys_reboot(int magic1, int magic2, unsigned int cmd,
			  void __user **arg);

/*
 * sucompat entry points are static inline in the syscall-table and
 * branch-link modes, where nothing outside this translation unit may
 * call them. They only get external linkage (and a prototype here)
 * when a manual or SUSFS-inline call site needs to reach them.
 */
#if defined(CONFIG_KSU_MANUAL_HOOK) || defined(CONFIG_KSU_SUSFS)
int ksu_handle_faccessat(int *dfd, const char __user **filename_user,
			 int *mode, int *flags);
int ksu_handle_stat(int *dfd, const char __user **filename_user, int *flags);
int ksu_handle_execveat(int *fd, struct filename **filename_ptr, void *argv,
			void *envp, int *flags);
#endif

#endif /* __KSU_H_MANUAL_HOOKS */
