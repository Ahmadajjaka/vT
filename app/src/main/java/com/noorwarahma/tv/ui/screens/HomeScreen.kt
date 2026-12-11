package com.noorwarahma.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorwarahma.tv.R
import com.noorwarahma.tv.data.local.entity.FavoriteEntity
import com.noorwarahma.tv.data.local.entity.QuranLastReadEntity
import com.noorwarahma.tv.domain.model.AppLanguage
import com.noorwarahma.tv.domain.model.DailyPrayerSchedule
import com.noorwarahma.tv.domain.model.PrayerType
import com.noorwarahma.tv.media.QuranPlaybackState
import com.noorwarahma.tv.prayer.PrayerTimesCalculator
import com.noorwarahma.tv.presentation.TvClockState
import com.noorwarahma.tv.ui.components.CrescentEmblem
import com.noorwarahma.tv.ui.components.PersistentAudioBar
import com.noorwarahma.tv.ui.components.TvFocusableCard
import com.noorwarahma.tv.ui.theme.NoorColors
import com.noorwarahma.tv.ui.theme.TvSpacing

data class TvServiceTile(
    val route: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val icon: ImageVector
)

val homeServiceTiles = listOf(
    TvServiceTile("quran_hub", "القرآن الكريم", "Holy Quran", "المصحف والسور والفهارس", "Mushaf, Surahs & Search", Icons.Default.MenuBook),
    TvServiceTile("prayer_times", "الأذان ومواقيت الصلاة", "Adhan & Prayers", "الحساب الفلكي والتنبيهات", "Schedule & Adhan Alerts", Icons.Default.AccessTime),
    TvServiceTile("adhkar", "الأذكار", "Adhkar", "الصباح والمساء والنوم والصلاة", "Morning, Evening & Prayer", Icons.Default.AutoAwesome),
    TvServiceTile("duas", "الأدعية", "Duas", "أدعية قرآنية ونبوية موثقة", "Quranic & Prophetic Duas", Icons.Default.VolunteerActivism),
    TvServiceTile("tasbih", "السبحة الإلكترونية", "Tasbih", "عدّاد تلفزيوني عبر زر OK", "OK-Key TV Counter & Log", Icons.Default.TouchApp),
    TvServiceTile("qibla", "القبلة", "Qibla", "الاتجاه والمسافة إلى مكة", "Bearing & Distance to Kaaba", Icons.Default.Explore),
    TvServiceTile("library", "المكتبة الإسلامية", "Islamic Library", "آية الكرسي والتقويم الهجري", "Ayat al-Kursi & Hijri Events", Icons.Default.LibraryBooks),
    TvServiceTile("assistant", "المساعد الإسلامي", "Islamic Assistant", "بحث محلي في النصوص الموثقة", "Offline Verified Search", Icons.Default.Search),
    TvServiceTile("settings", "الإعدادات", "Settings", "اللغة والخطوط والمؤذن والنسخ", "Language, Audio & Privacy", Icons.Default.Settings)
)

@Composable
fun TvHomeScreen(
    language: AppLanguage,
    clock: TvClockState,
    schedule: DailyPrayerSchedule?,
    lastRead: QuranLastReadEntity?,
    favorites: List<FavoriteEntity>,
    playback: QuranPlaybackState,
    isOnline: Boolean,
    lastFocusedKey: String,
    onFocusKeyChanged: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onContinueLastRead: () -> Unit,
    onToggleAudio: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val heroFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { heroFocusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TvSpacing.SafeAreaHorizontal, vertical = TvSpacing.SafeAreaVertical),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Dusk Mosque Hero Banner (matches Panel 1 top hero)
        TvFocusableCard(
            onClick = onContinueLastRead,
            focusRequester = heroFocusRequester,
            onFocused = { onFocusKeyChanged("hero_next_prayer") },
            padding = PaddingValues(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.25f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.bg_mosque_night),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    NoorColors.EmeraldCanvas.copy(alpha = 0.85f),
                                    NoorColors.DeepEmerald.copy(alpha = 0.35f),
                                    NoorColors.EmeraldCanvas.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp, vertical = 20.dp)
                ) {
                    // Crescent emblem top-left in RTL / top-right in LTR
                    CrescentEmblem(
                        size = 44.dp,
                        tint = NoorColors.SoftGold,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                    // Hero Brand Title + Tagline on Primary Side
                    Column(
                        modifier = Modifier.align(Alignment.TopStart),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isAr) "نور ورحمة" else "Noor Wa Rahma",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 42.sp,
                                color = NoorColors.SoftGold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = if (isAr) "هداية في لحظة" else "Guidance in Every Moment",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = NoorColors.Ivory.copy(alpha = 0.92f),
                                fontSize = 16.sp
                            )
                        )
                    }
                    // Subtle last-read resume line at bottom-start
                    val resumeLabel = if (lastRead != null) {
                        if (isAr) "متابعة: ${lastRead.surahNameAr} · ص ${lastRead.pageNumber}"
                        else "Resume: ${lastRead.surahNameEn} · Page ${lastRead.pageNumber}"
                    } else {
                        if (isAr) "فتح المصحف الشريف · ص ١" else "Open Holy Mushaf · Page 1"
                    }
                    Text(
                        text = "$resumeLabel · ${schedule?.cityDisplayName ?: ""}",
                        style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.SoftGold),
                        modifier = Modifier.align(Alignment.BottomStart)
                    )
                }
            }
        }

        // 2. Three Equal Middle Summary Cards: Today | Time Remaining | Current Time
        val entries = schedule?.entries.orEmpty()
        val nextPrayer = schedule?.nextPrayer
        val currentPrayer = remember(entries, nextPrayer) {
            val nextIdx = entries.indexOfFirst { it.isNext }
            when {
                nextIdx > 0 -> entries[nextIdx - 1]
                entries.isNotEmpty() -> entries.last()
                else -> null
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.75f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 1 (Start/Right in RTL): اليوم (Hijri + Gregorian)
            TvFocusableCard(
                onClick = { onNavigate("library") },
                containerColor = NoorColors.CardEmerald,
                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isAr) "اليوم" else "Today",
                        style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                    )
                    Text(
                        text = if (isAr) clock.hijriInfo.formattedAr else clock.hijriInfo.formattedEn,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = NoorColors.Ivory,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = clock.gregorianDate,
                        style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Card 2 (Center): الوقت المتبقي للقادمة
            TvFocusableCard(
                onClick = { onNavigate("prayer_times") },
                containerColor = NoorColors.CardEmerald,
                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isAr) "الوقت المتبقي للقادمة" else "Time Until Next Prayer",
                        style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mosque,
                            contentDescription = null,
                            tint = NoorColors.AntiqueGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = nextPrayer?.let { if (isAr) it.type.nameAr else it.type.nameEn } ?: "--",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = NoorColors.SoftGold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Text(
                        text = PrayerTimesCalculator.formatCountdown(schedule?.countdownMillis ?: 0L),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = NoorColors.Ivory,
                            fontFeatureSettings = "tnum",
                            fontSize = 24.sp
                        ),
                        maxLines = 1
                    )
                }
            }

            // Card 3 (End/Left in RTL): الوقت الحالي
            TvFocusableCard(
                onClick = { onNavigate("prayer_times") },
                containerColor = NoorColors.CardEmerald,
                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isAr) "الوقت الحالي" else "Current Time",
                        style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                    )
                    Text(
                        text = currentPrayer?.let { if (isAr) it.type.nameAr else it.type.nameEn } ?: (schedule?.cityDisplayName ?: ""),
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = NoorColors.Ivory,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = clock.digitalClock,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = NoorColors.SoftGold,
                            fontFeatureSettings = "tnum",
                            fontSize = 24.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        // Optional Persistent Mini Audio Bar strictly when reciting/playing
        PersistentAudioBar(
            language = language,
            playback = playback,
            onTogglePlay = onToggleAudio,
            onOpenPlayer = { onNavigate("quran_player") }
        )

        // 3. Bottom Daily Prayer Strip (مواقيت الصلاة لليوم)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.78f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "مواقيت الصلاة لليوم" else "Today's Prayer Times",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = NoorColors.SoftGold,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = schedule?.cityDisplayName ?: "",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                entries.forEach { entry ->
                    val cardBg = if (entry.isNext) NoorColors.ActiveOliveFill else NoorColors.CardEmerald
                    Surface(
                        onClick = { onNavigate("prayer_times") },
                        shape = RoundedCornerShape(12.dp),
                        color = cardBg,
                        border = BorderStroke(
                            width = if (entry.isNext) 1.8.dp else 1.dp,
                            color = if (entry.isNext) NoorColors.AntiqueGold else NoorColors.SubtleHairline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(
                                imageVector = prayerTypeIcon(entry.type),
                                contentDescription = null,
                                tint = if (entry.isNext) NoorColors.SoftGold else NoorColors.MutedGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isAr) entry.type.nameAr else entry.type.nameEn,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (entry.isNext) NoorColors.SoftGold else NoorColors.Ivory,
                                    fontWeight = if (entry.isNext) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = entry.formattedTime,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = if (entry.isNext) NoorColors.SoftGold else NoorColors.Ivory,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                    fontSize = 17.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

fun prayerTypeIcon(type: PrayerType): ImageVector = when (type) {
    PrayerType.FAJR -> Icons.Default.NightsStay
    PrayerType.SUNRISE -> Icons.Default.WbTwilight
    PrayerType.DHUHR -> Icons.Default.WbSunny
    PrayerType.ASR -> Icons.Default.LightMode
    PrayerType.MAGHRIB -> Icons.Default.WbTwilight
    PrayerType.ISHA -> Icons.Default.Bedtime
}
