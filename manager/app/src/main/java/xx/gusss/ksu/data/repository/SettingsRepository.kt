package xx.gusss.ksu.data.repository

interface SettingsRepository {
    var uiMode: String
    var checkUpdate: Boolean
    var checkModuleUpdate: Boolean
    var themeMode: Int
    var miuixMonet: Boolean
    var miuixPureBlack: Boolean
    var keyColor: Int
    var colorStyle: String
    var colorSpec: String
    var enablePredictiveBack: Boolean
    var enableSwipeDismiss: Boolean
    var pagerInterceptionMode: Int
    var enableBlur: Boolean
    var enableFloatingBottomBar: Boolean
    var enableNavigationBadge: Boolean
    var navigationRailExpanded: Boolean
    var pageScale: Float
    var moduleDescriptionMaxLines: Int
    /** Import timestamp of the custom background image; 0 means none set. */
    var customBackgroundVersion: Long
    var customBackgroundBlur: Float
    var customBackgroundDim: Float
    /** Card glass alpha over the custom background; see GlassColors. */
    var customBackgroundGlassOpacity: Float
    /** Accent seed color derived from the background image; 0 means none. */
    var customBackgroundAccent: Int
    var enableWebDebugging: Boolean
    var moduleSortEnabledFirst: Boolean
    var moduleSortActionFirst: Boolean
    /** Name of the [xx.gusss.ksu.ui.screen.modulerepo.RepoSort] entry. */
    var moduleRepoSortOrder: String
    var superuserShowSystemApps: Boolean
    var superuserShowOnlyPrimaryUserApps: Boolean
    var superuserSortOption: Int
    var suLogFilters: Set<String>?
    var autoJailbreak: Boolean
    /** BCP-47 tag chosen in-app; empty follows the system locale. */
    var appLanguage: String
    var alternateIcon: Boolean
    var simpleMode: Boolean
    var homeCardIcons: Boolean
    /** Progressive blur radius in dp for bars that support it. */
    var progressiveBlurRadius: Float
    /** Umount paths added from the manager, as "path|flags" entries. */
    var umountPaths: Set<String>
    var useSoftReboot: Boolean
    var modulePreflashInspection: Boolean
    val intentToken: String

    suspend fun getSuCompatStatus(): String
    suspend fun getSuCompatPersistValue(): Long?
    fun isSuEnabled(): Boolean
    fun setSuEnabled(enabled: Boolean): Boolean
    fun setSuCompatModePref(mode: Int)
    fun getSuCompatModePref(): Int

    suspend fun getKernelUmountStatus(): String
    fun isKernelUmountEnabled(): Boolean
    fun setKernelUmountEnabled(enabled: Boolean): Boolean

    suspend fun getSelinuxHideStatus(): String
    fun isSelinuxHideEnabled(): Boolean
    fun setSelinuxHideEnabled(enabled: Boolean): Int

    suspend fun getSulogStatus(): String
    suspend fun getSulogPersistValue(): Long?
    suspend fun getSulogValue(): Long?
    fun setSulogEnabled(enabled: Boolean): Boolean

    suspend fun getAdbRootStatus(): String
    suspend fun getAdbRootPersistValue(): Long?
    suspend fun getAdbRootValue(): Long?
    fun setAdbRootEnabled(enabled: Boolean): Boolean

    suspend fun getBootHideStatus(): String
    fun setBootHideEnabled(enabled: Boolean): Boolean

    suspend fun getUtsViewStatus(): String
    fun setUtsViewEnabled(enabled: Boolean): Boolean

    suspend fun getMountViewFilterStatus(): String
    suspend fun getMountViewFilterPersistValue(): Long?
    suspend fun getMountViewFilterValue(): Long?
    fun setMountViewFilterEnabled(enabled: Boolean): Boolean

    suspend fun getShellSuAdbOnlyStatus(): String
    suspend fun getShellSuAdbOnlyPersistValue(): Long?
    suspend fun getShellSuAdbOnlyValue(): Long?
    fun setShellSuAdbOnlyEnabled(enabled: Boolean): Boolean

    fun isDefaultUmountModules(): Boolean
    fun setDefaultUmountModules(enabled: Boolean): Boolean

    fun isLkmMode(): Boolean

    fun execKsudFeatureSave()
}
