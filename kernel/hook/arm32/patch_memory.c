/* SPDX-License-Identifier: GPL-2.0-only */
/*
 * Copyright (C) 2023 bmax121. All Rights Reserved.
 *
 * Adapted from BakaSU (kernel/hook/arm32/patch_memory.c, 963810b7),
 * which alpha never had: patch_memory.h used to #error on __arm__ and
 * mount_view_filter.c includes it unconditionally, so ARM32 did not
 * compile at all. Adaptations for the alpha tree:
 * - klog.h include path changed to the alpha layout
 * - the non-LPAE section probe runs on every kernel version, not
 *   only < 4.8: pmd_offset() still returns the first of the folded
 *   descriptor pair on 4.19/5.10, so the >= 4.8 fixmap path walked
 *   to the wrong physical address for the upper 1MB half
 * - supersection (16MB) descriptors are translated with
 *   SUPERSECTION_MASK; SECTION_MASK alone keeps the supersection
 *   bit and flag bits in the resulting physical address
 * - per-walk pr_info dropped, matching hook/arm64/patch_memory.c
 * - scan_call_to stub: no ARM32 caller, BL scanning not implemented
 */

#ifdef __arm__

#include <linux/cache.h>
#include "../patch_memory.h"
#include "../../include/klog.h" // IWYU pragma: keep

#include <asm/pgtable.h>
#include <asm/page.h>

#include <linux/cpumask.h>
#include <linux/gfp.h> // IWYU pragma: keep
#include <linux/uaccess.h>
#include <linux/stop_machine.h>
#include <asm/cacheflush.h>
#include <asm/barrier.h>

#if LINUX_VERSION_CODE >= KERNEL_VERSION(4, 8, 0)
#include <asm/fixmap.h>
#else
#include <linux/vmalloc.h>
#include <linux/mm.h>
#endif

#ifndef CONFIG_ARM_LPAE
#include <asm/pgtable-hwdef.h>
#endif

#include <linux/sched.h>

#if LINUX_VERSION_CODE >= KERNEL_VERSION(4, 11, 0)
#define KSU_HAVE_P4D
#ifndef KSU_P4D_TO_PHYS
#define KSU_P4D_TO_PHYS(p4d) ((unsigned long)p4d_pfn(p4d) << PAGE_SHIFT)
#endif
#endif

#ifndef KSU_PUD_TO_PHYS
#define KSU_PUD_TO_PHYS(pud) ((unsigned long)pud_pfn(pud) << PAGE_SHIFT)
#endif
#ifndef KSU_PMD_TO_PHYS
#if defined(CONFIG_ARM_LPAE) || defined(pmd_pfn)
#define KSU_PMD_TO_PHYS(pmd) ((unsigned long)pmd_pfn(pmd) << PAGE_SHIFT)
#else
#define KSU_PMD_TO_PHYS(pmd) ((unsigned long)(pmd_val(pmd) & SECTION_MASK))
#endif
#endif
#ifndef KSU_PTE_TO_PHYS
#define KSU_PTE_TO_PHYS(pte) ((unsigned long)pte_pfn(pte) << PAGE_SHIFT)
#endif

// Translate a kernel virtual address to a physical address by walking
// the init_mm page tables.
unsigned long phys_from_virt(unsigned long addr, int *err)
{
	struct mm_struct *mm = &init_mm;
	pgd_t *pgd;
#ifdef KSU_HAVE_P4D
	p4d_t *p4d;
#endif
	pud_t *pud;
	pmd_t *pmd;
	pte_t *pte;

	*err = 0;

	pgd = pgd_offset(mm, addr);
	if (pgd_none(*pgd) || pgd_bad(*pgd))
		goto fail;

#ifdef KSU_HAVE_P4D
	p4d = p4d_offset(pgd, addr);
	if (p4d_none(*p4d) || p4d_bad(*p4d))
		goto fail;
#if defined(p4d_leaf)
	if (p4d_leaf(*p4d))
		return KSU_P4D_TO_PHYS(*p4d) + (addr & ~P4D_MASK);
#elif defined(p4d_large)
	if (p4d_large(*p4d))
		return KSU_P4D_TO_PHYS(*p4d) + (addr & ~P4D_MASK);
#endif
	pud = pud_offset(p4d, addr);
#else
	pud = pud_offset(pgd, addr);
#endif
	if (pud_none(*pud) || pud_bad(*pud))
		goto fail;
#if defined(pud_leaf)
	if (pud_leaf(*pud))
		return KSU_PUD_TO_PHYS(*pud) + (addr & ~PUD_MASK);
#elif defined(pud_large)
	if (pud_large(*pud))
		return KSU_PUD_TO_PHYS(*pud) + (addr & ~PUD_MASK);
#endif

	pmd = pmd_offset(pud, addr);

#ifndef CONFIG_ARM_LPAE
	/*
	 * ARM32 non-LPAE short-descriptor section mapping.
	 *
	 * Linux folds two 1MB hardware PMD section descriptors into
	 * one 2MB logical PGD/PMD slot and pmd_offset() returns the
	 * first of the pair, so select the correct half first. This
	 * must run before the pmd_large/pmd_bad checks below: on
	 * 2-level tables both are just (pmd_val & 2), true for every
	 * section descriptor.
	 */
	{
		pmd_t *sect_pmd = pmd + ((addr >> SECTION_SHIFT) & 1);
		unsigned long sect_val = (unsigned long)pmd_val(*sect_pmd);

		if ((sect_val & PMD_TYPE_MASK) == PMD_TYPE_SECT) {
#if defined(PMD_SECT_SUPER) && defined(SUPERSECTION_MASK)
			if (sect_val & PMD_SECT_SUPER)
				return (sect_val & SUPERSECTION_MASK) +
				       (addr & ~SUPERSECTION_MASK);
#endif
			return (sect_val & SECTION_MASK) +
			       (addr & ~SECTION_MASK);
		}
	}
#endif

#if defined(pmd_leaf)
	if (pmd_leaf(*pmd))
		return KSU_PMD_TO_PHYS(*pmd) + (addr & ~PMD_MASK);
#elif defined(pmd_large)
	if (pmd_large(*pmd))
		return KSU_PMD_TO_PHYS(*pmd) + (addr & ~PMD_MASK);
#elif defined(pmd_sect)
	if (pmd_sect(*pmd))
		return KSU_PMD_TO_PHYS(*pmd) + (addr & ~PMD_MASK);
#endif

	if (pmd_none(*pmd) || pmd_bad(*pmd))
		goto fail;

	pte = pte_offset_kernel(pmd, addr);
	if (!pte)
		goto fail;
	if (!pte_present(*pte))
		goto fail;

	return KSU_PTE_TO_PHYS(*pte) + (addr & ~PAGE_MASK);

fail:
	*err = -ENOENT;
	return 0;
}

#define ksu_flush_dcache(start, sz) \
	do {                        \
	} while (0)
#define ksu_flush_icache(start, end) \
	flush_icache_range((unsigned long)(start), (unsigned long)(end))
#define ksu_isb() isb()

struct patch_text_info {
	void *dst;
	void *src;
	size_t len;
	atomic_t cpu_count;
	int flags;

#if LINUX_VERSION_CODE < KERNEL_VERSION(4, 8, 0)
	void *vmap_base;
	void *writable_addr;
#endif
};

#if LINUX_VERSION_CODE < KERNEL_VERSION(4, 8, 0)
static int ksu_prepare_patch_vmap(struct patch_text_info *info)
{
	unsigned long addr = (unsigned long)info->dst;
	unsigned long phy;
	unsigned long pfn;
	unsigned long offset;
	struct page *page;
	int phy_err;

	info->vmap_base = NULL;
	info->writable_addr = NULL;

	phy = phys_from_virt(addr, &phy_err);
	if (phy_err) {
		pr_err("failed to find phy addr for patch dst addr 0x%lx\n",
		       addr);
		return phy_err;
	}

	offset = phy & ~PAGE_MASK;

	if (offset + info->len > PAGE_SIZE) {
		pr_err("patch range crosses page boundary: offset=0x%lx len=%zu\n",
		       offset, info->len);
		return -EINVAL;
	}

	pfn = phy >> PAGE_SHIFT;
	if (!pfn_valid(pfn)) {
		pr_err("invalid pfn for patch phy addr 0x%lx\n", phy);
		return -EINVAL;
	}

	page = pfn_to_page(pfn);

	info->vmap_base = vmap(&page, 1, VM_MAP, PAGE_KERNEL);
	if (!info->vmap_base) {
		pr_err("vmap failed for patch phy addr 0x%lx\n", phy);
		return -ENOMEM;
	}

	info->writable_addr =
		(void *)((unsigned long)info->vmap_base + offset);

	return 0;
}

static int ksu_patch_text_nosync_vmap(struct patch_text_info *info)
{
	void *dst = info->dst;
	void *src = info->src;
	size_t len = info->len;
	int flags = info->flags;
	void *map = info->writable_addr;
	int ret;

	memcpy(map, src, len);

	if (memcmp(map, src, len) == 0)
		ret = 0;
	else
		ret = -EFAULT;

	flush_kernel_vmap_range(map, len);
	flush_icache_range((unsigned long)dst, (unsigned long)dst + len);

	if (flags & KSU_PATCH_TEXT_FLUSH_ICACHE)
		ksu_flush_icache((uintptr_t)dst, (uintptr_t)dst + len);
	if (flags & KSU_PATCH_TEXT_FLUSH_DCACHE)
		ksu_flush_dcache(dst, len);

	return ret;
}
#else
static int ksu_patch_text_nosync(void *dst, void *src, size_t len, int flags)
{
	unsigned long p = (unsigned long)dst;
	int ret = 0;
	void *map;
	int phy_err;
	unsigned long phy = phys_from_virt(p, &phy_err);

	if (phy_err) {
		pr_err("failed to find phy addr for patch dst addr 0x%lx\n", p);
		return phy_err;
	}

	/* The fixmap only covers the one page holding phy. */
	if ((phy & ~PAGE_MASK) + len > PAGE_SIZE)
		return -EINVAL;

#if defined(FIX_TEXT_POKE0)
	set_fixmap(FIX_TEXT_POKE0, phy & PAGE_MASK);
	map = (void *)(fix_to_virt(FIX_TEXT_POKE0) + (phy & ~PAGE_MASK));
#else
	/* Fallback for kernels that don't have FIX_TEXT_POKE0 exposed */
	set_fixmap(FIX_BTMAP_BEGIN, phy & PAGE_MASK);
	map = (void *)(fix_to_virt(FIX_BTMAP_BEGIN) + (phy & ~PAGE_MASK));
#endif

	memcpy(map, src, len);

	if (memcmp(map, src, len) == 0)
		ret = 0;
	else
		ret = -EFAULT;

	flush_kernel_vmap_range(map, len);

#if defined(FIX_TEXT_POKE0)
	clear_fixmap(FIX_TEXT_POKE0);
#else
	clear_fixmap(FIX_BTMAP_BEGIN);
#endif

	flush_icache_range((unsigned long)dst, (unsigned long)dst + len);

	if (flags & KSU_PATCH_TEXT_FLUSH_ICACHE)
		ksu_flush_icache((uintptr_t)dst, (uintptr_t)dst + len);
	if (flags & KSU_PATCH_TEXT_FLUSH_DCACHE)
		ksu_flush_dcache(dst, len);

	return ret;
}
#endif

static int ksu_patch_text_cb(void *arg)
{
	struct patch_text_info *pp = arg;
	void *dst = pp->dst, *src = pp->src;
	size_t len = pp->len;
	int flags = pp->flags;
	int ret = 0;

	/* The last CPU becomes master */
	if (atomic_inc_return(&pp->cpu_count) == num_online_cpus()) {
#if LINUX_VERSION_CODE < KERNEL_VERSION(4, 8, 0)
		ret = ksu_patch_text_nosync_vmap(pp);
#else
		ret = ksu_patch_text_nosync(dst, src, len, flags);
#endif
		/* Notify other processors with an additional increment. */
		atomic_inc(&pp->cpu_count);
	} else {
		while (atomic_read(&pp->cpu_count) <= num_online_cpus())
			cpu_relax();
		ksu_isb();
	}

	return ret;
}

int ksu_patch_text(void *dst, void *src, size_t len, int flags)
{
	struct patch_text_info info = {
		.dst = dst,
		.src = src,
		.len = len,
		.cpu_count = ATOMIC_INIT(0),
		.flags = flags,
#if LINUX_VERSION_CODE < KERNEL_VERSION(4, 8, 0)
		.vmap_base = NULL,
		.writable_addr = NULL,
#endif
	};

#if LINUX_VERSION_CODE < KERNEL_VERSION(4, 8, 0)
	int ret;

	ret = ksu_prepare_patch_vmap(&info);
	if (ret)
		return ret;

	ret = stop_machine(ksu_patch_text_cb, &info, cpu_online_mask);

	vunmap(info.vmap_base);

	return ret;
#else
	return stop_machine(ksu_patch_text_cb, &info, cpu_online_mask);
#endif
}

/* No ARM32 caller yet; ARM/Thumb BL scanning is not implemented. */
void *scan_call_to(void *start, size_t size, void *target)
{
	return NULL;
}

#endif /* __arm__ */
