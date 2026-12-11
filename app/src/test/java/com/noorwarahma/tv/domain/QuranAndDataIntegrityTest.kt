package com.noorwarahma.tv.domain

import com.noorwarahma.tv.data.local.entity.*
import com.noorwarahma.tv.domain.assistant.OfflineIslamicAssistant
import com.noorwarahma.tv.domain.quran.QuranIntegrityValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranAndDataIntegrityTest {

    @Test
    fun `quran integrity validator verifies full 114 surahs and 6236 ayahs`() {
        val surahs = mutableListOf<QuranSurahEntity>()
        val ayahs = mutableListOf<QuranAyahEntity>()
        var globalIdx = 1
        for (s in 1..114) {
            val count = if (s < 114) 54 else 134 // 113*54 + 134 = 6236
            surahs += QuranSurahEntity(s, "سورة $s", "Surah $s", "T", "Meccan", count, 1, 1)
            for (a in 1..count) {
                ayahs += QuranAyahEntity(globalIdx++, s, a, "نص آية $a", 1, 1, 1)
            }
        }

        val validReport = QuranIntegrityValidator.validate(surahs, ayahs)
        assertTrue(validReport.isValid)
        assertEquals(114, validReport.surahCount)
        assertEquals(6236, validReport.ayahCount)

        val brokenReport = QuranIntegrityValidator.validate(surahs.dropLast(1), ayahs)
        assertFalse(brokenReport.isValid)
        assertTrue(brokenReport.errors.isNotEmpty())
    }

    @Test
    fun `bookmarks, last read, notifications, and tasbih state contracts hold`() {
        val lastRead = QuranLastReadEntity(1, 18, 10, 294, "سورة الكهف", "Al-Kahf", 1000L)
        assertEquals(18, lastRead.surahNumber)
        assertEquals(294, lastRead.pageNumber)

        val bookmark = QuranBookmarkEntity(id = 7L, surahNumber = 2, ayahNumberInSurah = 255, pageNumber = 42, surahNameAr = "البقرة", surahNameEn = "Al-Baqarah", createdAtMillis = 2000L)
        assertEquals(255, bookmark.ayahNumberInSurah)

        val notif = PrayerNotificationEntity("fajr", adhanEnabled = true, remind10MinBefore = true, remind5MinBefore = false)
        assertTrue(notif.adhanEnabled && notif.remind10MinBefore && !notif.remind5MinBefore)

        val session = TasbihSessionEntity(1L, "سُبْحَانَ اللَّهِ", count = 33, target = 33, dateKey = "2026-12-11", updatedAtMillis = 3000L)
        assertEquals(session.count, session.target)
    }

    @Test
    fun `offline assistant cites verified sources and enforces fatwa boundary`() {
        val surahs = listOf(QuranSurahEntity(2, "سورة البقرة", "Al-Baqarah", "The Cow", "Medinan", 286, 2, 1))
        val ayahs = listOf(QuranAyahEntity(262, 2, 255, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ", 3, 42, 17))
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
