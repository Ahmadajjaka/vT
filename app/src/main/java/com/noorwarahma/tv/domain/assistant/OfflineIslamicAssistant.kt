package com.noorwarahma.tv.domain.assistant

import com.noorwarahma.tv.data.local.entity.DhikrEntity
import com.noorwarahma.tv.data.local.entity.DuaEntity
import com.noorwarahma.tv.data.local.entity.QuranAyahEntity
import com.noorwarahma.tv.data.local.entity.QuranSurahEntity
import com.noorwarahma.tv.domain.model.AssistantCitation
import com.noorwarahma.tv.domain.model.AssistantResponse

/**
 * Offline-only verified Islamic assistant.
 * Strict epistemic guardrails:
 * 1. Never invents Quran verses or Hadiths.
 * 2. Never issues personal fatwas or unsupported rulings.
 * 3. Only returns direct matches from verified local Quran, Adhkar, and Duas datasets.
 */
object OfflineIslamicAssistant {

    private val fatwaKeywords = listOf(
        "حلال", "حرام", "فتوى", "يجوز", "لا يجوز", "طلاق", "ميراث", "ربا", "حكم",
        "halal", "haram", "fatwa", "permissible", "divorce", "inheritance", "ruling"
    )

    fun answer(
        rawQuery: String,
        surahs: List<QuranSurahEntity>,
        ayahs: List<QuranAyahEntity>,
        adhkar: List<DhikrEntity>,
        duas: List<DuaEntity>
    ): AssistantResponse {
        val query = rawQuery.trim()
        val boundaryAr = "تنبيه معرفي: هذا المساعد يعمل محلياً دون اتصال بالإنترنت للبحث في النصوص الموثقة داخل التطبيق فقط، ولا يُصدر فتاوى ولا ينشئ آيات أو أحاديث."
        val boundaryEn = "Knowledge Notice: This offline assistant searches verified texts stored locally inside the app only. It does not issue fatwas or generate religious texts."

        if (query.isBlank()) {
            return AssistantResponse(
                query = query,
                answerAr = "اكتب كلمة أو آية أو ذكراً للبحث داخل المصحف والأذكار والأدعية الموثقة.",
                answerEn = "Enter a keyword, verse, or dhikr to search verified Quran, Adhkar, and Duas locally.",
                citations = emptyList(),
                knowledgeBoundaryNoteAr = boundaryAr,
                knowledgeBoundaryNoteEn = boundaryEn
            )
        }

        val normalizedQuery = normalizeArabic(query.lowercase())
        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.length >= 2 }
        val surahMap = surahs.associateBy { it.surahNumber }
        val citations = mutableListOf<ScoredCitation>()

        // 1. Search Surah names
        for (surah in surahs) {
            val haystack = normalizeArabic("${surah.nameAr} ${surah.nameEn} ${surah.englishTranslation}".lowercase())
            val score = scoreMatch(haystack, normalizedQuery, tokens)
            if (score > 0) {
                citations += ScoredCitation(
                    score = score + 3,
                    citation = AssistantCitation(
                        titleAr = "سورة ${surah.nameAr}",
                        titleEn = "Surah ${surah.nameEn}",
                        excerptAr = "سورة رقم ${surah.surahNumber} · عدد الآيات ${surah.ayahCount}",
                        sourceAr = "القرآن الكريم — سورة ${surah.nameAr}",
                        sourceEn = "Holy Quran — Surah ${surah.nameEn}",
                        targetRoute = "quran_reader/${surah.surahNumber}"
                    )
                )
            }
        }

        // 2. Search verified Quran ayahs
        for (ayah in ayahs) {
            val normText = normalizeArabic(ayah.textUthmani)
            val score = scoreMatch(normText, normalizedQuery, tokens)
            if (score > 0) {
                val surah = surahMap[ayah.surahNumber]
                citations += ScoredCitation(
                    score = score,
                    citation = AssistantCitation(
                        titleAr = "سورة ${surah?.nameAr ?: ayah.surahNumber} — الآية ${ayah.ayahNumberInSurah}",
                        titleEn = "Surah ${surah?.nameEn ?: ayah.surahNumber} : ${ayah.ayahNumberInSurah}",
                        excerptAr = ayah.textUthmani,
                        sourceAr = "القرآن الكريم (${ayah.surahNumber}:${ayah.ayahNumberInSurah})",
                        sourceEn = "Holy Quran (${ayah.surahNumber}:${ayah.ayahNumberInSurah})",
                        targetRoute = "quran_reader/${ayah.surahNumber}"
                    )
                )
            }
        }

        // 3. Search verified Adhkar
        for (dhikr in adhkar) {
            val haystack = normalizeArabic("${dhikr.titleAr} ${dhikr.titleEn} ${dhikr.textAr} ${dhikr.virtueAr}".lowercase())
            val score = scoreMatch(haystack, normalizedQuery, tokens)
            if (score > 0) {
                citations += ScoredCitation(
                    score = score + 2,
                    citation = AssistantCitation(
                        titleAr = dhikr.titleAr,
                        titleEn = dhikr.titleEn,
                        excerptAr = dhikr.textAr,
                        sourceAr = dhikr.sourceAr,
                        sourceEn = dhikr.sourceEn,
                        targetRoute = "adhkar"
                    )
                )
            }
        }

        // 4. Search verified Duas
        for (dua in duas) {
            val haystack = normalizeArabic("${dua.titleAr} ${dua.titleEn} ${dua.textAr}".lowercase())
            val score = scoreMatch(haystack, normalizedQuery, tokens)
            if (score > 0) {
                citations += ScoredCitation(
                    score = score + 2,
                    citation = AssistantCitation(
                        titleAr = dua.titleAr,
                        titleEn = dua.titleEn,
                        excerptAr = dua.textAr,
                        sourceAr = dua.sourceAr,
                        sourceEn = dua.sourceEn,
                        targetRoute = "duas"
                    )
                )
            }
        }

        val topCitations = citations.sortedByDescending { it.score }.take(8).map { it.citation }
        val isFatwaQuestion = fatwaKeywords.any { normalizedQuery.contains(normalizeArabic(it)) }

        return when {
            isFatwaQuestion -> AssistantResponse(
                query = query,
                answerAr = "لا يُصدر هذا المساعد أحكاماً شرعية أو فتاوى دون مصدر فقهي معتمد. يُنصح بالرجوع إلى أهل العلم والهيئات الشرعية الموثوقة. أدناه أقرب النصوص الموثقة المرتبطة بكلمات بحثك:",
                answerEn = "This assistant does not issue religious rulings or fatwas. Please consult qualified scholars for rulings. Below are related verified texts stored in the app:",
                citations = topCitations,
                knowledgeBoundaryNoteAr = boundaryAr,
                knowledgeBoundaryNoteEn = boundaryEn
            )
            topCitations.isEmpty() -> AssistantResponse(
                query = query,
                answerAr = "لم يُعثر على نص مطابق في قاعدة البيانات المحلية الموثقة. جرّب البحث باسم سورة (مثل الكهف أو الكرسي) أو بذكر (الصباح، الاستغفار، النوم).",
                answerEn = "No exact match was found in the local verified database. Try searching a surah name or dhikr keyword.",
                citations = emptyList(),
                knowledgeBoundaryNoteAr = boundaryAr,
                knowledgeBoundaryNoteEn = boundaryEn
            )
            else -> AssistantResponse(
                query = query,
                answerAr = "تم العثور على ${topCitations.size} نتيجة موثقة من القرآن الكريم والأذكار والأدعية المحفوظة محلياً:",
                answerEn = "Found ${topCitations.size} verified local matches from the Quran, Adhkar, and Duas:",
                citations = topCitations,
                knowledgeBoundaryNoteAr = boundaryAr,
                knowledgeBoundaryNoteEn = boundaryEn
            )
        }
    }

    private fun scoreMatch(haystack: String, fullQuery: String, tokens: List<String>): Int {
        var score = 0
        if (haystack.contains(fullQuery)) score += 10
        for (token in tokens) {
            if (haystack.contains(token)) score += 3
        }
        return score
    }

    fun normalizeArabic(input: String): String {
        return input
            .replace(Regex("[\u064B-\u065F\u0670\u06D6-\u06ED]"), "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .trim()
    }

    private data class ScoredCitation(val score: Int, val citation: AssistantCitation)
}
