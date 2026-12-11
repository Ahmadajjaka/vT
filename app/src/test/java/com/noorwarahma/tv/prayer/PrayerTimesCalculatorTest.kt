package com.noorwarahma.tv.prayer

import com.noorwarahma.tv.domain.model.AsrMadhhab
import com.noorwarahma.tv.domain.model.CalculationMethod
import com.noorwarahma.tv.domain.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTimesCalculatorTest {

    @Test
    fun `makkah umm al qura produces ordered daily prayer schedule`() {
        val entries = PrayerTimesCalculator.calculateForDate(
            year = 2026,
            month = 12,
            day = 11,
            latitude = 21.4225,
            longitude = 39.8262,
            timeZoneId = "Asia/Riyadh",
            method = CalculationMethod.UMM_AL_QURA,
            madhhab = AsrMadhhab.SHAFI,
            use24HourFormat = true
        )

        assertEquals(6, entries.size)
        for (i in 0 until entries.lastIndex) {
            assertTrue(
                "Expected ${entries[i].type} before ${entries[i + 1].type}",
                entries[i].epochMillis < entries[i + 1].epochMillis
            )
        }
        // Umm al-Qura non-Ramadan Isha is exactly 90 minutes after Maghrib
        val maghrib = entries.first { it.type == PrayerType.MAGHRIB }
        val isha = entries.first { it.type == PrayerType.ISHA }
        assertEquals(90L * 60_000L, isha.epochMillis - maghrib.epochMillis)
    }

    @Test
    fun `hanafi asr is strictly later than shafi asr`() {
        val shafi = PrayerTimesCalculator.calculateForDate(
            2026, 6, 15, 30.0444, 31.2357, "Africa/Cairo",
            CalculationMethod.EGYPTIAN, AsrMadhhab.SHAFI
        ).first { it.type == PrayerType.ASR }

        val hanafi = PrayerTimesCalculator.calculateForDate(
            2026, 6, 15, 30.0444, 31.2357, "Africa/Cairo",
            CalculationMethod.EGYPTIAN, AsrMadhhab.HANAFI
        ).first { it.type == PrayerType.ASR }

        assertTrue("Hanafi Asr should be later than Shafi Asr", hanafi.epochMillis > shafi.epochMillis)
    }

    @Test
    fun `manual offsets shift prayer timestamps accurately`() {
        val base = PrayerTimesCalculator.calculateForDate(
            2026, 12, 11, 24.7136, 46.6753, "Asia/Riyadh",
            CalculationMethod.UMM_AL_QURA, AsrMadhhab.SHAFI
        )
        val shifted = PrayerTimesCalculator.calculateForDate(
            2026, 12, 11, 24.7136, 46.6753, "Asia/Riyadh",
            CalculationMethod.UMM_AL_QURA, AsrMadhhab.SHAFI,
            offsets = PrayerOffsets(fajrMin = 5, maghribMin = -3)
        )

        val fajrDiff = shifted.first { it.type == PrayerType.FAJR }.epochMillis -
            base.first { it.type == PrayerType.FAJR }.epochMillis
        val maghribDiff = shifted.first { it.type == PrayerType.MAGHRIB }.epochMillis -
            base.first { it.type == PrayerType.MAGHRIB }.epochMillis

        assertEquals(5L * 60_000L, fajrDiff)
        assertEquals(-3L * 60_000L, maghribDiff)
    }

    @Test
    fun `countdown resolves next prayer and rolls over after isha`() {
        val today = PrayerTimesCalculator.calculateForDate(
            2026, 12, 11, 21.4225, 39.8262, "Asia/Riyadh",
            CalculationMethod.UMM_AL_QURA, AsrMadhhab.SHAFI
        )
        val tomorrow = PrayerTimesCalculator.calculateForDate(
            2026, 12, 12, 21.4225, 39.8262, "Asia/Riyadh",
            CalculationMethod.UMM_AL_QURA, AsrMadhhab.SHAFI
        )

        val isha = today.first { it.type == PrayerType.ISHA }
        val afterIsha = isha.epochMillis + 60_000L

        val (nextPrayer, countdown) = PrayerTimesCalculator.resolveNextPrayerAndCountdown(afterIsha, today, tomorrow)
        assertNotNull(nextPrayer)
        assertEquals(PrayerType.FAJR, nextPrayer?.type)
        assertTrue(countdown > 0L)
        assertEquals("01:02:03", PrayerTimesCalculator.formatCountdown(3723_000L))
    }

    @Test
    fun `hijri converter produces valid month and year`() {
        val hijri = HijriDateConverter.fromGregorian(2026, 12, 11)
        assertTrue(hijri.month in 1..12)
        assertTrue(hijri.day in 1..30)
        assertTrue(hijri.year >= 1447)
    }
}
