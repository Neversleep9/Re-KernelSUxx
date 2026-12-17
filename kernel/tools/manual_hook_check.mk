# Manual / SUSFS-inline hook call-site completeness check.
#
# A manual integration that misses one call site builds fine and then
# silently never runs that hook. With CONFIG_KSU_HOOK_CHECK=y (the
# default when CONFIG_KSU_MANUAL_HOOK=y, opt-in for SUSFS inline
# trees) grep the kernel tree at build time and fail naming every
# missing or incompatible hook. Prototypes: hook/manual_hooks.h.
#
# Out-of-tree builds have no kernel sources to grep; skip there
# instead of failing a build that cannot be checked.

ifeq ($(CONFIG_KSU_MANUAL_HOOK),y)
ifeq ($(CONFIG_KSU),m)
$(error KernelSU manual hooks need a built-in driver (CONFIG_KSU=y): the call sites are in vmlinux and cannot reach a module)
endif
endif

ifeq ($(CONFIG_KSU_HOOK_CHECK),y)
ifeq ($(wildcard $(srctree)/fs/exec.c),)
$(info -- KernelSU/hook-check: no kernel sources under srctree, skipping)
else

define ksu_check_hook
  ifeq ($$(shell grep -q -F "$(1)" $(2) 2>/dev/null; echo $$$$?),0)
    $$(info -- KernelSU/hook-check: $(1) found in $(patsubst $(srctree)/%,%,$(2)))
  else
    $$(info -- KernelSU/hook-check: MISSING $(1) call site in $(patsubst $(srctree)/%,%,$(2)))
    $$(error KernelSU hook integration is incomplete: add the $(1) call site (see hook/manual_hooks.h) or disable CONFIG_KSU_HOOK_CHECK)
  endif
endef

define ksu_check_hook_incompatible
  ifeq ($$(shell grep -q -w "$(1)" $(2) 2>/dev/null; echo $$$$?),0)
    $$(info -- KernelSU/hook-check: $(1) in $(patsubst $(srctree)/%,%,$(2)) is an incompatible legacy hook)
    $$(error KernelSU hook integration is incompatible: remove the $(1) hook (see hook/manual_hooks.h))
  endif
endef

# legacy hooks from old manual/SUSFS patch sets; the driver provides
# no such symbols, so these either fail to link or double-hook
$(eval $(call ksu_check_hook_incompatible,ksu_vfs_read_hook,$(srctree)/fs/read_write.c))
$(eval $(call ksu_check_hook_incompatible,ksu_execveat_hook,$(srctree)/fs/exec.c))
$(eval $(call ksu_check_hook_incompatible,ksu_input_hook,$(srctree)/drivers/input/input.c))
$(eval $(call ksu_check_hook_incompatible,ksu_init_rc_hook,$(srctree)/fs/read_write.c))
$(eval $(call ksu_check_hook_incompatible,ksu_init_rc_hook,$(srctree)/fs/stat.c))
$(eval $(call ksu_check_hook_incompatible,ksu_handle_execve,$(srctree)/fs/exec.c))
$(eval $(call ksu_check_hook_incompatible,is_ksu_transition,$(srctree)/security/selinux/hooks.c))

# sys_reboot moved from kernel/sys.c to kernel/reboot.c in 3.12
ifeq ($(wildcard $(srctree)/kernel/reboot.c),)
KSU_REBOOT_FILE := $(srctree)/kernel/sys.c
else
KSU_REBOOT_FILE := $(srctree)/kernel/reboot.c
endif

ifeq ($(CONFIG_KSU_MANUAL_HOOK),y)
# sucompat + supercall call sites are always manual in this mode
$(eval $(call ksu_check_hook,ksu_handle_execveat,$(srctree)/fs/exec.c))
$(eval $(call ksu_check_hook,ksu_handle_faccessat,$(srctree)/fs/open.c))
$(eval $(call ksu_check_hook,ksu_handle_stat,$(srctree)/fs/stat.c))
$(eval $(call ksu_check_hook,ksu_handle_sys_reboot,$(KSU_REBOOT_FILE)))
ifeq ($(CONFIG_KSU_SUSFS),y)
# init.rc size: vfs_fstat (SUSFS) or newfstat_ret (manual), not both
ifeq ($(shell grep -q -F "ksu_handle_vfs_fstat" $(srctree)/fs/stat.c 2>/dev/null; echo $$?),0)
$(info -- KernelSU/hook-check: ksu_handle_vfs_fstat found in fs/stat.c)
ifeq ($(shell grep -q -F "ksu_handle_newfstat_ret" $(srctree)/fs/stat.c 2>/dev/null; echo $$?),0)
$(info -- KernelSU/hook-check: WARNING: both ksu_handle_vfs_fstat and ksu_handle_newfstat_ret in fs/stat.c, init.rc size will grow twice)
endif
else
$(eval $(call ksu_check_hook,ksu_handle_newfstat_ret,$(srctree)/fs/stat.c))
endif
else
$(eval $(call ksu_check_hook,ksu_handle_newfstat_ret,$(srctree)/fs/stat.c))
endif
ifneq ($(filter y,$(CONFIG_COMPAT) $(CONFIG_ARM)),)
$(eval $(call ksu_check_hook,ksu_handle_fstat64_ret,$(srctree)/fs/stat.c))
endif
# the three auto hooks are only manual when their auto side is off
ifneq ($(CONFIG_KSU_MANUAL_HOOK_AUTO_SETUID_HOOK),y)
$(eval $(call ksu_check_hook,ksu_handle_setresuid,$(srctree)/kernel/sys.c))
endif
ifneq ($(CONFIG_KSU_MANUAL_HOOK_AUTO_INITRC_HOOK),y)
$(eval $(call ksu_check_hook,ksu_handle_sys_read,$(srctree)/fs/read_write.c))
endif
ifneq ($(CONFIG_KSU_MANUAL_HOOK_AUTO_INPUT_HOOK),y)
$(eval $(call ksu_check_hook,ksu_handle_input_handle_event,$(srctree)/drivers/input/input.c))
endif
else ifeq ($(CONFIG_KSU_SUSFS),y)
# SUSFS inline patch set carries every call site itself
$(info -- KernelSU/hook-check: SUSFS inline hooks, checking call sites)
$(eval $(call ksu_check_hook,ksu_handle_setresuid,$(srctree)/kernel/sys.c))
$(eval $(call ksu_check_hook,ksu_handle_execveat,$(srctree)/fs/exec.c))
$(eval $(call ksu_check_hook,ksu_handle_faccessat,$(srctree)/fs/open.c))
$(eval $(call ksu_check_hook,ksu_handle_sys_read,$(srctree)/fs/read_write.c))
$(eval $(call ksu_check_hook,ksu_handle_stat,$(srctree)/fs/stat.c))
$(eval $(call ksu_check_hook,ksu_handle_vfs_fstat,$(srctree)/fs/stat.c))
$(eval $(call ksu_check_hook,ksu_handle_sys_reboot,$(KSU_REBOOT_FILE)))
$(eval $(call ksu_check_hook,ksu_handle_input_handle_event,$(srctree)/drivers/input/input.c))
# a CONFIG_KSU_MANUAL_HOOK guard here compiles the hook out entirely
ifeq ($(shell grep -q -w "CONFIG_KSU_MANUAL_HOOK" $(srctree)/fs/exec.c $(srctree)/fs/open.c $(srctree)/fs/stat.c $(srctree)/fs/read_write.c $(srctree)/kernel/sys.c $(KSU_REBOOT_FILE) $(srctree)/drivers/input/input.c 2>/dev/null; echo $$?),0)
$(info -- KernelSU/hook-check: WARNING: CONFIG_KSU_MANUAL_HOOK guard in a SUSFS call-site file, but manual hooks are off; those hooks are compiled out)
endif
else
$(info -- KernelSU/hook-check: no manual or SUSFS-inline hooks configured, nothing to check)
endif

endif # kernel sources present
endif # CONFIG_KSU_HOOK_CHECK
