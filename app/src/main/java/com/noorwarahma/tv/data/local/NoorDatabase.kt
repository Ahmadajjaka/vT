package com.noorwarahma.tv.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.noorwarahma.tv.data.local.dao.*
import com.noorwarahma.tv.data.local.entity.*

@Database(
    entities = [
        QuranSurahEntity::class,
        QuranAyahEntity::class,
        QuranBookmarkEntity::class,
        QuranLastReadEntity::class,
        ReciterEntity::class,
        AudioDownloadEntity::class,
        DhikrEntity::class,
        DuaEntity::class,
        FavoriteEntity::class,
        TasbihSessionEntity::class,
        PrayerSettingsEntity::class,
        PrayerNotificationEntity::class,
        AppSettingsEntity::class,
        IslamicOccasionEntity::class,
        QuranSurahProgressEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class NoorDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
    abstract fun audioDao(): AudioDao
    abstract fun adhkarDuaDao(): AdhkarDuaDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun tasbihDao(): TasbihDao
    abstract fun prayerDao(): PrayerDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE PrayerSettings ADD COLUMN gpsConsentGranted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE AppSettings ADD COLUMN tasbihSoundEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE QuranAyah ADD COLUMN textImlaey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE QuranAyah ADD COLUMN lineStart INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE QuranAyah ADD COLUMN lineEnd INTEGER NOT NULL DEFAULT 15")
                db.execSQL("ALTER TABLE QuranAyah ADD COLUMN tafsirMuyassar TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE QuranAyah ADD COLUMN translationEn TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE Reciter ADD COLUMN everyAyahFolder TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS QuranSurahProgress (" +
                        "surahNumber INTEGER NOT NULL PRIMARY KEY, " +
                        "maxAyahRead INTEGER NOT NULL, " +
                        "updatedAtMillis INTEGER NOT NULL)"
                )
            }
        }

        @Volatile
        private var INSTANCE: NoorDatabase? = null

        fun getInstance(context: Context): NoorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoorDatabase::class.java,
                    "noor_wa_rahma_tv.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
