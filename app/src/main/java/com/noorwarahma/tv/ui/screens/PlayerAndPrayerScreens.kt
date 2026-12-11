package com.noorwarahma.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorwarahma.tv.data.local.entity.*
import com.noorwarahma.tv.domain.model.*
import com.noorwarahma.tv.media.QuranPlaybackState
import com.noorwarahma.tv.prayer.HijriDateConverter
import com.noorwarahma.tv.prayer.PrayerTimesCalculator
import com.noorwarahma.tv.presentation.TvClockState
import com.noorwarahma.tv.ui.components.TvFocusableButton
import com.noorwarahma.tv.ui.components.TvFocusableCard
import com.noorwarahma.tv.ui.components.TvTopBar
import com.noorwarahma.tv.ui.theme.NoorColors
import com.noorwarahma.tv.ui.theme.TvSpacing
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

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
                color = NoorColors.CardEmerald,
                border = BorderStroke(1.dp, NoorColors.HairlineBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(22.dp),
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
                            trackColor = NoorColors.ActiveOliveFill,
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
                                    compact = true,
                                    onClick = { onVolumeChange(playback.volume - 0.1f) }
                                )
                                Text(
                                    text = "${(playback.volume * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                                )
                                TvFocusableButton(
                                    text = "+",
                                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                                    compact = true,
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
                                        compact = true,
                                        onClick = { onDeleteDownload(dlKey) }
                                    )
                                } else {
                                    TvFocusableButton(
                                        text = if (dl?.status == "DOWNLOADING") (if (isAr) "جارٍ التنزيل..." else "Downloading...") else (if (isAr) "تنزيل السورة" else "Download Surah"),
                                        icon = Icons.Default.Download,
                                        compact = true,
                                        onClick = { onDownloadSurah(playback.surahNumber, activeReciter) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Middle Panel: Reciters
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

/**
 * Panel 2 of the Reference Collage: مواقيت الصلاة — الجدول الأسبوعي
 * Features: 7-day interactive weekly strip, 2-card Selected Day + Next Prayer banner,
 * 6 daily prayer rows with status (مكتمل / قادم) & bronze-gold highlight,
 * plus clean on-demand Adhan/Reminders/Muezzin/City/Method Settings overlay.
 */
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
    onComputeScheduleForDay: (Int) -> List<PrayerTimeEntry>,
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
    var selectedDayOffset by remember { mutableIntStateOf(0) }
    var showAdhanSettingsModal by remember { mutableStateOf(false) }
    val notifMap = remember(notifications) { notifications.associateBy { it.prayerKey } }
    val firstDayFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstDayFocus.requestFocus() } }

    val tz = TimeZone.getTimeZone(settings?.timeZoneId ?: TimeZone.getDefault().id)
    val locale = if (isAr) Locale("ar") else Locale.ENGLISH

    val weekDays = remember(settings, clock.gregorianDate, language) {
        (0..6).map { offset ->
            val cal = Calendar.getInstance(tz).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val dayName = SimpleDateFormat("EEEE", locale).apply { timeZone = tz }.format(cal.time)
            val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()
            val gregorianFull = SimpleDateFormat("d MMM yyyy", locale).apply { timeZone = tz }.format(cal.time)
            val hijri = HijriDateConverter.fromGregorian(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            QuadDayMeta(offset, dayName, dayNum, hijri, gregorianFull)
        }
    }

    val selectedDayMeta = weekDays.getOrNull(selectedDayOffset) ?: weekDays.first()
    val displayedEntries = remember(selectedDayOffset, schedule, settings) {
        if (selectedDayOffset == 0 && schedule != null) schedule.entries
        else onComputeScheduleForDay(selectedDayOffset)
    }
    val nextPrayerEntry = schedule?.nextPrayer

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = TvSpacing.SafeAreaHorizontal, vertical = TvSpacing.SafeAreaVertical),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Centered Screen Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isAr) "مواقيت الصلاة" else "Prayer Times",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        color = NoorColors.SoftGold,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = if (isAr) "الجدول الأسبوعي" else "Weekly Schedule",
                    style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                )
            }

            // 7-Day Horizontal Selector Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                weekDays.forEach { d ->
                    val isSel = d.offset == selectedDayOffset
                    Surface(
                        onClick = { selectedDayOffset = d.offset },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) NoorColors.ActiveOliveFill else NoorColors.CardEmerald,
                        border = BorderStroke(
                            width = if (isSel) 1.6.dp else 1.dp,
                            color = if (isSel) NoorColors.AntiqueGold else NoorColors.SubtleHairline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .then(if (d.offset == 0) Modifier else Modifier)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = d.dayName,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (isSel) NoorColors.SoftGold else NoorColors.MutedText,
                                    fontSize = 12.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = d.dayNumber,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (isSel) NoorColors.Ivory else NoorColors.SoftGold,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }
            }

            // 2-Card Summary Row: Selected Day + Next Prayer Bronze-Gold Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Selected Day Card
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = NoorColors.CardEmerald,
                    border = BorderStroke(1.dp, NoorColors.SubtleHairline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = selectedDayMeta.dayName,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = NoorColors.Ivory,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = if (isAr) selectedDayMeta.hijri.formattedAr else selectedDayMeta.hijri.formattedEn,
                                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                            )
                            Text(
                                text = selectedDayMeta.gregorianDate,
                                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Mosque,
                            contentDescription = null,
                            tint = NoorColors.MutedGold.copy(alpha = 0.28f),
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                // Next Prayer Bronze-Gold Gradient Card
                Surface(
                    onClick = { showAdhanSettingsModal = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, NoorColors.AntiqueGold)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NoorColors.BronzeHighlightBrush)
                            .padding(horizontal = 20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isAr) "الصلاة القادمة" else "Next Prayer",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = NoorColors.SoftGold,
                                        fontSize = 12.sp
                                    )
                                )
                                Text(
                                    text = nextPrayerEntry?.let { if (isAr) it.type.nameAr else it.type.nameEn } ?: "--",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        color = NoorColors.Ivory,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = nextPrayerEntry?.formattedTime ?: "--:--",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        color = NoorColors.Ivory,
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Mosque,
                                contentDescription = null,
                                tint = NoorColors.SoftGold,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }

            // 6 Prayer List Rows (Matching exact visual hierarchy of Panel 2)
            val nowMs = System.currentTimeMillis()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                displayedEntries.forEachIndexed { idx, entry ->
                    val isNextRow = selectedDayOffset == 0 && entry.isNext
                    val isCompleted = selectedDayOffset == 0 && entry.epochMillis < nowMs
                    val cfg = notifMap[entry.type.key]
                    val statusLabel = when {
                        isCompleted -> if (isAr) "مكتمل" else "Completed"
                        else -> if (isAr) "قادم" else "Upcoming"
                    }

                    Surface(
                        onClick = { showAdhanSettingsModal = true },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isNextRow) Color.Transparent else NoorColors.CardEmerald,
                        border = BorderStroke(
                            width = if (isNextRow) 1.4.dp else 1.dp,
                            color = if (isNextRow) NoorColors.AntiqueGold else NoorColors.SubtleHairline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .then(if (idx == 0) Modifier else Modifier)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (isNextRow) Modifier.background(NoorColors.BronzeHighlightBrush) else Modifier
                                )
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.width(170.dp)
                                ) {
                                    Icon(
                                        imageVector = prayerTypeIcon(entry.type),
                                        contentDescription = null,
                                        tint = if (isNextRow) NoorColors.SoftGold else NoorColors.AntiqueGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isAr) entry.type.nameAr else entry.type.nameEn,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = NoorColors.Ivory,
                                            fontWeight = if (isNextRow) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }

                                Text(
                                    text = entry.formattedTime,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        color = NoorColors.Ivory,
                                        fontWeight = if (isNextRow) FontWeight.Bold else FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    )
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (cfg?.adhanEnabled == true) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = if (isNextRow) NoorColors.SoftGold else NoorColors.MutedGold,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = if (isNextRow) NoorColors.SoftGold else NoorColors.MutedText
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Subtle compact utility footer to open Adhan Alerts, Offsets, Muezzin & City Drawer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${schedule?.cityDisplayName ?: ""} · ${schedule?.methodDisplayName ?: ""}",
                    style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvFocusableButton(
                        text = if (isAr) "تنبيهات الأذان والمؤذن والمدينة" else "Adhan, Muezzin & City",
                        icon = Icons.Default.Tune,
                        compact = true,
                        focusRequester = firstDayFocus,
                        onClick = { showAdhanSettingsModal = true }
                    )
                    TvFocusableButton(
                        text = if (isAr) "معاينة الأذان" else "Test Adhan",
                        icon = Icons.Default.NotificationsActive,
                        isPrimary = true,
                        compact = true,
                        onClick = { onTestFullScreenAdhan(schedule?.nextPrayer?.type ?: PrayerType.MAGHRIB) }
                    )
                }
            }
        }

        // Full Decoupled Adhan / Reminder / Offset / Muezzin / City Configuration Overlay
        if (showAdhanSettingsModal) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                shape = TvSpacing.CardRadius,
                color = NoorColors.EmeraldCanvas.copy(alpha = 0.98f),
                border = BorderStroke(1.5.dp, NoorColors.AntiqueGold)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) "إعدادات الأذان والتذكيرات والمؤذن والمدينة" else "Adhan Alerts, Muezzin & City Settings",
                            style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.SoftGold)
                        )
                        TvFocusableButton(
                            text = if (isAr) "إغلاق" else "Close",
                            icon = Icons.Default.Close,
                            isPrimary = true,
                            compact = true,
                            onClick = { showAdhanSettingsModal = false }
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                                shape = RoundedCornerShape(10.dp),
                                color = NoorColors.CardEmerald,
                                border = BorderStroke(1.dp, NoorColors.SubtleHairline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${if (isAr) entry.type.nameAr else entry.type.nameEn} (${entry.formattedTime})",
                                        style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold),
                                        modifier = Modifier.width(175.dp)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TvFocusableButton(text = "-1m", compact = true, onClick = { onAdjustOffset(entry.type, -1) })
                                        Text(
                                            text = "${if (offsetMin >= 0) "+" else ""}${offsetMin}m",
                                            style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.Ivory)
                                        )
                                        TvFocusableButton(text = "+1m", compact = true, onClick = { onAdjustOffset(entry.type, 1) })
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TvFocusableButton(
                                            text = if (isAr) {
                                                if (cfg.adhanEnabled) "أذان ✓" else "أذان ✕"
                                            } else {
                                                if (cfg.adhanEnabled) "Adhan ✓" else "Adhan ✕"
                                            },
                                            isSelected = cfg.adhanEnabled,
                                            compact = true,
                                            onClick = { onUpdateNotification(cfg.copy(adhanEnabled = !cfg.adhanEnabled)) }
                                        )
                                        TvFocusableButton(
                                            text = if (isAr) "-10 د" else "-10m",
                                            isSelected = cfg.remind10MinBefore,
                                            compact = true,
                                            onClick = { onUpdateNotification(cfg.copy(remind10MinBefore = !cfg.remind10MinBefore)) }
                                        )
                                        TvFocusableButton(
                                            text = if (isAr) "-5 د" else "-5m",
                                            isSelected = cfg.remind5MinBefore,
                                            compact = true,
                                            onClick = { onUpdateNotification(cfg.copy(remind5MinBefore = !cfg.remind5MinBefore)) }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = if (isAr) "المؤذن" else "Muezzin",
                                style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MuezzinPreset.entries.forEach { preset ->
                                    val selected = appSettings?.selectedMuezzinId == preset.id
                                    val previewing = previewingMuezzinId == preset.id
                                    TvFocusableCard(
                                        onClick = { onSelectMuezzin(preset) },
                                        isSelected = selected,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = if (isAr) preset.nameAr else preset.nameEn,
                                                style = MaterialTheme.typography.bodyLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            TvFocusableButton(
                                                text = if (previewing) (if (isAr) "إيقاف" else "Stop") else (if (isAr) "استماع" else "Preview"),
                                                compact = true,
                                                onClick = { onPreviewMuezzin(preset) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = if (isAr) "طريقة الحساب والمدينة" else "Calculation Method & City",
                                style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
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
                                AsrMadhhab.entries.forEach { mad ->
                                    TvFocusableButton(
                                        text = if (isAr) mad.nameAr else mad.nameEn,
                                        isSelected = settings?.asrMadhhab == mad.id,
                                        compact = true,
                                        onClick = { onSelectMadhhab(mad) }
                                    )
                                }
                                TvFocusableButton(
                                    text = if (settings?.use24HourFormat == true) (if (isAr) "٢٤ ساعة" else "24h") else (if (isAr) "١٢ ساعة" else "12h"),
                                    compact = true,
                                    onClick = { onToggleTimeFormat(!(settings?.use24HourFormat ?: false)) }
                                )
                                TvFocusableButton(
                                    text = if ((settings?.dstOffsetMinutes ?: 0) == 60) (if (isAr) "صيفي +1س" else "DST +1h") else (if (isAr) "صيفي 0" else "DST 0"),
                                    compact = true,
                                    onClick = { onAdjustDst(if ((settings?.dstOffsetMinutes ?: 0) == 60) 0 else 60) }
                                )
                                TvFocusableButton(
                                    text = if (isAr) "GPS اختياري" else "Optional GPS",
                                    icon = Icons.Default.MyLocation,
                                    compact = true,
                                    onClick = onTryGps
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                cities.forEach { city ->
                                    TvFocusableButton(
                                        text = if (isAr) city.nameAr else city.nameEn,
                                        isSelected = settings?.cityId == city.id,
                                        compact = true,
                                        onClick = { onSelectCity(city) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class QuadDayMeta(
    val offset: Int,
    val dayName: String,
    val dayNumber: String,
    val hijri: HijriDateInfo,
    val gregorianDate: String
)

private fun formatAudioTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
