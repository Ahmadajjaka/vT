package com.noorwarahma.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorwarahma.tv.data.local.entity.*
import com.noorwarahma.tv.data.repository.SalawatItem
import com.noorwarahma.tv.domain.model.*
import com.noorwarahma.tv.presentation.TvClockState
import com.noorwarahma.tv.ui.components.TvFocusableButton
import com.noorwarahma.tv.ui.components.TvFocusableCard
import com.noorwarahma.tv.ui.components.TvTopBar
import com.noorwarahma.tv.ui.theme.KfgqpcUthmaniFontFamily
import com.noorwarahma.tv.ui.theme.NoorColors
import com.noorwarahma.tv.ui.theme.TvSpacing

enum class LibrarySection(val ar: String, val en: String) {
    AYAT_KURSI("آية الكرسي", "Ayat al-Kursi"),
    SALAWAT("الصلاة على النبي ﷺ", "Salawat"),
    SELECTED_SURAHS("السور المختارة", "Selected Surahs"),
    HIJRI_OCCASIONS("التقويم والمناسبات", "Hijri & Occasions"),
    FAVORITES("المفضلة", "Favorites")
}

@Composable
fun IslamicLibraryScreen(
    language: AppLanguage,
    clock: TvClockState,
    cityName: String,
    isOnline: Boolean,
    surahs: List<QuranSurahEntity>,
    salawat: List<SalawatItem>,
    occasions: List<IslamicOccasionEntity>,
    favorites: List<FavoriteEntity>,
    onOpenSurah: (Int, Int) -> Unit,
    onNavigate: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    var section by remember { mutableStateOf(LibrarySection.AYAT_KURSI) }
    val selectedSurahIds = listOf(1, 18, 36, 55, 56, 67, 112, 113, 114)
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
            cityName = cityName,
            isOnline = isOnline,
            onOpenSettings = onOpenSettings,
            onBack = onBack,
            backFocusRequester = firstFocus
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LibrarySection.entries) { sec ->
                TvFocusableButton(
                    text = if (isAr) sec.ar else sec.en,
                    isSelected = section == sec,
                    compact = true,
                    onClick = { section = sec }
                )
            }
            item {
                TvFocusableButton(
                    text = if (isAr) "الأدعية والأذكار" else "Adhkar & Duas",
                    compact = true,
                    onClick = { onNavigate("adhkar") }
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (section) {
                LibrarySection.AYAT_KURSI -> {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = TvSpacing.CardRadius,
                        color = NoorColors.MushafManuscriptBg,
                        border = BorderStroke(1.2.dp, NoorColors.AntiqueGold)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(28.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = if (isAr) "آية الكرسي — سورة البقرة (٢٥٥)" else "Ayat al-Kursi — Al-Baqarah (2:255)",
                                style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.SoftGold)
                            )
                            Text(
                                text = "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلۡحَيُّ ٱلۡقَيُّومُۚ لَا تَأۡخُذُهُۥ سِنَةٞ وَلَا نَوۡمٞۚ لَّهُۥ مَا فِي ٱلسَّمَٰوَٰتِ وَمَا فِي ٱلۡأَرۡضِۗ مَن ذَا ٱلَّذِي يَشۡفَعُ عِندَهُۥٓ إِلَّا بِإِذۡنِهِۦۚ يَعۡلَمُ مَا بَيۡنَ أَيۡدِيهِمۡ وَمَا خَلۡفَهُمۡۖ وَلَا يُحِيطُونَ بِشَيۡءٖ مِّنۡ عِلۡمِهِۦٓ إِلَّا بِمَا شَآءَۚ وَسِعَ كُرۡسِيُّهُ ٱلسَّمَٰوَٰتِ وَٱلۡأَرۡضَۖ وَلَا يَـُٔودُهُۥ حِفۡظُهُمَاۚ وَهُوَ ٱلۡعَلِيُّ ٱلۡعَظِيمُ ٢٥٥",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = KfgqpcUthmaniFontFamily,
                                    lineHeight = 52.sp,
                                    color = NoorColors.Ivory
                                )
                            )
                            Text(
                                text = if (isAr) "أعظم آية في كتاب الله — صحيح مسلم (٨١٠)" else "The greatest verse in the Book of Allah — Sahih Muslim 810",
                                style = MaterialTheme.typography.bodyLarge.copy(color = NoorColors.AntiqueGold)
                            )
                        }
                    }
                }

                LibrarySection.SALAWAT -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(salawat, key = { it.id }) { item ->
                            Surface(
                                shape = TvSpacing.CardRadius,
                                color = NoorColors.CardEmerald,
                                border = BorderStroke(1.dp, NoorColors.HairlineBorder)
                            ) {
                                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = if (isAr) item.titleAr else item.titleEn,
                                        style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                                    )
                                    Text(
                                        text = item.textAr,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif, lineHeight = 42.sp)
                                    )
                                    Text(
                                        text = if (isAr) item.sourceAr else item.sourceEn,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.AntiqueGold)
                                    )
                                }
                            }
                        }
                    }
                }

                LibrarySection.SELECTED_SURAHS -> {
                    val picks = surahs.filter { it.surahNumber in selectedSurahIds }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(picks, key = { it.surahNumber }) { surah ->
                            TvFocusableCard(onClick = { onOpenSurah(surah.surahNumber, surah.startPage) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${surah.surahNumber}. ${if (isAr) surah.nameAr else surah.nameEn}",
                                        style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                                    )
                                    Text(
                                        text = if (isAr) "${surah.ayahCount} آية" else "${surah.ayahCount} Ayahs",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }

                LibrarySection.HIJRI_OCCASIONS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = TvSpacing.CardRadius,
                            color = NoorColors.ActiveOliveFill,
                            border = BorderStroke(1.dp, NoorColors.AntiqueGold)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isAr) "التاريخ الهجري اليوم" else "Today's Hijri Date",
                                    style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                                )
                                Text(
                                    text = if (isAr) clock.hijriInfo.formattedAr else clock.hijriInfo.formattedEn,
                                    style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.Ivory)
                                )
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(occasions, key = { it.id }) { occ ->
                                Surface(
                                    shape = TvSpacing.ButtonRadius,
                                    color = NoorColors.CardEmerald,
                                    border = BorderStroke(1.dp, NoorColors.SubtleHairline)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                        Text(
                                            text = "${if (isAr) occ.titleAr else occ.titleEn} · (${occ.hijriDay}/${occ.hijriMonth} هـ)",
                                            style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold)
                                        )
                                        Text(
                                            text = if (isAr) occ.descriptionAr else occ.descriptionEn,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LibrarySection.FAVORITES -> {
                    if (favorites.isEmpty()) {
                        Text(
                            text = if (isAr) "لا توجد عناصر محفوظة في المفضلة." else "No saved favorites yet.",
                            style = MaterialTheme.typography.titleMedium
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(favorites, key = { it.key }) { fav ->
                                TvFocusableCard(
                                    onClick = {
                                        when (fav.itemType) {
                                            "SURAH" -> onOpenSurah(fav.itemId.toIntOrNull() ?: 1, 1)
                                            "AYAH" -> {
                                                val parts = fav.itemId.split(":")
                                                val sNum = parts.getOrNull(0)?.toIntOrNull() ?: 1
                                                val pageGuess = surahs.firstOrNull { it.surahNumber == sNum }?.startPage ?: 1
                                                onOpenSurah(sNum, pageGuess)
                                            }
                                            "DHIKR" -> onNavigate("adhkar")
                                            "DUA" -> onNavigate("duas")
                                        }
                                    }
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(text = if (isAr) fav.titleAr else fav.titleEn, style = MaterialTheme.typography.titleMedium)
                                        Text(text = fav.subtitleAr, style = MaterialTheme.typography.bodyMedium)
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

@Composable
fun AssistantScreen(
    language: AppLanguage,
    clock: TvClockState,
    cityName: String,
    isOnline: Boolean,
    response: AssistantResponse?,
    onAsk: (String) -> Unit,
    onNavigateRoute: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    var query by remember { mutableStateOf("") }
    val suggestions = if (isAr) {
        listOf("الكرسي", "أذكار الصباح", "الاستغفار", "الكهف", "ربنا آتنا")
    } else {
        listOf("Kursi", "Morning", "Istighfar", "Kahf", "Guidance")
    }
    val askFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { askFocus.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TvSpacing.SafeAreaHorizontal, vertical = TvSpacing.SafeAreaVertical),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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

        Surface(
            shape = TvSpacing.ButtonRadius,
            color = NoorColors.ActiveOliveFill.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, NoorColors.HairlineBorder)
        ) {
            Text(
                text = if (isAr) {
                    "المساعد الإسلامي المحلي (Offline Verified): يبحث حصراً في المصحف والأذكار والأدعية الموثقة داخل التطبيق ولا يولّد آيات أو أحاديث ولا يُصدر فتاوى."
                } else {
                    "Offline Verified Islamic Assistant: Searches strictly across bundled verified Quran, Adhkar, and Duas texts. Never invents verses/hadiths or issues fatwas."
                },
                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.SoftGold),
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text(if (isAr) "ابحث في القرآن والأذكار والأدعية..." else "Search verified Quran, Adhkar & Duas...") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NoorColors.AntiqueGold,
                    unfocusedBorderColor = NoorColors.HairlineBorder,
                    focusedTextColor = NoorColors.Ivory,
                    unfocusedTextColor = NoorColors.Ivory
                ),
                modifier = Modifier.weight(1f)
            )
            TvFocusableButton(
                text = if (isAr) "بحث موثق" else "Verified Search",
                icon = Icons.Default.Search,
                isPrimary = true,
                focusRequester = askFocus,
                onClick = { onAsk(query) }
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(suggestions) { term ->
                TvFocusableButton(
                    text = term,
                    compact = true,
                    onClick = {
                        query = term
                        onAsk(term)
                    }
                )
            }
        }

        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            shape = TvSpacing.CardRadius,
            color = NoorColors.CardEmerald,
            border = BorderStroke(1.dp, NoorColors.SubtleHairline)
        ) {
            if (response == null) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isAr) "اختر أحد الموضوعات أعلاه أو اكتب عبارة للبحث في النصوص الموثقة." else "Select a topic above or enter a keyword to search verified sources.",
                        style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.MutedText)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = if (isAr) response.answerAr else response.answerEn,
                            style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold)
                        )
                    }
                    items(response.citations) { cit ->
                        TvFocusableCard(
                            onClick = { cit.targetRoute?.let(onNavigateRoute) }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isAr) cit.titleAr else cit.titleEn,
                                    style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.AntiqueGold)
                                )
                                Text(
                                    text = cit.excerptAr,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Serif)
                                )
                                Text(
                                    text = if (isAr) "المصدر: ${cit.sourceAr}" else "Source: ${cit.sourceEn}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            text = if (isAr) response.knowledgeBoundaryNoteAr else response.knowledgeBoundaryNoteEn,
                            style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    language: AppLanguage,
    clock: TvClockState,
    cityName: String,
    isOnline: Boolean,
    appSettings: AppSettingsEntity?,
    prayerSettings: PrayerSettingsEntity?,
    downloadsCount: Int,
    verificationReport: QuranVerificationReport?,
    onToggleLanguage: (String) -> Unit,
    onToggleNightReading: (Boolean) -> Unit,
    onChangeFontSize: (Float) -> Unit,
    onSelectBackdrop: (String) -> Unit,
    onAdjustAdhanVolume: (Float) -> Unit,
    onAdjustQuranVolume: (Float) -> Unit,
    onNavigate: (String) -> Unit,
    onExportBackup: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TvSpacing.SafeAreaHorizontal, vertical = TvSpacing.SafeAreaVertical),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Centered Settings Header matching the 6-screen visual grammar
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isAr) "الإعدادات" else "Settings",
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = NoorColors.SoftGold,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = if (isAr) "التفضيلات، التلاوة، الأذان والأدوات الإسلامية" else "Preferences, Recitation, Adhan & Islamic Tools",
                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SettingRowCard(title = if (isAr) "الأدوات والمكتبة الإسلامية" else "Islamic Tools & Library") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFocusableButton(
                            text = if (isAr) "الأدعية المأثورة" else "Prophetic Duas",
                            icon = Icons.Default.VolunteerActivism,
                            compact = true,
                            focusRequester = firstFocus,
                            onClick = { onNavigate("duas") }
                        )
                        TvFocusableButton(
                            text = if (isAr) "السبحة الإلكترونية" else "Electronic Tasbih",
                            icon = Icons.Default.TouchApp,
                            compact = true,
                            onClick = { onNavigate("tasbih") }
                        )
                        TvFocusableButton(
                            text = if (isAr) "المكتبة الإسلامية" else "Islamic Library",
                            icon = Icons.Default.LibraryBooks,
                            compact = true,
                            onClick = { onNavigate("library") }
                        )
                        TvFocusableButton(
                            text = if (isAr) "المساعد الإسلامي" else "Islamic Assistant",
                            icon = Icons.Default.Search,
                            compact = true,
                            onClick = { onNavigate("assistant") }
                        )
                        TvFocusableButton(
                            text = if (isAr) "مشغل القرآن والتنزيلات ($downloadsCount)" else "Quran Audio & Downloads ($downloadsCount)",
                            icon = Icons.Default.GraphicEq,
                            compact = true,
                            onClick = { onNavigate("quran_player") }
                        )
                    }
                }
            }

            item {
                SettingRowCard(title = if (isAr) "اللغة والاتجاه" else "Language & Direction") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvFocusableButton(
                            text = "العربية (RTL)",
                            isSelected = language == AppLanguage.ARABIC,
                            compact = true,
                            onClick = { onToggleLanguage("ar") }
                        )
                        TvFocusableButton(
                            text = "English (LTR)",
                            isSelected = language == AppLanguage.ENGLISH,
                            compact = true,
                            onClick = { onToggleLanguage("en") }
                        )
                    }
                }
            }

            item {
                SettingRowCard(title = if (isAr) "مظهر المصحف وحجم الخط العثماني" else "Mushaf Appearance & Uthmani Font Size") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFocusableButton(
                            text = if (appSettings?.nightReadingMode == true) {
                                if (isAr) "ورق المصحف الافتراضي: عاجي طبيعي" else "Default Mushaf Paper: Natural Ivory"
                            } else {
                                if (isAr) "ورق المصحف الافتراضي: مخطوطة زمردية" else "Default Mushaf Paper: Emerald Manuscript"
                            },
                            isSelected = appSettings?.nightReadingMode == true,
                            compact = true,
                            onClick = { onToggleNightReading(!(appSettings?.nightReadingMode ?: false)) }
                        )
                        TvFocusableButton(
                            text = if (isAr) "خط أصغر" else "Smaller Font",
                            compact = true,
                            onClick = { onChangeFontSize(((appSettings?.quranFontSizeSp ?: 30f) - 2f).coerceAtLeast(22f)) }
                        )
                        Text(
                            text = "${(appSettings?.quranFontSizeSp ?: 30f).toInt()}sp",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        TvFocusableButton(
                            text = if (isAr) "خط أكبر" else "Larger Font",
                            compact = true,
                            onClick = { onChangeFontSize(((appSettings?.quranFontSizeSp ?: 30f) + 2f).coerceAtMost(46f)) }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFocusableButton(
                            text = if (isAr) "مسجد ليلي" else "Night Mosque",
                            isSelected = appSettings?.backdropId == "mosque_night",
                            compact = true,
                            onClick = { onSelectBackdrop("mosque_night") }
                        )
                        TvFocusableButton(
                            text = if (isAr) "أقواس إسلامية" else "Islamic Arch",
                            isSelected = appSettings?.backdropId == "islamic_arch",
                            compact = true,
                            onClick = { onSelectBackdrop("islamic_arch") }
                        )
                        TvFocusableButton(
                            text = if (isAr) "شعار الهلال الذهبي" else "Golden Crescent",
                            isSelected = appSettings?.backdropId == "brand_crest",
                            compact = true,
                            onClick = { onSelectBackdrop("brand_crest") }
                        )
                    }
                }
            }

            item {
                SettingRowCard(title = if (isAr) "مستوى صوت الأذان والتلاوة" else "Adhan & Quran Volume") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(text = if (isAr) "صوت الأذان:" else "Adhan Vol:", style = MaterialTheme.typography.bodyLarge)
                            TvFocusableButton(text = "-10%", compact = true, onClick = { onAdjustAdhanVolume(((appSettings?.adhanVolume ?: 0.85f) - 0.1f).coerceIn(0f, 1f)) })
                            Text(text = "${((appSettings?.adhanVolume ?: 0.85f) * 100).toInt()}%", style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                            TvFocusableButton(text = "+10%", compact = true, onClick = { onAdjustAdhanVolume(((appSettings?.adhanVolume ?: 0.85f) + 0.1f).coerceIn(0f, 1f)) })
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(text = if (isAr) "صوت القرآن:" else "Quran Vol:", style = MaterialTheme.typography.bodyLarge)
                            TvFocusableButton(text = "-10%", compact = true, onClick = { onAdjustQuranVolume(((appSettings?.quranVolume ?: 0.9f) - 0.1f).coerceIn(0f, 1f)) })
                            Text(text = "${((appSettings?.quranVolume ?: 0.9f) * 100).toInt()}%", style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
                            TvFocusableButton(text = "+10%", compact = true, onClick = { onAdjustQuranVolume(((appSettings?.quranVolume ?: 0.9f) + 0.1f).coerceIn(0f, 1f)) })
                        }
                    }
                }
            }

            item {
                SettingRowCard(title = if (isAr) "مواقيت الصلاة والنسخ الاحتياطي" else "Prayer Schedule & Local Backup") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvFocusableButton(
                            text = if (isAr) "إعداد المدينة والمواقيت والمؤذن" else "City, Method & Muezzin",
                            compact = true,
                            onClick = { onNavigate("prayer_times") }
                        )
                        TvFocusableButton(
                            text = if (isAr) "تصدير نسخة احتياطية" else "Export Local Backup",
                            icon = Icons.Default.Backup,
                            compact = true,
                            onClick = onExportBackup
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isAr) {
                            "المدينة الحالية: ${prayerSettings?.cityNameAr ?: ""} · الطريقة: ${prayerSettings?.calculationMethod ?: ""}"
                        } else {
                            "Active City: ${prayerSettings?.cityNameEn ?: ""} · Method: ${prayerSettings?.calculationMethod ?: ""}"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            item {
                SettingRowCard(title = if (isAr) "الخصوصية وسلامة المصحف" else "Privacy & Mushaf Integrity") {
                    Text(
                        text = if (isAr) {
                            "نور ورحمة TV (com.noorwarahma.tv) — يعمل محلياً دون تتبع أو إعلانات، مع نسخة مصحف المدينة (حفص) الكاملة + التفسير الميسر + الترجمة الإنجليزية.\nالنص القرآني الموثق: ${verificationReport?.surahCount ?: 114} سورة · ${verificationReport?.ayahCount ?: 6236} آية · ${verificationReport?.pageCount ?: 604} صفحة."
                        } else {
                            "NOOR WA RAHMA TV (com.noorwarahma.tv) — Offline-first with zero analytics, zero ads, full 604-page Mushaf Al-Madinah (Hafs) + Tafsir Al-Muyassar + Sahih En bundled.\nVerified Text: ${verificationReport?.surahCount ?: 114} Surahs · ${verificationReport?.ayahCount ?: 6236} Ayahs · ${verificationReport?.pageCount ?: 604} Pages."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingRowCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = NoorColors.CardEmerald,
        border = BorderStroke(1.dp, NoorColors.SubtleHairline)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(color = NoorColors.SoftGold, fontWeight = FontWeight.SemiBold)
            )
            content()
        }
    }
}
