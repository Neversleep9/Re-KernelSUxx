#ifndef __KSU_H_SECCOMP_CACHE
#define __KSU_H_SECCOMP_CACHE

/*
 * Let current keep its seccomp filter and still reach the supercall,
 * instead of disabling seccomp outright and leaving "Seccomp: 0" in
 * /proc/<pid>/status for the manager and every root-allowed app.
 *
 * Returns true when the filter was kept (or there was none to begin
 * with). False means preservation is not possible here and the caller
 * should fall back to disabling seccomp the old way.
 */
bool ksu_seccomp_allow_supercall(void);

#endif
