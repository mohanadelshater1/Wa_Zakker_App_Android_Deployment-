import re

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'r') as f:
    content = f.read()

orig = """    val downloadingSurahs: StateFlow<Set<String>> = _downloadingSurahs.asStateFlow()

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
    }"""

new_code = """    val downloadingSurahs: StateFlow<Set<String>> = _downloadingSurahs.asStateFlow()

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
    }"""

content = content.replace(orig, new_code)

with open('app/src/main/java/com/example/ui/viewmodel/SajdahViewModel.kt', 'w') as f:
    f.write(content)
