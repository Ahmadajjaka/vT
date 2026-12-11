package com.noorwarahma.tv.domain.model

enum class AppLanguage(val code: String) {
    ARABIC("ar"),
    ENGLISH("en")
}

enum class PrayerType(val key: String, val nameAr: String, val nameEn: String) {
    FAJR("fajr", "الفجر", "Fajr"),
    SUNRISE("sunrise", "الشروق", "Sunrise"),
    DHUHR("dhuhr", "الظهر", "Dhuhr"),
    ASR("asr", "العصر", "Asr"),
    MAGHRIB("maghrib", "المغرب", "Maghrib"),
    ISHA("isha", "العشاء", "Isha")
}

enum class CalculationMethod(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutesAfterMaghrib: Int?
) {
    UMM_AL_QURA("UMM_AL_QURA", "أم القرى (مكة المكرمة)", "Umm al-Qura (Makkah)", 18.5, null, 90),
    MWL("MWL", "رابطة العالم الإسلامي", "Muslim World League", 18.0, 17.0, null),
    EGYPTIAN("EGYPTIAN", "الهيئة المصرية العامة للمساحة", "Egyptian General Authority", 19.5, 17.5, null),
    ISNA("ISNA", "الجمعية الإسلامية بأمريكا الشمالية", "ISNA (North America)", 15.0, 15.0, null),
    KARACHI("KARACHI", "جامعة العلوم الإسلامية بكراتشي", "University of Karachi", 18.0, 18.0, null)
}

enum class AsrMadhhab(val id: String, val nameAr: String, val nameEn: String, val shadowFactor: Int) {
    SHAFI("SHAFI", "الجمهور (الشافعي والمالكي والحنبلي)", "Standard (Shafi, Maliki, Hanbali)", 1),
    HANAFI("HANAFI", "المذهب الحنفي", "Hanafi", 2)
}

enum class MuezzinPreset(val id: String, val nameAr: String, val nameEn: String, val rawResName: String) {
    MAKKAH("makkah", "أذان المسجد الحرام — مكة", "Makkah Grand Mosque Adhan", "adhan_makkah"),
    MADINAH("madinah", "أذان المسجد النبوي — المدينة", "Madinah Prophet's Mosque Adhan", "adhan_madinah"),
    QUDS("quds", "أذان المسجد الأقصى", "Al-Aqsa Mosque Adhan", "adhan_quds")
}

data class CityLocation(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val countryAr: String,
    val countryEn: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

data class PrayerTimeEntry(
    val type: PrayerType,
    val epochMillis: Long,
    val formattedTime: String,
    val isNext: Boolean = false
)

data class DailyPrayerSchedule(
    val cityDisplayName: String,
    val methodDisplayName: String,
    val lastCalculatedMillis: Long,
    val entries: List<PrayerTimeEntry>,
    val nextPrayer: PrayerTimeEntry?,
    val countdownMillis: Long
)

data class HijriDateInfo(
    val day: Int,
    val month: Int,
    val year: Int,
    val monthNameAr: String,
    val monthNameEn: String,
    val formattedAr: String,
    val formattedEn: String
)

data class QiblaResult(
    val bearingDegrees: Double,
    val distanceKm: Double,
    val cardinalAr: String,
    val cardinalEn: String,
    val isTvSensorSupported: Boolean
)

enum class AyahRepeatMode(val labelAr: String, val labelEn: String) {
    OFF("بدون تكرار", "Repeat: Off"),
    SINGLE_AYAH("تكرار الآية", "Repeat Ayah"),
    RANGE("تكرار المقطع", "Repeat Range")
}

data class QuranVerificationReport(
    val isValid: Boolean,
    val surahCount: Int,
    val ayahCount: Int,
    val pageCount: Int = 604,
    val errors: List<String>
)

data class AssistantResponse(
    val query: String,
    val answerAr: String,
    val answerEn: String,
    val citations: List<AssistantCitation>,
    val knowledgeBoundaryNoteAr: String,
    val knowledgeBoundaryNoteEn: String
)

data class AssistantCitation(
    val titleAr: String,
    val titleEn: String,
    val excerptAr: String,
    val sourceAr: String,
    val sourceEn: String,
    val targetRoute: String? = null
)
