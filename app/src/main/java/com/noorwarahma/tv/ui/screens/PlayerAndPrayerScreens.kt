package com.noorwarahma.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noorwarahma.tv.data.local.entity.*
import com.noorwarahma.tv.domain.model.*
import com.noorwarahma.tv.media.QuranPlaybackState
import com.noorwarahma.tv.prayer.PrayerTimesCalculator
import com.noorwarahma.tv.presentation.TvClockState
import com.noorwarahma.tv.ui.components.TvFocusableButton
import com.noorwarahma.tv.ui.components.TvFocusableCard
import com.noorwarahma.tv.ui.components.TvTopBar
import com.noorwarahma.tv.ui.theme.NoorColors
import com.noorwarahma.tv.ui.theme.TvSpacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun QuranPlayerScreen(
    language: AppLanguage,
    clock: TvClockState,
    cityName: String,
    isOnline: Boolean,
    surahs: List<QuranSurahEntity>,
    reciters: List<ReciterEntity>,
    downloads: List<AudioDownloadEntity>,
    playback: QuranPlaybackState,
    onPlaySurah: (QuranSurahEntity, ReciterEntity) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextSurah: () -> Unit,
    onPrevSurah: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onDownloadSurah: (Int, ReciterEntity) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    var selectedReciterId by remember(playback.reciterId, reciters) {
        mutableStateOf(playback.reciterId)
    }
    val activeReciter = reciters.firstOrNull { it.id == selectedReciterId } ?: reciters.firstOrNull()
    val downloadMap = remember(downloads) { downloads.associateBy { it.key } }
    val playBtnFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { playBtnFocus.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TvSpacing.SafeAreaHorizontal, vertical = TvSpacing.SafeAreaVertical),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TvTopBar(
            language = language,
            digitalClock = clock.digitalClock,
            gregorianDate = clock.gregorianDate,
            hijriDate = if (isAr) clock.hijriInfo.formattedAr else clock.hijriInfo.formattedEn,
            cityName = cityName,
            isOnline = isOnline,
            onOpenSettings = onOpenSettings,
            onBack = onBack
        )

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Left Panel: Now Playing & Transport Controls
            Surface(
                modifier = Modifier.weight(1.1f).fillMaxHeight(),
                shape = TvSpacing.CardRadius,
                color = NoorColors.DeepNavy,
                border = BorderStroke(1.dp, NoorColors.HairlineBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (playback.isOfflineSource) {
                                if (isAr) "تشغيل محلي دون إنترنت" else "Playing Offline Downloaded File"
                            } else {
                                if (isAr) "مشغل القرآن الكريم — Media3" else "Quran Audio Player — Media3"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (isAr) playback.surahNameAr else playback.surahNameEn,
                            style = MaterialTheme.typography.headlineLarge.copy(color = NoorColors.SoftGold)
                        )
                        Text(
                            text = if (isAr) playback.reciterNameAr else playback.reciterNameEn,
                            style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.MutedText)
                        )
                        val err = if (isAr) playback.errorMessageAr else playback.errorMessageEn
                        if (err != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = err, style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.WarmAlert))
                        }
                    }

                    // Progress bar & time
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val progress = if (playback.durationMs > 0L) {
                            (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        LinearProgressIndicator(
                            progress = { progress },
                            color = NoorColors.AntiqueGold,
                            trackColor = NoorColors.RoyalBlue,
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatAudioTime(playback.positionMs),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = if (playback.isBuffering) (if (isAr) "جارٍ التحميل..." else "Buffering...") else formatAudioTime(playback.durationMs),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }

                    // Transport Controls
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            TvFocusableButton(text = if (isAr) "السابقة" else "Prev", icon = Icons.Default.SkipPrevious, compact = true, onClick = onPrevSurah)
                            TvFocusableButton(text = "-15s", icon = Icons.Default.Replay10, compact = true, onClick = { onSeekBy(-15_000L) })
                            TvFocusableButton(
                                text = if (playback.isPlaying) (if (isAr) "إيقاف" else "Pause") else (if (isAr) "تشغيل" else "Play"),
                                icon = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                isPrimary = true,
                                compact = true,
                                focusRequester = playBtnFocus,
                                onClick = onTogglePlayPause
                            )
                            TvFocusableButton(text = "+15s", icon = Icons.Default.Forward10, compact = true, onClick = { onSeekBy(15_000L) })
                            TvFocusableButton(text = if (isAr) "التالية" else "Next", icon = Icons.Default.SkipNext, compact = true, onClick = onNextSurah)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                TvFocusableButton(
                                    text = "-",
                                    icon = Icons.AutoMirrored.Filled.VolumeDown,
                                    onClick = { onVolumeChange(playback.volume - 0.1f) }
                                )
                                Text(
                                    text = "${(playback.volume * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                                )
                                TvFocusableButton(
                                    text = "+",
                                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                                    onClick = { onVolumeChange(playback.volume + 0.1f) }
                                )
                            }

                            if (activeReciter != null) {
                                val dlKey = "${activeReciter.id}_${playback.surahNumber}"
                                val dl = downloadMap[dlKey]
                                if (dl?.status == "COMPLETED") {
                                    TvFocusableButton(
                                        text = if (isAr) "حذف التنزيل" else "Delete Offline",
                                        icon = Icons.Default.Delete,
                                        onClick = { onDeleteDownload(dlKey) }
                                    )
                                } else {
                                    TvFocusableButton(
                                        text = if (dl?.status == "DOWNLOADING") (if (isAr) "جارٍ التنزيل..." else "Downloading...") else (if (isAr) "تنزيل السورة" else "Download Surah"),
                                        icon = Icons.Default.Download,
                                        onClick = { onDownloadSurah(playback.surahNumber, activeReciter) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Middle Panel: Reciters + Offline Downloads
            Column(
                modifier = Modifier.weight(0.9f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "اختر القارئ" else "Select Reciter",
                    style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(reciters, key = { it.id }) { reciter ->
                        TvFocusableCard(
                            onClick = {
                                selectedReciterId = reciter.id
                                val s = surahs.firstOrNull { it.surahNumber == playback.surahNumber } ?: return@TvFocusableCard
                                onPlaySurah(s, reciter)
                            },
                            isSelected = reciter.id == selectedReciterId
                        ) {
                            Column {
                                Text(
                                    text = if (isAr) reciter.nameAr else reciter.nameEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isAr) reciter.styleAr else reciter.styleEn,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            // Right Panel: Surah Queue
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "السور (${downloads.count { it.status == "COMPLETED" }} محملة)" else "Surahs (${downloads.count { it.status == "COMPLETED" }} Offline)",
                    style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(surahs, key = { it.surahNumber }) { surah ->
                        val key = "${selectedReciterId}_${surah.surahNumber}"
                        val isOffline = downloadMap[key]?.status == "COMPLETED"
                        TvFocusableCard(
                            onClick = { activeReciter?.let { onPlaySurah(surah, it) } },
                            isSelected = surah.surahNumber == playback.surahNumber
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${surah.surahNumber}. ${if (isAr) surah.nameAr else surah.nameEn}",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isOffline) {
                                    Icon(Icons.Default.OfflinePin, contentDescription = null, tint = NoorColors.EmeraldVerified)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrayerTimesScreen(
    language: AppLanguage,
    clock: TvClockState,
    isOnline: Boolean,
    schedule: DailyPrayerSchedule?,
    settings: PrayerSettingsEntity?,
    notifications: List<PrayerNotificationEntity>,
    appSettings: AppSettingsEntity?,
    cities: List<CityLocation>,
    previewingMuezzinId: String?,
    onSelectCity: (CityLocation) -> Unit,
    onTryGps: () -> Unit,
    onSelectMethod: (CalculationMethod) -> Unit,
    onSelectMadhhab: (AsrMadhhab) -> Unit,
    onToggleTimeFormat: (Boolean) -> Unit,
    onAdjustDst: (Int) -> Unit,
    onAdjustOffset: (PrayerType, Int) -> Unit,
    onUpdateNotification: (PrayerNotificationEntity) -> Unit,
    onSelectMuezzin: (MuezzinPreset) -> Unit,
    onPreviewMuezzin: (MuezzinPreset) -> Unit,
    onTestFullScreenAdhan: (PrayerType) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val notifMap = remember(notifications) { notifications.associateBy { it.prayerKey } }
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TvSpacing.SafeAreaHorizontal, vertical = TvSpacing.SafeAreaVertical),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TvTopBar(
            language = language,
            digitalClock = clock.digitalClock,
            gregorianDate = clock.gregorianDate,
            hijriDate = if (isAr) clock.hijriInfo.formattedAr else clock.hijriInfo.formattedEn,
            cityName = schedule?.cityDisplayName ?: "",
            isOnline = isOnline,
            onOpenSettings = onOpenSettings,
            onBack = onBack,
            backFocusRequester = firstFocus
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Source + Last Updated + Next Countdown
            item {
                Surface(
                    shape = TvSpacing.CardRadius,
                    color = NoorColors.DeepNavy,
                    border = BorderStroke(1.dp, NoorColors.HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val updatedText = SimpleDateFormat("HH:mm:ss", Locale.US)
                                .format(Date(schedule?.lastCalculatedMillis ?: System.currentTimeMillis()))
                            Text(
                                text = "${schedule?.cityDisplayName ?: ""} · ${schedule?.methodDisplayName ?: ""}",
                                style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                            )
                            Text(
                                text = if (isAr) "محسوب فلكياً محلياً · آخر تحديث $updatedText" else "Astronomical local calculation · Last updated $updatedText",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = PrayerTimesCalculator.formatCountdown(schedule?.countdownMillis ?: 0L),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    color = NoorColors.AntiqueGold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            TvFocusableButton(
                                text = if (isAr) "معاينة شاشة الأذان" else "Test Adhan Screen",
                                icon = Icons.Default.NotificationsActive,
                                isPrimary = true,
                                onClick = { onTestFullScreenAdhan(schedule?.nextPrayer?.type ?: PrayerType.MAGHRIB) }
                            )
                        }
                    }
                }
            }

            // Per-prayer time + offset + Adhan + 10m + 5m controls
            items(schedule?.entries.orEmpty(), key = { it.type.key }) { entry ->
                val cfg = notifMap[entry.type.key] ?: PrayerNotificationEntity(entry.type.key, true, true, false)
                val offsetMin = when (entry.type) {
                    PrayerType.FAJR -> settings?.fajrOffsetMin ?: 0
                    PrayerType.SUNRISE -> settings?.sunriseOffsetMin ?: 0
                    PrayerType.DHUHR -> settings?.dhuhrOffsetMin ?: 0
                    PrayerType.ASR -> settings?.asrOffsetMin ?: 0
                    PrayerType.MAGHRIB -> settings?.maghribOffsetMin ?: 0
                    PrayerType.ISHA -> settings?.ishaOffsetMin ?: 0
                }

                Surface(
                    shape = TvSpacing.ButtonRadius,
                    color = if (entry.isNext) NoorColors.RoyalBlue else NoorColors.DeepNavy,
                    border = BorderStroke(1.dp, if (entry.isNext) NoorColors.AntiqueGold else NoorColors.SubtleHairline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(190.dp)) {
                            Text(
                                text = if (isAr) entry.type.nameAr else entry.type.nameEn,
                                style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                            )
                            Text(
                                text = entry.formattedTime,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            TvFocusableButton(text = "-1m", onClick = { onAdjustOffset(entry.type, -1) })
                            Text(
                                text = "${if (offsetMin >= 0) "+" else ""}${offsetMin}m",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                            )
                            TvFocusableButton(text = "+1m", onClick = { onAdjustOffset(entry.type, 1) })
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TvFocusableButton(
                                text = if (isAr) {
                                    if (cfg.adhanEnabled) "الأذان: مفعل" else "الأذان: متوقف"
                                } else {
                                    if (cfg.adhanEnabled) "Adhan: On" else "Adhan: Off"
                                },
                                isSelected = cfg.adhanEnabled,
                                onClick = { onUpdateNotification(cfg.copy(adhanEnabled = !cfg.adhanEnabled)) }
                            )
                            TvFocusableButton(
                                text = if (isAr) "قبل ١٠ د" else "-10m Alert",
                                isSelected = cfg.remind10MinBefore,
                                onClick = { onUpdateNotification(cfg.copy(remind10MinBefore = !cfg.remind10MinBefore)) }
                            )
                            TvFocusableButton(
                                text = if (isAr) "قبل ٥ د" else "-5m Alert",
                                isSelected = cfg.remind5MinBefore,
                                onClick = { onUpdateNotification(cfg.copy(remind5MinBefore = !cfg.remind5MinBefore)) }
                            )
                        }
                    }
                }
            }

            // Muezzin Library & Preview
            item {
                Text(
                    text = if (isAr) "مكتبة المؤذنين والمعاينة الصوتية" else "Muezzin Library & Preview",
                    style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MuezzinPreset.entries.forEach { preset ->
                        val selected = appSettings?.selectedMuezzinId == preset.id
                        val previewing = previewingMuezzinId == preset.id
                        TvFocusableCard(
                            onClick = { onSelectMuezzin(preset) },
                            isSelected = selected,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isAr) preset.nameAr else preset.nameEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TvFocusableButton(
                                        text = if (previewing) (if (isAr) "إيقاف المعاينة" else "Stop") else (if (isAr) "معاينة" else "Preview"),
                                        onClick = { onPreviewMuezzin(preset) }
                                    )
                                    if (selected) {
                                        Text(
                                            text = if (isAr) "محدد" else "Active",
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Method, Madhhab, Format, DST, GPS & City selector
            item {
                Text(
                    text = if (isAr) "إعدادات الحساب والمدينة" else "Calculation Method & City",
                    style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalculationMethod.entries.forEach { m ->
                        TvFocusableButton(
                            text = if (isAr) m.nameAr else m.nameEn,
                            isSelected = settings?.calculationMethod == m.id,
                            compact = true,
                            onClick = { onSelectMethod(m) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AsrMadhhab.entries.forEach { mad ->
                        TvFocusableButton(
                            text = if (isAr) mad.nameAr else mad.nameEn,
                            isSelected = settings?.asrMadhhab == mad.id,
                            compact = true,
                            onClick = { onSelectMadhhab(mad) }
                        )
                    }
                    TvFocusableButton(
                        text = if (settings?.use24HourFormat == true) (if (isAr) "نظام ٢٤ ساعة" else "24-Hour") else (if (isAr) "نظام ١٢ ساعة" else "12-Hour"),
                        compact = true,
                        onClick = { onToggleTimeFormat(!(settings?.use24HourFormat ?: false)) }
                    )
                    TvFocusableButton(
                        text = if ((settings?.dstOffsetMinutes ?: 0) == 60) (if (isAr) "التوقيت الصيفي: +١ س" else "DST: +1h") else (if (isAr) "التوقيت الصيفي: ٠" else "DST: Off"),
                        compact = true,
                        onClick = { onAdjustDst(if ((settings?.dstOffsetMinutes ?: 0) == 60) 0 else 60) }
                    )
                    TvFocusableButton(
                        text = if (isAr) "تحديد عبر GPS (اختياري)" else "Use GPS (Optional)",
                        icon = Icons.Default.MyLocation,
                        compact = true,
                        onClick = onTryGps
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                cities.chunked(5).forEach { rowCities ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowCities.forEach { city ->
                            TvFocusableButton(
                                text = if (isAr) city.nameAr else city.nameEn,
                                isSelected = settings?.cityId == city.id,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectCity(city) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatAudioTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
