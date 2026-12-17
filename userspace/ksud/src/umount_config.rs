//! Persistent kernel-umount configuration.
//!
//! `ksud kernel umount add` only changes the live kernel list, which is
//! empty again after a reboot. Entries managed here are stored in
//! `.umount` under the ksud working directory, re-applied at post-fs-data,
//! and also applied to the live kernel list immediately on every change
//! (add/delete/clear), so the persisted and live states do not drift apart
//! until the next boot.

use std::collections::BTreeMap;
use std::path::Path;

use anyhow::{Context, Result};
use log::{info, warn};
use serde_json::{Value, json};

use crate::{defs, ksucalls};

type Config = BTreeMap<String, u32>;

fn read_config() -> Result<Config> {
    let path = Path::new(defs::UMOUNT_CONFIG_PATH);
    if !path.exists() {
        return Ok(Config::new());
    }
    let text = std::fs::read_to_string(path)
        .with_context(|| format!("Read {}", defs::UMOUNT_CONFIG_PATH))?;
    if text.trim().is_empty() {
        return Ok(Config::new());
    }
    // A corrupt config is reported, not silently reset: wiping it would
    // drop entries the user still expects to be hidden after reboot.
    let value: Value = serde_json::from_str(&text).context("Parse umount config")?;
    let mut config = Config::new();
    if let Some(paths) = value.get("paths").and_then(Value::as_object) {
        for (path, flags) in paths {
            if let Some(flags) = flags.as_u64().and_then(|f| u32::try_from(f).ok()) {
                config.insert(path.clone(), flags);
            }
        }
    }
    Ok(config)
}

fn write_config(config: &Config) -> Result<()> {
    let dir = Path::new(defs::WORKING_DIR);
    std::fs::create_dir_all(dir).context("Create ksud working directory")?;
    let text = serde_json::to_string_pretty(&json!({ "paths": config }))
        .context("Encode umount config")?;
    let tmp = dir.join(".umount.tmp");
    std::fs::write(&tmp, text).context("Write umount config")?;
    std::fs::rename(&tmp, defs::UMOUNT_CONFIG_PATH).context("Install umount config")?;
    Ok(())
}

/// Add one entry to the live kernel list. An entry that is already there
/// (added by a module script, or a previous apply) is not an error.
fn apply_add_live(path: &str, flags: u32) -> Result<()> {
    match ksucalls::umount_list_add(path, flags) {
        Ok(()) => Ok(()),
        // ksuctl stringifies the errno; -EEXIST is the kernel's duplicate
        // answer from add_try_umount.
        Err(e) if format!("{e:#}").contains("os error 17") => Ok(()),
        Err(e) => Err(e),
    }
}

/// Re-apply every persisted entry at boot. Best effort per entry: one bad
/// path must not keep the rest from being hidden.
pub fn load_umount_config() {
    let config = match read_config() {
        Ok(config) => config,
        Err(e) => {
            warn!("load umount config failed: {e:#}");
            return;
        }
    };
    let mut count = 0;
    for (path, flags) in &config {
        match apply_add_live(path, *flags) {
            Ok(()) => count += 1,
            Err(e) => warn!("apply umount entry {path} failed: {e:#}"),
        }
    }
    if count > 0 {
        info!("loaded {count} umount entries from config");
    }
}

pub fn list_umount() -> Result<()> {
    let config = read_config()?;
    let output: Vec<Value> = config
        .iter()
        .map(|(path, flags)| json!({ "path": path, "flags": flags }))
        .collect();
    println!("{}", serde_json::to_string(&output)?);
    Ok(())
}

pub fn add_umount(path: &str, flags: u32) -> Result<()> {
    let mut config = read_config()?;
    config.insert(path.to_owned(), flags);
    write_config(&config)?;
    apply_add_live(path, flags)
        .with_context(|| format!("saved, but applying umount entry {path} live failed"))
}

pub fn del_umount(path: &str) -> Result<()> {
    let mut config = read_config()?;
    if config.remove(path).is_some() {
        write_config(&config)?;
    }
    ksucalls::umount_list_del(path)
        .with_context(|| format!("removed from config, but deleting {path} live failed"))
}

pub fn clear_umount() -> Result<()> {
    let config = read_config()?;
    write_config(&Config::new())?;
    // Delete only the entries this config owned. A kernel-list wipe would
    // also drop entries other tools added for this boot.
    let mut result = Ok(());
    for path in config.keys() {
        if let Err(e) = ksucalls::umount_list_del(path) {
            warn!("delete umount entry {path} live failed: {e:#}");
            result = Err(e);
        }
    }
    result.context("config cleared, but deleting some entries live failed")
}
