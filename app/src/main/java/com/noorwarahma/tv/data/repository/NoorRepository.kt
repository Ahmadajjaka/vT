package com.noorwarahma.tv.data.repository

import android.content.Context
import com.noorwarahma.tv.data.local.NoorDatabase
import com.noorwarahma.tv.data.local.UserPreferencesStore
import com.noorwarahma.tv.data.local.entity.*
import com.noorwarahma.tv.domain.model.*
import com.noorwarahma.tv.domain.quran.QuranIntegrityValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class SalawatItem(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val textAr: String,
    val sourceAr: String,
    val sourceEn: String
)

class NoorRepository(
    private val context: Context,
    private val db: NoorDatabase,
    val prefs: UserPreferencesStore
) {
    private val quranDao = db.quranDao()
    private val audioDao = db.audioDao()
    private val adhkarDuaDao = db.adhkarDuaDao()
    private val favoriteDao = db.favoriteDao()
    private val tasbihDao = db.tasbihDao()
    private val prayerDao = db.prayerDao()
    private val settingsDao = db.settingsDao()

    var cities: List<CityLocation> = emptyList()
        private set
    var salawatList: List<SalawatItem> = emptyList()
        private set
    var verificationReport: QuranVerificationReport? = null
        private set

    fun observeSurahs(): Flow<List<QuranSurahEntity>> = quranDao.observeSurahs()
    fun observeAyahsBySurah(surahNumber: Int): Flow<List<QuranAyahEntity>> = quranDao.observeAyahsBySurah(surahNumber)
    fun observeAyahsByPage(pageNumber: Int): Flow<List<QuranAyahEntity>> = quranDao.observeAyahsByPage(pageNumber)
    fun observeSurahProgress(): Flow<List<QuranSurahProgressEntity>> = quranDao.observeSurahProgress()
    fun observeBookmarks(): Flow<List<QuranBookmarkEntity>> = quranDao.observeBookmarks()
    fun observeLastRead(): Flow<QuranLastReadEntity?> = quranDao.observeLastRead()
    fun observeReciters(): Flow<List<ReciterEntity>> = audioDao.observeReciters()
    fun observeDownloads(): Flow<List<AudioDownloadEntity>> = audioDao.observeDownloads()
    fun observeAdhkar(): Flow<List<DhikrEntity>> = adhkarDuaDao.observeAdhkar()
    fun observeDuas(): Flow<List<DuaEntity>> = adhkarDuaDao.observeDuas()
    fun observeOccasions(): Flow<List<IslamicOccasionEntity>> = adhkarDuaDao.observeOccasions()
    fun observeFavorites(): Flow<List<FavoriteEntity>> = favoriteDao.observeFavorites()
    fun observeTasbihSessions(): Flow<List<TasbihSessionEntity>> = tasbihDao.observeSessions()
    fun observeDailyTasbihTotal(dateKey: String): Flow<Int> = tasbihDao.observeDailyTotal(dateKey)
    fun observeLifetimeTasbihTotal(): Flow<Int> = tasbihDao.observeLifetimeTotal()
    fun observePrayerSettings(): Flow<PrayerSettingsEntity?> = prayerDao.observePrayerSettings()
    fun observePrayerNotifications(): Flow<List<PrayerNotificationEntity>> = prayerDao.observeNotifications()
    fun observeAppSettings(): Flow<AppSettingsEntity?> = settingsDao.observeAppSettings()

    suspend fun initializeOfflineDataIfNeeded() = withContext(Dispatchers.IO) {
        loadStaticIslamicMetadata()

        if (prayerDao.getPrayerSettingsSync() == null) {
            val makkah = cities.firstOrNull { it.id == "makkah" } ?: CityLocation(
                id = "makkah",
                nameAr = "مكة المكرمة",
                nameEn = "Makkah",
                countryAr = "السعودية",
                countryEn = "Saudi Arabia",
                latitude = 21.4225,
                longitude = 39.8262,
                timeZoneId = "Asia/Riyadh"
            )
            prayerDao.upsertPrayerSettings(
                PrayerSettingsEntity(
                    cityId = makkah.id,
                    cityNameAr = makkah.nameAr,
                    cityNameEn = makkah.nameEn,
                    latitude = makkah.latitude,
                    longitude = makkah.longitude,
                    timeZoneId = makkah.timeZoneId,
                    calculationMethod = CalculationMethod.UMM_AL_QURA.id,
                    asrMadhhab = AsrMadhhab.SHAFI.id,
                    use24HourFormat = false,
                    dstOffsetMinutes = 0,
                    fajrOffsetMin = 0,
                    sunriseOffsetMin = 0,
                    dhuhrOffsetMin = 0,
                    asrOffsetMin = 0,
                    maghribOffsetMin = 0,
                    ishaOffsetMin = 0
                )
            )
        }

        if (prayerDao.getNotificationsSync().isEmpty()) {
            prayerDao.upsertNotifications(
                PrayerType.entries.map {
                    PrayerNotificationEntity(
                        prayerKey = it.key,
                        adhanEnabled = it != PrayerType.SUNRISE,
                        remind10MinBefore = it != PrayerType.SUNRISE,
                        remind5MinBefore = false
                    )
                }
            )
        }

        if (settingsDao.getAppSettingsSync() == null) {
            settingsDao.upsertAppSettings(
                AppSettingsEntity(
                    languageCode = "ar",
                    nightReadingMode = false,
                    quranFontSizeSp = 30f,
                    backdropId = "mosque_night",
                    adhanVolume = 0.85f,
                    quranVolume = 0.90f,
                    selectedMuezzinId = MuezzinPreset.MAKKAH.id,
                    selectedReciterId = "alafasy"
                )
            )
        }

        val needsSeed = quranDao.getSurahCount() < QuranIntegrityValidator.EXPECTED_SURAH_COUNT ||
            quranDao.getSampleAyah()?.tafsirMuyassar.isNullOrBlank()
        if (needsSeed) {
            seedQuranFromAssets()
        } else {
            verificationReport = QuranIntegrityValidator.validate(
                quranDao.getAllSurahsSync(),
                quranDao.getAllAyahsSync()
            )
        }
    }

    private suspend fun loadStaticIslamicMetadata() {
        val raw = context.assets.open("islamic_content.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)

        val cityArray = root.getJSONArray("cities")
        val loadedCities = mutableListOf<CityLocation>()
        for (i in 0 until cityArray.length()) {
            val c = cityArray.getJSONObject(i)
            loadedCities += CityLocation(
                id = c.getString("id"),
                nameAr = c.getString("nameAr"),
                nameEn = c.getString("nameEn"),
                countryAr = c.getString("countryAr"),
                countryEn = c.getString("countryEn"),
                latitude = c.getDouble("lat"),
                longitude = c.getDouble("lng"),
                timeZoneId = c.getString("tz")
            )
        }
        cities = loadedCities

        val salawatArray = root.getJSONArray("salawat")
        val loadedSalawat = mutableListOf<SalawatItem>()
        for (i in 0 until salawatArray.length()) {
            val s = salawatArray.getJSONObject(i)
            loadedSalawat += SalawatItem(
                id = s.getString("id"),
                titleAr = s.getString("titleAr"),
                titleEn = s.getString("titleEn"),
                textAr = s.getString("textAr"),
                sourceAr = s.getString("sourceAr"),
                sourceEn = s.getString("sourceEn")
            )
        }
        salawatList = loadedSalawat

        val adhkarArr = root.getJSONArray("adhkar")
        val adhkarEntities = (0 until adhkarArr.length()).map { i ->
            val obj = adhkarArr.getJSONObject(i)
            DhikrEntity(
                id = obj.getString("id"),
                category = obj.getString("category"),
                titleAr = obj.getString("titleAr"),
                titleEn = obj.getString("titleEn"),
                textAr = obj.getString("textAr"),
                sourceAr = obj.getString("sourceAr"),
                sourceEn = obj.getString("sourceEn"),
                virtueAr = obj.getString("virtueAr"),
                virtueEn = obj.getString("virtueEn"),
                repeatCount = obj.getInt("repeatCount")
            )
        }
        adhkarDuaDao.insertAdhkar(adhkarEntities)

        val duaArr = root.getJSONArray("duas")
        val duaEntities = (0 until duaArr.length()).map { i ->
            val obj = duaArr.getJSONObject(i)
            DuaEntity(
                id = obj.getString("id"),
                category = obj.getString("category"),
                titleAr = obj.getString("titleAr"),
                titleEn = obj.getString("titleEn"),
                textAr = obj.getString("textAr"),
                sourceAr = obj.getString("sourceAr"),
                sourceEn = obj.getString("sourceEn"),
                virtueAr = obj.getString("virtueAr"),
                virtueEn = obj.getString("virtueEn")
            )
        }
        adhkarDuaDao.insertDuas(duaEntities)

        val occArr = root.getJSONArray("occasions")
        val occEntities = (0 until occArr.length()).map { i ->
            val obj = occArr.getJSONObject(i)
            IslamicOccasionEntity(
                id = obj.getString("id"),
                hijriMonth = obj.getInt("hijriMonth"),
                hijriDay = obj.getInt("hijriDay"),
                titleAr = obj.getString("titleAr"),
                titleEn = obj.getString("titleEn"),
                descriptionAr = obj.getString("descriptionAr"),
                descriptionEn = obj.getString("descriptionEn")
            )
        }
        adhkarDuaDao.insertOccasions(occEntities)

        val recArr = root.getJSONArray("reciters")
        val recEntities = (0 until recArr.length()).map { i ->
            val obj = recArr.getJSONObject(i)
            ReciterEntity(
                id = obj.getString("id"),
                nameAr = obj.getString("nameAr"),
                nameEn = obj.getString("nameEn"),
                styleAr = obj.getString("styleAr"),
                styleEn = obj.getString("styleEn"),
                baseUrl = obj.getString("baseUrl"),
                everyAyahFolder = obj.optString("everyAyahFolder", "")
            )
        }
        audioDao.insertReciters(recEntities)
    }

    private suspend fun seedQuranFromAssets() {
        val jsonStr = context.assets.open("quran_uthmani.json").bufferedReader().use { it.readText() }
        val root = JSONObject(jsonStr)
        val surahArray = root.getJSONArray("surahs")
        val surahs = mutableListOf<QuranSurahEntity>()
        val ayahs = mutableListOf<QuranAyahEntity>()

        for (i in 0 until surahArray.length()) {
            val s = surahArray.getJSONObject(i)
            val sNum = s.getInt("n")
            val ayahsArr = s.getJSONArray("ayahs")
            var firstPage = 1
            var firstJuz = 1
            for (j in 0 until ayahsArr.length()) {
                val a = ayahsArr.getJSONObject(j)
                val page = a.getInt("p")
                val juz = a.getInt("j")
                if (j == 0) {
                    firstPage = page
                    firstJuz = juz
                }
                ayahs += QuranAyahEntity(
                    globalAyahNumber = a.getInt("n"),
                    surahNumber = sNum,
                    ayahNumberInSurah = a.getInt("i"),
                    textUthmani = a.getString("t"),
                    juzNumber = juz,
                    pageNumber = page,
                    hizbQuarter = a.getInt("hq"),
                    textImlaey = a.optString("im", ""),
                    lineStart = a.optInt("ls", 1),
                    lineEnd = a.optInt("le", 15),
                    tafsirMuyassar = a.optString("tm", ""),
                    translationEn = a.optString("te", "")
                )
            }
            surahs += QuranSurahEntity(
                surahNumber = sNum,
                nameAr = s.getString("ar"),
                nameEn = s.getString("en"),
                englishTranslation = s.getString("tr"),
                revelationType = s.getString("rev"),
                ayahCount = ayahsArr.length(),
                startPage = firstPage,
                startJuz = firstJuz
            )
        }

        quranDao.insertSurahs(surahs)
        ayahs.chunked(500).forEach { chunk -> quranDao.insertAyahs(chunk) }
        verificationReport = QuranIntegrityValidator.validate(surahs, ayahs)
    }

    suspend fun getAllSurahsSync() = quranDao.getAllSurahsSync()
    suspend fun getAllAyahsSync() = quranDao.getAllAyahsSync()
    suspend fun getAyahsInGlobalRange(startGlobal: Int, endGlobal: Int) = quranDao.getAyahsInGlobalRange(startGlobal, endGlobal)
    suspend fun searchAyahsByImlaey(query: String) = quranDao.searchAyahsByImlaey(query)
    suspend fun getAllAdhkarSync() = adhkarDuaDao.getAllAdhkarSync()
    suspend fun getAllDuasSync() = adhkarDuaDao.getAllDuasSync()
    suspend fun getFirstAyahOfJuz(juz: Int) = quranDao.getFirstAyahOfJuz(juz)
    suspend fun getFirstAyahOfHizb(hizbQuarter: Int) = quranDao.getFirstAyahOfHizb(hizbQuarter)

    suspend fun saveLastRead(surah: QuranSurahEntity, ayahNumber: Int, pageNumber: Int) {
        val now = System.currentTimeMillis()
        quranDao.upsertLastRead(
            QuranLastReadEntity(
                surahNumber = surah.surahNumber,
                ayahNumberInSurah = ayahNumber,
                pageNumber = pageNumber,
                surahNameAr = surah.nameAr,
                surahNameEn = surah.nameEn,
                updatedAtMillis = now
            )
        )
        val existing = quranDao.getSurahProgressSync(surah.surahNumber)
        val maxAyah = maxOf(existing?.maxAyahRead ?: 0, ayahNumber.coerceIn(1, surah.ayahCount))
        quranDao.upsertSurahProgress(
            QuranSurahProgressEntity(
                surahNumber = surah.surahNumber,
                maxAyahRead = maxAyah,
                updatedAtMillis = now
            )
        )
    }

    suspend fun addBookmark(surah: QuranSurahEntity, ayahNumber: Int, pageNumber: Int) {
        quranDao.insertBookmark(
            QuranBookmarkEntity(
                surahNumber = surah.surahNumber,
                ayahNumberInSurah = ayahNumber,
                pageNumber = pageNumber,
                surahNameAr = surah.nameAr,
                surahNameEn = surah.nameEn,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeBookmark(id: Long) = quranDao.deleteBookmark(id)

    suspend fun toggleFavorite(key: String, type: String, itemId: String, titleAr: String, titleEn: String, subtitleAr: String, currentlyFav: Boolean) {
        if (currentlyFav) {
            favoriteDao.deleteFavorite(key)
        } else {
            favoriteDao.upsertFavorite(
                FavoriteEntity(
                    key = key,
                    itemType = type,
                    itemId = itemId,
                    titleAr = titleAr,
                    titleEn = titleEn,
                    subtitleAr = subtitleAr,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun saveTasbihSession(dhikrTextAr: String, count: Int, target: Int, dateKey: String) {
        if (count <= 0) return
        tasbihDao.insertSession(
            TasbihSessionEntity(
                dhikrTextAr = dhikrTextAr,
                count = count,
                target = target,
                dateKey = dateKey,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun updatePrayerSettings(transform: (PrayerSettingsEntity) -> PrayerSettingsEntity) {
        val current = prayerDao.getPrayerSettingsSync() ?: return
        prayerDao.upsertPrayerSettings(transform(current))
    }

    suspend fun updatePrayerNotification(item: PrayerNotificationEntity) {
        val current = prayerDao.getNotificationsSync().toMutableList()
        val idx = current.indexOfFirst { it.prayerKey == item.prayerKey }
        if (idx >= 0) current[idx] = item else current += item
        prayerDao.upsertNotifications(current)
    }

    suspend fun updateAppSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
        val current = settingsDao.getAppSettingsSync() ?: return
        val updated = transform(current).copy(updatedAtMillis = System.currentTimeMillis())
        settingsDao.upsertAppSettings(updated)
        prefs.setLanguage(updated.languageCode)
    }

    fun buildSurahStreamUrl(reciter: ReciterEntity, surahNumber: Int): String {
        val padded = surahNumber.toString().padStart(3, '0')
        return "${reciter.baseUrl}$padded.mp3"
    }

    fun buildAyahStreamUrl(reciter: ReciterEntity, surahNumber: Int, ayahNumberInSurah: Int): String {
        val folder = reciter.everyAyahFolder.ifBlank {
            when (reciter.id) {
                "husary" -> "Husary_128kbps"
                "basit" -> "Abdul_Basit_Murattal_192kbps"
                "minshawi" -> "Minshawy_Murattal_128kbps"
                "maher" -> "MaherAlMuaiqly128kbps"
                else -> "Alafasy_128kbps"
            }
        }
        val sss = surahNumber.toString().padStart(3, '0')
        val aaa = ayahNumberInSurah.toString().padStart(3, '0')
        return "https://everyayah.com/data/$folder/$sss$aaa.mp3"
    }

    suspend fun getPlayableAyahAudioUri(reciter: ReciterEntity, surahNumber: Int, ayahNumberInSurah: Int): Pair<String, Boolean> = withContext(Dispatchers.IO) {
        val sss = surahNumber.toString().padStart(3, '0')
        val aaa = ayahNumberInSurah.toString().padStart(3, '0')
        val cached = File(context.filesDir, "quran_ayahs/${reciter.id}/$sss$aaa.mp3")
        if (cached.exists() && cached.length() > 1024L) {
            return@withContext cached.absolutePath to true
        }
        return@withContext buildAyahStreamUrl(reciter, surahNumber, ayahNumberInSurah) to false
    }

    suspend fun getPlayableAudioUri(reciter: ReciterEntity, surahNumber: Int): Pair<String, Boolean> = withContext(Dispatchers.IO) {
        val key = "${reciter.id}_$surahNumber"
        val downloaded = audioDao.getDownload(key)
        if (downloaded != null && downloaded.status == "COMPLETED" && File(downloaded.localFilePath).exists()) {
            return@withContext downloaded.localFilePath to true
        }
        return@withContext buildSurahStreamUrl(reciter, surahNumber) to false
    }

    suspend fun verifyAudioUrlReachable(urlStr: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 5000
                readTimeout = 5000
            }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..399
        }.getOrDefault(false)
    }

    suspend fun downloadSurahAudio(reciter: ReciterEntity, surahNumber: Int): Result<AudioDownloadEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "quran_audio/${reciter.id}").apply { mkdirs() }
            val padded = surahNumber.toString().padStart(3, '0')
            val outFile = File(dir, "$padded.mp3")
            val key = "${reciter.id}_$surahNumber"
            val url = URL(buildSurahStreamUrl(reciter, surahNumber))

            audioDao.upsertDownload(
                AudioDownloadEntity(key, reciter.id, surahNumber, outFile.absolutePath, 0L, "DOWNLOADING", System.currentTimeMillis())
            )

            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 20000
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                error("HTTP ${conn.responseCode}")
            }
            conn.inputStream.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            conn.disconnect()

            val entity = AudioDownloadEntity(
                key = key,
                reciterId = reciter.id,
                surahNumber = surahNumber,
                localFilePath = outFile.absolutePath,
                fileSizeBytes = outFile.length(),
                status = "COMPLETED",
                downloadedAtMillis = System.currentTimeMillis()
            )
            audioDao.upsertDownload(entity)
            entity
        }.onFailure {
            val key = "${reciter.id}_$surahNumber"
            audioDao.upsertDownload(
                AudioDownloadEntity(key, reciter.id, surahNumber, "", 0L, "FAILED", System.currentTimeMillis())
            )
        }
    }

    suspend fun deleteDownload(key: String) = withContext(Dispatchers.IO) {
        val existing = audioDao.getDownload(key)
        if (existing != null && existing.localFilePath.isNotBlank()) {
            File(existing.localFilePath).delete()
        }
        audioDao.deleteDownload(key)
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val app = settingsDao.getAppSettingsSync()
        val prayer = prayerDao.getPrayerSettingsSync()
        val root = JSONObject().apply {
            put("app", "NoorWaRahmaTV")
            put("exportedAt", System.currentTimeMillis())
            put("language", app?.languageCode ?: "ar")
            put("cityId", prayer?.cityId ?: "makkah")
            put("method", prayer?.calculationMethod ?: "UMM_AL_QURA")
            put("reciterId", app?.selectedReciterId ?: "alafasy")
        }
        val outFile = File(context.filesDir, "noor_backup.json")
        outFile.writeText(root.toString(2))
        outFile.absolutePath
    }
}
