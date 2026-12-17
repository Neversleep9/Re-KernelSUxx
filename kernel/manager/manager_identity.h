#ifndef __KSU_H_MANAGER_IDENTITY
#define __KSU_H_MANAGER_IDENTITY

#include <linux/thread_info.h>
#include <linux/types.h>

#include "../policy/app_profile.h"

#define KSU_INVALID_APPID -1
#define KSU_PER_USER_RANGE 100000

/*
 * Several manager apps can be crowned at once (the official package and
 * the extra manager packages throne_tracker knows about, each verified
 * against one of the known signing certificates). Crowned appids live
 * on an RCU list in manager.c; lookups are lockless and safe from the
 * setresuid hook and the supercall permission checks.
 *
 * The list is bounded: crowning only happens for the known manager
 * packages after signature verification, so a handful of slots is
 * plenty and a runaway registration cannot grow it without limit.
 */
#define KSU_MAX_MANAGERS 8

/* Signature index recorded for appids crowned without a certificate
 * check (the legacy single-slot setter below). */
#define KSU_MANAGER_SIG_UNKNOWN 0xff

bool ksu_is_manager_appid(uid_t appid);
bool ksu_has_manager(void);
int ksu_manager_count(void);

/*
 * Legacy single-manager view for existing UAPI fields: the first
 * crowned appid, or KSU_INVALID_APPID when no manager is crowned.
 * When the first manager goes away the next crowned one takes over.
 */
uid_t ksu_get_manager_appid(void);

/* Copy the crowned appids into @out (at most @max), return how many. */
int ksu_get_manager_appids(uid_t *out, int max);

/* Signing-certificate index a manager was crowned with, or -ENODATA. */
int ksu_get_manager_signature_index(uid_t appid);

/*
 * Crown @appid as a manager. Returns true when the set of managers
 * changed. Callers must not hold ksu_uid_policy_mutex; registration
 * serializes with policy snapshots and bumps the policy generation.
 */
bool ksu_register_manager(uid_t appid, u8 signature_index);
bool ksu_unregister_manager(uid_t appid);
void ksu_unregister_all_managers(void);

/*
 * Legacy single-slot setter, kept for the toolkit command and the
 * debug module parameter: replaces every crowned manager with @appid,
 * or clears them all for KSU_INVALID_APPID.
 */
void ksu_set_manager_appid(uid_t appid);

static inline bool ksu_is_manager_appid_valid(void)
{
	return ksu_has_manager();
}

static inline bool is_manager(void)
{
	if (test_thread_flag(TIF_KSU_DISABLE_KSU))
		return false;
	return unlikely(ksu_is_manager_appid(current_uid().val % KSU_PER_USER_RANGE));
}

static inline bool is_uid_manager(uid_t uid)
{
	return unlikely(ksu_is_manager_appid(uid % KSU_PER_USER_RANGE));
}

static inline void ksu_invalidate_manager_uid(void)
{
	ksu_unregister_all_managers();
}

#endif
