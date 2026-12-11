package com.noorwarahma.tv.presentation

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.noorwarahma.tv.NoorWaRahmaApplication
import com.noorwarahma.tv.data.local.entity.*
import com.noorwarahma.tv.domain.assistant.OfflineIslamicAssistant
import com.noorwarahma.tv.domain.model.*
import com.noorwarahma.tv.media.QuranPlaybackState
import com.noorwarahma.tv.notifications.AdhanEventBus
import com.noorwarahma.tv.notifications.AdhanNotificationHelper
import com.noorwarahma.tv.notifications.AdhanPlaybackService
import com.noorwarahma.tv.notifications.AdhanScheduler
import com.noorwarahma.tv.prayer.HijriDateConverter
import com.noorwarahma.tv.prayer.PrayerOffsets
import com.noorwarahma.tv.prayer.PrayerTimesCalculator
import com.noorwarahma.tv.prayer.QiblaCalculator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class TvClockState(
    val digitalClock: String = "00:00:00",
    val gregorianDate: String = "",
    val hijriInfo: HijriDateInfo = HijriDateConverter.fromGregorian(2026, 12, 11)
)

class NoorTvViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NoorWaRahmaApplication
    val repository = app.repository
    val audioController = app.audioController

    private val _isOnline = MutableStateFlow(checkCurrentNetwork())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _clock = MutableStateFlow(TvClockState())
    val clock: StateFlow<TvClockState> = _clock.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())

    val surahs: StateFlow<List<QuranSurahEntity>> = repository.observeSurahs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val surahProgress: StateFlow<Map<Int, QuranSurahProgressEntity>> = repository.observeSurahProgress()
        .map { list -> list.associateBy { it.surahNumber } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    val bookmarks: StateFlow<List<QuranBookmarkEntity>> = repository.observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val lastRead: StateFlow<QuranLastReadEntity?> = repository.observeLastRead()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val reciters: StateFlow<List<ReciterEntity>> = repository.observeReciters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val downloads: StateFlow<List<AudioDownloadEntity>> = repository.observeDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adhkar: StateFlow<List<DhikrEntity>> = repository.observeAdhkar()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val duas: StateFlow<List<DuaEntity>> = repository.observeDuas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val occasions: StateFlow<List<IslamicOccasionEntity>> = repository.observeOccasions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favorites: StateFlow<List<FavoriteEntity>> = repository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tasbihSessions: StateFlow<List<TasbihSessionEntity>> = repository.observeTasbihSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val lifetimeTasbih: StateFlow<Int> = repository.observeLifetimeTasbihTotal()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val todayKey: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val dailyTasbih: StateFlow<Int> = repository.observeDailyTasbihTotal(todayKey)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val prayerSettings: StateFlow<PrayerSettingsEntity?> = repository.observePrayerSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val prayerNotifications: StateFlow<List<PrayerNotificationEntity>> = repository.observePrayerNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val appSettings: StateFlow<AppSettingsEntity?> = repository.observeAppSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val language: StateFlow<AppLanguage> = appSettings
        .map { if (it?.languageCode == "en") AppLanguage.ENGLISH else AppLanguage.ARABIC }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.ARABIC)

    val playbackState: StateFlow<QuranPlaybackState> = audioController.state
    val activeAdhan = AdhanEventBus.activeAdhan

    val prayerSchedule: StateFlow<DailyPrayerSchedule?> = combine(
        _nowMillis,
        prayerSettings,
        language
    ) { now, settings, lang ->
        val s = settings ?: return@combine null
        val tz = TimeZone.getTimeZone(s.timeZoneId)
        val calToday = Calendar.getInstance(tz).apply { timeInMillis = now }
        val calTomorrow = (calToday.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }

        val method = CalculationMethod.entries.firstOrNull { it.id == s.calculationMethod } ?: CalculationMethod.UMM_AL_QURA
        val madhhab = AsrMadhhab.entries.firstOrNull { it.id == s.asrMadhhab } ?: AsrMadhhab.SHAFI
        val offsets = PrayerOffsets(
            s.fajrOffsetMin, s.sunriseOffsetMin, s.dhuhrOffsetMin,
            s.asrOffsetMin, s.maghribOffsetMin, s.ishaOffsetMin
        )

        val todayEntries = PrayerTimesCalculator.calculateForDate(
            calToday.get(Calendar.YEAR),
            calToday.get(Calendar.MONTH) + 1,
            calToday.get(Calendar.DAY_OF_MONTH),
            s.latitude, s.longitude, s.timeZoneId,
            method, madhhab, offsets, s.dstOffsetMinutes, s.use24HourFormat
        )
        val tomorrowEntries = PrayerTimesCalculator.calculateForDate(
            calTomorrow.get(Calendar.YEAR),
            calTomorrow.get(Calendar.MONTH) + 1,
            calTomorrow.get(Calendar.DAY_OF_MONTH),
            s.latitude, s.longitude, s.timeZoneId,
            method, madhhab, offsets, s.dstOffsetMinutes, s.use24HourFormat
        )

        val (nextEntry, countdownMs) = PrayerTimesCalculator.resolveNextPrayerAndCountdown(
            now, todayEntries, tomorrowEntries
        )
        val markedToday = todayEntries.map { entry ->
            entry.copy(isNext = nextEntry != null && entry.type == nextEntry.type && entry.epochMillis == nextEntry.epochMillis)
        }
        DailyPrayerSchedule(
            cityDisplayName = if (lang == AppLanguage.ARABIC) s.cityNameAr else s.cityNameEn,
            methodDisplayName = if (lang == AppLanguage.ARABIC) method.nameAr else method.nameEn,
            lastCalculatedMillis = now,
            entries = markedToday,
            nextPrayer = nextEntry,
            countdownMillis = countdownMs
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val qiblaResult: StateFlow<QiblaResult> = prayerSettings.map { settings ->
        val lat = settings?.latitude ?: 21.4225
        val lng = settings?.longitude ?: 39.8262
        val sensorMgr = app.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val hasMag = sensorMgr.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null &&
            sensorMgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
        QiblaCalculator.calculate(lat, lng, hasMag)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        QiblaCalculator.calculate(21.4225, 39.8262, false)
    )

    private val _assistantResponse = MutableStateFlow<AssistantResponse?>(null)
    val assistantResponse: StateFlow<AssistantResponse?> = _assistantResponse.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        audioController.connect()
        observeNetworkConnectivity()
        startClockTicker()
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now
                val ps = prayerSettings.value
                val tz = TimeZone.getTimeZone(ps?.timeZoneId ?: TimeZone.getDefault().id)
                val use24 = ps?.use24HourFormat ?: false
                val lang = language.value
                val locale = if (lang == AppLanguage.ARABIC) Locale("ar") else Locale.ENGLISH

                val clockFmt = SimpleDateFormat(if (use24) "HH:mm:ss" else "hh:mm:ss a", Locale.US).apply {
                    timeZone = tz
                }
                val dateFmt = SimpleDateFormat("EEEE, d MMM yyyy", locale).apply {
                    timeZone = tz
                }
                val cal = Calendar.getInstance(tz).apply { timeInMillis = now }
                val hijri = HijriDateConverter.fromGregorian(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH) + 1,
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                _clock.value = TvClockState(
                    digitalClock = clockFmt.format(Date(now)),
                    gregorianDate = dateFmt.format(Date(now)),
                    hijriInfo = hijri
                )
                delay(1000L)
            }
        }
    }

    private fun checkCurrentNetwork(): Boolean {
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun observeNetworkConnectivity() {
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            cm.registerNetworkCallback(req, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { _isOnline.value = true }
                override fun onLost(network: Network) { _isOnline.value = checkCurrentNetwork() }
            })
        }
    }

    fun clearStatusMessage() { _statusMessage.value = null }

    fun observeSurahAyahs(surahNumber: Int) = repository.observeAyahsBySurah(surahNumber)
    fun observePageAyahs(pageNumber: Int) = repository.observeAyahsByPage(pageNumber)

    fun saveLastRead(surah: QuranSurahEntity, ayahNumber: Int, pageNumber: Int) {
        viewModelScope.launch { repository.saveLastRead(surah, ayahNumber, pageNumber) }
    }

    fun addBookmark(surah: QuranSurahEntity, ayahNumber: Int, pageNumber: Int) {
        viewModelScope.launch {
            repository.addBookmark(surah, ayahNumber, pageNumber)
            _statusMessage.value = if (language.value == AppLanguage.ARABIC) {
                "تمت إضافة علامة مرجعية: ${surah.nameAr} (${ayahNumber})"
            } else {
                "Bookmark saved: ${surah.nameEn} ($ayahNumber)"
            }
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.removeBookmark(id) }
    }

    fun toggleFavorite(key: String, type: String, itemId: String, titleAr: String, titleEn: String, subtitleAr: String, currentlyFav: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(key, type, itemId, titleAr, titleEn, subtitleAr, currentlyFav)
        }
    }

    fun saveTasbihSession(dhikrTextAr: String, count: Int, target: Int) {
        viewModelScope.launch {
            repository.saveTasbihSession(dhikrTextAr, count, target, todayKey)
            _statusMessage.value = if (language.value == AppLanguage.ARABIC) "تم حفظ جلسة التسبيح ($count)" else "Tasbih session saved ($count)"
        }
    }

    fun selectCity(city: CityLocation) {
        viewModelScope.launch {
            repository.updatePrayerSettings {
                it.copy(
                    cityId = city.id,
                    cityNameAr = city.nameAr,
                    cityNameEn = city.nameEn,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    timeZoneId = city.timeZoneId
                )
            }
            AdhanScheduler.rescheduleAll(app)
        }
    }

    fun tryUpdateLocationFromGps() {
        val granted = ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            _statusMessage.value = if (language.value == AppLanguage.ARABIC) {
                "يلزم إذن الموقع التقريبي من إعدادات التلفاز، أو اختر مدينتك يدوياً."
            } else {
                "Coarse location permission not granted on TV. Please select your city manually."
            }
            return
        }
        val lm = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = runCatching {
            lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        }.getOrNull()
        if (loc == null) {
            _statusMessage.value = if (language.value == AppLanguage.ARABIC) {
                "جهاز التلفاز لا يوفر إحداثيات GPS نشطة حالياً؛ استخدم الاختيار اليدوي للمدينة."
            } else {
                "TV hardware did not return a cached location fix; please choose your city manually."
            }
            return
        }
        viewModelScope.launch {
            repository.updatePrayerSettings {
                it.copy(
                    cityId = "gps",
                    cityNameAr = "الموقع الحالي (GPS)",
                    cityNameEn = "Current Location (GPS)",
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    timeZoneId = TimeZone.getDefault().id,
                    gpsConsentGranted = true
                )
            }
            AdhanScheduler.rescheduleAll(app)
        }
    }

    fun updateCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch {
            repository.updatePrayerSettings { it.copy(calculationMethod = method.id) }
            AdhanScheduler.rescheduleAll(app)
        }
    }

    fun updateMadhhab(madhhab: AsrMadhhab) {
        viewModelScope.launch {
            repository.updatePrayerSettings { it.copy(asrMadhhab = madhhab.id) }
            AdhanScheduler.rescheduleAll(app)
        }
    }

    fun updateTimeFormat(use24: Boolean) {
        viewModelScope.launch {
            repository.updatePrayerSettings { it.copy(use24HourFormat = use24) }
            AdhanScheduler.rescheduleAll(app)
        }
    }

    fun updateDstOffset(minutes: Int) {
        viewModelScope.launch {
            repository.updatePrayerSettings { it.copy(dstOffsetMinutes = minutes) }
            AdhanScheduler.rescheduleAll(app)
        }
    }

    fun adjustPrayerOffset(type: PrayerType, deltaMin: Int) {
        viewModelScope.launch {
            repository.updatePrayerSettings { s ->
                when (type) {
                    PrayerType.FAJR -> s.copy(fajrOffsetMin = (s.fajrOffsetMin + deltaMin).coerceIn(-60, 60))
                    PrayerType.SUNRISE -> s.copy(sunriseOffsetMin = (s.sunriseOffsetMin + deltaMin).coerceIn(-60, 60))
                    PrayerType.DHUHR -> s.copy(dhuhrOffsetMin = (s.dhuhrOffsetMin + deltaMin).coerceIn(-60, 60))
                    PrayerType.ASR -> s.copy(asrOffsetMin = (s.asrOffsetMin + deltaMin).coerceIn(-60, 60))
                    PrayerType.MAGHRIB -> s.copy(maghribOffsetMin = (s.maghribOffsetMin + deltaMin).coerceIn(-60, 60))
                    PrayerType.ISHA -> s.copy(ishaOffsetMin = (s.ishaOffsetMin + deltaMin).coerceIn(-60, 60))
                }
            }
            AdhanScheduler.rescheduleAll(app)
        }
    }

    fun updatePrayerNotification(item: PrayerNotificationEntity) {
        viewModelScope.launch {
            repository.updatePrayerNotification(item)
            AdhanScheduler.rescheduleAll(app)
        }
    }

    fun updateAppSettings(transform: (AppSettingsEntity) -> AppSettingsEntity) {
        viewModelScope.launch { repository.updateAppSettings(transform) }
    }

    fun playSurah(surah: QuranSurahEntity, reciter: ReciterEntity) {
        audioController.playSurah(surah, reciter)
    }

    fun playSingleAyah(ayah: QuranAyahEntity, surah: QuranSurahEntity, reciter: ReciterEntity) {
        audioController.playSingleAyah(ayah, surah, reciter)
    }

    fun playFromAyah(ayah: QuranAyahEntity, surah: QuranSurahEntity, reciter: ReciterEntity) {
        audioController.playFromAyah(ayah, surah, reciter)
    }

    fun showStatus(messageAr: String, messageEn: String) {
        _statusMessage.value = if (language.value == AppLanguage.ARABIC) messageAr else messageEn
    }

    suspend fun searchQuranAyahs(query: String): List<QuranAyahEntity> {
        val norm = OfflineIslamicAssistant.normalizeArabic(query).trim()
        if (norm.length < 2) return emptyList()
        return repository.searchAyahsByImlaey(norm)
    }

    fun computeScheduleForDayOffset(dayOffset: Int): List<PrayerTimeEntry> {
        val s = prayerSettings.value ?: return emptyList()
        val tz = TimeZone.getTimeZone(s.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
        val method = CalculationMethod.entries.firstOrNull { it.id == s.calculationMethod } ?: CalculationMethod.UMM_AL_QURA
        val madhhab = AsrMadhhab.entries.firstOrNull { it.id == s.asrMadhhab } ?: AsrMadhhab.SHAFI
        val offsets = PrayerOffsets(
            s.fajrOffsetMin, s.sunriseOffsetMin, s.dhuhrOffsetMin,
            s.asrOffsetMin, s.maghribOffsetMin, s.ishaOffsetMin
        )
        return PrayerTimesCalculator.calculateForDate(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            s.latitude, s.longitude, s.timeZoneId,
            method, madhhab, offsets, s.dstOffsetMinutes, s.use24HourFormat
        )
    }

    fun downloadSurah(surahNumber: Int, reciter: ReciterEntity) {
        viewModelScope.launch {
            val res = repository.downloadSurahAudio(reciter, surahNumber)
            _statusMessage.value = if (res.isSuccess) {
                if (language.value == AppLanguage.ARABIC) "تم تنزيل السورة للاستماع دون إنترنت" else "Surah downloaded for offline playback"
            } else {
                if (language.value == AppLanguage.ARABIC) "تعذر تنزيل الملف الصوتي، تحقق من الاتصال" else "Audio download failed; check internet connection"
            }
        }
    }

    fun deleteDownload(key: String) {
        viewModelScope.launch { repository.deleteDownload(key) }
    }

    fun triggerTestAdhan(prayerType: PrayerType = PrayerType.MAGHRIB) {
        val intent = Intent(app, AdhanPlaybackService::class.java).apply {
            putExtra(AdhanNotificationHelper.EXTRA_PRAYER_KEY, prayerType.key)
        }
        app.startForegroundService(intent)
    }

    fun stopActiveAdhan() {
        val intent = Intent(app, AdhanPlaybackService::class.java).apply {
            action = AdhanNotificationHelper.ACTION_STOP_ADHAN
        }
        app.startService(intent)
        AdhanEventBus.dismiss()
    }

    fun askAssistant(query: String) {
        viewModelScope.launch {
            val response = OfflineIslamicAssistant.answer(
                rawQuery = query,
                surahs = repository.getAllSurahsSync(),
                ayahs = repository.getAllAyahsSync(),
                adhkar = repository.getAllAdhkarSync(),
                duas = repository.getAllDuasSync()
            )
            _assistantResponse.value = response
        }
    }

    fun exportBackup() {
        viewModelScope.launch {
            val path = repository.exportBackupJson()
            _statusMessage.value = if (language.value == AppLanguage.ARABIC) {
                "تم حفظ النسخة الاحتياطية محلياً في: $path"
            } else {
                "Local backup saved to: $path"
            }
        }
    }

    suspend fun getFirstPageOfJuz(juz: Int): Int {
        return repository.getFirstAyahOfJuz(juz)?.pageNumber ?: 1
    }

    suspend fun getFirstPageOfHizb(hizbQuarter: Int): Int {
        return repository.getFirstAyahOfHizb(hizbQuarter)?.pageNumber ?: 1
    }
}
