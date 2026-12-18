use anyhow::{Context, Ok, Result};
use clap::Parser;
use std::path::PathBuf;

use android_logger::Config;
use log::{LevelFilter, error, info};

use crate::boot_patch::{BootPatchArgs, BootRestoreArgs};
use crate::lkm_image::BootPatchV2Args;
use crate::module::regenerate_preinit;
use crate::{
    apk_sign, assets, debug, defs, init_event, ksu_uapi, ksucalls, module, module_config, sulog,
    utils,
};

/// KernelSU userspace cli
#[derive(Parser, Debug)]
#[command(author, version = defs::FULL_VERSION, about, long_about = None)]
struct Args {
    #[command(subcommand)]
    command: Commands,
}

#[derive(clap::Subcommand, Debug)]
enum Commands {
    /// Flash an AnyKernel3 ZIP (writes the boot image)
    #[command(name = "anykernel3")]
    AnyKernel3 {
        /// AnyKernel3 ZIP file path
        zip: PathBuf,

        /// Select A/B slot for flashing
        #[arg(long, value_enum)]
        slot: Option<crate::anykernel3::Slot>,
    },

    /// Manage KernelSU modules
    Module {
        #[command(subcommand)]
        command: Module,
    },

    /// Trigger `post-fs-data` event
    PostFsData,

    /// Trigger `service` event
    Services,

    /// Run sulog reader daemon. Not for user. Use `ksud debug sulogd` to launch daemon.
    #[command(hide = true)]
    Sulogd,

    /// Trigger `boot-complete` event
    BootCompleted,

    /// Load kernelsu.ko and execute late-load stage scripts
    LateLoad {
        /// Use adb root to execute late-load for jailbreaking by Magica
        #[arg(long, default_missing_value = "5555", num_args = 0..=1)]
        magica: Option<u16>,

        /// Kernel module path. Defaults to the embedded module for the detected KMI
        #[arg(long)]
        module: Option<PathBuf>,

        /// Pass allow_shell=1 when loading kernelsu.ko
        #[arg(long)]
        allow_shell: bool,

        /// Restore adb properties after magica late-load
        #[arg(long)]
        post_magica: bool,

        /// Specify kernel KMI version instead of auto-detection
        #[arg(long)]
        kmi: Option<String>,

        /// manager package name
        #[arg(long, default_value_t = String::from(defs::DEFAULT_PACKAGE_NAME))]
        package_name: String,
    },

    /// Emulate system reboot
    SoftReboot,

    /// Load a kernel module with kallsyms access
    Insmod {
        /// kernel module path
        module: PathBuf,
        /// module load parameters (e.g. key=val key2=val2)
        #[arg(trailing_var_arg = true, allow_hyphen_values = true, num_args = 0..)]
        params: Vec<String>,
    },

    /// Install KernelSU userspace component to system
    Install {
        #[arg(long, default_value = None)]
        libadbroot: Option<PathBuf>,

        #[arg(long, default_value = None)]
        data_path: Option<PathBuf>,
    },

    /// Unload KernelSU kernel module (LKM Only)
    Unload,

    /// Uninstall KernelSU modules and itself(LKM Only)
    Uninstall {
        #[arg(long, default_value_t = String::from(defs::DEFAULT_PACKAGE_NAME))]
        package_name: String,
    },

    /// SELinux policy Patch tool
    Sepolicy {
        #[command(subcommand)]
        command: Sepolicy,
    },

    /// Manage App Profiles
    Profile {
        #[command(subcommand)]
        command: Profile,
    },

    /// Manage kernel features
    Feature {
        #[command(subcommand)]
        command: Feature,
    },

    /// Manage the selinux_hide deny override list
    SelinuxHide {
        #[command(subcommand)]
        command: SelinuxHide,
    },

    /// Patch boot or init_boot images to apply KernelSU
    BootPatch(BootPatchArgs),

    /// Restore boot or init_boot images patched by KernelSU
    BootRestore(BootRestoreArgs),

    /// Patch KernelSU into a boot image
    ///
    /// Always operates on a boot image; never selects init_boot or vendor_boot.
    BootPatchV2(BootPatchV2Args),

    /// Show boot information
    BootInfo {
        #[command(subcommand)]
        command: BootInfo,
    },
    /// For developers
    Debug {
        #[command(subcommand)]
        command: Debug,
    },
    /// Kernel interface
    Kernel {
        #[command(subcommand)]
        command: Kernel,
    },

    /// Manage persistent umount entries (re-applied at boot, applied live)
    UmountConfig {
        #[command(subcommand)]
        command: UmountConfigOp,
    },

    /// Resetprop - Magisk-compatible system property tool
    #[command(disable_help_flag = true)]
    Resetprop {
        /// Arguments passed to resetprop
        #[arg(trailing_var_arg = true, allow_hyphen_values = true, num_args = 0..)]
        args: Vec<String>,
    },

    /// Manage initrc injection
    Initrc {
        #[command(subcommand)]
        command: Initrc,
    },

    /// KTune: thermal / charging / scheduler / cgroup / network / memory tuning
    Tuning {
        #[command(subcommand)]
        command: TuningCmd,
    },

    /// Manage SUSFS (configures the built-in kernel-side SUSFS, never installs it)
    Susfs {
        #[command(subcommand)]
        command: crate::susfs::Command,
    },
    #[command(name = "boot-hide", about = "Hide the bootloader unlock state")]
    BootHide {
        #[command(subcommand)]
        command: crate::boot_hide::Command,
    },
    /// Manage UTS View (spoof the uname values apps see)
    #[command(name = "uts")]
    UtsView {
        #[command(subcommand)]
        command: crate::uts_view::Command,
    },
}

#[derive(clap::Subcommand, Debug)]
enum BootInfo {
    /// show current kmi version
    CurrentKmi,

    /// show supported kmi versions
    SupportedKmis,

    /// check if device is A/B capable
    IsAbDevice,

    /// show auto-selected boot partition name
    DefaultPartition,

    /// list available partitions for current or OTA toggled slot
    AvailablePartitions,

    /// show slot suffix for current or OTA toggled slot
    SlotSuffix {
        /// toggle to another slot
        #[arg(short = 'u', long, default_value = "false")]
        ota: bool,
    },
}

#[derive(clap::Subcommand, Debug)]
enum Debug {
    /// Set the manager app, kernel CONFIG_KSU_DEBUG should be enabled.
    SetManager {
        /// manager package name
        #[arg(default_value_t = String::from(defs::DEFAULT_PACKAGE_NAME))]
        apk: String,
    },

    /// Get apk size and hash
    GetSign {
        /// apk path
        apk: String,
    },

    /// Root Shell
    Su {
        /// switch to global mount namespace
        #[arg(short, long, default_value = "false")]
        global_mnt: bool,
    },

    /// Get kernel version
    Version,

    /// For testing
    Test,

    /// Extract an embedded binary to a specified path
    ExtractBinary {
        /// binary name (e.g. busybox, resetprop, bootctl)
        name: String,
        /// destination file path
        path: PathBuf,
    },

    /// Process mark management (legacy; mark/unmark/refresh unsupported on kernels without tracepoint marking)
    Mark {
        #[command(subcommand)]
        command: MarkCommand,
    },

    /// Launch sulogd daemon manually
    Sulogd,

    /// Get kernel info
    Info,

    /// Print default package name
    Package,
}

#[derive(clap::Subcommand, Debug)]
enum MarkCommand {
    /// Get legacy mark proxy result for a process
    Get {
        /// target pid (must be > 0)
        #[arg(default_value = "0")]
        pid: i32,
    },

    /// Mark a process (unsupported on kernels without tracepoint marking)
    Mark {
        /// target pid (0 for all processes, where supported)
        #[arg(default_value = "0")]
        pid: i32,
    },

    /// Unmark a process (unsupported on kernels without tracepoint marking)
    Unmark {
        /// target pid (0 for all processes, where supported)
        #[arg(default_value = "0")]
        pid: i32,
    },

    /// Refresh mark for all running processes (unsupported on kernels without tracepoint marking)
    Refresh,
}

#[derive(clap::Subcommand, Debug)]
enum Sepolicy {
    /// Patch sepolicy
    Patch {
        /// sepolicy statements
        sepolicy: String,
    },

    /// Apply sepolicy from file
    Apply {
        /// sepolicy file path
        file: String,
    },

    /// Check if sepolicy statement is supported/valid
    Check {
        /// sepolicy statements
        sepolicy: String,
    },
}

#[derive(clap::Subcommand, Debug)]
enum Module {
    /// Install module <ZIP>
    Install {
        /// module zip file path
        zip: String,
    },

    /// Undo module uninstall mark <id>
    UndoUninstall {
        /// module id
        id: String,
    },

    /// Uninstall module <id>
    Uninstall {
        /// module id
        id: String,
    },

    /// enable module <id>
    Enable {
        /// module id
        id: String,
    },

    /// disable module <id>
    Disable {
        // module id
        id: String,
    },

    /// run action for module <id>
    Action {
        // module id
        id: String,
    },

    /// list all modules
    List,

    /// preinit actions run before SELinux policy is loaded
    Preinit {
        #[command(subcommand)]
        command: PreinitCmd,
    },

    /// manage module configuration
    Config {
        /// target internal module name (resolved as internal.<name>)
        #[arg(long)]
        internal: Option<String>,
        #[command(subcommand)]
        command: ModuleConfigCmd,
    },
}

#[derive(clap::Subcommand, Debug)]
enum PreinitCmd {
    /// show per-module preinit state for the next boot
    Status,
    /// re-enable preinit after it was disabled by repeated failed boots
    Reset,
}

#[derive(clap::Subcommand, Debug)]
enum ModuleConfigCmd {
    /// Get a config value
    Get {
        /// config key
        key: String,
    },

    /// Set a config value
    Set {
        /// config key
        key: String,
        /// config value (omit to read from stdin)
        value: Option<String>,
        /// read value from stdin (default if value not provided)
        #[arg(long)]
        stdin: bool,
        /// use temporary config (cleared on reboot)
        #[arg(short, long)]
        temp: bool,
    },

    /// List all config entries
    List,

    /// Delete a config entry
    Delete {
        /// config key
        key: String,
        /// delete from temporary config
        #[arg(short, long)]
        temp: bool,
    },

    /// Clear all config entries
    Clear {
        /// clear temporary config
        #[arg(short, long)]
        temp: bool,
    },
}

#[derive(clap::Subcommand, Debug)]
enum Profile {
    /// get root profile's selinux policy of <package-name>
    GetSepolicy {
        /// package name
        package: String,
    },

    /// set root profile's selinux policy of <package-name> to <profile>
    SetSepolicy {
        /// package name
        package: String,
        /// policy statements
        policy: String,
    },

    /// get template of <id>
    GetTemplate {
        /// template id
        id: String,
    },

    /// set template of <id> to <template string>
    SetTemplate {
        /// template id
        id: String,
        /// template string
        template: String,
    },

    /// delete template of <id>
    DeleteTemplate {
        /// template id
        id: String,
    },

    /// list all templates
    ListTemplates,
}

#[derive(clap::Subcommand, Debug)]
enum Feature {
    /// Get feature value and support status
    Get {
        /// Feature ID or name (su_compat, kernel_umount, sulog, adb_root, selinux_hide, shell_su_adb_only)
        id: String,
        /// Read from config file
        #[arg(long, default_value_t = false)]
        config: bool,
    },

    /// Set feature value
    Set {
        /// Feature ID or name
        id: String,
        /// Feature value (0=disable, 1=enable)
        value: u64,
    },

    /// List all available features
    List,

    /// Check feature status (supported/unsupported/managed/forced)
    Check {
        /// Feature ID or name (su_compat, kernel_umount, sulog, adb_root, selinux_hide, shell_su_adb_only)
        id: String,
    },

    /// Load configuration from file and apply to kernel
    Load,

    /// Save current kernel feature states to file
    Save,
}

#[derive(clap::Subcommand, Debug)]
#[allow(clippy::enum_variant_names)] // CLI surface is deny-{add,remove,list,clear,apply}
enum SelinuxHide {
    /// Add an edge to the deny override list and apply it
    DenyAdd {
        /// source type, e.g. system_server
        stype: String,
        /// target type, e.g. system_server
        ttype: String,
        /// object class, e.g. process
        class: String,
        /// permission, e.g. execmem
        perm: String,
    },

    /// Remove an edge from the deny override list and apply it
    DenyRemove {
        /// source type
        stype: String,
        /// target type
        ttype: String,
        /// object class
        class: String,
        /// permission
        perm: String,
    },

    /// Print the deny override list
    DenyList,

    /// Clear the deny override list and apply it
    DenyClear,

    /// Send the stored deny override list to the kernel
    DenyApply,
}

#[derive(clap::Subcommand, Debug)]
enum Kernel {
    /// Nuke ext4 sysfs
    NukeExt4Sysfs {
        /// mount point
        mnt: String,
    },
    /// Manage umount list
    Umount {
        #[command(subcommand)]
        command: UmountOp,
    },
    /// Notify that module is mounted
    NotifyModuleMounted,
}

#[derive(clap::Subcommand, Debug)]
enum UmountOp {
    /// Add mount point to umount list
    Add {
        /// mount point path
        mnt: String,
        /// umount flags (default: 0, MNT_DETACH: 2)
        #[arg(short, long, default_value = "0")]
        flags: u32,
    },
    /// Delete mount point from umount list
    Del {
        /// mount point path
        mnt: String,
    },
    /// Wipe all entries from umount list
    Wipe,
    /// List all entries in the kernel umount list (JSON array of paths)
    List,
}

#[derive(clap::Subcommand, Debug)]
enum UmountConfigOp {
    /// Add a persistent umount entry and apply it now
    Add {
        /// mount point path
        mnt: String,
        /// umount flags (default: 0, MNT_DETACH: 2)
        #[arg(short, long, default_value = "0")]
        flags: u32,
    },
    /// Delete a persistent umount entry and remove it now
    Del {
        /// mount point path
        mnt: String,
    },
    /// Clear all persistent umount entries and remove them now
    Clear,
    /// List all persistent umount entries (JSON)
    List,
}

#[derive(clap::Subcommand, Debug)]
enum Initrc {
    /// Regenerate preinit rc file and preinit dirs
    Refresh,
}

#[derive(clap::Subcommand, Debug)]
enum TuningCmd {
    /// Show current tuning status (key=value lines)
    Status,

    /// List supported thermal profiles
    List,

    /// Apply a thermal profile (Disabled/Extreme need --confirm-dangerous)
    Thermal {
        /// profile index (see `ksud tuning list`)
        index: i32,
        /// confirm applying a dangerous profile (Disabled or Extreme)
        #[arg(long)]
        confirm_dangerous: bool,
    },

    /// Per-app thermal: map an app UID to a thermal profile
    AppThermal {
        /// app UID
        uid: u32,
        /// profile index (see `ksud tuning list`)
        index: i32,
        /// confirm mapping to a dangerous profile (Disabled or Extreme)
        #[arg(long)]
        confirm_dangerous: bool,
    },

    /// Per-app thermal: remove an app mapping
    AppThermalRemove {
        /// app UID
        uid: u32,
    },

    /// Per-app thermal: clear every mapping
    AppThermalClear,

    /// Per-app thermal: list mappings as uid=index
    AppThermalList,

    /// Run the thermal / charge-limit watcher (internal daemon)
    #[command(hide = true)]
    Watch,

    /// Charging: set the battery percentage at which charging stops (70-100)
    ChargeLimit { percent: i32 },

    /// Charging: enable (1) or disable (0) the percentage-based charge limit
    ChargeLimitToggle { value: u8 },

    /// Charging: toggle sysfs writable mode (1=0644, 0=0444)
    ChargeWritable { value: u8 },

    /// Charging: set the constant charge current in microamps (capped at
    /// the device default when readable, else a 5 A hard cap)
    ChargeCurrent { ua: u64 },

    /// Enable (1) or disable (0) bypass charging
    Bypass {
        /// 1 to enable, 0 to disable
        value: u8,
    },

    /// Toggle DVFS headroom (0 = enable, 1 = disable)
    SchedSkipHeadroom { value: u8 },

    /// Toggle PELT multiplier (0 = disable, 1 = enable)
    SchedPeltMultiplier { value: u8 },

    /// Toggle DVFS headroom scaling (0 = off, 1 = on)
    SchedHrScaling { value: u8 },

    /// Little cores scaling (-50..100)
    SchedBoostHrLp {
        #[arg(allow_negative_numbers = true)]
        value: i32,
    },

    /// Perf cores scaling (-50..100)
    SchedBoostHrBig {
        #[arg(allow_negative_numbers = true)]
        value: i32,
    },

    /// Prime core scaling (-50..30)
    SchedBoostHrPrime {
        #[arg(allow_negative_numbers = true)]
        value: i32,
    },

    /// Set a cgroup tunable (uclamp keys need --allow-uclamp-override)
    Cgroup {
        /// background | top-app | foreground
        name: String,
        /// uclamp_min | uclamp_max | shares
        key: String,
        value: i32,
        /// opt in to overriding UCLAMP_ASSIST/task_profiles uclamp values
        #[arg(long)]
        allow_uclamp_override: bool,
    },

    /// Enable (1) or disable (0) restoring tuning values across reboots
    /// (default: disabled)
    Persist { value: u8 },

    /// Enable (1) or disable (0) also restoring dangerous entries at boot
    /// (Disabled/Extreme thermal, cgroup uclamp, zRAM; default: disabled)
    PersistDangerous {
        value: u8,
        /// confirm persisting dangerous tuning settings
        #[arg(long)]
        confirm_dangerous: bool,
    },

    /// Set TCP Congestion Algorithm
    TcpCongestion { value: String },

    /// Set Queueing Discipline
    Qdisc { value: String },

    /// Memory: Set swappiness (0-100)
    Swappiness { value: i32 },
    /// Memory: Set vfs_cache_pressure
    VfsCache { value: i32 },
    /// Memory: Set kcompressd
    Kcompressd { value: i32 },
    /// Memory: Enable/disable MGLRU (1/0)
    Mglru { value: u8 },
    /// Memory: Set MGLRU min_ttl_ms
    MglruTtl { value: i32 },

    /// zRAM: set size in GB (0 = auto, 2, 3, 4, 6, 8; live resize needs
    /// --confirm-dangerous)
    ZramSize {
        gb: u64,
        /// confirm reconfiguring live swap (swapoff + reset)
        #[arg(long)]
        confirm_dangerous: bool,
    },

    /// zRAM: set compression algorithm (live change needs
    /// --confirm-dangerous)
    ZramAlgorithm {
        algorithm: String,
        /// confirm reconfiguring live swap (swapoff + reset)
        #[arg(long)]
        confirm_dangerous: bool,
    },

    /// Reapply the persisted tuning settings (only when persist is on)
    Apply,
}

pub fn run() -> Result<()> {
    android_logger::init_once(
        Config::default()
            .with_max_level(crate::debug_select!(LevelFilter::Trace, LevelFilter::Info))
            .with_tag("KernelSU"),
    );

    ksucalls::setup_sigsys_handler();

    // the kernel executes su with argv[0] = "su" and replace it with us
    let arg0 = std::env::args().next().unwrap_or_default();
    if arg0 == "su" || arg0.ends_with("/su") {
        return crate::su::root_shell();
    }

    if arg0.ends_with("resetprop") {
        let all_args: Vec<String> = std::env::args().collect();
        crate::resetprop::resetprop_main(&all_args)
    }

    // module scripts call the classic ksu_susfs tool name
    if arg0.ends_with("ksu_susfs") {
        let all_args: Vec<String> = std::env::args().collect();
        return crate::susfs::run_compat(&all_args);
    }

    let cli = Args::parse();

    log::info!("command: {:?}", cli.command);

    let result = match cli.command {
        Commands::AnyKernel3 { zip, slot } => crate::anykernel3::flash(&zip, slot),
        Commands::PostFsData => init_event::on_post_fs_data(),
        Commands::BootCompleted => {
            init_event::on_boot_completed();
            Ok(())
        }

        Commands::SoftReboot => crate::soft_reboot::soft_reboot(),

        Commands::Insmod { module, params } => debug::insmod(&module, &params),

        Commands::Module { command } => {
            utils::switch_mnt_ns(1)?;
            match command {
                Module::Install { zip } => module::install_module(&zip),
                Module::UndoUninstall { id } => module::undo_uninstall_module(&id),
                Module::Uninstall { id } => module::uninstall_module(&id),
                Module::Enable { id } => module::enable_module(&id),
                Module::Disable { id } => module::disable_module(&id),
                Module::Action { id } => module::run_action(&id),
                Module::List => module::list_modules(),
                Module::Preinit { command } => match command {
                    PreinitCmd::Status => {
                        crate::preinit::print_status();
                        Ok(())
                    }
                    PreinitCmd::Reset => crate::preinit::reset_bootcount(),
                },
                Module::Config { internal, command } => {
                    let module_id = match internal {
                        Some(internal_name) => format!("internal.{internal_name}"),
                        None => std::env::var("KSU_MODULE").map_err(|_| {
                            anyhow::anyhow!(
                                "This command must be run in the context of a module or passed --internal <name>"
                            )
                        })?,
                    };
                    crate::module::validate_module_id(&module_id)?;

                    match command {
                        ModuleConfigCmd::Get { key } => {
                            // Use merge_configs to respect priority (temp overrides persist)
                            let config = module_config::merge_configs(&module_id)?;
                            match config.get(&key) {
                                Some(value) => {
                                    println!("{value}");
                                    Ok(())
                                }
                                None => anyhow::bail!("Key '{key}' not found"),
                            }
                        }
                        ModuleConfigCmd::Set {
                            key,
                            value,
                            stdin,
                            temp,
                        } => {
                            // Validate key at CLI layer for better user experience
                            module_config::validate_config_key(&key)?;

                            // Read value from stdin or argument
                            let value_str = match value {
                                Some(v) if !stdin => v,
                                _ => {
                                    // Read from stdin
                                    use std::io::Read;
                                    let mut buffer = String::new();
                                    std::io::stdin()
                                        .read_to_string(&mut buffer)
                                        .context("Failed to read from stdin")?;
                                    buffer
                                }
                            };

                            // Validate value
                            module_config::validate_config_value(&value_str)?;

                            let config_type = if temp {
                                module_config::ConfigType::Temp
                            } else {
                                module_config::ConfigType::Persist
                            };
                            module_config::set_config_value(
                                &module_id,
                                &key,
                                &value_str,
                                config_type,
                            )
                        }
                        ModuleConfigCmd::List => {
                            let config = module_config::merge_configs(&module_id)?;
                            if config.is_empty() {
                                println!("No config entries found");
                            } else {
                                for (key, value) in config {
                                    println!("{key}={value}");
                                }
                            }
                            Ok(())
                        }
                        ModuleConfigCmd::Delete { key, temp } => {
                            let config_type = if temp {
                                module_config::ConfigType::Temp
                            } else {
                                module_config::ConfigType::Persist
                            };
                            module_config::delete_config_value(&module_id, &key, config_type)
                        }
                        ModuleConfigCmd::Clear { temp } => {
                            let config_type = if temp {
                                module_config::ConfigType::Temp
                            } else {
                                module_config::ConfigType::Persist
                            };
                            module_config::clear_config(&module_id, config_type)
                        }
                    }
                }
            }
        }
        Commands::Install {
            libadbroot,
            data_path,
        } => utils::install(libadbroot, data_path),
        Commands::Unload => crate::unload::unload(),
        Commands::Uninstall { package_name } => utils::uninstall(&package_name),
        Commands::Sepolicy { command } => match command {
            Sepolicy::Patch { sepolicy } => crate::sepolicy::live_patch(&sepolicy),
            Sepolicy::Apply { file } => crate::sepolicy::apply_file(file),
            Sepolicy::Check { sepolicy } => crate::sepolicy::check_rule(&sepolicy),
        },
        Commands::LateLoad {
            magica,
            module,
            allow_shell,
            post_magica,
            kmi,
            package_name,
        } => {
            if let Some(port) = magica {
                return crate::magica::run(port, &package_name, allow_shell, module.as_deref())
                    .map_err(|e| {
                        error!("Error running magica: {e}");
                        e
                    });
            }
            let result = crate::late_load::run(&package_name, kmi, allow_shell, module.as_deref());
            if post_magica {
                info!("Restoring adb properties (post-magica cleanup)...");
                if let Err(e) = crate::magica::disable_adb_root() {
                    error!("disable adb root failed: {e}");
                }
            }
            result
        }
        Commands::Services => {
            if ksucalls::get_version() <= 0 {
                info!("KernelSU not available, exiting services");
                std::process::exit(0);
            }
            init_event::on_services();
            Ok(())
        }
        Commands::Sulogd => sulog::run_sulogd(),
        Commands::Profile { command } => match command {
            Profile::GetSepolicy { package } => crate::profile::get_sepolicy(&package),
            Profile::SetSepolicy { package, policy } => {
                crate::profile::set_sepolicy(&package, policy)
            }
            Profile::GetTemplate { id } => crate::profile::get_template(&id),
            Profile::SetTemplate { id, template } => crate::profile::set_template(&id, template),
            Profile::DeleteTemplate { id } => crate::profile::delete_template(&id),
            Profile::ListTemplates => crate::profile::list_templates(),
        },

        Commands::Feature { command } => match command {
            Feature::Get { id, config } => {
                if config {
                    crate::feature::get_feature_config(&id)
                } else {
                    crate::feature::get_feature(&id)
                }
            }
            Feature::Set { id, value } => crate::feature::set_feature(&id, value),
            Feature::List => {
                crate::feature::list_features();
                Ok(())
            }
            Feature::Check { id } => crate::feature::check_feature(&id),
            Feature::Load => crate::feature::load_config_and_apply(),
            Feature::Save => crate::feature::save_config(),
        },

        Commands::SelinuxHide { command } => match command {
            SelinuxHide::DenyAdd {
                stype,
                ttype,
                class,
                perm,
            } => crate::selinux_hide::deny_add(&stype, &ttype, &class, &perm),
            SelinuxHide::DenyRemove {
                stype,
                ttype,
                class,
                perm,
            } => crate::selinux_hide::deny_remove(&stype, &ttype, &class, &perm),
            SelinuxHide::DenyList => crate::selinux_hide::deny_list(),
            SelinuxHide::DenyClear => crate::selinux_hide::deny_clear(),
            SelinuxHide::DenyApply => crate::selinux_hide::deny_apply(),
        },

        Commands::Debug { command } => match command {
            Debug::SetManager { apk } => debug::set_manager(&apk),
            Debug::GetSign { apk } => {
                let sign = apk_sign::get_apk_signature(&apk)?;
                println!("size: {:#x}, hash: {}", sign.0, sign.1);
                Ok(())
            }
            Debug::Version => {
                println!("Kernel Version: {}", ksucalls::get_version());
                Ok(())
            }
            Debug::Su { global_mnt } => crate::su::grant_root(global_mnt),
            Debug::Test => assets::ensure_binaries(false),
            Debug::ExtractBinary { name, path } => {
                let data = assets::get_asset_data(&name)?;
                utils::ensure_binary(&path, &data, false)
            }
            Debug::Mark { command } => match command {
                MarkCommand::Get { pid } => debug::mark_get(pid),
                MarkCommand::Mark { pid } => debug::mark_set(pid),
                MarkCommand::Unmark { pid } => debug::mark_unset(pid),
                MarkCommand::Refresh => debug::mark_refresh(),
            },
            Debug::Sulogd => sulog::ensure_sulogd_running(),
            Debug::Info => {
                let info = ksucalls::get_info();
                println!("version: {}", info.version);
                println!("flags: 0x{:x}", info.flags);
                println!("uapi_version: {}", info.uapi_version);
                println!("features: 0x{:x}", info.features);
                println!("lkm: {}", ksucalls::is_lkm());
                println!(
                    "bundled: {}",
                    (info.flags & ksu_uapi::KSU_GET_INFO_FLAG_BUNDLED) != 0
                );
                println!("late_load: {}", ksucalls::is_late_load());
                println!("runtime_mode: {}", ksucalls::runtime_mode());
                println!(
                    "pr_build: {}",
                    (info.flags & ksu_uapi::KSU_GET_INFO_FLAG_PR_BUILD) != 0
                );
                Ok(())
            }
            Debug::Package => {
                println!("{}", defs::DEFAULT_PACKAGE_NAME);
                Ok(())
            }
        },

        Commands::BootPatch(boot_patch) => crate::boot_patch::patch(boot_patch),

        Commands::BootInfo { command } => match command {
            BootInfo::CurrentKmi => {
                let kmi = crate::boot_patch::get_current_kmi()?;
                println!("{kmi}");
                // return here to avoid printing the error message
                return Ok(());
            }
            BootInfo::SupportedKmis => {
                let kmi = crate::assets::list_supported_kmi();
                for kmi in &kmi {
                    println!("{kmi}");
                }
                return Ok(());
            }
            BootInfo::IsAbDevice => {
                let val = crate::utils::getprop("ro.build.ab_update")
                    .unwrap_or_else(|| String::from("false"));
                let is_ab = val.trim().to_lowercase() == "true";
                println!("{}", if is_ab { "true" } else { "false" });
                return Ok(());
            }
            BootInfo::DefaultPartition => {
                let kmi = crate::boot_patch::get_current_kmi().unwrap_or_else(|_| String::new());
                let name = crate::boot_patch::choose_boot_partition(&kmi, false, &None);
                println!("{name}");
                return Ok(());
            }
            BootInfo::SlotSuffix { ota } => {
                let suffix = crate::boot_patch::get_slot_suffix(ota);
                println!("{suffix}");
                return Ok(());
            }
            BootInfo::AvailablePartitions => {
                let parts = crate::boot_patch::list_available_partitions();
                for p in &parts {
                    println!("{p}");
                }
                return Ok(());
            }
        },
        Commands::BootRestore(boot_restore) => crate::boot_patch::restore(boot_restore),
        Commands::BootPatchV2(patch) => crate::lkm_image::patch_boot(&patch),
        Commands::Resetprop { args } => {
            let mut full_args = vec!["resetprop".to_string()];
            full_args.extend(args);
            crate::resetprop::resetprop_main(&full_args)
        }

        Commands::Kernel { command } => match command {
            Kernel::NukeExt4Sysfs { mnt } => ksucalls::nuke_ext4_sysfs(&mnt),
            Kernel::Umount { command } => match command {
                UmountOp::Add { mnt, flags } => ksucalls::umount_list_add(&mnt, flags),
                UmountOp::Del { mnt } => ksucalls::umount_list_del(&mnt),
                UmountOp::Wipe => ksucalls::umount_list_wipe(),
                UmountOp::List => {
                    let list = ksucalls::umount_list_list()?;
                    println!("{}", serde_json::to_string(&list)?);
                    Ok(())
                }
            },
            Kernel::NotifyModuleMounted => {
                ksucalls::report_module_mounted();
                Ok(())
            }
        },
        Commands::UmountConfig { command } => match command {
            UmountConfigOp::Add { mnt, flags } => crate::umount_config::add_umount(&mnt, flags),
            UmountConfigOp::Del { mnt } => crate::umount_config::del_umount(&mnt),
            UmountConfigOp::Clear => crate::umount_config::clear_umount(),
            UmountConfigOp::List => crate::umount_config::list_umount(),
        },
        Commands::Susfs { command } => crate::susfs::run(command),
        Commands::BootHide { command } => crate::boot_hide::run(&command),
        Commands::UtsView { command } => crate::uts_view::run(&command),
        Commands::Initrc { command } => match command {
            Initrc::Refresh => regenerate_preinit(),
        },
        Commands::Tuning { command } => match command {
            TuningCmd::Status => {
                crate::tuning::print_status();
                Ok(())
            }
            TuningCmd::List => {
                crate::tuning::print_profiles();
                Ok(())
            }
            TuningCmd::Thermal {
                index,
                confirm_dangerous,
            } => crate::tuning::set_thermal(index, confirm_dangerous),
            TuningCmd::AppThermal {
                uid,
                index,
                confirm_dangerous,
            } => crate::tuning::set_app_thermal(uid, index, confirm_dangerous),
            TuningCmd::AppThermalRemove { uid } => crate::tuning::remove_app_thermal(uid),
            TuningCmd::AppThermalClear => crate::tuning::clear_app_thermals(),
            TuningCmd::AppThermalList => {
                crate::tuning::print_app_thermals();
                Ok(())
            }
            TuningCmd::Watch => crate::tuning::run_tuning_watch(),
            TuningCmd::ChargeLimit { percent } => crate::tuning::set_charge_limit(percent),
            TuningCmd::ChargeLimitToggle { value } => {
                crate::tuning::set_charge_limit_enabled(value != 0)
            }
            TuningCmd::ChargeWritable { value } => crate::tuning::set_charge_writable(value != 0),
            TuningCmd::ChargeCurrent { ua } => crate::tuning::set_charge_current(ua),
            TuningCmd::Bypass { value } => crate::tuning::set_bypass(value != 0),
            TuningCmd::SchedSkipHeadroom { value } => crate::tuning::set_sched_skip_headroom(value),
            TuningCmd::SchedPeltMultiplier { value } => {
                crate::tuning::set_sched_pelt_multiplier(value)
            }
            TuningCmd::SchedHrScaling { value } => crate::tuning::set_sched_hr_scaling(value),
            TuningCmd::SchedBoostHrLp { value } => crate::tuning::set_sched_boost_hr_lp(value),
            TuningCmd::SchedBoostHrBig { value } => crate::tuning::set_sched_boost_hr_big(value),
            TuningCmd::SchedBoostHrPrime { value } => {
                crate::tuning::set_sched_boost_hr_prime(value)
            }
            TuningCmd::Cgroup {
                name,
                key,
                value,
                allow_uclamp_override,
            } => crate::tuning::set_cgroup_value(&name, &key, value, allow_uclamp_override),
            TuningCmd::Persist { value } => crate::tuning::set_persist(value != 0),
            TuningCmd::PersistDangerous {
                value,
                confirm_dangerous,
            } => crate::tuning::set_persist_dangerous(value != 0, confirm_dangerous),
            TuningCmd::TcpCongestion { value } => crate::tuning::set_tcp_congestion(&value),
            TuningCmd::Qdisc { value } => crate::tuning::set_qdisc(&value),
            TuningCmd::Swappiness { value } => crate::tuning::set_swappiness(value),
            TuningCmd::VfsCache { value } => crate::tuning::set_vfs_cache_pressure(value),
            TuningCmd::Kcompressd { value } => crate::tuning::set_kcompressd(value),
            TuningCmd::Mglru { value } => crate::tuning::set_mglru(value != 0),
            TuningCmd::MglruTtl { value } => crate::tuning::set_mglru_ttl(value),
            TuningCmd::ZramSize {
                gb,
                confirm_dangerous,
            } => crate::tuning::set_zram_size(gb, confirm_dangerous),
            TuningCmd::ZramAlgorithm {
                algorithm,
                confirm_dangerous,
            } => crate::tuning::set_zram_algorithm(&algorithm, confirm_dangerous),
            TuningCmd::Apply => crate::tuning::apply_persisted(),
        },
    };

    if let Err(e) = &result {
        log::error!("Error: {e:?}");
    }
    result
}

#[cfg(test)]
mod tests {
    use super::{Args, Commands, TuningCmd};
    use clap::Parser;
    use std::path::PathBuf;

    #[test]
    fn late_load_accepts_explicit_module() {
        let args = Args::try_parse_from([
            "ksud",
            "late-load",
            "--module",
            "/data/local/tmp/custom_kernelsu.ko",
        ])
        .unwrap();

        match args.command {
            Commands::LateLoad { module, .. } => assert_eq!(
                module,
                Some(PathBuf::from("/data/local/tmp/custom_kernelsu.ko"))
            ),
            _ => panic!("expected late-load command"),
        }
    }

    #[test]
    fn tuning_guard_flags_parse() {
        let parse = |argv: &[&str]| {
            let args = Args::try_parse_from(argv).unwrap();
            let Commands::Tuning { command } = args.command else {
                panic!("expected tuning command");
            };
            command
        };
        assert!(matches!(
            parse(&["ksud", "tuning", "thermal", "0"]),
            TuningCmd::Thermal {
                index: 0,
                confirm_dangerous: false
            }
        ));
        assert!(matches!(
            parse(&["ksud", "tuning", "thermal", "2", "--confirm-dangerous"]),
            TuningCmd::Thermal {
                index: 2,
                confirm_dangerous: true
            }
        ));
        assert!(matches!(
            parse(&["ksud", "tuning", "sched-boost-hr-lp", "-50"]),
            TuningCmd::SchedBoostHrLp { value: -50 }
        ));
        assert!(matches!(
            parse(&[
                "ksud",
                "tuning",
                "cgroup",
                "top-app",
                "uclamp_min",
                "20",
                "--allow-uclamp-override"
            ]),
            TuningCmd::Cgroup {
                allow_uclamp_override: true,
                ..
            }
        ));
        assert!(matches!(
            parse(&["ksud", "tuning", "zram-size", "4"]),
            TuningCmd::ZramSize {
                gb: 4,
                confirm_dangerous: false
            }
        ));
    }

    #[test]
    fn late_load_keeps_embedded_module_as_default() {
        let args = Args::try_parse_from(["ksud", "late-load"]).unwrap();

        match args.command {
            Commands::LateLoad { module, .. } => assert_eq!(module, None),
            _ => panic!("expected late-load command"),
        }
    }

    #[test]
    fn magica_late_load_accepts_explicit_module() {
        let args = Args::try_parse_from([
            "ksud",
            "late-load",
            "--magica",
            "--module",
            "/data/local/tmp/custom_kernelsu.ko",
        ])
        .unwrap();

        match args.command {
            Commands::LateLoad { magica, module, .. } => {
                assert_eq!(magica, Some(5555));
                assert_eq!(
                    module,
                    Some(PathBuf::from("/data/local/tmp/custom_kernelsu.ko"))
                );
            }
            _ => panic!("expected late-load command"),
        }
    }
}
