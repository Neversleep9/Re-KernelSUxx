#ifndef __KSU_H_APK_V2_SIGN
#define __KSU_H_APK_V2_SIGN

/*
 * Verify an APK against the known manager signing certificates. On a
 * match, @signature_index (when non-NULL) receives which certificate
 * matched, in the order the certificates are checked.
 */
bool is_manager_apk(char *path, u8 *signature_index);
int get_pkg_from_apk_dir_path(char *pkg, const char *path);

#endif
