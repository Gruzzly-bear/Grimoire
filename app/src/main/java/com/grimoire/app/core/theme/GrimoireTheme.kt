package com.grimoire.app.core.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

enum class AppThemeMode(
    val id: String,
    val title: String,
    val description: String,
    val dark: Boolean?
) {
    SYSTEM("system", "System", "Follow your device setting", null),
    LIGHT("light", "Light", "Warm archival paper", false),
    DUSK("dusk", "Dusk", "Dark archival slate", true),
    DARK("dark", "Dark", "Deep charcoal with clear contrast", true),
    OLED("oled", "OLED", "Pure black surfaces", true);

    companion object {
        fun fromId(id: String?): AppThemeMode = when (id) {
            "slate" -> DUSK
            "bright" -> LIGHT
            else -> entries.firstOrNull { it.id == id } ?: DUSK
        }
    }
}

enum class AppPalette(
    val id: String,
    val title: String,
    val lightPrimary: Color,
    val darkPrimary: Color,
    val lightSecondary: Color,
    val darkSecondary: Color,
    val lightTertiary: Color,
    val darkTertiary: Color
) {
    // Keep the original IDs so existing local preferences and backups remain readable.
    IRIS("iris", "Bone", Color(0xFF625B50), Color(0xFFC8BFAE), Color(0xFF625B50), Color(0xFFC8BFAE), Color(0xFF625B50), Color(0xFFC8BFAE)),
    OCEAN("ocean", "Steel blue", Color(0xFF4F6979), Color(0xFF8BA6B4), Color(0xFF4F6979), Color(0xFF8BA6B4), Color(0xFF4F6979), Color(0xFF8BA6B4)),
    FOREST("forest", "Moss", Color(0xFF596743), Color(0xFF9DAA79), Color(0xFF596743), Color(0xFF9DAA79), Color(0xFF596743), Color(0xFF9DAA79)),
    SUNSET("sunset", "Oxide", Color(0xFF8D503D), Color(0xFFD18A6D), Color(0xFF8D503D), Color(0xFFD18A6D), Color(0xFF8D503D), Color(0xFFD18A6D)),
    ROSE("rose", "Wine", Color(0xFF784852), Color(0xFFC48791), Color(0xFF784852), Color(0xFFC48791), Color(0xFF784852), Color(0xFFC48791)),
    SLATE("slate", "Iron", Color(0xFF5F646A), Color(0xFFA9ADB2), Color(0xFF5F646A), Color(0xFFA9ADB2), Color(0xFF5F646A), Color(0xFFA9ADB2)),
    BRASS("brass", "Brass", Color(0xFF886A3E), Color(0xFFC29B61), Color(0xFF886A3E), Color(0xFFC29B61), Color(0xFF886A3E), Color(0xFFC29B61)),
    PINE("pine", "Pine", Color(0xFF45604F), Color(0xFF8CAC98), Color(0xFF45604F), Color(0xFF8CAC98), Color(0xFF45604F), Color(0xFF8CAC98)),
    SEA_GLASS("sea_glass", "Sea glass", Color(0xFF3D6D70), Color(0xFF83B4B1), Color(0xFF3D6D70), Color(0xFF83B4B1), Color(0xFF3D6D70), Color(0xFF83B4B1)),
    RUST("rust", "Rust", Color(0xFF874B30), Color(0xFFD0784D), Color(0xFF874B30), Color(0xFFD0784D), Color(0xFF874B30), Color(0xFFD0784D)),
    INK("ink", "Ink", Color(0xFF414D61), Color(0xFF94A5C1), Color(0xFF414D61), Color(0xFF94A5C1), Color(0xFF414D61), Color(0xFF94A5C1)),
    OCHRE("ochre", "Ochre", Color(0xFF806233), Color(0xFFD1AF70), Color(0xFF806233), Color(0xFFD1AF70), Color(0xFF806233), Color(0xFFD1AF70)),
    CLAY("clay", "Clay", Color(0xFF79594C), Color(0xFFC19A83), Color(0xFF79594C), Color(0xFFC19A83), Color(0xFF79594C), Color(0xFFC19A83)),
    CINDER("cinder", "Cinder", Color(0xFF655A53), Color(0xFFB3A79F), Color(0xFF655A53), Color(0xFFB3A79F), Color(0xFF655A53), Color(0xFFB3A79F)),
    JUNIPER("juniper", "Juniper", Color(0xFF516854), Color(0xFFA2BBA5), Color(0xFF516854), Color(0xFFA2BBA5), Color(0xFF516854), Color(0xFFA2BBA5)),
    COBALT("cobalt", "Cobalt", Color(0xFF405F82), Color(0xFF89A6C7), Color(0xFF405F82), Color(0xFF89A6C7), Color(0xFF405F82), Color(0xFF89A6C7)),
    CARMINE("carmine", "Carmine", Color(0xFF83454C), Color(0xFFC17B81), Color(0xFF83454C), Color(0xFFC17B81), Color(0xFF83454C), Color(0xFFC17B81)),
    UMBER("umber", "Umber", Color(0xFF745237), Color(0xFFB48C68), Color(0xFF745237), Color(0xFFB48C68), Color(0xFF745237), Color(0xFFB48C68)),
    VERDIGRIS("verdigris", "Verdigris", Color(0xFF426C5D), Color(0xFF81B3A0), Color(0xFF426C5D), Color(0xFF81B3A0), Color(0xFF426C5D), Color(0xFF81B3A0)),
    LINEN("linen", "Linen", Color(0xFF706755), Color(0xFFCDC4AD), Color(0xFF706755), Color(0xFFCDC4AD), Color(0xFF706755), Color(0xFFCDC4AD)),
    PETROL("petrol", "Petrol", Color(0xFF3E6368), Color(0xFF7AA1A6), Color(0xFF3E6368), Color(0xFF7AA1A6), Color(0xFF3E6368), Color(0xFF7AA1A6));

    companion object {
        fun fromId(id: String?): AppPalette = entries.firstOrNull { it.id == id } ?: IRIS
    }
}

val GrimoireShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(5.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(6.dp)
)

private val GrimoireTypography = Typography().let { base ->
    base.copy(
        headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal, letterSpacing = 0.1.sp),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium, letterSpacing = 0.15.sp),
        titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium, letterSpacing = 0.15.sp),
        bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.2.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.2.sp),
        labelMedium = base.labelMedium.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.35.sp)
    )
}

@Composable
fun GrimoireTheme(
    mode: AppThemeMode,
    palette: AppPalette = AppPalette.IRIS,
    useDynamicColors: Boolean = false,
    uiFontScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    // Keep app chrome on the fixed archival palette, independent of wallpaper hues.
    val target = grimoireColorScheme(mode, palette, systemDark)
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * uiFontScale.coerceIn(0.85f, 1.3f))) {
        MaterialTheme(colorScheme = target, typography = GrimoireTypography, shapes = GrimoireShapes, content = content)
    }
}

@Composable
fun motionDurationMillis(baseMillis: Int): Int {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("library-ui", 0) }
    if (preferences.getBoolean("reduce_motion", false)) return 0
    val scale = remember(context) {
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }
            .getOrDefault(1f)
    }
    return if (scale <= 0f) 0 else (baseMillis * scale.coerceAtMost(1f)).toInt().coerceAtLeast(1)
}

fun grimoireColorScheme(mode: AppThemeMode, palette: AppPalette = AppPalette.IRIS, systemDark: Boolean = true): ColorScheme {
    val dark = mode.dark ?: systemDark
    val background = if (!dark) Color(0xFFE9E6DE) else if (mode == AppThemeMode.OLED) Color.Black else Color(0xFF0D0D0F)
    val surface = if (!dark) Color(0xFFF1EFE9) else if (mode == AppThemeMode.OLED) Color(0xFF111113) else Color(0xFF17171A)
    val variant = if (!dark) Color(0xFFE2DFD7) else Color(0xFF1A1A1E)
    val primary = if (dark) palette.darkPrimary else palette.lightPrimary
    val secondary = if (dark) palette.darkSecondary else palette.lightSecondary
    val tertiary = if (dark) palette.darkTertiary else palette.lightTertiary
    val onPrimary = Color(0xFF16130E)
    val onSecondary = onPrimary
    val onTertiary = onPrimary
    val onSurface = if (dark) Color(0xFFE4E4E7) else Color(0xFF242424)
    val onVariant = if (dark) Color(0xFF8E8E93) else Color(0xFF66645F)
    val containerText = onSurface
    val primaryContainer = if (dark) Color(0xFF24211B) else Color(0xFFE2D8C5)
    val secondaryContainer = variant
    val tertiaryContainer = variant
    return if (dark) darkColorScheme(
        primary = primary, onPrimary = onPrimary,
        primaryContainer = primaryContainer, onPrimaryContainer = containerText,
        secondary = secondary, onSecondary = onSecondary,
        secondaryContainer = secondaryContainer, onSecondaryContainer = containerText,
        tertiary = tertiary, onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer, onTertiaryContainer = containerText,
        background = background, onBackground = onSurface,
        surface = surface, onSurface = onSurface,
        surfaceVariant = variant, onSurfaceVariant = onVariant,
        outline = if (dark) Color(0xFF27272A) else Color(0xFFCBC8C0)
    ) else lightColorScheme(
        primary = primary, onPrimary = onPrimary,
        primaryContainer = primaryContainer, onPrimaryContainer = containerText,
        secondary = secondary, onSecondary = onSecondary,
        secondaryContainer = secondaryContainer, onSecondaryContainer = containerText,
        tertiary = tertiary, onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer, onTertiaryContainer = containerText,
        background = background, onBackground = onSurface,
        surface = surface, onSurface = onSurface,
        surfaceVariant = variant, onSurfaceVariant = onVariant,
        outline = if (dark) Color(0xFF27272A) else Color(0xFFCBC8C0)
    )
}
