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
}
