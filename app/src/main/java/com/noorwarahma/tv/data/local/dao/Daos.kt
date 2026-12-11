package com.noorwarahma.tv.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.noorwarahma.tv.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {
    @Query("SELECT * FROM QuranSurah ORDER BY surahNumber ASC")
    fun observeSurahs(): Flow<List<QuranSurahEntity>>

    @Query("SELECT * FROM QuranSurah ORDER BY surahNumber ASC")
    suspend fun getAllSurahsSync(): List<QuranSurahEntity>

    @Query("SELECT COUNT(*) FROM QuranSurah")
    suspend fun getSurahCount(): Int

    @Query("SELECT * FROM QuranAyah WHERE surahNumber = :surahNumber ORDER BY ayahNumberInSurah ASC")
    fun observeAyahsBySurah(surahNumber: Int): Flow<List<QuranAyahEntity>>

    @Query("SELECT * FROM QuranAyah WHERE pageNumber = :pageNumber ORDER BY globalAyahNumber ASC")
    fun observeAyahsByPage(pageNumber: Int): Flow<List<QuranAyahEntity>>

    @Query("SELECT * FROM QuranAyah ORDER BY globalAyahNumber ASC")
    suspend fun getAllAyahsSync(): List<QuranAyahEntity>

    @Query("SELECT * FROM QuranAyah WHERE globalAyahNumber = 1 LIMIT 1")
    suspend fun getSampleAyah(): QuranAyahEntity?

    @Query("SELECT * FROM QuranAyah WHERE surahNumber = :surahNumber AND ayahNumberInSurah = :ayahNumberInSurah LIMIT 1")
    suspend fun getAyah(surahNumber: Int, ayahNumberInSurah: Int): QuranAyahEntity?

    @Query("SELECT * FROM QuranAyah WHERE globalAyahNumber >= :startGlobal AND globalAyahNumber <= :endGlobal ORDER BY globalAyahNumber ASC")
    suspend fun getAyahsInGlobalRange(startGlobal: Int, endGlobal: Int): List<QuranAyahEntity>

    @Query("SELECT * FROM QuranAyah WHERE juzNumber = :juzNumber ORDER BY globalAyahNumber ASC LIMIT 1")
    suspend fun getFirstAyahOfJuz(juzNumber: Int): QuranAyahEntity?

    @Query("SELECT * FROM QuranAyah WHERE hizbQuarter = :hizbQuarter ORDER BY globalAyahNumber ASC LIMIT 1")
    suspend fun getFirstAyahOfHizb(hizbQuarter: Int): QuranAyahEntity?

    @Query("SELECT * FROM QuranAyah WHERE textImlaey LIKE '%' || :query || '%' ORDER BY globalAyahNumber ASC LIMIT 40")
    suspend fun searchAyahsByImlaey(query: String): List<QuranAyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<QuranSurahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<QuranAyahEntity>)

    @Query("SELECT * FROM QuranBookmark ORDER BY createdAtMillis DESC")
    fun observeBookmarks(): Flow<List<QuranBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: QuranBookmarkEntity)

    @Query("DELETE FROM QuranBookmark WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("SELECT * FROM QuranLastRead WHERE id = 1")
    fun observeLastRead(): Flow<QuranLastReadEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLastRead(lastRead: QuranLastReadEntity)

    @Query("SELECT * FROM QuranSurahProgress")
    fun observeSurahProgress(): Flow<List<QuranSurahProgressEntity>>

    @Query("SELECT * FROM QuranSurahProgress WHERE surahNumber = :surahNumber LIMIT 1")
    suspend fun getSurahProgressSync(surahNumber: Int): QuranSurahProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSurahProgress(progress: QuranSurahProgressEntity)
}

@Dao
interface AudioDao {
    @Query("SELECT * FROM Reciter")
    fun observeReciters(): Flow<List<ReciterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReciters(reciters: List<ReciterEntity>)

    @Query("SELECT * FROM AudioDownload ORDER BY downloadedAtMillis DESC")
    fun observeDownloads(): Flow<List<AudioDownloadEntity>>

    @Query("SELECT * FROM AudioDownload WHERE key = :key")
    suspend fun getDownload(key: String): AudioDownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(download: AudioDownloadEntity)

    @Query("DELETE FROM AudioDownload WHERE key = :key")
    suspend fun deleteDownload(key: String)
}

@Dao
interface AdhkarDuaDao {
    @Query("SELECT * FROM Dhikr")
    fun observeAdhkar(): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM Dhikr")
    suspend fun getAllAdhkarSync(): List<DhikrEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdhkar(items: List<DhikrEntity>)

    @Query("SELECT * FROM Dua")
    fun observeDuas(): Flow<List<DuaEntity>>

    @Query("SELECT * FROM Dua")
    suspend fun getAllDuasSync(): List<DuaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDuas(items: List<DuaEntity>)

    @Query("SELECT * FROM IslamicOccasion ORDER BY hijriMonth ASC, hijriDay ASC")
    fun observeOccasions(): Flow<List<IslamicOccasionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOccasions(items: List<IslamicOccasionEntity>)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM Favorite ORDER BY createdAtMillis DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM Favorite WHERE key = :key")
    suspend fun deleteFavorite(key: String)
}

@Dao
interface TasbihDao {
    @Query("SELECT * FROM TasbihSession ORDER BY updatedAtMillis DESC")
    fun observeSessions(): Flow<List<TasbihSessionEntity>>

    @Query("SELECT COALESCE(SUM(count), 0) FROM TasbihSession WHERE dateKey = :dateKey")
    fun observeDailyTotal(dateKey: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(count), 0) FROM TasbihSession")
    fun observeLifetimeTotal(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: TasbihSessionEntity)

    @Query("DELETE FROM TasbihSession")
    suspend fun clearSessions()
}

@Dao
interface PrayerDao {
    @Query("SELECT * FROM PrayerSettings WHERE id = 1")
    fun observePrayerSettings(): Flow<PrayerSettingsEntity?>

    @Query("SELECT * FROM PrayerSettings WHERE id = 1")
    suspend fun getPrayerSettingsSync(): PrayerSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerSettings(settings: PrayerSettingsEntity)

    @Query("SELECT * FROM PrayerNotification")
    fun observeNotifications(): Flow<List<PrayerNotificationEntity>>

    @Query("SELECT * FROM PrayerNotification")
    suspend fun getNotificationsSync(): List<PrayerNotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotifications(items: List<PrayerNotificationEntity>)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM AppSettings WHERE id = 1")
    fun observeAppSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM AppSettings WHERE id = 1")
    suspend fun getAppSettingsSync(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppSettings(settings: AppSettingsEntity)
}
