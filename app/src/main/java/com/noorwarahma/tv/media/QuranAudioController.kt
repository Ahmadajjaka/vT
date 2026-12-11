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
import com.noorwarahma.tv.data.local.entity.QuranSurahEntity
import com.noorwarahma.tv.data.local.entity.ReciterEntity
import com.noorwarahma.tv.data.repository.NoorRepository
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

    private val _state = MutableStateFlow(QuranPlaybackState())
    val state: StateFlow<QuranPlaybackState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressPolling() else progressJob?.cancel()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val dur = mediaController?.duration?.coerceAtLeast(0L) ?: 0L
            _state.update { it.copy(isBuffering = buffering, durationMs = dur) }
            if (playbackState == Player.STATE_ENDED) {
                scope.launch { nextSurah() }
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
                ctrl.setMediaItem(item)
                ctrl.prepare()
                if (startPosMs > 0L) ctrl.seekTo(startPosMs)
                ctrl.play()
                _state.update { it.copy(isOfflineSource = isOffline) }
                repository.prefs.saveAudioProgress(surah.surahNumber, startPosMs)
            }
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
                        val reciter = ReciterEntity(
                            id = _state.value.reciterId,
                            nameAr = _state.value.reciterNameAr,
                            nameEn = _state.value.reciterNameEn,
                            styleAr = "",
                            styleEn = "",
                            baseUrl = "https://server8.mp3quran.net/afs/"
                        )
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
        val reciterId = _state.value.reciterId
        val reciters = listOf(
            ReciterEntity("alafasy", "مشاري راشد العفاسي", "Mishary Rashid Alafasy", "", "", "https://server8.mp3quran.net/afs/"),
            ReciterEntity("husary", "محمود خليل الحصري", "Mahmoud Khalil Al-Husary", "", "", "https://server13.mp3quran.net/husr/"),
            ReciterEntity("basit", "عبد الباسط عبد الصمد", "Abdul Basit Abdus Samad", "", "", "https://server7.mp3quran.net/basit/"),
            ReciterEntity("minshawi", "محمد صديق المنشاوي", "Muhammad Siddiq Al-Minshawi", "", "", "https://server10.mp3quran.net/minsh/"),
            ReciterEntity("maher", "ماهر المعيقلي", "Maher Al-Muaiqly", "", "", "https://server12.mp3quran.net/maher/")
        )
        val reciter = reciters.firstOrNull { it.id == reciterId } ?: reciters.first()
        playSurah(surah, reciter)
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
