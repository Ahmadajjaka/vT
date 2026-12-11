package com.noorwarahma.tv.domain.quran

import com.noorwarahma.tv.data.local.entity.QuranAyahEntity
import com.noorwarahma.tv.data.local.entity.QuranSurahEntity
import com.noorwarahma.tv.domain.model.QuranVerificationReport

object QuranIntegrityValidator {
    const val EXPECTED_SURAH_COUNT = 114
    const val EXPECTED_AYAH_COUNT = 6236
    const val EXPECTED_PAGE_COUNT = 604

    fun validate(surahs: List<QuranSurahEntity>, ayahs: List<QuranAyahEntity>): QuranVerificationReport {
        val errors = mutableListOf<String>()

        if (surahs.size != EXPECTED_SURAH_COUNT) {
            errors += "Expected $EXPECTED_SURAH_COUNT surahs, found ${surahs.size}"
        }
        val sortedSurahs = surahs.sortedBy { it.surahNumber }
        sortedSurahs.forEachIndexed { idx, surah ->
            if (surah.surahNumber != idx + 1) {
                errors += "Surah sequence mismatch at index $idx: got ${surah.surahNumber}"
            }
        }

        if (ayahs.size != EXPECTED_AYAH_COUNT) {
            errors += "Expected $EXPECTED_AYAH_COUNT ayahs, found ${ayahs.size}"
        }

        val pageSet = HashSet<Int>(EXPECTED_PAGE_COUNT)
        val grouped = ayahs.groupBy { it.surahNumber }
        for (surah in sortedSurahs) {
            val list = grouped[surah.surahNumber].orEmpty().sortedBy { it.ayahNumberInSurah }
            if (list.size != surah.ayahCount) {
                errors += "Surah ${surah.surahNumber} ayah count mismatch: expected ${surah.ayahCount}, found ${list.size}"
            }
            list.forEachIndexed { idx, ayah ->
                if (ayah.ayahNumberInSurah != idx + 1) {
                    errors += "Surah ${surah.surahNumber} ayah order mismatch at ${ayah.ayahNumberInSurah}"
                }
                if (ayah.textUthmani.isBlank()) {
                    errors += "Blank ayah text at ${surah.surahNumber}:${ayah.ayahNumberInSurah}"
                }
                if (ayah.pageNumber !in 1..EXPECTED_PAGE_COUNT) {
                    errors += "Invalid page number ${ayah.pageNumber} at ${surah.surahNumber}:${ayah.ayahNumberInSurah}"
                } else {
                    pageSet += ayah.pageNumber
                }
            }
        }

        if (ayahs.size == EXPECTED_AYAH_COUNT && pageSet.size != EXPECTED_PAGE_COUNT) {
            errors += "Expected $EXPECTED_PAGE_COUNT pages, found ${pageSet.size}"
        }

        return QuranVerificationReport(
            isValid = errors.isEmpty(),
            surahCount = surahs.size,
            ayahCount = ayahs.size,
            pageCount = pageSet.size,
            errors = errors
        )
    }
}
