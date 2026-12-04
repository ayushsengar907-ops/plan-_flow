package com.example.ui.theme

import com.example.data.repository.DesktopSettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AppColorPalette(val label: String, val swatchHex: Long) {
    INDIGO("Indigo", 0xFF4F46E5),
    EMERALD("Emerald", 0xFF059669),
    OCEAN("Ocean", 0xFF0284C7),
    ROSE("Rose", 0xFFE11D48),
    AMBER("Amber", 0xFFD97706),
    DYNAMIC("Wallpaper", 0xFF6366F1)
}

enum class AppFontStyle(val label: String, val subtitle: String) {
    DEFAULT("Default", "Clean system sans"),
    PLUS_JAKARTA_SANS("Modern", "Plus Jakarta Sans"),
    OUTFIT("Geometric", "Outfit"),
    PLAYFAIR_DISPLAY("Editorial", "Playfair Display"),
    JETBRAINS_MONO("Mono", "JetBrains Mono")
}

data class AppearanceSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorPalette: AppColorPalette = AppColorPalette.INDIGO,
    val fontStyle: AppFontStyle = AppFontStyle.DEFAULT
) {
    val isDefault: Boolean
        get() = themeMode == AppThemeMode.SYSTEM &&
            colorPalette == AppColorPalette.INDIGO &&
            fontStyle == AppFontStyle.DEFAULT

    companion object {
        fun fromStoredNames(
            themeName: String?,
            paletteName: String?,
            fontName: String?
        ): AppearanceSettings {
            val theme = AppThemeMode.entries.firstOrNull { it.name == themeName } ?: AppThemeMode.SYSTEM
            val palette = AppColorPalette.entries.firstOrNull { it.name == paletteName }
                ?.takeIf { it != AppColorPalette.DYNAMIC }
                ?: AppColorPalette.INDIGO
            val font = AppFontStyle.entries.firstOrNull { it.name == fontName } ?: AppFontStyle.DEFAULT
            return AppearanceSettings(
                themeMode = theme,
                colorPalette = palette,
                fontStyle = font
            )
        }
    }
}

class AppearanceStore {
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppearanceSettings> = _settings.asStateFlow()

    private fun load(): AppearanceSettings {
        return AppearanceSettings.fromStoredNames(
            themeName = DesktopSettingsStore.getString(KEY_THEME_MODE),
            paletteName = DesktopSettingsStore.getString(KEY_COLOR_PALETTE),
            fontName = DesktopSettingsStore.getString(KEY_FONT_STYLE)
        )
    }

    fun update(newSettings: AppearanceSettings) {
        _settings.value = newSettings
        DesktopSettingsStore.putStrings(
            mapOf(
                KEY_THEME_MODE to newSettings.themeMode.name,
                KEY_COLOR_PALETTE to newSettings.colorPalette.name,
                KEY_FONT_STYLE to newSettings.fontStyle.name
            )
        )
    }

    companion object {
        private const val KEY_THEME_MODE = "appearance_theme_mode"
        private const val KEY_COLOR_PALETTE = "appearance_color_palette"
        private const val KEY_FONT_STYLE = "appearance_font_style"
    }
}
