package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import android.os.VibrationEffect
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AuroraLiquidGlassBackground
import com.example.ui.components.CollapsibleHeaderLayout
import com.example.ui.components.FloatingLiquidGlassNavBar
import com.example.ui.components.ObsidianHeroPrayerCard
import com.example.ui.components.ReciterAvatar
import com.example.ui.components.ThemePickerSection
import com.example.ui.theme.LocalAppThemeSpec
import com.example.ui.theme.liquidGlassSurface
import com.example.data.calculation.CalculationMethod
import com.example.data.calculation.Madhab
import com.example.data.calculation.PrayerTimes
import com.example.data.model.ThikrItem
import com.example.data.model.SurahMetadata
import com.example.data.model.QuranMetadata
import com.example.ui.viewmodel.QuranVerse
import com.example.ui.viewmodel.QuranReciter
import com.example.ui.viewmodel.SajdahViewModel
import com.example.ui.viewmodel.QuranSurah
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*
import androidx.compose.ui.text.font.Font

private val AmiriQuranFontFamily = FontFamily(
    Font(resId = com.example.R.font.amiri_quran, weight = FontWeight.Normal),
    Font(resId = com.example.R.font.amiri_quran, weight = FontWeight.SemiBold),
    Font(resId = com.example.R.font.amiri_quran, weight = FontWeight.Bold)
)

@Composable
fun getQuranFontFamily(): FontFamily = AmiriQuranFontFamily

private fun lerpColor(start: Color, stop: Color, fraction: Float): Color {
    return Color(
        red = start.red + fraction * (stop.red - start.red),
        green = start.green + fraction * (stop.green - start.green),
        blue = start.blue + fraction * (stop.blue - start.blue),
        alpha = start.alpha + fraction * (stop.alpha - start.alpha)
    )
}

@Composable
fun Modifier.glacierCard(
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(24.dp),
    isDarkMode: Boolean = true
): Modifier = this.liquidGlassSurface(shape = shape, isDarkMode = isDarkMode)

@Composable
fun CosmicGlowBackground(
    modifier: Modifier = Modifier,
    isDarkMode: Boolean = true,
    isDynamicBackgroundEnabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val themeSpec = LocalAppThemeSpec.current
    if (isDarkMode && themeSpec.isLiquidGlass) {
        AuroraLiquidGlassBackground(
            themeSpec = themeSpec,
            modifier = modifier,
            isDynamicBackgroundEnabled = isDynamicBackgroundEnabled,
            content = content
        )
        return
    }

    val isLiteMode = com.example.ui.theme.LocalPerformanceMode.current
    val shouldAnimate = isDynamicBackgroundEnabled && !isLiteMode

    // Zero-recomposition ambient motion: disabled automatically in Lite Mode or when toggle is off
    val driftPhaseState = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "cosmic_bg_drift")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * kotlin.math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cosmic_drift_phase"
        )
    } else {
        null
    }
    val breathPhaseState = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "cosmic_bg_breath")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 11500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cosmic_breath_phase"
        )
    } else {
        null
    }

    if (isDarkMode) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF020409)) // True ultra-dark black space base
        ) {
            // Soft 5-stop Gaussian-feathered radial mist — no expensive full-screen RenderEffect blur needed
            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {
                val width = size.width
                val height = size.height
                val phase = driftPhaseState?.value ?: 0f
                val breath = breathPhaseState?.value ?: 0.5f
                val sinA = if (shouldAnimate) sin(phase.toDouble()).toFloat() else 0f
                val cosA = if (shouldAnimate) cos(phase.toDouble()).toFloat() else 0f
                val sinB = if (shouldAnimate) sin((phase * 1.4f + 1.2f).toDouble()).toFloat() else 0f
                val alphaScale = 0.90f + (breath * 0.20f)

                fun drawFeatheredWash(
                    center: androidx.compose.ui.geometry.Offset,
                    radius: Float,
                    coreColor: Color,
                    midColor: Color,
                    peakAlpha: Float
                ) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to coreColor.copy(alpha = peakAlpha),
                            0.28f to coreColor.copy(alpha = peakAlpha * 0.64f),
                            0.56f to midColor.copy(alpha = peakAlpha * 0.26f),
                            0.82f to midColor.copy(alpha = peakAlpha * 0.06f),
                            1.00f to Color.Transparent,
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                }

                // 1. Deep midnight indigo ambient mist
                drawFeatheredWash(
                    center = androidx.compose.ui.geometry.Offset(
                        width * (0.20f + sinA * 0.09f),
                        height * (0.18f + cosA * 0.06f)
                    ),
                    radius = width * 1.35f,
                    coreColor = Color(0xFF0F1B3C),
                    midColor = Color(0xFF0A1430),
                    peakAlpha = 0.42f * alphaScale
                )

                // 2. Soft diffused neon blue atmosphere - upper-right
                drawFeatheredWash(
                    center = androidx.compose.ui.geometry.Offset(
                        width * (0.92f - cosA * 0.10f),
                        height * (0.44f + sinA * 0.07f)
                    ),
                    radius = width * (1.35f + breath * 0.08f),
                    coreColor = Color(0xFF0A6EFA),
                    midColor = Color(0xFF003D99),
                    peakAlpha = 0.38f * alphaScale
                )

                // 3. Soft diffused royal ocean wash - lower-right
                drawFeatheredWash(
                    center = androidx.compose.ui.geometry.Offset(
                        width * (0.72f + sinB * 0.10f),
                        height * (0.86f - cosA * 0.05f)
                    ),
                    radius = width * 1.28f,
                    coreColor = Color(0xFF0052D4),
                    midColor = Color(0xFF1F5FBF),
                    peakAlpha = 0.44f * alphaScale
                )

                // 4. Deep sapphire ambient fill - bottom-left
                drawFeatheredWash(
                    center = androidx.compose.ui.geometry.Offset(
                        width * (0.12f + cosA * 0.08f),
                        height * (0.92f + sinA * 0.05f)
                    ),
                    radius = width * 1.20f,
                    coreColor = Color(0xFF002266),
                    midColor = Color(0xFF001644),
                    peakAlpha = 0.36f * alphaScale
                )
            }

            // Content overlay
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    } else {
        // Soft diffused pastel lavender/sky/peach atmosphere
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFE8EEFC))
        ) {
            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {
                val width = size.width
                val height = size.height
                val phase = driftPhaseState?.value ?: 0f
                val sinA = if (shouldAnimate) sin(phase.toDouble()).toFloat() else 0f
                val cosA = if (shouldAnimate) cos(phase.toDouble()).toFloat() else 0f

                val skyCenter = androidx.compose.ui.geometry.Offset(
                    width * (0.10f + sinA * 0.08f),
                    height * (0.15f + cosA * 0.05f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to Color(0xFFE0F2FE).copy(alpha = 0.92f),
                        0.45f to Color(0xFFEFF6FF).copy(alpha = 0.42f),
                        1.00f to Color.Transparent,
                        center = skyCenter,
                        radius = width * 1.35f
                    ),
                    radius = width * 1.35f,
                    center = skyCenter
                )

                val peachCenter = androidx.compose.ui.geometry.Offset(
                    width * (0.95f - cosA * 0.08f),
                    height * (0.45f + sinA * 0.06f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to Color(0xFFFDE8E8).copy(alpha = 0.88f),
                        0.45f to Color(0xFFFFF1F2).copy(alpha = 0.38f),
                        1.00f to Color.Transparent,
                        center = peachCenter,
                        radius = width * 1.30f
                    ),
                    radius = width * 1.30f,
                    center = peachCenter
                )

                val violetCenter = androidx.compose.ui.geometry.Offset(
                    width * (0.85f + sinA * 0.07f),
                    height * (0.90f - cosA * 0.05f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to Color(0xFFE0E7FF).copy(alpha = 0.92f),
                        0.45f to Color(0xFFEEF2FF).copy(alpha = 0.44f),
                        1.00f to Color.Transparent,
                        center = violetCenter,
                        radius = width * 1.40f
                    ),
                    radius = width * 1.40f,
                    center = violetCenter
                )
            }

            // Content overlay
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboard(viewModel: SajdahViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Preferences and Coordinates
    val locationName by viewModel.locationName.collectAsStateWithLifecycle()
    val latitude by viewModel.latitude.collectAsStateWithLifecycle()
    val longitude by viewModel.longitude.collectAsStateWithLifecycle()
    val prayerTimes by viewModel.prayerTimes.collectAsStateWithLifecycle()
    val nextPrayerName by viewModel.nextPrayerName.collectAsStateWithLifecycle()
    val nextPrayerCountdown by viewModel.nextPrayerTimeRemaining.collectAsStateWithLifecycle()
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isDynamicBackgroundEnabled by viewModel.isDynamicBackgroundEnabled.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableStateOf(0) }
    var showLocationDialog by remember { mutableStateOf(false) }

    // Back handling for clean user navigation across tabs and dialogs
    androidx.activity.compose.BackHandler(enabled = activeTab != 0 || showLocationDialog) {
        if (showLocationDialog) {
            showLocationDialog = false
        } else if (activeTab != 0) {
            activeTab = 0
        }
    }

    val tabs = listOf(
        Triple(viewModel.trans("المواقيت", "Prayers"), Icons.Filled.Timer, 0),
        Triple(viewModel.trans("القبلة", "Qibla"), Icons.Filled.CompassCalibration, 1),
        Triple(viewModel.trans("الأذكار", "Athkar"), Icons.Filled.Fingerprint, 2),
        Triple(viewModel.trans("القرآن", "Quran"), Icons.AutoMirrored.Filled.MenuBook, 3),
        Triple(viewModel.trans("الإعدادات", "Settings"), Icons.Filled.Settings, 4)
    )

    val themeSpec = LocalAppThemeSpec.current
    val navContainerColor = when {
        !isDarkMode -> Color(0xFFFFFFFF)
        themeSpec.isLiquidGlass -> themeSpec.glassCore.copy(alpha = 0.72f)
        else -> Color(0xFF060914)
    }
    val navBorderColor = when {
        !isDarkMode -> Color(0x1F0F172A)
        themeSpec.isLiquidGlass -> themeSpec.primary.copy(alpha = 0.34f)
        else -> Color(0xFF1E293B)
    }
    val navSelectedColor = if (isDarkMode) themeSpec.primary else Color(0xFF0284C7)
    val navIndicatorColor = if (isDarkMode) themeSpec.primary.copy(alpha = 0.18f) else Color(0x1A0284C7)
    val navUnselectedColor = if (isDarkMode) Color(0xFFF1F5F9).copy(alpha = 0.52f) else Color(0xFF0F172A).copy(alpha = 0.45f)

    // Adaptive edge-to-edge layout across phones, foldables, tablets, and landscape
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        val activeTabHost: @Composable (Modifier) -> Unit = { contentModifier ->
            Box(
                modifier = contentModifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (isWideScreen) Modifier.widthIn(max = 780.dp) else Modifier)
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                        },
                        label = "DashboardTabs"
                    ) { targetTab ->
                        when (targetTab) {
                            0 -> PrayerTimesTab(
                                viewModel = viewModel,
                                locationName = locationName,
                                latitude = latitude,
                                longitude = longitude,
                                prayerTimes = prayerTimes,
                                nextPrayerName = nextPrayerName,
                                nextPrayerCountdown = nextPrayerCountdown,
                                onLocationUpdateClick = { showLocationDialog = true },
                                onTabClick = { activeTab = it }
                            )
                            1 -> QiblaTab(viewModel = viewModel)
                            2 -> AthkarTab(viewModel = viewModel)
                            3 -> QuranTab(viewModel = viewModel)
                            4 -> SettingsTab(viewModel = viewModel)
                        }
                    }
                }
            }
        }

        if (isWideScreen) {
            CosmicGlowBackground(
                modifier = Modifier.fillMaxSize(),
                isDarkMode = isDarkMode,
                isDynamicBackgroundEnabled = isDynamicBackgroundEnabled
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = navContainerColor,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        tabs.forEach { (label, icon, index) ->
                            NavigationRailItem(
                                selected = activeTab == index,
                                onClick = { activeTab = index },
                                icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                                label = {
                                    Text(
                                        label,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = navSelectedColor,
                                    selectedTextColor = navSelectedColor,
                                    indicatorColor = navIndicatorColor,
                                    unselectedIconColor = navUnselectedColor,
                                    unselectedTextColor = navUnselectedColor
                                ),
                                modifier = Modifier.testTag("tab_button_$index")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    VerticalDivider(thickness = 1.dp, color = navBorderColor)
                    activeTabHost(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.End))
                    )
                }
            }
        } else {
            val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomNavClearance = if (themeSpec.isLiquidGlass && isDarkMode) {
                114.dp + navBarBottomInset
            } else {
                92.dp + navBarBottomInset
            }
            val classicFadeBase = if (isDarkMode) Color(0xFF040714) else Color(0xFFF3F6FF)

            CosmicGlowBackground(
                modifier = Modifier.fillMaxSize(),
                isDarkMode = isDarkMode,
                isDynamicBackgroundEnabled = isDynamicBackgroundEnabled
            ) {
                CompositionLocalProvider(
                    com.example.ui.components.LocalBottomNavClearance provides bottomNavClearance
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Full-bleed tab content extends behind the frosted bottom navigation veil
                        activeTabHost(
                            Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        )

                        // Floating frosted navigation bar with smooth fade-out veil above & beneath
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        ) {
                            if (themeSpec.isLiquidGlass && isDarkMode) {
                                FloatingLiquidGlassNavBar(
                                    tabs = tabs,
                                    activeTab = activeTab,
                                    onTabSelected = { activeTab = it }
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            brush = Brush.verticalGradient(
                                                0.00f to Color.Transparent,
                                                0.42f to classicFadeBase.copy(alpha = 0.78f),
                                                0.78f to classicFadeBase.copy(alpha = 0.96f),
                                                1.00f to classicFadeBase
                                            )
                                        )
                                ) {
                                    Spacer(modifier = Modifier.height(22.dp))
                                    NavigationBar(
                                        tonalElevation = 0.dp,
                                        containerColor = navContainerColor.copy(alpha = 0.95f),
                                        modifier = Modifier.border(
                                            1.dp,
                                            navBorderColor,
                                            RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                                        )
                                    ) {
                                        tabs.forEach { (label, icon, index) ->
                                            NavigationBarItem(
                                                selected = activeTab == index,
                                                onClick = { activeTab = index },
                                                icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                                                label = {
                                                    Text(
                                                        label,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.sp,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = navSelectedColor,
                                                    selectedTextColor = navSelectedColor,
                                                    indicatorColor = navIndicatorColor,
                                                    unselectedIconColor = navUnselectedColor,
                                                    unselectedTextColor = navUnselectedColor
                                                ),
                                                modifier = Modifier.testTag("tab_button_$index")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Geolocation Query Dialog
    if (showLocationDialog) {
        var queryLat by remember { mutableStateOf(latitude.toString()) }
        var queryLng by remember { mutableStateOf(longitude.toString()) }
        val initialQueryName = if (language == "en") {
            when {
                locationName.contains("القاهرة، مصر (الافتراضي)") -> "Cairo, Egypt (Default)"
                locationName.contains("القاهرة، مصر") -> "Cairo, Egypt"
                locationName.contains("مكة المكرمة، السعودية") -> "Mecca, Saudi Arabia"
                locationName.contains("الرياض، السعودية") -> "Riyadh, Saudi Arabia"
                locationName.contains("شمال سيناء، مصر") -> "North Sinai, Egypt"
                locationName.contains("الإسكندرية، مصر") -> "Alexandria, Egypt"
                locationName.contains("المنصورة، مصر") -> "Mansoura, Egypt"
                locationName.contains("دبي، الإمارات") -> "Dubai, UAE"
                locationName.contains("القدس الشريف، فلسطين") -> "Al-Quds, Palestine"
                locationName.contains("المدينة المنورة، السعودية") -> "Medina, Saudi Arabia"
                locationName.contains("موقعك الحالي (تلقائي)") -> "My Current Location (GPS)"
                else -> locationName
            }
        } else {
            locationName
        }
        var queryName by remember { mutableStateOf(initialQueryName) }
        var selectCityExpanded by remember { mutableStateOf(false) }

        val fusedLocationClient = remember { 
            LocationServices.getFusedLocationProviderClient(context) 
        }
        val dialogTextAlign = TextAlign.Start

        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = {
                Text(
                    viewModel.trans("تحديد الموقع الجغرافي", "Set Location Coordinates"),
                    fontWeight = FontWeight.Bold,
                    textAlign = dialogTextAlign,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        viewModel.trans(
                            "اختر مدينة شهيرة للضبط الفوري، أو احصل على موقعك التلقائي عبر الـ GPS، أو أدخل الإحداثيات يدوياً:",
                            "Choose a prominent city for instant setup, use automatic GPS, or input precision coordinates manually:"
                        ),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        textAlign = dialogTextAlign,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 1. Popular Cities Quick Picks
                    Button(
                        onClick = { selectCityExpanded = !selectCityExpanded },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                    ) {
                        Text(viewModel.trans("اختر مدينة شهيرة ▾", "Choose Popular City ▾"))
                    }

                    if (selectCityExpanded) {
                        val cities = listOf(
                            Triple(viewModel.trans("القاهرة، مصر", "Cairo, Egypt"), 30.0444, 31.2357),
                            Triple(viewModel.trans("مكة المكرمة، السعودية", "Mecca, Saudi Arabia"), 21.4225, 39.8262),
                            Triple(viewModel.trans("الرياض، السعودية", "Riyadh, Saudi Arabia"), 24.7136, 46.6753),
                            Triple(viewModel.trans("شمال سيناء، مصر", "North Sinai, Egypt"), 31.1250, 33.8000),
                            Triple(viewModel.trans("الإسكندرية، مصر", "Alexandria, Egypt"), 31.2001, 29.9187),
                            Triple(viewModel.trans("المنصورة، مصر", "Mansoura, Egypt"), 31.0409, 31.3785),
                            Triple(viewModel.trans("دبي، الإمارات", "Dubai, UAE"), 25.2048, 55.2708),
                            Triple(viewModel.trans("القدس الشريف، فلسطين", "Al-Quds, Palestine"), 31.7683, 35.2137),
                            Triple(viewModel.trans("المدينة المنورة، السعودية", "Medina, Saudi Arabia"), 24.4672, 39.6111)
                        )
                        cities.forEach { (name, lat, lng) ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    queryName = name
                                    queryLat = lat.toString()
                                    queryLng = lng.toString()
                                    selectCityExpanded = false
                                }
                            )
                        }
                    }

                    // 2. Automatic GPS Button
                    Button(
                        onClick = {
                            try {
                                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                                    if (loc != null) {
                                        queryLat = String.format(Locale.US, "%.4f", loc.latitude)
                                        queryLng = String.format(Locale.US, "%.4f", loc.longitude)
                                        coroutineScope.launch {
                                            queryName = viewModel.reverseGeocode(context, loc.latitude, loc.longitude)
                                        }
                                    }
                                }
                            } catch (e: SecurityException) {
                                // Handled permission
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = "GPS", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(viewModel.trans("تحديد تلقائي بالـ GPS", "Automated GPS Location"))
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 5.dp))

                    // 3. Manual coordinate Inputs
                    OutlinedTextField(
                        value = queryName,
                        onValueChange = { queryName = it },
                        label = { Text(viewModel.trans("أدخل اسم الموقع / المدينة", "Enter location name / city")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = queryLng,
                            onValueChange = { queryLng = it },
                            label = { Text(viewModel.trans("خط الطول", "Longitude")) },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = queryLat,
                            onValueChange = { queryLat = it },
                            label = { Text(viewModel.trans("خط العرض", "Latitude")) },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val latVal = (queryLat.toDoubleOrNull() ?: 30.0444).coerceIn(-85.0, 85.0)
                        val lngVal = (queryLng.toDoubleOrNull() ?: 31.2357).coerceIn(-180.0, 180.0)
                        viewModel.updateGeographicalLocation(latVal, lngVal, queryName.ifBlank { locationName })
                        showLocationDialog = false
                    }
                ) {
                    Text(viewModel.trans("حفظ وتحديث", "Save & Update"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) {
                    Text(viewModel.trans("إلغاء", "Cancel"))
                }
            }
        )
    }
}

// ==========================================
// 1. Prayer Times Tab Implementation
// ==========================================
@Composable
fun PrayerTimesTab(
    viewModel: SajdahViewModel,
    locationName: String,
    latitude: Double,
    longitude: Double,
    prayerTimes: PrayerTimes?,
    nextPrayerName: String,
    nextPrayerCountdown: String,
    onLocationUpdateClick: () -> Unit,
    onTabClick: (Int) -> Unit
) {
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val formatter = remember(language) { SimpleDateFormat("hh:mm a", Locale.forLanguageTag(language)) }

    val themeSpec = LocalAppThemeSpec.current
    // Dynamic color utilities for highest-contrast text in light theme
    val currentTextColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val currentSubtitleColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569)
    val currentAccentColor = if (isDarkMode) themeSpec.primary else Color(0xFF0284C7)

    // Live Bento content dependencies
    val morningList by viewModel.morningAthkar.collectAsStateWithLifecycle(emptyList())
    val eveningList by viewModel.eveningAthkar.collectAsStateWithLifecycle(emptyList())
    val qiblaBearing by viewModel.qiblaBearing.collectAsStateWithLifecycle()

    val bottomNavClearance = com.example.ui.components.LocalBottomNavClearance.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp + bottomNavClearance)
    ) {
        // Bento Header: Location & Timezone info
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Location Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onLocationUpdateClick() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = "Location",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        val displayLocName = if (language == "en") {
                            when {
                                locationName.contains("القاهرة، مصر (الافتراضي)") -> "Cairo, Egypt (Default)"
                                locationName.contains("القاهرة، مصر") -> "Cairo, Egypt"
                                locationName.contains("مكة المكرمة، السعودية") -> "Mecca, Saudi Arabia"
                                locationName.contains("الرياض، السعودية") -> "Riyadh, Saudi Arabia"
                                locationName.contains("شمال سيناء، مصر") -> "North Sinai, Egypt"
                                locationName.contains("الإسكندرية، مصر") -> "Alexandria, Egypt"
                                locationName.contains("المنصورة، مصر") -> "Mansoura, Egypt"
                                locationName.contains("دبي، الإمارات") -> "Dubai, UAE"
                                locationName.contains("القدس الشريف، فلسطين") -> "Al-Quds, Palestine"
                                locationName.contains("المدينة المنورة، السعودية") -> "Medina, Saudi Arabia"
                                locationName.contains("موقعك الحالي (تلقائي)") -> "My Location (GPS)"
                                else -> locationName
                            }
                        } else {
                            locationName
                        }
                        Text(
                            displayLocName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            viewModel.trans("موقع دقيق (انقر للضبط)", "Precise (Tap to set)"),
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Date Badge
                Column(horizontalAlignment = Alignment.End) {
                    val currentStr = remember(language) {
                        if (language == "en") {
                            SimpleDateFormat("EEE, d MMM", Locale.forLanguageTag("en")).format(Date())
                        } else {
                            SimpleDateFormat("EEEE، d MMMM", Locale.forLanguageTag("ar")).format(Date())
                        }
                    }
                    Text(
                        currentStr,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        viewModel.getHijriDateString(),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Hero Next Prayer Countdown Card (Classic Cosmic Gradient OR Mood-Board Obsidian Smoked Glass)
        item {
            val upcomingLabel = viewModel.trans("الصلاة القادمة", "UPCOMING PRAYER")
            val prayerTitle = if (language == "en") {
                "Prayer: " + viewModel.localizePrayerName(nextPrayerName)
            } else {
                "صلاة " + viewModel.localizePrayerName(nextPrayerName)
            }
            val remainingLabel = viewModel.trans("تبقّت", "Remaining")

            val isArabic = language != "en"

            if (themeSpec.isLiquidGlass && isDarkMode) {
                ObsidianHeroPrayerCard(
                    upcomingLabel = upcomingLabel,
                    prayerTitle = prayerTitle,
                    countdownText = nextPrayerCountdown,
                    remainingLabel = remainingLabel,
                    prayerTimes = prayerTimes,
                    isArabic = isArabic
                )
            } else {
                val isLiteMode = com.example.ui.theme.LocalPerformanceMode.current
                val animatedProgressState = if (!isLiteMode) {
                    val infiniteTransition = rememberInfiniteTransition(label = "gemini_gradient")
                    infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(8500, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "progress"
                    )
                } else null

                val geminiColors = remember {
                    listOf(
                        Color(0xFF0F1B3E), // Deep Blue Indigo
                        Color(0xFF003D3B), // Deep Turquoise/Teal
                        Color(0xFF2C0A4E), // Dark Purplish Amethyst
                        Color(0xFF051B1D), // Charcoal-Teal
                        Color(0xFF0F1B3E)  // Loop back
                    )
                }

                Card(
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 178.dp)
                        .clip(RoundedCornerShape(28.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 178.dp)
                            .drawBehind {
                                // Pure GPU draw pass — static in Lite Mode for smooth older-device scrolling
                                val progress = animatedProgressState?.value ?: 0f
                                val count = geminiColors.size - 1
                                val offset = (progress * count).toInt()
                                val fraction = (progress * count) - offset
                                val shifted = List(count + 1) { i ->
                                    val baseIdx = if (i == count) 0 else i
                                    val idx = (baseIdx + offset) % count
                                    val nextIdx = (idx + 1) % count
                                    lerpColor(geminiColors[idx], geminiColors[nextIdx], fraction)
                                }
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = shifted,
                                        start = androidx.compose.ui.geometry.Offset.Zero,
                                        end = androidx.compose.ui.geometry.Offset(
                                            size.width * (1.05f + progress * 0.1f),
                                            size.height * 1.15f
                                        )
                                    )
                                )
                            }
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
                                Column {
                                    Text(
                                        text = upcomingLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFEADDFF),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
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
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFEADDFF).copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = nextPrayerCountdown,
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            com.example.ui.components.SolarCycleIndicator(
                                prayerTimes = prayerTimes,
                                isArabic = isArabic,
                                modifier = Modifier.weight(0.85f)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Bento Row (Compass & Monthly Counts)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Qibla Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 128.dp)
                        .fillMaxHeight()
                        .clickable { onTabClick(1) }
                        .glacierCard(RoundedCornerShape(24.dp), isDarkMode = isDarkMode),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                viewModel.trans("القبلة", "Qibla"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = currentAccentColor
                            )
                            Icon(
                                Icons.Filled.Explore,
                                contentDescription = viewModel.trans("قِبلة", "Qibla"),
                                tint = currentAccentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .border(1.5.dp, currentAccentColor.copy(alpha = 0.3f), CircleShape)
                                    .background(if (isDarkMode) Color(0x11FFFFFF) else Color(0x0A0F172A)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Navigation,
                                    contentDescription = null,
                                    tint = if (isDarkMode) themeSpec.secondary else Color(0xFF4F46E5), // Beautiful dynamic arrow color
                                    modifier = Modifier
                                        .size(24.dp)
                                        .graphicsLayer {
                                            rotationZ = qiblaBearing.toFloat()
                                        }
                                )
                            }
                        }
                    }
                }

                // Daily Azkar Card
                val completedAthkar = morningList.sumOf { it.currentCount } + eveningList.sumOf { it.currentCount }
                val targetAthkar = morningList.sumOf { it.countTarget } + eveningList.sumOf { it.countTarget }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 128.dp)
                        .fillMaxHeight()
                        .clickable { onTabClick(2) }
                        .glacierCard(RoundedCornerShape(24.dp), isDarkMode = isDarkMode),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                viewModel.trans("الأذكار والورد", "Daily Athkar"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = currentAccentColor
                            )
                            Icon(
                                Icons.Filled.Fingerprint,
                                contentDescription = viewModel.trans("أذكار", "Athkar"),
                                tint = currentAccentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column {
                            Text(
                                viewModel.trans("النسبة المكتملة لليوم", "Completed ratio today"),
                                fontSize = 10.sp,
                                color = currentSubtitleColor,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (language == "en") "$completedAthkar / $targetAthkar praises" else "$completedAthkar / $targetAthkar تسبيحة",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = currentTextColor
                            )
                        }
                    }
                }
            }
        }

        // Prayer Schedule Title
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    viewModel.trans("مواقيت الصلاة لليوم", "Today's Prayers"),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = currentTextColor,
                    letterSpacing = 0.5.sp
                )
                Text(
                    viewModel.trans("تلقائي وعالي الدقة", "Automated & Precise"),
                    fontSize = 11.sp,
                    color = currentAccentColor,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
        }

        // Each individual prayer card
        if (prayerTimes != null) {
            val nowTime = Date()
            data class PrayerItem(val id: String, val name: String, val time: Date, val icon: ImageVector, val subtitle: String)
            val prayerList = listOf(
                PrayerItem("الفجر", viewModel.trans("الفجر", "Fajr"), prayerTimes.fajr, Icons.Outlined.LightMode, viewModel.trans("صلاة الفجر وورد الاستيقاظ", "Fajr prayer & Wake-up spiritual tracker")),
                PrayerItem("الشروق", viewModel.trans("الشروق", "Sunrise"), prayerTimes.sunrise, Icons.Outlined.WbTwilight, viewModel.trans("وقت انتهاء صلاة الصبح", "Sunrise & end of morning prayers")),
                PrayerItem("الظهر", viewModel.trans("الظهر", "Dhuhr"), prayerTimes.dhuhr, Icons.Outlined.WbSunny, viewModel.trans("صلاة الظهر ووقت البركة", "Noon blessing & Dhuhr prayers")),
                PrayerItem("العصر", viewModel.trans("العصر", "Asr"), prayerTimes.asr, Icons.Outlined.Brightness4, viewModel.trans("صلاة الوسطى والمغفرة", "Blessed mid-day helper & Asr")),
                PrayerItem("المغرب", viewModel.trans("المغرب", "Maghrib"), prayerTimes.maghrib, Icons.Outlined.NightsStay, viewModel.trans("موعد الإفطار والمساء", "Sunset prayer & evening transition")),
                PrayerItem("العشاء", viewModel.trans("العشاء", "Isha"), prayerTimes.isha, Icons.Outlined.Brightness3, viewModel.trans("صلاة العشاء والقيام", "Night prayer & peaceful rest"))
            )

            items(prayerList) { item ->
                val formatText = formatter.format(item.time)
                val isActive = item.id == nextPrayerName || (nextPrayerName == "الفجر (غداً)" && item.id == "الفجر")

                val activeBg = if (isDarkMode) themeSpec.primary.copy(alpha = 0.22f) else Color(0x200284C7)
                val activeBorder = if (isDarkMode) themeSpec.primary else Color(0xFF0284C7)
                val activeAccent = if (isDarkMode) themeSpec.primary else Color(0xFF0284C7)

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .then(
                            if (isActive) {
                                Modifier
                                    .background(activeBg, RoundedCornerShape(20.dp))
                                    .border(1.5.dp, activeBorder, RoundedCornerShape(20.dp))
                            } else {
                                Modifier.glacierCard(RoundedCornerShape(20.dp), isDarkMode = isDarkMode)
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isActive) activeAccent else (if (isDarkMode) Color(0x19FFFFFF) else Color(0x0F0F172A))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    item.icon,
                                    contentDescription = item.name,
                                    tint = if (isActive) (if (isDarkMode) Color(0xFF020409) else Color.White) else activeAccent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.name,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = if (isActive) activeAccent else (if (isDarkMode) Color.White else Color(0xFF0F172A)),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    item.subtitle,
                                    fontSize = 11.sp,
                                    color = if (isActive) (if (isDarkMode) Color(0xFFE0F2FE) else Color(0xFF0369A1)) else (if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569)),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                formatText,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = if (isActive) activeAccent else (if (isDarkMode) Color.White else Color(0xFF0F172A)),
                                maxLines = 1,
                                softWrap = false
                            )
                            if (isActive) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(activeAccent)
                                )
                            }
                        }
                    }
                }
            }

            item {
                var isForecastExpanded by remember { mutableStateOf(false) }
                Spacer(modifier = Modifier.height(16.dp))
                
                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(Modifier.glacierCard(RoundedCornerShape(20.dp), isDarkMode = isDarkMode))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isForecastExpanded = !isForecastExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Today,
                                    contentDescription = null,
                                    tint = currentAccentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = viewModel.trans("مواقيت الصلاة لـ 10 أيام قادمة", "10-Day Prayer Forecast"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = currentTextColor
                                )
                            }
                            Icon(
                                imageVector = if (isForecastExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = currentAccentColor
                            )
                        }

                        if (isForecastExpanded) {
                            val forecastList = remember(latitude, longitude, prayerTimes) {
                                viewModel.getPrayerTimesForNext10Days()
                            }
                            val dayFormatter = remember(language) { SimpleDateFormat("EEEE, d MMMM", Locale.forLanguageTag(language)) }
                            val timeFormatter = remember(language) { SimpleDateFormat("hh:mm a", Locale.forLanguageTag(language)) }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                forecastList.forEachIndexed { index, (date, times) ->
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isDarkMode) Color(0x1AFFFFFF) else Color(0x0F0F172A)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (index == 0) viewModel.trans("اليوم", "Today") else dayFormatter.format(date),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = currentAccentColor
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            val compactFormat = { d: Date ->
                                                timeFormatter.format(d)
                                                    .replace(" AM", "")
                                                    .replace(" PM", "")
                                                    .replace("ص", "")
                                                    .replace("م", "")
                                                    .trim()
                                            }
                                            val forecastEntries = listOf(
                                                viewModel.trans("الفجر", "Fajr") to compactFormat(times.fajr),
                                                viewModel.trans("الظهر", "Dhuhr") to compactFormat(times.dhuhr),
                                                viewModel.trans("العصر", "Asr") to compactFormat(times.asr),
                                                viewModel.trans("المغرب", "Maghrib") to compactFormat(times.maghrib),
                                                viewModel.trans("العشاء", "Isha") to compactFormat(times.isha)
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                forecastEntries.forEach { (label, timeStr) ->
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text(
                                                            label,
                                                            fontSize = 10.sp,
                                                            color = currentSubtitleColor,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            timeStr,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = currentTextColor,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                CircularProgressIndicator(modifier = Modifier.padding(24.dp))
            }
        }
    }
}

data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

// ==========================================
// 2. Qibla Compass Tab Implementation
// ==========================================
@Composable
fun QiblaTab(viewModel: SajdahViewModel) {
    val qiblaBearing by viewModel.qiblaBearing.collectAsStateWithLifecycle()
    val locationName by viewModel.locationName.collectAsStateWithLifecycle()
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

    val qiblaAlign = Alignment.Start
    val qiblaTextAlign = TextAlign.Start

    val themeSpec = LocalAppThemeSpec.current
    val qiblaTextColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val qiblaAccentColor = if (isDarkMode) themeSpec.primary else Color(0xFF0284C7)
    val qiblaSubtitleColor = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569)

    val bottomNavClearance = com.example.ui.components.LocalBottomNavClearance.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + bottomNavClearance),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            viewModel.trans("اتجاه القِبلة الدقيق", "Accurate Qibla Direction"),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = qiblaTextColor
        )
        val displayLocName = if (language == "en") {
            when {
                locationName.contains("القاهرة، مصر (الافتراضي)") -> "Cairo, Egypt (Default)"
                locationName.contains("القاهرة، مصر") -> "Cairo, Egypt"
                locationName.contains("مكة المكرمة، السعودية") -> "Mecca, Saudi Arabia"
                locationName.contains("الرياض، السعودية") -> "Riyadh, Saudi Arabia"
                locationName.contains("شمال سيناء، مصر") -> "North Sinai, Egypt"
                locationName.contains("الإسكندرية، مصر") -> "Alexandria, Egypt"
                locationName.contains("المنصورة، مصر") -> "Mansoura, Egypt"
                locationName.contains("دبي، الإمارات") -> "Dubai, UAE"
                locationName.contains("القدس الشريف، فلسطين") -> "Al-Quds, Palestine"
                locationName.contains("المدينة المنورة، السعودية") -> "Medina, Saudi Arabia"
                locationName.contains("موقعك الحالي (تلقائي)") -> "My Location (GPS)"
                else -> locationName
            }
        } else {
            locationName
        }
        Text(
            displayLocName,
            fontSize = 14.sp,
            color = qiblaAccentColor,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(24.dp))

        // Large high-precision custom sensor compass
        QiblaCompassView(qiblaBearing = qiblaBearing, viewModel = viewModel)

        Spacer(modifier = Modifier.height(30.dp))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .glacierCard(RoundedCornerShape(24.dp), isDarkMode = isDarkMode),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    viewModel.trans("توجيهات الاستخدام:", "How to Use:"),
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    color = qiblaAccentColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = qiblaTextAlign
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    viewModel.trans(
                        "ضع الهاتف على سطح مستوِ تماماً وبعيداً عن الأجهزة الإلكترونية أو المغناطيسية. قم بلف الهاتف حتى تتماشى الإبرة الذهبية مع مؤشر القبلة الدائري ويهتز الهاتف.",
                        "Place your phone completely flat, away from electronic or magnetic devices. Face the golden needle matching the circular Qibla indicator and let the phone vibrate once aligned."
                    ),
                    fontSize = 12.sp,
                    color = qiblaSubtitleColor,
                    textAlign = qiblaTextAlign,
                    modifier = Modifier.fillMaxWidth(),
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
fun QiblaCompassView(qiblaBearing: Double, viewModel: SajdahViewModel) {
    val context = LocalContext.current
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    var headingAngle by remember { mutableStateOf(0f) }

    // Low pass filter buffers
    val lastAccelerometer = remember { FloatArray(3) }
    val lastMagnetometer = remember { FloatArray(3) }
    var lastAccelerometerSet by remember { mutableStateOf(false) }
    var lastMagnetometerSet by remember { mutableStateOf(false) }

    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    var wasAligned by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val rotationMatrix = FloatArray(9)
        val inclinationMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null || event.values == null) return
                val copyLen = minOf(event.values.size, 3)
                if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    System.arraycopy(event.values, 0, lastAccelerometer, 0, copyLen)
                    lastAccelerometerSet = true
                } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    System.arraycopy(event.values, 0, lastMagnetometer, 0, copyLen)
                    lastMagnetometerSet = true
                }

                if (lastAccelerometerSet && lastMagnetometerSet) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, inclinationMatrix, lastAccelerometer, lastMagnetometer)) {
                        SensorManager.getOrientation(rotationMatrix, orientation)

                        val azimuthRad = orientation[0]
                        var azimuthDeg = Math.toDegrees(azimuthRad.toDouble()).toFloat()
                        azimuthDeg = (azimuthDeg + 360f) % 360f

                        // Rotation interpolation (Lerp Angular)
                        val diff = azimuthDeg - headingAngle
                        val normalizedDiff = when {
                            diff < -180f -> diff + 360f
                            diff > 180f -> diff - 360f
                            else -> diff
                        }
                        headingAngle = (headingAngle + normalizedDiff * 0.15f + 360f) % 360f
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (sensorManager != null && accelerometer != null && magnetometer != null) {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
            sensorManager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_GAME)
        }

        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    val angleToKaabaDegrees = qiblaBearing.toFloat()
    // Target display visual offset relative to current device orientation:
    val rotatedDialDegrees = -headingAngle
    val rotatedNeedleDegrees = angleToKaabaDegrees - headingAngle

    val diffRaw = abs(rotatedNeedleDegrees % 360f)
    val alignmentDiff = if (diffRaw > 180f) 360f - diffRaw else diffRaw
    val isAligned = alignmentDiff <= 5.0f

    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(100)
                }
            } catch (e: Exception) {
                // Skip crash
            }
            wasAligned = true
        } else if (!isAligned) {
            wasAligned = false
        }
    }

    val animatedScaleState = animateFloatAsState(targetValue = if (isAligned) 1.05f else 1f, label = "AlignedScale")
    val themeSpec = LocalAppThemeSpec.current
    val compassAccent = if (isAligned) Color(0xFF10B981) else if (isDarkMode) themeSpec.primary else Color(0xFF0284C7)
    val compassText = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val compassTickUnselected = if (isDarkMode) themeSpec.primary.copy(alpha = 0.16f) else Color(0x1A0284C7)
    val compassBorderColor = if (isDarkMode) themeSpec.primary.copy(alpha = 0.24f) else Color(0x190284C7)
    val compassJewel = if (isAligned) Color(0xFF10B981) else if (isDarkMode) themeSpec.secondary else Color(0xFF4F46E5)
    val ambientGlowColor = if (isAligned) compassAccent.copy(alpha = 0.25f) else Color.Transparent

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val compassSize = (maxWidth * 0.74f).coerceIn(200.dp, 280.dp)
        val labelInset = compassSize * 0.065f
        val bannerOffsetY = compassSize * 0.215f

        // Force LTR layout inside the physical compass dial so East is always right and West is always left
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .size(compassSize)
                    .graphicsLayer {
                        val s = animatedScaleState.value
                        scaleX = s
                        scaleY = s
                    }
                    .border(BorderStroke(if (isAligned) 4.dp else 2.dp, if (isAligned) compassAccent else compassBorderColor), CircleShape)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (isAligned) {
                        drawCircle(
                            color = ambientGlowColor,
                            radius = size.minDimension / 2f
                        )
                    }
                }

                // 1. Compass DIAL (Rotates relative to azimuth heading)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = rotatedDialDegrees },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = size.minDimension / 2f
                        val radius = center - (size.minDimension * 0.07f)

                        for (angle in 0 until 360 step 15) {
                            val angleRad = Math.toRadians(angle.toDouble())
                            val tickLen = if (angle % 90 == 0) 12.dp.toPx() else 6.dp.toPx()
                            val startX = (center + (radius - tickLen) * sin(angleRad)).toFloat()
                            val startY = (center - (radius - tickLen) * cos(angleRad)).toFloat()
                            val endX = (center + radius * sin(angleRad)).toFloat()
                            val endY = (center - radius * cos(angleRad)).toFloat()
                            drawLine(
                                color = if (angle % 90 == 0) compassAccent else compassTickUnselected,
                                start = androidx.compose.ui.geometry.Offset(startX, startY),
                                end = androidx.compose.ui.geometry.Offset(endX, endY),
                                strokeWidth = if (angle % 90 == 0) 2.5f else 1.5f
                            )
                        }
                    }

                    // Cardinal directions: North (top), East (right), South (bottom), West (left)
                    Text(viewModel.trans("ش", "N"), color = Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = labelInset))
                    Text(viewModel.trans("ق", "E"), color = compassText, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.align(Alignment.CenterEnd).padding(end = labelInset))
                    Text(viewModel.trans("ج", "S"), color = compassText, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = labelInset))
                    Text(viewModel.trans("غ", "W"), color = compassText, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.align(Alignment.CenterStart).padding(start = labelInset))
                }

                // 2. Golden Kaaba Needle (Rotates relative to Kaaba bearing)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = rotatedNeedleDegrees },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = size.minDimension / 2f
                        val rawRadius = center - (size.minDimension * 0.125f)

                        val needlePath = Path().apply {
                            moveTo(center, center - rawRadius)
                            lineTo(center - 11.dp.toPx(), center - rawRadius + 36.dp.toPx())
                            lineTo(center, center - rawRadius + 27.dp.toPx())
                            lineTo(center + 11.dp.toPx(), center - rawRadius + 36.dp.toPx())
                            close()
                        }
                        drawPath(path = needlePath, color = compassAccent)
                        drawPath(
                            path = needlePath,
                            color = if (isDarkMode) Color.White else Color(0x330F172A),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(compassJewel)
                    )
                }

                // Alignment result banner at lower center
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset(y = bannerOffsetY)
                ) {
                    Text(
                        text = "${angleToKaabaDegrees.toInt()}°",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = compassJewel
                    )
                    if (isAligned) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(compassAccent)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = viewModel.trans("جاهز للصلاة", "Aligned"),
                                color = if (isDarkMode) Color(0xFF03050C) else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. Athkar & Sibha Tab Implementation
// ==========================================
@Composable
fun AthkarTab(viewModel: SajdahViewModel) {
    val context = LocalContext.current
    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    val morningList by viewModel.morningAthkar.collectAsStateWithLifecycle(emptyList())
    val eveningList by viewModel.eveningAthkar.collectAsStateWithLifecycle(emptyList())
    val afterPrayerList by viewModel.afterPrayerAthkar.collectAsStateWithLifecycle(emptyList())
    val customSibhaList by viewModel.customSibhaAthkar.collectAsStateWithLifecycle(emptyList())

    var mainCategoryIndex by rememberSaveable { mutableStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

    val athkarTextAlign = TextAlign.Start

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            viewModel.trans("الأذكار والتسابيح اليومية", "Daily Dhikr & Prayers"),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDarkMode) Color.White else Color(0xFF0F172A),
            textAlign = TextAlign.Center
        )
        Text(
            viewModel.trans("اضغط على بطاقة الذكر للعد والاهتزاز", "Tap a card to increment count and vibrate"),
            fontSize = 12.sp,
            color = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Tab category links
        val athkarThemeSpec = LocalAppThemeSpec.current
        ScrollableTabRow(
            selectedTabIndex = mainCategoryIndex,
            edgePadding = 5.dp,
            containerColor = Color.Transparent,
            contentColor = athkarThemeSpec.primary,
            modifier = Modifier.fillMaxWidth()
        ) {
            val tabsLabel = listOf(
                viewModel.trans("أذكار الصباح", "Morning"),
                viewModel.trans("أذكار المساء", "Evening"),
                viewModel.trans("بعد الصلاة", "After Salah"),
                viewModel.trans("السبحة الإلكترونية", "Electronic Sibha")
            )
            tabsLabel.forEachIndexed { idx, label ->
                Tab(
                    selected = mainCategoryIndex == idx,
                    onClick = { mainCategoryIndex = idx },
                    text = { Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Display category lists or the giant Sibha tapper
        when (mainCategoryIndex) {
            0 -> AthkarListView(morningList, "morning", viewModel, vibrator)
            1 -> AthkarListView(eveningList, "evening", viewModel, vibrator)
            2 -> AthkarListView(afterPrayerList, "after_prayer", viewModel, vibrator)
            3 -> SibhaView(customSibhaList, viewModel, vibrator, onAddNewClick = { showAddDialog = true })
        }
    }

    // Add Custom Sibha Tab Dialog
    if (showAddDialog) {
        var textInput by remember { mutableStateOf("") }
        var targetInput by remember { mutableStateOf("33") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = {
                Text(
                    viewModel.trans("إضافة ذكر أو تسبيح مخصص", "Add Custom Dhikr / Praise"),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = athkarTextAlign
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        label = { Text(viewModel.trans("الذكر / التسبيح", "Dhikr / Praise Text")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it },
                        label = { Text(viewModel.trans("العدد المستهدف (مثال: 33، 100)", "Target Limit (e.g. 33, 100)")) },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val tar = (targetInput.toIntOrNull() ?: 33).coerceAtLeast(1)
                        if (textInput.isNotBlank()) {
                            viewModel.addCustomThikr(textInput.trim(), tar)
                        }
                        showAddDialog = false
                    }
                ) {
                    Text(viewModel.trans("إضافة", "Add"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(viewModel.trans("إلغاء", "Cancel"))
                }
            }
        )
    }
}

@Composable
fun AthkarListView(
    items: List<ThikrItem>,
    category: String,
    viewModel: SajdahViewModel,
    vibrator: Vibrator?
) {
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val listTextAlign = TextAlign.Start

    val themeSpec = LocalAppThemeSpec.current
    // Dynamic color configurations
    val textColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtitleColor = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569)
    val accentColor = if (isDarkMode) themeSpec.primary else Color(0xFF0284C7)
    val trackBgColor = if (isDarkMode) Color(0x22FFFFFF) else Color(0x190F172A)
    val nonActiveBg = if (isDarkMode) themeSpec.primary.copy(alpha = 0.22f) else Color(0x1A0284C7)

    if (items.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = viewModel.trans("جاري تحميل الأذكار وتجهيز الورد...", "Loading Athkar & preparing beads..."),
                color = textColor
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .glacierCard(RoundedCornerShape(14.dp), isDarkMode = isDarkMode),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    viewModel.trans("انقر على الكرت نفسه للتسبيح والاهتزاز", "Tap the card itself to count"),
                    fontSize = 12.sp,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { viewModel.resetAthkarCategory(category) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFCA5A5))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset", modifier = Modifier.size(15.dp), tint = Color(0xFFFCA5A5))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(viewModel.trans("إعادة تصفير", "Reset All"), fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1)
                    }
                }
            }
        }

        val bottomNavClearance = com.example.ui.components.LocalBottomNavClearance.current

        LazyColumn(
            modifier = Modifier.weight(1.0f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp + bottomNavClearance)
        ) {
            items(items, key = { it.id }) { item ->
                val safeTarget = item.countTarget.coerceAtLeast(1)
                val progress = (item.currentCount.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
                val isDone = item.isCompleted

                Card(
                     shape = RoundedCornerShape(16.dp),
                     colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                     modifier = Modifier
                         .fillMaxWidth()
                         .clickable(
                             indication = LocalIndication.current,
                             interactionSource = remember { MutableInteractionSource() }
                         ) {
                             viewModel.incrementThikrCount(item, vibrator)
                         }
                         .then(
                             if (isDone) {
                                 Modifier
                                     .background(Color(0x2B10B981), RoundedCornerShape(16.dp))
                                     .border(1.2.dp, Color(0xFF10B981), RoundedCornerShape(16.dp))
                             } else {
                                 Modifier.glacierCard(RoundedCornerShape(16.dp), isDarkMode = isDarkMode)
                             }
                         )
                         .testTag("thikr_card_${item.id}")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1.0f)) {
                                Text(
                                    item.text,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    lineHeight = 26.sp,
                                    textAlign = listTextAlign,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (item.translation.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        item.translation,
                                        fontSize = 12.sp,
                                        color = subtitleColor,
                                        textAlign = listTextAlign,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isDone) Color(0xFF10B981) else nonActiveBg
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isDone) viewModel.trans("اكتمل", "Done") else "${item.currentCount} / ${item.countTarget}",
                                    color = if (isDone) (if (isDarkMode) Color(0xFF022C22) else Color.White) else accentColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (isDone) Color(0xFF10B981) else accentColor,
                                trackColor = trackBgColor,
                                modifier = Modifier
                                    .weight(0.7f)
                                    .padding(start = 16.dp)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SibhaView(
    items: List<ThikrItem>,
    viewModel: SajdahViewModel,
    vibrator: Vibrator?,
    onAddNewClick: () -> Unit
) {
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    var selectedItemIndex by remember { mutableStateOf(0) }
    val displayList = listOf(
        ThikrItem(text = "سُبْحَانَ اللَّهِ", countTarget = 33, category = "preset"),
        ThikrItem(text = "الْحَمْدُ لِلَّهِ", countTarget = 33, category = "preset"),
        ThikrItem(text = "أَسْتَغْفِرُ اللَّهَ", countTarget = 33, category = "preset"),
        ThikrItem(text = "لاَ إِلَهَ إِلاَّ اللَّهُ", countTarget = 100, category = "preset")
    ) + items

    val activeItem = if (displayList.isNotEmpty() && selectedItemIndex in displayList.indices) {
        displayList[selectedItemIndex]
    } else {
        null
    }

    var counter by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        // Chip Row for selecting praises
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            displayList.forEachIndexed { index, th ->
                val chipLabel = viewModel.trans(th.text, when(th.text) {
                    "سُبْحَانَ اللَّهِ" -> "Subhan Allah"
                    "الْحَمْدُ لِلَّهِ" -> "Alhamdulillah"
                    "أَسْتَغْفِرُ اللَّهَ" -> "Astaghfirullah"
                    "لاَ إِلَهَ إِلاَّ اللَّهُ" -> "La ilaha illa Allah"
                    else -> th.text
                })
                FilterChip(
                    selected = selectedItemIndex == index,
                    onClick = {
                        selectedItemIndex = index
                        counter = 0 // resetting local count on choice
                    },
                    label = { Text(chipLabel, fontWeight = FontWeight.Bold) }
                )
            }

            // Quick pick adding Button
            ElevatedButton(
                onClick = onAddNewClick,
                colors = ButtonDefaults.elevatedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(viewModel.trans("مخصص", "Custom"), fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (activeItem != null) {
            val safeTarget = activeItem.countTarget.coerceAtLeast(1)
            val isComplete = counter >= safeTarget

            val activeText = viewModel.trans(activeItem.text, when(activeItem.text) {
                "سُبْحَانَ اللَّهِ" -> "Subhan Allah"
                "الْحَمْدُ لِلَّهِ" -> "Alhamdulillah"
                "أَسْتَغْفِرُ اللَّهَ" -> "Astaghfirullah"
                "لاَ إِلَهَ إِلاَّ اللَّهُ" -> "La ilaha illa Allah"
                else -> activeItem.text
            })

            Text(
                activeText,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                if (language == "en") "Target Limit: $safeTarget" else "العدد المستهدف: $safeTarget",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Responsive count circle button
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val buttonSize = (maxWidth * 0.58f).coerceIn(164.dp, 220.dp)
                Box(
                    modifier = Modifier
                        .size(buttonSize)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                )
                            )
                        )
                        .border(BorderStroke(5.dp, if (isComplete) Color(0xFFE2A62C) else MaterialTheme.colorScheme.primary), CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = LocalIndication.current
                        ) {
                            counter++
                            val completed = counter >= safeTarget
                            try {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    val effect = if (completed && counter == safeTarget) {
                                        VibrationEffect.createWaveform(longArrayOf(0, 150, 50, 150), -1)
                                    } else {
                                        VibrationEffect.createOneShot(55, VibrationEffect.DEFAULT_AMPLITUDE)
                                    }
                                    vibrator?.vibrate(effect)
                                } else {
                                    @Suppress("DEPRECATION")
                                    vibrator?.vibrate(55)
                                }
                            } catch (e: Exception) {
                                // Suppress
                            }
                        }
                        .testTag("sibha_massive_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = counter.toString(),
                            fontSize = if (buttonSize < 185.dp) 46.sp else 56.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (isComplete) {
                            Text(
                                text = viewModel.trans("اكتمل الورد!", "Dhikr Completed!"),
                                color = Color(0xFFE2A62C),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { counter = 0 },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reset", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(viewModel.trans("تصفير", "Reset"))
                }

                if (activeItem.category == "custom_sibha") {
                    Button(
                        onClick = {
                            viewModel.deleteThikr(activeItem)
                            selectedItemIndex = 0
                            counter = 0
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFCDCDC), contentColor = Color.Red),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(viewModel.trans("حذف", "Delete"))
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp + com.example.ui.components.LocalBottomNavClearance.current))
        }
    }
}

// ==========================================
// 4. Quran Pocket Reader Tab Implementation
// ==========================================
// Helper to strip Tajweed tags and get clean text
fun stripTajweed(rawText: String): String {
    var text = rawText.replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("\u00a0", " ")
        .replace("\r", "")
        .replace("\n", " ")

    // Replace legacy [h]text[/h] style to [h[text]
    val htmlTagRegex = Regex("\\[([a-zA-Z0-9:]+)\\]([^\\[\\]]+)\\[/[a-zA-Z0-9:]+\\]")
    text = text.replace(htmlTagRegex) { "[${it.groupValues[1]}[${it.groupValues[2]}]" }

    // Strip [tag[content]
    val regex = Regex("\\[[a-zA-Z0-9:]+\\[([^\\]]+)\\]")
    text = text.replace(regex) { it.groupValues[1] }

    // Clean up any lingering brackets
    text = text.replace("[", "").replace("]", "")

    return text.trim()
}

// Helper to color-code Tajweed rules
fun parseTajweedText(rawText: String, isDarkMode: Boolean): AnnotatedString {
    val builder = AnnotatedString.Builder()

    // Clean some common problematic entities
    var text = rawText.replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("\u00a0", " ")

    // Convert legacy [h]text[/h] format to standard [h[text] format
    val htmlTagRegex = Regex("\\[([a-zA-Z0-9:]+)\\]([^\\[\\]]+)\\[/[a-zA-Z0-9:]+\\]")
    text = text.replace(htmlTagRegex) { "[${it.groupValues[1]}[${it.groupValues[2]}]" }

    val regex = Regex("\\[([a-zA-Z0-9:]+)\\[([^\\]]+)\\]")
    val matches = regex.findAll(text).toList()

    if (matches.isEmpty()) {
        builder.append(text)
        return builder.toAnnotatedString()
    }

    var lastMatchEnd = 0
    for (match in matches) {
        if (match.range.first > lastMatchEnd) {
            builder.append(text.substring(lastMatchEnd, match.range.first))
        }

        val tag = match.groupValues[1]
        val content = match.groupValues[2]

        val mode = if (tag.isNotEmpty()) tag.substring(0, 1) else ""
        val color = when (mode) {
            "m", "w" -> if (isDarkMode) Color(0xFFFF5252) else Color(0xFFB71C1C)
            "o", "a" -> if (isDarkMode) Color(0xFFFFB74D) else Color(0xFFE65100)
            "r", "p" -> if (isDarkMode) Color(0xFFF48FB1) else Color(0xFFEC407A)
            "g", "c", "f", "d" -> if (isDarkMode) Color(0xFF66BB6A) else Color(0xFF1B5E20)
            "n" -> if (isDarkMode) Color(0xFF64FFDA) else Color(0xFF00BFA5)
            "q", "i" -> if (isDarkMode) Color(0xFF64B5F6) else Color(0xFF0D47A1)
            "s", "h", "l", "u" -> if (isDarkMode) Color(0xFF757575) else Color(0xFF9E9E9E)
            else -> null
        }

        if (color != null) {
            builder.pushStyle(SpanStyle(color = color))
            builder.append(content)
            builder.pop()
        } else {
            builder.append(content)
        }

        lastMatchEnd = match.range.last + 1
    }

    if (lastMatchEnd < text.length) {
        builder.append(text.substring(lastMatchEnd))
    }

    return builder.toAnnotatedString()
}

@Composable
private fun TajweedGuide(isDarkMode: Boolean) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = "دليل التجويد",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "دليل ألوان التجويد:",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        item { TajweedGuideItem(if (isDarkMode) Color(0xFFFF5252) else Color(0xFFB71C1C), "مد لازم/واجب") }
        item { TajweedGuideItem(if (isDarkMode) Color(0xFFF48FB1) else Color(0xFFEC407A), "مد جائز/طبيعي") }
        item { TajweedGuideItem(if (isDarkMode) Color(0xFFFFB74D) else Color(0xFFE65100), "مد عارض") }
        item { TajweedGuideItem(if (isDarkMode) Color(0xFF66BB6A) else Color(0xFF1B5E20), "غنة/إدغام") }
        item { TajweedGuideItem(if (isDarkMode) Color(0xFF64FFDA) else Color(0xFF00BFA5), "إخفاء") }
        item { TajweedGuideItem(if (isDarkMode) Color(0xFF64B5F6) else Color(0xFF0D47A1), "قلقلة/إقلاب") }
        item { TajweedGuideItem(if (isDarkMode) Color(0xFF757575) else Color(0xFF9E9E9E), "لا يُنطق") }
    }
}

@Composable
private fun TajweedGuideItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuranTab(viewModel: SajdahViewModel) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

    val downloadedSurahs by viewModel.downloadedSurahs.collectAsStateWithLifecycle()
    val downloadingSurahs by viewModel.downloadingSurahs.collectAsStateWithLifecycle()

    val amiriFontFamily = getQuranFontFamily()

    // States from ViewModel
    val currentVerses by viewModel.currentQuranVerses.collectAsStateWithLifecycle()
    val isQuranLoading by viewModel.isQuranLoading.collectAsStateWithLifecycle()
    val quranError by viewModel.quranError.collectAsStateWithLifecycle()
    val selectedReciterId by viewModel.selectedReciterId.collectAsStateWithLifecycle()
    val audioPlayingIndex by viewModel.quranAudioPlayingIndex.collectAsStateWithLifecycle()
    val isAudioPlaying by viewModel.isQuranAudioPlaying.collectAsStateWithLifecycle()

    // Bookmark values
    val savedSurahBookmark by viewModel.quranLastReadSurah.collectAsStateWithLifecycle()
    val savedPageBookmark by viewModel.quranLastReadPage.collectAsStateWithLifecycle()
    val lastReadMushafPage by viewModel.lastReadMushafPage.collectAsStateWithLifecycle()
    val autoAdvanceQuranPage by viewModel.autoAdvanceQuranPage.collectAsStateWithLifecycle()

    // View States (saved across configuration changes / rotation)
    var activeSurahNumber by rememberSaveable { mutableStateOf<Int?>(null) }
    var surahReadingMode by rememberSaveable { mutableStateOf(0) } // 0: آية بآية, 1: صفحة بصفحة
    var activeMushafPageOpen by rememberSaveable { mutableStateOf(false) }
    var mushafInitialPage by rememberSaveable { mutableStateOf(1) }
    val activeSurahMetadata = remember(activeSurahNumber) {
        activeSurahNumber?.let { num -> QuranMetadata.ALL_SURAHS.find { it.number == num } }
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var userFontSize by rememberSaveable { mutableStateOf(20) }
    var quranSubTab by rememberSaveable { mutableStateOf(0) } // 0: Reading & Verse-by-Verse / Mushaf Pages, 1: Full Surah Streaming

    // Handle back button when viewing a specific Surah: stop verse/page audio and return to list
    androidx.activity.compose.BackHandler(enabled = activeSurahMetadata != null && !activeMushafPageOpen) {
        viewModel.setLimitQuranAudioToCurrentPage(false)
        viewModel.stopQuranAudio()
        viewModel.stopQuranPageAudio()
        activeSurahNumber = null
    }

    // Predefined Sheikh / Reciter List for verse-by-verse reading
    val recitersList = remember {
        listOf(
            QuranReciter("ar.alafasy", "مشاري العفاسي", "Mishary Alafasy"),
            QuranReciter("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", "Abdul Basit (Murattal)"),
            QuranReciter("ar.minshawi", "محمد صديق المنشاوي", "Al-Minshawi (Murattal)"),
            QuranReciter("ar.husary", "محمود خليل الحصري", "Al-Husary"),
            QuranReciter("ar.ahmedajamy", "أحمد بن علي العجمي", "Ahmed Al-Ajmi"),
            QuranReciter("ar.abdurrahmaansudais", "عبد الرحمن السديس", "Abdur-Rahman As-Sudais"),
            QuranReciter("ar.saoodshuraym", "سعود الشريم", "Saud Al-Shuraim"),
            QuranReciter("ar.mahermuaiqly", "ماهر المعيقلي", "Maher Al-Muaiqly"),
            QuranReciter("ar.muhammadayyoub", "محمد أيوب", "Muhammad Ayyoub"),
            QuranReciter("ar.hudhaify", "علي الحذيفي", "Ali Al-Huthaify"),
            QuranReciter("ar.abdullahbasfar", "عبد الله بصفر", "Abdullah Basfar"),
            QuranReciter("ar.aymanswoaid", "أيمن سويد", "Ayman Swaid"),
            QuranReciter("ar.minshawimujawwad", "المنشاوي (مجود)", "Al-Minshawi (Mujawwad)"),
            QuranReciter("ar.husarymujawwad", "الحصري (مجود)", "Al-Husary (Mujawwad)")
        )
    }

    var recitersSearchQuery by remember { mutableStateOf("") }
    val filteredVerseReciters = remember(recitersList, recitersSearchQuery) {
        if (recitersSearchQuery.isBlank()) recitersList
        else recitersList.filter {
            it.nameAr.contains(recitersSearchQuery, ignoreCase = true) ||
                it.nameEn.contains(recitersSearchQuery, ignoreCase = true)
        }
    }

    val currentReciterName = remember(recitersList, selectedReciterId, language) {
        val found = recitersList.find { it.id == selectedReciterId }
        if (found != null) viewModel.trans(found.nameAr, found.nameEn)
        else viewModel.trans("العفاسي", "Alafasy")
    }

    val themeSpec = LocalAppThemeSpec.current
    val textAlignment = TextAlign.Start
    val primaryTextColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val secondaryTextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569)
    val accentBlue = if (isDarkMode) themeSpec.primary else Color(0xFF0284C7)

    val catalogListState = rememberLazyListState()

    // 0. MUSHAF PAGE-BY-PAGE READER OVERLAY (بصفحات المصحف الشريف - 604 صفحة مع تلاوة صوتية)
    if (activeMushafPageOpen) {
        com.example.ui.components.MushafPageReader(
            viewModel = viewModel,
            initialPage = mushafInitialPage,
            recitersList = recitersList,
            userFontSize = userFontSize,
            onFontSizeChange = { userFontSize = it },
            isDarkMode = isDarkMode,
            onClose = { activeMushafPageOpen = false }
        )
        return
    }

    // 1. SURAH READER VIEW OVERLAY (القراءة - آية بآية أو صفحة بصفحة)
    val activeSurah = activeSurahMetadata
    if (activeSurah != null) {
        LaunchedEffect(activeSurah.number, selectedReciterId, surahReadingMode) {
            if (surahReadingMode == 0) {
                viewModel.fetchSurahDetails(activeSurah.number)
            }
        }

        LaunchedEffect(surahReadingMode) {
            viewModel.setLimitQuranAudioToCurrentPage(surahReadingMode == 1)
        }

        val listState = rememberLazyListState()
        val readerNavClearance = com.example.ui.components.LocalBottomNavClearance.current

        // Auto scroll to active playing verse in verse-by-verse mode
        LaunchedEffect(audioPlayingIndex, surahReadingMode) {
            if (surahReadingMode == 0 && audioPlayingIndex >= 0 && audioPlayingIndex < currentVerses.size) {
                listState.animateScrollToItem(audioPlayingIndex)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Compact Pinned Surah Title Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        viewModel.setLimitQuranAudioToCurrentPage(false)
                        viewModel.stopQuranAudio()
                        viewModel.stopQuranPageAudio()
                        activeSurahNumber = null
                    },
                    modifier = Modifier.testTag("quran_reader_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        activeSurah.nameAr,
                        fontFamily = amiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${activeSurah.nameEn} • ${activeSurah.typeAr} • ${activeSurah.verseCount} آية",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Font adjustment controls
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (userFontSize > 14) userFontSize -= 2 },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Text("أ-", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = { if (userFontSize < 34) userFontSize += 2 },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Text("أ+", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            // Pinned Reading Mode Switch inside the Surah (آية بآية | صفحة بصفحة)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        viewModel.stopQuranPageAudio()
                        surahReadingMode = 0
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (surahReadingMode == 0) accentBlue else (if (isDarkMode) Color(0x19FFFFFF) else Color(0x140284C7)),
                        contentColor = if (surahReadingMode == 0) themeSpec.onAccent else primaryTextColor
                    ),
                    border = if (surahReadingMode == 0) null else BorderStroke(1.dp, accentBlue.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("surah_mode_verse_button")
                ) {
                    Text(
                        text = viewModel.trans("آية بآية", "Verse by Verse"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = {
                        viewModel.stopQuranAudio()
                        surahReadingMode = 1
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (surahReadingMode == 1) accentBlue else (if (isDarkMode) Color(0x19FFFFFF) else Color(0x140284C7)),
                        contentColor = if (surahReadingMode == 1) themeSpec.onAccent else primaryTextColor
                    ),
                    border = if (surahReadingMode == 1) null else BorderStroke(1.dp, accentBlue.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("surah_mode_page_button")
                ) {
                    Text(
                        text = viewModel.trans("صفحة بصفحة", "Page by Page"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (surahReadingMode == 1) {
                val startPage = remember(activeSurah.number) {
                    QuranMetadata.startPageForSurah(activeSurah.number)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    com.example.ui.components.MushafPageReader(
                        viewModel = viewModel,
                        initialPage = startPage,
                        recitersList = recitersList,
                        userFontSize = userFontSize,
                        onFontSizeChange = { userFontSize = it },
                        isDarkMode = isDarkMode,
                        embeddedMode = true,
                        onClose = {
                            viewModel.stopQuranPageAudio()
                            activeSurahNumber = null
                        }
                    )
                }
            } else {

            // Quick-return collapsible controls (Surah Prev/Next, Reciter Search & Picker, Tajweed Guide)
            CollapsibleHeaderLayout(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                resetKey = activeSurah.number,
                canCollapse = { listState.canScrollForward || listState.canScrollBackward },
                headerContent = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Surah Navigation Row (السورة السابقة والسورة التالية)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val prevSurah = QuranMetadata.ALL_SURAHS.getOrNull(activeSurah.number - 2)
                            if (prevSurah != null) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.stopQuranAudio()
                                        activeSurahNumber = prevSurah.number
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Previous Surah",
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = viewModel.trans(
                                            "السابقة: ${prevSurah.nameAr.replace("سُورَةُ ", "")}",
                                            "Prev: ${prevSurah.nameEn}"
                                        ),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            val nextSurah = QuranMetadata.ALL_SURAHS.getOrNull(activeSurah.number)
                            if (nextSurah != null) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.stopQuranAudio()
                                        activeSurahNumber = nextSurah.number
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                ) {
                                    Text(
                                        text = viewModel.trans(
                                            "التالية: ${nextSurah.nameAr.replace("سُورَةُ ", "")}",
                                            "Next: ${nextSurah.nameEn}"
                                        ),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Next Surah",
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        // Sheikh Reciter Picker Panel
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .padding(vertical = 8.dp)
                        ) {
                            OutlinedTextField(
                                value = recitersSearchQuery,
                                onValueChange = { recitersSearchQuery = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 2.dp),
                                placeholder = {
                                    Text(
                                        viewModel.trans("ابحث عن الشيخ...", "Search Reciter..."),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Search,
                                        contentDescription = "Search",
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = if (recitersSearchQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { recitersSearchQuery = "" }) {
                                            Icon(Icons.Filled.Clear, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                } else null,
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = if (isDarkMode) Color(0x0FFFFFFF) else Color(0xFFF1F5F9),
                                    focusedContainerColor = if (isDarkMode) Color(0x0FFFFFFF) else Color(0xFFF1F5F9),
                                    focusedBorderColor = accentBlue,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                shape = RoundedCornerShape(14.dp),
                                singleLine = true
                            )

                            Text(
                                viewModel.trans("اختر القارئ للاستماع أونلاين:", "Choose Online Sheikh Reciter:"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                textAlign = textAlignment
                            )

                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredVerseReciters, key = { it.id }) { reciter ->
                                    val isSelected = reciter.id == selectedReciterId
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.selectReciter(reciter.id) },
                                        leadingIcon = {
                                            ReciterAvatar(
                                                reciterId = reciter.id,
                                                nameAr = reciter.nameAr,
                                                nameEn = reciter.nameEn,
                                                size = 24.dp,
                                                isSelected = isSelected,
                                                isDarkMode = isDarkMode
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = viewModel.trans(reciter.nameAr, reciter.nameEn),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                }
                            }
                        }

                        if (!isQuranLoading && quranError == null && currentVerses.isNotEmpty()) {
                            TajweedGuide(isDarkMode)
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        }
                    }
                },
                bodyContent = { bodyModifier ->
                    Box(modifier = bodyModifier.fillMaxWidth()) {
                        if (isQuranLoading) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    viewModel.trans("جاري تحميل آيات السورة الكريمة...", "Fetching noble verses..."),
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        } else if (quranError != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Filled.SignalWifiStatusbarConnectedNoInternet4,
                                    contentDescription = "Error",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    quranError ?: "",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { viewModel.fetchSurahDetails(activeSurah.number) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text(viewModel.trans("إعادة المحاولة", "Retry"))
                                }
                            }
                        } else {
                            val readerBottomClearance = com.example.ui.components.LocalBottomNavClearance.current
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 12.dp,
                                    bottom = 16.dp + readerBottomClearance
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(
                                    currentVerses,
                                    key = { idx, verse -> "${activeSurah.number}_${verse.verseNumber}_$idx" }
                                ) { idx, verse ->
                                    val isCurrentPlaying = (audioPlayingIndex == idx)
                                    val styledVerseText = remember(verse.text, isDarkMode) {
                                        parseTajweedText(verse.text, isDarkMode)
                                    }

                                    Card(
                                        shape = RoundedCornerShape(16.dp),
                                        border = if (isCurrentPlaying) {
                                            BorderStroke(2.dp, Brush.linearGradient(listOf(Color(0xFFE2A62C), Color(0xFF10B981))))
                                        } else {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                        },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isCurrentPlaying) {
                                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = { viewModel.playQuranAudio(idx) },
                                                onLongClick = {
                                                    val cleanVerseText = stripTajweed(verse.text)
                                                    val surahLabel = if (activeSurah.nameAr.contains("سورة", ignoreCase = true) || activeSurah.nameAr.contains("سُورَة", ignoreCase = true)) {
                                                        activeSurah.nameAr
                                                    } else {
                                                        "سورة ${activeSurah.nameAr}"
                                                    }
                                                    val copyText = "﴿ $cleanVerseText ﴾\n" +
                                                        "$surahLabel - آية ${verse.verseNumber} - الجزء ${verse.juz}"

                                                    clipboardManager.setText(AnnotatedString(copyText))
                                                    android.widget.Toast.makeText(
                                                        context,
                                                        viewModel.trans("تم نسخ الآية إلى الحافظة", "Verse copied to clipboard"),
                                                        android.widget.Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            )
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .background(
                                                            if (isCurrentPlaying) Color(0xFFE2A62C) else MaterialTheme.colorScheme.primaryContainer,
                                                            CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "${verse.verseNumber}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isCurrentPlaying) Color.Black else MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }

                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (isCurrentPlaying) {
                                                        Icon(
                                                            Icons.Filled.GraphicEq,
                                                            contentDescription = "Playing",
                                                            tint = Color(0xFF10B981),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            viewModel.updateQuranBookmark(activeSurah.nameAr, "${verse.verseNumber}")
                                                            android.widget.Toast.makeText(
                                                                context,
                                                                viewModel.trans(
                                                                    "تم حفظ العلامة: ${activeSurah.nameAr} - الآية ${verse.verseNumber}",
                                                                    "Bookmark saved: Verse ${verse.verseNumber}"
                                                                ),
                                                                android.widget.Toast.LENGTH_SHORT
                                                            ).show()
                                                        },
                                                        modifier = Modifier.size(36.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.Bookmark,
                                                            contentDescription = "Save Bookmark",
                                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Text(
                                                text = styledVerseText,
                                                fontFamily = amiriFontFamily,
                                                fontSize = userFontSize.sp,
                                                fontWeight = FontWeight.Normal,
                                                lineHeight = (userFontSize * 2.2f).sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Start,
                                                style = androidx.compose.ui.text.TextStyle(
                                                    textDirection = androidx.compose.ui.text.style.TextDirection.Rtl
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp)
                                            )

                                            if (verse.translation.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text(
                                                    text = verse.translation,
                                                    fontSize = (userFontSize - 6).coerceAtLeast(12).sp,
                                                    fontStyle = FontStyle.Italic,
                                                    lineHeight = (userFontSize - 2).coerceAtLeast(18).sp,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                                    textAlign = TextAlign.Start,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            )

            }

            // STICKY AUDIO CONTROLLER BAR (Bottom of Verse-by-Verse Reader overlay — clears floating bottom nav bar)
            val activeVerse = currentVerses.getOrNull(audioPlayingIndex)
            if (surahReadingMode == 0 && activeVerse != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = readerNavClearance)
                        .glacierCard(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), isDarkMode = isDarkMode)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ReciterAvatar(
                                reciterId = selectedReciterId,
                                nameAr = currentReciterName,
                                nameEn = currentReciterName,
                                size = 38.dp,
                                isSelected = true,
                                isDarkMode = isDarkMode
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    viewModel.trans("تلاوة مباركة عبر الإنترنت", "Blessed Recitation Online"),
                                    fontSize = 10.sp,
                                    color = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    viewModel.trans(
                                        "القارئ $currentReciterName • الآية ${activeVerse.verseNumber}",
                                        "Sheikh $currentReciterName • Ayah ${activeVerse.verseNumber}"
                                    ),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { viewModel.playPreviousQuranVerse() },
                                    enabled = (audioPlayingIndex > 0),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.SkipPrevious,
                                        contentDescription = "Previous",
                                        tint = if (audioPlayingIndex > 0) accentBlue else accentBlue.copy(alpha = 0.25f)
                                    )
                                }

                                FloatingActionButton(
                                    onClick = {
                                        if (isAudioPlaying) viewModel.pauseQuranAudio() else viewModel.resumeQuranAudio()
                                    },
                                    containerColor = accentBlue,
                                    contentColor = themeSpec.onAccent,
                                    modifier = Modifier.size(42.dp),
                                    shape = CircleShape
                                ) {
                                    Icon(
                                        if (isAudioPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "PlayPause"
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.playNextQuranVerse() },
                                    enabled = (audioPlayingIndex < currentVerses.size - 1),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.SkipNext,
                                        contentDescription = "Next",
                                        tint = if (audioPlayingIndex < currentVerses.size - 1) accentBlue else accentBlue.copy(alpha = 0.25f)
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.stopQuranAudio() },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Stop,
                                        contentDescription = "Stop",
                                        tint = Color(0xFFEF4444)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // 2. MAIN CATALOG & FULL RECITATION VIEW (فهرس السور والمكتبة الصوتية)
    val dynamicReciterList by viewModel.mp3QuranReciters.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.fetchMp3QuranReciters()
    }

    val fullRecitersPlayList = remember(dynamicReciterList) {
        if (dynamicReciterList.isNotEmpty()) {
            dynamicReciterList
        } else {
            listOf(
                com.example.data.model.FullReciter("islam_sobhy", "إسلام صبحي", "Islam Sobhy", "https://server14.mp3quran.net/islam_sobhy"),
                com.example.data.model.FullReciter("mohammad_refat", "محمد رفعت", "Mohammad Refat", "https://server11.mp3quran.net/mohammad_refat"),
                com.example.data.model.FullReciter("hatem_farid", "حاتم فريد الواعر", "Hatem Farid Al-Waeer", "https://server11.mp3quran.net/hatem_farid"),
                com.example.data.model.FullReciter("alafasy", "مشاري العفاسي", "Mishary Alafasy", "https://server8.mp3quran.net/afs"),
                com.example.data.model.FullReciter("abdul_basit", "عبد الباسط عبد الصمد", "Abdul Basit", "https://server7.mp3quran.net/basit"),
                com.example.data.model.FullReciter("maher_al_muaiqly", "ماهر المعيقلي", "Maher Al-Muaiqly", "https://server12.mp3quran.net/maher"),
                com.example.data.model.FullReciter("yasser_al_dosari", "ياسر الدوسري", "Yasser Al-Dosari", "https://server11.mp3quran.net/yasser"),
                com.example.data.model.FullReciter("saad_al_ghamdi", "سعد الغامدي", "Saad Al-Ghamdi", "https://server7.mp3quran.net/s_gmd")
            )
        }
    }
    var selectedStreamReciter by remember { mutableStateOf(fullRecitersPlayList.firstOrNull()) }

    LaunchedEffect(fullRecitersPlayList) {
        if (dynamicReciterList.isNotEmpty() && (selectedStreamReciter == null || !fullRecitersPlayList.contains(selectedStreamReciter))) {
            selectedStreamReciter = fullRecitersPlayList.find { it.nameAr.contains("إسلام صبحي") } ?: fullRecitersPlayList.firstOrNull()
        }
    }

    var reciterSearchQuery by remember { mutableStateOf("") }
    val filteredStreamReciters = remember(fullRecitersPlayList, reciterSearchQuery) {
        if (reciterSearchQuery.isBlank()) {
            fullRecitersPlayList
        } else {
            fullRecitersPlayList.filter {
                it.nameAr.contains(reciterSearchQuery, ignoreCase = true) ||
                    it.nameEn.contains(reciterSearchQuery, ignoreCase = true)
            }
        }
    }

    val filteredSurahs = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            QuranMetadata.ALL_SURAHS
        } else {
            QuranMetadata.ALL_SURAHS.filter {
                it.nameAr.contains(searchQuery, ignoreCase = true) ||
                    it.nameEn.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val catalogBottomClearance = com.example.ui.components.LocalBottomNavClearance.current
    val currentPlayingFullSurahIndex by viewModel.currentPlayingFullSurahIndex.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 14.dp, end = 14.dp, top = 8.dp)
    ) {
        // Quick-return collapsible header for Catalog (Reading list & Full Recitation reciter panels)
        CollapsibleHeaderLayout(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            resetKey = quranSubTab,
            canCollapse = { catalogListState.canScrollForward || catalogListState.canScrollBackward },
            headerContent = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        viewModel.trans("القرآن الكريم والورد اليومي", "The Noble Qur'an Catalog"),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = textAlignment,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        viewModel.trans("اقرأ واستمع بأحكام التجويد الملونة لأشهر الشيوخ والقراء", "Tajweed Colored text linked with streaming audio reciters"),
                        fontSize = 11.sp,
                        color = secondaryTextColor,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = textAlignment,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Sub-Tabs selection row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { quranSubTab = 0 },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (quranSubTab == 0) accentBlue else (if (isDarkMode) Color(0x19FFFFFF) else Color(0x140284C7)),
                                contentColor = if (quranSubTab == 0) themeSpec.onAccent else primaryTextColor
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quran_subtab_reading"),
                            border = if (quranSubTab == 0) null else BorderStroke(1.dp, accentBlue.copy(alpha = 0.28f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = viewModel.trans("المصحف المعلم بالآية", "Verse-by-Verse"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { quranSubTab = 1 },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (quranSubTab == 1) accentBlue else (if (isDarkMode) Color(0x19FFFFFF) else Color(0x140284C7)),
                                contentColor = if (quranSubTab == 1) themeSpec.onAccent else primaryTextColor
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quran_subtab_streaming"),
                            border = if (quranSubTab == 1) null else BorderStroke(1.dp, accentBlue.copy(alpha = 0.28f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = viewModel.trans("المكتبة الصوتية كاملة", "Full Surah Streams"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Reciter Search & Horizontal Reciter Cards (Full Surah Streaming / التلاوة)
                    if (quranSubTab == 1) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = reciterSearchQuery,
                            onValueChange = { reciterSearchQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    viewModel.trans("ابحث عن الشيخ...", "Search Reciter..."),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color(0xFF64748B)) },
                            trailingIcon = if (reciterSearchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { reciterSearchQuery = "" }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Clear")
                                    }
                                }
                            } else null,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = if (isDarkMode) Color(0x0FFFFFFF) else Color(0xFFF1F5F9),
                                focusedContainerColor = if (isDarkMode) Color(0x0FFFFFFF) else Color(0xFFF1F5F9),
                                focusedBorderColor = accentBlue,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = viewModel.trans("اختر الشيخ / القارئ:", "Choose Reciter:"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            textAlign = textAlignment,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(
                                filteredStreamReciters,
                                key = { index, reciter -> "${reciter.id}_$index" }
                            ) { _, reciter ->
                                val isSelected = selectedStreamReciter != null && reciter.id == selectedStreamReciter?.id
                                Card(
                                    modifier = Modifier
                                        .width(128.dp)
                                        .clickable { selectedStreamReciter = reciter },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) accentBlue.copy(alpha = 0.14f) else (if (isDarkMode) Color(0x0FFFFFFF) else Color(0x0D0F172A))
                                    ),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) accentBlue else (if (isDarkMode) Color(0x14FFFFFF) else Color(0x1A0F172A))
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        ReciterAvatar(
                                            reciterId = reciter.id,
                                            nameAr = reciter.nameAr,
                                            nameEn = reciter.nameEn,
                                            size = 54.dp,
                                            isSelected = isSelected,
                                            isDarkMode = isDarkMode
                                        )
                                        Spacer(modifier = Modifier.height(7.dp))
                                        Text(
                                            text = viewModel.trans(reciter.nameAr, reciter.nameEn),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) accentBlue else primaryTextColor,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Mushaf Page-by-Page option card (inside "المصحف المعلم بالآية")
                    if (quranSubTab == 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .glacierCard(RoundedCornerShape(20.dp), isDarkMode = isDarkMode)
                                .clickable {
                                    viewModel.stopQuranAudio()
                                    mushafInitialPage = lastReadMushafPage
                                    activeMushafPageOpen = true
                                }
                                .testTag("open_mushaf_pages_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accentBlue.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ChromeReaderMode,
                                        contentDescription = viewModel.trans("المصحف بالصفحات", "Mushaf Pages"),
                                        tint = accentBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = viewModel.trans(
                                            "القراءة والاستماع بصفحات المصحف (٦٠٤ صفحة)",
                                            "Read & Listen by Mushaf Pages (604)"
                                        ),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = viewModel.trans(
                                            "متابعة من صفحة ${com.example.data.model.QuranPageHelper.toArabicIndicDigits(lastReadMushafPage)} • تلاوة تلقائية صفحة بصفحة",
                                            "Resume page $lastReadMushafPage • Auto-advance page audio"
                                        ),
                                        fontSize = 11.sp,
                                        color = secondaryTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = viewModel.trans("فتح", "Open"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentBlue
                                )
                            }
                        }
                    }

                    // Last Read Bookmark Card (Only for Verse-by-Verse)
                    if (quranSubTab == 0 && savedSurahBookmark.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val bookmarkTitle = remember(savedSurahBookmark, savedPageBookmark, language) {
                            val hasPrefix = savedSurahBookmark.contains("سورة") || savedSurahBookmark.contains("سُورَة")
                            if (language == "en") {
                                "$savedSurahBookmark • Ayah $savedPageBookmark"
                            } else {
                                val surahPart = if (hasPrefix) savedSurahBookmark else "سورة $savedSurahBookmark"
                                "$surahPart • الآية $savedPageBookmark"
                            }
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .glacierCard(RoundedCornerShape(20.dp), isDarkMode = isDarkMode)
                                .clickable {
                                    val matched = QuranMetadata.ALL_SURAHS.find {
                                        it.nameAr.contains(savedSurahBookmark) || savedSurahBookmark.contains(it.nameAr)
                                    }
                                    activeSurahNumber = matched?.number ?: QuranMetadata.ALL_SURAHS[0].number
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Bookmark,
                                    contentDescription = "Bookmark",
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        viewModel.trans("متابعة القراءة (الورد الأخير):", "Latest Saved Read Bookmark:"),
                                        fontSize = 11.sp,
                                        color = if (isDarkMode) Color(0xFFE2E8F0).copy(alpha = 0.7f) else Color(0xFF475569),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        bookmarkTitle,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Filled.ChromeReaderMode,
                                    contentDescription = "Read",
                                    tint = if (isDarkMode) Color.White else Color(0xFF475569)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Surah Search Input field
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                viewModel.trans("ابحث عن سورة (مثال: الكهف أو Al-Kahf)...", "Search Surah (e.g., Al-Kahf)..."),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear")
                                }
                            }
                        } else null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = primaryTextColor,
                            unfocusedTextColor = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569),
                            focusedBorderColor = accentBlue,
                            unfocusedBorderColor = if (isDarkMode) accentBlue.copy(alpha = 0.24f) else Color(0x190284C7),
                            focusedPlaceholderColor = secondaryTextColor,
                            unfocusedPlaceholderColor = secondaryTextColor,
                            focusedLeadingIconColor = accentBlue,
                            unfocusedLeadingIconColor = secondaryTextColor,
                            focusedTrailingIconColor = accentBlue,
                            unfocusedTrailingIconColor = secondaryTextColor,
                            cursorColor = accentBlue,
                            focusedContainerColor = if (isDarkMode) Color(0x11FFFFFF) else Color(0x0AFFFFFF),
                            unfocusedContainerColor = if (isDarkMode) Color(0x0AFFFFFF) else Color(0x05FFFFFF)
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                }
            },
            bodyContent = { bodyModifier ->
                LazyColumn(
                    state = catalogListState,
                    modifier = bodyModifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(
                        bottom = if (currentPlayingFullSurahIndex != null) 16.dp else (16.dp + catalogBottomClearance)
                    )
                ) {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .glacierCard(RoundedCornerShape(16.dp), isDarkMode = isDarkMode)
                                .clickable {
                                    if (quranSubTab == 1) {
                                        selectedStreamReciter?.let {
                                            viewModel.playFullSurahAudio(it.serverUrl, it.nameAr, surah.number)
                                        }
                                    } else {
                                        activeSurahNumber = surah.number
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(if (isDarkMode) accentBlue.copy(alpha = 0.14f) else Color(0x110284C7))
                                            .border(1.dp, if (isDarkMode) accentBlue.copy(alpha = 0.34f) else Color(0x330284C7), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${surah.number}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentBlue
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            surah.nameAr,
                                            fontFamily = amiriFontFamily,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${surah.nameEn} • ${surah.verseCount} آية",
                                            fontSize = 11.sp,
                                            color = secondaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (surah.type.lowercase() == "meccan") {
                                            Color(0x22F59E0B)
                                        } else {
                                            Color(0x2210B981)
                                        },
                                        contentColor = if (surah.type.lowercase() == "meccan") {
                                            Color(0xFFFBBF24)
                                        } else {
                                            Color(0xFF34D399)
                                        }
                                    ) {
                                        Text(
                                            text = surah.typeAr,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                            maxLines = 1
                                        )
                                    }

                                    if (quranSubTab == 1) {
                                        val selectedReciter = selectedStreamReciter
                                        if (selectedReciter != null) {
                                            val cacheFileName = viewModel.getCacheFileName(selectedReciter.nameAr, surah.number)
                                            val isDownloaded = downloadedSurahs.contains(cacheFileName)
                                            val isDownloading = downloadingSurahs.contains(cacheFileName)

                                            if (isDownloading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(22.dp),
                                                    color = accentBlue,
                                                    strokeWidth = 2.dp
                                                )
                                            } else if (!isDownloaded) {
                                                IconButton(
                                                    onClick = {
                                                        viewModel.downloadSurahAudio(selectedReciter.serverUrl, selectedReciter.nameAr, surah.number)
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Download,
                                                        contentDescription = "Download",
                                                        tint = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Filled.CloudDone,
                                                    contentDescription = "Downloaded",
                                                    tint = Color(0xFF10B981),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    Icon(
                                        imageVector = if (quranSubTab == 1) Icons.Filled.PlayArrow else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = if (quranSubTab == 1) "Play" else "Open",
                                        tint = if (quranSubTab == 1) accentBlue else Color(0xFF64748B)
                                    )
                                }
                            }
                        }
                    }

                    if (filteredSurahs.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    viewModel.trans("عذراً، لم يتم العثور على نتائج تطابق بحثك.", "No matching Surahs found."),
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        )

        // Bottom Native Full Quran Media Controller Bar
        val currentPlayingFullReciterName by viewModel.currentPlayingFullReciterName.collectAsStateWithLifecycle()
        val isFullQuranPlaying by viewModel.isFullQuranPlaying.collectAsStateWithLifecycle()
        val fullQuranDuration by viewModel.fullQuranDuration.collectAsStateWithLifecycle()
        val fullQuranCurrentPosition by viewModel.fullQuranCurrentPosition.collectAsStateWithLifecycle()

        if (currentPlayingFullSurahIndex != -1) {
            val formatTime = { ms: Int ->
                val totalSecs = (ms / 1000).coerceAtLeast(0)
                val hours = totalSecs / 3600
                val minutes = (totalSecs % 3600) / 60
                val seconds = totalSecs % 60
                if (hours > 0) {
                    String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
                } else {
                    String.format(Locale.US, "%02d:%02d", minutes, seconds)
                }
            }

            var isSeeking by remember { mutableStateOf(false) }
            var sliderPosition by remember { mutableFloatStateOf(fullQuranCurrentPosition.toFloat()) }
            LaunchedEffect(fullQuranCurrentPosition, isSeeking) {
                if (!isSeeking) {
                    sliderPosition = fullQuranCurrentPosition.toFloat()
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier
                    .fillMaxWidth()
                    .glacierCard(RoundedCornerShape(20.dp), isDarkMode = isDarkMode)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            ReciterAvatar(
                                reciterId = null,
                                nameAr = currentPlayingFullReciterName ?: "",
                                nameEn = currentPlayingFullReciterName ?: "",
                                size = 40.dp,
                                isSelected = true,
                                isDarkMode = isDarkMode
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val surahName = QuranMetadata.ALL_SURAHS.find { it.number == currentPlayingFullSurahIndex }?.nameAr ?: "سورة"
                                Text(
                                    text = "$surahName كاملة",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentPlayingFullReciterName ?: "",
                                    fontSize = 11.sp,
                                    color = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FloatingActionButton(
                                onClick = { viewModel.toggleFullSurahAudio() },
                                containerColor = accentBlue,
                                contentColor = themeSpec.onAccent,
                                modifier = Modifier.size(38.dp),
                                shape = CircleShape
                            ) {
                                Icon(
                                    imageVector = if (isFullQuranPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "PlayPause",
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = { viewModel.stopFullSurahAudio() },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stop,
                                    contentDescription = "Stop",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val durationVal = fullQuranDuration.toFloat()
                    val maxVal = if (durationVal > 0f) durationVal else 100f
                    Slider(
                        value = sliderPosition.coerceIn(0f, maxVal),
                        onValueChange = {
                            isSeeking = true
                            sliderPosition = it
                        },
                        onValueChangeFinished = {
                            viewModel.seekFullSurahAudio(sliderPosition)
                            isSeeking = false
                        },
                        valueRange = 0f..maxVal,
                        colors = SliderDefaults.colors(
                            thumbColor = accentBlue,
                            activeTrackColor = accentBlue,
                            inactiveTrackColor = if (isDarkMode) Color(0x33FFFFFF) else Color(0x11000000)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatTime(if (isSeeking) sliderPosition.toInt() else fullQuranCurrentPosition),
                            fontSize = 10.sp,
                            color = secondaryTextColor
                        )
                        Text(
                            text = formatTime(fullQuranDuration),
                            fontSize = 10.sp,
                            color = secondaryTextColor
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(catalogBottomClearance))
        }
    }
}

// ==========================================
// 5. Settings Tab Implementation
// ==========================================
@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    textColor: Color,
    subtitleColor: Color,
    trailingControl: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = textColor,
                textAlign = TextAlign.Start
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = subtitleColor,
                textAlign = TextAlign.Start
            )
        }
        trailingControl()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsTab(viewModel: SajdahViewModel) {
    val context = LocalContext.current

    val calculationMethod by viewModel.calculationMethod.collectAsStateWithLifecycle()
    val madhab by viewModel.madhab.collectAsStateWithLifecycle()
    val preMinutes by viewModel.preMinutes.collectAsStateWithLifecycle()
    val isPrayerEnabled by viewModel.isPrayerEnabled.collectAsStateWithLifecycle()
    val isPreEnabled by viewModel.isPreEnabled.collectAsStateWithLifecycle()
    val isIqamaEnabled by viewModel.isIqamaEnabled.collectAsStateWithLifecycle()
    val autoSilentMode by viewModel.autoSilentMode.collectAsStateWithLifecycle()

    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val themeStyle by viewModel.themeStyle.collectAsStateWithLifecycle()
    val liquidGlassPalette by viewModel.liquidGlassPalette.collectAsStateWithLifecycle()
    val language by viewModel.appLanguage.collectAsStateWithLifecycle()
    val adhanSoundType by viewModel.adhanSoundType.collectAsStateWithLifecycle()
    val isPersistentNotificationEnabled by viewModel.isPersistentNotificationEnabled.collectAsStateWithLifecycle()
    val isDstEnabled by viewModel.isDstEnabled.collectAsStateWithLifecycle()
    val customAdhanUri by viewModel.customAdhanUri.collectAsStateWithLifecycle()
    val isBatteryOptimizationIgnored by viewModel.isBatteryOptimizationIgnored.collectAsStateWithLifecycle()
    val isExactAlarmPermissionGranted by viewModel.isExactAlarmPermissionGranted.collectAsStateWithLifecycle()
    val isAutoLocationEnabled by viewModel.isAutoLocationEnabled.collectAsStateWithLifecycle()
    val quranCacheSizeBytes by viewModel.quranCacheSizeBytes.collectAsStateWithLifecycle()
    val isFlipToSilenceEnabled by viewModel.isFlipToSilenceEnabled.collectAsStateWithLifecycle()
    val widgetTransparency by viewModel.widgetTransparency.collectAsStateWithLifecycle()
    val isDynamicBackgroundEnabled by viewModel.isDynamicBackgroundEnabled.collectAsStateWithLifecycle()
    val isLiteModeEnabled by viewModel.isLiteModeEnabled.collectAsStateWithLifecycle()
    val isAdhanVibrationEnabled by viewModel.isAdhanVibrationEnabled.collectAsStateWithLifecycle()
    val currentPattern by viewModel.vibrationPattern.collectAsStateWithLifecycle()
    val threshold by viewModel.countdownThreshold.collectAsStateWithLifecycle()
    val isPlayingPreview by viewModel.isTestAdhanPlaying.collectAsStateWithLifecycle()

    val audioPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
            viewModel.updateCustomAdhanUri(uri.toString())
        }
    }

    var showMethodExpanded by remember { mutableStateOf(false) }
    var showMadhabExpanded by remember { mutableStateOf(false) }

    val themeSpec = LocalAppThemeSpec.current
    val settingsAlign = Alignment.Start
    val settingsTextAlign = TextAlign.Start
    val textColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subtitleColor = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569)
    val accentColor = if (isDarkMode) themeSpec.primary else Color(0xFF0284C7)
    val dividerColor = if (isDarkMode) Color(0x1AFFFFFF) else Color(0x1A0F172A)
    val dropdownBgColor = if (isDarkMode) themeSpec.dropdownSurface else Color(0xFFF8FAFC)

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = accentColor,
        uncheckedThumbColor = Color(0xFF94A3B8),
        uncheckedTrackColor = if (isDarkMode) Color(0x22FFFFFF) else Color(0x1F0F172A),
        checkedBorderColor = accentColor,
        uncheckedBorderColor = accentColor.copy(alpha = 0.25f)
    )

    val bottomNavClearance = com.example.ui.components.LocalBottomNavClearance.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + bottomNavClearance),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            viewModel.trans("إعدادات التطبيق والمواقيت", "Settings & Preferences"),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center
        )
        Text(
            viewModel.trans("تخصيص المظهر، اللغة، أصوات الأذان وحساب الزوايا", "Personalize theme, language, Adhan sound, and methods"),
            fontSize = 12.sp,
            color = subtitleColor,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))

        // CARD 1: Appearance & Localization
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .glacierCard(RoundedCornerShape(20.dp), isDarkMode = isDarkMode)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    viewModel.trans("المظهر واللغة", "Appearance & Language"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = accentColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = settingsTextAlign
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Theme Option 1 (Classic Cosmic) vs Option 2 (Obsidian Liquid Glass + 5 Mood-Board Palettes)
                ThemePickerSection(
                    themeStyle = themeStyle,
                    selectedPalette = liquidGlassPalette,
                    isArabic = language != "en",
                    onSelectThemeStyle = { viewModel.updateThemeStyle(it) },
                    onSelectPalette = { viewModel.updateLiquidGlassPalette(it) },
                    onApplyAppIcon = { viewModel.applyThemeAppIcon() }
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // Dynamic Ambient Background motion toggle
                SettingsActionRow(
                    title = viewModel.trans("حركة الخلفية والألوان المحيطة", "Dynamic Ambient Background"),
                    subtitle = viewModel.trans(
                        "تحريك هادئ وسلس للإضاءة والألوان في الخلفية بسرعة 120 هرتز",
                        "Subtle smooth 120Hz motion for ambient background colors"
                    ),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Switch(
                        checked = isDynamicBackgroundEnabled && !isLiteModeEnabled,
                        enabled = !isLiteModeEnabled,
                        onCheckedChange = { viewModel.updateDynamicBackgroundEnabled(it) },
                        colors = switchColors,
                        modifier = Modifier.testTag("dynamic_background_toggle")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // Lite Performance Mode toggle for older / low-RAM devices
                SettingsActionRow(
                    title = viewModel.trans("الوضع الخفيف للأجهزة القديمة", "Lite Performance Mode"),
                    subtitle = viewModel.trans(
                        "يوقف المؤثرات والظلال الثقيلة والحركة المستمرة لأداء سلس وسريع",
                        "Disables heavy shadows, shaders & continuous animations for smooth performance"
                    ),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Switch(
                        checked = isLiteModeEnabled,
                        onCheckedChange = { viewModel.updateLiteModeEnabled(it) },
                        colors = switchColors,
                        modifier = Modifier.testTag("lite_mode_toggle")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // Language selection row
                SettingsActionRow(
                    title = viewModel.trans("لغة التطبيق", "App Language"),
                    subtitle = viewModel.trans("تغيير جميع واجهات التطبيق للإنجليزية أو العربية", "Switch overall platform language locale"),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { viewModel.updateLanguage("ar") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (language == "ar") accentColor else (if (isDarkMode) Color(0x19FFFFFF) else Color(0x140284C7)),
                                contentColor = if (language == "ar") themeSpec.onAccent else textColor
                            ),
                            shape = RoundedCornerShape(10.dp),
                            border = if (language == "ar") null else BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("العربية", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Button(
                            onClick = { viewModel.updateLanguage("en") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (language == "en") accentColor else (if (isDarkMode) Color(0x19FFFFFF) else Color(0x140284C7)),
                                contentColor = if (language == "en") themeSpec.onAccent else textColor
                            ),
                            shape = RoundedCornerShape(10.dp),
                            border = if (language == "en") null else BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("English", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // Persistent Notification tray row
                SettingsActionRow(
                    title = viewModel.trans("شريط الإشعارات الدائم", "Persistent Live Tracker"),
                    subtitle = viewModel.trans("شريط مستمر لمعرفة الصلاة القادمة والوقت المتبقي ريل-تايم", "Ongoing bar tracking next prayer countdown real-time"),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Switch(
                        checked = isPersistentNotificationEnabled,
                        onCheckedChange = { viewModel.togglePersistentNotification(it) },
                        colors = switchColors
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // Battery Optimization Ignore Row
                SettingsActionRow(
                    title = viewModel.trans("تشغيل الخلفية دون قيود", "Background Running Limits"),
                    subtitle = viewModel.trans("يمنع نظام تشغيل أندرويد من غلق التطبيق تلقائيا لضمان وصول الأذان في الوقت الدقيق", "Prevents Android from killing the app in background to guarantee precise on-time alerts"),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Button(
                        onClick = {
                            try {
                                context.startActivity(viewModel.getBatteryOptimizationIntent())
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBatteryOptimizationIgnored) Color(0x3334D399) else Color(0xFFF43F5E),
                            contentColor = if (isBatteryOptimizationIgnored) textColor else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (isBatteryOptimizationIgnored) {
                                viewModel.trans("محسن", "Optimized")
                            } else {
                                viewModel.trans("إلغاء القيود", "Disable Limits")
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // AutoStart Settings Button
                val isSupportedAutoStart = listOf("xiaomi", "oppo", "vivo", "oneplus", "samsung").contains(Build.MANUFACTURER.lowercase())
                if (isSupportedAutoStart) {
                    SettingsActionRow(
                        title = viewModel.trans("التشغيل التلقائي (لشاومي وغيرها)", "AutoStart (Xiaomi, etc)"),
                        subtitle = viewModel.trans("لمنع إغلاق التطبيق نهائياً والتأكد من انطلاق الأذان في وقته، يجب تفعيل التشغيل التلقائي.", "To prevent the app from being force-closed and ensure Adhan rings on time, enable AutoStart."),
                        textColor = textColor,
                        subtitleColor = subtitleColor
                    ) {
                        Button(
                            onClick = {
                                val intents = viewModel.getAutoStartIntents()
                                for (intent in intents) {
                                    try {
                                        context.startActivity(intent)
                                        break
                                    } catch (_: Exception) {}
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = themeSpec.onAccent),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(viewModel.trans("تفعيل", "Enable"), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = dividerColor)
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Exact Alarm Scheduler Permission
                SettingsActionRow(
                    title = viewModel.trans("تصريح التنبيهات الدقيقة (الأذان كمنبه)", "Exact Alarm Permission"),
                    subtitle = viewModel.trans("يتطلب نظام التشغيل هذا التصريح لضمان انطلاق صوت الأذان كمنبه حقيقي في الوقت الدقيق دون أي تأخير", "The system requires this permission to run Adhan as a real system alarm exactly on time"),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Button(
                        onClick = {
                            try {
                                context.startActivity(viewModel.getExactAlarmPermissionIntent())
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isExactAlarmPermissionGranted) Color(0x3334D399) else Color(0xFFF43F5E),
                            contentColor = if (isExactAlarmPermissionGranted) textColor else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (isExactAlarmPermissionGranted) {
                                viewModel.trans("ممنوح", "Granted")
                            } else {
                                viewModel.trans("تفعيل المنبه", "Grant Permission")
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // DST/Summer Time Toggle Row
                SettingsActionRow(
                    title = viewModel.trans("التوقيت الصيفي (+1 ساعة)", "Summer Time / DST (+1 hour)"),
                    subtitle = viewModel.trans("تقديم مواقيت الصلاة بمقدار ساعة واحدة في الصيف تلقائياً", "Shift all calculated prayer times forward by 1 hour"),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Switch(
                        checked = isDstEnabled,
                        onCheckedChange = { viewModel.toggleDst(it) },
                        colors = switchColors
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // Flip to Silence Toggle Row
                SettingsActionRow(
                    title = viewModel.trans("اقلب الهاتف على شاشته للصامت", "Flip to Silence"),
                    subtitle = viewModel.trans("اقلب الهاتف على الشاشة لكتم صوت الأذان على الفور", "Flip phone screen-down to mute the active Adhan sound"),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Switch(
                        checked = isFlipToSilenceEnabled,
                        onCheckedChange = { viewModel.toggleFlipToSilence(it) },
                        colors = switchColors
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // Widget Transparency Slider Row
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = settingsAlign
                ) {
                    Text(
                        viewModel.trans("شفافية الخلفية للويدجتس (${widgetTransparency}%)", "Widget Background Transparency (${widgetTransparency}%)"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = textColor,
                        textAlign = settingsTextAlign
                    )
                    Text(
                        viewModel.trans("التحكم في تأثير الزجاج (Glacier effect) لخلفيات الويدجت", "Control the glacier glass effect background transparency"),
                        fontSize = 11.sp,
                        color = subtitleColor,
                        textAlign = settingsTextAlign,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Slider(
                        value = widgetTransparency.toFloat(),
                        onValueChange = { viewModel.updateWidgetTransparency(it.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = if (isDarkMode) Color(0x33FFFFFF) else Color(0x220F172A)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CARD 2: Notifications Preferences & Adhan Audio
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .glacierCard(RoundedCornerShape(20.dp), isDarkMode = isDarkMode)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    viewModel.trans("أصوات وتنبيهات الأذان", "Alerts & Adhan Sounds"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = accentColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = settingsTextAlign
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Toggle 1: Direct Athan
                SettingsActionRow(
                    title = viewModel.trans("منبه وقت الأذان مباشرة", "Direct Adhan Alert"),
                    subtitle = viewModel.trans("تنبيه يطلق إشعاراً صوتياً فور دخول وقت الصلاة", "Vibrates and plays chosen theme ringtone immediately"),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Switch(
                        checked = isPrayerEnabled,
                        onCheckedChange = { viewModel.updateNotificationPreferences(preMinutes, it, isPreEnabled) },
                        colors = switchColors
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Toggle 2: Pre Athan
                SettingsActionRow(
                    title = viewModel.trans("منبه التذكير قبل الصلاة (التجهيز)", "Pre-Adhan Preparation Alert"),
                    subtitle = viewModel.trans("إشعار لطيف للاستعداد للصلاة والوضوء بموعد مسبق", "Gentle reminder to perform wudu a few minutes earlier"),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Switch(
                        checked = isPreEnabled,
                        onCheckedChange = { viewModel.updateNotificationPreferences(preMinutes, isPrayerEnabled, it) },
                        colors = switchColors
                    )
                }

                if (isPreEnabled) {
                    Spacer(modifier = Modifier.height(16.dp))
                    var sliderValue by remember(preMinutes) { mutableFloatStateOf(preMinutes.toFloat()) }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                viewModel.trans("توقيت التذكير قبل الأذان:", "Alert interval minutes before:"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                viewModel.trans("${sliderValue.toInt()} دقيقة", "${sliderValue.toInt()} min"),
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                        Slider(
                            value = sliderValue,
                            onValueChange = { sliderValue = it },
                            onValueChangeFinished = {
                                viewModel.updateNotificationPreferences(sliderValue.toInt(), isPrayerEnabled, isPreEnabled)
                            },
                            valueRange = 5f..30f,
                            steps = 4,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = if (isDarkMode) Color(0x22FFFFFF) else Color(0x220F172A)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Toggle 3: Iqama
                SettingsActionRow(
                    title = viewModel.trans("إشعار الإقامة (بعد الأذان)", "Iqama Alert (After Adhan)"),
                    subtitle = viewModel.trans("تذكير بوقت إقامة الصلاة بعد الأذان بـ 20 دقيقة (لغير الفجر والمغرب)", "Reminder for Iqama 20 minutes after Adhan"),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Switch(
                        checked = isIqamaEnabled,
                        onCheckedChange = { viewModel.updateIqamaEnabled(it) },
                        colors = switchColors
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // Auto Silent Option
                Text(
                    viewModel.trans("الوضع الصامت بعد الأذان (لمدة 30 دقيقة)", "Auto Silent Mode (for 30 min after Adhan)"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    color = textColor,
                    textAlign = settingsTextAlign
                )
                Spacer(modifier = Modifier.height(8.dp))

                val silentOptions = listOf(
                    Triple("off", viewModel.trans("معطل", "Off"), Icons.Outlined.NotificationsActive),
                    Triple("silent", viewModel.trans("وضع صامت", "Silent"), Icons.AutoMirrored.Outlined.VolumeOff),
                    Triple("vibrate", viewModel.trans("وضع هزاز", "Vibrate"), Icons.Outlined.Vibration)
                )

                val notifManager = remember(context) {
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                }
                var pendingSilentType by remember { mutableStateOf("") }
                val dndIntentLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
                ) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && notifManager.isNotificationPolicyAccessGranted) {
                        if (pendingSilentType.isNotEmpty()) {
                            viewModel.updateAutoSilentMode(pendingSilentType)
                            pendingSilentType = ""
                        }
                    } else {
                        android.widget.Toast.makeText(
                            context,
                            viewModel.trans("لم يتم منح صلاحية عدم الإزعاج", "Do Not Disturb permission was not granted"),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                        pendingSilentType = ""
                    }
                }

                val onSilentModeSelect: (String) -> Unit = { type ->
                    if ((type == "silent" || type == "vibrate") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !notifManager.isNotificationPolicyAccessGranted) {
                        pendingSilentType = type
                        val intent = Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        dndIntentLauncher.launch(intent)
                        android.widget.Toast.makeText(
                            context,
                            viewModel.trans("يرجى منح صلاحية عدم الإزعاج", "Please grant Do Not Disturb access"),
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    } else {
                        viewModel.updateAutoSilentMode(type)
                    }
                }

                silentOptions.forEach { (type, label, icon) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSilentModeSelect(type) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                label,
                                fontSize = 12.sp,
                                color = textColor,
                                fontWeight = if (autoSilentMode == type) FontWeight.Bold else FontWeight.Normal,
                                textAlign = settingsTextAlign
                            )
                        }
                        RadioButton(
                            selected = autoSilentMode == type,
                            onClick = { onSilentModeSelect(type) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = accentColor,
                                unselectedColor = subtitleColor.copy(alpha = 0.6f)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // Adhan sound choosing block
                Text(
                    viewModel.trans("اختر صوت تنبيه الأذان:", "Choose Adhan Alert Sound:"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    color = textColor,
                    textAlign = settingsTextAlign
                )
                Spacer(modifier = Modifier.height(8.dp))

                val customSoundLabel = if (!customAdhanUri.isNullOrEmpty()) {
                    viewModel.trans("ملف أذان مخصص مفعل", "Custom Phone Track Active")
                } else {
                    viewModel.trans("اختر ملف أذان مخصص من الهاتف...", "Pick custom local track...")
                }

                val sounds = listOf(
                    Triple("silent", viewModel.trans("اهتزاز صامت (بدون صوت)", "Silent (Vibration only)"), Icons.AutoMirrored.Outlined.VolumeMute),
                    Triple("beep", viewModel.trans("رنين تنبيه هادئ", "Soft Spiritual Notification Beep"), Icons.AutoMirrored.Outlined.VolumeDown),
                    Triple("adhan_makkah", viewModel.trans("أذان الحرم المكي", "Makkah Adhan"), Icons.AutoMirrored.Outlined.VolumeUp),
                    Triple("adhan_madinah", viewModel.trans("أذان المسجد النبوي", "Madinah Adhan"), Icons.AutoMirrored.Outlined.VolumeUp),
                    Triple("adhan_egypt", viewModel.trans("أذان مصري (الشيخ عبد الباسط)", "Egyptian Adhan (Sheikh Abdul Basit)"), Icons.AutoMirrored.Outlined.VolumeUp),
                    Triple("adhan_islam_sobhy", viewModel.trans("أذان بصوت القارئ إسلام صبحي", "Adhan by Reciter Islam Sobhy"), Icons.AutoMirrored.Outlined.VolumeUp),
                    Triple("custom", customSoundLabel, Icons.AutoMirrored.Outlined.VolumeUp)
                )

                sounds.forEach { (type, label, icon) ->
                    val onPickSound = {
                        if (type == "custom" && customAdhanUri.isNullOrEmpty()) {
                            audioPickerLauncher.launch(arrayOf("audio/*"))
                        } else {
                            viewModel.updateAdhanSound(type)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPickSound() }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                label,
                                fontSize = 12.sp,
                                color = textColor,
                                fontWeight = if (adhanSoundType == type) FontWeight.Bold else FontWeight.Normal,
                                textAlign = settingsTextAlign
                            )
                        }
                        RadioButton(
                            selected = adhanSoundType == type,
                            onClick = { onPickSound() },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = accentColor,
                                unselectedColor = subtitleColor.copy(alpha = 0.6f)
                            )
                        )
                    }
                }

                if (!customAdhanUri.isNullOrEmpty()) {
                    Text(
                        text = viewModel.trans("موقع الملف: ", "File URI: ") + customAdhanUri,
                        fontSize = 11.sp,
                        color = accentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        textAlign = settingsTextAlign,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Start
                ) {
                    TextButton(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = viewModel.trans("تصفح واختيار ملف أذان مخصص من الهاتف...", "Browse & choose custom alert track from phone..."),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }
                }

                if (adhanSoundType != "silent") {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isPlayingPreview) {
                                    viewModel.stopTestAdhanSound()
                                } else {
                                    viewModel.playTestAdhanSound()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlayingPreview) Color(0xFFEF4444) else accentColor,
                                contentColor = if (isPlayingPreview) Color.White else themeSpec.onAccent
                            ),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                if (isPlayingPreview) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                if (isPlayingPreview) viewModel.trans("إيقاف", "Stop") else viewModel.trans("استماع", "Listen"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                com.example.util.AdhanVibrationHelper.previewVibration(
                                    context = context,
                                    pattern = viewModel.vibrationPattern.value
                                )
                            },
                            enabled = isAdhanVibrationEnabled,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = themeSpec.secondary,
                                contentColor = themeSpec.onAccent,
                                disabledContainerColor = themeSpec.secondary.copy(alpha = 0.22f),
                                disabledContentColor = textColor.copy(alpha = 0.38f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_adhan_vibration_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Vibration, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                viewModel.trans("تجربة الاهتزاز", "Test Vibrate"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = dividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                SettingsActionRow(
                    title = viewModel.trans("الاهتزاز وقت الأذان", "Vibration During Adhan"),
                    subtitle = viewModel.trans(
                        "اختياري — تفعيل أو إيقاف اهتزاز الهاتف عند دخول وقت الصلاة",
                        "Optional — enable or disable phone vibration when Adhan starts"
                    ),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Switch(
                        checked = isAdhanVibrationEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.updateAdhanVibrationEnabled(enabled)
                            if (enabled) {
                                com.example.util.AdhanVibrationHelper.previewVibration(context, currentPattern)
                            }
                        },
                        colors = switchColors,
                        modifier = Modifier.testTag("adhan_vibration_toggle")
                    )
                }

                AnimatedVisibility(visible = isAdhanVibrationEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                    ) {
                        Text(
                            text = viewModel.trans("نمط الاهتزاز المخصص", "Custom Vibration Pattern"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = textColor,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = settingsTextAlign
                        )
                        Text(
                            text = viewModel.trans(
                                "اضغط على أي نمط لاختياره وتجربته فوراً",
                                "Tap any pattern to select and preview immediately"
                            ),
                            fontSize = 11.sp,
                            color = subtitleColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            textAlign = settingsTextAlign
                        )

                        val vibPatterns = listOf(
                            com.example.util.AdhanVibrationHelper.PATTERN_GENTLE to viewModel.trans("خفيف وبسيط", "Gentle & Light"),
                            com.example.util.AdhanVibrationHelper.PATTERN_SIMPLE to viewModel.trans("نبضة بسيطة", "Simple Pulse"),
                            com.example.util.AdhanVibrationHelper.PATTERN_STANDARD to viewModel.trans("قياسي", "Standard"),
                            com.example.util.AdhanVibrationHelper.PATTERN_HEARTBEAT to viewModel.trans("نبض القلب", "Heartbeat"),
                            com.example.util.AdhanVibrationHelper.PATTERN_CONTINUOUS to viewModel.trans("مستمر", "Continuous")
                        )

                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            vibPatterns.forEach { (pattern, label) ->
                                FilterChip(
                                    selected = currentPattern == pattern,
                                    onClick = {
                                        viewModel.updateVibrationPattern(pattern)
                                        com.example.util.AdhanVibrationHelper.previewVibration(context, pattern)
                                    },
                                    label = { Text(label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accentColor.copy(alpha = 0.2f),
                                        selectedLabelColor = accentColor
                                    ),
                                    modifier = Modifier.testTag("vibration_pattern_$pattern")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = viewModel.trans("تنبيه اللون الأحمر عند اقتراب وقت الصلاة (بالدقائق): $threshold", "Red countdown warning threshold (minutes): $threshold"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = textColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = settingsTextAlign
                )
                Slider(
                    value = threshold.toFloat(),
                    onValueChange = { viewModel.updateCountdownThreshold(it.toInt()) },
                    valueRange = 1f..30f,
                    steps = 28,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CARD 2.5: Auto Location Tracking
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .glacierCard(RoundedCornerShape(20.dp), isDarkMode = isDarkMode)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    viewModel.trans("تتبع الموقع التلقائي (الـ GPS المتنقل)", "Auto GPS Location Tracking"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = accentColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = settingsTextAlign
                )
                Spacer(modifier = Modifier.height(16.dp))

                SettingsActionRow(
                    title = viewModel.trans("تحديث الموقع تلقائياً عند الحركة", "Auto-update Location on Move"),
                    subtitle = viewModel.trans(
                        "لضمان دقة مواقيت الصلاة والأذان بدقة، يقوم التطبيق بتحديث موقعك الجغرافي وتحديد اسم المنطقة تلقائياً بمجرد تحركك لمسافة 1 كم أو أكثر خارج النطاق.",
                        "Maintains prayer times precision by auto-updating your location and resolving area/district name whenever you travel 1 km or more."
                    ),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    Switch(
                        checked = isAutoLocationEnabled,
                        onCheckedChange = { viewModel.setAutoLocationEnabled(it) },
                        colors = switchColors
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CARD 3: Calculation Parameters
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .glacierCard(RoundedCornerShape(20.dp), isDarkMode = isDarkMode)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = settingsAlign
            ) {
                Text(
                    viewModel.trans("إعدادات الحساب الرياضي الفلكي", "Astronomical Calculation Methods"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = accentColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = settingsTextAlign
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    viewModel.trans("هيئة حساب مواقيت الصلاة (الزوايا):", "Prayer Calculation Standard:"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = settingsTextAlign
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { showMethodExpanded = !showMethodExpanded },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDarkMode) Color(0x11FFFFFF) else Color(0x0D0F172A),
                        contentColor = textColor
                    ),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    val currentMethodLabel = if (language == "en") {
                        when (calculationMethod) {
                            CalculationMethod.EGYPT -> "Egyptian General Authority of Survey"
                            CalculationMethod.KARACHI -> "Univ. of Islamic Sciences, Karachi"
                            CalculationMethod.UMM_AL_QURA -> "Umm Al-Qura University, Makkah"
                            CalculationMethod.ISNA -> "Islamic Society of N. America (ISNA)"
                            CalculationMethod.MWL -> "Muslim World League (MWL)"
                        }
                    } else calculationMethod.displayName
                    Text(currentMethodLabel, fontSize = 12.sp, textAlign = TextAlign.Center)
                }

                if (showMethodExpanded) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = dropdownBgColor),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.20f))
                    ) {
                        Column {
                            CalculationMethod.entries.forEach { entries ->
                                val enumLabel = if (language == "en") {
                                    when (entries) {
                                        CalculationMethod.EGYPT -> "Egyptian General Authority"
                                        CalculationMethod.KARACHI -> "Univ. of Islamic Sciences, Karachi"
                                        CalculationMethod.UMM_AL_QURA -> "Umm Al-Qura Univ. Makkah"
                                        CalculationMethod.ISNA -> "Islamic Society (ISNA)"
                                        CalculationMethod.MWL -> "Muslim World League (MWL)"
                                    }
                                } else entries.displayName
                                DropdownMenuItem(
                                    text = { Text(enumLabel, fontSize = 12.sp, color = textColor, modifier = Modifier.fillMaxWidth(), textAlign = settingsTextAlign) },
                                    onClick = {
                                        viewModel.updateCalculationSettings(entries, madhab)
                                        showMethodExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    viewModel.trans("المذهب الفقهي لحساب صلاة العصر:", "Asr Calculation Juristic Method (Madhab):"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = settingsTextAlign
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { showMadhabExpanded = !showMadhabExpanded },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDarkMode) Color(0x11FFFFFF) else Color(0x0D0F172A),
                        contentColor = textColor
                    ),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    val madhabLabel = if (language == "en") {
                        when (madhab) {
                            Madhab.SHAFI -> "Standard (Shafi'i, Maliki, Hanbali)"
                            Madhab.HANAFI -> "Hanafi school of opinion"
                        }
                    } else madhab.displayName
                    Text(madhabLabel, fontSize = 12.sp, textAlign = TextAlign.Center)
                }

                if (showMadhabExpanded) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = dropdownBgColor),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.20f))
                    ) {
                        Column {
                            Madhab.entries.forEach { entries ->
                                val enumLabel = if (language == "en") {
                                    when (entries) {
                                        Madhab.SHAFI -> "Standard (Shafi'i, Maliki, Hanbali)"
                                        Madhab.HANAFI -> "Hanafi school"
                                    }
                                } else entries.displayName
                                DropdownMenuItem(
                                    text = { Text(enumLabel, fontSize = 12.sp, color = textColor, modifier = Modifier.fillMaxWidth(), textAlign = settingsTextAlign) },
                                    onClick = {
                                        viewModel.updateCalculationSettings(calculationMethod, entries)
                                        showMadhabExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CARD 4: Storage & Cache
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .glacierCard(RoundedCornerShape(20.dp), isDarkMode = isDarkMode)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    viewModel.trans("مساحة التخزين والكاش", "Storage & Cache"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = accentColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = settingsTextAlign
                )
                Spacer(modifier = Modifier.height(16.dp))

                SettingsActionRow(
                    title = viewModel.trans("مسح تلاوات القرآن المحملة", "Clear Downloaded Quran Audio"),
                    subtitle = viewModel.trans(
                        "حذف جميع الملفات الصوتية التي تم تنزيلها مسبقاً للاستماع بدون إنترنت وتوفير مساحة التخزين.",
                        "Delete all downloaded audio files used for offline listening to free up storage space."
                    ),
                    textColor = textColor,
                    subtitleColor = subtitleColor
                ) {
                    IconButton(
                        onClick = { viewModel.clearQuranAudioCache() },
                        modifier = Modifier.background(Color(0x22EF4444), CircleShape)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Clear Cache", tint = Color(0xFFEF4444))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val cacheMb = quranCacheSizeBytes / (1024.0 * 1024.0)
                val formatMb = String.format(Locale.US, "%.1f MB", cacheMb)
                val maxMb = 500.0
                val progress = (cacheMb / maxMb).toFloat().coerceIn(0f, 1f)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        viewModel.trans("المساحة المستخدمة:", "Storage Used:"),
                        fontSize = 12.sp,
                        color = textColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        formatMb,
                        fontSize = 12.sp,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accentColor,
                    trackColor = if (isDarkMode) Color(0x33FFFFFF) else Color(0x220F172A)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Informational footer
        Text(
            viewModel.trans("تطبيق وذكّر v1.12.0", "Wa Zakker App v1.12.0"),
            fontSize = 11.sp,
            color = Color(0xFF64748B),
            textAlign = TextAlign.Center
        )
        Text(
            viewModel.trans("جميع الحقوق محفوظة © 2026 - 2027 بواسطة مهند الشاطر", "All Rights Reserved © 2026 - 2027 by Muhannad El-Shater"),
            fontSize = 10.sp,
            color = Color(0xFF64748B),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "صدقة جارية على روح محمد الشاطر",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}
