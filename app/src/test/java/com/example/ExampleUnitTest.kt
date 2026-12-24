package com.example

import com.example.data.calculation.CalculationMethod
import com.example.data.calculation.Coordinates
import com.example.data.calculation.Madhab
import com.example.data.calculation.PrayerTimeCalculator
import com.example.data.calculation.QiblaCalculator
import com.example.ui.screens.stripTajweed
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun testStripTajweed() {
        val raw = "[h[ال]حَمْدُ لِلَّهِ رَبِّ [h[ال]عَالَمِي[m[نَ]"
        val clean = stripTajweed(raw)
        assertEquals("الحَمْدُ لِلَّهِ رَبِّ العَالَمِينَ", clean)
    }

    @Test
    fun testStripTajweedLegacyTags() {
        val raw = "[sl]قُلْ هُوَ اللَّهُ أَحَدٌ[/sl]"
        val clean = stripTajweed(raw)
        assertEquals("قُلْ هُوَ اللَّهُ أَحَدٌ", clean)
    }

    @Test
    fun testQiblaBearingCalculation() {
        // Cairo: 30.0444 N, 31.2357 E
        // Bearing towards Mecca should be ~136 degrees
        val bearing = QiblaCalculator.calculateBearing(30.0444, 31.2357)
        assertTrue("Cairo Qibla bearing should be between 130 and 140", bearing in 130.0..140.0)
    }

    @Test
    fun testPrayerTimeCalculatorStandardAndExtremeCoordinates() {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).apply {
            set(2026, Calendar.JUNE, 21, 12, 0, 0)
        }
        val cairoTimes = PrayerTimeCalculator.calculateTimes(
            coordinates = Coordinates(30.0444, 31.2357),
            calendar = calendar,
            method = CalculationMethod.EGYPT,
            madhab = Madhab.SHAFI
        )
        assertTrue(cairoTimes.fajr.before(cairoTimes.sunrise))
        assertTrue(cairoTimes.sunrise.before(cairoTimes.dhuhr))
        assertTrue(cairoTimes.dhuhr.before(cairoTimes.asr))
        assertTrue(cairoTimes.asr.before(cairoTimes.maghrib))
        assertTrue(cairoTimes.maghrib.before(cairoTimes.isha))

        // Verify extreme polar latitude does not hang or throw NaN/Infinite exceptions
        val polarTimes = PrayerTimeCalculator.calculateTimes(
            coordinates = Coordinates(85.0, 0.0),
            calendar = calendar,
            method = CalculationMethod.MWL,
            madhab = Madhab.SHAFI
        )
        assertTrue(polarTimes.dhuhr.time > 0L)
        assertTrue(polarTimes.fajr.time > 0L)
    }

    @Test
    fun testSolarCycleProgressionAcrossDay() {
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.APRIL, 15, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        fun timeAt(hour: Int, minute: Int): java.util.Date {
            return (baseCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
            }.time
        }
        val times = com.example.data.calculation.PrayerTimes(
            fajr = timeAt(4, 30),
            sunrise = timeAt(6, 0),
            dhuhr = timeAt(12, 0),
            asr = timeAt(15, 30),
            maghrib = timeAt(18, 15),
            isha = timeAt(19, 45)
        )

        val dawn = com.example.ui.components.calculateSolarCycleState(timeAt(5, 15).time, times)
        val sunriseEarly = com.example.ui.components.calculateSolarCycleState(timeAt(6, 5).time, times)
        val sunriseLater = com.example.ui.components.calculateSolarCycleState(timeAt(6, 45).time, times)
        val midday = com.example.ui.components.calculateSolarCycleState(timeAt(12, 10).time, times)
        val sunset = com.example.ui.components.calculateSolarCycleState(timeAt(17, 50).time, times)
        val dusk = com.example.ui.components.calculateSolarCycleState(timeAt(18, 45).time, times)
        val night = com.example.ui.components.calculateSolarCycleState(timeAt(22, 30).time, times)

        assertEquals(com.example.ui.components.SolarPhase.DAWN, dawn.phase)
        assertEquals(com.example.ui.components.SolarPhase.SUNRISE, sunriseEarly.phase)
        assertTrue("Sunrise radiance should brighten gradually as sun rises", sunriseLater.radianceIntensity > sunriseEarly.radianceIntensity)
        assertTrue("Midday should be brighter than early sunrise", midday.radianceIntensity > sunriseLater.radianceIntensity)
        assertEquals(com.example.ui.components.SolarPhase.MIDDAY, midday.phase)
        assertEquals(com.example.ui.components.SolarPhase.SUNSET, sunset.phase)
        assertTrue("Sunset sun should be near right horizon", sunset.sunArcProgress > 0.85f)
        assertEquals(com.example.ui.components.SolarPhase.DUSK, dusk.phase)
        assertEquals(com.example.ui.components.SolarPhase.NIGHT, night.phase)
        assertTrue("Moon should be fully visible at night", night.moonAlpha == 1f && night.sunAlpha == 0f)
    }

    @Test
    fun testAdhanVibrationPatterns() {
        val gentle = com.example.util.AdhanVibrationHelper.specForPattern(com.example.util.AdhanVibrationHelper.PATTERN_GENTLE)
        val simple = com.example.util.AdhanVibrationHelper.specForPattern(com.example.util.AdhanVibrationHelper.PATTERN_SIMPLE)
        val standard = com.example.util.AdhanVibrationHelper.specForPattern(com.example.util.AdhanVibrationHelper.PATTERN_STANDARD)
        val continuous = com.example.util.AdhanVibrationHelper.specForPattern(com.example.util.AdhanVibrationHelper.PATTERN_CONTINUOUS)

        assertEquals(gentle.timings.size, gentle.amplitudes.size)
        assertEquals(simple.timings.size, simple.amplitudes.size)
        assertFalse("Gentle pattern should not loop endlessly", gentle.loopsDuringAdhan)
        assertFalse("Simple pulse should not loop endlessly", simple.loopsDuringAdhan)
        assertFalse("Standard pattern should not loop endlessly", standard.loopsDuringAdhan)
        assertTrue("Continuous pattern should loop during Adhan", continuous.loopsDuringAdhan)
        assertTrue("Gentle max amplitude should be noticeably softer than standard", gentle.amplitudes.max() < standard.amplitudes.max())
    }

    @Test
    fun testWidgetUpcomingScheduleAndHighlightIndex() {
        val baseCal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 10, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        fun timeAt(dayOffset: Int, hour: Int, minute: Int): java.util.Date {
            return (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
            }.time
        }
        val today = com.example.data.calculation.PrayerTimes(
            fajr = timeAt(0, 4, 15),
            sunrise = timeAt(0, 5, 45),
            dhuhr = timeAt(0, 12, 0),
            asr = timeAt(0, 15, 30),
            maghrib = timeAt(0, 18, 30),
            isha = timeAt(0, 20, 0)
        )
        val tomorrow = com.example.data.calculation.PrayerTimes(
            fajr = timeAt(1, 4, 14),
            sunrise = timeAt(1, 5, 44),
            dhuhr = timeAt(1, 12, 0),
            asr = timeAt(1, 15, 31),
            maghrib = timeAt(1, 18, 31),
            isha = timeAt(1, 20, 1)
        )

        // At 13:00 (after Dhuhr), next highlight should be index 2 (Asr)
        val middayNow = timeAt(0, 13, 0)
        assertEquals(2, com.example.receiver.WidgetUpcomingHelper.findNextPrayerIndex(today, middayNow))

        val schedule = com.example.receiver.WidgetUpcomingHelper.computeUpcomingSchedule(today, tomorrow, middayNow, "ar")
        assertEquals(5, schedule.size)
        assertEquals("العصر", schedule[0].nameLocal)
        assertTrue(schedule[0].isImmediateNext)
        assertFalse(schedule[0].isTomorrow)
        assertEquals("المغرب", schedule[1].nameLocal)
        assertEquals("العشاء", schedule[2].nameLocal)
        assertEquals("الفجر", schedule[3].nameLocal)
        assertTrue(schedule[3].isTomorrow)
        assertEquals("الظهر", schedule[4].nameLocal)
        assertTrue(schedule[4].isTomorrow)

        // At 22:30 (after Isha), next highlight wraps to 0 (Tomorrow's Fajr)
        val nightNow = timeAt(0, 22, 30)
        assertEquals(0, com.example.receiver.WidgetUpcomingHelper.findNextPrayerIndex(today, nightNow))
        val nightSchedule = com.example.receiver.WidgetUpcomingHelper.computeUpcomingSchedule(today, tomorrow, nightNow, "en")
        assertEquals(5, nightSchedule.size)
        assertEquals("Fajr", nightSchedule[0].nameLocal)
        assertTrue(nightSchedule[0].isTomorrow)
        assertTrue(nightSchedule[0].isImmediateNext)

        // Verify isotropic bitmap sizing preserves exact aspect ratio for portrait highlight tiles & wide 5x1 bars
        val (tileW, tileH, _) = com.example.receiver.WidgetUpcomingHelper.computeProportionalBitmapSize(62f, 84f)
        val expectedTileRatio = 62f / 84f
        val actualTileRatio = tileW.toFloat() / tileH.toFloat()
        assertTrue("Highlight tile ratio must remain undistorted", kotlin.math.abs(actualTileRatio - expectedTileRatio) < 0.02f)

        val (barW, barH, _) = com.example.receiver.WidgetUpcomingHelper.computeProportionalBitmapSize(350f, 82f)
        val expectedBarRatio = 350f / 82f
        val actualBarRatio = barW.toFloat() / barH.toFloat()
        assertTrue("5x1 backplane ratio must remain undistorted", kotlin.math.abs(actualBarRatio - expectedBarRatio) < 0.05f)
    }

    @Test
    fun testLiteModeDetection() {
        assertTrue(
            "Low-RAM flag must trigger Lite Mode",
            com.example.util.DevicePerformanceHelper.shouldDefaultToLiteMode(
                isLowRamDevice = true,
                totalRamBytes = 8_000_000_000L,
                sdkInt = 34
            )
        )
        assertTrue(
            "Old Android SDK (< 29) must trigger Lite Mode",
            com.example.util.DevicePerformanceHelper.shouldDefaultToLiteMode(
                isLowRamDevice = false,
                totalRamBytes = 6_000_000_000L,
                sdkInt = 28
            )
        )
        assertTrue(
            "3 GB device must trigger Lite Mode",
            com.example.util.DevicePerformanceHelper.shouldDefaultToLiteMode(
                isLowRamDevice = false,
                totalRamBytes = 3_000_000_000L,
                sdkInt = 31
            )
        )
        assertFalse(
            "Modern 8 GB device should keep full effects by default",
            com.example.util.DevicePerformanceHelper.shouldDefaultToLiteMode(
                isLowRamDevice = false,
                totalRamBytes = 8_000_000_000L,
                sdkInt = 34
            )
        )
    }

    @Test
    fun testQuranPageHelpersAndAudioProgression() {
        assertEquals(1, com.example.data.model.QuranPageHelper.clampPage(0))
        assertEquals(1, com.example.data.model.QuranPageHelper.clampPage(-15))
        assertEquals(293, com.example.data.model.QuranPageHelper.clampPage(293))
        assertEquals(604, com.example.data.model.QuranPageHelper.clampPage(999))

        assertEquals("١", com.example.data.model.QuranPageHelper.toArabicIndicDigits(1))
        assertEquals("٦٠٤", com.example.data.model.QuranPageHelper.toArabicIndicDigits(604))

        assertFalse("Al-Fatiha ayah 1 already contains Bismillah", com.example.data.model.QuranPageHelper.shouldShowBismillah(1, 1))
        assertFalse("At-Tawbah has no Bismillah", com.example.data.model.QuranPageHelper.shouldShowBismillah(9, 1))
        assertTrue("Al-Baqarah ayah 1 shows Bismillah", com.example.data.model.QuranPageHelper.shouldShowBismillah(2, 1))
        assertFalse("Subsequent ayahs do not show Bismillah", com.example.data.model.QuranPageHelper.shouldShowBismillah(2, 2))

        assertEquals(
            com.example.data.model.PageAudioTarget.PlayAyah(2),
            com.example.data.model.QuranPageHelper.nextPlaybackTarget(
                currentIndex = 1,
                pageSize = 7,
                currentPage = 1,
                autoAdvancePage = true
            )
        )
        assertEquals(
            com.example.data.model.PageAudioTarget.AdvanceToPage(2),
            com.example.data.model.QuranPageHelper.nextPlaybackTarget(
                currentIndex = 6,
                pageSize = 7,
                currentPage = 1,
                autoAdvancePage = true
            )
        )
        assertEquals(
            com.example.data.model.PageAudioTarget.Stop,
            com.example.data.model.QuranPageHelper.nextPlaybackTarget(
                currentIndex = 6,
                pageSize = 7,
                currentPage = 1,
                autoAdvancePage = false
            )
        )
        assertEquals(
            com.example.data.model.PageAudioTarget.Stop,
            com.example.data.model.QuranPageHelper.nextPlaybackTarget(
                currentIndex = 5,
                pageSize = 6,
                currentPage = 604,
                autoAdvancePage = true
            )
        )

        // Test grouping a Surah's verses by real Mushaf page number
        val sampleVerses = listOf(
            com.example.ui.viewmodel.QuranVerse(1, "a", "", "", 15, page = 293),
            com.example.ui.viewmodel.QuranVerse(2, "b", "", "", 15, page = 293),
            com.example.ui.viewmodel.QuranVerse(3, "c", "", "", 15, page = 294),
            com.example.ui.viewmodel.QuranVerse(4, "d", "", "", 15, page = 294)
        )
        val grouped = com.example.data.model.QuranPageHelper.groupIndexedByPage(sampleVerses) { it.page }
        assertEquals(2, grouped.size)
        assertEquals(293, grouped[0].first)
        assertEquals(listOf(0, 1), grouped[0].second.map { it.first })
        assertEquals(294, grouped[1].first)
        assertEquals(listOf(2, 3), grouped[1].second.map { it.first })

        // Legacy offline verses without page numbers fall back to clean chunks
        val legacyVerses = (1..12).map {
            com.example.ui.viewmodel.QuranVerse(it, "v$it", "", "", 1, page = 0)
        }
        val legacyGrouped = com.example.data.model.QuranPageHelper.groupIndexedByPage(legacyVerses, fallbackChunkSize = 10) { it.page }
        assertEquals(2, legacyGrouped.size)
        assertEquals(10, legacyGrouped[0].second.size)
        assertEquals(2, legacyGrouped[1].second.size)

        // Audio page boundary stop behavior
        assertTrue(com.example.data.model.QuranPageHelper.shouldStopAtPageBoundary(293, 294, autoAdvancePage = false))
        assertFalse(com.example.data.model.QuranPageHelper.shouldStopAtPageBoundary(293, 293, autoAdvancePage = false))
        assertFalse(com.example.data.model.QuranPageHelper.shouldStopAtPageBoundary(293, 294, autoAdvancePage = true))

        // Auto-fit Mushaf typography ignores Arabic tashkeel marks and shrinks for denser pages
        val diacriticText = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
        val baseCount = com.example.data.model.QuranPageHelper.countVisibleChars(diacriticText)
        assertTrue("Combining marks should not inflate visible char count", baseCount < diacriticText.length)

        val shortPageSp = com.example.data.model.QuranPageHelper.estimateMushafFontSizeSp(
            visibleCharCount = 140,
            availableWidthDp = 340f,
            availableHeightDp = 520f
        )
        val densePageSp = com.example.data.model.QuranPageHelper.estimateMushafFontSizeSp(
            visibleCharCount = 780,
            availableWidthDp = 340f,
            availableHeightDp = 520f
        )
        assertTrue("Dense page should auto-scale smaller than short page", densePageSp < shortPageSp)
        assertTrue("Font size stays within readable bounds", densePageSp in 11f..25f)
    }

    @Test
    fun testSurahStartPagesMapping() {
        val pages = com.example.data.model.QuranMetadata.SURAH_START_PAGES
        assertEquals(114, pages.size)
        assertEquals(1, com.example.data.model.QuranMetadata.startPageForSurah(1))
        assertEquals(2, com.example.data.model.QuranMetadata.startPageForSurah(2))
        assertEquals(293, com.example.data.model.QuranMetadata.startPageForSurah(18))
        assertEquals(305, com.example.data.model.QuranMetadata.startPageForSurah(19))
        assertEquals(604, com.example.data.model.QuranMetadata.startPageForSurah(114))

        for (i in pages.indices) {
            assertTrue("Page ${pages[i]} for surah ${i + 1} must be in 1..604", pages[i] in 1..604)
            if (i > 0) {
                assertTrue(
                    "Surah ${i + 1} start page (${pages[i]}) must be >= surah $i (${pages[i - 1]})",
                    pages[i] >= pages[i - 1]
                )
            }
        }
    }
}
