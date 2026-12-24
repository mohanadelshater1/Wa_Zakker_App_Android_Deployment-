package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Vibrator
import android.os.VibrationEffect
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.calculation.*
import com.example.data.local.PrepopulationData
import com.example.data.local.SajdahDatabase
import com.example.data.model.AppPreference
import com.example.data.model.ThikrItem
import com.example.data.model.CachedQuranVerse
import com.example.ui.theme.AppThemeStyle
import com.example.ui.theme.LiquidGlassPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import org.json.JSONObject
import org.json.JSONArray
import java.net.URL

data class QuranVerse(
    val verseNumber: Int,
    val text: String,
    val translation: String,
    val audioUrl: String,
    val juz: Int = 1,
    val page: Int = 0
)

data class QuranReciter(
    val id: String,
    val nameAr: String,
    val nameEn: String
)

data class QuranSurah(
    val name: String,
    val description: String,
    val verses: List<String>
)

class SajdahViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SajdahDatabase.getDatabase(application)
    private val dao = db.sajdahDao()
    private val context = application.applicationContext


    private val _downloadedSurahs = MutableStateFlow<Set<String>>(emptySet())
    val downloadedSurahs: StateFlow<Set<String>> = _downloadedSurahs.asStateFlow()

    private val _downloadingSurahs = MutableStateFlow<Set<String>>(emptySet())
    val downloadingSurahs: StateFlow<Set<String>> = _downloadingSurahs.asStateFlow()

    private val _quranCacheSizeBytes = MutableStateFlow<Long>(0L)
    val quranCacheSizeBytes: StateFlow<Long> = _quranCacheSizeBytes.asStateFlow()

    fun refreshDownloadedSurahs() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val cacheDir = java.io.File(context.cacheDir, "quran_audio_cache")
            if (cacheDir.exists() && cacheDir.isDirectory) {
                val files = cacheDir.listFiles()
                _downloadedSurahs.value = files?.map { it.name }?.toSet() ?: emptySet()
                _quranCacheSizeBytes.value = files?.map { it.length() }?.sum() ?: 0L
            } else {
                _downloadedSurahs.value = emptySet()
                _quranCacheSizeBytes.value = 0L
            }
        }
    }

    fun getCacheFileName(reciterName: String, surahNumber: Int): String {
        return "${reciterName.hashCode()}_${surahNumber}.mp3"
    }

    fun downloadSurahAudio(reciterServerUrl: String, reciterName: String, surahNumber: Int) {
        val fileName = getCacheFileName(reciterName, surahNumber)
        if (_downloadingSurahs.value.contains(fileName)) return
        _downloadingSurahs.value = _downloadingSurahs.value + fileName
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            var connection: java.net.HttpURLConnection? = null
            var tempFile: java.io.File? = null
            try {
                val baseUrl = if (reciterServerUrl.endsWith("/")) reciterServerUrl else "$reciterServerUrl/"
                val urlString = String.format(java.util.Locale.US, "%s%03d.mp3", baseUrl, surahNumber)
                val url = java.net.URL(urlString)
                
                val cacheDir = java.io.File(context.cacheDir, "quran_audio_cache")
                if (!cacheDir.exists()) cacheDir.mkdirs()
                
                val finalFile = java.io.File(cacheDir, fileName)
                tempFile = java.io.File(cacheDir, "$fileName.tmp")
                connection = (url.openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 12000
                    readTimeout = 20000
                    instanceFollowRedirects = true
                }
                if (connection.responseCode == java.net.HttpURLConnection.HTTP_OK) {
                    connection.inputStream.use { input ->
                        java.io.FileOutputStream(tempFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (tempFile.length() > 1024) {
                        if (finalFile.exists()) finalFile.delete()
                        tempFile.renameTo(finalFile)
                    } else {
                        tempFile.delete()
                    }
                }
                refreshDownloadedSurahs()
            } catch (e: Exception) {
                e.printStackTrace()
                tempFile?.delete()
            } finally {
                connection?.disconnect()
                _downloadingSurahs.value = _downloadingSurahs.value - fileName
            }
        }
    }

    fun clearQuranAudioCache() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val cacheDir = java.io.File(context.cacheDir, "quran_audio_cache")
            if (cacheDir.exists() && cacheDir.isDirectory) {
                cacheDir.listFiles()?.forEach { it.delete() }
            }
            refreshDownloadedSurahs()
        }
    }

    // User coordinates

    private val _latitude = MutableStateFlow(30.0444)
    val latitude: StateFlow<Double> = _latitude

    private val _longitude = MutableStateFlow(31.2357)
    val longitude: StateFlow<Double> = _longitude

    private val _locationName = MutableStateFlow("القاهرة، مصر (الافتراضي)")
    val locationName: StateFlow<String> = _locationName

    // Preferences
    private val _calculationMethod = MutableStateFlow(CalculationMethod.EGYPT)
    val calculationMethod: StateFlow<CalculationMethod> = _calculationMethod

    private val _madhab = MutableStateFlow(Madhab.SHAFI)
    val madhab: StateFlow<Madhab> = _madhab

    private val _preMinutes = MutableStateFlow(15)
    val preMinutes: StateFlow<Int> = _preMinutes

    private val _isPrayerEnabled = MutableStateFlow(true)
    val isPrayerEnabled: StateFlow<Boolean> = _isPrayerEnabled

    private val _isPreEnabled = MutableStateFlow(true)
    val isPreEnabled: StateFlow<Boolean> = _isPreEnabled

    private val _isIqamaEnabled = MutableStateFlow(false)
    val isIqamaEnabled: StateFlow<Boolean> = _isIqamaEnabled

    private val _autoSilentMode = MutableStateFlow("off")
    val autoSilentMode: StateFlow<String> = _autoSilentMode

    // Auto Location updates on 1km motion
    private val _isAutoLocationEnabled = MutableStateFlow(true)
    val isAutoLocationEnabled: StateFlow<Boolean> = _isAutoLocationEnabled.asStateFlow()

    // Theme Mode (is isDarkMode)
    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode

    // Theme Style (Option 1: Classic Cosmic vs Option 2: Liquid Glass) & 2026 Aurora Luxury Palette
    private val _themeStyle = MutableStateFlow(AppThemeStyle.CLASSIC)
    val themeStyle: StateFlow<AppThemeStyle> = _themeStyle.asStateFlow()

    private val _liquidGlassPalette = MutableStateFlow(LiquidGlassPalette.OBSIDIAN_VIOLET)
    val liquidGlassPalette: StateFlow<LiquidGlassPalette> = _liquidGlassPalette.asStateFlow()

    // App Language ("ar" / "en")
    private val _appLanguage = MutableStateFlow("ar")
    val appLanguage: StateFlow<String> = _appLanguage

    // Adhan Sound type ("silent", "beep", "adhan_makkah")
    private val _adhanSoundType = MutableStateFlow("adhan_makkah")
    val adhanSoundType: StateFlow<String> = _adhanSoundType

    private val _isTestAdhanPlaying = MutableStateFlow(false)
    val isTestAdhanPlaying: StateFlow<Boolean> = _isTestAdhanPlaying.asStateFlow()

    // Persistent Live Tracker Notification
    private val _isPersistentNotificationEnabled = MutableStateFlow(true)
    val isPersistentNotificationEnabled: StateFlow<Boolean> = _isPersistentNotificationEnabled

    // Summer Time / Daylight Saving Time (DST) Preference
    private val _isDstEnabled = MutableStateFlow(false)
    val isDstEnabled: StateFlow<Boolean> = _isDstEnabled

    // Custom Adhan local storage URI
    private val _customAdhanUri = MutableStateFlow<String?>(null)
    val customAdhanUri: StateFlow<String?> = _customAdhanUri

    // Flip to Silence state variable
    private val _isFlipToSilenceEnabled = MutableStateFlow(true)
    val isFlipToSilenceEnabled: StateFlow<Boolean> = _isFlipToSilenceEnabled

    // Battery optimization ignore state
    private val _isBatteryOptimizationIgnored = MutableStateFlow(true)
    val isBatteryOptimizationIgnored: StateFlow<Boolean> = _isBatteryOptimizationIgnored.asStateFlow()

    // Exact alarm permission state
    private val _isExactAlarmPermissionGranted = MutableStateFlow(true)
    val isExactAlarmPermissionGranted: StateFlow<Boolean> = _isExactAlarmPermissionGranted.asStateFlow()

    fun checkBatteryOptimizationStatus() {
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            _isBatteryOptimizationIgnored.value = pm.isIgnoringBatteryOptimizations(context.packageName)
        } catch(e: Exception) {
            e.printStackTrace()
        }
    }

    fun getBatteryOptimizationIntent(): android.content.Intent {
        return android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
        }
    }

    fun getAutoStartIntents(): List<android.content.Intent> {
        val intents = mutableListOf<android.content.Intent>()
        val manufacturer = android.os.Build.MANUFACTURER.lowercase()
        try {
            when {
                "xiaomi".equals(manufacturer, ignoreCase = true) -> {
                    intents.add(android.content.Intent().apply {
                        component = android.content.ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
                    })
                }
                "oppo".equals(manufacturer, ignoreCase = true) -> {
                    intents.add(android.content.Intent().apply {
                        component = android.content.ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")
                    })
                }
                "vivo".equals(manufacturer, ignoreCase = true) -> {
                    intents.add(android.content.Intent().apply {
                        component = android.content.ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")
                    })
                }
                "oneplus".equals(manufacturer, ignoreCase = true) -> {
                    intents.add(android.content.Intent().apply {
                        component = android.content.ComponentName("com.oneplus.security", "com.oneplus.security.chainlaunch.view.AllowAutoStartActivity")
                    })
                }
                "samsung".equals(manufacturer, ignoreCase = true) -> {
                    intents.add(android.content.Intent().apply {
                        component = android.content.ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity")
                    })
                }
            }
        } catch (e: Exception) {}
        intents.add(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}")))
        return intents
    }

    fun checkExactAlarmPermissionStatus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
                _isExactAlarmPermissionGranted.value = am.canScheduleExactAlarms()
            } else {
                _isExactAlarmPermissionGranted.value = true
            }
        } catch(e: Exception) {
            e.printStackTrace()
        }
    }

    fun getExactAlarmPermissionIntent(): android.content.Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = android.net.Uri.parse("package:${context.packageName}")
            }
        } else {
            android.content.Intent()
        }
    }

    private var locationCallback: com.google.android.gms.location.LocationCallback? = null
    private val fusedLocationClient by lazy {
        com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
    }

    fun setAutoLocationEnabled(enabled: Boolean) {
        _isAutoLocationEnabled.value = enabled
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_auto_location", enabled.toString()))
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                if (enabled) {
                    if (hasLocationPermission()) {
                        startContinuousLocationUpdates()
                    }
                } else {
                    stopContinuousLocationUpdates()
                }
            }
        }
    }

    suspend fun reverseGeocode(context: android.content.Context, lat: Double, lng: Double): String {
        return kotlinx.coroutines.withContext(Dispatchers.IO) {
            val locale = java.util.Locale.forLanguageTag(_appLanguage.value)
            val geocoder = android.location.Geocoder(context, locale)
            try {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(lat, lng, 1)
                if (!addresses.isNullOrEmpty()) {
                    val address = addresses[0]
                    val subLocality = address.subLocality // Area / Neighborhood (e.g. "Al-Maadi", "Nasr City", "الدقي")
                    val locality = address.locality       // City (e.g. "Cairo", "الرياض")
                    val adminArea = address.adminArea     // State / Governorate (e.g. "Giza", "Cairo Governorate")
                    val country = address.countryName     // Country (e.g. "Egypt", "مصر")

                    val area = when {
                        !subLocality.isNullOrBlank() -> subLocality
                        !locality.isNullOrBlank() -> locality
                        !adminArea.isNullOrBlank() -> adminArea
                        else -> ""
                    }

                    val secondary = when {
                        !locality.isNullOrBlank() && locality != area -> locality
                        !adminArea.isNullOrBlank() && adminArea != area -> adminArea
                        !country.isNullOrBlank() -> country
                        else -> ""
                    }

                    if (area.isNotEmpty()) {
                        if (secondary.isNotEmpty()) {
                            "$area، $secondary"
                        } else {
                            area
                        }
                    } else {
                        "موقع منسق تلقائياً"
                    }
                } else {
                    "موقعك الحالي (تلقائي)"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                "موقعك الحالي (تلقائي)"
            }
        }
    }

    fun hasLocationPermission(): Boolean {
        return androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
        androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun startContinuousLocationUpdates() {
        if (!_isAutoLocationEnabled.value) return
        if (locationCallback != null) return // Already running

        // Check permissions
        if (!hasLocationPermission()) {
            android.util.Log.d("LocationUpdates", "Cannot start location updates: permission not granted yet")
            return
        }

        val request = com.google.android.gms.location.LocationRequest.Builder(
            com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            60000L // 1 minute interval
        ).apply {
            setMinUpdateIntervalMillis(30000L) // Fastest interval: 30 seconds
            setMinUpdateDistanceMeters(1000f) // Minimum distance: 1000m (1 km)
        }.build()

        val callback = object : com.google.android.gms.location.LocationCallback() {
            override fun onLocationResult(locationResult: com.google.android.gms.location.LocationResult) {
                val lastLoc = locationResult.lastLocation ?: return
                
                val currentLat = _latitude.value
                val currentLng = _longitude.value
                
                val results = FloatArray(1)
                android.location.Location.distanceBetween(
                    currentLat, currentLng,
                    lastLoc.latitude, lastLoc.longitude,
                    results
                )
                val distance = results[0]
                
                val isDefaultLoc = (currentLat == 30.0444 && currentLng == 31.2357 && _locationName.value.contains("الافتراضي"))
                
                if (distance >= 1000f || isDefaultLoc) {
                    viewModelScope.launch {
                        val areaName = reverseGeocode(context, lastLoc.latitude, lastLoc.longitude)
                        updateGeographicalLocation(lastLoc.latitude, lastLoc.longitude, areaName)
                        android.util.Log.d("LocationUpdates", "Auto-updated location to $areaName due to $distance meters movement")
                    }
                }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(
                request,
                callback,
                android.os.Looper.getMainLooper()
            )
            locationCallback = callback
            android.util.Log.d("LocationUpdates", "Successfully started 1km continuous location updates")
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    fun stopContinuousLocationUpdates() {
        val callback = locationCallback ?: return
        try {
            fusedLocationClient.removeLocationUpdates(callback)
            locationCallback = null
            android.util.Log.d("LocationUpdates", "Stopped continuous location updates")
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Widget Transparency setting (0 to 100). Default is 40.
    private val _widgetTransparency = MutableStateFlow(40)
    val widgetTransparency: StateFlow<Int> = _widgetTransparency

    private val _countdownThreshold = MutableStateFlow(10)
    val countdownThreshold: StateFlow<Int> = _countdownThreshold

    private val _isDynamicBackgroundEnabled = MutableStateFlow(true)
    val isDynamicBackgroundEnabled: StateFlow<Boolean> = _isDynamicBackgroundEnabled

    private val _isLiteModeEnabled = MutableStateFlow(
        com.example.util.DevicePerformanceHelper.isLowEndDevice(context)
    )
    val isLiteModeEnabled: StateFlow<Boolean> = _isLiteModeEnabled

    private val _isAdhanVibrationEnabled = MutableStateFlow(true)
    val isAdhanVibrationEnabled: StateFlow<Boolean> = _isAdhanVibrationEnabled

    private val _vibrationPattern = MutableStateFlow(com.example.util.AdhanVibrationHelper.PATTERN_GENTLE)
    val vibrationPattern: StateFlow<String> = _vibrationPattern

    // Full Quran Online audio player variables (mp3quran)
    private var fullQuranMediaPlayer: android.media.MediaPlayer? = null
    @Volatile
    private var isFullQuranPrepared: Boolean = false
    private var audioProgressJob: kotlinx.coroutines.Job? = null

    private val _currentPlayingFullReciterName = MutableStateFlow<String?>(null)
    val currentPlayingFullReciterName: StateFlow<String?> = _currentPlayingFullReciterName

    private val _currentPlayingFullSurahIndex = MutableStateFlow<Int>(-1)
    val currentPlayingFullSurahIndex: StateFlow<Int> = _currentPlayingFullSurahIndex

    private val _isFullQuranPlaying = MutableStateFlow(false)
    val isFullQuranPlaying: StateFlow<Boolean> = _isFullQuranPlaying

    private val _mp3QuranReciters = MutableStateFlow<List<com.example.data.model.FullReciter>>(emptyList())
    val mp3QuranReciters: StateFlow<List<com.example.data.model.FullReciter>> = _mp3QuranReciters

    private fun fetchUrlText(urlString: String, connectTimeoutMs: Int = 10000, readTimeoutMs: Int = 15000): String {
        val conn = (java.net.URL(urlString).openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        return try {
            val code = conn.responseCode
            if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                throw java.io.IOException("HTTP error code: $code")
            }
        } finally {
            conn.disconnect()
        }
    }

    fun fetchMp3QuranReciters() {
        if (_mp3QuranReciters.value.isNotEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val url = "https://mp3quran.net/api/v3/reciters?language=ar"
                val response = fetchUrlText(url)
                val json = org.json.JSONObject(response)
                val recitersArray = json.optJSONArray("reciters") ?: return@launch
                val list = mutableListOf<com.example.data.model.FullReciter>()
                val seenIds = HashSet<String>()
                for (i in 0 until recitersArray.length()) {
                    val obj = recitersArray.optJSONObject(i) ?: continue
                    val id = obj.optInt("id", -1)
                    if (id < 0) continue
                    val idStr = id.toString()
                    if (!seenIds.add(idStr)) continue
                    val name = obj.optString("name", "").trim()
                    if (name.isBlank()) continue
                    val moshafArray = obj.optJSONArray("moshaf") ?: continue
                    if (moshafArray.length() > 0) {
                        val moshafDetails = moshafArray.optJSONObject(0) ?: continue
                        val moshafServer = moshafDetails.optString("server", "").trim()
                        if (moshafServer.isNotBlank()) {
                            list.add(
                                com.example.data.model.FullReciter(
                                    id = idStr,
                                    nameAr = name,
                                    nameEn = name,
                                    serverUrl = moshafServer
                                )
                            )
                        }
                    }
                }
                if (list.isNotEmpty()) {
                    _mp3QuranReciters.value = list
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private val _fullQuranDuration = MutableStateFlow(0)
    val fullQuranDuration: StateFlow<Int> = _fullQuranDuration

    private val _fullQuranCurrentPosition = MutableStateFlow(0)
    val fullQuranCurrentPosition: StateFlow<Int> = _fullQuranCurrentPosition

    private fun startAudioProgressTracker() {
        audioProgressJob?.cancel()
        audioProgressJob = viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                try {
                    fullQuranMediaPlayer?.let { mp ->
                        if (mp.isPlaying) {
                            _fullQuranCurrentPosition.value = mp.currentPosition
                            val dur = mp.duration
                            if (dur > 0 && _fullQuranDuration.value != dur) {
                                _fullQuranDuration.value = dur
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Safe handling of state exceptions
                }
                kotlinx.coroutines.delay(800)
            }
        }
    }

    private fun stopAudioProgressTracker() {
        audioProgressJob?.cancel()
        audioProgressJob = null
        _fullQuranCurrentPosition.value = 0
        _fullQuranDuration.value = 0
    }

    fun seekFullSurahAudio(positionMs: Float) {
        if (!isFullQuranPrepared) return
        try {
            fullQuranMediaPlayer?.seekTo(positionMs.toInt())
            _fullQuranCurrentPosition.value = positionMs.toInt()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Prayer Times
    private val _prayerTimes = MutableStateFlow<PrayerTimes?>(null)
    val prayerTimes: StateFlow<PrayerTimes?> = _prayerTimes

    private val _nextPrayerName = MutableStateFlow("")
    val nextPrayerName: StateFlow<String> = _nextPrayerName

    private val _nextPrayerTimeRemaining = MutableStateFlow("")
    val nextPrayerTimeRemaining: StateFlow<String> = _nextPrayerTimeRemaining

    private val _nextPrayerRawTime = MutableStateFlow<Date?>(null)
    val nextPrayerRawTime: StateFlow<Date?> = _nextPrayerRawTime

    // Athkar Flows
    val morningAthkar = dao.getThikrByCategoryFlow("morning")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val eveningAthkar = dao.getThikrByCategoryFlow("evening")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val afterPrayerAthkar = dao.getThikrByCategoryFlow("after_prayer")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customSibhaAthkar = dao.getThikrByCategoryFlow("custom_sibha")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Quran Trackers
    private val _quranLastReadSurah = MutableStateFlow("سُورَةُ الْفَاتِحَةِ")
    val quranLastReadSurah: StateFlow<String> = _quranLastReadSurah

    private val _quranLastReadPage = MutableStateFlow("1")
    val quranLastReadPage: StateFlow<String> = _quranLastReadPage

    private val _quranFontName = MutableStateFlow("Amiri Quran")
    val quranFontName: StateFlow<String> = _quranFontName

    // Entire Quran Reader States
    private val _currentQuranVerses = MutableStateFlow<List<QuranVerse>>(emptyList())
    val currentQuranVerses: StateFlow<List<QuranVerse>> = _currentQuranVerses

    private val _isQuranLoading = MutableStateFlow(false)
    val isQuranLoading: StateFlow<Boolean> = _isQuranLoading

    private val _quranError = MutableStateFlow<String?>(null)
    val quranError: StateFlow<String?> = _quranError

    // Reciter States
    private val _selectedReciterId = MutableStateFlow("ar.alafasy")
    val selectedReciterId: StateFlow<String> = _selectedReciterId

    // Audio Playback States
    private val _quranAudioPlayingIndex = MutableStateFlow<Int>(-1)
    val quranAudioPlayingIndex: StateFlow<Int> = _quranAudioPlayingIndex

    private val _isQuranAudioPlaying = MutableStateFlow(false)
    val isQuranAudioPlaying: StateFlow<Boolean> = _isQuranAudioPlaying

    private val quranCache = java.util.concurrent.ConcurrentHashMap<String, List<QuranVerse>>()
    private var fetchSurahJob: kotlinx.coroutines.Job? = null

    // Mushaf Page-by-Page (604 pages) Reader & Audio States
    private val _currentQuranPageData = MutableStateFlow<com.example.data.model.QuranPageData?>(null)
    val currentQuranPageData: StateFlow<com.example.data.model.QuranPageData?> = _currentQuranPageData

    private val _currentMushafPageNumber = MutableStateFlow(1)
    val currentMushafPageNumber: StateFlow<Int> = _currentMushafPageNumber

    private val _lastReadMushafPage = MutableStateFlow(1)
    val lastReadMushafPage: StateFlow<Int> = _lastReadMushafPage

    private val _isQuranPageLoading = MutableStateFlow(false)
    val isQuranPageLoading: StateFlow<Boolean> = _isQuranPageLoading

    private val _quranPageError = MutableStateFlow<String?>(null)
    val quranPageError: StateFlow<String?> = _quranPageError

    private val _pageAudioPlayingIndex = MutableStateFlow(-1)
    val pageAudioPlayingIndex: StateFlow<Int> = _pageAudioPlayingIndex

    private val _activeAudioPageNumber = MutableStateFlow(-1)
    val activeAudioPageNumber: StateFlow<Int> = _activeAudioPageNumber

    private val _isPageAudioPlaying = MutableStateFlow(false)
    val isPageAudioPlaying: StateFlow<Boolean> = _isPageAudioPlaying

    private val _autoAdvanceQuranPage = MutableStateFlow(true)
    val autoAdvanceQuranPage: StateFlow<Boolean> = _autoAdvanceQuranPage

    private val quranPageCacheLock = Any()
    private val quranPageCache = object : LinkedHashMap<String, com.example.data.model.QuranPageData>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, com.example.data.model.QuranPageData>?): Boolean {
            return size > com.example.data.model.QuranPageHelper.MAX_CACHED_PAGES
        }
    }
    private var fetchPageJob: kotlinx.coroutines.Job? = null
    private var quranPageMediaPlayer: android.media.MediaPlayer? = null
    @Volatile
    private var isQuranPageAudioPrepared: Boolean = false
    @Volatile
    private var pageAudioSessionToken: Long = 0L

    private fun getCachedQuranPage(key: String): com.example.data.model.QuranPageData? =
        synchronized(quranPageCacheLock) { quranPageCache[key] }

    private fun putCachedQuranPage(key: String, data: com.example.data.model.QuranPageData) {
        synchronized(quranPageCacheLock) { quranPageCache[key] = data }
    }

    // Compass Qibla
    private val _qiblaBearing = MutableStateFlow(0.0)
    val qiblaBearing: StateFlow<Double> = _qiblaBearing

    // Static Surahs list
    val shortSurahs = listOf(
        QuranSurah(
            name = "سُورَةُ الْفَاتِحَةِ",
            description = "مَكِّيَّةٌ - آياتها 7",
            verses = listOf(
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ",
                "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
                "الرَّحْمَنِ الرَّحِيمِ",
                "مَالِكِ يَوْمِ الدِّينِ",
                "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
                "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",
                "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ"
            )
        ),
        QuranSurah(
            name = "آيَةُ الْكُرْسِيِّ (الْبَقَرَةُ - 255)",
            description = "آيَةٌ عَظِيمَةٌ تَحْفَظُ مِن كُلِّ سُوءٍ",
            verses = listOf(
                "اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَلَا يَئُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ"
            )
        ),
        QuranSurah(
            name = "سُورَةُ الْإِخْلَاصِ",
            description = "مَكِّيَّةٌ - آياتها 4 - تَعْدِلُ ثُلُثَ الْقُرْآنِ",
            verses = listOf(
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ",
                "قُلْ هُوَ اللَّهُ أَحَدٌ",
                "اللَّهُ الصَّمَدُ",
                "لَمْ يَلِدْ وَلَمْ يُولَدْ",
                "وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ"
            )
        ),
        QuranSurah(
            name = "سُورَةُ الْفَلَقِ",
            description = "مَكِّيَّةٌ - آياتها 5 - لِلرُّقْيةِ وَالْحِفْظِ",
            verses = listOf(
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ",
                "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ",
                "مِن شَرِّ مَا خَلَقَ",
                "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ",
                "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ",
                "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ"
            )
        ),
        QuranSurah(
            name = "سُورَةُ النَّاسِ",
            description = "مَكِّيَّةٌ - آياتها 6 - لِلرُّقْيةِ وَالْحِفْظِ",
            verses = listOf(
                "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ",
                "قُلْ أَعُوذُ بِرَبِّ النَّاسِ",
                "مَلِكِ النَّاسِ",
                "إِلَهِ النَّاسِ",
                "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ",
                "الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ",
                "مِنَ الْجِنَّةِ وَالنَّاسِ"
            )
        )
    )


    init {
        refreshDownloadedSurahs()

        viewModelScope.launch {
            // Check if population is needed
            dao.getAllThikrFlow().first().let { currentList ->
                if (currentList.isEmpty()) {
                    dao.insertThikrs(PrepopulationData.getInitialThikrs())
                }
            }

            // Seed Quran if first time or legacy format
            try {
                val cached = dao.getCachedVersesForSurah(1)
                val containsLegacyTags = cached.any { it.text.contains("[/h]") || it.text.contains("[/m]") }
                if (cached.isEmpty() || containsLegacyTags) {
                    dao.deleteCachedVersesForSurah(1)
                    dao.deleteCachedVersesForSurah(112)
                    dao.deleteCachedVersesForSurah(113)
                    dao.deleteCachedVersesForSurah(114)
                    dao.insertCachedQuranVerses(PrepopulationData.getInitialQuranVerses())
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Load stored preferences
            loadSettingsAndCalculate()

            // Initialize countdown ticker
            startCountdownTicker()

            // Start persistent notification/tracker service on startup if enabled
            if (_isPersistentNotificationEnabled.value) {
                updatePersistentNotificationIfNeeded()
            }

            // Start continuous location tracker (if permitted & enabled)
            launch {
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    if (hasLocationPermission()) {
                        startContinuousLocationUpdates()
                    }
                }
            }
        }
        registerNotificationReceiver()
        checkBatteryOptimizationStatus()
        checkExactAlarmPermissionStatus()
    }

    private suspend fun loadSettingsAndCalculate() {
        val lat = dao.getPreference("pref_lat")?.value?.toDoubleOrNull() ?: 30.0444
        val lng = dao.getPreference("pref_lng")?.value?.toDoubleOrNull() ?: 31.2357
        val locName = dao.getPreference("pref_location_name")?.value ?: "القاهرة، مصر (الافتراضي)"
        val methodStr = dao.getPreference("pref_calculation_method")?.value ?: CalculationMethod.EGYPT.name
        val madhabStr = dao.getPreference("pref_madhab")?.value ?: Madhab.SHAFI.name
        val preMin = dao.getPreference("pref_pre_minutes")?.value?.toIntOrNull() ?: 15
        val prayerAct = dao.getPreference("pref_prayer_enabled")?.value?.toBoolean() ?: true
        val preAct = dao.getPreference("pref_pre_enabled")?.value?.toBoolean() ?: true
        val autoLocPref = dao.getPreference("pref_auto_location")?.value?.toBoolean() ?: true

        val quranSurah = dao.getPreference("pref_quran_surah")?.value ?: "سُورَةُ الْفَاتِحَةِ"
        val quranPage = dao.getPreference("pref_quran_page")?.value ?: "1"
        val quranFontPref = dao.getPreference("pref_quran_font")?.value ?: "Amiri Quran"

        val darkModePref = dao.getPreference("pref_dark_mode")?.value?.toBoolean() ?: true
        val themeStylePref = AppThemeStyle.fromKey(dao.getPreference("pref_theme_style")?.value)
        val liquidGlassColorPref = LiquidGlassPalette.fromKey(dao.getPreference("pref_liquid_glass_color")?.value)
        val langPref = dao.getPreference("pref_language")?.value ?: "ar"
        var adhanSoundPref = dao.getPreference("pref_adhan_sound")?.value ?: "adhan_makkah"
        if (adhanSoundPref == "full_adhan") adhanSoundPref = "adhan_makkah"
        if (adhanSoundPref == "adhan_mishary") adhanSoundPref = "adhan_egypt"
        val persistNotifPref = dao.getPreference("pref_persistent_notification")?.value?.toBoolean() ?: true
        val dstPref = dao.getPreference("pref_dst")?.value?.toBoolean() ?: false
        val customAdhanPref = dao.getPreference("pref_custom_adhan_uri")?.value
        val flipSilPref = dao.getPreference("pref_flip_to_silence")?.value?.toBoolean() ?: true
        val widgetTransparencyPref = dao.getPreference("pref_widget_transparency")?.value?.toIntOrNull() ?: 40
        val thresholdPref = dao.getPreference("pref_countdown_threshold")?.value?.toIntOrNull() ?: 10
        val dynamicBgPref = dao.getPreference("pref_dynamic_background_enabled")?.value?.toBoolean() ?: true
        val liteModeSaved = dao.getPreference(com.example.util.DevicePerformanceHelper.PREF_LITE_MODE_KEY)?.value?.toBooleanStrictOrNull()
        val liteModePref = liteModeSaved ?: com.example.util.DevicePerformanceHelper.isLowEndDevice(context)
        val lastMushafPagePref = com.example.data.model.QuranPageHelper.clampPage(
            dao.getPreference(com.example.data.model.QuranPageHelper.PREF_LAST_MUSHAF_PAGE)?.value?.toIntOrNull() ?: 1
        )
        val autoAdvancePagePref = dao.getPreference(com.example.data.model.QuranPageHelper.PREF_AUTO_ADVANCE_PAGE)?.value?.toBoolean() ?: true
        val vibEnabledPref = dao.getPreference(com.example.util.AdhanVibrationHelper.PREF_ENABLED_KEY)?.value?.toBoolean() ?: true
        val vibPref = dao.getPreference("pref_vibration_pattern")?.value ?: com.example.util.AdhanVibrationHelper.PATTERN_GENTLE
        
        val iqamaPref = dao.getPreference("pref_iqama_enabled")?.value?.toBoolean() ?: false
        val autoSilentPref = dao.getPreference("pref_auto_silent_mode")?.value ?: "off"

        _latitude.value = lat
        _longitude.value = lng
        _locationName.value = locName
        _calculationMethod.value = try { CalculationMethod.valueOf(methodStr) } catch (e: Exception) { CalculationMethod.EGYPT }
        _madhab.value = try { Madhab.valueOf(madhabStr) } catch (e: Exception) { Madhab.SHAFI }
        _preMinutes.value = preMin
        _isPrayerEnabled.value = prayerAct
        _isPreEnabled.value = preAct
        _isIqamaEnabled.value = iqamaPref
        _autoSilentMode.value = autoSilentPref
        _isAutoLocationEnabled.value = autoLocPref
        _quranLastReadSurah.value = quranSurah
        _quranLastReadPage.value = quranPage
        _quranFontName.value = "Amiri Quran"

        _isDarkMode.value = true
        _themeStyle.value = themeStylePref
        _liquidGlassPalette.value = liquidGlassColorPref
        _appLanguage.value = langPref
        _adhanSoundType.value = adhanSoundPref
        _isPersistentNotificationEnabled.value = persistNotifPref
        _isDstEnabled.value = dstPref
        _customAdhanUri.value = customAdhanPref
        _isFlipToSilenceEnabled.value = flipSilPref
        _widgetTransparency.value = widgetTransparencyPref
        _countdownThreshold.value = thresholdPref
        _isDynamicBackgroundEnabled.value = dynamicBgPref
        _isLiteModeEnabled.value = liteModePref
        _lastReadMushafPage.value = lastMushafPagePref
        _currentMushafPageNumber.value = lastMushafPagePref
        _autoAdvanceQuranPage.value = autoAdvancePagePref
        _isAdhanVibrationEnabled.value = vibEnabledPref
        _vibrationPattern.value = vibPref

        // Calculate
        calculatePrayerTimes()
        calculateQiblaBearing()
    }

    fun updateGeographicalLocation(lat: Double, lng: Double, locationName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_lat", lat.toString()))
            dao.insertPreference(AppPreference("pref_lng", lng.toString()))
            dao.insertPreference(AppPreference("pref_location_name", locationName))

            _latitude.value = lat
            _longitude.value = lng
            _locationName.value = locationName

            calculatePrayerTimes()
            calculateQiblaBearing()
        }
    }

    fun updateCalculationSettings(method: CalculationMethod, madhab: Madhab) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_calculation_method", method.name))
            dao.insertPreference(AppPreference("pref_madhab", madhab.name))

            _calculationMethod.value = method
            _madhab.value = madhab

            calculatePrayerTimes()
        }
    }

    fun updateNotificationPreferences(preMin: Int, isPrayerEnabled: Boolean, isPreEnabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_pre_minutes", preMin.toString()))
            dao.insertPreference(AppPreference("pref_prayer_enabled", isPrayerEnabled.toString()))
            dao.insertPreference(AppPreference("pref_pre_enabled", isPreEnabled.toString()))

            _preMinutes.value = preMin
            _isPrayerEnabled.value = isPrayerEnabled
            _isPreEnabled.value = isPreEnabled

            // Re-schedule based on updated settings
            _prayerTimes.value?.let { times ->
                PrayerAlarmScheduler.scheduleAlarmsForToday(
                    context,
                    times,
                    preMin,
                    isPrayerEnabled,
                    isPreEnabled,
                    _isIqamaEnabled.value
                )
            }
        }
    }

    fun updateQuranBookmark(surahName: String, pageStr: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_quran_surah", surahName))
            dao.insertPreference(AppPreference("pref_quran_page", pageStr))

            _quranLastReadSurah.value = surahName
            _quranLastReadPage.value = pageStr
        }
    }

    fun updateQuranFontName(fontName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_quran_font", "Amiri Quran"))
            _quranFontName.value = "Amiri Quran"
        }
    }

    private fun calculateQiblaBearing() {
        _qiblaBearing.value = QiblaCalculator.calculateBearing(_latitude.value, _longitude.value)
    }

    private fun calculatePrayerTimes() {
        val calendar = Calendar.getInstance()
        var times = PrayerTimeCalculator.calculateTimes(
            Coordinates(_latitude.value, _longitude.value),
            calendar,
            _calculationMethod.value,
            _madhab.value
        )
        
        // Add 1-hour shift if Summer Time (DST) is activated
        if (_isDstEnabled.value) {
            val hourMs = 3600000L
            times = PrayerTimes(
                fajr = Date(times.fajr.time + hourMs),
                sunrise = Date(times.sunrise.time + hourMs),
                dhuhr = Date(times.dhuhr.time + hourMs),
                asr = Date(times.asr.time + hourMs),
                maghrib = Date(times.maghrib.time + hourMs),
                isha = Date(times.isha.time + hourMs)
            )
        }
        
        _prayerTimes.value = times

        // Setup notification alarms instantly for today!
        PrayerAlarmScheduler.scheduleAlarmsForToday(
            context,
            times,
            _preMinutes.value,
            _isPrayerEnabled.value,
            _isPreEnabled.value,
            _isIqamaEnabled.value
        )

        updateNextPrayerInfo()
    }

    private fun updateNextPrayerInfo() {
        val times = _prayerTimes.value ?: return
        val now = Date()

        val pairs = listOf(
            "الفجر" to times.fajr,
            "الظهر" to times.dhuhr,
            "العصر" to times.asr,
            "المغرب" to times.maghrib,
            "العشاء" to times.isha
        )

        var found = false
        for (pair in pairs) {
            if (pair.second.after(now)) {
                _nextPrayerName.value = pair.first
                _nextPrayerRawTime.value = pair.second
                found = true
                break
            }
        }

        // If all prayers today passed, next prayer is Fajr tomorrow!
        if (!found) {
            _nextPrayerName.value = "الفجر (غداً)"
            val tomorrow = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
            }
            var tomorrowTimes = PrayerTimeCalculator.calculateTimes(
                Coordinates(_latitude.value, _longitude.value),
                tomorrow,
                _calculationMethod.value,
                _madhab.value
            )
            if (_isDstEnabled.value) {
                val hourMs = 3600000L
                tomorrowTimes = PrayerTimes(
                    fajr = Date(tomorrowTimes.fajr.time + hourMs),
                    sunrise = Date(tomorrowTimes.sunrise.time + hourMs),
                    dhuhr = Date(tomorrowTimes.dhuhr.time + hourMs),
                    asr = Date(tomorrowTimes.asr.time + hourMs),
                    maghrib = Date(tomorrowTimes.maghrib.time + hourMs),
                    isha = Date(tomorrowTimes.isha.time + hourMs)
                )
            }
            _nextPrayerRawTime.value = tomorrowTimes.fajr
        }
    }

    private fun startCountdownTicker() {
        viewModelScope.launch {
            while (true) {
                val nextTime = _nextPrayerRawTime.value
                if (nextTime != null) {
                    val diff = nextTime.time - System.currentTimeMillis()
                    if (diff > 0) {
                        val hours = (diff / (1000 * 60 * 60)) % 24
                        val minutes = (diff / (1000 * 60)) % 60
                        val seconds = (diff / 1000) % 60
                        _nextPrayerTimeRemaining.value = String.format("%02d:%02d:%02d", hours, minutes, seconds)
                        
                        // If persistent notification is disabled, update widget countdown from the app itself
                        if (!_isPersistentNotificationEnabled.value) {
                            com.example.receiver.PrayerWidgetProvider.triggerWidgetUpdate(context)
                        }
                    } else {
                        // Current prayer time reached, update times!
                        calculatePrayerTimes()
                    }
                }
                delay(1000)
            }
        }
    }

    // Athkar Counter actions
    fun incrementThikrCount(item: ThikrItem, vibrator: Vibrator?) {
        viewModelScope.launch(Dispatchers.IO) {
            if (item.currentCount < item.countTarget) {
                val updatedCount = item.currentCount + 1
                val isCompleted = updatedCount >= item.countTarget
                
                // Do soft haptic vibration if provided
                if (vibrator != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val effect = if (isCompleted) {
                            VibrationEffect.createWaveform(longArrayOf(0, 150, 50, 150), -1)
                        } else {
                            VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE)
                        }
                        vibrator.vibrate(effect)
                    } else {
                        @Suppress("DEPRECATION")
                        if (isCompleted) vibrator.vibrate(200) else vibrator.vibrate(50)
                    }
                }

                dao.updateThikr(item.copy(currentCount = updatedCount, isCompleted = isCompleted))
            }
        }
    }

    fun resetAthkarCategory(category: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.resetThikrCounts(category)
        }
    }

    fun addCustomThikr(text: String, target: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertThikr(
                ThikrItem(
                    text = text,
                    countTarget = target,
                    category = "custom_sibha"
                )
            )
        }
    }

    fun deleteThikr(item: ThikrItem) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteThikr(item)
        }
    }

    // --- NEW EXPERT CAPABILITIES ---

    fun toggleThemeMode(dark: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_dark_mode", "true"))
            _isDarkMode.value = true
        }
    }

    fun updateThemeStyle(style: AppThemeStyle) {
        _themeStyle.value = style
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_theme_style", style.key))
            com.example.receiver.PrayerWidgetProvider.triggerWidgetUpdate(context)
        }
    }

    fun updateLiquidGlassPalette(palette: LiquidGlassPalette) {
        _liquidGlassPalette.value = palette
        _themeStyle.value = AppThemeStyle.LIQUID_GLASS
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_liquid_glass_color", palette.key))
            dao.insertPreference(AppPreference("pref_theme_style", AppThemeStyle.LIQUID_GLASS.key))
            com.example.receiver.PrayerWidgetProvider.triggerWidgetUpdate(context)
        }
    }

    fun applyThemeAppIcon() {
        val targetAlias = if (_themeStyle.value == AppThemeStyle.CLASSIC) {
            "com.example.MainActivityAliasClassic"
        } else {
            when (_liquidGlassPalette.value) {
                LiquidGlassPalette.OBSIDIAN_VIOLET -> "com.example.MainActivityAliasViolet"
                LiquidGlassPalette.MOLTEN_EMBER -> "com.example.MainActivityAliasEmber"
                LiquidGlassPalette.CYBER_CYAN -> "com.example.MainActivityAliasCyan"
                LiquidGlassPalette.PRISM_AURORA -> "com.example.MainActivityAliasAurora"
                LiquidGlassPalette.ARCTIC_SLATE -> "com.example.MainActivityAliasSlate"
            }
        }

        val allAliases = listOf(
            "com.example.MainActivityAliasViolet",
            "com.example.MainActivityAliasClassic",
            "com.example.MainActivityAliasEmber",
            "com.example.MainActivityAliasCyan",
            "com.example.MainActivityAliasAurora",
            "com.example.MainActivityAliasSlate"
        )

        try {
            val pm = context.packageManager
            val pkg = context.packageName
            // Enable target alias first so launcher always sees at least one active icon
            pm.setComponentEnabledSetting(
                android.content.ComponentName(pkg, targetAlias),
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                android.content.pm.PackageManager.DONT_KILL_APP
            )
            for (alias in allAliases) {
                if (alias != targetAlias) {
                    pm.setComponentEnabledSetting(
                        android.content.ComponentName(pkg, alias),
                        android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        android.content.pm.PackageManager.DONT_KILL_APP
                    )
                }
            }
            val msg = if (_appLanguage.value == "en") {
                "App icon updated to match theme!"
            } else {
                "تم تحديث أيقونة التطبيق بنفس الثيم!"
            }
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun updateLanguage(lang: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_language", lang))
            _appLanguage.value = lang
            // Instant update of the persistent tracker tray
            updatePersistentNotificationIfNeeded()
        }
    }

    fun updateAdhanSound(sound: String) {
        stopTestAdhanSound()
        _adhanSoundType.value = sound
        if (sound != "custom") {
            _customAdhanUri.value = null
        }
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_adhan_sound", sound))
            if (sound != "custom") {
                // If standard choice, reset custom storage URI
                dao.insertPreference(AppPreference("pref_custom_adhan_uri", ""))
            }
        }
    }

    fun toggleDst(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_dst", enabled.toString()))
            _isDstEnabled.value = enabled
            calculatePrayerTimes()
            com.example.receiver.PrayerWidgetProvider.triggerWidgetUpdate(context)
        }
    }

    fun updateCustomAdhanUri(uriStr: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            if (uriStr != null) {
                dao.insertPreference(AppPreference("pref_custom_adhan_uri", uriStr))
                dao.insertPreference(AppPreference("pref_adhan_sound", "custom"))
                _adhanSoundType.value = "custom"
                _customAdhanUri.value = uriStr
            } else {
                dao.insertPreference(AppPreference("pref_custom_adhan_uri", ""))
                dao.insertPreference(AppPreference("pref_adhan_sound", "adhan_makkah"))
                _adhanSoundType.value = "adhan_makkah"
                _customAdhanUri.value = null
            }
            calculatePrayerTimes()
        }
    }

    fun togglePersistentNotification(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_persistent_notification", enabled.toString()))
            _isPersistentNotificationEnabled.value = enabled
            if (enabled) {
                updatePersistentNotificationIfNeeded()
            } else {
                cancelPersistentNotification()
            }
        }
    }

    // Dynamic Translation Helper
    fun trans(ar: String, en: String): String {
        return if (_appLanguage.value == "en") en else ar
    }

    // Localize Arabic prayer names to English if requested
    fun localizePrayerName(arabicName: String): String {
        return if (_appLanguage.value == "en") {
            when {
                arabicName.contains("الفجر") -> "Fajr"
                arabicName.contains("الظهر") -> "Dhuhr"
                arabicName.contains("العصر") -> "Asr"
                arabicName.contains("المغرب") -> "Maghrib"
                arabicName.contains("العشاء") -> "Isha"
                arabicName.contains("الشروق") -> "Shuruq"
                else -> arabicName
            }
        } else {
            arabicName
        }
    }

    // Computed Real Hijri Date based on Android JDK 8 Chrono API
    fun getHijriDateString(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val hijrahDate = java.time.chrono.HijrahDate.now()
                val formatter = java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag(_appLanguage.value))
                val dateStr = hijrahDate.format(formatter)
                if (_appLanguage.value == "en") {
                    "$dateStr AH"
                } else {
                    // Convert digits to Arabic if Arabic language
                    val withArabicDigits = dateStr
                        .replace("0", "٠")
                        .replace("1", "١")
                        .replace("2", "٢")
                        .replace("3", "٣")
                        .replace("4", "٤")
                        .replace("5", "٥")
                        .replace("6", "٦")
                        .replace("7", "٧")
                        .replace("8", "٨")
                        .replace("9", "٩")
                    "$withArabicDigits هـ"
                }
            } catch (e: Exception) {
                if (_appLanguage.value == "en") "17 Muharram 1447" else "١٧ محرم ١٤٤٧ هـ"
            }
        } else {
            if (_appLanguage.value == "en") "17 Muharram 1447" else "١٧ محرم ١٤٤٧ هـ"
        }
    }

    // Ongoing notification tray updater
    fun updatePersistentNotificationIfNeeded() {
        if (!_isPersistentNotificationEnabled.value) return
        val nextName = _nextPrayerName.value
        val countdown = _nextPrayerTimeRemaining.value
        if (nextName.isEmpty() || countdown.isEmpty()) return

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val channelId = "persistent_salah_tracker_channel"
        val channelName = trans("مواقيت الصلاة - شريط دائم", "Prayer Times - Live Tracker")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                channelName,
                android.app.NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = trans("عرض موعد الصلاة القادمة والوقت المتبقي بشكل دائم", "Show upcoming prayer times and countdown permanently")
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val rawLoc = _locationName.value
        val localizedLoc = when {
            rawLoc.contains("القاهرة، مصر (الافتراضي)") -> trans("القاهرة، مصر (الافتراضي)", "Cairo, Egypt (Default)")
            rawLoc.contains("القاهرة، مصر") -> trans("القاهرة، مصر", "Cairo, Egypt")
            rawLoc.contains("مكة المكرمة، السعودية") -> trans("مكة المكرمة، السعودية", "Mecca, Saudi Arabia")
            rawLoc.contains("الرياض، السعودية") -> trans("الرياض، السعودية", "Riyadh, Saudi Arabia")
            rawLoc.contains("شمال سيناء، مصر") -> trans("شمال سيناء، مصر", "North Sinai, Egypt")
            rawLoc.contains("الإسكندرية، مصر") -> trans("الإسكندرية، مصر", "Alexandria, Egypt")
            rawLoc.contains("المنصورة، مصر") -> trans("المنصورة، مصر", "Mansoura, Egypt")
            rawLoc.contains("دبي، الإمارات") -> trans("دبي، الإمارات", "Dubai, UAE")
            rawLoc.contains("القدس الشريف، فلسطين") -> trans("القدس الشريف، فلسطين", "Al-Quds, Palestine")
            rawLoc.contains("المدينة المنورة، السعودية") -> trans("المدينة المنورة، السعودية", "Medina, Saudi Arabia")
            rawLoc.contains("موقعك الحالي (تلقائي)") -> trans("موقعك الحالي (تلقائي)", "My Location (GPS)")
            else -> rawLoc
        }

        val localizedName = localizePrayerName(nextName)
        val title = trans("الصلاة القادمة: $localizedName", "Upcoming: $localizedName")
        
        // Calculate remaining difference in milliseconds to detect if prayer is close
        val nextTime = _nextPrayerRawTime.value
        val diffMs = if (nextTime != null) nextTime.time - System.currentTimeMillis() else 0L
        val thresholdMs = _countdownThreshold.value * 60 * 1000L
        val isCloseToAdhan = diffMs in 1..thresholdMs

        val negCountdown = "-$countdown"
        val diffTextRaw = if (_appLanguage.value == "en") {
            "Remaining: $negCountdown\n$localizedLoc"
        } else {
            "الوقت المتبقي: $negCountdown\n$localizedLoc"
        }
        val diffText: CharSequence = run {
            val spannable = android.text.SpannableString(diffTextRaw)
            val indexStart = diffTextRaw.indexOf(negCountdown)
            if (indexStart != -1) {
                val colorHex = if (isCloseToAdhan) "#EF4444" else "#38BDF8"
                spannable.setSpan(
                    android.text.style.ForegroundColorSpan(android.graphics.Color.parseColor(colorHex)),
                    indexStart,
                    indexStart + negCountdown.length,
                    android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            spannable
        }

        val notificationIntent = android.content.Intent(context, com.example.MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            context,
            999,
            notificationIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val actionIntent = android.content.Intent("com.example.ACTION_UPDATE_LOCATION_GPS").apply {
            setPackage(context.packageName)
        }
        val actionPendingIntent = android.app.PendingIntent.getBroadcast(
            context,
            1005,
            actionIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val actionLabel = trans("تحديث الموقع 📍", "Sync Location 📍")

        val notification = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setSmallIcon(com.example.R.drawable.ic_mosque)
            .setContentTitle(title)
            .setContentText(diffText)
            .setStyle(androidx.core.app.NotificationCompat.BigTextStyle().bigText(diffText))
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_menu_mylocation, actionLabel, actionPendingIntent)
            .build()

        val serviceIntent = android.content.Intent(context, com.example.service.PrayerPersistentService::class.java).apply {
            action = "com.example.ACTION_UPDATE_NOTIF"
            putExtra("EXTRA_NOTIF", notification)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback to updating only the notification bar normally if service start is restricted
            try {
                notificationManager.notify(999, notification)
            } catch (_: SecurityException) {}
        }
    }

    fun cancelPersistentNotification() {
        try {
            context.stopService(android.content.Intent(context, com.example.service.PrayerPersistentService::class.java))
        } catch (e: Exception) {
            e.printStackTrace()
        }
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.cancel(999)
    }

    // Playing Test Adhan Sound
    private var testMediaPlayer: android.media.MediaPlayer? = null
    private var testAudioFocusRequest: Any? = null
    private val testLegacyFocusListener = android.media.AudioManager.OnAudioFocusChangeListener { }

    fun playTestAdhanSound() {
        try {
            stopTestAdhanSound()
            val soundType = _adhanSoundType.value
            val resId = when (soundType) {
                "adhan_makkah", "full_adhan" -> com.example.R.raw.adhan_makkah
                "adhan_madinah" -> com.example.R.raw.adhan_madinah
                "adhan_egypt" -> com.example.R.raw.adhan_egypt
                "adhan_islam_sobhy" -> com.example.R.raw.adhan_islam_sobhy
                else -> null
            }
            
            val uri = if (resId == null) {
                when (soundType) {
                    "beep" -> android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
                    "custom" -> {
                        val customStr = _customAdhanUri.value
                        if (!customStr.isNullOrEmpty()) {
                            android.net.Uri.parse(customStr)
                        } else {
                            android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
                        }
                    }
                    else -> null
                }
            } else null

            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            val audioAttributes = android.media.AudioAttributes.Builder()
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .build()

            // Request Audio Focus
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    val focusRequest = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                        .setAudioAttributes(audioAttributes)
                        .setOnAudioFocusChangeListener { }
                        .build()
                    testAudioFocusRequest = focusRequest
                    audioManager.requestAudioFocus(focusRequest)
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.requestAudioFocus(
                        testLegacyFocusListener,
                        android.media.AudioManager.STREAM_MUSIC,
                        android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("SajdahViewModel", "Failed to request audio focus", e)
            }

            testMediaPlayer = try {
                var mp = if (resId != null) {
                    android.media.MediaPlayer.create(context, resId, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
                } else if (uri != null) {
                    android.media.MediaPlayer.create(context, uri, null, audioAttributes, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
                } else null
                
                if (mp == null && resId != null) {
                    android.util.Log.w("SajdahViewModel", "MediaPlayer.create with audio attributes failed, trying basic create")
                    mp = android.media.MediaPlayer.create(context, resId)
                }
                mp?.setVolume(1.0f, 1.0f)
                mp
            } catch (e: Exception) {
                android.util.Log.e("SajdahViewModel", "MediaPlayer.create failed, trying fallback", e)
                try {
                    if (resId != null) {
                        val fallbackMp = android.media.MediaPlayer.create(context, resId)
                        fallbackMp?.setVolume(1.0f, 1.0f)
                        fallbackMp
                    } else null
                } catch (e2: Exception) {
                    android.util.Log.e("SajdahViewModel", "Fallback create failed", e2)
                    null
                }
            }

            testMediaPlayer?.apply {
                setOnErrorListener { _, _, _ ->
                    android.util.Log.e("SajdahViewModel", "MediaPlayer error occurred")
                    _isTestAdhanPlaying.value = false
                    true
                }
                setOnCompletionListener {
                    _isTestAdhanPlaying.value = false
                    stopTestAdhanSound()
                }
                start()
                _isTestAdhanPlaying.value = true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            _isTestAdhanPlaying.value = false
        }
    }

    fun stopTestAdhanSound() {
        _isTestAdhanPlaying.value = false
        val mp = testMediaPlayer
        testMediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {}
            try {
                mp.release()
            } catch (_: Exception) {}
        }
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = testAudioFocusRequest as? android.media.AudioFocusRequest
                if (req != null) {
                    audioManager?.abandonAudioFocusRequest(req)
                    testAudioFocusRequest = null
                }
            } else {
                @Suppress("DEPRECATION")
                audioManager?.abandonAudioFocus(testLegacyFocusListener)
            }
        } catch (e: Exception) {}
    }

    // Entire Quran Audio & Network Recitation Methods
    fun selectReciter(reciterId: String) {
        if (_selectedReciterId.value != reciterId) {
            _selectedReciterId.value = reciterId
            stopQuranAudio()
            stopQuranPageAudio()
        }
    }

    private fun stripTajweedTags(rawText: String): String {
        var text = rawText
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("\u00a0", " ")
            .replace("\r", "")
            .replace("\n", " ")

        // 1. Strip [tag]content[/tag] style
        val htmlTagRegex = Regex("\\[([a-zA-Z0-9:]+)\\]([^\\[\\]]*)\\[/[a-zA-Z0-9:]+\\]")
        text = text.replace(htmlTagRegex) { it.groupValues[2] }

        // 2. Strip [tag[content] style
        val tajweedRegex = Regex("\\[[a-zA-Z0-9:]+\\[([^\\]]+)\\]")
        text = text.replace(tajweedRegex) { it.groupValues[1] }

        // 3. Clean up any remaining brackets
        text = text.replace("[", "").replace("]", "")
        return text.trim()
    }

    fun fetchSurahDetails(surahNumber: Int) {
        val reciter = _selectedReciterId.value
        val cacheKey = "$surahNumber-$reciter"
        
        fetchSurahJob?.cancel()
        val inMemory = quranCache[cacheKey]
        if (inMemory != null && (inMemory.isEmpty() || inMemory.any { it.page > 0 })) {
            _currentQuranVerses.value = inMemory
            _quranError.value = null
            _isQuranLoading.value = false
            return
        }
        
        _currentQuranVerses.value = emptyList()
        _isQuranLoading.value = true
        _quranError.value = null
        
        fetchSurahJob = viewModelScope.launch(Dispatchers.IO) {
            // 1. Try to load from local Room database cache first for immediate offline display
            var hasOfflineCached = false
            try {
                val cached = dao.getCachedVersesForSurah(surahNumber)
                if (cached.isNotEmpty()) {
                    hasOfflineCached = true
                    val mapped = cached.map { QuranVerse(it.verseNumber, it.text, it.translation, it.audioUrl, it.juz) }
                    _currentQuranVerses.value = mapped
                    _isQuranLoading.value = false
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            try {
                val urlString = "https://api.alquran.cloud/v1/surah/$surahNumber/editions/quran-tajweed,en.sahih,$reciter"
                val responseText = fetchUrlText(urlString)
                val json = JSONObject(responseText)
                
                if (json.optInt("code", -1) == 200) {
                    val dataArray = json.getJSONArray("data")
                    
                    var uthmaniEdition: org.json.JSONObject? = null
                    var englishEdition: org.json.JSONObject? = null
                    var audioEdition: org.json.JSONObject? = null

                    for (i in 0 until dataArray.length()) {
                        val edition = dataArray.getJSONObject(i)
                        val identifier = edition.getJSONObject("edition").getString("identifier")
                        when {
                            identifier == "quran-tajweed" -> uthmaniEdition = edition
                            identifier == "en.sahih" -> englishEdition = edition
                            identifier == reciter -> audioEdition = edition
                        }
                    }

                    if (uthmaniEdition == null || englishEdition == null || audioEdition == null) {
                        if (!hasOfflineCached) {
                            _quranError.value = trans(
                                "فشل في تحميل السورة: بيانات القارئ غير مكتملة.",
                                "Failed to load Surah: incomplete reciter data."
                            )
                        }
                        return@launch
                    }

                    val uthmaniAyahs = uthmaniEdition.getJSONArray("ayahs")
                    val englishAyahs = englishEdition.getJSONArray("ayahs")
                    val audioAyahs = audioEdition.getJSONArray("ayahs")
                    
                    val parsedVerses = mutableListOf<QuranVerse>()
                    val length = minOf(uthmaniAyahs.length(), englishAyahs.length(), audioAyahs.length())
                    
                    for (idx in 0 until length) {
                        val uthmaniObj = uthmaniAyahs.getJSONObject(idx)
                        val engObj = englishAyahs.getJSONObject(idx)
                        val audObj = audioAyahs.getJSONObject(idx)
                        
                        val verseNum = uthmaniObj.getInt("numberInSurah")
                        var text = uthmaniObj.getString("text").replace("\u00a0", " ")
                        
                        // Strip Bismillah from verse 1 of all surahs except Al-Fatiha
                        if (surahNumber != 1 && verseNum == 1) {
                            val cleanTextForCheck = stripTajweedTags(text)
                            if (cleanTextForCheck.contains("بِسْمِ ٱللَّهِ الرَّحْمَٰنِ الرَّحِيمِ") || 
                                cleanTextForCheck.contains("بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ") ||
                                cleanTextForCheck.contains("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ") ||
                                cleanTextForCheck.contains("بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ") ||
                                (cleanTextForCheck.contains("بِسْمِ") && cleanTextForCheck.contains("الرَّحِيمِ")) ||
                                (cleanTextForCheck.contains("بِسْمِ") && cleanTextForCheck.contains("ٱلرَّحِيمِ"))) {
                                
                                val verseTextParts = text.trim().split(Regex("\\s+"), limit = 5)
                                if (verseTextParts.size == 5) {
                                    text = verseTextParts[4]
                                } else if (verseTextParts.size == 4) {
                                    // It was JUST Bismillah
                                    text = ""
                                }
                            }
                        }
                        
                        val translation = engObj.getString("text")
                        val audioUrl = extractBestAudioUrl(audObj)
                        val pageNum = uthmaniObj.optInt("page", 0)
                        
                        parsedVerses.add(
                            QuranVerse(
                                verseNumber = verseNum,
                                text = text,
                                translation = translation,
                                audioUrl = audioUrl,
                                juz = uthmaniObj.optInt("juz", 1),
                                page = pageNum
                            )
                        )
                    }
                    
                    quranCache[cacheKey] = parsedVerses
                    _currentQuranVerses.value = parsedVerses

                    // Save to Room for future offline reading (only if audio actually exists)
                    if (parsedVerses.isNotEmpty() && parsedVerses.first().audioUrl.isNotBlank()) {
                        try {
                            val dbCached = parsedVerses.map {
                                CachedQuranVerse(surahNumber, it.verseNumber, it.text, it.translation, it.audioUrl, it.juz)
                            }
                            dao.insertCachedQuranVerses(dbCached)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                } else {
                    if (!hasOfflineCached) {
                        _quranError.value = trans(
                            "فشل في تحميل السورة. الرمز: ${json.optString("status", "error")}",
                            "Failed to load Surah. Status: ${json.optString("status", "error")}"
                        )
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                if (!hasOfflineCached) {
                    _quranError.value = trans(
                        "خطأ في الاتصال بالشبكة. يرجى التأكد من الاتصال بالإنترنت والتجربة مرة أخرى.",
                        "Network connection error. Please check your internet connection and try again."
                    )
                }
            } finally {
                _isQuranLoading.value = false
            }
        }
    }

    private var quranMediaPlayer: android.media.MediaPlayer? = null
    @Volatile
    private var isQuranAudioPrepared: Boolean = false

    fun playQuranAudio(index: Int) {
        stopTestAdhanSound()
        stopFullSurahAudio()
        stopQuranPageAudio()
        
        val verses = _currentQuranVerses.value
        if (index < 0 || index >= verses.size) {
            stopQuranAudio()
            return
        }
        
        val verse = verses[index]
        val url = verse.audioUrl
        
        if (url.isBlank()) {
            _quranError.value = trans(
                "عفواً، خاصية (المعلم بالآية) غير متوفرة لهذا القارئ. يرجى الاستماع للتلاوة الكاملة من قسم (المكتبة الصوتية).",
                "Sorry, verse-by-verse audio is unavailable for this reciter. Try Full Surah Streams."
            )
            _isQuranAudioPlaying.value = false
            return
        }
        
        val oldPlayer = quranMediaPlayer
        quranMediaPlayer = null
        isQuranAudioPrepared = false
        if (oldPlayer != null) {
            try {
                if (oldPlayer.isPlaying) oldPlayer.stop()
            } catch (_: Exception) {}
            try {
                oldPlayer.release()
            } catch (_: Exception) {}
        }
        
        _quranAudioPlayingIndex.value = index
        _isQuranAudioPlaying.value = true
        
        try {
            quranMediaPlayer = android.media.MediaPlayer().apply {
                setDataSource(url)
                val quranAttrs = android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .build()
                setAudioAttributes(quranAttrs)
                setOnPreparedListener {
                    isQuranAudioPrepared = true
                    it.start()
                }
                setOnCompletionListener {
                    playNextQuranVerse()
                }
                setOnErrorListener { _, _, _ ->
                    isQuranAudioPrepared = false
                    _isQuranAudioPlaying.value = false
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            isQuranAudioPrepared = false
            _isQuranAudioPlaying.value = false
        }
    }

    fun pauseQuranAudio() {
        if (!isQuranAudioPrepared) return
        try {
            quranMediaPlayer?.let {
                if (it.isPlaying) {
                    it.pause()
                    _isQuranAudioPlaying.value = false
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun resumeQuranAudio() {
        try {
            val player = quranMediaPlayer
            if (player != null && isQuranAudioPrepared) {
                player.start()
                _isQuranAudioPlaying.value = true
            } else {
                val index = if (_quranAudioPlayingIndex.value >= 0) _quranAudioPlayingIndex.value else 0
                playQuranAudio(index)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopQuranAudio() {
        val player = quranMediaPlayer
        quranMediaPlayer = null
        isQuranAudioPrepared = false
        if (player != null) {
            try {
                if (player.isPlaying) player.stop()
            } catch (_: Exception) {}
            try {
                player.release()
            } catch (_: Exception) {}
        }
        _quranAudioPlayingIndex.value = -1
        _isQuranAudioPlaying.value = false
    }

    @Volatile
    private var limitQuranAudioToCurrentPage: Boolean = false

    fun setLimitQuranAudioToCurrentPage(enabled: Boolean) {
        limitQuranAudioToCurrentPage = enabled
    }

    fun playNextQuranVerse() {
        val verses = _currentQuranVerses.value
        val currentIdx = _quranAudioPlayingIndex.value
        val next = currentIdx + 1
        if (next < verses.size) {
            val curVerse = verses.getOrNull(currentIdx)
            val nextVerse = verses.getOrNull(next)
            if (limitQuranAudioToCurrentPage && curVerse != null && nextVerse != null &&
                com.example.data.model.QuranPageHelper.shouldStopAtPageBoundary(
                    currentPage = curVerse.page,
                    nextPage = nextVerse.page,
                    autoAdvancePage = _autoAdvanceQuranPage.value
                )
            ) {
                stopQuranAudio()
                return
            }
            playQuranAudio(next)
        } else {
            stopQuranAudio()
        }
    }

    fun playPreviousQuranVerse() {
        val prev = _quranAudioPlayingIndex.value - 1
        if (prev >= 0) {
            playQuranAudio(prev)
        } else {
            stopQuranAudio()
        }
    }

    private val refreshNotificationReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(ctx: android.content.Context, intent: android.content.Intent?) {
            val action = intent?.action
            if (action == "com.example.ACTION_LOCATION_UPDATED_BG") {
                viewModelScope.launch {
                    loadSettingsAndCalculate()
                }
            } else {
                updatePersistentNotificationIfNeeded()
            }
        }
    }

    fun toggleFlipToSilence(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_flip_to_silence", enabled.toString()))
            _isFlipToSilenceEnabled.value = enabled
        }
    }

    fun updateWidgetTransparency(value: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_widget_transparency", value.toString()))
            _widgetTransparency.value = value
            com.example.receiver.PrayerWidgetProvider.triggerWidgetUpdate(context)
        }
    }

    fun updateCountdownThreshold(minutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_countdown_threshold", minutes.toString()))
            _countdownThreshold.value = minutes
            updatePersistentNotificationIfNeeded()
        }
    }

    fun updateDynamicBackgroundEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_dynamic_background_enabled", enabled.toString()))
            _isDynamicBackgroundEnabled.value = enabled
        }
    }

    fun updateLiteModeEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference(com.example.util.DevicePerformanceHelper.PREF_LITE_MODE_KEY, enabled.toString()))
            _isLiteModeEnabled.value = enabled
        }
    }

    // ---- Mushaf Page-by-Page (604 pages) Fetching & Audio Controls ----

    fun updateLastReadMushafPage(page: Int) {
        val clamped = com.example.data.model.QuranPageHelper.clampPage(page)
        _lastReadMushafPage.value = clamped
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference(com.example.data.model.QuranPageHelper.PREF_LAST_MUSHAF_PAGE, clamped.toString()))
        }
    }

    fun toggleAutoAdvanceQuranPage(enabled: Boolean) {
        _autoAdvanceQuranPage.value = enabled
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference(com.example.data.model.QuranPageHelper.PREF_AUTO_ADVANCE_PAGE, enabled.toString()))
        }
    }

    fun getCachedPageForUi(pageNumber: Int, reciterId: String = _selectedReciterId.value): com.example.data.model.QuranPageData? {
        return getCachedQuranPage("$pageNumber-$reciterId")
    }

    private fun stripLeadingBismillahIfPresent(rawText: String, surahNumber: Int, verseNum: Int): String {
        if (surahNumber == 1 || verseNum != 1) return rawText
        val cleanTextForCheck = stripTajweedTags(rawText)
        val hasBismillah = cleanTextForCheck.contains("بِسْمِ ٱللَّهِ الرَّحْمَٰنِ الرَّحِيمِ") ||
            cleanTextForCheck.contains("بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ") ||
            cleanTextForCheck.contains("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ") ||
            cleanTextForCheck.contains("بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ") ||
            (cleanTextForCheck.contains("بِسْمِ") && cleanTextForCheck.contains("الرَّحِيمِ")) ||
            (cleanTextForCheck.contains("بِسْمِ") && cleanTextForCheck.contains("ٱلرَّحِيمِ"))
        if (!hasBismillah) return rawText
        val parts = rawText.trim().split(Regex("\\s+"), limit = 5)
        return when (parts.size) {
            5 -> parts[4]
            4 -> ""
            else -> rawText
        }
    }

    private fun extractBestAudioUrl(audioObj: JSONObject): String {
        val secondary = audioObj.optJSONArray("audioSecondary")
        if (secondary != null) {
            for (i in 0 until secondary.length()) {
                val candidate = secondary.optString(i, "")
                if (candidate.startsWith("https://") && candidate.endsWith(".mp3")) {
                    return candidate
                }
            }
            val firstSec = secondary.optString(0, "")
            if (firstSec.isNotBlank()) return firstSec
        }
        return audioObj.optString("audio", "")
    }

    /**
     * Loads a single Medina Mushaf page (1..604) using Al-Quran Cloud's real
     * single-edition endpoints in parallel:
     *   GET /v1/page/{page}/quran-tajweed
     *   GET /v1/page/{page}/{reciter}
     *   GET /v1/page/{page}/en.sahih (optional best-effort)
     * (The multi-edition /v1/page/{page}/editions/... route does not exist on v1.)
     */
    private suspend fun fetchAndParseMushafPage(page: Int, reciter: String): com.example.data.model.QuranPageData? =
        coroutineScope {
            val textDeferred = async(Dispatchers.IO) {
                fetchUrlText("https://api.alquran.cloud/v1/page/$page/quran-tajweed")
            }
            val audioDeferred = async(Dispatchers.IO) {
                runCatching { fetchUrlText("https://api.alquran.cloud/v1/page/$page/$reciter") }.getOrNull()
            }
            val engDeferred = async(Dispatchers.IO) {
                runCatching { fetchUrlText("https://api.alquran.cloud/v1/page/$page/en.sahih") }.getOrNull()
            }

            val textJson = JSONObject(textDeferred.await())
            if (textJson.optInt("code", -1) != 200) return@coroutineScope null
            val textAyahs = textJson.optJSONObject("data")?.optJSONArray("ayahs") ?: return@coroutineScope null

            val audioJson = audioDeferred.await()?.let { runCatching { JSONObject(it) }.getOrNull() }
            val audioAyahs = audioJson?.takeIf { it.optInt("code", -1) == 200 }
                ?.optJSONObject("data")?.optJSONArray("ayahs")

            val engJson = engDeferred.await()?.let { runCatching { JSONObject(it) }.getOrNull() }
            val engAyahs = engJson?.takeIf { it.optInt("code", -1) == 200 }
                ?.optJSONObject("data")?.optJSONArray("ayahs")

            val length = textAyahs.length()
            val parsedAyahs = ArrayList<com.example.data.model.QuranPageAyah>(length)
            for (idx in 0 until length) {
                val uObj = textAyahs.getJSONObject(idx)
                val aObj = audioAyahs?.optJSONObject(idx)
                val eObj = engAyahs?.optJSONObject(idx)
                val surahObj = uObj.optJSONObject("surah")
                val surahNum = surahObj?.optInt("number", 1) ?: 1
                val surahNameAr = surahObj?.optString("name", "").orEmpty()
                val surahNameEn = surahObj?.optString("englishName", "").orEmpty()
                val verseNum = uObj.optInt("numberInSurah", idx + 1)
                val rawText = uObj.optString("text", "").replace("\u00a0", " ")
                val cleanedText = stripLeadingBismillahIfPresent(rawText, surahNum, verseNum)
                val audioUrl = aObj?.let { extractBestAudioUrl(it) }.orEmpty()

                parsedAyahs.add(
                    com.example.data.model.QuranPageAyah(
                        surahNumber = surahNum,
                        surahNameAr = surahNameAr,
                        surahNameEn = surahNameEn,
                        verseNumber = verseNum,
                        globalNumber = uObj.optInt("number", 0),
                        text = cleanedText,
                        translation = eObj?.optString("text", "").orEmpty(),
                        audioUrl = audioUrl,
                        juz = uObj.optInt("juz", 1),
                        pageNumber = page,
                        hizbQuarter = uObj.optInt("hizbQuarter", 1)
                    )
                )
            }

            com.example.data.model.QuranPageData(
                pageNumber = page,
                ayahs = parsedAyahs,
                juz = parsedAyahs.firstOrNull()?.juz ?: 1,
                hizbQuarter = parsedAyahs.firstOrNull()?.hizbQuarter ?: 1
            )
        }

    fun fetchQuranPage(pageNumber: Int, autoPlayFromStart: Boolean = false) {
        val page = com.example.data.model.QuranPageHelper.clampPage(pageNumber)
        val reciter = _selectedReciterId.value
        val cacheKey = "$page-$reciter"

        _currentMushafPageNumber.value = page
        updateLastReadMushafPage(page)

        val cached = getCachedQuranPage(cacheKey)
        if (cached != null) {
            _currentQuranPageData.value = cached
            _quranPageError.value = null
            _isQuranPageLoading.value = false
            if (autoPlayFromStart) {
                playQuranPageAudio(startIndex = 0, targetPage = page)
            }
            return
        }

        fetchPageJob?.cancel()
        _isQuranPageLoading.value = true
        _quranPageError.value = null

        fetchPageJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val pageData = fetchAndParseMushafPage(page, reciter)
                if (pageData == null || pageData.ayahs.isEmpty()) {
                    _quranPageError.value = trans(
                        "تعذر تحميل الصفحة $page. يرجى المحاولة مجدداً.",
                        "Failed to load page $page. Please try again."
                    )
                    return@launch
                }

                putCachedQuranPage(cacheKey, pageData)

                if (_currentMushafPageNumber.value == page) {
                    _currentQuranPageData.value = pageData
                    _quranPageError.value = null
                    if (autoPlayFromStart) {
                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                            playQuranPageAudio(startIndex = 0, targetPage = page)
                        }
                    }
                }

                // Light prefetch of next page only when not in Lite Mode to keep RAM & bandwidth gentle on old devices
                if (!_isLiteModeEnabled.value && page < com.example.data.model.QuranPageHelper.TOTAL_PAGES) {
                    val nextKey = "${page + 1}-$reciter"
                    if (getCachedQuranPage(nextKey) == null) {
                        prefetchQuranPageSilently(page + 1, reciter)
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _quranPageError.value = trans(
                    "تعذر الاتصال لتحميل الصفحة. تحقق من الإنترنت وحاول مجدداً.",
                    "Could not load page. Check your internet connection and retry."
                )
            } finally {
                if (_currentMushafPageNumber.value == page) {
                    _isQuranPageLoading.value = false
                }
            }
        }
    }

    private suspend fun prefetchQuranPageSilently(page: Int, reciter: String) {
        try {
            val pageData = fetchAndParseMushafPage(page, reciter) ?: return
            if (pageData.ayahs.isNotEmpty()) {
                putCachedQuranPage("$page-$reciter", pageData)
            }
        } catch (_: Exception) {
            // Silent best-effort prefetch
        }
    }

    fun playQuranPageAudio(startIndex: Int = 0, targetPage: Int? = null) {
        stopTestAdhanSound()
        stopFullSurahAudio()
        stopQuranAudio()

        val pageNum = targetPage ?: _currentMushafPageNumber.value
        val pageData = getCachedQuranPage("$pageNum-${_selectedReciterId.value}")
            ?: _currentQuranPageData.value?.takeIf { it.pageNumber == pageNum }

        if (pageData == null || pageData.ayahs.isEmpty()) {
            fetchQuranPage(pageNum, autoPlayFromStart = true)
            return
        }

        if (startIndex < 0 || startIndex >= pageData.ayahs.size) {
            stopQuranPageAudio()
            return
        }

        val ayah = pageData.ayahs[startIndex]
        if (ayah.audioUrl.isBlank()) {
            _quranPageError.value = trans(
                "التلاوة الصوتية بالصفحة غير متوفرة لهذا القارئ حالياً. جرّب اختيار قارئ آخر.",
                "Page audio is unavailable for this reciter. Please try another reciter."
            )
            _isPageAudioPlaying.value = false
            return
        }

        releasePageMediaPlayer()
        val myToken = ++pageAudioSessionToken

        _activeAudioPageNumber.value = pageNum
        _pageAudioPlayingIndex.value = startIndex
        _isPageAudioPlaying.value = true
        _quranPageError.value = null

        try {
            quranPageMediaPlayer = android.media.MediaPlayer().apply {
                setDataSource(ayah.audioUrl)
                setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setOnPreparedListener { mp ->
                    if (myToken == pageAudioSessionToken) {
                        isQuranPageAudioPrepared = true
                        mp.start()
                    }
                }
                setOnCompletionListener {
                    if (myToken == pageAudioSessionToken) {
                        handlePageAyahCompleted(pageData.ayahs.size, pageNum, startIndex)
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (myToken == pageAudioSessionToken) {
                        isQuranPageAudioPrepared = false
                        _isPageAudioPlaying.value = false
                    }
                    true
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            isQuranPageAudioPrepared = false
            _isPageAudioPlaying.value = false
        }
    }

    private fun handlePageAyahCompleted(pageSize: Int, pageNum: Int, completedIndex: Int) {
        when (val target = com.example.data.model.QuranPageHelper.nextPlaybackTarget(
            currentIndex = completedIndex,
            pageSize = pageSize,
            currentPage = pageNum,
            autoAdvancePage = _autoAdvanceQuranPage.value
        )) {
            is com.example.data.model.PageAudioTarget.PlayAyah -> {
                playQuranPageAudio(startIndex = target.index, targetPage = pageNum)
            }
            is com.example.data.model.PageAudioTarget.AdvanceToPage -> {
                fetchQuranPage(target.pageNumber, autoPlayFromStart = true)
            }
            com.example.data.model.PageAudioTarget.Stop -> {
                stopQuranPageAudio()
            }
        }
    }

    fun pauseQuranPageAudio() {
        if (!isQuranPageAudioPrepared) return
        try {
            quranPageMediaPlayer?.let {
                if (it.isPlaying) {
                    it.pause()
                    _isPageAudioPlaying.value = false
                }
            }
        } catch (_: Exception) {}
    }

    fun resumeQuranPageAudio() {
        try {
            val mp = quranPageMediaPlayer
            if (mp != null && isQuranPageAudioPrepared) {
                mp.start()
                _isPageAudioPlaying.value = true
            } else {
                val idx = if (_pageAudioPlayingIndex.value >= 0) _pageAudioPlayingIndex.value else 0
                val pg = if (_activeAudioPageNumber.value > 0) _activeAudioPageNumber.value else _currentMushafPageNumber.value
                playQuranPageAudio(startIndex = idx, targetPage = pg)
            }
        } catch (_: Exception) {}
    }

    fun playNextPageAyah() {
        val pg = if (_activeAudioPageNumber.value > 0) _activeAudioPageNumber.value else _currentMushafPageNumber.value
        val pageData = getCachedQuranPage("$pg-${_selectedReciterId.value}") ?: _currentQuranPageData.value
        val size = pageData?.ayahs?.size ?: 0
        handlePageAyahCompleted(size, pg, _pageAudioPlayingIndex.value)
    }

    fun playPreviousPageAyah() {
        val pg = if (_activeAudioPageNumber.value > 0) _activeAudioPageNumber.value else _currentMushafPageNumber.value
        val prev = _pageAudioPlayingIndex.value - 1
        if (prev >= 0) {
            playQuranPageAudio(startIndex = prev, targetPage = pg)
        } else if (pg > 1) {
            fetchQuranPage(pg - 1, autoPlayFromStart = true)
        } else {
            stopQuranPageAudio()
        }
    }

    private fun releasePageMediaPlayer() {
        val old = quranPageMediaPlayer
        quranPageMediaPlayer = null
        isQuranPageAudioPrepared = false
        if (old != null) {
            try {
                if (old.isPlaying) old.stop()
            } catch (_: Exception) {}
            try {
                old.release()
            } catch (_: Exception) {}
        }
    }

    fun stopQuranPageAudio() {
        pageAudioSessionToken++
        releasePageMediaPlayer()
        _pageAudioPlayingIndex.value = -1
        _activeAudioPageNumber.value = -1
        _isPageAudioPlaying.value = false
    }

    fun updateAdhanVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference(com.example.util.AdhanVibrationHelper.PREF_ENABLED_KEY, enabled.toString()))
            _isAdhanVibrationEnabled.value = enabled
        }
    }

    fun updateVibrationPattern(pattern: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_vibration_pattern", pattern))
            _vibrationPattern.value = pattern
        }
    }

    fun updateIqamaEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_iqama_enabled", enabled.toString()))
            _isIqamaEnabled.value = enabled
            loadSettingsAndCalculate()
        }
    }

    fun updateAutoSilentMode(mode: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertPreference(AppPreference("pref_auto_silent_mode", mode))
            _autoSilentMode.value = mode
        }
    }

    fun getPrayerTimesForNext10Days(): List<Pair<Date, PrayerTimes>> {
        val list = mutableListOf<Pair<Date, PrayerTimes>>()
        val calendar = Calendar.getInstance()
        val hourMs = if (_isDstEnabled.value) 3600000L else 0L
        
        for (i in 0 until 10) {
            val dateCal = calendar.clone() as Calendar
            dateCal.add(Calendar.DAY_OF_YEAR, i)
            
            var times = PrayerTimeCalculator.calculateTimes(
                Coordinates(_latitude.value, _longitude.value),
                dateCal,
                _calculationMethod.value,
                _madhab.value
            )
            
            if (_isDstEnabled.value) {
                times = PrayerTimes(
                    fajr = Date(times.fajr.time + hourMs),
                    sunrise = Date(times.sunrise.time + hourMs),
                    dhuhr = Date(times.dhuhr.time + hourMs),
                    asr = Date(times.asr.time + hourMs),
                    maghrib = Date(times.maghrib.time + hourMs),
                    isha = Date(times.isha.time + hourMs)
                )
            }
            list.add(Pair(dateCal.time, times))
        }
        return list
    }

    fun playFullSurahAudio(reciterServerUrl: String, reciterName: String, surahNumber: Int) {
        stopQuranAudio()
        stopQuranPageAudio()
        stopTestAdhanSound()
        stopAudioProgressTracker()
        
        val oldPlayer = fullQuranMediaPlayer
        fullQuranMediaPlayer = null
        isFullQuranPrepared = false
        if (oldPlayer != null) {
            if (com.example.receiver.AlarmReceiver.activeMediaPlayer === oldPlayer) {
                com.example.receiver.AlarmReceiver.activeMediaPlayer = null
            }
            try {
                if (oldPlayer.isPlaying) oldPlayer.stop()
            } catch (_: Exception) {}
            try {
                oldPlayer.release()
            } catch (_: Exception) {}
        }
        
        _currentPlayingFullReciterName.value = reciterName
        _currentPlayingFullSurahIndex.value = surahNumber
        _isFullQuranPlaying.value = true
        
        val cacheDir = java.io.File(context.cacheDir, "quran_audio_cache")
        val fileName = getCacheFileName(reciterName, surahNumber)
        val file = java.io.File(cacheDir, fileName)
        
        if (reciterServerUrl.isBlank()) {
            _isFullQuranPlaying.value = false
            return
        }
        val dataSource = if (file.exists() && file.length() > 1024) {
            android.util.Log.d("SajdahViewModel", "Playing full surah from cache: ${file.absolutePath}")
            file.absolutePath
        } else {
            val baseUrl = if (reciterServerUrl.endsWith("/")) reciterServerUrl else "$reciterServerUrl/"
            val url = String.format(java.util.Locale.US, "%s%03d.mp3", baseUrl, surahNumber)
            android.util.Log.d("SajdahViewModel", "Playing full surah: $url")
            url
        }
        
        try {
            val newPlayer = android.media.MediaPlayer().apply {
                setDataSource(dataSource)
                val quranAttrs = android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .build()
                setAudioAttributes(quranAttrs)
                setOnPreparedListener {
                    isFullQuranPrepared = true
                    it.start()
                    _fullQuranDuration.value = it.duration
                    startAudioProgressTracker()
                }
                setOnCompletionListener {
                    isFullQuranPrepared = false
                    _isFullQuranPlaying.value = false
                    val nextSurah = surahNumber + 1
                    if (nextSurah <= 114) {
                        playFullSurahAudio(reciterServerUrl, reciterName, nextSurah)
                    } else {
                        stopFullSurahAudio()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    isFullQuranPrepared = false
                    _isFullQuranPlaying.value = false
                    viewModelScope.launch(Dispatchers.Main) {
                        try {
                            val msg = trans(
                                "الملف الصوتي لهذه السورة غير متوفر حالياً للقارئ المختار",
                                "Audio file for this Surah is currently not available for the selected reciter"
                            )
                            android.widget.Toast.makeText(getApplication(), msg, android.widget.Toast.LENGTH_LONG).show()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                    true
                }
                prepareAsync()
            }
            fullQuranMediaPlayer = newPlayer
            com.example.receiver.AlarmReceiver.activeMediaPlayer = newPlayer
        } catch (e: Exception) {
            e.printStackTrace()
            isFullQuranPrepared = false
            _isFullQuranPlaying.value = false
        }
    }
    
    fun toggleFullSurahAudio() {
        if (!isFullQuranPrepared) return
        try {
            fullQuranMediaPlayer?.let {
                if (it.isPlaying) {
                    it.pause()
                    _isFullQuranPlaying.value = false
                } else {
                    it.start()
                    _isFullQuranPlaying.value = true
                    startAudioProgressTracker()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    fun stopFullSurahAudio() {
        stopAudioProgressTracker()
        val player = fullQuranMediaPlayer
        fullQuranMediaPlayer = null
        isFullQuranPrepared = false
        if (player != null) {
            if (com.example.receiver.AlarmReceiver.activeMediaPlayer === player) {
                com.example.receiver.AlarmReceiver.activeMediaPlayer = null
            }
            try {
                if (player.isPlaying) player.stop()
            } catch (_: Exception) {}
            try {
                player.release()
            } catch (_: Exception) {}
        }
        _currentPlayingFullReciterName.value = null
        _currentPlayingFullSurahIndex.value = -1
        _isFullQuranPlaying.value = false
    }

    fun registerNotificationReceiver() {
        try {
            val filter = android.content.IntentFilter().apply {
                addAction("com.example.ACTION_REFRESH_PERSISTENT_NOTIF")
                addAction("com.example.ACTION_LOCATION_UPDATED_BG")
            }
            androidx.core.content.ContextCompat.registerReceiver(
                context,
                refreshNotificationReceiver,
                filter,
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch(e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onCleared() {
        super.onCleared()
        fetchSurahJob?.cancel()
        fetchPageJob?.cancel()
        stopContinuousLocationUpdates()
        stopTestAdhanSound()
        stopQuranAudio()
        stopQuranPageAudio()
        stopFullSurahAudio()
        try {
            context.unregisterReceiver(refreshNotificationReceiver)
        } catch(e: Exception) {}
    }
}
