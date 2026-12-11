package com.noorwarahma.tv.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorwarahma.tv.data.local.entity.*
import com.noorwarahma.tv.domain.assistant.OfflineIslamicAssistant
import com.noorwarahma.tv.domain.model.AppLanguage
import com.noorwarahma.tv.domain.model.AyahRepeatMode
import com.noorwarahma.tv.domain.model.QuranVerificationReport
import com.noorwarahma.tv.media.QuranPlaybackState
import com.noorwarahma.tv.presentation.TvClockState
import com.noorwarahma.tv.ui.components.OrnateMushafBorder
import com.noorwarahma.tv.ui.components.OrnamentalSurahMedallion
import com.noorwarahma.tv.ui.components.TvCircularIconButton
import com.noorwarahma.tv.ui.components.TvFocusableButton
import com.noorwarahma.tv.ui.components.TvFocusableCard
import com.noorwarahma.tv.ui.theme.KfgqpcUthmaniFontFamily
import com.noorwarahma.tv.ui.theme.NoorColors
import com.noorwarahma.tv.ui.theme.TvSpacing
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

enum class QuranHubTab(val titleAr: String, val titleEn: String) {
    SURAHS("قائمة السور", "Surahs"),
    JUZ("الأجزاء (٣٠)", "Juz (30)"),
    HIZB("الأحزاب والأرباع", "Hizb (60)"),
    BOOKMARKS("العلامات والمفضلة", "Bookmarks & Favorites")
}

enum class MushafPaperAppearance(val labelAr: String, val labelEn: String) {
    MANUSCRIPT_EMERALD("مصحف زمردي", "Emerald Manuscript"),
    IVORY_PAPER("ورق عاجي", "Ivory Paper"),
    NIGHT_OBSIDIAN("قراءة ليلية", "Night Mode")
}

/**
 * Panel 3 of the Reference Collage: المصحف الشريف — قائمة السور
 * Centered title, rounded search bar filtering both Surahs & Imlaey Ayahs,
 * Surah rows with OrnamentalSurahMedallion, Surah name/ayah count, reading progress bar %, and chevron,
 * plus clean quick jump tabs for Juz (30), Hizb/Rub (60/240), and Bookmarks/Favorites.
 */
@Composable
fun QuranHubScreen(
    language: AppLanguage,
    clock: TvClockState,
    cityName: String,
    isOnline: Boolean,
    surahs: List<QuranSurahEntity>,
    surahProgress: Map<Int, QuranSurahProgressEntity>,
    bookmarks: List<QuranBookmarkEntity>,
    lastRead: QuranLastReadEntity?,
    favorites: List<FavoriteEntity>,
    verificationReport: QuranVerificationReport?,
    onSearchAyahs: suspend (String) -> List<QuranAyahEntity>,
    onOpenReader: (surahNumber: Int, pageNumber: Int) -> Unit,
    onOpenPlayer: (surahNumber: Int) -> Unit,
    onResolveJuzPage: suspend (Int) -> Int,
    onResolveHizbPage: suspend (Int) -> Int,
    onDeleteBookmark: (Long) -> Unit,
    onToggleSurahFavorite: (QuranSurahEntity, Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(QuranHubTab.SURAHS) }
    var searchQuery by remember { mutableStateOf("") }
    var ayahMatches by remember { mutableStateOf<List<QuranAyahEntity>>(emptyList()) }
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    LaunchedEffect(searchQuery) {
        ayahMatches = if (searchQuery.trim().length >= 2) {
            onSearchAyahs(searchQuery)
        } else {
            emptyList()
        }
    }

    val favSurahIds = remember(favorites) {
        favorites.filter { it.itemType == "SURAH" }.map { it.itemId }.toSet()
    }
    val khatmahPercent = remember(lastRead) {
        val page = lastRead?.pageNumber ?: 1
        ((page.toFloat() / 604f) * 100f).toInt().coerceIn(0, 100)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TvSpacing.SafeAreaHorizontal, vertical = TvSpacing.SafeAreaVertical),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Centered Header matching Panel 3 verbatim
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isAr) "المصحف الشريف" else "Holy Quran",
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = NoorColors.SoftGold,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = if (isAr) activeTab.titleAr else activeTab.titleEn,
                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
            )
        }

        // Rounded Search Bar + Compact Resume / Khatmah / Index Switchers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = if (isAr) "ابحث عن سورة أو آية..." else "Search surah or ayah...",
                        color = NoorColors.MutedText
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = NoorColors.MutedGold)
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NoorColors.CardEmerald,
                    unfocusedContainerColor = NoorColors.CardEmerald,
                    focusedBorderColor = NoorColors.AntiqueGold,
                    unfocusedBorderColor = NoorColors.SubtleHairline,
                    focusedTextColor = NoorColors.Ivory,
                    unfocusedTextColor = NoorColors.Ivory
                ),
                modifier = Modifier.weight(1f)
            )

            TvFocusableButton(
                text = if (lastRead != null) {
                    if (isAr) "متابعة ص ${lastRead.pageNumber} ($khatmahPercent%)" else "Resume P.${lastRead.pageNumber}"
                } else {
                    if (isAr) "بدء المصحف" else "Start Mushaf"
                },
                icon = Icons.Default.BookmarkAdded,
                isPrimary = true,
                compact = true,
                focusRequester = firstFocus,
                onClick = {
                    onOpenReader(lastRead?.surahNumber ?: 1, lastRead?.pageNumber ?: 1)
                }
            )
        }

        // Clean Filter Strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(QuranHubTab.entries) { tab ->
                TvFocusableButton(
                    text = if (isAr) tab.titleAr else tab.titleEn,
                    isSelected = activeTab == tab,
                    compact = true,
                    onClick = { activeTab = tab }
                )
            }
            item {
                TvFocusableButton(
                    text = if (isAr) "مشغل التلاوة" else "Audio Player",
                    icon = Icons.Default.Headphones,
                    compact = true,
                    onClick = { onOpenPlayer(lastRead?.surahNumber ?: 1) }
                )
            }
            item {
                val reportLabel = if (verificationReport?.isValid == true) {
                    if (isAr) "٦٠٤ صفحة موثقة" else "604 Pages Verified"
                } else {
                    if (isAr) "جارٍ التحقق..." else "Verifying..."
                }
                Surface(
                    shape = TvSpacing.ButtonRadius,
                    color = NoorColors.CardEmerald,
                    border = BorderStroke(1.dp, NoorColors.SubtleHairline)
                ) {
                    Text(
                        text = reportLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.EmeraldVerified),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Main Content Area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                QuranHubTab.SURAHS -> {
                    val normQ = OfflineIslamicAssistant.normalizeArabic(searchQuery.lowercase())
                    val filteredSurahs = remember(surahs, normQ) {
                        if (normQ.isBlank()) surahs
                        else surahs.filter {
                            OfflineIslamicAssistant.normalizeArabic(it.nameAr).contains(normQ) ||
                                it.nameEn.lowercase().contains(normQ) ||
                                it.surahNumber.toString() == normQ
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (ayahMatches.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (isAr) "نتائج الآيات (${ayahMatches.size})" else "Verse Matches (${ayahMatches.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold)
                                )
                            }
                            items(ayahMatches.take(8), key = { "match_${it.globalAyahNumber}" }) { ayah ->
                                val sName = surahs.firstOrNull { it.surahNumber == ayah.surahNumber }?.nameAr ?: ""
                                TvFocusableCard(
                                    onClick = { onOpenReader(ayah.surahNumber, ayah.pageNumber) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "$sName · الآية ${ayah.ayahNumberInSurah} · ص ${ayah.pageNumber}",
                                                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.SoftGold)
                                            )
                                            Text(
                                                text = ayah.textUthmani,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = KfgqpcUthmaniFontFamily,
                                                    color = NoorColors.Ivory
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = null,
                                            tint = NoorColors.MutedText
                                        )
                                    }
                                }
                            }
                        }

                        items(filteredSurahs, key = { it.surahNumber }) { surah ->
                            val isFav = favSurahIds.contains(surah.surahNumber.toString())
                            val readAyah = surahProgress[surah.surahNumber]?.maxAyahRead
                                ?: if (lastRead != null && lastRead.surahNumber > surah.surahNumber) surah.ayahCount else 0
                            val pct = ((readAyah.toFloat() / surah.ayahCount.coerceAtLeast(1).toFloat()) * 100f)
                                .toInt().coerceIn(0, 100)

                            TvFocusableCard(
                                onClick = { onOpenReader(surah.surahNumber, surah.startPage) },
                                isSelected = (lastRead?.surahNumber ?: 1) == surah.surahNumber,
                                padding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Right Side: Ornamental Medallion + Surah Name + Ayah Count
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        OrnamentalSurahMedallion(number = surah.surahNumber, size = 40.dp)
                                        Column {
                                            Text(
                                                text = if (isAr) surah.nameAr else surah.nameEn,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    color = NoorColors.Ivory,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isAr) "${surah.ayahCount} آية · ص ${surah.startPage}" else "${surah.ayahCount} Ayahs · Page ${surah.startPage}",
                                                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                                            )
                                        }
                                    }

                                    // Left Side: Progress Bar + % + Favorite Star + Chevron
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.width(280.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            LinearProgressIndicator(
                                                progress = { pct / 100f },
                                                color = NoorColors.AntiqueGold,
                                                trackColor = NoorColors.EmeraldCanvas,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                            )
                                            Text(
                                                text = "$pct%",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = if (pct > 0) NoorColors.SoftGold else NoorColors.MutedText,
                                                    fontSize = 11.sp,
                                                    fontFeatureSettings = "tnum"
                                                )
                                            )
                                        }
                                        TvFocusableButton(
                                            text = if (isFav) "★" else "☆",
                                            compact = true,
                                            onClick = { onToggleSurahFavorite(surah, isFav) }
                                        )
                                        Icon(
                                            imageVector = if (isAr) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = NoorColors.MutedText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                QuranHubTab.JUZ -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items((1..30).toList()) { juz ->
                            TvFocusableCard(
                                onClick = {
                                    scope.launch {
                                        val page = onResolveJuzPage(juz)
                                        onOpenReader(1, page)
                                    }
                                }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (isAr) "الجزء $juz" else "Juz $juz",
                                        style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                                    )
                                }
                            }
                        }
                    }
                }

                QuranHubTab.HIZB -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items((1..60).toList()) { hizb ->
                            TvFocusableCard(
                                onClick = {
                                    scope.launch {
                                        val quarter = (hizb - 1) * 4 + 1
                                        val page = onResolveHizbPage(quarter)
                                        onOpenReader(1, page)
                                    }
                                }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (isAr) "الحزب $hizb" else "Hizb $hizb",
                                        style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.Ivory)
                                    )
                                }
                            }
                        }
                    }
                }

                QuranHubTab.BOOKMARKS -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "العلامات المرجعية" else "Bookmarks",
                                style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (bookmarks.isEmpty()) {
                                Text(
                                    text = if (isAr) "لا توجد علامات مرجعية محفوظة بعد." else "No saved bookmarks yet.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(bookmarks, key = { it.id }) { b ->
                                        TvFocusableCard(onClick = { onOpenReader(b.surahNumber, b.pageNumber) }) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isAr) "${b.surahNameAr} · آية ${b.ayahNumberInSurah} · ص ${b.pageNumber}" else "${b.surahNameEn} · Ayah ${b.ayahNumberInSurah} · P.${b.pageNumber}",
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                TvFocusableButton(
                                                    text = if (isAr) "حذف" else "Remove",
                                                    compact = true,
                                                    onClick = { onDeleteBookmark(b.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "الآيات والسور المفضلة" else "Favorite Surahs & Ayahs",
                                style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val quranFavs = favorites.filter { it.itemType == "SURAH" || it.itemType == "AYAH" }
                            if (quranFavs.isEmpty()) {
                                Text(
                                    text = if (isAr) "أضف سوراً أو آيات للمفضلة من الفهرس أو أدوات الآية." else "Star surahs or ayahs to save them here.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(quranFavs, key = { it.key }) { fav ->
                                        TvFocusableCard(onClick = {
                                            if (fav.itemType == "SURAH") {
                                                val sNum = fav.itemId.toIntOrNull() ?: 1
                                                val startPage = surahs.firstOrNull { it.surahNumber == sNum }?.startPage ?: 1
                                                onOpenReader(sNum, startPage)
                                            } else {
                                                val parts = fav.itemId.split(":")
                                                val sNum = parts.getOrNull(0)?.toIntOrNull() ?: 1
                                                val pNum = parts.getOrNull(2)?.toIntOrNull() ?: 1
                                                onOpenReader(sNum, pNum)
                                            }
                                        }) {
                                            Column {
                                                Text(
                                                    text = if (isAr) fav.titleAr else fav.titleEn,
                                                    style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold)
                                                )
                                                Text(
                                                    text = fav.subtitleAr,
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
                }
            }
        }
    }
}

/**
 * Panel 4 of the Reference Collage: Mushaf Al-Madinah Reader (604 Authentic Pages)
 * - Ornate gold double-border frame (`OrnateMushafBorder`) with Manuscript Emerald default (matching Panel 4)
 *   + Ivory Paper & Night Obsidian toggles
 * - Connected continuous Uthmani script rendered exclusively in KFGQPC Uthmanic Script HAFS
 * - Book-style HorizontalPager across all 604 pages + direct Surah/Page/Juz jump
 * - D-pad "تحديد آية" mode highlighting the active ayah + OK opening Ayah Tools Overlay
 *   (Listen to Ayah, Play from Ayah, Speed, Repeat, Tafsir Al-Muyassar, En Translation, Copy, Share, Favorite, Bookmark)
 * - Exact Panel 4 bottom playback bar: السابقة | << | Circular Play/Pause | >> | التالية
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuranReaderScreen(
    language: AppLanguage,
    surahs: List<QuranSurahEntity>,
    reciters: List<ReciterEntity>,
    favorites: List<FavoriteEntity>,
    playback: QuranPlaybackState,
    initialSurahNumber: Int,
    initialPageNumber: Int,
    fontSizeSp: Float,
    nightMode: Boolean,
    observeSurahAyahs: (Int) -> kotlinx.coroutines.flow.Flow<List<QuranAyahEntity>>,
    observePageAyahs: (Int) -> kotlinx.coroutines.flow.Flow<List<QuranAyahEntity>>,
    onSaveLastRead: (QuranSurahEntity, Int, Int) -> Unit,
    onAddBookmark: (QuranSurahEntity, Int, Int) -> Unit,
    onToggleAyahFavorite: (QuranAyahEntity, QuranSurahEntity, Boolean) -> Unit,
    onChangeFontSize: (Float) -> Unit,
    onToggleNightMode: (Boolean) -> Unit,
    onPlayCurrentSurah: (Int) -> Unit,
    onPlaySingleAyah: (QuranAyahEntity, QuranSurahEntity, ReciterEntity) -> Unit,
    onPlayFromAyah: (QuranAyahEntity, QuranSurahEntity, ReciterEntity) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextAudio: () -> Unit,
    onPrevAudio: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetRepeatMode: (AyahRepeatMode, Int?, Int?) -> Unit,
    onStatusToast: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val startPage = initialPageNumber.coerceIn(1, 604)
    val pagerState = rememberPagerState(initialPage = startPage - 1, pageCount = { 604 })
    val currentPage = pagerState.currentPage + 1

    var paperAppearance by remember(nightMode) {
        mutableStateOf(
            if (nightMode) MushafPaperAppearance.IVORY_PAPER
            else MushafPaperAppearance.MANUSCRIPT_EMERALD
        )
    }
    var isFullscreen55 by remember { mutableStateOf(true) }
    var selectAyahMode by remember { mutableStateOf(false) }
    var selectedAyahIndexOnPage by remember { mutableIntStateOf(0) }
    var activeToolsAyah by remember { mutableStateOf<QuranAyahEntity?>(null) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var followAudioPage by remember { mutableStateOf(true) }

    var selectedReciterId by remember(playback.reciterId) { mutableStateOf(playback.reciterId) }

    BackHandler(enabled = activeToolsAyah != null || showJumpDialog) {
        when {
            activeToolsAyah != null -> activeToolsAyah = null
            showJumpDialog -> showJumpDialog = false
        }
    }

    val pageAyahs by observePageAyahs(currentPage).collectAsState(initial = emptyList())
    val activeSurah = remember(surahs, pageAyahs, initialSurahNumber) {
        val sNum = pageAyahs.firstOrNull()?.surahNumber ?: initialSurahNumber
        surahs.firstOrNull { it.surahNumber == sNum } ?: surahs.firstOrNull()
    }
    val activeReciter = remember(reciters, selectedReciterId) {
        reciters.firstOrNull { it.id == selectedReciterId } ?: reciters.firstOrNull()
    }

    // Clamp ayah cursor when page changes
    LaunchedEffect(currentPage, pageAyahs.size) {
        selectedAyahIndexOnPage = 0
        val s = activeSurah ?: return@LaunchedEffect
        val first = pageAyahs.firstOrNull() ?: return@LaunchedEffect
        onSaveLastRead(s, first.ayahNumberInSurah, first.pageNumber)
    }

    // Auto-turn Mushaf page when per-ayah recitation moves across pages
    LaunchedEffect(playback.activePageNumber, playback.isPlaying, playback.isPerAyahMode, followAudioPage) {
        if (followAudioPage && playback.isPlaying && playback.isPerAyahMode) {
            val targetIdx = (playback.activePageNumber - 1).coerceIn(0, 603)
            if (targetIdx != pagerState.currentPage) {
                pagerState.animateScrollToPage(targetIdx)
            }
        }
    }

    val selectedAyahOnPage = if (selectAyahMode) {
        pageAyahs.getOrNull(selectedAyahIndexOnPage.coerceIn(0, (pageAyahs.size - 1).coerceAtLeast(0)))
    } else null

    val paperBg = when (paperAppearance) {
        MushafPaperAppearance.MANUSCRIPT_EMERALD -> NoorColors.MushafManuscriptBg
        MushafPaperAppearance.IVORY_PAPER -> Color(0xFFFBF6EC)
        MushafPaperAppearance.NIGHT_OBSIDIAN -> Color(0xFF0A1522)
    }
    val inkColor = when (paperAppearance) {
        MushafPaperAppearance.MANUSCRIPT_EMERALD -> NoorColors.Ivory
        MushafPaperAppearance.IVORY_PAPER -> NoorColors.IvoryParchmentInk
        MushafPaperAppearance.NIGHT_OBSIDIAN -> Color(0xFFF3ECE0)
    }
    val borderGold = when (paperAppearance) {
        MushafPaperAppearance.IVORY_PAPER -> Color(0xFFB88B3A)
        else -> NoorColors.AntiqueGold
    }
    val softAccent = when (paperAppearance) {
        MushafPaperAppearance.IVORY_PAPER -> Color(0xFF8A6524)
        else -> NoorColors.SoftGold
    }

    val playFocus = remember { FocusRequester() }
    val nextPageFocus = remember { FocusRequester() }
    LaunchedEffect(isFullscreen55) {
        runCatching {
            if (isFullscreen55) nextPageFocus.requestFocus() else playFocus.requestFocus()
        }
    }

    val effectiveFontSize = if (isFullscreen55) fontSizeSp.coerceAtLeast(32f) else fontSizeSp

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isFullscreen55) 20.dp else TvSpacing.SafeAreaHorizontal,
                    vertical = if (isFullscreen55) 10.dp else 14.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isFullscreen55) 6.dp else 8.dp)
        ) {
            // Top Surah Header & Tools (hidden in 55" Fullscreen Reading Mode so zero UI obstructs the Mushaf)
            if (!isFullscreen55) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TvFocusableButton(
                            text = if (isAr) "ملء الشاشة 55\"" else "Fullscreen 55\"",
                            icon = Icons.Default.Fullscreen,
                            isPrimary = true,
                            compact = true,
                            onClick = { isFullscreen55 = true }
                        )
                        TvFocusableButton(
                            text = if (isAr) "تحديد آية" else "Select Ayah",
                            isSelected = selectAyahMode,
                            compact = true,
                            onClick = { selectAyahMode = !selectAyahMode }
                        )
                        TvFocusableButton(
                            text = if (isAr) "تلاوات" else "Recitations",
                            icon = Icons.Default.RecordVoiceOver,
                            compact = true,
                            onClick = {
                                selectAyahMode = true
                                activeToolsAyah = selectedAyahOnPage ?: pageAyahs.firstOrNull()
                            }
                        )
                        TvFocusableButton(
                            text = if (isAr) paperAppearance.labelAr else paperAppearance.labelEn,
                            compact = true,
                            onClick = {
                                val entries = MushafPaperAppearance.entries
                                paperAppearance = entries[(paperAppearance.ordinal + 1) % entries.size]
                                onToggleNightMode(paperAppearance == MushafPaperAppearance.IVORY_PAPER)
                            }
                        )
                        TvFocusableButton(
                            text = if (isAr) "انتقال" else "Jump",
                            compact = true,
                            onClick = { showJumpDialog = true }
                        )
                    }

                    // Centered Surah Title & Metadata matching Panel 4
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val sTitle = activeSurah?.let { if (isAr) "سورة ${it.nameAr}" else "Surah ${it.nameEn}" } ?: ""
                        val revLabel = when (activeSurah?.revelationType?.lowercase()) {
                            "medinan" -> if (isAr) "مدنية" else "Medinan"
                            else -> if (isAr) "مكية" else "Meccan"
                        }
                        val firstAyah = pageAyahs.firstOrNull()
                        val hizbNum = ((firstAyah?.hizbQuarter ?: 1) - 1) / 4 + 1
                        Text(
                            text = sTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = NoorColors.SoftGold,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = if (isAr) {
                                "$revLabel · ${activeSurah?.ayahCount ?: 0} آيات · ص $currentPage/٦٠٤ · ج${firstAyah?.juzNumber ?: 1} · ح$hizbNum"
                            } else {
                                "$revLabel · ${activeSurah?.ayahCount ?: 0} Ayahs · P.$currentPage/604 · Juz ${firstAyah?.juzNumber ?: 1}"
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText, fontSize = 12.sp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TvFocusableButton(text = "أ-", compact = true, onClick = { onChangeFontSize((fontSizeSp - 2f).coerceAtLeast(20f)) })
                        TvFocusableButton(text = "أ+", compact = true, onClick = { onChangeFontSize((fontSizeSp + 2f).coerceAtMost(48f)) })
                        TvFocusableButton(
                            text = if (isAr) "علامة" else "Mark",
                            icon = Icons.Default.BookmarkAdd,
                            compact = true,
                            onClick = {
                                val s = activeSurah ?: return@TvFocusableButton
                                val a = selectedAyahOnPage ?: pageAyahs.firstOrNull()
                                onAddBookmark(s, a?.ayahNumberInSurah ?: 1, currentPage)
                            }
                        )
                    }
                }
            }

            // Select-Ayah D-Pad Stepping Strip (only shown when tools bar & Select Ayah mode are active)
            if (!isFullscreen55 && selectAyahMode && pageAyahs.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NoorColors.ActiveOliveFill,
                    border = BorderStroke(1.dp, NoorColors.AntiqueGold)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvFocusableButton(
                            text = if (isAr) "الآية السابقة" else "Prev Ayah",
                            compact = true,
                            onClick = {
                                if (selectedAyahIndexOnPage > 0) selectedAyahIndexOnPage--
                            }
                        )
                        Text(
                            text = selectedAyahOnPage?.let {
                                val sn = surahs.firstOrNull { s -> s.surahNumber == it.surahNumber }?.nameAr ?: ""
                                if (isAr) "$sn · الآية ${it.ayahNumberInSurah}" else "Ayah ${it.surahNumber}:${it.ayahNumberInSurah}"
                            } ?: "",
                            style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold)
                        )
                        TvFocusableButton(
                            text = if (isAr) "أدوات الآية (OK)" else "Ayah Tools (OK)",
                            isPrimary = true,
                            compact = true,
                            onClick = { activeToolsAyah = selectedAyahOnPage }
                        )
                        TvFocusableButton(
                            text = if (isAr) "الآية التالية" else "Next Ayah",
                            compact = true,
                            onClick = {
                                if (selectedAyahIndexOnPage < pageAyahs.lastIndex) selectedAyahIndexOnPage++
                            }
                        )
                    }
                }
            }

            // Central Ornate Double-Framed Mushaf Canvas (604 Pages RTL HorizontalPager)
            // Expands to full width for unobstructed 55" TV viewing when isFullscreen55 is active
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(if (isFullscreen55) 1f else 0.84f)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIndex ->
                        val pageNum = pageIndex + 1
                        val ayahsForPage by observePageAyahs(pageNum).collectAsState(initial = emptyList())
                        val offset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction).absoluteValue

                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val s = 1f - (offset.coerceIn(0f, 1f) * 0.04f)
                                    scaleX = s
                                    scaleY = s
                                    alpha = 1f - (offset.coerceIn(0f, 1f) * 0.25f)
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = paperBg
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                OrnateMushafBorder(borderColor = borderGold, accentColor = softAccent)

                                MushafSinglePageContent(
                                    pageNumber = pageNum,
                                    ayahs = ayahsForPage,
                                    surahs = surahs,
                                    fontSizeSp = effectiveFontSize,
                                    isFullscreen55 = isFullscreen55,
                                    inkColor = inkColor,
                                    goldColor = softAccent,
                                    selectedAyahGlobal = selectedAyahOnPage?.globalAyahNumber,
                                    playingAyahGlobal = if (playback.isPlaying && playback.isPerAyahMode) playback.activeGlobalAyah else null,
                                    onAyahClick = { clicked ->
                                        val idx = pageAyahs.indexOfFirst { it.globalAyahNumber == clicked.globalAyahNumber }
                                        if (idx >= 0) selectedAyahIndexOnPage = idx
                                        selectAyahMode = true
                                        activeToolsAyah = clicked
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Strip:
            // In 55" Fullscreen mode: ONLY clean page navigation buttons + minimal Surah/Page & Tools toggle (nothing blocks the page).
            // In Tools mode: includes full Panel 4 audio playback controls.
            Row(
                modifier = Modifier.fillMaxWidth(if (isFullscreen55) 1f else 0.84f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvFocusableButton(
                    text = if (isAr) "الصفحة السابقة" else "Prev Page",
                    compact = true,
                    onClick = {
                        scope.launch {
                            val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                            pagerState.animateScrollToPage(prev)
                        }
                    }
                )

                if (isFullscreen55) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeSurah?.let {
                                if (isAr) "سورة ${it.nameAr} · ص $currentPage / ٦٠٤"
                                else "${it.nameEn} · Page $currentPage / 604"
                            } ?: "",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = NoorColors.SoftGold,
                                fontSize = 13.sp
                            )
                        )
                        TvFocusableButton(
                            text = if (isAr) "الأدوات" else "Tools",
                            icon = Icons.Default.FullscreenExit,
                            compact = true,
                            onClick = { isFullscreen55 = false }
                        )
                        TvFocusableButton(
                            text = if (isAr) "عودة" else "Back",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            compact = true,
                            onClick = onBack
                        )
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvCircularIconButton(
                            icon = Icons.Default.FastRewind,
                            contentDescription = if (isAr) "الآية / السورة السابقة" else "Previous Audio",
                            size = 40.dp,
                            onClick = onPrevAudio
                        )
                        TvCircularIconButton(
                            icon = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isAr) "تشغيل / إيقاف" else "Play / Pause",
                            size = 52.dp,
                            isHighlighted = true,
                            focusRequester = playFocus,
                            onClick = {
                                if (playback.isPlaying || playback.durationMs > 0L) {
                                    onTogglePlayPause()
                                } else {
                                    val targetAyah = selectedAyahOnPage ?: pageAyahs.firstOrNull()
                                    val targetSurah = activeSurah ?: surahs.firstOrNull()
                                    val rec = activeReciter
                                    if (targetAyah != null && targetSurah != null && rec != null) {
                                        onPlayFromAyah(targetAyah, targetSurah, rec)
                                    } else {
                                        onPlayCurrentSurah(activeSurah?.surahNumber ?: 1)
                                    }
                                }
                            }
                        )
                        TvCircularIconButton(
                            icon = Icons.Default.FastForward,
                            contentDescription = if (isAr) "الآية / السورة التالية" else "Next Audio",
                            size = 40.dp,
                            onClick = onNextAudio
                        )
                    }
                }

                TvFocusableButton(
                    text = if (isAr) "الصفحة التالية" else "Next Page",
                    compact = true,
                    focusRequester = if (isFullscreen55) nextPageFocus else null,
                    onClick = {
                        scope.launch {
                            val next = (pagerState.currentPage + 1).coerceAtMost(603)
                            pagerState.animateScrollToPage(next)
                        }
                    }
                )
            }
        }

        // Ayah Tools Panel (Tafsir Al-Muyassar, En Translation, Per-Ayah Play, Reciter Picker, Speed, Repeat, Copy, Share, Favorite, Bookmark)
        val toolsAyah = activeToolsAyah
        if (toolsAyah != null) {
            val toolsSurah = surahs.firstOrNull { it.surahNumber == toolsAyah.surahNumber } ?: activeSurah
            val favKey = "AYAH_${toolsAyah.surahNumber}_${toolsAyah.ayahNumberInSurah}"
            val isFav = favorites.any { it.key == favKey }
            var showSharePreview by remember(toolsAyah.globalAyahNumber) { mutableStateOf(false) }

            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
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
                            text = if (isAr) {
                                "أدوات الآية · سورة ${toolsSurah?.nameAr ?: ""} (${toolsAyah.ayahNumberInSurah}) · ص ${toolsAyah.pageNumber}"
                            } else {
                                "Ayah Tools · ${toolsSurah?.nameEn ?: ""} (${toolsAyah.surahNumber}:${toolsAyah.ayahNumberInSurah})"
                            },
                            style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.SoftGold)
                        )
                        TvFocusableButton(
                            text = if (isAr) "إغلاق" else "Close",
                            icon = Icons.Default.Close,
                            isPrimary = true,
                            compact = true,
                            onClick = { activeToolsAyah = null }
                        )
                    }

                    // Selected Ayah Uthmani Banner
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = paperBg,
                        border = BorderStroke(1.dp, borderGold)
                    ) {
                        Text(
                            text = toolsAyah.textUthmani,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = KfgqpcUthmaniFontFamily,
                                fontSize = 24.sp,
                                lineHeight = 44.sp,
                                color = inkColor
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }

                    // Recitations: Choose Reciter Name upon clicking an Ayah (تلاوات — اختر اسم القارئ)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NoorColors.CardEmerald,
                        border = BorderStroke(1.dp, NoorColors.AntiqueGold.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isAr) "تلاوات الآية — اختر اسم القارئ:" else "Recitations — Choose Reciter Name:",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = NoorColors.SoftGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = activeReciter?.let { if (isAr) it.nameAr else it.nameEn } ?: "",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.Ivory)
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(reciters, key = { it.id }) { reciter ->
                                    TvFocusableButton(
                                        text = if (isAr) reciter.nameAr else reciter.nameEn,
                                        isSelected = reciter.id == selectedReciterId,
                                        compact = true,
                                        onClick = {
                                            selectedReciterId = reciter.id
                                            if (toolsSurah != null) {
                                                onPlaySingleAyah(toolsAyah, toolsSurah, reciter)
                                                onStatusToast(
                                                    "تلاوة الآية بصوت الشيخ ${reciter.nameAr}",
                                                    "Reciting ayah by ${reciter.nameEn}"
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 8 Action Buttons + Speed/Repeat
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFocusableButton(
                            text = if (isAr) "استماع للآية" else "Listen to Ayah",
                            icon = Icons.Default.PlayArrow,
                            isPrimary = true,
                            compact = true,
                            onClick = {
                                if (toolsSurah != null && activeReciter != null) {
                                    onPlaySingleAyah(toolsAyah, toolsSurah, activeReciter)
                                }
                            }
                        )
                        TvFocusableButton(
                            text = if (isAr) "تشغيل من هنا" else "Play from Ayah",
                            icon = Icons.Default.PlaylistPlay,
                            compact = true,
                            onClick = {
                                if (toolsSurah != null && activeReciter != null) {
                                    onPlayFromAyah(toolsAyah, toolsSurah, activeReciter)
                                    activeToolsAyah = null
                                }
                            }
                        )
                        TvFocusableButton(
                            text = if (isAr) "نسخ" else "Copy",
                            icon = Icons.Default.ContentCopy,
                            compact = true,
                            onClick = {
                                val textToCopy = "${toolsAyah.textUthmani}\n[سورة ${toolsSurah?.nameAr ?: ""}: ${toolsAyah.ayahNumberInSurah}]"
                                clipboardManager.setText(AnnotatedString(textToCopy))
                                onStatusToast("تم نسخ الآية الكريمة", "Ayah copied to clipboard")
                            }
                        )
                        TvFocusableButton(
                            text = if (isAr) "بطاقة مشاركة" else "Share Card",
                            icon = Icons.Default.Share,
                            isSelected = showSharePreview,
                            compact = true,
                            onClick = { showSharePreview = !showSharePreview }
                        )
                        TvFocusableButton(
                            text = if (isFav) (if (isAr) "مفضلة ★" else "Favorited ★") else (if (isAr) "مفضلة ☆" else "Favorite ☆"),
                            compact = true,
                            onClick = {
                                if (toolsSurah != null) onToggleAyahFavorite(toolsAyah, toolsSurah, isFav)
                            }
                        )
                        TvFocusableButton(
                            text = if (isAr) "حفظ علامة" else "Bookmark",
                            icon = Icons.Default.BookmarkAdd,
                            compact = true,
                            onClick = {
                                if (toolsSurah != null) {
                                    onAddBookmark(toolsSurah, toolsAyah.ayahNumberInSurah, toolsAyah.pageNumber)
                                    onSaveLastRead(toolsSurah, toolsAyah.ayahNumberInSurah, toolsAyah.pageNumber)
                                }
                            }
                        )
                        // Speed cycle 0.75 -> 1.0 -> 1.25 -> 1.5
                        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
                        TvFocusableButton(
                            text = "${playback.playbackSpeed}x",
                            icon = Icons.Default.Speed,
                            compact = true,
                            onClick = {
                                val idx = speeds.indexOfFirst { (it - playback.playbackSpeed).let { d -> kotlin.math.abs(d) < 0.05f } }
                                val next = speeds[(idx + 1) % speeds.size]
                                onSetPlaybackSpeed(next)
                            }
                        )
                        TvFocusableButton(
                            text = if (isAr) playback.repeatMode.labelAr else playback.repeatMode.labelEn,
                            icon = Icons.Default.Repeat,
                            isSelected = playback.repeatMode != AyahRepeatMode.OFF,
                            compact = true,
                            onClick = {
                                val nextMode = when (playback.repeatMode) {
                                    AyahRepeatMode.OFF -> AyahRepeatMode.SINGLE_AYAH
                                    AyahRepeatMode.SINGLE_AYAH -> AyahRepeatMode.RANGE
                                    AyahRepeatMode.RANGE -> AyahRepeatMode.OFF
                                }
                                onSetRepeatMode(
                                    nextMode,
                                    toolsAyah.globalAyahNumber,
                                    (toolsAyah.globalAyahNumber + 4).coerceAtMost(6236)
                                )
                            }
                        )
                    }

                    // Offline Tafsir Al-Muyassar & Sahih International Meaning OR Share Card Preview
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showSharePreview) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = NoorColors.MushafManuscriptBg,
                                    border = BorderStroke(1.5.dp, NoorColors.AntiqueGold)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "نور ورحمة TV · بطاقة آية",
                                            style = MaterialTheme.typography.labelLarge.copy(color = NoorColors.SoftGold)
                                        )
                                        Text(
                                            text = toolsAyah.textUthmani,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontFamily = KfgqpcUthmaniFontFamily,
                                                color = NoorColors.Ivory
                                            ),
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "${toolsSurah?.nameAr ?: ""} · آية ${toolsAyah.ayahNumberInSurah}",
                                            style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.AntiqueGold)
                                        )
                                        TvFocusableButton(
                                            text = if (isAr) "إرسال المشاركة" else "Send Share",
                                            icon = Icons.Default.Send,
                                            isPrimary = true,
                                            compact = true,
                                            onClick = {
                                                val shareBody = "${toolsAyah.textUthmani}\n\n[سورة ${toolsSurah?.nameAr ?: ""} — آية ${toolsAyah.ayahNumberInSurah}]\n\nالتفسير الميسر:\n${toolsAyah.tafsirMuyassar}"
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareBody)
                                                }
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                                }.onFailure {
                                                    clipboardManager.setText(AnnotatedString(shareBody))
                                                    onStatusToast("تم نسخ بطاقة الآية للمشاركة", "Ayah share card copied")
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NoorColors.CardEmerald,
                                border = BorderStroke(1.dp, NoorColors.SubtleHairline)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isAr) "التفسير الميسر (دون إنترنت)" else "Tafsir Al-Muyassar (Offline)",
                                        style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = toolsAyah.tafsirMuyassar.ifBlank { "---" },
                                        style = MaterialTheme.typography.bodyLarge.copy(color = NoorColors.Ivory, lineHeight = 26.sp)
                                    )
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NoorColors.CardEmerald,
                                border = BorderStroke(1.dp, NoorColors.SubtleHairline)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Sahih International Translation (Offline)",
                                        style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = toolsAyah.translationEn.ifBlank { "---" },
                                        style = MaterialTheme.typography.bodyLarge.copy(color = NoorColors.Ivory, lineHeight = 24.sp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Page / Surah / Juz Quick Jump Modal
        if (showJumpDialog) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                shape = TvSpacing.CardRadius,
                color = NoorColors.EmeraldCanvas.copy(alpha = 0.98f),
                border = BorderStroke(1.5.dp, NoorColors.AntiqueGold)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) "الانتقال السريع في المصحف (٦٠٤ صفحات)" else "Quick Mushaf Jump (604 Pages)",
                            style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.SoftGold)
                        )
                        TvFocusableButton(
                            text = if (isAr) "إغلاق" else "Close",
                            isPrimary = true,
                            compact = true,
                            onClick = { showJumpDialog = false }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        TvFocusableButton(
                            text = "-10 ص",
                            compact = true,
                            onClick = { scope.launch { pagerState.scrollToPage((pagerState.currentPage - 10).coerceAtLeast(0)) } }
                        )
                        TvFocusableButton(
                            text = "-1 ص",
                            compact = true,
                            onClick = { scope.launch { pagerState.scrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) } }
                        )
                        Text(
                            text = if (isAr) "الصفحة الحالية: $currentPage / ٦٠٤" else "Current Page: $currentPage / 604",
                            style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.Ivory)
                        )
                        TvFocusableButton(
                            text = "+1 ص",
                            compact = true,
                            onClick = { scope.launch { pagerState.scrollToPage((pagerState.currentPage + 1).coerceAtMost(603)) } }
                        )
                        TvFocusableButton(
                            text = "+10 ص",
                            compact = true,
                            onClick = { scope.launch { pagerState.scrollToPage((pagerState.currentPage + 10).coerceAtMost(603)) } }
                        )
                    }

                    Text(
                        text = if (isAr) "اختر السورة للانتقال الفوري:" else "Jump to Surah:",
                        style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold)
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(surahs, key = { it.surahNumber }) { s ->
                            TvFocusableButton(
                                text = "${s.surahNumber}. ${if (isAr) s.nameAr else s.nameEn}",
                                isSelected = s.surahNumber == activeSurah?.surahNumber,
                                compact = true,
                                onClick = {
                                    showJumpDialog = false
                                    scope.launch {
                                        pagerState.scrollToPage((s.startPage - 1).coerceIn(0, 603))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Renders a faithful Mushaf Al-Madinah page inside the ornate border:
 * - Zero per-ayah card fragmentation
 * - Ornamental Surah Banner + Basmalah (strictly omitted for Surah 9 At-Tawbah and Verse 1 of Surah 1)
 * - Strictly isolated KFGQPC Uthmanic Script HAFS font
 * - Native KFGQPC verse-end numeral medallions colored cleanly in Antique Gold
 */
@Composable
private fun MushafSinglePageContent(
    pageNumber: Int,
    ayahs: List<QuranAyahEntity>,
    surahs: List<QuranSurahEntity>,
    fontSizeSp: Float,
    isFullscreen55: Boolean,
    inkColor: Color,
    goldColor: Color,
    selectedAyahGlobal: Int?,
    playingAyahGlobal: Int?,
    onAyahClick: (QuranAyahEntity) -> Unit
) {
    val scrollState = rememberScrollState()
    val groupedSegments = remember(ayahs) {
        val segments = mutableListOf<Pair<Int, List<QuranAyahEntity>>>()
        var currentList = mutableListOf<QuranAyahEntity>()
        var currentSurah = -1
        for (a in ayahs) {
            if (a.surahNumber != currentSurah && currentList.isNotEmpty()) {
                segments += currentSurah to currentList
                currentList = mutableListOf()
            }
            currentSurah = a.surahNumber
            currentList += a
        }
        if (currentList.isNotEmpty()) segments += currentSurah to currentList
        segments
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = if (isFullscreen55) 44.dp else 36.dp,
                vertical = if (isFullscreen55) 18.dp else 22.dp
            )
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        groupedSegments.forEach { (surahNum, segAyahs) ->
            val startsNewSurah = segAyahs.firstOrNull()?.ayahNumberInSurah == 1
            val surahMeta = surahs.firstOrNull { it.surahNumber == surahNum }

            if (startsNewSurah && pageNumber > 2) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = goldColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, goldColor.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(0.75f)
                ) {
                    Text(
                        text = "سُورَةُ ${surahMeta?.nameAr ?: ""}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = KfgqpcUthmaniFontFamily,
                            color = goldColor,
                            fontSize = (fontSizeSp * 0.92f).sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Basmalah before every surah start except Surah 1 (Basmalah is Ayah 1) and Surah 9 (At-Tawbah)
            if (startsNewSurah && surahNum != 1 && surahNum != 9) {
                Text(
                    text = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = KfgqpcUthmaniFontFamily,
                        color = inkColor,
                        fontSize = (fontSizeSp * 0.95f).sp,
                        lineHeight = (fontSizeSp * 1.65f).sp
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Continuous connected AnnotatedString where each verse carries its global ID annotation for direct click/tap
            val continuousText = buildAnnotatedString {
                segAyahs.forEachIndexed { idx, ayah ->
                    val isHighlighted = ayah.globalAyahNumber == selectedAyahGlobal ||
                        ayah.globalAyahNumber == playingAyahGlobal
                    val bgHighlight = if (isHighlighted) NoorColors.AntiqueGold.copy(alpha = 0.25f) else Color.Transparent

                    pushStringAnnotation(tag = "AYAH", annotation = ayah.globalAyahNumber.toString())
                    withStyle(SpanStyle(background = bgHighlight, color = inkColor)) {
                        append(ayah.textUthmani)
                    }
                    pop()
                    if (idx < segAyahs.lastIndex) {
                        append(if (pageNumber == 1) "\n" else " ")
                    }
                }
            }

            var textLayoutResult by remember(segAyahs) { mutableStateOf<TextLayoutResult?>(null) }
            val useCenteredAlignment = pageNumber <= 2 || pageNumber >= 580
            Text(
                text = continuousText,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = KfgqpcUthmaniFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.85f).sp,
                    color = inkColor
                ),
                textAlign = if (useCenteredAlignment) TextAlign.Center else TextAlign.Justify,
                onTextLayout = { textLayoutResult = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(segAyahs, continuousText) {
                        detectTapGestures { offset ->
                            val layout = textLayoutResult ?: return@detectTapGestures
                            val charIndex = layout.getOffsetForPosition(offset)
                            val hitId = continuousText
                                .getStringAnnotations(tag = "AYAH", start = charIndex, end = charIndex)
                                .firstOrNull()
                                ?.item
                                ?.toIntOrNull()
                            val hitAyah = segAyahs.firstOrNull { it.globalAyahNumber == hitId }
                            if (hitAyah != null) {
                                onAyahClick(hitAyah)
                            }
                        }
                    }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Bottom Mushaf Page Number Ornament
        Text(
            text = "﴿ $pageNumber ﴾",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = KfgqpcUthmaniFontFamily,
                color = goldColor,
                fontSize = 16.sp
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}
