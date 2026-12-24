package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Selectable app visual theme styles:
 * - Option 1: CLASSIC (Original Cosmic Dark)
 * - Option 2: LIQUID_GLASS (Obsidian Smoked Glass with specular top-edge light beams & sweeping aurora ribbons)
 */
enum class AppThemeStyle(val key: String) {
    CLASSIC("classic"),
    LIQUID_GLASS("liquid_glass");

    companion object {
        fun fromKey(key: String?): AppThemeStyle =
            entries.firstOrNull { it.key == key } ?: CLASSIC
    }
}

/**
 * 5 Mood-Board-Inspired Obsidian Liquid Glass Palettes:
 * 1. Obsidian Violet  — Matte obsidian + neon lavender/indigo glow
 * 2. Molten Ember     — Jet black + molten amber-orange localized bloom
 * 3. Cyber Cyan       — Deep midnight + razor electric cyan telemetry glow
 * 4. Prism Aurora     — OLED black + multi-spectrum cyan/orchid/coral light ribbons
 * 5. Arctic Slate     — Minimalist ice steel (#101820 / #354B60 / #7394AC / #B8D0DE)
 */
enum class LiquidGlassPalette(
    val key: String,
    val nameEn: String,
    val nameAr: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val onAccent: Color,
    val backgroundBase: Color,
    val glassCore: Color,
    val swatchGradientStart: Color,
    val swatchGradientEnd: Color
) {
    OBSIDIAN_VIOLET(
        key = "obsidian_violet",
        nameEn = "Obsidian Violet",
        nameAr = "أوبسيديان بنفسجي",
        primary = Color(0xFFA78BFA),
        secondary = Color(0xFF6366F1),
        tertiary = Color(0xFFE879F9),
        onAccent = Color(0xFF0A0614),
        backgroundBase = Color(0xFF06070B),
        glassCore = Color(0xFF13141E),
        swatchGradientStart = Color(0xFFC4B5FD),
        swatchGradientEnd = Color(0xFF6366F1)
    ),
    MOLTEN_EMBER(
        key = "molten_ember",
        nameEn = "Molten Ember",
        nameAr = "جمر كهرماني",
        primary = Color(0xFFFF7A18),
        secondary = Color(0xFFFFB347),
        tertiary = Color(0xFFE11D48),
        onAccent = Color(0xFF170802),
        backgroundBase = Color(0xFF060505),
        glassCore = Color(0xFF151211),
        swatchGradientStart = Color(0xFFFFB347),
        swatchGradientEnd = Color(0xFFFF5500)
    ),
    CYBER_CYAN(
        key = "cyber_cyan",
        nameEn = "Cyber Cyan",
        nameAr = "سيان سيبراني",
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFF3B82F6),
        tertiary = Color(0xFF06B6D4),
        onAccent = Color(0xFF021017),
        backgroundBase = Color(0xFF04070B),
        glassCore = Color(0xFF0D141D),
        swatchGradientStart = Color(0xFF00E5FF),
        swatchGradientEnd = Color(0xFF2563EB)
    ),
    PRISM_AURORA(
        key = "prism_aurora",
        nameEn = "Prism Aurora",
        nameAr = "طيف أورورا",
        primary = Color(0xFF38BDF8),
        secondary = Color(0xFFC084FC),
        tertiary = Color(0xFFFB7185),
        onAccent = Color(0xFF050A14),
        backgroundBase = Color(0xFF050609),
        glassCore = Color(0xFF12141C),
        swatchGradientStart = Color(0xFF38BDF8),
        swatchGradientEnd = Color(0xFFFB7185)
    ),
    ARCTIC_SLATE(
        key = "arctic_slate",
        nameEn = "Arctic Slate",
        nameAr = "رمادي جليدي",
        primary = Color(0xFFB8D0DE),
        secondary = Color(0xFF7394AC),
        tertiary = Color(0xFF354B60),
        onAccent = Color(0xFF0A1118),
        backgroundBase = Color(0xFF090E14),
        glassCore = Color(0xFF141D26),
        swatchGradientStart = Color(0xFFB8D0DE),
        swatchGradientEnd = Color(0xFF354B60)
    );

    companion object {
        fun fromKey(key: String?): LiquidGlassPalette = when (key) {
            "obsidian_violet", "amethyst_aurora" -> OBSIDIAN_VIOLET
            "molten_ember", "sunset_amber" -> MOLTEN_EMBER
            "cyber_cyan", "emerald_jade" -> CYBER_CYAN
            "prism_aurora", "rose_quartz" -> PRISM_AURORA
            "arctic_slate", "sapphire_prism" -> ARCTIC_SLATE
            else -> OBSIDIAN_VIOLET
        }
    }
}

@Immutable
data class AppThemeSpec(
    val themeStyle: AppThemeStyle = AppThemeStyle.CLASSIC,
    val palette: LiquidGlassPalette = LiquidGlassPalette.OBSIDIAN_VIOLET,
    val primary: Color = DarkPrimary,
    val secondary: Color = DarkSecondary,
    val tertiary: Color = Color(0xFF0052D4),
    val onAccent: Color = Color(0xFF020409),
    val backgroundBase: Color = Color(0xFF020409),
    val glassCore: Color = Color(0xFF050918),
    val dropdownSurface: Color = Color(0xFF0C1021)
) {
    val isLiquidGlass: Boolean
        get() = themeStyle == AppThemeStyle.LIQUID_GLASS
}

val LocalAppThemeSpec = staticCompositionLocalOf { AppThemeSpec() }

/**
 * When true (Lite / Performance Mode), heavy continuous animations, offscreen
 * shadows, and multi-pass card shaders are disabled for smooth 60fps rendering
 * on older or memory-constrained devices.
 */
val LocalPerformanceMode = staticCompositionLocalOf { false }

@Composable
fun rememberAnimatedAppThemeSpec(
    themeStyle: AppThemeStyle,
    palette: LiquidGlassPalette
): AppThemeSpec {
    val isGlass = themeStyle == AppThemeStyle.LIQUID_GLASS
    val animSpec = tween<Color>(durationMillis = 360)

    val primary by animateColorAsState(
        targetValue = if (isGlass) palette.primary else DarkPrimary,
        animationSpec = animSpec,
        label = "themePrimary"
    )
    val secondary by animateColorAsState(
        targetValue = if (isGlass) palette.secondary else DarkSecondary,
        animationSpec = animSpec,
        label = "themeSecondary"
    )
    val tertiary by animateColorAsState(
        targetValue = if (isGlass) palette.tertiary else Color(0xFF0052D4),
        animationSpec = animSpec,
        label = "themeTertiary"
    )
    val onAccent by animateColorAsState(
        targetValue = if (isGlass) palette.onAccent else Color(0xFF020409),
        animationSpec = animSpec,
        label = "themeOnAccent"
    )
    val backgroundBase by animateColorAsState(
        targetValue = if (isGlass) palette.backgroundBase else Color(0xFF020409),
        animationSpec = animSpec,
        label = "themeBgBase"
    )
    val glassCore by animateColorAsState(
        targetValue = if (isGlass) palette.glassCore else Color(0xFF050918),
        animationSpec = animSpec,
        label = "themeGlassCore"
    )
    val dropdownSurface by animateColorAsState(
        targetValue = if (isGlass) palette.glassCore else Color(0xFF0C1021),
        animationSpec = animSpec,
        label = "themeDropdown"
    )

    return AppThemeSpec(
        themeStyle = themeStyle,
        palette = palette,
        primary = primary,
        secondary = secondary,
        tertiary = tertiary,
        onAccent = onAccent,
        backgroundBase = backgroundBase,
        glassCore = glassCore,
        dropdownSurface = dropdownSurface
    )
}

/**
 * Renders either the Classic Cosmic glacier card (Option 1) or the Mood-Board
 * Obsidian Smoked Glass pane (Option 2) with sleek dark translucency,
 * localized top-edge radiant bloom, and a razor-sharp specular light beam rim.
 */
@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    isDarkMode: Boolean = true,
    elevated: Boolean = false
): Modifier {
    val themeSpec = LocalAppThemeSpec.current
    val isLiteMode = LocalPerformanceMode.current
    if (!isDarkMode) {
        val base = this
            .clip(shape)
            .background(Color(0xE6FFFFFF))
            .border(
                width = 1.dp,
                color = Color(0x1F0284C7),
                shape = shape
            )
        return if (isLiteMode) base else base.shadow(elevation = 2.dp, shape = shape, clip = false)
    }

    if (!themeSpec.isLiquidGlass) {
        return this
            .clip(shape)
            .background(Color(0x8C050918))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x40FFFFFF),
                        Color(0x14FFFFFF),
                        Color(0x2238BDF8),
                        Color(0x33000000)
                    )
                ),
                shape = shape
            )
    }

    // Obsidian Smoked Glass (Option 2)
    val primary = themeSpec.primary
    val secondary = themeSpec.secondary
    val glassCore = themeSpec.glassCore

    // Fast path for older/low-end phones: static translucent obsidian surface & crisp border (zero drawWithContent overdraw)
    if (isLiteMode) {
        return this
            .clip(shape)
            .background(glassCore.copy(alpha = if (elevated) 0.92f else 0.84f))
            .border(
                width = 1.dp,
                color = primary.copy(alpha = if (elevated) 0.28f else 0.16f),
                shape = shape
            )
    }

    val topBloomAlpha = if (elevated) 0.28f else 0.12f

    return this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    glassCore.copy(alpha = if (elevated) 0.84f else 0.74f),
                    Color(0xFF0A0B10).copy(alpha = if (elevated) 0.90f else 0.82f)
                )
            )
        )
        .drawWithContent {
            // 1. Subtle localized top-edge colored bloom spilling downward inside the obsidian glass
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = topBloomAlpha),
                        secondary.copy(alpha = topBloomAlpha * 0.40f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.25f, 0f),
                    radius = size.maxDimension * 0.65f
                ),
                radius = size.maxDimension * 0.65f,
                center = Offset(size.width * 0.25f, 0f)
            )

            // 2. Crisp frosted glass top mist sheen
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (elevated) 0.11f else 0.07f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.32f
                )
            )

            drawContent()

            // 3. Signature horizontal top-edge specular light beam (Futuristic Glass / Pricing rim flare)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        primary.copy(alpha = if (elevated) 0.65f else 0.42f),
                        Color.White.copy(alpha = if (elevated) 0.92f else 0.68f),
                        secondary.copy(alpha = if (elevated) 0.55f else 0.30f),
                        Color.Transparent
                    ),
                    startX = size.width * 0.08f,
                    endX = size.width * 0.92f
                ),
                topLeft = Offset(0f, 0f),
                size = Size(size.width, 1.35.dp.toPx())
            )
        }
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (elevated) 0.30f else 0.20f),
                    primary.copy(alpha = if (elevated) 0.26f else 0.14f),
                    Color.White.copy(alpha = 0.06f),
                    Color.Black.copy(alpha = 0.45f)
                )
            ),
            shape = shape
        )
}
