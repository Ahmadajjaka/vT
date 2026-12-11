package com.noorwarahma.tv.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorwarahma.tv.data.local.entity.DhikrEntity
import com.noorwarahma.tv.data.local.entity.DuaEntity
import com.noorwarahma.tv.data.local.entity.FavoriteEntity
import com.noorwarahma.tv.data.local.entity.TasbihSessionEntity
import com.noorwarahma.tv.domain.model.AppLanguage
import com.noorwarahma.tv.domain.model.QiblaResult
import com.noorwarahma.tv.presentation.TvClockState
import com.noorwarahma.tv.ui.components.TvCircularIconButton
import com.noorwarahma.tv.ui.components.TvFocusableButton
import com.noorwarahma.tv.ui.components.TvTopBar
import com.noorwarahma.tv.ui.theme.NoorColors
import com.noorwarahma.tv.ui.theme.TvSpacing
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class AdhkarCategory(val key: String, val ar: String, val en: String, val descAr: String, val descEn: String) {
    MORNING("MORNING", "أذكار الصباح", "Morning Adhkar", "من أذكار الصباح اليومية", "Daily Morning Remembrances"),
    EVENING("EVENING", "أذكار المساء", "Evening Adhkar", "من أذكار المساء اليومية", "Daily Evening Remembrances"),
    SLEEP("SLEEP", "أذكار النوم", "Sleep Adhkar", "من أذكار النوم المأثورة", "Prophetic Sleep Remembrances"),
    WAKING("WAKING", "أذكار الاستيقاظ", "Waking Adhkar", "أذكار الاستيقاظ من النوم", "Waking Remembrances"),
    PRAYER("PRAYER", "أذكار الصلاة", "Prayer Adhkar", "أذكار الصلاة والتسبيح", "Prayer Remembrances"),
    AFTER_PRAYER("AFTER_PRAYER", "بعد الصلاة", "After Prayer", "أذكار بعد السلام من الصلاة", "Post-Prayer Remembrances"),
    GENERAL("GENERAL", "أذكار عامة", "General Adhkar", "أذكار وجوامع الكلم", "General Remembrances")
}

/**
 * Panel 6 of the Reference Collage: الأذكار — أذكار الصباح والمساء
 * Dark emerald category header card, central Ivory Parchment (#EFE6D2) Dhikr card with dark sepia ink,
 * flanking circular - / + buttons around large counter, and bottom pill toggle for Evening/Morning Adhkar.
 */
@Composable
fun AdhkarScreen(
    language: AppLanguage,
    clock: TvClockState,
    cityName: String,
    isOnline: Boolean,
    adhkar: List<DhikrEntity>,
    favorites: List<FavoriteEntity>,
    onToggleFavorite: (DhikrEntity, Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    var category by remember { mutableStateOf(AdhkarCategory.MORNING) }
    val filtered = remember(adhkar, category) { adhkar.filter { it.category == category.key } }
    var index by remember(category) { mutableIntStateOf(0) }
    val current = filtered.getOrNull(index.coerceIn(0, (filtered.size - 1).coerceAtLeast(0)))
    var countDone by remember(current?.id) { mutableIntStateOf(0) }
    val favKeys = remember(favorites) { favorites.map { it.key }.toSet() }
    val plusBtnFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { plusBtnFocus.requestFocus() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TvSpacing.SafeAreaHorizontal, vertical = TvSpacing.SafeAreaVertical),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Centered Header
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isAr) "الأذكار" else "Adhkar",
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = NoorColors.SoftGold,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = if (isAr) "أذكار الصباح والمساء" else "Morning & Evening Adhkar",
                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
            )
        }

        // Category Quick Strip (Morning / Evening / Sleep / After Prayer / ...)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AdhkarCategory.entries) { cat ->
                TvFocusableButton(
                    text = if (isAr) cat.ar else cat.en,
                    isSelected = cat == category,
                    compact = true,
                    onClick = { category = cat }
                )
            }
        }

        if (current != null) {
            val targetCount = current.repeatCount.coerceAtLeast(1)
            val favKey = "DHIKR_${current.id}"
            val isFav = favKeys.contains(favKey)

            // Main Framed Card Pair: Dark Emerald Header + Ivory Parchment Body
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(0.76f),
                shape = RoundedCornerShape(16.dp),
                color = NoorColors.CardEmerald,
                border = BorderStroke(1.dp, NoorColors.SubtleHairline)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Emerald Top Banner
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (category == AdhkarCategory.EVENING || category == AdhkarCategory.SLEEP) {
                                Icons.Default.NightsStay
                            } else {
                                Icons.Default.WbSunny
                            },
                            contentDescription = null,
                            tint = NoorColors.AntiqueGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (isAr) current.titleAr else current.titleEn,
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = NoorColors.Ivory,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${if (isAr) category.descAr else category.descEn} · (${index + 1}/${filtered.size})",
                            style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                        )
                    }

                    // Ivory Parchment Card (#EFE6D2) matching Panel 6 directly
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = NoorColors.IvoryPaper,
                        border = BorderStroke(1.dp, NoorColors.IvoryPaperBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 28.dp, vertical = 16.dp)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = current.textAr,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 23.sp,
                                    lineHeight = 38.sp,
                                    color = NoorColors.IvoryParchmentInk
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isAr) current.sourceAr else current.sourceEn,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color(0xFF6B532B),
                                    fontSize = 12.sp
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Counter Row: Circular - | Large Count / Target | Circular + (plus Prev/Next & Star)
            Row(
                modifier = Modifier.fillMaxWidth(0.76f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TvFocusableButton(
                        text = if (isAr) "السابق" else "Prev",
                        compact = true,
                        onClick = { if (index > 0) index-- }
                    )
                    TvCircularIconButton(
                        icon = Icons.Default.Remove,
                        contentDescription = if (isAr) "إنقاص" else "Decrement",
                        onClick = { if (countDone > 0) countDone-- }
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = countDone.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = NoorColors.Ivory,
                            fontSize = 34.sp,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Text(
                        text = "/ $targetCount",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = NoorColors.MutedText,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TvCircularIconButton(
                        icon = Icons.Default.Add,
                        contentDescription = if (isAr) "تسبيح" else "Increment",
                        isHighlighted = true,
                        focusRequester = plusBtnFocus,
                        onClick = {
                            if (countDone + 1 < targetCount) {
                                countDone++
                            } else {
                                countDone = targetCount
                                if (index < filtered.lastIndex) index++
                            }
                        }
                    )
                    TvFocusableButton(
                        text = if (isFav) "★" else "☆",
                        compact = true,
                        onClick = { onToggleFavorite(current, isFav) }
                    )
                    TvFocusableButton(
                        text = if (isAr) "التالي" else "Next",
                        compact = true,
                        onClick = { if (index < filtered.lastIndex) index++ }
                    )
                }
            }

            // Bottom Pill Button (الانتقال إلى أذكار المساء / الصباح) matching Panel 6
            val switchToMorning = category != AdhkarCategory.MORNING
            Surface(
                onClick = {
                    category = if (switchToMorning) AdhkarCategory.MORNING else AdhkarCategory.EVENING
                },
                shape = TvSpacing.PillRadius,
                color = NoorColors.CardEmerald,
                border = BorderStroke(1.dp, NoorColors.HairlineBorder),
                modifier = Modifier.fillMaxWidth(0.76f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (switchToMorning) Icons.Default.WbSunny else Icons.Default.NightsStay,
                        contentDescription = null,
                        tint = NoorColors.SoftGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (switchToMorning) {
                            if (isAr) "الانتقال إلى أذكار الصباح" else "Switch to Morning Adhkar"
                        } else {
                            if (isAr) "الانتقال إلى أذكار المساء" else "Switch to Evening Adhkar"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = NoorColors.Ivory,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun DuasScreen(
    language: AppLanguage,
    clock: TvClockState,
    cityName: String,
    isOnline: Boolean,
    duas: List<DuaEntity>,
    favorites: List<FavoriteEntity>,
    onToggleFavorite: (DuaEntity, Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    var category by remember { mutableStateOf("QURANIC") }
    val filtered = remember(duas, category) { duas.filter { it.category == category } }
    var index by remember(category) { mutableIntStateOf(0) }
    val current = filtered.getOrNull(index.coerceIn(0, (filtered.size - 1).coerceAtLeast(0)))
    val favKeys = remember(favorites) { favorites.map { it.key }.toSet() }
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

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

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvFocusableButton(
                text = if (isAr) "أدعية قرآنية" else "Quranic Duas",
                isSelected = category == "QURANIC",
                focusRequester = firstFocus,
                onClick = { category = "QURANIC" }
            )
            TvFocusableButton(
                text = if (isAr) "أدعية نبوية" else "Prophetic Duas",
                isSelected = category == "PROPHETIC",
                onClick = { category = "PROPHETIC" }
            )
        }

        if (current != null) {
            val favKey = "DUA_${current.id}"
            val isFav = favKeys.contains(favKey)

            Surface(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                shape = TvSpacing.CardRadius,
                color = NoorColors.CardEmerald,
                border = BorderStroke(1.dp, NoorColors.HairlineBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${if (isAr) current.titleAr else current.titleEn} · (${index + 1}/${filtered.size})",
                        style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.SoftGold)
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = NoorColors.IvoryPaper,
                        border = BorderStroke(1.dp, NoorColors.IvoryPaperBorder)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = current.textAr,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 25.sp,
                                    lineHeight = 42.sp,
                                    color = NoorColors.IvoryParchmentInk
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isAr) "المصدر: ${current.sourceAr}" else "Source: ${current.sourceEn}",
                            style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.AntiqueGold)
                        )
                        Text(
                            text = if (isAr) current.virtueAr else current.virtueEn,
                            style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TvFocusableButton(text = if (isAr) "السابق" else "Previous", onClick = { if (index > 0) index-- })
                TvFocusableButton(
                    text = if (isFav) (if (isAr) "إزالة من المفضلة ★" else "Remove Favorite ★") else (if (isAr) "حفظ في المفضلة ☆" else "Favorite ☆"),
                    isPrimary = true,
                    onClick = { onToggleFavorite(current, isFav) }
                )
                TvFocusableButton(text = if (isAr) "التالي" else "Next", onClick = { if (index < filtered.lastIndex) index++ })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasbihScreen(
    language: AppLanguage,
    clock: TvClockState,
    cityName: String,
    isOnline: Boolean,
    dailyTotal: Int,
    lifetimeTotal: Int,
    sessions: List<TasbihSessionEntity>,
    soundEnabled: Boolean,
    onSaveSession: (String, Int, Int) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val dhikrOptions = listOf(
        "سُبْحَانَ اللَّهِ",
        "الْحَمْدُ لِلَّهِ",
        "اللَّهُ أَكْبَرُ",
        "لَا إِلَٰهَ إِلَّا اللَّهُ",
        "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ"
    )
    var selectedDhikr by remember { mutableStateOf(dhikrOptions.first()) }
    var target by remember { mutableIntStateOf(33) }
    var count by remember { mutableIntStateOf(0) }
    var pulseTrigger by remember { mutableStateOf(false) }

    val toneGen = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 35) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { toneGen?.release() } }

    val pulseScale by animateFloatAsState(
        targetValue = if (pulseTrigger) 1.07f else 1.0f,
        animationSpec = tween(durationMillis = 120),
        finishedListener = { pulseTrigger = false },
        label = "tasbih_pulse"
    )
    val mainButtonFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { mainButtonFocus.requestFocus() } }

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

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1.2f).fillMaxHeight(),
                shape = TvSpacing.CardRadius,
                color = NoorColors.CardEmerald,
                border = BorderStroke(1.dp, NoorColors.HairlineBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedDhikr,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Serif,
                            color = NoorColors.SoftGold
                        )
                    )

                    Box(
                        modifier = Modifier.size(176.dp).scale(pulseScale),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = NoorColors.ActiveOliveFill,
                                style = Stroke(width = 12f)
                            )
                            val sweep = ((count.toFloat() / target.coerceAtLeast(1).toFloat()) * 360f).coerceIn(0f, 360f)
                            drawArc(
                                color = NoorColors.AntiqueGold,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = 14f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 54.sp,
                                    color = NoorColors.Ivory,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Text(
                                text = if (isAr) "الهدف: $target" else "Target: $target",
                                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.SoftGold)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvFocusableButton(
                            text = if (isAr) "تسبيح (OK)" else "Count (OK)",
                            isPrimary = true,
                            focusRequester = mainButtonFocus,
                            onClick = {
                                count++
                                pulseTrigger = true
                                if (soundEnabled) runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 35) }
                            }
                        )
                        TvFocusableButton(
                            text = if (isAr) "حفظ الجلسة" else "Save",
                            icon = Icons.Default.Save,
                            compact = true,
                            onClick = {
                                onSaveSession(selectedDhikr, count, target)
                                count = 0
                            }
                        )
                        TvFocusableButton(
                            text = if (isAr) "ضبط" else "Reset",
                            icon = Icons.Default.Refresh,
                            compact = true,
                            onClick = { count = 0 }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        shape = TvSpacing.CardRadius,
                        color = NoorColors.CardEmerald,
                        border = BorderStroke(1.dp, NoorColors.SubtleHairline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = if (isAr) "مجموع اليوم" else "Today", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${dailyTotal + count}",
                                    style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.SoftGold, fontFeatureSettings = "tnum")
                                )
                            }
                            Column {
                                Text(text = if (isAr) "الإجمالي" else "Lifetime", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${lifetimeTotal + count}",
                                    style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.Ivory, fontFeatureSettings = "tnum")
                                )
                            }
                            TvFocusableButton(
                                text = if (soundEnabled) (if (isAr) "الصوت: ✓" else "Sound: On") else (if (isAr) "الصوت: ✕" else "Sound: Off"),
                                compact = true,
                                onClick = { onToggleSound(!soundEnabled) }
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = if (isAr) "الهدف والذكر" else "Target & Dhikr",
                        style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(33, 99, 100, 1000).forEach { t ->
                            TvFocusableButton(
                                text = t.toString(),
                                isSelected = target == t,
                                compact = true,
                                onClick = { target = t }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dhikrOptions.forEach { d ->
                            TvFocusableButton(
                                text = d,
                                isSelected = d == selectedDhikr,
                                compact = true,
                                onClick = { selectedDhikr = d }
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = if (isAr) "آخر الجلسات المحفوظة" else "Saved Sessions",
                        style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold)
                    )
                }

                items(sessions.take(10), key = { it.id }) { s ->
                    Surface(
                        shape = TvSpacing.ButtonRadius,
                        color = NoorColors.CardEmerald
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = s.dhikrTextAr, style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.Ivory))
                            Text(text = "${s.count} / ${s.target} · ${s.dateKey}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Panel 5 of the Reference Collage: القبلة — اتجاه مكة المكرمة
 * Radial compass dial with golden needle, center Kaaba emblem, Arabic cardinals (ش ق ج غ),
 * outer azimuth marker, and clean 2-card Qibla Bearing & Kaaba Distance bottom bar.
 */
@Composable
fun QiblaScreen(
    language: AppLanguage,
    clock: TvClockState,
    cityName: String,
    isOnline: Boolean,
    qibla: QiblaResult,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val formattedDist = remember(qibla.distanceKm) {
        NumberFormat.getIntegerInstance(Locale.US).format(qibla.distanceKm.toInt())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TvSpacing.SafeAreaHorizontal, vertical = TvSpacing.SafeAreaVertical),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Centered Header
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isAr) "القبلة" else "Qibla",
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = NoorColors.SoftGold,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = if (isAr) "اتجاه مكة المكرمة" else "Direction of Makkah",
                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
            )
        }

        // Centered Precision Qibla Dial with Center Kaaba Icon
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(290.dp)) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)

                // Soft radial emerald spotlight behind compass
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NoorColors.ActiveOliveFill.copy(alpha = 0.50f),
                            NoorColors.EmeraldCanvas.copy(alpha = 0.0f)
                        ),
                        center = c,
                        radius = r * 1.15f
                    ),
                    radius = r * 1.15f
                )

                // Outer dashed orbit
                drawCircle(
                    color = NoorColors.AntiqueGold.copy(alpha = 0.35f),
                    radius = r * 0.96f,
                    style = Stroke(
                        width = 1.6f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
                    )
                )
                // Main compass ring
                drawCircle(
                    color = NoorColors.AntiqueGold.copy(alpha = 0.55f),
                    radius = r * 0.76f,
                    style = Stroke(width = 2.0f)
                )
                drawCircle(
                    color = NoorColors.AntiqueGold.copy(alpha = 0.25f),
                    radius = r * 0.50f,
                    style = Stroke(width = 1.2f)
                )

                // 24 subtle radial ticks
                for (deg in 0 until 360 step 15) {
                    val tr = Math.toRadians(deg - 90.0)
                    val inner = if (deg % 90 == 0) 0.66f else 0.72f
                    val outer = 0.76f
                    drawLine(
                        color = if (deg % 90 == 0) NoorColors.SoftGold else NoorColors.MutedGold.copy(alpha = 0.45f),
                        start = Offset(c.x + (r * inner * cos(tr)).toFloat(), c.y + (r * inner * sin(tr)).toFloat()),
                        end = Offset(c.x + (r * outer * cos(tr)).toFloat(), c.y + (r * outer * sin(tr)).toFloat()),
                        strokeWidth = if (deg % 90 == 0) 2.8f else 1.2f
                    )
                }

                // Golden needle pointing precisely toward qibla.bearingDegrees
                val qiblaRad = Math.toRadians(qibla.bearingDegrees - 90.0)
                val tip = Offset(
                    c.x + (r * 0.68f * cos(qiblaRad)).toFloat(),
                    c.y + (r * 0.68f * sin(qiblaRad)).toFloat()
                )
                val tail = Offset(
                    c.x - (r * 0.42f * cos(qiblaRad)).toFloat(),
                    c.y - (r * 0.42f * sin(qiblaRad)).toFloat()
                )
                val perpX = (-(sin(qiblaRad)) * 10f).toFloat()
                val perpY = (cos(qiblaRad) * 10f).toFloat()

                val needlePath = Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(c.x + perpX, c.y + perpY)
                    lineTo(tail.x, tail.y)
                    lineTo(c.x - perpX, c.y - perpY)
                    close()
                }
                drawPath(needlePath, color = NoorColors.AntiqueGold)

                // Outer Kaaba azimuth indicator on the dotted circle
                val kaabaOrbit = Offset(
                    c.x + (r * 0.96f * cos(qiblaRad)).toFloat(),
                    c.y + (r * 0.96f * sin(qiblaRad)).toFloat()
                )
                drawRect(
                    color = NoorColors.IvoryParchmentInk,
                    topLeft = Offset(kaabaOrbit.x - 10f, kaabaOrbit.y - 10f),
                    size = Size(20f, 20f)
                )
                drawRect(
                    color = NoorColors.AntiqueGold,
                    topLeft = Offset(kaabaOrbit.x - 10f, kaabaOrbit.y - 4f),
                    size = Size(20f, 4f)
                )

                // Center stylized Kaaba cube with Kiswah gold band
                val kSize = 44f
                drawRect(
                    color = Color(0xFF141311),
                    topLeft = Offset(c.x - kSize / 2f, c.y - kSize / 2f),
                    size = Size(kSize, kSize)
                )
                drawRect(
                    color = NoorColors.AntiqueGold,
                    topLeft = Offset(c.x - kSize / 2f, c.y - kSize / 2f),
                    size = Size(kSize, kSize),
                    style = Stroke(width = 2.2f)
                )
                drawRect(
                    color = NoorColors.AntiqueGold,
                    topLeft = Offset(c.x - kSize / 2f, c.y - kSize * 0.22f),
                    size = Size(kSize, 7f)
                )
            }

            // Cardinal Labels matching Reference Panel 5 (ش ق ج غ in AR, N E S W in EN)
            Text(
                text = if (isAr) "ش" else "N",
                style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold, fontWeight = FontWeight.Bold),
                modifier = Modifier.offset(y = (-132).dp)
            )
            Text(
                text = if (isAr) "ج" else "S",
                style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.MutedText),
                modifier = Modifier.offset(y = 132.dp)
            )
            Text(
                text = if (isAr) "ق" else "E",
                style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.MutedText),
                modifier = Modifier.offset(x = if (isAr) (-132).dp else 132.dp)
            )
            Text(
                text = if (isAr) "غ" else "W",
                style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.MutedText),
                modifier = Modifier.offset(x = if (isAr) 132.dp else (-132).dp)
            )
        }

        // Bottom 2-Card Metric Bar: اتجاه القبلة | المسافة إلى الكعبة
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(0.62f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = NoorColors.CardEmerald,
                    border = BorderStroke(1.dp, NoorColors.SubtleHairline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isAr) "اتجاه القبلة" else "Qibla Direction",
                                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                            )
                            Text(
                                text = "${qibla.bearingDegrees.toInt()}°",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    color = NoorColors.Ivory,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = null,
                            tint = NoorColors.SoftGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = NoorColors.CardEmerald,
                    border = BorderStroke(1.dp, NoorColors.SubtleHairline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isAr) "المسافة إلى الكعبة" else "Distance to Kaaba",
                                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText)
                            )
                            Text(
                                text = if (isAr) "$formattedDist كم" else "$formattedDist km",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    color = NoorColors.Ivory,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = NoorColors.SoftGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Text(
                text = if (isAr) {
                    "$cityName · زاوية حسابية دقيقة من الشمال الحقيقي (${if (qibla.isTvSensorSupported) "حساس نشط" else "حساب جغرافي للتلفاز"})"
                } else {
                    "$cityName · Computed geodesic bearing clockwise from True North"
                },
                style = MaterialTheme.typography.bodyMedium.copy(color = NoorColors.MutedText, fontSize = 12.sp)
            )
        }
    }
}
