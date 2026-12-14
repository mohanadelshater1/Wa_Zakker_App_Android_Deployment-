import re

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    content = f.read()

# Add properties
props = """
    private val _downloadedSurahs = MutableStateFlow<Set<String>>(emptySet())
    val downloadedSurahs: StateFlow<Set<String>> = _downloadedSurahs.asStateFlow()

    private val _downloadingSurahs = MutableStateFlow<Set<String>>(emptySet())
    val downloadingSurahs: StateFlow<Set<String>> = _downloadingSurahs.asStateFlow()

    fun refreshDownloadedSurahs() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val cacheDir = java.io.File(context.cacheDir, "quran_audio_cache")
            if (cacheDir.exists() && cacheDir.isDirectory) {
                val files = cacheDir.listFiles()?.map { it.name }?.toSet() ?: emptySet()
                _downloadedSurahs.value = files
            } else {
                _downloadedSurahs.value = emptySet()
            }
        }
    }

    fun getCacheFileName(reciterName: String, surahNumber: Int): String {
        return "${reciterName.hashCode()}_${surahNumber}.mp3"
    }

    fun downloadSurahAudio(reciterServerUrl: String, reciterName: String, surahNumber: Int) {
        val fileName = getCacheFileName(reciterName, surahNumber)
        _downloadingSurahs.value = _downloadingSurahs.value + fileName
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val baseUrl = if (reciterServerUrl.endsWith("/")) reciterServerUrl else "$reciterServerUrl/"
                val urlString = String.format(java.util.Locale.US, "%s%03d.mp3", baseUrl, surahNumber)
                val url = java.net.URL(urlString)
                
                val cacheDir = java.io.File(context.cacheDir, "quran_audio_cache")
                if (!cacheDir.exists()) cacheDir.mkdirs()
                
                val file = java.io.File(cacheDir, fileName)
                val connection = url.openConnection()
                connection.connect()
                
                url.openStream().use { input ->
                    java.io.FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                }
                refreshDownloadedSurahs()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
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
"""

content = content.replace("    // User coordinates", props)

# Modify playFullSurahAudio
orig_play = """
        val baseUrl = if (reciterServerUrl.endsWith("/")) reciterServerUrl else "$reciterServerUrl/"
        val url = String.format(java.util.Locale.US, "%s%03d.mp3", baseUrl, surahNumber)
        android.util.Log.d("SajdahViewModel", "Playing full surah: $url")
        
        try {
            fullQuranMediaPlayer = android.media.MediaPlayer().apply {
                setDataSource(url)
"""

new_play = """
        val cacheDir = java.io.File(context.cacheDir, "quran_audio_cache")
        val fileName = getCacheFileName(reciterName, surahNumber)
        val file = java.io.File(cacheDir, fileName)
        
        val dataSource = if (file.exists()) {
            android.util.Log.d("SajdahViewModel", "Playing full surah from cache: ${file.absolutePath}")
            file.absolutePath
        } else {
            val baseUrl = if (reciterServerUrl.endsWith("/")) reciterServerUrl else "$reciterServerUrl/"
            val url = String.format(java.util.Locale.US, "%s%03d.mp3", baseUrl, surahNumber)
            android.util.Log.d("SajdahViewModel", "Playing full surah: $url")
            url
        }
        
        try {
            fullQuranMediaPlayer = android.media.MediaPlayer().apply {
                setDataSource(dataSource)
"""

content = content.replace(orig_play.strip(), new_play.strip())

# Update init { ... } to call refreshDownloadedSurahs()
init_code = """
    init {
        refreshDownloadedSurahs()
"""
content = content.replace("    init {", init_code)

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(content)
