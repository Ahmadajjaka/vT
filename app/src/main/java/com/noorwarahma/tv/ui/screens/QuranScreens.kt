package com.noorwarahma.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorwarahma.tv.data.local.entity.*
import com.noorwarahma.tv.domain.assistant.OfflineIslamicAssistant
import com.noorwarahma.tv.domain.model.AppLanguage
import com.noorwarahma.tv.domain.model.QuranVerificationReport
import com.noorwarahma.tv.presentation.TvClockState
import com.noorwarahma.tv.ui.components.TvFocusableButton
import com.noorwarahma.tv.ui.components.TvFocusableCard
import com.noorwarahma.tv.ui.components.TvTopBar
import com.noorwarahma.tv.ui.theme.NoorColors
import com.noorwarahma.tv.ui.theme.TvSpacing
import kotlinx.coroutines.launch

enum class QuranHubTab(val titleAr: String, val titleEn: String) {
    SURAHS("السور (١١٤)", "Surahs (114)"),
    JUZ("الأجزاء (٣٠)", "Juz (30)"),
    HIZB("الأحزاب (٦٠)", "Hizb (60)"),
    BOOKMARKS("العلامات والمفضلة", "Bookmarks & Favorites"),
    SEARCH("البحث", "Search")
}

@Composable
fun QuranHubScreen(
    language: AppLanguage,
    clock: TvClockState,
    cityName: String,
    isOnline: Boolean,
    surahs: List<QuranSurahEntity>,
    bookmarks: List<QuranBookmarkEntity>,
    lastRead: QuranLastReadEntity?,
    favorites: List<FavoriteEntity>,
    verificationReport: QuranVerificationReport?,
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
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    val favSurahIds = remember(favorites) {
        favorites.filter { it.itemType == "SURAH" }.map { it.itemId }.toSet()
    }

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
            onBack = onBack,
            backFocusRequester = firstFocus
        )

        // Last read + integrity banner + Open Player CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvFocusableCard(
                onClick = {
                    val s = lastRead?.surahNumber ?: 1
                    val p = lastRead?.pageNumber ?: 1
                    onOpenReader(s, p)
                },
                modifier = Modifier.weight(1.4f),
                containerColor = NoorColors.RoyalBlue
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isAr) "متابعة القراءة" else "Continue Reading",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (lastRead != null) {
                                if (isAr) "${lastRead.surahNameAr} · الآية ${lastRead.ayahNumberInSurah} · صفحة ${lastRead.pageNumber}"
                                else "${lastRead.surahNameEn} · Ayah ${lastRead.ayahNumberInSurah} · Page ${lastRead.pageNumber}"
                            } else {
                                if (isAr) "سورة الفاتحة · صفحة ١" else "Al-Faatiha · Page 1"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Icon(Icons.Default.BookmarkAdded, contentDescription = null, tint = NoorColors.SoftGold)
                }
            }

            TvFocusableButton(
                text = if (isAr) "مشغل التلاوة" else "Audio Player",
                icon = Icons.Default.Headphones,
                isPrimary = true,
                onClick = { onOpenPlayer(lastRead?.surahNumber ?: 1) }
            )

            Surface(
                shape = TvSpacing.ButtonRadius,
                color = NoorColors.DeepNavy,
                border = BorderStroke(1.dp, NoorColors.HairlineBorder)
            ) {
                val reportText = if (verificationReport?.isValid == true) {
                    if (isAr) "نص موثق · ${verificationReport.surahCount} سورة · ${verificationReport.ayahCount} آية"
                    else "Verified · ${verificationReport.surahCount} Surahs · ${verificationReport.ayahCount} Ayahs"
                } else {
                    if (isAr) "جارٍ التحقق من المصحف..." else "Verifying Quran..."
                }
                Text(
                    text = reportText,
                    style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.EmeraldVerified),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }

        // Tabs
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(QuranHubTab.entries) { tab ->
                TvFocusableButton(
                    text = if (isAr) tab.titleAr else tab.titleEn,
                    isSelected = activeTab == tab,
                    compact = true,
                    onClick = { activeTab = tab }
                )
            }
        }

        // Tab Body
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                QuranHubTab.SURAHS -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(surahs, key = { it.surahNumber }) { surah ->
                            val isFav = favSurahIds.contains(surah.surahNumber.toString())
                            TvFocusableCard(
                                onClick = { onOpenReader(surah.surahNumber, surah.startPage) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${surah.surahNumber}. ${if (isAr) surah.nameAr else surah.nameEn}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isAr) "${surah.ayahCount} آية · ص ${surah.startPage}" else "${surah.ayahCount} Ayahs · Page ${surah.startPage}",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    TvFocusableButton(
                                        text = if (isFav) "★" else "☆",
                                        onClick = { onToggleSurahFavorite(surah, isFav) }
                                    )
                                }
                            }
                        }
                    }
                }

                QuranHubTab.JUZ -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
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
                                text = if (isAr) "السور المفضلة" else "Favorite Surahs",
                                style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val favSurahs = favorites.filter { it.itemType == "SURAH" }
                            if (favSurahs.isEmpty()) {
                                Text(
                                    text = if (isAr) "أضف سوراً إلى المفضلة من فهرس السور." else "Star any surah from the index to add here.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(favSurahs, key = { it.key }) { fav ->
                                        val sNum = fav.itemId.toIntOrNull() ?: 1
                                        val startPage = surahs.firstOrNull { it.surahNumber == sNum }?.startPage ?: 1
                                        TvFocusableCard(onClick = { onOpenReader(sNum, startPage) }) {
                                            Text(
                                                text = if (isAr) fav.titleAr else fav.titleEn,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                QuranHubTab.SEARCH -> {
                    val normQ = OfflineIslamicAssistant.normalizeArabic(searchQuery.lowercase())
                    val filtered = remember(surahs, normQ) {
                        if (normQ.isBlank()) surahs
                        else surahs.filter {
                            OfflineIslamicAssistant.normalizeArabic(it.nameAr).contains(normQ) ||
                                it.nameEn.lowercase().contains(normQ) ||
                                it.surahNumber.toString() == normQ
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            label = { Text(if (isAr) "ابحث باسم السورة أو رقمها" else "Search surah name or number") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NoorColors.AntiqueGold,
                                unfocusedBorderColor = NoorColors.HairlineBorder,
                                focusedTextColor = NoorColors.Ivory,
                                unfocusedTextColor = NoorColors.Ivory
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.surahNumber }) { surah ->
                                TvFocusableCard(onClick = { onOpenReader(surah.surahNumber, surah.startPage) }) {
                                    Text(
                                        text = "${surah.surahNumber}. ${if (isAr) surah.nameAr else surah.nameEn}",
                                        style = MaterialTheme.typography.titleMedium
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

@Composable
fun QuranReaderScreen(
    language: AppLanguage,
    surahs: List<QuranSurahEntity>,
    initialSurahNumber: Int,
    initialPageNumber: Int,
    fontSizeSp: Float,
    nightMode: Boolean,
    observeSurahAyahs: (Int) -> kotlinx.coroutines.flow.Flow<List<QuranAyahEntity>>,
    observePageAyahs: (Int) -> kotlinx.coroutines.flow.Flow<List<QuranAyahEntity>>,
    onSaveLastRead: (QuranSurahEntity, Int, Int) -> Unit,
    onAddBookmark: (QuranSurahEntity, Int, Int) -> Unit,
    onChangeFontSize: (Float) -> Unit,
    onToggleNightMode: (Boolean) -> Unit,
    onPlayCurrentSurah: (Int) -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    var fullPageMode by remember { mutableStateOf(true) }
    var currentPage by remember { mutableIntStateOf(initialPageNumber.coerceIn(1, 604)) }
    var currentSurahNum by remember { mutableIntStateOf(initialSurahNumber.coerceIn(1, 114)) }

    val pageAyahs by observePageAyahs(currentPage).collectAsState(initial = emptyList())
    val surahAyahs by observeSurahAyahs(currentSurahNum).collectAsState(initial = emptyList())

    val activeAyahs = if (fullPageMode) pageAyahs else surahAyahs
    val activeSurah = remember(surahs, activeAyahs, currentSurahNum) {
        val firstSurah = activeAyahs.firstOrNull()?.surahNumber ?: currentSurahNum
        surahs.firstOrNull { it.surahNumber == firstSurah } ?: surahs.firstOrNull()
    }

    LaunchedEffect(activeAyahs, activeSurah) {
        val s = activeSurah ?: return@LaunchedEffect
        val first = activeAyahs.firstOrNull() ?: return@LaunchedEffect
        onSaveLastRead(s, first.ayahNumberInSurah, first.pageNumber)
    }

    val paperBg = if (nightMode) NoorColors.NightPaper else NoorColors.DeepNavy
    val textColor = if (nightMode) NoorColors.Ivory.copy(alpha = 0.92f) else NoorColors.Ivory
    val scrollState = rememberScrollState()
    val backFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { backFocus.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (nightMode) NoorColors.NightPaper else NoorColors.MidnightNavy)
            .padding(horizontal = TvSpacing.SafeAreaHorizontal, vertical = TvSpacing.SafeAreaVertical),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Reader Control Ribbon
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TvFocusableButton(
                    text = if (isAr) "رجوع" else "Back",
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    compact = true,
                    onClick = onBack,
                    focusRequester = backFocus
                )
                TvFocusableButton(
                    text = if (fullPageMode) {
                        if (isAr) "وضع الصفحة" else "Page Mode"
                    } else {
                        if (isAr) "وضع السورة" else "Surah Mode"
                    },
                    isSelected = true,
                    compact = true,
                    onClick = {
                        fullPageMode = !fullPageMode
                        if (!fullPageMode) {
                            currentSurahNum = activeAyahs.firstOrNull()?.surahNumber ?: currentSurahNum
                        } else {
                            currentPage = activeAyahs.firstOrNull()?.pageNumber ?: currentPage
                        }
                    }
                )
                TvFocusableButton(
                    text = if (nightMode) (if (isAr) "ليلي ✓" else "Night ✓") else (if (isAr) "ليلي" else "Night"),
                    compact = true,
                    onClick = { onToggleNightMode(!nightMode) }
                )
                TvFocusableButton(text = "أ-", compact = true, onClick = { onChangeFontSize((fontSizeSp - 3f).coerceAtLeast(22f)) })
                TvFocusableButton(text = "أ+", compact = true, onClick = { onChangeFontSize((fontSizeSp + 3f).coerceAtMost(48f)) })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TvFocusableButton(
                    text = if (isAr) "علامة" else "Bookmark",
                    icon = Icons.Default.BookmarkAdd,
                    compact = true,
                    onClick = {
                        val s = activeSurah ?: return@TvFocusableButton
                        val first = activeAyahs.firstOrNull()
                        onAddBookmark(s, first?.ayahNumberInSurah ?: 1, first?.pageNumber ?: currentPage)
                    }
                )
                TvFocusableButton(
                    text = if (isAr) "استماع" else "Listen",
                    icon = Icons.Default.PlayArrow,
                    isPrimary = true,
                    compact = true,
                    onClick = { onPlayCurrentSurah(activeSurah?.surahNumber ?: currentSurahNum) }
                )
            }
        }

        // Quran Reading Canvas — always RTL for Arabic Quran script, zero clipped ayahs
        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            shape = TvSpacing.CardRadius,
            color = paperBg,
            border = BorderStroke(1.dp, NoorColors.HairlineBorder)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 36.dp, vertical = 22.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeSurah?.nameAr ?: "",
                            style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.SoftGold)
                        )
                        val meta = activeAyahs.firstOrNull()?.let {
                            "صفحة ${it.pageNumber} · الجزء ${it.juzNumber}"
                        } ?: ""
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                        )
                    }

                    if (fullPageMode) {
                        val combined = remember(activeAyahs) {
                            buildString {
                                var lastSurah = -1
                                activeAyahs.forEach { ayah ->
                                    if (ayah.surahNumber != lastSurah && ayah.ayahNumberInSurah == 1) {
                                        val sName = surahs.firstOrNull { it.surahNumber == ayah.surahNumber }?.nameAr ?: ""
                                        if (isNotEmpty()) append("\n\n")
                                        append("﴿ $sName ﴾\n")
                                        if (ayah.surahNumber != 1 && ayah.surahNumber != 9) {
                                            append("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n")
                                        }
                                    }
                                    lastSurah = ayah.surahNumber
                                    append(ayah.textUthmani)
                                    append(" ﴿${ayah.ayahNumberInSurah}﴾ ")
                                }
                            }
                        }
                        Text(
                            text = combined,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = FontFamily.Serif,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.85f).sp,
                                color = textColor
                            ),
                            textAlign = TextAlign.Justify
                        )
                    } else {
                        if ((activeSurah?.surahNumber ?: 1) !in listOf(1, 9)) {
                            Text(
                                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    color = NoorColors.SoftGold
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        }
                        activeAyahs.forEach { ayah ->
                            Text(
                                text = "${ayah.textUthmani} ﴿${ayah.ayahNumberInSurah}﴾",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.85f).sp,
                                    color = textColor
                                )
                            )
                        }
                    }
                }
            }
        }

        // Bottom D-pad Navigation Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvFocusableButton(
                text = if (fullPageMode) {
                    if (isAr) "الصفحة السابقة" else "Previous Page"
                } else {
                    if (isAr) "السورة السابقة" else "Previous Surah"
                },
                onClick = {
                    if (fullPageMode) currentPage = (currentPage - 1).coerceAtLeast(1)
                    else currentSurahNum = (currentSurahNum - 1).coerceAtLeast(1)
                }
            )
            Text(
                text = if (fullPageMode) {
                    if (isAr) "صفحة $currentPage من ٦٠٤" else "Page $currentPage of 604"
                } else {
                    if (isAr) "${activeSurah?.nameAr ?: ""} ($currentSurahNum / ١١٤)" else "${activeSurah?.nameEn ?: ""} ($currentSurahNum / 114)"
                },
                style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold)
            )
            TvFocusableButton(
                text = if (fullPageMode) {
                    if (isAr) "الصفحة التالية" else "Next Page"
                } else {
                    if (isAr) "السورة التالية" else "Next Surah"
                },
                onClick = {
                    if (fullPageMode) currentPage = (currentPage + 1).coerceAtMost(604)
                    else currentSurahNum = (currentSurahNum + 1).coerceAtMost(114)
                }
            )
        }
    }
}
