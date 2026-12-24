package com.example

import android.Manifest
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.MainDashboard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.SajdahViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState

class MainActivity : ComponentActivity() {
    companion object {
        private const val MAX_SUPPORTED_REFRESH_RATE_HZ = 120.5f
    }

    private val viewModel: SajdahViewModel by viewModels()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            configureHighRefreshRate()
        }

        override fun onDisplayRemoved(displayId: Int) = Unit

        override fun onDisplayChanged(displayId: Int) {
            configureHighRefreshRate()
        }
    }

    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        configureHighRefreshRate()
        window.decorView.post { configureHighRefreshRate() }
        try {
            (getSystemService(DISPLAY_SERVICE) as? DisplayManager)
                ?.registerDisplayListener(displayListener, null)
        } catch (_: Exception) {
        }
        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
            val themeStyle by viewModel.themeStyle.collectAsStateWithLifecycle()
            val liquidGlassPalette by viewModel.liquidGlassPalette.collectAsStateWithLifecycle()
            val isLiteModeEnabled by viewModel.isLiteModeEnabled.collectAsStateWithLifecycle()
            val language by viewModel.appLanguage.collectAsStateWithLifecycle()

            MyApplicationTheme(
                darkTheme = isDarkMode,
                themeStyle = themeStyle,
                liquidGlassPalette = liquidGlassPalette,
                isLiteMode = isLiteModeEnabled
            ) {
                val permissions = remember {
                    buildList {
                        add(Manifest.permission.ACCESS_FINE_LOCATION)
                        add(Manifest.permission.ACCESS_COARSE_LOCATION)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                val permissionsState = rememberMultiplePermissionsState(permissions = permissions)

                LaunchedEffect(Unit) {
                    if (!permissionsState.allPermissionsGranted) {
                        permissionsState.launchMultiplePermissionRequest()
                    }
                }

                val context = androidx.compose.ui.platform.LocalContext.current

                val hasLocationPermission = permissionsState.permissions.any {
                    (it.permission == Manifest.permission.ACCESS_FINE_LOCATION ||
                     it.permission == Manifest.permission.ACCESS_COARSE_LOCATION) &&
                     it.status.isGranted
                } || androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                LaunchedEffect(hasLocationPermission) {
                    if (hasLocationPermission) {
                        viewModel.startContinuousLocationUpdates()
                    }
                }

                val layoutDirection = if (language == "en") {
                    androidx.compose.ui.unit.LayoutDirection.Ltr
                } else {
                    androidx.compose.ui.unit.LayoutDirection.Rtl
                }

                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides layoutDirection
                ) {
                    MainDashboard(viewModel = viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        configureHighRefreshRate()
        viewModel.checkBatteryOptimizationStatus()
        viewModel.checkExactAlarmPermissionStatus()
        if (viewModel.hasLocationPermission()) {
            viewModel.startContinuousLocationUpdates()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureHighRefreshRate()
        }
    }

    override fun onDestroy() {
        try {
            (getSystemService(DISPLAY_SERVICE) as? DisplayManager)
                ?.unregisterDisplayListener(displayListener)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun configureHighRefreshRate() {
        try {
            val activeDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display ?: (getSystemService(DISPLAY_SERVICE) as? DisplayManager)
                    ?.getDisplay(Display.DEFAULT_DISPLAY)
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }

            val currentMode = activeDisplay?.mode
            val supportedModes = activeDisplay?.supportedModes

            if (currentMode != null && !supportedModes.isNullOrEmpty()) {
                val bestMode = supportedModes
                    .filter { mode ->
                        mode.physicalWidth == currentMode.physicalWidth &&
                            mode.physicalHeight == currentMode.physicalHeight &&
                            mode.refreshRate <= MAX_SUPPORTED_REFRESH_RATE_HZ
                    }
                    .maxByOrNull { it.refreshRate }
                    ?: currentMode

                val layoutParams = window.attributes
                var changed = false
                if (layoutParams.preferredDisplayModeId != bestMode.modeId) {
                    layoutParams.preferredDisplayModeId = bestMode.modeId
                    changed = true
                }
                if (layoutParams.preferredRefreshRate != bestMode.refreshRate) {
                    layoutParams.preferredRefreshRate = bestMode.refreshRate
                    changed = true
                }
                if (changed) {
                    window.attributes = layoutParams
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    window.setFrameRateBoostOnTouchEnabled(true)
                    window.decorView.requestedFrameRate = bestMode.refreshRate
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.setFrameRateBoostOnTouchEnabled(true)
            }
        } catch (_: Exception) {
            // Fall back safely to the platform default refresh rate
        }
    }
}
