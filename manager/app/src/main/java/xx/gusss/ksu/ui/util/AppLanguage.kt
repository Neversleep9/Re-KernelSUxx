package xx.gusss.ksu.ui.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * In-app language override. The tag is stored in the settings prefs;
 * an empty tag follows the system locale. Activities wrap their base
 * context with [wrap] so every string resource resolves in the chosen
 * language without depending on the system setting.
 */
object AppLanguage {
    fun storedTag(context: Context): String =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            .getString("app_language", "") ?: ""

    fun wrap(base: Context): Context {
        val tag = storedTag(base)
        if (tag.isBlank()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
