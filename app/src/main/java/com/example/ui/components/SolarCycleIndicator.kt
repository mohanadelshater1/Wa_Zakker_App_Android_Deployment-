package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.calculation.PrayerTimes
import com.example.ui.theme.LocalAppThemeSpec
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Date
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SolarPhase {
    DAWN,
    SUNRISE,
    MORNING,
    MIDDAY,
    AFTERNOON,
    SUNSET,
    DUSK,
    NIGHT
}

@Immutable
data class SolarCycleState(
    val phase: SolarPhase,
    val isDaytime: Boolean,
    /**
     * Normalized position along the sun's horizon arc:
     * - Negative (< 0f): sun below eastern horizon before sunrise (peeking up during dawn)
     * - 0f..1f: sunrise (0f) -> zenith/noon (0.5f) -> sunset (1f)
     * - > 1f: sun sinking below western horizon during dusk
     */
    val sunArcProgress: Float,
    /** Normalized position of the crescent moon along the night arc (0f..1f). */
    val moonArcProgress: Float,
    /** Overall solar brightness from soft dawn/sunrise emergence (0.1f..0.4f) up to bright noon (1.0f). */
    val radianceIntensity: Float,
    /** Alpha for soft sunrise/daylight rays around the sun disk (0f..1f). */
    val rayAlpha: Float,
    /** Warm horizon glow intensity, peaking softly at dawn, sunrise, and sunset. */
    val horizonGlowAlpha: Float,
    /** Visibility of the sun orb (0f..1f). */
    val sunAlpha: Float,
    /** Visibility of the crescent moon (0f..1f). */
    val moonAlpha: Float,
    /** Visibility of subtle twinkling stars (0f..1f). */
    val starAlpha: Float,
    val skyTopColor: Color,
    val skyHorizonColor: Color,
    val celestialCoreColor: Color,
    val celestialHaloColor: Color,
    val horizonGlowColor: Color,
    val labelAr: String,
    val labelEn: String
)

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

private fun timeOfDayMillis(timeMillis: Long): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
    val h = cal.get(Calendar.HOUR_OF_DAY)
    val m = cal.get(Calendar.MINUTE)
    val s = cal.get(Calendar.SECOND)
    return ((h * 60L + m) * 60L + s) * 1000L
}

private fun timeOfDayMillis(date: Date): Long = timeOfDayMillis(date.time)

private fun smoothstep(edge: Float): Float {
    val x = edge.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun safeFraction(value: Long, start: Long, end: Long): Float {
    val span = (end - start).coerceAtLeast(1L)
    return ((value - start).toFloat() / span.toFloat()).coerceIn(0f, 1f)
}

private fun lerpFloat(start: Float, end: Float, fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return start + (end - start) * t
}

/**
 * Pure astronomical calculator translating the current time of day relative to today's
 * [PrayerTimes] into smooth, continuous sunrise/daylight/sunset/night visual parameters.
 */
fun calculateSolarCycleState(
    nowMillis: Long,
    prayerTimes: PrayerTimes?
): SolarCycleState {
    val nowTod = timeOfDayMillis(nowMillis)

    // Use real calculated prayer times or sensible defaults if location hasn't resolved yet
    val fajrTod = prayerTimes?.fajr?.let(::timeOfDayMillis) ?: (5L * 3600_000L)
    val sunriseTod = (prayerTimes?.sunrise?.let(::timeOfDayMillis) ?: (6L * 3600_000L + 15L * 60_000L))
        .coerceAtLeast(fajrTod + 20L * 60_000L)
    val dhuhrTod = (prayerTimes?.dhuhr?.let(::timeOfDayMillis) ?: (12L * 3600_000L + 15L * 60_000L))
        .coerceAtLeast(sunriseTod + 60L * 60_000L)
    val asrTod = (prayerTimes?.asr?.let(::timeOfDayMillis) ?: (15L * 3600_000L + 40L * 60_000L))
        .coerceAtLeast(dhuhrTod + 60L * 60_000L)
    val maghribTod = (prayerTimes?.maghrib?.let(::timeOfDayMillis) ?: (18L * 3600_000L + 15L * 60_000L))
        .coerceAtLeast(asrTod + 45L * 60_000L)
    val ishaTod = (prayerTimes?.isha?.let(::timeOfDayMillis) ?: (19L * 3600_000L + 30L * 60_000L))
        .coerceAtLeast(maghribTod + 35L * 60_000L)

    // Sunrise gradual-brightening window: first ~85 minutes after sunrise (or 28% of morning)
    val sunriseDuration = ((dhuhrTod - sunriseTod) * 0.28).toLong()
        .coerceIn(45L * 60_000L, 90L * 60_000L)
    val sunriseEndTod = sunriseTod + sunriseDuration

    // Sunset golden-hour window: last ~65 minutes before maghrib
    val sunsetStartTod = (maghribTod - 65L * 60_000L).coerceAtLeast(asrTod)

    // Colors kept refined and deep so the dome blends smoothly into dark glass hero cards
    val nightSkyTop = Color(0xFF070B1A)
    val nightSkyHorizon = Color(0xFF101935)
    val dawnSkyTop = Color(0xFF131936)
    val dawnSkyHorizon = Color(0xFF5A374C)
    val sunriseSkyTop = Color(0xFF1A2952)
    val sunriseSkyHorizon = Color(0xFF9E5A3C)
    val daySkyTop = Color(0xFF0E2954)
    val daySkyHorizon = Color(0xFF1D4E78)
    val sunsetSkyTop = Color(0xFF1E1B3A)
    val sunsetSkyHorizon = Color(0xFFA2453B)
    val duskSkyTop = Color(0xFF0F132B)
    val duskSkyHorizon = Color(0xFF3E2448)

    val softDawnSun = Color(0xFFFFB26B)
    val risingSun = Color(0xFFFFCF75)
    val brightNoonSun = Color(0xFFFFF4C2)
    val warmAfternoonSun = Color(0xFFFFD166)
    val sunsetSun = Color(0xFFFF784F)
    val moonSilver = Color(0xFFE2EEFF)
    val moonHalo = Color(0xFF93C5FD)

    return when {
        // 1. Pre-sunrise Dawn (Fajr -> Sunrise): soft gradual horizon light & peeking glow
        nowTod in fajrTod until sunriseTod -> {
            val t = safeFraction(nowTod, fajrTod, sunriseTod)
            val smoothT = smoothstep(t)
            SolarCycleState(
                phase = SolarPhase.DAWN,
                isDaytime = false,
                sunArcProgress = lerpFloat(-0.11f, 0.0f, smoothT),
                moonArcProgress = lerpFloat(0.86f, 0.98f, t),
                radianceIntensity = lerpFloat(0.08f, 0.30f, smoothT),
                rayAlpha = lerpFloat(0f, 0.14f, smoothT),
                horizonGlowAlpha = lerpFloat(0.16f, 0.56f, smoothT),
                sunAlpha = lerpFloat(0.20f, 0.85f, smoothT),
                moonAlpha = (1f - t * 1.45f).coerceIn(0f, 0.85f),
                starAlpha = (1f - t * 1.35f).coerceIn(0f, 0.75f),
                skyTopColor = lerp(nightSkyTop, dawnSkyTop, smoothT),
                skyHorizonColor = lerp(nightSkyHorizon, dawnSkyHorizon, smoothT),
                celestialCoreColor = softDawnSun,
                celestialHaloColor = Color(0xFFFF9A5A),
                horizonGlowColor = Color(0xFFFFA566),
                labelAr = "الفجر",
                labelEn = "Dawn"
            )
        }

        // 2. Sunrise Ascent (Sunrise -> Sunrise + ~85 min):
        // Sun rises out of the horizon with gentle warm light gradually intensifying to full brightness
        nowTod in sunriseTod until sunriseEndTod -> {
            val t = safeFraction(nowTod, sunriseTod, sunriseEndTod)
            val smoothT = smoothstep(t)
            val dayArc = safeFraction(nowTod, sunriseTod, maghribTod)
            SolarCycleState(
                phase = if (t < 0.58f) SolarPhase.SUNRISE else SolarPhase.MORNING,
                isDaytime = true,
                sunArcProgress = dayArc,
                moonArcProgress = 1f,
                radianceIntensity = lerpFloat(0.30f, 0.90f, smoothT),
                rayAlpha = lerpFloat(0.14f, 0.68f, smoothT),
                horizonGlowAlpha = lerpFloat(0.62f, 0.24f, smoothT),
                sunAlpha = lerpFloat(0.85f, 1.0f, smoothT),
                moonAlpha = 0f,
                starAlpha = 0f,
                skyTopColor = lerp(dawnSkyTop, daySkyTop, smoothT),
                skyHorizonColor = lerp(sunriseSkyHorizon, daySkyHorizon, smoothT),
                celestialCoreColor = lerp(risingSun, brightNoonSun, smoothT),
                celestialHaloColor = lerp(Color(0xFFFFA44D), Color(0xFFFFE082), smoothT),
                horizonGlowColor = lerp(Color(0xFFFF9B54), Color(0xFFFFD580), smoothT),
                labelAr = if (t < 0.58f) "الشروق" else "الضحى",
                labelEn = if (t < 0.58f) "Sunrise" else "Morning"
            )
        }

        // 3. Morning -> Solar Noon (SunriseEnd -> Dhuhr): bright climbing sunlight
        nowTod in sunriseEndTod until dhuhrTod -> {
            val t = safeFraction(nowTod, sunriseEndTod, dhuhrTod)
            val dayArc = safeFraction(nowTod, sunriseTod, maghribTod)
            val isNearNoon = t >= 0.72f
            SolarCycleState(
                phase = if (isNearNoon) SolarPhase.MIDDAY else SolarPhase.MORNING,
                isDaytime = true,
                sunArcProgress = dayArc,
                moonArcProgress = 1f,
                radianceIntensity = lerpFloat(0.90f, 1.0f, t),
                rayAlpha = lerpFloat(0.68f, 0.85f, t),
                horizonGlowAlpha = lerpFloat(0.24f, 0.16f, t),
                sunAlpha = 1f,
                moonAlpha = 0f,
                starAlpha = 0f,
                skyTopColor = daySkyTop,
                skyHorizonColor = daySkyHorizon,
                celestialCoreColor = brightNoonSun,
                celestialHaloColor = Color(0xFFFFE58F),
                horizonGlowColor = Color(0xFF7DD3FC),
                labelAr = if (isNearNoon) "الظهيرة" else "الضحى",
                labelEn = if (isNearNoon) "Midday" else "Morning"
            )
        }

        // 4. Midday -> Asr (Dhuhr -> Asr): bright sun gliding past zenith into afternoon
        nowTod in dhuhrTod until asrTod -> {
            val t = safeFraction(nowTod, dhuhrTod, asrTod)
            val dayArc = safeFraction(nowTod, sunriseTod, maghribTod)
            val isMidday = t < 0.45f
            SolarCycleState(
                phase = if (isMidday) SolarPhase.MIDDAY else SolarPhase.AFTERNOON,
                isDaytime = true,
                sunArcProgress = dayArc,
                moonArcProgress = 1f,
                radianceIntensity = lerpFloat(1.0f, 0.86f, t),
                rayAlpha = lerpFloat(0.85f, 0.62f, t),
                horizonGlowAlpha = lerpFloat(0.16f, 0.24f, t),
                sunAlpha = 1f,
                moonAlpha = 0f,
                starAlpha = 0f,
                skyTopColor = lerp(daySkyTop, Color(0xFF152A4F), t),
                skyHorizonColor = lerp(daySkyHorizon, Color(0xFF395370), t),
                celestialCoreColor = lerp(brightNoonSun, warmAfternoonSun, t),
                celestialHaloColor = lerp(Color(0xFFFFE58F), Color(0xFFFFC069), t),
                horizonGlowColor = lerp(Color(0xFF7DD3FC), Color(0xFFFFC978), t),
                labelAr = if (isMidday) "الظهيرة" else "العصر",
                labelEn = if (isMidday) "Midday" else "Afternoon"
            )
        }

        // 5. Afternoon -> Sunset (Asr -> Maghrib): warming golden hour descending into horizon
        nowTod in asrTod until maghribTod -> {
            val t = safeFraction(nowTod, asrTod, maghribTod)
            val smoothT = smoothstep(t)
            val dayArc = safeFraction(nowTod, sunriseTod, maghribTod)
            val isGoldenSunset = nowTod >= sunsetStartTod
            SolarCycleState(
                phase = if (isGoldenSunset) SolarPhase.SUNSET else SolarPhase.AFTERNOON,
                isDaytime = true,
                sunArcProgress = dayArc,
                moonArcProgress = 0f,
                radianceIntensity = lerpFloat(0.86f, 0.40f, smoothT),
                rayAlpha = lerpFloat(0.62f, 0.18f, smoothT),
                horizonGlowAlpha = lerpFloat(0.24f, 0.68f, smoothT),
                sunAlpha = lerpFloat(1.0f, 0.88f, smoothT),
                moonAlpha = 0f,
                starAlpha = 0f,
                skyTopColor = lerp(Color(0xFF152A4F), sunsetSkyTop, smoothT),
                skyHorizonColor = lerp(Color(0xFF395370), sunsetSkyHorizon, smoothT),
                celestialCoreColor = lerp(warmAfternoonSun, sunsetSun, smoothT),
                celestialHaloColor = lerp(Color(0xFFFFB347), Color(0xFFFF5E5B), smoothT),
                horizonGlowColor = lerp(Color(0xFFFFB86C), Color(0xFFFF6B57), smoothT),
                labelAr = if (isGoldenSunset) "الغروب" else "العصر",
                labelEn = if (isGoldenSunset) "Sunset" else "Afternoon"
            )
        }

        // 6. Dusk / Twilight (Maghrib -> Isha): sun dips beneath horizon as twilight fades & moon appears
        nowTod in maghribTod until ishaTod -> {
            val t = safeFraction(nowTod, maghribTod, ishaTod)
            val smoothT = smoothstep(t)
            SolarCycleState(
                phase = SolarPhase.DUSK,
                isDaytime = false,
                sunArcProgress = lerpFloat(1.0f, 1.11f, smoothT),
                moonArcProgress = lerpFloat(0.06f, 0.16f, t),
                radianceIntensity = lerpFloat(0.38f, 0.14f, smoothT),
                rayAlpha = 0f,
                horizonGlowAlpha = lerpFloat(0.62f, 0.10f, smoothT),
                sunAlpha = (1f - t * 1.45f).coerceIn(0f, 0.85f),
                moonAlpha = ((t - 0.22f) / 0.78f).coerceIn(0f, 0.92f),
                starAlpha = ((t - 0.28f) / 0.72f).coerceIn(0f, 0.80f),
                skyTopColor = lerp(sunsetSkyTop, duskSkyTop, smoothT),
                skyHorizonColor = lerp(sunsetSkyHorizon, duskSkyHorizon, smoothT),
                celestialCoreColor = lerp(sunsetSun, moonSilver, smoothT),
                celestialHaloColor = lerp(Color(0xFFFF6B57), moonHalo, smoothT),
                horizonGlowColor = lerp(Color(0xFFFF6E54), Color(0xFF7E4A8E), smoothT),
                labelAr = "الشفق",
                labelEn = "Dusk"
            )
        }

        // 7. Night (Isha -> midnight -> Fajr): calm crescent moon arc & gentle twinkling stars
        else -> {
            val nightSpan = (DAY_MILLIS - ishaTod) + fajrTod
            val elapsedNight = if (nowTod >= ishaTod) {
                nowTod - ishaTod
            } else {
                (DAY_MILLIS - ishaTod) + nowTod
            }
            val nightT = (elapsedNight.toFloat() / nightSpan.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
            SolarCycleState(
                phase = SolarPhase.NIGHT,
                isDaytime = false,
                sunArcProgress = -0.20f,
                moonArcProgress = lerpFloat(0.16f, 0.86f, nightT),
                radianceIntensity = 0.24f,
                rayAlpha = 0f,
                horizonGlowAlpha = 0.08f,
                sunAlpha = 0f,
                moonAlpha = 1f,
                starAlpha = 1f,
                skyTopColor = nightSkyTop,
                skyHorizonColor = nightSkyHorizon,
                celestialCoreColor = moonSilver,
                celestialHaloColor = moonHalo,
                horizonGlowColor = Color(0xFF38BDF8),
                labelAr = "الليل",
                labelEn = "Night"
            )
        }
    }
}

/**
 * Draws a crisp, minimalist 4-point iconic sparkle star (✦) using smooth quadratic curves.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawIconicSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}

/**
 * Large, frameless, iconic celestial sunrise/sunset/night emblem designed to fill the empty
 * trailing half of the Home screen Hero Prayer Card seamlessly without boxing or clutter,
 * while keeping all glow strictly localized so prayer text remains 100% crisp.
 */
@Composable
fun SolarCycleIndicator(
    prayerTimes: PrayerTimes?,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val themeSpec = LocalAppThemeSpec.current
    val isLiteMode = com.example.ui.theme.LocalPerformanceMode.current

    // Lightweight 30-second real-time ticker so the emblem transitions smoothly with the clock
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            currentTimeMillis = System.currentTimeMillis()
        }
    }

    val state = remember(currentTimeMillis, prayerTimes) {
        calculateSolarCycleState(currentTimeMillis, prayerTimes)
    }

    // Calm, silky ambient motion — disabled in Lite Mode to save GPU/CPU on older phones
    val haloBreathState = if (!isLiteMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "solar_iconic_ambient")
        infiniteTransition.animateFloat(
            initialValue = 0.93f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "halo_breath"
        )
    } else null
    val rayRotationState = if (!isLiteMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "solar_iconic_rays")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 36000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ray_rotation"
        )
    } else null
    val sparklePulseState = if (!isLiteMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "solar_iconic_sparkle")
        infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sparkle_pulse"
        )
    } else null

    val phaseLabel = if (isArabic) state.labelAr else state.labelEn
    val a11yDescription = if (isArabic) {
        "حالة الشمس والوقت من اليوم: $phaseLabel"
    } else {
        "Solar cycle phase: $phaseLabel"
    }

    val accentTint = if (themeSpec.isLiquidGlass) themeSpec.primary else Color(0xFFEADDFF)

    Column(
        modifier = modifier
            .height(142.dp)
            .testTag("solar_cycle_indicator")
            .semantics { contentDescription = a11yDescription },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val haloBreath = haloBreathState?.value ?: 1.0f
            val rayRotationDeg = rayRotationState?.value ?: 0f
            val sparklePulse = sparklePulseState?.value ?: 0.85f
            val w = size.width
            val h = size.height
            val minDim = minOf(w, h)
            val centerX = w * 0.5f
            val horizonY = h * 0.84f

            // Compact iconic arc path so the bold emblem moves gracefully while staying centered & commanding
            val orbitRadiusX = minDim * 0.24f
            val orbitRadiusY = h * 0.42f

            fun iconicPoint(progress: Float): Offset {
                val angleRad = PI * (1.0 - progress.toDouble())
                val x = centerX + (orbitRadiusX * cos(angleRad)).toFloat()
                val y = horizonY - (orbitRadiusY * sin(angleRad)).toFloat()
                return Offset(x, y)
            }

            // Clip rising/setting sun cleanly at the crisp horizon line
            clipRect(left = 0f, top = 0f, right = w, bottom = horizonY) {
                // 1. Localized soft horizon bloom during dawn, sunrise, and sunset
                if (state.horizonGlowAlpha > 0.04f) {
                    val glowRadius = minDim * (0.44f + state.radianceIntensity * 0.14f) * haloBreath
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                state.horizonGlowColor.copy(alpha = (state.horizonGlowAlpha * 0.48f).coerceIn(0f, 0.42f)),
                                state.horizonGlowColor.copy(alpha = (state.horizonGlowAlpha * 0.15f).coerceIn(0f, 0.14f)),
                                Color.Transparent
                            ),
                            center = Offset(centerX, horizonY),
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = Offset(centerX, horizonY)
                    )
                }

                // 2. Subtle iconic semicircular halo guide (minimalist geometric line, no noisy dashes)
                val guideRadius = minDim * 0.43f
                drawArc(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.13f),
                            Color.White.copy(alpha = 0.03f)
                        ),
                        startY = horizonY - guideRadius,
                        endY = horizonY
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(centerX - guideRadius, horizonY - guideRadius),
                    size = Size(guideRadius * 2f, guideRadius * 2f),
                    style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
                )

                // 3. Bold Iconic Sun (gradually rising from horizon with increasing brightness & emerging rays)
                if (state.sunAlpha > 0.03f) {
                    val sunPos = iconicPoint(state.sunArcProgress)
                    val coreRadius = minDim * (0.175f + state.radianceIntensity * 0.025f)

                    // Soft localized radiance glow that intensifies smoothly from sunrise -> bright daylight
                    val haloRadius = coreRadius * (2.15f + state.radianceIntensity * 0.70f) * haloBreath
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                state.celestialHaloColor.copy(alpha = (0.22f + state.radianceIntensity * 0.34f) * state.sunAlpha),
                                state.celestialHaloColor.copy(alpha = (0.07f + state.radianceIntensity * 0.12f) * state.sunAlpha),
                                Color.Transparent
                            ),
                            center = sunPos,
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = sunPos
                    )

                    // 8 crisp, iconic geometric sun-ray capsules that emerge & lengthen as the sun climbs
                    if (state.rayAlpha > 0.04f) {
                        val rayCount = 8
                        val rayStart = coreRadius * 1.34f
                        val rayLength = coreRadius * (0.26f + state.radianceIntensity * 0.28f) * haloBreath
                        val rayEnd = rayStart + rayLength
                        val rayStroke = 2.4.dp.toPx()

                        for (i in 0 until rayCount) {
                            val deg = rayRotationDeg + i * (360f / rayCount)
                            val rad = deg * (PI / 180.0)
                            val cosA = cos(rad).toFloat()
                            val sinA = sin(rad).toFloat()
                            drawLine(
                                color = state.celestialCoreColor.copy(
                                    alpha = (state.rayAlpha * 0.88f * state.sunAlpha).coerceIn(0f, 0.90f)
                                ),
                                start = Offset(sunPos.x + cosA * rayStart, sunPos.y + sinA * rayStart),
                                end = Offset(sunPos.x + cosA * rayEnd, sunPos.y + sinA * rayEnd),
                                strokeWidth = rayStroke,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Bold sculptural sun disk with crisp inner specular highlight
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (0.78f + state.radianceIntensity * 0.22f) * state.sunAlpha),
                                state.celestialCoreColor.copy(alpha = state.sunAlpha),
                                state.celestialHaloColor.copy(alpha = 0.92f * state.sunAlpha)
                            ),
                            center = Offset(sunPos.x - coreRadius * 0.18f, sunPos.y - coreRadius * 0.18f),
                            radius = coreRadius * 1.25f
                        ),
                        radius = coreRadius,
                        center = sunPos
                    )
                }

                // 4. Bold Iconic Crescent Moon & Minimalist 4-Point Sparkles (Night / Dusk)
                if (state.moonAlpha > 0.04f) {
                    val moonX = centerX + (state.moonArcProgress - 0.5f) * minDim * 0.20f
                    val moonY = horizonY - h * 0.44f
                    val moonPos = Offset(moonX, moonY)
                    val moonR = minDim * 0.25f

                    // Soft localized moonlight aura
                    val moonHaloR = moonR * 2.15f * haloBreath
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                state.celestialHaloColor.copy(alpha = 0.28f * state.moonAlpha),
                                accentTint.copy(alpha = 0.10f * state.moonAlpha),
                                Color.Transparent
                            ),
                            center = moonPos,
                            radius = moonHaloR
                        ),
                        radius = moonHaloR,
                        center = moonPos
                    )

                    // Sculptural geometric crescent moon
                    val fullMoonPath = Path().apply {
                        addOval(
                            Rect(
                                left = moonPos.x - moonR,
                                top = moonPos.y - moonR,
                                right = moonPos.x + moonR,
                                bottom = moonPos.y + moonR
                            )
                        )
                    }
                    val cutoutPath = Path().apply {
                        val cutOffsetX = moonR * 0.45f
                        val cutOffsetY = -moonR * 0.18f
                        val cutR = moonR * 0.86f
                        addOval(
                            Rect(
                                left = moonPos.x + cutOffsetX - cutR,
                                top = moonPos.y + cutOffsetY - cutR,
                                right = moonPos.x + cutOffsetX + cutR,
                                bottom = moonPos.y + cutOffsetY + cutR
                            )
                        )
                    }
                    val crescentPath = Path().apply {
                        op(fullMoonPath, cutoutPath, PathOperation.Difference)
                    }
                    drawPath(
                        path = crescentPath,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = state.moonAlpha),
                                Color(0xFFD8E8FF).copy(alpha = state.moonAlpha),
                                accentTint.copy(alpha = 0.72f * state.moonAlpha)
                            ),
                            start = Offset(moonPos.x - moonR, moonPos.y - moonR),
                            end = Offset(moonPos.x + moonR, moonPos.y + moonR)
                        )
                    )

                    // 2 crisp iconic 4-point sparkle stars (✦) flanking the crescent
                    if (state.starAlpha > 0.05f) {
                        val bigSparkleAlpha = (state.starAlpha * sparklePulse * 0.92f).coerceIn(0f, 0.95f)
                        val smallSparkleAlpha = (state.starAlpha * (1.35f - sparklePulse) * 0.82f).coerceIn(0f, 0.88f)
                        drawIconicSparkle(
                            center = Offset(moonPos.x + moonR * 0.92f, moonPos.y - moonR * 0.62f),
                            radius = 6.2.dp.toPx() * (0.90f + 0.14f * sparklePulse),
                            color = Color.White.copy(alpha = bigSparkleAlpha)
                        )
                        drawIconicSparkle(
                            center = Offset(moonPos.x + moonR * 1.24f, moonPos.y + moonR * 0.08f),
                            radius = 3.6.dp.toPx(),
                            color = accentTint.copy(alpha = smallSparkleAlpha)
                        )
                    }
                }
            }

            // 5. Sleek iconic horizon bar right below the celestial emblem
            val barHalfW = minDim * 0.36f
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        state.horizonGlowColor.copy(alpha = (0.38f + state.horizonGlowAlpha * 0.50f).coerceIn(0.32f, 0.88f)),
                        Color.White.copy(alpha = (0.45f + state.radianceIntensity * 0.35f).coerceIn(0.40f, 0.82f)),
                        state.horizonGlowColor.copy(alpha = (0.38f + state.horizonGlowAlpha * 0.50f).coerceIn(0.32f, 0.88f)),
                        Color.Transparent
                    ),
                    startX = centerX - barHalfW,
                    endX = centerX + barHalfW
                ),
                start = Offset(centerX - barHalfW, horizonY),
                end = Offset(centerX + barHalfW, horizonY),
                strokeWidth = 2.0.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Clean understated phase caption tucked neatly beneath the horizon bar
        Text(
            text = phaseLabel,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
