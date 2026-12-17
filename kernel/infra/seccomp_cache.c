#include <linux/version.h>
#include <linux/seccomp.h>

/*
 * Android's app seccomp filter blocks reboot, which is also how the
 * supercall is reached, so the manager and root-allowed apps used to
 * get seccomp disabled at setresuid time. That works, but it leaves
 * "Seccomp: 0" in /proc/<pid>/status where every other app shows 2.
 *
 * Since 5.10 the filter carries an action cache: a bitmap of
 * syscalls the BPF program always allows, checked before the program
 * runs. Marking reboot as allowed there keeps the whole filter in
 * place and only opens the one syscall the supercall needs. The
 * reboot handler itself still checks the magic and the caller, and
 * a real reboot still needs CAP_SYS_BOOT, so this grants an allowed
 * app nothing it did not already have with seccomp fully off.
 *
 * struct seccomp_filter is private to kernel/seccomp.c, so the
 * layout is repeated here. Only the head matters: refs, users, log
 * (and wait_killable_recv from 6.1, which lands in the padding after
 * log either way), then the cache. The cache only exists when the
 * arch defines SECCOMP_ARCH_NATIVE; without it the struct holds an
 * empty cache and poking at it would corrupt the prev pointer, so
 * those builds fall back to disabling seccomp like older kernels.
 */
#if LINUX_VERSION_CODE >= KERNEL_VERSION(5, 10, 0) && \
	defined(CONFIG_SECCOMP_FILTER) && defined(SECCOMP_ARCH_NATIVE)

#include <asm/unistd.h>
#include <linux/mutex.h>
#include <linux/wait.h>

struct action_cache {
	DECLARE_BITMAP(allow_native, SECCOMP_ARCH_NATIVE_NR);
#ifdef SECCOMP_ARCH_COMPAT
	DECLARE_BITMAP(allow_compat, SECCOMP_ARCH_COMPAT_NR);
#endif
};

struct seccomp_filter {
	refcount_t refs;
	refcount_t users;
	bool log;
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 1, 0)
	bool wait_killable_recv;
#endif
	struct action_cache cache;
	struct seccomp_filter *prev;
	struct bpf_prog *prog;
	struct notification *notif;
	struct mutex notify_lock;
	wait_queue_head_t wqh;
};

#ifdef SECCOMP_ARCH_COMPAT
/*
 * The compat bitmap is indexed by 32-bit syscall numbers, so it
 * needs the 32-bit reboot number, not the native one. Writing the
 * native number there would allow some unrelated 32-bit syscall
 * (nfsservctl on x86) and still leave 32-bit supercalls blocked.
 * arm64 asm/unistd32.h and x86 syscall_32.tbl both put reboot at
 * 88; riscv uses asm-generic numbering for both widths. On any
 * other arch the compat bitmap is left alone.
 */
#if defined(CONFIG_ARM64) || defined(CONFIG_X86_64)
#define KSU_COMPAT_NR_REBOOT 88
#elif defined(CONFIG_RISCV)
#define KSU_COMPAT_NR_REBOOT __NR_reboot
#endif
#endif

static_assert(__NR_reboot < SECCOMP_ARCH_NATIVE_NR);
#if defined(SECCOMP_ARCH_COMPAT) && defined(KSU_COMPAT_NR_REBOOT)
static_assert(KSU_COMPAT_NR_REBOOT < SECCOMP_ARCH_COMPAT_NR);
#endif

bool ksu_seccomp_allow_supercall(void)
{
	struct seccomp_filter *filter;

	if (!current->seccomp.mode)
		return true;

	/* Strict mode has no filter to poke, and neither does a
	 * filter-mode task without a filter. Disable seccomp for
	 * those instead of leaving the supercall unreachable. */
	if (current->seccomp.mode != SECCOMP_MODE_FILTER ||
	    !current->seccomp.filter || !current->sighand)
		return false;

	/* Hold siglock like the seccomp install path does, so the
	 * filter cannot be swapped out from under the check. */
	spin_lock_irq(&current->sighand->siglock);
	filter = current->seccomp.filter;
	if (filter) {
		set_bit(__NR_reboot, filter->cache.allow_native);
#if defined(SECCOMP_ARCH_COMPAT) && defined(KSU_COMPAT_NR_REBOOT)
		set_bit(KSU_COMPAT_NR_REBOOT, filter->cache.allow_compat);
#endif
	}
	spin_unlock_irq(&current->sighand->siglock);

	return filter != NULL;
}

#else

bool ksu_seccomp_allow_supercall(void)
{
	/* No action cache to poke on this kernel. Report success
	 * only when there is no seccomp to disable in the first
	 * place, so the caller keeps the old behaviour otherwise. */
	return !current->seccomp.mode;
}

#endif
