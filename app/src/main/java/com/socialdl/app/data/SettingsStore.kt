package com.socialdl.app.data

import android.content.Context
import java.util.Locale

enum class AppLanguage(val code: String, val nativeName: String) {
    TR("tr", "Türkçe"),
    EN("en", "English"),
    ES("es", "Español"),
    DE("de", "Deutsch"),
    FR("fr", "Français"),
    PT("pt", "Português"),
    RU("ru", "Русский"),
    AR("ar", "العربية"),
    JA("ja", "日本語");

    companion object {
        fun fromCodeOrSystem(code: String?): AppLanguage {
            val target = code ?: Locale.getDefault().language
            return entries.firstOrNull { it.code.equals(target, ignoreCase = true) } ?: EN
        }
    }
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ThemePalette(val previewHex: Long) {
    NAVY(0xFF0F2942),
    OCEAN(0xFF1D4ED8),
    EMERALD(0xFF0F766E),
    AMETHYST(0xFF6D28D9),
    CRIMSON(0xFFBE123C),
    DYNAMIC(0xFF64748B)
}

data class AppSettings(
    val language: AppLanguage = AppLanguage.fromCodeOrSystem(null),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.NAVY
)

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val langCode = prefs.getString(KEY_LANGUAGE, null)
        val modeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val paletteName = prefs.getString(KEY_THEME_PALETTE, ThemePalette.NAVY.name)

        val language = AppLanguage.fromCodeOrSystem(langCode)
        val themeMode = runCatching { ThemeMode.valueOf(modeName ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)
        val themePalette = runCatching { ThemePalette.valueOf(paletteName ?: "") }
            .getOrDefault(ThemePalette.NAVY)

        return AppSettings(
            language = language,
            themeMode = themeMode,
            themePalette = themePalette
        )
    }

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_LANGUAGE, settings.language.code)
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putString(KEY_THEME_PALETTE, settings.themePalette.name)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "social_dl_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_THEME_PALETTE = "theme_palette"
    }
}
