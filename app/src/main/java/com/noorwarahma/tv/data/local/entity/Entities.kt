package com.noorwarahma.tv.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "QuranSurah")
data class QuranSurahEntity(
    @PrimaryKey val surahNumber: Int,
    val nameAr: String,
    val nameEn: String,
    val englishTranslation: String,
    val revelationType: String,
    val ayahCount: Int,
    val startPage: Int,
    val startJuz: Int
)

@Entity(
    tableName = "QuranAyah",
    indices = [
        Index(value = ["surahNumber"]),
        Index(value = ["pageNumber"]),
        Index(value = ["juzNumber"])
    ]
)
data class QuranAyahEntity(
    @PrimaryKey val globalAyahNumber: Int,
    val surahNumber: Int,
    val ayahNumberInSurah: Int,
    val textUthmani: String,
    val juzNumber: Int,
    val pageNumber: Int,
    val hizbQuarter: Int,
    val textImlaey: String = "",
    val lineStart: Int = 1,
    val lineEnd: Int = 15,
    val tafsirMuyassar: String = "",
    val translationEn: String = ""
)

@Entity(tableName = "QuranSurahProgress")
data class QuranSurahProgressEntity(
    @PrimaryKey val surahNumber: Int,
    val maxAyahRead: Int,
    val updatedAtMillis: Long
)

@Entity(tableName = "QuranBookmark")
data class QuranBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surahNumber: Int,
    val ayahNumberInSurah: Int,
    val pageNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val note: String = "",
    val createdAtMillis: Long
)

@Entity(tableName = "QuranLastRead")
data class QuranLastReadEntity(
    @PrimaryKey val id: Int = 1,
    val surahNumber: Int,
    val ayahNumberInSurah: Int,
    val pageNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "Reciter")
data class ReciterEntity(
    @PrimaryKey val id: String,
    val nameAr: String,
    val nameEn: String,
    val styleAr: String,
    val styleEn: String,
    val baseUrl: String,
    val everyAyahFolder: String = ""
)

@Entity(tableName = "AudioDownload")
data class AudioDownloadEntity(
    @PrimaryKey val key: String, // reciterId_surahNumber
    val reciterId: String,
    val surahNumber: Int,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val status: String, // DOWNLOADING, COMPLETED, FAILED
    val downloadedAtMillis: Long
)

@Entity(tableName = "Dhikr")
data class DhikrEntity(
    @PrimaryKey val id: String,
    val category: String,
    val titleAr: String,
    val titleEn: String,
    val textAr: String,
    val sourceAr: String,
    val sourceEn: String,
    val virtueAr: String,
    val virtueEn: String,
    val repeatCount: Int
)

@Entity(tableName = "Dua")
data class DuaEntity(
    @PrimaryKey val id: String,
    val category: String, // QURANIC, PROPHETIC
    val titleAr: String,
    val titleEn: String,
    val textAr: String,
    val sourceAr: String,
    val sourceEn: String,
    val virtueAr: String,
    val virtueEn: String
)

@Entity(tableName = "Favorite")
data class FavoriteEntity(
    @PrimaryKey val key: String, // type_itemId
    val itemType: String, // SURAH, DHIKR, DUA, LIBRARY
    val itemId: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val createdAtMillis: Long
)

@Entity(tableName = "TasbihSession")
data class TasbihSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dhikrTextAr: String,
    val count: Int,
    val target: Int,
    val dateKey: String, // yyyy-MM-dd
    val updatedAtMillis: Long
)

@Entity(tableName = "PrayerSettings")
data class PrayerSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val cityId: String,
    val cityNameAr: String,
    val cityNameEn: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val calculationMethod: String,
    val asrMadhhab: String,
    val use24HourFormat: Boolean,
    val dstOffsetMinutes: Int,
    val fajrOffsetMin: Int,
    val sunriseOffsetMin: Int,
    val dhuhrOffsetMin: Int,
    val asrOffsetMin: Int,
    val maghribOffsetMin: Int,
    val ishaOffsetMin: Int,
    val gpsConsentGranted: Boolean = false
)

@Entity(tableName = "PrayerNotification")
data class PrayerNotificationEntity(
    @PrimaryKey val prayerKey: String, // fajr, sunrise, dhuhr, asr, maghrib, isha
    val adhanEnabled: Boolean,
    val remind10MinBefore: Boolean,
    val remind5MinBefore: Boolean
)

@Entity(tableName = "AppSettings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val languageCode: String,
    val nightReadingMode: Boolean,
    val quranFontSizeSp: Float,
    val backdropId: String,
    val adhanVolume: Float,
    val quranVolume: Float,
    val selectedMuezzinId: String,
    val selectedReciterId: String,
    val lastReciterPositionMs: Long = 0L,
    val lastReciterSurah: Int = 1,
    val tasbihSoundEnabled: Boolean = true,
    val updatedAtMillis: Long = 0L
)

@Entity(tableName = "IslamicOccasion")
data class IslamicOccasionEntity(
    @PrimaryKey val id: String,
    val hijriMonth: Int,
    val hijriDay: Int,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String
)
