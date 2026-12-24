package com.example.data.model

/**
 * Represents a single ayah on a standard 604-page Medina Mushaf page.
 */
data class QuranPageAyah(
    val surahNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val verseNumber: Int,
    val globalNumber: Int,
    val text: String,
    val translation: String,
    val audioUrl: String,
    val juz: Int,
    val pageNumber: Int,
    val hizbQuarter: Int
)

/**
 * Represents a complete Mushaf page (1..604) along with its metadata and ayahs.
 */
data class QuranPageData(
    val pageNumber: Int,
    val ayahs: List<QuranPageAyah>,
    val juz: Int,
    val hizbQuarter: Int
) {
    val primarySurahNameAr: String
        get() = ayahs.firstOrNull()?.surahNameAr.orEmpty()

    val primarySurahNameEn: String
        get() = ayahs.firstOrNull()?.surahNameEn.orEmpty()
}

/**
 * Describes the next action when an ayah finishes during Mushaf page audio playback.
 */
sealed class PageAudioTarget {
    data class PlayAyah(val index: Int) : PageAudioTarget()
    data class AdvanceToPage(val pageNumber: Int) : PageAudioTarget()
    data object Stop : PageAudioTarget()
}

object QuranPageHelper {
    const val TOTAL_PAGES = 604
    const val MIN_PAGE = 1
    const val PREF_LAST_MUSHAF_PAGE = "pref_quran_last_mushaf_page"
    const val PREF_AUTO_ADVANCE_PAGE = "pref_quran_auto_advance_page"
    const val MAX_CACHED_PAGES = 30

    private val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun clampPage(page: Int): Int = page.coerceIn(MIN_PAGE, TOTAL_PAGES)

    fun shouldShowBismillah(surahNumber: Int, verseNumber: Int): Boolean {
        return verseNumber == 1 && surahNumber != 1 && surahNumber != 9
    }

    fun nextPlaybackTarget(
        currentIndex: Int,
        pageSize: Int,
        currentPage: Int,
        autoAdvancePage: Boolean
    ): PageAudioTarget {
        if (pageSize <= 0) return PageAudioTarget.Stop
        val nextIndex = currentIndex + 1
        return when {
            nextIndex < pageSize -> PageAudioTarget.PlayAyah(nextIndex)
            autoAdvancePage && currentPage < TOTAL_PAGES -> PageAudioTarget.AdvanceToPage(currentPage + 1)
            else -> PageAudioTarget.Stop
        }
    }

    fun toArabicIndicDigits(value: Int): String {
        val raw = value.toString()
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch in '0'..'9') {
                sb.append(arabicIndicDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Groups a Surah's indexed items into ordered page slices using the real Medina
     * Mushaf page number when available (page > 0), or clean fallback chunks when
     * viewing legacy offline cached rows before a network refresh.
     */
    fun <T> groupIndexedByPage(
        items: List<T>,
        fallbackChunkSize: Int = 10,
        pageSelector: (T) -> Int
    ): List<Pair<Int, List<Pair<Int, T>>>> {
        if (items.isEmpty()) return emptyList()
        val hasRealPages = items.any { pageSelector(it) > 0 }
        return if (hasRealPages) {
            val result = mutableListOf<Pair<Int, MutableList<Pair<Int, T>>>>()
            var lastValidPage = items.firstOrNull { pageSelector(it) > 0 }?.let(pageSelector) ?: 1
            items.forEachIndexed { idx, item ->
                val rawPage = pageSelector(item)
                val p = if (rawPage > 0) {
                    lastValidPage = rawPage
                    rawPage
                } else {
                    lastValidPage
                }
                if (result.isEmpty() || result.last().first != p) {
                    result.add(p to mutableListOf(idx to item))
                } else {
                    result.last().second.add(idx to item)
                }
            }
            result
        } else {
            val chunk = fallbackChunkSize.coerceAtLeast(1)
            items.withIndex()
                .chunked(chunk)
                .mapIndexed { pageIdx, group ->
                    -(pageIdx + 1) to group.map { it.index to it.value }
                }
        }
    }

    /**
     * Returns true when audio should stop after finishing [currentPage] because
     * the next verse belongs to [nextPage] and auto-advance across pages is disabled.
     */
    fun shouldStopAtPageBoundary(
        currentPage: Int,
        nextPage: Int,
        autoAdvancePage: Boolean
    ): Boolean {
        if (autoAdvancePage) return false
        return currentPage > 0 && nextPage > 0 && currentPage != nextPage
    }

    /**
     * Counts visible Arabic base characters (excluding combining tashkeel marks)
     * so full-page Mushaf font auto-sizing estimates line wrapping accurately.
     */
    fun countVisibleChars(text: String): Int {
        var count = 0
        for (ch in text) {
            val code = ch.code
            val isDiacritic = code in 0x064B..0x065F ||
                code == 0x0670 ||
                code in 0x06D6..0x06ED
            if (!isDiacritic) {
                count++
            }
        }
        return count.coerceAtLeast(1)
    }

    /**
     * Estimates the largest comfortable font size (in sp) so the entire Mushaf page
     * fits inside [availableWidthDp] x [availableHeightDp] without vertical scrolling.
     * The UI further refines downward via onTextLayout if a dense page wraps taller.
     */
    fun estimateMushafFontSizeSp(
        visibleCharCount: Int,
        availableWidthDp: Float,
        availableHeightDp: Float,
        lineHeightMultiplier: Float = 1.68f
    ): Float {
        if (availableWidthDp <= 0f || availableHeightDp <= 0f) return 15f
        val chars = visibleCharCount.coerceAtLeast(1).toFloat()
        // Average advance width for Amiri Quran glyphs is roughly 0.49x font size
        val areaPerCharFactor = 0.49f * lineHeightMultiplier
        val raw = kotlin.math.sqrt((availableWidthDp * availableHeightDp * 0.84f) / (chars * areaPerCharFactor))
        return raw.coerceIn(11f, 25f)
    }
}
