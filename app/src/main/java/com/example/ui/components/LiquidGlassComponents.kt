package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.calculation.PrayerTimes
import com.example.ui.theme.AppThemeSpec
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalAppThemeSpec
import com.example.ui.theme.liquidGlassSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Mood-Board OLED Obsidian Backdrop with sculptural sweeping aurora light ribbons
 * and subtle atmospheric flares (inspired by Obsidian Home, Pricing Web Design & Figma Glass).
 *
 * When [isDynamicBackgroundEnabled] is true, ambient colors and aurora ribbons gently drift
 * at native 120Hz purely inside the GPU draw pass (zero Compose recompositions per frame).
 */
@Composable
fun AuroraLiquidGlassBackground(
    themeSpec: AppThemeSpec,
    modifier: Modifier = Modifier,
    isDynamicBackgroundEnabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val isLiteMode = com.example.ui.theme.LocalPerformanceMode.current
    val shouldAnimate = isDynamicBackgroundEnabled && !isLiteMode
    // Only run the infinite ticker when dynamic background is enabled and not in Lite Mode; read .value strictly in Canvas
    val driftPhaseState = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "aurora_bg_drift")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 19000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_drift_phase"
        )
    } else {
        null
    }
    val breathPhaseState = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "aurora_bg_breath")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 11500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aurora_breath_phase"
        )
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(themeSpec.backgroundBase)
    ) {
        // Soft 5-stop Gaussian-feathered radial gradients — no expensive full-screen RenderEffect blur needed
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val w = size.width
            val h = size.height
            val phase = driftPhaseState?.value ?: 0f
            val breath = breathPhaseState?.value ?: 0.5f

            val sinA = if (shouldAnimate) sin(phase.toDouble()).toFloat() else 0f
            val cosA = if (shouldAnimate) cos(phase.toDouble()).toFloat() else 0f
            val sinB = if (shouldAnimate) sin((phase * 1.4f + 1.1f).toDouble()).toFloat() else 0f
            val cosB = if (shouldAnimate) cos((phase * 0.9f + 2.3f).toDouble()).toFloat() else 0f
            val glowBoost = 0.88f + (breath * 0.22f)

            // Helper: 5-stop Gaussian-feathered radial ambient wash with zero visible outline
            fun drawSoftAmbientCloud(
                center: Offset,
                radius: Float,
                coreColor: Color,
                midColor: Color,
                peakAlpha: Float
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to coreColor.copy(alpha = peakAlpha),
                        0.26f to coreColor.copy(alpha = peakAlpha * 0.66f),
                        0.54f to midColor.copy(alpha = peakAlpha * 0.28f),
                        0.80f to midColor.copy(alpha = peakAlpha * 0.07f),
                        1.00f to Color.Transparent,
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }

            // 1. Wide top-left diffused primary atmosphere
            drawSoftAmbientCloud(
                center = Offset(
                    x = w * (0.14f + sinA * 0.12f),
                    y = h * (0.12f + cosA * 0.06f)
                ),
                radius = w * (1.28f + breath * 0.12f),
                coreColor = themeSpec.primary,
                midColor = themeSpec.secondary,
                peakAlpha = 0.26f * glowBoost
            )

            // 2. Wide mid-right diffused secondary/tertiary mist
            drawSoftAmbientCloud(
                center = Offset(
                    x = w * (0.86f - cosA * 0.11f),
                    y = h * (0.42f + sinB * 0.08f)
                ),
                radius = w * (1.35f + (1f - breath) * 0.12f),
                coreColor = themeSpec.tertiary,
                midColor = themeSpec.secondary,
                peakAlpha = 0.20f * glowBoost
            )

            // 3. Soft lower-left diffused depth veil
            drawSoftAmbientCloud(
                center = Offset(
                    x = w * (0.18f + cosB * 0.10f),
                    y = h * (0.76f - sinA * 0.06f)
                ),
                radius = w * 1.25f,
                coreColor = themeSpec.secondary,
                midColor = themeSpec.primary,
                peakAlpha = 0.18f * glowBoost
            )

            // 4. Seamless diffused glow pool behind the lower floating dock
            drawSoftAmbientCloud(
                center = Offset(
                    x = w * (0.58f + sinA * 0.10f),
                    y = h * (0.94f - cosA * 0.03f)
                ),
                radius = w * (1.18f + breath * 0.08f),
                coreColor = themeSpec.primary,
                midColor = themeSpec.tertiary,
                peakAlpha = 0.20f * glowBoost
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

/**
 * Mood-board Obsidian Smoked Glass Hero Countdown Card (inspired by Analytic Card & Obsidian Home):
 * Deep matte obsidian glass + intense localized top-left accent bloom + top specular light beam
 * + concentric glowing glass dial motif.
 */
@Composable
fun ObsidianHeroPrayerCard(
    upcomingLabel: String,
    prayerTitle: String,
    countdownText: String,
    remainingLabel: String,
    prayerTimes: PrayerTimes?,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val themeSpec = LocalAppThemeSpec.current
    val isLiteMode = com.example.ui.theme.LocalPerformanceMode.current
    val cardShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 182.dp)
            .then(
                if (isLiteMode) Modifier else Modifier.shadow(
                    elevation = 18.dp,
                    shape = cardShape,
                    ambientColor = themeSpec.primary.copy(alpha = 0.30f),
                    spotColor = themeSpec.primary.copy(alpha = 0.35f)
                )
            )
            .clip(cardShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        themeSpec.glassCore.copy(alpha = 0.92f),
                        Color(0xFF08090E).copy(alpha = 0.96f)
                    )
                )
            )
            .drawWithContent {
                // 1. Intense localized molten/neon bloom pouring from top-left (Analytic Card signature)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            themeSpec.primary.copy(alpha = 0.40f),
                            themeSpec.secondary.copy(alpha = 0.20f),
                            themeSpec.tertiary.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.04f),
                        radius = size.maxDimension * 0.68f
                    ),
                    radius = size.maxDimension * 0.68f,
                    center = Offset(size.width * 0.16f, size.height * 0.04f)
                )

                drawContent()

                // 2. Razor-sharp horizontal specular light beam across top edge
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            themeSpec.primary.copy(alpha = 0.80f),
                            Color.White.copy(alpha = 0.96f),
                            themeSpec.secondary.copy(alpha = 0.65f),
                            Color.Transparent
                        ),
                        startX = size.width * 0.05f,
                        endX = size.width * 0.85f
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, 1.5.dp.toPx())
                )
            }
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        themeSpec.primary.copy(alpha = 0.32f),
                        Color.White.copy(alpha = 0.06f),
                        Color.Black.copy(alpha = 0.50f)
                    )
                ),
                shape = cardShape
            )
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1.15f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Luminous smoked-glass pill badge
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(themeSpec.primary.copy(alpha = 0.16f))
                            .border(0.8.dp, themeSpec.primary.copy(alpha = 0.50f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(themeSpec.primary)
                        )
                        Text(
                            text = upcomingLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = themeSpec.primary,
                            letterSpacing = 0.6.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = prayerTitle,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = remainingLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = themeSpec.primary.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = countdownText,
                        fontSize = 29.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            SolarCycleIndicator(
                prayerTimes = prayerTimes,
                isArabic = isArabic,
                modifier = Modifier.weight(0.85f)
            )
        }
    }
}

/**
 * Bottom scroll clearance reserved for the floating / frosted bottom navigation bar
 * so scrollable screens extend seamlessly behind the frosted fade while the final item
 * can still scroll completely clear of the navigation bar.
 */
val LocalBottomNavClearance = compositionLocalOf<Dp> { 0.dp }

/**
 * Floating Obsidian Smoked Glass Dock for compact screens (inspired by AI Assistant & Obsidian Home).
 * Casts a smooth frosted fade veil above and behind the dock so scrolled cards dissolve
 * gracefully behind the glass bar rather than clipping harshly.
 */
@Composable
fun FloatingLiquidGlassNavBar(
    tabs: List<Triple<String, ImageVector, Int>>,
    activeTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeSpec = LocalAppThemeSpec.current
    val isLiteMode = com.example.ui.theme.LocalPerformanceMode.current
    val capsuleShape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.22f to themeSpec.backgroundBase.copy(alpha = 0.42f),
                    0.46f to themeSpec.backgroundBase.copy(alpha = 0.86f),
                    0.70f to themeSpec.backgroundBase.copy(alpha = 0.96f),
                    1.00f to themeSpec.backgroundBase
                )
            )
            .drawWithContent {
                // Subtle frosted aurora mist tint behind the glass dock
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.45f to themeSpec.glassCore.copy(alpha = 0.30f),
                        0.85f to themeSpec.primary.copy(alpha = 0.08f),
                        1.00f to Color.Transparent
                    )
                )
                drawContent()
            }
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, top = 30.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isLiteMode) Modifier else Modifier.shadow(
                        elevation = 22.dp,
                        shape = capsuleShape,
                        ambientColor = themeSpec.primary.copy(alpha = 0.32f),
                        spotColor = Color.Black.copy(alpha = 0.78f)
                    )
                )
                .clip(capsuleShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            themeSpec.glassCore.copy(alpha = 0.94f),
                            Color(0xFF07080C).copy(alpha = 0.98f)
                        )
                    )
                )
                .drawWithContent {
                    // Subtle frosted mist sheen on top half
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.45f
                        )
                    )
                    drawContent()
                    // Crisp top-center specular light beam
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                themeSpec.primary.copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0.85f),
                                themeSpec.secondary.copy(alpha = 0.45f),
                                Color.Transparent
                            ),
                            startX = size.width * 0.12f,
                            endX = size.width * 0.88f
                        ),
                        topLeft = Offset(0f, 0f),
                        size = Size(size.width, 1.3.dp.toPx())
                    )
                }
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            themeSpec.primary.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.06f)
                        )
                    ),
                    shape = capsuleShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (label, icon, index) ->
                val isSelected = activeTab == index
                val pillScaleState = animateFloatAsState(
                    targetValue = if (isSelected) 1.04f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "navPillScale_$index"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) themeSpec.primary else Color.White.copy(alpha = 0.54f),
                    animationSpec = tween(220),
                    label = "navTint_$index"
                )
                val itemShape = RoundedCornerShape(22.dp)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            val s = pillScaleState.value
                            scaleX = s
                            scaleY = s
                        }
                        .clip(itemShape)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                themeSpec.primary.copy(alpha = 0.26f),
                                                themeSpec.secondary.copy(alpha = 0.08f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 0.9.dp,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.45f),
                                                themeSpec.primary.copy(alpha = 0.40f),
                                                Color.Transparent
                                            )
                                        ),
                                        shape = itemShape
                                    )
                            } else {
                                Modifier
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = themeSpec.primary),
                            onClick = { onTabSelected(index) }
                        )
                        .padding(vertical = 8.dp, horizontal = 2.dp)
                        .testTag("tab_button_$index"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else iconTint,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Interactive Theme Option 1 (Classic Cosmic) vs Theme Option 2 (Obsidian Liquid Glass) selector
 * with the 5 Mood-Board Palettes, live preview, automatic widget sync note, and one-tap App Icon sync.
 */
@Composable
fun ThemePickerSection(
    themeStyle: AppThemeStyle,
    selectedPalette: LiquidGlassPalette,
    isArabic: Boolean,
    onSelectThemeStyle: (AppThemeStyle) -> Unit,
    onSelectPalette: (LiquidGlassPalette) -> Unit,
    onApplyAppIcon: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeSpec = LocalAppThemeSpec.current
    val textColor = Color.White
    val subtitleColor = Color(0xFFCBD5E1)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Palette,
                contentDescription = if (isArabic) "ثيم التطبيق" else "App Theme",
                tint = themeSpec.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) "ثيم التطبيق والويدجت" else "App & Widget Theme",
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) {
                        "أوبسيديان زجاج سائل مع 5 ألوان — يتحدث تلقائياً في التطبيق والويدجت"
                    } else {
                        "Obsidian Liquid Glass with 5 palettes — syncs across app & widgets"
                    },
                    color = subtitleColor,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Option 1 vs Option 2 visual cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThemeOptionPreviewCard(
                title = if (isArabic) "الكلاسيكي" else "Classic Cosmic",
                badge = if (isArabic) "خيار 1" else "Option 1",
                isSelected = themeStyle == AppThemeStyle.CLASSIC,
                accentColor = Color(0xFF38BDF8),
                secondaryColor = Color(0xFF818CF8),
                previewBase = Color(0xFF030714),
                isLiquidGlassPreview = false,
                icon = Icons.Filled.DarkMode,
                onClick = { onSelectThemeStyle(AppThemeStyle.CLASSIC) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_option_classic")
            )

            ThemeOptionPreviewCard(
                title = if (isArabic) "الزجاج السائل" else "Obsidian Glass",
                badge = if (isArabic) "خيار 2 • جديد" else "Option 2 • New",
                isSelected = themeStyle == AppThemeStyle.LIQUID_GLASS,
                accentColor = selectedPalette.primary,
                secondaryColor = selectedPalette.secondary,
                previewBase = selectedPalette.backgroundBase,
                isLiquidGlassPreview = true,
                icon = Icons.Filled.AutoAwesome,
                onClick = { onSelectThemeStyle(AppThemeStyle.LIQUID_GLASS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_option_liquid_glass")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 5 Mood-Board Obsidian Glass Palettes
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .border(
                    width = 1.dp,
                    color = if (themeStyle == AppThemeStyle.LIQUID_GLASS) {
                        themeSpec.primary.copy(alpha = 0.36f)
                    } else {
                        Color.White.copy(alpha = 0.10f)
                    },
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "ألوان أوبسيديان الزجاج السائل" else "Obsidian Glass Palettes",
                    color = if (themeStyle == AppThemeStyle.LIQUID_GLASS) themeSpec.primary else subtitleColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) selectedPalette.nameAr else selectedPalette.nameEn,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassPalette.entries.forEach { palette ->
                    val isChosen = selectedPalette == palette && themeStyle == AppThemeStyle.LIQUID_GLASS
                    val swatchScale by animateFloatAsState(
                        targetValue = if (isChosen) 1.06f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "swatchScale_${palette.key}"
                    )

                    Column(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = swatchScale
                                scaleY = swatchScale
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isChosen) palette.primary.copy(alpha = 0.14f) else Color.Transparent
                            )
                            .border(
                                width = if (isChosen) 1.2.dp else 1.dp,
                                color = if (isChosen) palette.primary else Color.White.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectPalette(palette) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("liquid_glass_color_${palette.key}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .shadow(
                                    elevation = if (isChosen) 10.dp else 2.dp,
                                    shape = CircleShape,
                                    ambientColor = palette.primary,
                                    spotColor = palette.primary
                                )
                                .clip(CircleShape)
                                .background(palette.backgroundBase)
                                .border(
                                    width = if (isChosen) 2.dp else 1.2.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.85f),
                                            palette.swatchGradientStart,
                                            palette.swatchGradientEnd
                                        )
                                    ),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            // Inner obsidian radiant orb core
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.primary.copy(alpha = 0.85f),
                                            palette.secondary.copy(alpha = 0.45f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.35f, size.height * 0.30f),
                                        radius = size.width * 0.65f
                                    ),
                                    radius = size.width * 0.65f,
                                    center = Offset(size.width * 0.35f, size.height * 0.30f)
                                )
                            }
                            if (isChosen) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = if (isArabic) "محدد" else "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (isArabic) palette.nameAr else palette.nameEn,
                            color = if (isChosen) Color.White else subtitleColor,
                            fontSize = 10.sp,
                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Live mini-preview & App Icon Sync row
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(240)) + expandVertically(),
                exit = fadeOut(tween(180)) + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                isDarkMode = true,
                                elevated = true
                            )
                            .clickable(onClick = onApplyAppIcon)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("sync_app_icon_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(themeSpec.backgroundBase)
                                    .border(1.dp, themeSpec.primary.copy(alpha = 0.70f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Apps,
                                    contentDescription = null,
                                    tint = themeSpec.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isArabic) "تحديث أيقونة التطبيق بنفس الثيم" else "Match Home App Icon to Theme",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isArabic) {
                                        if (themeStyle == AppThemeStyle.LIQUID_GLASS) "أيقونة أوبسيديان • ${selectedPalette.nameAr}" else "أيقونة الكلاسيكي الكوني"
                                    } else {
                                        if (themeStyle == AppThemeStyle.LIQUID_GLASS) "Obsidian Icon • ${selectedPalette.nameEn}" else "Classic Cosmic Icon"
                                    },
                                    color = subtitleColor,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(themeSpec.primary)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isArabic) "تطبيق" else "Apply",
                                color = themeSpec.onAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionPreviewCard(
    title: String,
    badge: String,
    isSelected: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    previewBase: Color,
    isLiquidGlassPreview: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(
                if (isSelected) accentColor.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f)
            )
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                brush = if (isSelected) {
                    Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.72f), accentColor, secondaryColor)
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.05f))
                    )
                },
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        // Mini visual mockup thumbnail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(previewBase)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (isLiquidGlassPreview) 0.24f else 0.14f),
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (isLiquidGlassPreview) {
                    // Sweeping diagonal aurora ribbon behind smoked obsidian mini-card
                    val path = Path().apply {
                        moveTo(-10f, size.height * 0.75f)
                        cubicTo(
                            size.width * 0.35f, size.height * 0.10f,
                            size.width * 0.70f, size.height * 0.90f,
                            size.width + 10f, size.height * 0.20f
                        )
                    }
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(listOf(secondaryColor, accentColor)),
                        style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    )
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.40f), Color.Transparent),
                            center = Offset(size.width * 0.80f, size.height * 0.75f),
                            radius = size.width * 0.70f
                        ),
                        radius = size.width * 0.70f,
                        center = Offset(size.width * 0.80f, size.height * 0.75f)
                    )
                }
            }

            // Mini smoked obsidian card with top light beam inside thumbnail
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.78f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(if (isLiquidGlassPreview) 10.dp else 6.dp))
                    .background(
                        if (isLiquidGlassPreview) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xD9151722),
                                    Color(0xEB090A10)
                                )
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xB3090D1E),
                                    Color(0xCC050918)
                                )
                            )
                        }
                    )
                    .drawWithContent {
                        drawContent()
                        if (isLiquidGlassPreview) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        accentColor,
                                        Color.White,
                                        secondaryColor,
                                        Color.Transparent
                                    )
                                ),
                                topLeft = Offset.Zero,
                                size = Size(size.width, 1.2.dp.toPx())
                            )
                        }
                    }
                    .border(
                        width = 0.8.dp,
                        color = if (isLiquidGlassPreview) Color.White.copy(alpha = 0.22f) else accentColor.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(if (isLiquidGlassPreview) 10.dp else 6.dp)
                    )
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.72f))
                    )
                }
            }

            // Mini floating obsidian glass dock preview at bottom
            if (isLiquidGlassPreview) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp)
                        .width(46.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC0B0D14))
                        .border(0.7.dp, accentColor.copy(alpha = 0.75f), CircleShape)
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color(0xFF020409),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = badge,
            color = if (isSelected) accentColor else Color(0xFF94A3B8),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
