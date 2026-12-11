package com.noorwarahma.tv.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.noorwarahma.tv.media.QuranPlaybackState
import com.noorwarahma.tv.prayer.PrayerTimesCalculator
import com.noorwarahma.tv.presentation.TvClockState
import com.noorwarahma.tv.ui.components.CrescentEmblem
import com.noorwarahma.tv.ui.components.PersistentAudioBar
import com.noorwarahma.tv.ui.components.TvFocusableCard
import com.noorwarahma.tv.ui.components.TvTopBar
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
    TvServiceTile("quran_hub", "القرآن الكريم", "Holy Quran", "المصحف والسور والفهارس", "Mushaf, Surahs & Search", Icons.AutoMirrored.Filled.MenuBook),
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
    val serviceFocusRequesters = remember { homeServiceTiles.associate { it.route to FocusRequester() } }

    LaunchedEffect(Unit) {
        val target = serviceFocusRequesters[lastFocusedKey] ?: heroFocusRequester
        runCatching { target.requestFocus() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TvSpacing.SafeAreaHorizontal, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TvTopBar(
                language = language,
                digitalClock = clock.digitalClock,
                gregorianDate = clock.gregorianDate,
                hijriDate = if (isAr) clock.hijriInfo.formattedAr else clock.hijriInfo.formattedEn,
                cityName = schedule?.cityDisplayName ?: if (isAr) "مكة المكرمة" else "Makkah",
                isOnline = isOnline,
                onOpenSettings = {
                    onFocusKeyChanged("settings")
                    onNavigate("settings")
                }
            )
        }

        // Dominant Center Hero Card — Next Prayer + Live Countdown
        item {
            TvFocusableCard(
                onClick = {
                    onFocusKeyChanged("hero_next_prayer")
                    onNavigate("prayer_times")
                },
                focusRequester = heroFocusRequester,
                onFocused = { onFocusKeyChanged("hero_next_prayer") },
                padding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize().clip(TvSpacing.CardRadius)) {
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
                                        NoorColors.MidnightNavy.copy(alpha = 0.94f),
                                        NoorColors.MidnightNavy.copy(alpha = 0.72f),
                                        NoorColors.MidnightNavy.copy(alpha = 0.45f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 28.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isAr) "الصلاة القادمة" else "NEXT PRAYER",
                                style = MaterialTheme.typography.labelLarge.copy(color = NoorColors.SoftGold)
                            )
                            val nextPrayer = schedule?.nextPrayer
                            val prayerTitle = if (nextPrayer != null) {
                                if (isAr) nextPrayer.type.nameAr else nextPrayer.type.nameEn
                            } else "--"
                            Text(
                                text = prayerTitle,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 40.sp,
                                    color = NoorColors.Ivory
                                )
                            )
                            Text(
                                text = "${schedule?.cityDisplayName ?: ""} · ${schedule?.methodDisplayName ?: ""}",
                                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (isAr) "موعد الأذان" else "PRAYER TIME",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = schedule?.nextPrayer?.formattedTime ?: "--:--",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        color = NoorColors.SoftGold,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (isAr) "العد التنازلي" else "COUNTDOWN",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = PrayerTimesCalculator.formatCountdown(schedule?.countdownMillis ?: 0L),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 42.sp,
                                        color = NoorColors.AntiqueGold,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                            CrescentEmblem(size = 56.dp)
                        }
                    }
                }
            }
        }

        // 6-Prayer Horizontal Strip
        item {
            val entries = schedule?.entries.orEmpty()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                entries.forEach { entry ->
                    TvFocusableCard(
                        onClick = { onNavigate("prayer_times") },
                        isSelected = entry.isNext,
                        containerColor = if (entry.isNext) NoorColors.RoyalBlue else NoorColors.DeepNavy,
                        padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isAr) entry.type.nameAr else entry.type.nameEn,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (entry.isNext) NoorColors.SoftGold else NoorColors.MutedText,
                                    fontWeight = if (entry.isNext) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = entry.formattedTime,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = NoorColors.Ivory,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Persistent Mini Audio Bar if active
        item {
            PersistentAudioBar(
                language = language,
                playback = playback,
                onTogglePlay = onToggleAudio,
                onOpenPlayer = { onNavigate("quran_player") }
            )
        }

        // Continue User Activity Strip
        item {
            Text(
                text = if (isAr) "متابعة نشاطك" else "Continue Activity",
                style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    TvFocusableCard(
                        onClick = onContinueLastRead,
                        modifier = Modifier.width(260.dp)
                    ) {
                        Column {
                            Text(
                                text = if (isAr) "متابعة آخر قراءة" else "Continue Reading",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (lastRead != null) {
                                    if (isAr) "${lastRead.surahNameAr} · ص ${lastRead.pageNumber}" else "${lastRead.surahNameEn} · Page ${lastRead.pageNumber}"
                                } else {
                                    if (isAr) "سورة الفاتحة · صفحة ١" else "Al-Faatiha · Page 1"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                item {
                    TvFocusableCard(
                        onClick = { onNavigate("quran_player") },
                        modifier = Modifier.width(240.dp)
                    ) {
                        Column {
                            Text(
                                text = if (isAr) "آخر تلاوة صوتية" else "Last Recitation",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isAr) playback.surahNameAr else playback.surahNameEn,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                item {
                    TvFocusableCard(
                        onClick = { onNavigate("library") },
                        modifier = Modifier.width(220.dp)
                    ) {
                        Column {
                            Text(
                                text = if (isAr) "المفضلة" else "Favorites",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isAr) "${favorites.size} عنصر محفوظ" else "${favorites.size} Saved Items",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
                item {
                    TvFocusableCard(
                        onClick = { onNavigate("adhkar") },
                        modifier = Modifier.width(240.dp)
                    ) {
                        Column {
                            Text(
                                text = if (isAr) "الأذكار اليومية" else "Daily Adhkar",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isAr) "أذكار الصباح والمساء" else "Morning & Evening Adhkar",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 9-Service Hub Grid
        item {
            Text(
                text = if (isAr) "الخدمات الإسلامية" else "Islamic Services",
                style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
            )
            Spacer(modifier = Modifier.height(10.dp))
            // Use deterministic 3x3 rows inside LazyColumn for predictable TV D-pad Up/Down navigation
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                homeServiceTiles.chunked(3).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            TvFocusableCard(
                                onClick = {
                                    onFocusKeyChanged(tile.route)
                                    onNavigate(tile.route)
                                },
                                focusRequester = serviceFocusRequesters[tile.route],
                                onFocused = { onFocusKeyChanged(tile.route) },
                                modifier = Modifier.weight(1f)
                            ) { isFocused ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = null,
                                        tint = if (isFocused) NoorColors.SoftGold else NoorColors.AntiqueGold,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Column {
                                        Text(
                                            text = if (isAr) tile.titleAr else tile.titleEn,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = NoorColors.Ivory
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isAr) tile.subtitleAr else tile.subtitleEn,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
