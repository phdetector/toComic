package com.tocomic.app.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowInsetsControllerCompat
import com.tocomic.app.R

private val DiffAdded = Color(0xFF00C853)
private val DiffRemoved = Color(0xFFFF5F38)
private val Skill = Color(0xFFCC7D5E)

private val UiFont = FontFamily(
    Font(R.font.noto_serif_sc_regular, FontWeight.Normal),
    Font(R.font.noto_serif_sc_semibold, FontWeight.SemiBold)
)
val CodeFont = FontFamily(Font(R.font.jetbrains_mono_nfm_regular, FontWeight.Normal))
val FavoriteRed = Color(0xFFC65A52)

/**
 * 三套可选配色。默认暖橙保持不变；「苔笺」为苔绿纸笺，「靛笺」为蓝墨水 + 暖灰书页。
 * 新增两套的每个文字/背景组合都按 WCAG 算过，对比度 ≥ 4.5。
 */
enum class AppPalette(val key: String, val label: String, val note: String, val swatch: Color) {
    Warm("warm", "暖橙", "默认 · 暖纸", Color(0xFFDA7756)),
    Moss("moss", "苔笺", "苔绿 · 纸笺", Color(0xFF2F6B4F)),
    Indigo("indigo", "靛笺", "靛蓝 · 纸笺", Color(0xFF35558A));

    companion object {
        fun byKey(key: String?): AppPalette = entries.firstOrNull { it.key == key } ?: Warm
    }
}

private val WarmLightColors = lightColorScheme(
    primary = Color(0xFFDA7756),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF9DED1),
    onPrimaryContainer = Color(0xFF3E1206),
    secondary = Color(0xFF70685E),
    onSecondary = Color.White,
    secondaryContainer = DiffAdded.copy(alpha = 0.16f),
    onSecondaryContainer = Color(0xFF141413),
    tertiary = Skill,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF5E2D0),
    onTertiaryContainer = Color(0xFF3A2508),
    error = DiffRemoved,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD5),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF5F4EE),
    onBackground = Color(0xFF141413),
    surface = Color(0xFFF5F4EE),
    onSurface = Color(0xFF141413),
    surfaceVariant = Color(0xFFE8E4D9),
    onSurfaceVariant = Color(0xFF5E5A52),
    surfaceTint = Color(0xFFDA7756),
    inverseSurface = Color(0xFF262624),
    inverseOnSurface = Color(0xFFF5F4EE),
    inversePrimary = Color(0xFFCC785C),
    outline = Color(0xFFC9C3B7),
    outlineVariant = Color(0xFFDDD8CD),
    scrim = Color(0xFF000000)
)

private val WarmDarkColors = darkColorScheme(
    primary = Color(0xFFCC785C),
    onPrimary = Color(0xFF141413),
    primaryContainer = Color(0xFF5A2E1E),
    onPrimaryContainer = Color(0xFFF9DED1),
    secondary = Color(0xFFC8C0B5),
    onSecondary = Color(0xFF262624),
    secondaryContainer = DiffAdded.copy(alpha = 0.24f),
    onSecondaryContainer = Color(0xFFF5F4EE),
    tertiary = Skill,
    onTertiary = Color(0xFF141413),
    tertiaryContainer = Color(0xFF4C3823),
    onTertiaryContainer = Color(0xFFF5E2D0),
    error = DiffRemoved,
    onError = Color(0xFF141413),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF262624),
    onBackground = Color(0xFFF5F4EE),
    surface = Color(0xFF262624),
    onSurface = Color(0xFFF5F4EE),
    surfaceVariant = Color(0xFF363530),
    onSurfaceVariant = Color(0xFFD3CDC2),
    surfaceTint = Color(0xFFCC785C),
    inverseSurface = Color(0xFFF5F4EE),
    inverseOnSurface = Color(0xFF141413),
    inversePrimary = Color(0xFFDA7756),
    outline = Color(0xFF797267),
    outlineVariant = Color(0xFF4A4841),
    scrim = Color(0xFF000000)
)

// 「苔笺」：苔绿 + 暖灰纸。文字对比度：onBg 15.66 / 14.04，onSurfaceVariant 5.81 / 6.95，onPrimary 6.29 / 8.84。
private val MossLightColors = lightColorScheme(
    primary = Color(0xFF2F6B4F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCBE8D6),
    onPrimaryContainer = Color(0xFF0A2B1B),
    secondary = Color(0xFF5B6659),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE8DC),
    onSecondaryContainer = Color(0xFF1B241C),
    tertiary = Color(0xFF8A5F2E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF3E0C2),
    onTertiaryContainer = Color(0xFF3A2800),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF4F3EC),
    onBackground = Color(0xFF171B17),
    surface = Color(0xFFF4F3EC),
    onSurface = Color(0xFF171B17),
    surfaceVariant = Color(0xFFE3E7DD),
    onSurfaceVariant = Color(0xFF50594F),
    surfaceTint = Color(0xFF2F6B4F),
    inverseSurface = Color(0xFF2E332E),
    inverseOnSurface = Color(0xFFF0F3EB),
    inversePrimary = Color(0xFF93D3AB),
    outline = Color(0xFF8C9589),
    outlineVariant = Color(0xFFC7CFC3),
    scrim = Color(0xFF000000)
)

private val MossDarkColors = darkColorScheme(
    primary = Color(0xFF93D3AB),
    onPrimary = Color(0xFF0A2B1B),
    primaryContainer = Color(0xFF24523A),
    onPrimaryContainer = Color(0xFFCBE8D6),
    secondary = Color(0xFFBAC6B4),
    onSecondary = Color(0xFF273127),
    secondaryContainer = Color(0xFF3C493D),
    onSecondaryContainer = Color(0xFFDCE8D7),
    tertiary = Color(0xFFD9B77C),
    onTertiary = Color(0xFF3D2A00),
    tertiaryContainer = Color(0xFF5B4318),
    onTertiaryContainer = Color(0xFFF5E2C8),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF161A16),
    onBackground = Color(0xFFE3E7DE),
    surface = Color(0xFF161A16),
    onSurface = Color(0xFFE3E7DE),
    surfaceVariant = Color(0xFF333A33),
    onSurfaceVariant = Color(0xFFC1CABE),
    surfaceTint = Color(0xFF93D3AB),
    inverseSurface = Color(0xFFE3E7DE),
    inverseOnSurface = Color(0xFF2D322D),
    inversePrimary = Color(0xFF2F6B4F),
    outline = Color(0xFF8C9589),
    outlineVariant = Color(0xFF444B43),
    scrim = Color(0xFF000000)
)

// 「靛笺」：墨靛蓝 + 暖灰纸。文字对比度：onBg 15.95 / 14.08，onSurfaceVariant 5.95 / 7.51，onPrimary 7.45 / 8.01。
private val IndigoLightColors = lightColorScheme(
    primary = Color(0xFF35558A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E0F5),
    onPrimaryContainer = Color(0xFF0C1D38),
    secondary = Color(0xFF5C6474),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDEE3EE),
    onSecondaryContainer = Color(0xFF1A2333),
    tertiary = Color(0xFF8A5A3C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF6E1D0),
    onTertiaryContainer = Color(0xFF3A2415),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF4F3EE),
    onBackground = Color(0xFF17181D),
    surface = Color(0xFFF4F3EE),
    onSurface = Color(0xFF17181D),
    surfaceVariant = Color(0xFFE4E5EA),
    onSurfaceVariant = Color(0xFF4E5563),
    surfaceTint = Color(0xFF35558A),
    inverseSurface = Color(0xFF1D2027),
    inverseOnSurface = Color(0xFFEDEFF4),
    inversePrimary = Color(0xFFA9C3F5),
    outline = Color(0xFFA8AEBD),
    outlineVariant = Color(0xFFC9CED9),
    scrim = Color(0xFF000000)
)

private val IndigoDarkColors = darkColorScheme(
    primary = Color(0xFFA9C3F5),
    onPrimary = Color(0xFF102A52),
    primaryContainer = Color(0xFF2B4570),
    onPrimaryContainer = Color(0xFFD6E0F5),
    secondary = Color(0xFFBFC6D6),
    onSecondary = Color(0xFF293141),
    secondaryContainer = Color(0xFF3D4759),
    onSecondaryContainer = Color(0xFFDCE3F2),
    tertiary = Color(0xFFE0BB9E),
    onTertiary = Color(0xFF442B14),
    tertiaryContainer = Color(0xFF5A402B),
    onTertiaryContainer = Color(0xFFF6E1D0),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF17191F),
    onBackground = Color(0xFFE4E6EC),
    surface = Color(0xFF17191F),
    onSurface = Color(0xFFE4E6EC),
    surfaceVariant = Color(0xFF30343E),
    onSurfaceVariant = Color(0xFFC4C9D6),
    surfaceTint = Color(0xFFA9C3F5),
    inverseSurface = Color(0xFFE4E6EC),
    inverseOnSurface = Color(0xFF2B2F38),
    inversePrimary = Color(0xFF35558A),
    outline = Color(0xFF8B92A2),
    outlineVariant = Color(0xFF424856),
    scrim = Color(0xFF000000)
)

private val AppTypography = Typography().run {
    val uiStyle: TextStyle.() -> TextStyle = { copy(fontFamily = UiFont) }
    copy(
        displayLarge = displayLarge.uiStyle(),
        displayMedium = displayMedium.uiStyle(),
        displaySmall = displaySmall.uiStyle(),
        headlineLarge = headlineLarge.uiStyle(),
        headlineMedium = headlineMedium.uiStyle(),
        headlineSmall = headlineSmall.uiStyle(),
        titleLarge = titleLarge.uiStyle(),
        titleMedium = titleMedium.uiStyle(),
        titleSmall = titleSmall.uiStyle(),
        bodyLarge = bodyLarge.uiStyle(),
        bodyMedium = bodyMedium.uiStyle(),
        bodySmall = bodySmall.uiStyle(),
        labelLarge = labelLarge.uiStyle(),
        labelMedium = labelMedium.uiStyle(),
        labelSmall = labelSmall.uiStyle()
    )
}

@Composable
fun ToComicTheme(palette: AppPalette = AppPalette.Warm, content: @Composable () -> Unit) {
    val darkTheme = isSystemInDarkTheme()
    val colors: ColorScheme = when (palette) {
        AppPalette.Warm -> if (darkTheme) WarmDarkColors else WarmLightColors
        AppPalette.Moss -> if (darkTheme) MossDarkColors else MossLightColors
        AppPalette.Indigo -> if (darkTheme) IndigoDarkColors else IndigoLightColors
    }
    val view = LocalView.current

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = colors.surface.toArgb()
        window.navigationBarColor = colors.surface.toArgb()
        WindowInsetsControllerCompat(window, view).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        content = content
    )
}
