package com.noorwarahma.tv.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorwarahma.tv.data.local.entity.DhikrEntity
import com.noorwarahma.tv.data.local.entity.DuaEntity
import com.noorwarahma.tv.data.local.entity.FavoriteEntity
import com.noorwarahma.tv.data.local.entity.TasbihSessionEntity
import com.noorwarahma.tv.domain.model.AppLanguage
import com.noorwarahma.tv.domain.model.QiblaResult
import com.noorwarahma.tv.presentation.TvClockState
import com.noorwarahma.tv.ui.components.TvFocusableButton
import com.noorwarahma.tv.ui.components.TvTopBar
import com.noorwarahma.tv.ui.theme.NoorColors
import com.noorwarahma.tv.ui.theme.TvSpacing
import kotlin.math.cos
import kotlin.math.sin

enum class AdhkarCategory(val key: String, val ar: String, val en: String) {
    MORNING("MORNING", "أذكار الصباح", "Morning"),
    EVENING("EVENING", "أذكار المساء", "Evening"),
    SLEEP("SLEEP", "أذكار النوم", "Sleep"),
    WAKING("WAKING", "أذكار الاستيقاظ", "Waking"),
    PRAYER("PRAYER", "أذكار الصلاة", "Prayer"),
    AFTER_PRAYER("AFTER_PRAYER", "بعد الصلاة", "After Prayer"),
    GENERAL("GENERAL", "أذكار عامة", "General")
}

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
    var remainingReps by remember(current?.id) { mutableIntStateOf(current?.repeatCount ?: 1) }
    val favKeys = remember(favorites) { favorites.map { it.key }.toSet() }
    val countBtnFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { countBtnFocus.requestFocus() } }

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
            val favKey = "DHIKR_${current.id}"
            val isFav = favKeys.contains(favKey)

            Surface(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                shape = TvSpacing.CardRadius,
                color = NoorColors.DeepNavy,
                border = BorderStroke(1.dp, NoorColors.HairlineBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) current.titleAr else current.titleEn,
                            style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.SoftGold)
                        )
                        Text(
                            text = "${index + 1} / ${filtered.size} · ${if (isAr) "التكرار" else "Repeat"}: ${current.repeatCount}",
                            style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.MutedText)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = current.textAr,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontSize = 24.sp,
                                lineHeight = 42.sp,
                                color = NoorColors.Ivory
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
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
                TvFocusableButton(
                    text = if (isAr) "السابق" else "Previous",
                    onClick = { if (index > 0) index-- }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvFocusableButton(
                        text = if (remainingReps > 0) {
                            if (isAr) "تسبيح الذكر (المتبقي: $remainingReps)" else "Count ($remainingReps left)"
                        } else {
                            if (isAr) "اكتمل الذكر ✓" else "Completed ✓"
                        },
                        isPrimary = true,
                        focusRequester = countBtnFocus,
                        onClick = {
                            if (remainingReps > 1) {
                                remainingReps--
                            } else {
                                remainingReps = 0
                                if (index < filtered.lastIndex) index++
                            }
                        }
                    )
                    TvFocusableButton(
                        text = if (isFav) (if (isAr) "في المفضلة ★" else "Favorited ★") else (if (isAr) "إضافة للمفضلة ☆" else "Favorite ☆"),
                        onClick = { onToggleFavorite(current, isFav) }
                    )
                }
                TvFocusableButton(
                    text = if (isAr) "التالي" else "Next",
                    onClick = { if (index < filtered.lastIndex) index++ }
                )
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
                color = NoorColors.DeepNavy,
                border = BorderStroke(1.dp, NoorColors.HairlineBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${if (isAr) current.titleAr else current.titleEn} · (${index + 1}/${filtered.size})",
                        style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.SoftGold)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = current.textAr,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontSize = 26.sp,
                                lineHeight = 44.sp,
                                color = NoorColors.Ivory
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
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
            // Giant TV Tasbih Counter
            Surface(
                modifier = Modifier.weight(1.2f).fillMaxHeight(),
                shape = TvSpacing.CardRadius,
                color = NoorColors.DeepNavy,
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
                                color = NoorColors.RoyalBlue,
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

            // Right Controls & Saved History (scrollable cleanly on 540dp TV height)
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Surface(
                        shape = TvSpacing.CardRadius,
                        color = NoorColors.DeepNavy,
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
                        color = NoorColors.DeepNavy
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
    val backFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { backFocus.requestFocus() } }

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
            backFocusRequester = backFocus
        )

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Precision Mathematical Qibla Azimuth Dial with Degree Ticks & Cardinals
            Surface(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                shape = TvSpacing.CardRadius,
                color = NoorColors.DeepNavy,
                border = BorderStroke(1.dp, NoorColors.HairlineBorder)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(270.dp)) {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(color = NoorColors.RoyalBlue, radius = r, style = Stroke(width = 4f))
                        drawCircle(color = NoorColors.AntiqueGold.copy(alpha = 0.35f), radius = r * 0.78f, style = Stroke(width = 2f))

                        // 24 compass degree ticks (every 15 degrees)
                        for (deg in 0 until 360 step 15) {
                            val tickRad = Math.toRadians(deg - 90.0)
                            val inner = if (deg % 90 == 0) 0.84f else 0.90f
                            val start = Offset(
                                c.x + (r * inner * cos(tickRad)).toFloat(),
                                c.y + (r * inner * sin(tickRad)).toFloat()
                            )
                            val end = Offset(
                                c.x + (r * 0.98f * cos(tickRad)).toFloat(),
                                c.y + (r * 0.98f * sin(tickRad)).toFloat()
                            )
                            drawLine(
                                color = if (deg % 90 == 0) NoorColors.SoftGold else NoorColors.MutedText.copy(alpha = 0.45f),
                                start = start,
                                end = end,
                                strokeWidth = if (deg % 90 == 0) 3.5f else 1.5f
                            )
                        }

                        val rad = Math.toRadians(qibla.bearingDegrees - 90.0)
                        val tip = Offset(
                            x = c.x + (r * 0.72f * cos(rad)).toFloat(),
                            y = c.y + (r * 0.72f * sin(rad)).toFloat()
                        )
                        drawLine(
                            color = NoorColors.AntiqueGold,
                            start = c,
                            end = tip,
                            strokeWidth = 10f
                        )
                        drawCircle(color = NoorColors.SoftGold, radius = 14f, center = tip)
                        drawCircle(color = NoorColors.Ivory, radius = 8f, center = c)
                    }
                    Text("N", style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.SoftGold), modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp))
                    Text("S", style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.MutedText), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp))
                    Text("E", style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.MutedText), modifier = Modifier.align(Alignment.CenterEnd).padding(end = 22.dp))
                    Text("W", style = MaterialTheme.typography.titleMedium.copy(color = NoorColors.MutedText), modifier = Modifier.align(Alignment.CenterStart).padding(start = 22.dp))
                }
            }

            Column(
                modifier = Modifier.weight(1.2f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isAr) "اتجاه القبلة الحسابي" else "Computed Qibla Bearing",
                    style = MaterialTheme.typography.headlineLarge.copy(color = NoorColors.SoftGold)
                )
                Text(
                    text = "${String.format(java.util.Locale.US, "%.1f", qibla.bearingDegrees)}° (${if (isAr) qibla.cardinalAr else qibla.cardinalEn})",
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = NoorColors.Ivory,
                        fontFeatureSettings = "tnum"
                    )
                )
                Text(
                    text = if (isAr) {
                        "المسافة إلى الكعبة المشرفة: ${qibla.distanceKm.toInt()} كم"
                    } else {
                        "Distance to the Kaaba: ${qibla.distanceKm.toInt()} km"
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.AntiqueGold)
                )

                Surface(
                    shape = TvSpacing.CardRadius,
                    color = NoorColors.RoyalBlue.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, NoorColors.HairlineBorder)
                ) {
                    val notice = if (qibla.isTvSensorSupported) {
                        if (isAr) "تُحسب الزاوية جغرافياً باتجاه الشمال الحقيقي (0° شمال، 90° شرق). تأكد من توجيه القياس نحو الشمال الجغرافي."
                        else "Angle is measured clockwise from True North (0° North, 90° East)."
                    } else {
                        if (isAr) "تنبيه لأجهزة التلفاز: أجهزة TCL / Android TV لا تحتوي غالباً على حساس بوصلة مغناطيسي؛ لذا يعرض التطبيق الزاوية الحسابية الدقيقة من إحداثيات مدينتك باتجاه الشمال الحقيقي ولا يدّعي دوران التلفاز الفيزيائي."
                        else "TV Hardware Notice: Most Android TVs lack a physical magnetometer sensor. This screen shows the exact geodesic angle clockwise from True North based on your city coordinates."
                    }
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.bodyLarge.copy(color = NoorColors.Ivory),
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        }
    }
}
