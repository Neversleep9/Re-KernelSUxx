use anyhow::Result;
use rust_embed::RustEmbed;

#[cfg(target_os = "android")]
mod android {
    use crate::assets::Asset;
    use crate::defs::BINARY_DIR;
    use crate::utils::ensure_binary;
    use const_format::concatcp;
    use std::path::Path;

    pub const RESETPROP_PATH: &str = concatcp!(BINARY_DIR, "resetprop");
    pub const KSU_SUSFS_PATH: &str = concatcp!(BINARY_DIR, "ksu_susfs");
    pub const BUSYBOX_PATH: &str = concatcp!(BINARY_DIR, "busybox");
    pub const BOOTCTL_PATH: &str = concatcp!(BINARY_DIR, "bootctl");

    fn is_daemon_link(link: &Path, daemon: &Path) -> bool {
        use std::os::unix::fs::MetadataExt;

        if std::fs::read_link(link).ok().as_deref() == Some(daemon) {
            return true;
        }
        (|| -> std::io::Result<bool> {
            let link_meta = std::fs::symlink_metadata(link)?;
            let daemon_meta = std::fs::metadata(daemon)?;
            Ok(link_meta.dev() == daemon_meta.dev() && link_meta.ino() == daemon_meta.ino())
        })()
        .unwrap_or(false)
    }

    /// Create the ksu_susfs -> ksud link module scripts expect, but only
    /// when the kernel actually has SUSFS and the path is not already owned
    /// by something else (for example a third-party SUSFS manager): a
    /// foreign file there is left untouched.
    fn ensure_susfs_link() {
        let link = Path::new(KSU_SUSFS_PATH);
        let daemon = Path::new(crate::defs::DAEMON_PATH);
        if is_daemon_link(link, daemon) || link.symlink_metadata().is_ok() {
            return;
        }
        if !crate::susfs::is_available() {
            return;
        }
        // Hard link first, symlink when hard linking is not permitted.
        if let Err(err) = std::fs::hard_link(daemon, link)
            && err.kind() == std::io::ErrorKind::PermissionDenied
            && let Err(err) = std::os::unix::fs::symlink(daemon, link)
        {
            log::warn!("create ksu_susfs link failed: {err}");
        }
    }

    pub fn ensure_binaries(ignore_if_exist: bool) -> anyhow::Result<()> {
        for file in Asset::iter() {
            if file == "ksuinit" || file == "waitsys" || file.ends_with(".ko") {
                // don't extract internal executables and kernel modules
                continue;
            }
            let path = format!("{BINARY_DIR}{file}");
            // Asset::get() inflates the embedded file on every call (rust-embed
            // "compression"). Skip it when the binary is already there: this runs
            // at every boot in post-fs-data, before any module script.
            if ignore_if_exist && Path::new(&path).exists() {
                continue;
            }
            let asset =
                Asset::get(&file).ok_or_else(|| anyhow::anyhow!("asset not found: {file}"))?;
            ensure_binary(path, &asset.data, ignore_if_exist)?;
        }

        // Create resetprop -> ksud symlink (resetprop is now built into ksud)
        let resetprop_link = RESETPROP_PATH;
        let _ = std::fs::remove_file(resetprop_link);
        std::os::unix::fs::symlink("/data/adb/ksud", resetprop_link)?;

        ensure_susfs_link();

        Ok(())
    }
}

#[cfg(target_os = "android")]
pub use android::*;

#[cfg(all(target_arch = "x86_64", target_os = "android"))]
#[derive(RustEmbed)]
#[folder = "bin/x86_64"]
struct Asset;

#[cfg(all(target_arch = "aarch64", target_os = "android"))]
#[derive(RustEmbed)]
#[folder = "bin/aarch64"]
struct Asset;

#[cfg(all(target_arch = "arm", target_os = "android"))]
#[derive(RustEmbed)]
#[folder = "bin/arm"]
struct Asset;

// A 32-bit ksud can run on a 64-bit kernel (uname machine "armv8l"); the
// loadable module must then be the aarch64 build, so embed those .ko files
// alongside the arm assets and pick by machine at runtime.
#[cfg(all(target_arch = "arm", target_os = "android"))]
#[derive(RustEmbed)]
#[folder = "bin/aarch64"]
#[include = "*.ko"]
struct AssetAarch64;

#[cfg(all(target_arch = "arm", target_os = "android"))]
fn use_arm64_ko() -> bool {
    rustix::system::uname().machine().to_bytes() == b"armv8l"
}

#[cfg(all(target_arch = "riscv64", target_os = "android"))]
#[derive(RustEmbed)]
#[folder = "bin/riscv64"]
struct Asset;

// If not Android, ie. macos, linux, windows, include all architectures.
#[cfg(not(target_os = "android"))]
#[derive(RustEmbed)]
#[folder = "bin"]
struct Asset;

fn get_embedded(name: &str) -> Option<rust_embed::EmbeddedFile> {
    #[cfg(all(target_arch = "arm", target_os = "android"))]
    if name.ends_with(".ko") && use_arm64_ko() {
        return AssetAarch64::get(name);
    }
    Asset::get(name)
}

#[allow(unused)]
pub fn get_asset_data(name: &str) -> Result<std::borrow::Cow<'static, [u8]>> {
    let asset = get_embedded(name).ok_or_else(|| anyhow::anyhow!("asset not found: {name}"))?;
    Ok(asset.data)
}

pub fn get_asset(name: &str) -> Result<Box<dyn AsRef<[u8]>>> {
    let asset = get_embedded(name).ok_or_else(|| anyhow::anyhow!("asset not found: {name}"))?;
    Ok(Box::new(asset.data))
}

pub fn list_supported_kmi() -> std::vec::Vec<std::string::String> {
    let mut list = Vec::new();
    let assets = <Asset as RustEmbed>::iter();
    #[cfg(all(target_arch = "arm", target_os = "android"))]
    let assets = if use_arm64_ko() {
        <AssetAarch64 as RustEmbed>::iter()
    } else {
        assets
    };
    for file in assets {
        // kmi_name = "xxx_kernelsu.ko"
        if let Some(kmi) = file.strip_suffix("_kernelsu.ko") {
            list.push(kmi.to_string());
        }
    }
    list
}
