package com.noorwarahma.tv.domain

import com.noorwarahma.tv.data.local.entity.*
import com.noorwarahma.tv.domain.assistant.OfflineIslamicAssistant
import com.noorwarahma.tv.domain.model.AsrMadhhab
import com.noorwarahma.tv.domain.model.AyahRepeatMode
import com.noorwarahma.tv.domain.model.CalculationMethod
import com.noorwarahma.tv.domain.quran.QuranIntegrityValidator
import com.noorwarahma.tv.prayer.PrayerTimesCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranAndDataIntegrityTest {

    @Test
    fun `quran integrity validator verifies full 114 surahs, 6236 ayahs, and 604 pages`() {
        val surahs = mutableListOf<QuranSurahEntity>()
        val ayahs = mutableListOf<QuranAyahEntity>()
        var globalIdx = 1
        for (s in 1..114) {
            val count = if (s < 114) 54 else 134 // 113*54 + 134 = 6236
            val startPage = (((globalIdx - 1) * 604) / 6236) + 1
            surahs += QuranSurahEntity(s, "سورة $s", "Surah $s", "T", "Meccan", count, startPage, 1)
            for (a in 1..count) {
                val g = globalIdx++
                val page = (((g - 1) * 604) / 6236) + 1
                ayahs += QuranAyahEntity(
                    globalAyahNumber = g,
                    surahNumber = s,
                    ayahNumberInSurah = a,
                    textUthmani = "نص آية $a",
                    juzNumber = 1,
                    pageNumber = page,
                    hizbQuarter = 1,
                    textImlaey = "نص اية $a",
                    lineStart = 1,
                    lineEnd = 15,
                    tafsirMuyassar = "تفسير ميسر للآية $a",
                    translationEn = "Translation $a"
                )
            }
        }

        val validReport = QuranIntegrityValidator.validate(surahs, ayahs)
        assertTrue(validReport.isValid)
        assertEquals(114, validReport.surahCount)
        assertEquals(6236, validReport.ayahCount)
        assertEquals(604, validReport.pageCount)

        val brokenSurahReport = QuranIntegrityValidator.validate(surahs.dropLast(1), ayahs)
        assertFalse(brokenSurahReport.isValid)
        assertTrue(brokenSurahReport.errors.isNotEmpty())

        val collapsedPages = ayahs.map { it.copy(pageNumber = 1) }
        val brokenPageReport = QuranIntegrityValidator.validate(surahs, collapsedPages)
        assertFalse(brokenPageReport.isValid)
        assertEquals(1, brokenPageReport.pageCount)
    }

    @Test
    fun `bookmarks, last read, surah progress, repeat mode, notifications, and tasbih state contracts hold`() {
        val lastRead = QuranLastReadEntity(1, 18, 10, 294, "سورة الكهف", "Al-Kahf", 1000L)
        assertEquals(18, lastRead.surahNumber)
        assertEquals(294, lastRead.pageNumber)

        val progress = QuranSurahProgressEntity(surahNumber = 2, maxAyahRead = 143, updatedAtMillis = 1500L)
        val pct = ((progress.maxAyahRead.toFloat() / 286f) * 100f).toInt()
        assertEquals(50, pct)

        val bookmark = QuranBookmarkEntity(
            id = 7L,
            surahNumber = 2,
            ayahNumberInSurah = 255,
            pageNumber = 42,
            surahNameAr = "البقرة",
            surahNameEn = "Al-Baqarah",
            createdAtMillis = 2000L
        )
        assertEquals(255, bookmark.ayahNumberInSurah)
        assertEquals(AyahRepeatMode.SINGLE_AYAH.name, "SINGLE_AYAH")

        val notif = PrayerNotificationEntity("fajr", adhanEnabled = true, remind10MinBefore = true, remind5MinBefore = false)
        assertTrue(notif.adhanEnabled && notif.remind10MinBefore && !notif.remind5MinBefore)

        val session = TasbihSessionEntity(1L, "سُبْحَانَ اللَّهِ", count = 33, target = 33, dateKey = "2026-12-11", updatedAtMillis = 3000L)
        assertEquals(session.count, session.target)
    }

    @Test
    fun `prayer times calculator generates 7-day weekly entries in strictly ascending order`() {
        for (day in 11..17) {
            val entries = PrayerTimesCalculator.calculateForDate(
                year = 2026,
                month = 12,
                day = day,
                latitude = 21.4225,
                longitude = 39.8262,
                timeZoneId = "Asia/Riyadh",
                method = CalculationMethod.UMM_AL_QURA,
                madhhab = AsrMadhhab.SHAFI
            )
            assertEquals(6, entries.size)
            for (i in 0 until entries.lastIndex) {
                assertTrue(entries[i].epochMillis < entries[i + 1].epochMillis)
            }
        }
    }

    @Test
    fun `offline assistant cites verified sources and enforces fatwa boundary`() {
        val surahs = listOf(QuranSurahEntity(2, "سورة البقرة", "Al-Baqarah", "The Cow", "Medinan", 286, 2, 1))
        val ayahs = listOf(
            QuranAyahEntity(
                globalAyahNumber = 262,
                surahNumber = 2,
                ayahNumberInSurah = 255,
                textUthmani = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ",
                juzNumber = 3,
                pageNumber = 42,
                hizbQuarter = 17,
                textImlaey = "الله لا اله الا هو الحي القيوم",
                tafsirMuyassar = "الله الذي لا معبود بحق سواه الحي القيوم",
                translationEn = "Allah - there is no deity except Him, the Ever-Living, the Sustainer."
            )
        )
        val adhkar = listOf(
            DhikrEntity("m1", "MORNING", "سيد الاستغفار", "Sayyid al-Istighfar", "اللهم أنت ربي", "صحيح البخاري", "Bukhari", "فضل عظيم", "Great virtue", 1)
        )
        val duas = emptyList<DuaEntity>()

        val searchRes = OfflineIslamicAssistant.answer("القيوم", surahs, ayahs, adhkar, duas)
        assertTrue(searchRes.citations.isNotEmpty())
        assertTrue(searchRes.citations.first().sourceAr.contains("2:255"))

        val fatwaRes = OfflineIslamicAssistant.answer("ما حكم الربا هل هو حرام", surahs, ayahs, adhkar, duas)
        assertTrue(fatwaRes.answerAr.contains("لا يُصدر هذا المساعد أحكاماً شرعية"))
    }
}
