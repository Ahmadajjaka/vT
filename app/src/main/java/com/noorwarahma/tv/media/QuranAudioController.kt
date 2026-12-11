package com.noorwarahma.tv.media

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.noorwarahma.tv.R
import com.noorwarahma.tv.data.local.entity.QuranAyahEntity
import com.noorwarahma.tv.data.local.entity.QuranSurahEntity
import com.noorwarahma.tv.data.local.entity.ReciterEntity
import com.noorwarahma.tv.data.repository.NoorRepository
import com.noorwarahma.tv.domain.model.AyahRepeatMode
import com.noorwarahma.tv.domain.model.MuezzinPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class QuranPlaybackState(
    val surahNumber: Int = 1,
    val surahNameAr: String = "سُورَةُ ٱلْفَاتِحَةِ",
    val surahNameEn: String = "Al-Faatiha",
    val activeAyahInSurah: Int = 1,
    val activeGlobalAyah: Int = 1,
    val activePageNumber: Int = 1,
    val isPerAyahMode: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: AyahRepeatMode = AyahRepeatMode.OFF,
    val repeatRangeStartGlobal: Int? = null,
    val repeatRangeEndGlobal: Int? = null,
    val reciterId: String = "alafasy",
    val reciterNameAr: String = "مشاري راشد العفاسي",
    val reciterNameEn: String = "Mishary Rashid Alafasy",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isOfflineSource: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume: Float = 0.9f,
    val errorMessageAr: String? = null,
    val errorMessageEn: String? = null,
    val previewingMuezzinId: String? = null
)

class QuranAudioController(
    private val context: Context,
    private val repository: NoorRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaController: MediaController? = null
    private var previewPlayer: ExoPlayer? = null
    private var progressJob: Job? = null
    private var surahCache: Map<Int, QuranSurahEntity> = emptyMap()

    private val _state = MutableStateFlow(QuranPlaybackState())
    val state: StateFlow<QuranPlaybackState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressPolling() else progressJob?.cancel()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId ?: return
            val parts = id.split(":")
            if (parts.size == 4) {
                val g = parts[0].toIntOrNull() ?: return
                val s = parts[1].toIntOrNull() ?: return
                val a = parts[2].toIntOrNull() ?: return
                val p = parts[3].toIntOrNull() ?: return
                val surah = surahCache[s]
                _state.update {
                    it.copy(
                        surahNumber = s,
                        surahNameAr = surah?.nameAr ?: it.surahNameAr,
                        surahNameEn = surah?.nameEn ?: it.surahNameEn,
                        activeGlobalAyah = g,
                        activeAyahInSurah = a,
                        activePageNumber = p
                    )
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val dur = mediaController?.duration?.coerceAtLeast(0L) ?: 0L
            _state.update { it.copy(isBuffering = buffering, durationMs = dur) }
            if (playbackState == Player.STATE_ENDED) {
                val st = _state.value
                if (st.isPerAyahMode && st.repeatMode == AyahRepeatMode.RANGE) {
                    val ctrl = mediaController
                    if (ctrl != null && ctrl.mediaItemCount > 0) {
                        ctrl.seekTo(0, 0L)
                        ctrl.play()
                    }
                } else if (!st.isPerAyahMode) {
                    scope.launch { nextSurah() }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessageAr = "تعذّر تشغيل الصوت. تحقق من الاتصال أو استخدم السور المحملة محلياً.",
                    errorMessageEn = "Unable to play audio stream. Check connection or play offline downloaded surahs."
                )
            }
        }
    }

    fun connect() {
        if (mediaController != null) return
        val sessionToken = SessionToken(context, ComponentName(context, QuranPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        future.addListener({
            runCatching {
                val controller = future.get()
                mediaController = controller
                controller.addListener(listener)
                controller.volume = _state.value.volume
                controller.setPlaybackSpeed(_state.value.playbackSpeed)
            }
        }, { it.run() })
    }

    fun playSurah(surah: QuranSurahEntity, reciter: ReciterEntity, startPosMs: Long = 0L) {
        stopMuezzinPreview()
        connect()
        scope.launch {
            _state.update {
                it.copy(
                    surahNumber = surah.surahNumber,
                    surahNameAr = surah.nameAr,
                    surahNameEn = surah.nameEn,
                    activeAyahInSurah = 1,
                    activePageNumber = surah.startPage,
                    isPerAyahMode = false,
                    reciterId = reciter.id,
                    reciterNameAr = reciter.nameAr,
                    reciterNameEn = reciter.nameEn,
                    isBuffering = true,
                    errorMessageAr = null,
                    errorMessageEn = null
                )
            }

            val (uriString, isOffline) = repository.getPlayableAudioUri(reciter, surah.surahNumber)
            if (!isOffline && !repository.verifyAudioUrlReachable(uriString)) {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        isOfflineSource = false,
                        errorMessageAr = "لا يتوفر اتصال صالح بخادم التلاوة، ولا توجد نسخة محملة لهذه السورة.",
                        errorMessageEn = "Recitation stream unreachable and no offline download found for this surah."
                    )
                }
                return@launch
            }

            val uri = if (isOffline) Uri.fromFile(File(uriString)) else Uri.parse(uriString)
            val item = MediaItem.Builder()
                .setUri(uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(surah.nameAr)
                        .setArtist(reciter.nameAr)
                        .build()
                )
                .build()

            val ctrl = mediaController
            if (ctrl != null) {
                ctrl.repeatMode = Player.REPEAT_MODE_OFF
                ctrl.setMediaItem(item)
                ctrl.prepare()
                ctrl.setPlaybackSpeed(_state.value.playbackSpeed)
                if (startPosMs > 0L) ctrl.seekTo(startPosMs)
                ctrl.play()
                _state.update { it.copy(isOfflineSource = isOffline) }
                repository.prefs.saveAudioProgress(surah.surahNumber, startPosMs)
            }
        }
    }

    fun playSingleAyah(ayah: QuranAyahEntity, surah: QuranSurahEntity, reciter: ReciterEntity) {
        playAyahRange(ayah.globalAyahNumber, ayah.globalAyahNumber, surah, reciter, singleShot = true)
    }

    fun playFromAyah(ayah: QuranAyahEntity, surah: QuranSurahEntity, reciter: ReciterEntity) {
        val endGlobal = (ayah.globalAyahNumber + 59).coerceAtMost(6236)
        playAyahRange(ayah.globalAyahNumber, endGlobal, surah, reciter, singleShot = false)
    }

    fun playAyahRange(
        startGlobal: Int,
        endGlobal: Int,
        initialSurah: QuranSurahEntity,
        reciter: ReciterEntity,
        singleShot: Boolean = false
    ) {
        stopMuezzinPreview()
        connect()
        scope.launch {
            surahCache = repository.getAllSurahsSync().associateBy { it.surahNumber }
            val ayahs = repository.getAyahsInGlobalRange(
                startGlobal.coerceIn(1, 6236),
                endGlobal.coerceIn(startGlobal, 6236)
            )
            val first = ayahs.firstOrNull() ?: return@launch

            _state.update {
                it.copy(
                    surahNumber = first.surahNumber,
                    surahNameAr = surahCache[first.surahNumber]?.nameAr ?: initialSurah.nameAr,
                    surahNameEn = surahCache[first.surahNumber]?.nameEn ?: initialSurah.nameEn,
                    activeAyahInSurah = first.ayahNumberInSurah,
                    activeGlobalAyah = first.globalAyahNumber,
                    activePageNumber = first.pageNumber,
                    isPerAyahMode = true,
                    reciterId = reciter.id,
                    reciterNameAr = reciter.nameAr,
                    reciterNameEn = reciter.nameEn,
                    repeatRangeStartGlobal = if (!singleShot && _state.value.repeatMode == AyahRepeatMode.RANGE) startGlobal else it.repeatRangeStartGlobal,
                    repeatRangeEndGlobal = if (!singleShot && _state.value.repeatMode == AyahRepeatMode.RANGE) endGlobal else it.repeatRangeEndGlobal,
                    isBuffering = true,
                    errorMessageAr = null,
                    errorMessageEn = null
                )
            }

            val (firstUri, isFirstOffline) = repository.getPlayableAyahAudioUri(
                reciter, first.surahNumber, first.ayahNumberInSurah
            )
            if (!isFirstOffline && !repository.verifyAudioUrlReachable(firstUri)) {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessageAr = "تعذّر الوصول إلى تلاوة الآية. تحقق من الاتصال بالإنترنت.",
                        errorMessageEn = "Unable to reach per-ayah audio stream. Check internet connection."
                    )
                }
                return@launch
            }

            val items = ayahs.map { a ->
                val (uriStr, _) = repository.getPlayableAyahAudioUri(reciter, a.surahNumber, a.ayahNumberInSurah)
                val uri = if (uriStr.startsWith("/")) Uri.fromFile(File(uriStr)) else Uri.parse(uriStr)
                val sName = surahCache[a.surahNumber]?.nameAr ?: initialSurah.nameAr
                MediaItem.Builder()
                    .setMediaId("${a.globalAyahNumber}:${a.surahNumber}:${a.ayahNumberInSurah}:${a.pageNumber}")
                    .setUri(uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle("$sName · آية ${a.ayahNumberInSurah}")
                            .setArtist(reciter.nameAr)
                            .build()
                    )
                    .build()
            }

            val ctrl = mediaController ?: return@launch
            ctrl.repeatMode = when (_state.value.repeatMode) {
                AyahRepeatMode.SINGLE_AYAH -> Player.REPEAT_MODE_ONE
                AyahRepeatMode.RANGE -> Player.REPEAT_MODE_ALL
                AyahRepeatMode.OFF -> Player.REPEAT_MODE_OFF
            }
            ctrl.setMediaItems(items, 0, 0L)
            ctrl.prepare()
            ctrl.setPlaybackSpeed(_state.value.playbackSpeed)
            ctrl.play()
            _state.update { it.copy(isOfflineSource = isFirstOffline) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.5f)
        mediaController?.setPlaybackSpeed(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setRepeatMode(mode: AyahRepeatMode, rangeStartGlobal: Int? = null, rangeEndGlobal: Int? = null) {
        _state.update {
            it.copy(
                repeatMode = mode,
                repeatRangeStartGlobal = rangeStartGlobal ?: it.repeatRangeStartGlobal,
                repeatRangeEndGlobal = rangeEndGlobal ?: it.repeatRangeEndGlobal
            )
        }
        val ctrl = mediaController ?: return
        ctrl.repeatMode = when (mode) {
            AyahRepeatMode.SINGLE_AYAH -> Player.REPEAT_MODE_ONE
            AyahRepeatMode.RANGE -> Player.REPEAT_MODE_ALL
            AyahRepeatMode.OFF -> Player.REPEAT_MODE_OFF
        }
    }

    fun nextAyahOrSurah() {
        val ctrl = mediaController
        if (_state.value.isPerAyahMode && ctrl != null && ctrl.hasNextMediaItem()) {
            ctrl.seekToNextMediaItem()
        } else {
            scope.launch { nextSurah() }
        }
    }

    fun previousAyahOrSurah() {
        val ctrl = mediaController
        if (_state.value.isPerAyahMode && ctrl != null && ctrl.hasPreviousMediaItem()) {
            ctrl.seekToPreviousMediaItem()
        } else {
            scope.launch { previousSurah() }
        }
    }

    fun togglePlayPause() {
        val ctrl = mediaController ?: return
        if (ctrl.isPlaying) {
            ctrl.pause()
            persistCurrentPosition()
        } else {
            if (ctrl.mediaItemCount == 0) {
                scope.launch {
                    val surahs = repository.getAllSurahsSync()
                    val target = surahs.firstOrNull { it.surahNumber == _state.value.surahNumber } ?: surahs.firstOrNull()
                    if (target != null) {
                        val reciter = canonicalReciterById(_state.value.reciterId)
                        playSurah(target, reciter, _state.value.positionMs)
                    }
                }
            } else {
                ctrl.play()
            }
        }
    }

    fun seekBy(deltaMs: Long) {
        val ctrl = mediaController ?: return
        val next = (ctrl.currentPosition + deltaMs).coerceIn(0L, ctrl.duration.coerceAtLeast(0L))
        ctrl.seekTo(next)
        _state.update { it.copy(positionMs = next) }
        persistCurrentPosition()
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        mediaController?.volume = clamped
        _state.update { it.copy(volume = clamped) }
    }

    suspend fun nextSurah() {
        val current = _state.value.surahNumber
        val nextNum = if (current >= 114) 1 else current + 1
        playSurahByNumber(nextNum)
    }

    suspend fun previousSurah() {
        val current = _state.value.surahNumber
        val prevNum = if (current <= 1) 114 else current - 1
        playSurahByNumber(prevNum)
    }

    private suspend fun playSurahByNumber(surahNumber: Int) {
        val surahs = repository.getAllSurahsSync()
        val surah = surahs.firstOrNull { it.surahNumber == surahNumber } ?: return
        val reciter = canonicalReciterById(_state.value.reciterId)
        playSurah(surah, reciter)
    }

    private fun canonicalReciterById(id: String): ReciterEntity {
        val reciters = listOf(
            ReciterEntity("dosari", "ياسر الدوسري", "Yasser Al-Dosari", "تلاوة الحرم المكي — حفص", "Makkah Haram", "https://server11.mp3quran.net/yasser/", "Yasser_Ad-Dussary_128kbps"),
            ReciterEntity("alafasy", "مشاري راشد العفاسي", "Mishary Rashid Alafasy", "مرتل — حفص عن عاصم", "Murattal", "https://server8.mp3quran.net/afs/", "Alafasy_128kbps"),
            ReciterEntity("husary", "محمود خليل الحصري", "Mahmoud Khalil Al-Husary", "مرتل متقن — حفص عن عاصم", "Murattal", "https://server13.mp3quran.net/husr/", "Husary_128kbps"),
            ReciterEntity("basit", "عبد الباسط عبد الصمد", "Abdul Basit Abdus Samad", "مرتل — حفص عن عاصم", "Murattal", "https://server7.mp3quran.net/basit/", "Abdul_Basit_Murattal_192kbps"),
            ReciterEntity("minshawi", "محمد صديق المنشاوي", "Muhammad Siddiq Al-Minshawi", "مرتل خاشع — حفص عن عاصم", "Murattal", "https://server10.mp3quran.net/minsh/", "Minshawy_Murattal_128kbps"),
            ReciterEntity("maher", "ماهر المعيقلي", "Maher Al-Muaiqly", "تلاوة الحرم المكي — حفص", "Makkah Haram", "https://server12.mp3quran.net/maher/", "MaherAlMuaiqly128kbps")
        )
        return reciters.firstOrNull { it.id == id } ?: reciters.first()
    }

    fun toggleMuezzinPreview(preset: MuezzinPreset, volume: Float = 0.85f) {
        if (_state.value.previewingMuezzinId == preset.id) {
            stopMuezzinPreview()
            return
        }
        stopMuezzinPreview()
        mediaController?.pause()
        val resId = when (preset) {
            MuezzinPreset.MAKKAH -> R.raw.adhan_makkah
            MuezzinPreset.MADINAH -> R.raw.adhan_madinah
            MuezzinPreset.QUDS -> R.raw.adhan_quds
        }
        val rawUri = Uri.parse("android.resource://${context.packageName}/$resId")
        val player = ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .build().apply {
                this.volume = volume.coerceIn(0f, 1f)
                setMediaItem(MediaItem.fromUri(rawUri))
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            stopMuezzinPreview()
                        }
                    }
                })
                prepare()
                play()
            }
        previewPlayer = player
        _state.update { it.copy(previewingMuezzinId = preset.id) }
    }

    fun stopMuezzinPreview() {
        previewPlayer?.release()
        previewPlayer = null
        _state.update { it.copy(previewingMuezzinId = null) }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var ticks = 0
            while (true) {
                val ctrl = mediaController
                if (ctrl != null && ctrl.isPlaying) {
                    _state.update {
                        it.copy(
                            positionMs = ctrl.currentPosition.coerceAtLeast(0L),
                            durationMs = ctrl.duration.coerceAtLeast(0L)
                        )
                    }
                    ticks++
                    if (ticks % 5 == 0) persistCurrentPosition()
                }
                delay(1000L)
            }
        }
    }

    private fun persistCurrentPosition() {
        val s = _state.value
        scope.launch {
            repository.prefs.saveAudioProgress(s.surahNumber, s.positionMs)
            repository.updateAppSettings {
                it.copy(lastReciterSurah = s.surahNumber, lastReciterPositionMs = s.positionMs, selectedReciterId = s.reciterId)
            }
        }
    }

    fun release() {
        progressJob?.cancel()
        stopMuezzinPreview()
        mediaController?.removeListener(listener)
        mediaController?.release()
        mediaController = null
    }
}
