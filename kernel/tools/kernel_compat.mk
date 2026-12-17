# Compat symbol resolver.
#
# Kernel version alone does not say what a tree provides: vendor and
# downstream kernels backport newer APIs into old bases (the 4.19
# tree this driver is developed on already carries the 5.8 nofault
# accessors, for example). So instead of trusting LINUX_VERSION_CODE,
# probe the tree for the symbol or declaration itself and pass a
# KSU_* define when it is really there.
#
# Staged on purpose: a probe only ever *adds* a define that selects
# the newer path in kernel_compat.h / the feature code. When a probe
# finds nothing, the existing version-based fallback stays in charge,
# so old kernels and out-of-tree builds (no sources under srctree to
# grep) behave exactly as before. Add new probes here, one symbol at
# a time, together with the code that consumes the define.

# $(call ksu_compat_probe,DEFINE,"pattern",file)
# pattern must not contain a comma (make argument separator)
define ksu_compat_probe
ifeq ($$(shell grep -q $(2) $(3) 2>/dev/null; echo $$$$?),0)
CFLAGS_ksu.o += -D$(1)
$$(info -- KernelSU/compat: $(1))
endif
endef

# SELinux layout
$(eval $(call ksu_compat_probe,KSU_COMPAT_HAS_CURRENT_SID," current_sid(void)",$(srctree)/security/selinux/include/objsec.h))
$(eval $(call ksu_compat_probe,KSU_COMPAT_HAS_SELINUX_STATE,"struct selinux_state ",$(srctree)/security/selinux/include/security.h))
$(eval $(call ksu_compat_probe,KSU_TYPE_VAL_TO_STRUCT,"struct type_datum \*\*type_val_to_struct;",$(srctree)/security/selinux/ss/policydb.h))
# half-assed backport from 5.1
$(eval $(call ksu_compat_probe,KSU_TYPE_VAL_TO_STRUCT_ARRAY,"struct type_datum \*\*type_val_to_struct_array;",$(srctree)/security/selinux/ss/policydb.h))

# VFS
$(eval $(call ksu_compat_probe,KSU_HAS_ITERATE_DIR,"^int iterate_dir",$(srctree)/fs/readdir.c))
$(eval $(call ksu_compat_probe,KSU_HAS_FOP_READ_ITER,"read_iter",$(srctree)/include/linux/fs.h))
$(eval $(call ksu_compat_probe,KSU_HAS_PATH_UMOUNT,"^int path_umount",$(srctree)/fs/namespace.c))

# nofault accessors (5.8+, often backported): when the tree provides
# them, kernel_compat.h must not define its own weak copies or shadow
# copy_from_user_nofault with a macro
$(eval $(call ksu_compat_probe,KSU_COMPAT_HAS_COPY_FROM_KERNEL_NOFAULT,"copy_from_kernel_nofault",$(srctree)/include/linux/uaccess.h))
$(eval $(call ksu_compat_probe,KSU_COMPAT_HAS_COPY_TO_KERNEL_NOFAULT,"copy_to_kernel_nofault",$(srctree)/include/linux/uaccess.h))
$(eval $(call ksu_compat_probe,KSU_COMPAT_HAS_COPY_FROM_USER_NOFAULT,"copy_from_user_nofault",$(srctree)/include/linux/uaccess.h))
$(eval $(call ksu_compat_probe,KSU_COMPAT_HAS_STRNCPY_FROM_USER_NOFAULT,"strncpy_from_user_nofault",$(srctree)/include/linux/uaccess.h))

# ext4_unregister_sysfs: only usable when ext4 is built in; with
# CONFIG_EXT4_FS=m/n the weak stub in kernel_compat.h is still needed
ifeq ($(CONFIG_EXT4_FS),y)
$(eval $(call ksu_compat_probe,KSU_HAS_MODERN_EXT4,"^extern void ext4_unregister_sysfs",$(srctree)/fs/ext4/ext4.h))
endif

# branch-link hook targets: signature probes, not just presence.
# vfs_statx gained a struct filename argument, do_faccessat a flags
# argument; either may be backported without the other.
ifeq ($(shell grep "int vfs_statx" $(srctree)/fs/stat.c 2>/dev/null | grep -q "struct filename" 2>/dev/null; echo $$?),0)
CFLAGS_ksu.o += -DKSU_HAS_VFS_STATX2
$(info -- KernelSU/compat: KSU_HAS_VFS_STATX2)
endif

ifeq ($(shell grep "long do_faccessat" $(srctree)/fs/open.c 2>/dev/null | grep -q "flags" 2>/dev/null; echo $$?),0)
CFLAGS_ksu.o += -DKSU_HAS_FACCESSAT2
$(info -- KernelSU/compat: KSU_HAS_FACCESSAT2)
endif

# patch_memory: dcache_clean_inval_poc() exists on newer kernels
# only; the consumer tests the value, so always define it
ifeq ($(shell grep -q "dcache_clean_inval_poc" $(srctree)/arch/arm64/include/asm/cacheflush.h 2>/dev/null; echo $$?),0)
CFLAGS_ksu.o += -DKSU_NEW_DCACHE_FLUSH=1
else
CFLAGS_ksu.o += -DKSU_NEW_DCACHE_FLUSH=0
endif
$(info -- KernelSU/compat: KSU_NEW_DCACHE_FLUSH resolved)
