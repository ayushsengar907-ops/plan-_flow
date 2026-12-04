package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font

private fun loadDesktopFont(resourcePath: String): FontFamily {
    return runCatching {
        FontFamily(Font(resource = resourcePath, weight = FontWeight.Normal))
    }.getOrDefault(FontFamily.Default)
}

val PlusJakartaSansFontFamily: FontFamily by lazy { loadDesktopFont("font/plus_jakarta_sans.ttf") }
val OutfitFontFamily: FontFamily by lazy { loadDesktopFont("font/outfit.ttf") }
val PlayfairDisplayFontFamily: FontFamily by lazy { loadDesktopFont("font/playfair_display.ttf") }
val JetBrainsMonoFontFamily: FontFamily by lazy { loadDesktopFont("font/jetbrains_mono.ttf") }

fun fontFamilyFor(style: AppFontStyle): FontFamily {
    return when (style) {
        AppFontStyle.DEFAULT -> FontFamily.Default
        AppFontStyle.PLUS_JAKARTA_SANS -> PlusJakartaSansFontFamily
        AppFontStyle.OUTFIT -> OutfitFontFamily
        AppFontStyle.PLAYFAIR_DISPLAY -> PlayfairDisplayFontFamily
        AppFontStyle.JETBRAINS_MONO -> JetBrainsMonoFontFamily
    }
}

fun createPlanFlowTypography(fontFamily: FontFamily): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = fontFamily)
    )
}
