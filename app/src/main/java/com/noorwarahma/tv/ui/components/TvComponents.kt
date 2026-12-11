package com.noorwarahma.tv.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noorwarahma.tv.R
import com.noorwarahma.tv.domain.model.AppLanguage
import com.noorwarahma.tv.domain.model.PrayerType
import com.noorwarahma.tv.media.QuranPlaybackState
import com.noorwarahma.tv.ui.theme.NoorColors
import com.noorwarahma.tv.ui.theme.TvSpacing
import kotlin.math.cos
import kotlin.math.sin

/**
 * Remote-first focusable TV card relying cleanly on Compose's native D-pad clickable+focusable
 * pipeline (prevents double-fire on OK/Enter) with Antique Gold border and gentle lift.
 */
@Composable
fun TvFocusableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onFocused: (() -> Unit)? = null,
    containerColor: Color = NoorColors.DeepNavy,
    focusedContainerColor: Color = NoorColors.RoyalBlue,
    isSelected: Boolean = false,
    padding: PaddingValues = PaddingValues(14.dp),
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1.0f,
        animationSpec = tween(durationMillis = 150),
        label = "tv_card_scale"
    )
    val borderColor = when {
        isFocused -> NoorColors.AntiqueGold
        isSelected -> NoorColors.SoftGold.copy(alpha = 0.65f)
        else -> NoorColors.SubtleHairline
    }
    val borderWidth = if (isFocused) TvSpacing.FocusBorderWidth else 1.dp

    val baseMod = modifier
        .scale(scale)
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        .onFocusChanged {
            isFocused = it.isFocused
            if (it.isFocused) onFocused?.invoke()
        }
        .clip(TvSpacing.CardRadius)
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = onClick
        )

    Surface(
        modifier = baseMod,
        shape = TvSpacing.CardRadius,
        color = if (isFocused) focusedContainerColor else containerColor,
        border = BorderStroke(borderWidth, borderColor),
        tonalElevation = if (isFocused) 6.dp else 1.dp,
        shadowElevation = if (isFocused) 12.dp else 2.dp
    ) {
        Box(modifier = Modifier.padding(padding)) {
            content(isFocused)
        }
    }
}

@Composable
fun TvFocusableButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isPrimary: Boolean = false,
    isSelected: Boolean = false,
    compact: Boolean = false,
    focusRequester: FocusRequester? = null,
    onFocused: (() -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "tv_btn_scale"
    )

    val bgColor = when {
        isFocused && isPrimary -> NoorColors.SoftGold
        isPrimary -> NoorColors.AntiqueGold
        isFocused -> NoorColors.RoyalBlue
        isSelected -> NoorColors.RoyalBlue.copy(alpha = 0.85f)
        else -> NoorColors.DeepNavy
    }
    val textColor = if (isPrimary) NoorColors.MidnightNavy else NoorColors.Ivory
    val borderColor = when {
        isFocused -> NoorColors.SoftGold
        isSelected -> NoorColors.AntiqueGold
        else -> NoorColors.SubtleHairline
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused?.invoke()
            }
            .clip(TvSpacing.ButtonRadius)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        shape = TvSpacing.ButtonRadius,
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.5.dp else 1.dp, borderColor),
        shadowElevation = if (isFocused) 10.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 18.dp,
                vertical = if (compact) 8.dp else 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(if (compact) 17.dp else 19.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = textColor,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = textColor,
                    fontSize = if (compact) 13.sp else 14.sp,
                    fontWeight = if (isPrimary || isFocused) FontWeight.Bold else FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CrescentEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    tint: Color = NoorColors.AntiqueGold
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        drawCircle(
            color = tint.copy(alpha = 0.28f),
            radius = r,
            style = Stroke(width = 1.6f)
        )
        drawCircle(
            color = tint,
            radius = r * 0.56f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = NoorColors.MidnightNavy,
            radius = r * 0.44f,
            center = Offset(cx + r * 0.22f, cy - r * 0.1f)
        )
        val starX = cx + r * 0.30f
        val starY = cy - r * 0.12f
        val starR = r * 0.16f
        val path = Path()
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45).toDouble())
            val rad = if (i % 2 == 0) starR else starR * 0.45f
            val px = starX + (rad * cos(angle)).toFloat()
            val py = starY + (rad * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path, color = NoorColors.SoftGold)
    }
}

@Composable
fun IslamicGeometricBackground(
    backdropId: String = "mosque_night",
    modifier: Modifier = Modifier
) {
    val resId = when (backdropId) {
        "islamic_arch" -> R.drawable.bg_islamic_arch
        "brand_crest" -> R.drawable.bg_brand_crest
        else -> R.drawable.bg_mosque_night
    }
    Box(modifier = modifier.fillMaxSize().background(NoorColors.MidnightNavy)) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.24f
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NoorColors.MidnightNavy.copy(alpha = 0.78f),
                            NoorColors.MidnightNavy.copy(alpha = 0.90f),
                            NoorColors.MidnightNavy.copy(alpha = 0.97f)
                        )
                    )
                )
        )
        // Subtle architectural gold geometric frame lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = 22f
            drawRect(
                color = NoorColors.AntiqueGold.copy(alpha = 0.10f),
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                style = Stroke(width = 1.2f)
            )
        }
    }
}

@Composable
fun TvTopBar(
    language: AppLanguage,
    digitalClock: String,
    gregorianDate: String,
    hijriDate: String,
    cityName: String,
    isOnline: Boolean,
    onOpenSettings: () -> Unit,
    settingsFocusRequester: FocusRequester? = null,
    onBack: (() -> Unit)? = null,
    backFocusRequester: FocusRequester? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (onBack != null) {
                TvFocusableButton(
                    text = if (language == AppLanguage.ARABIC) "رجوع" else "Back",
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    compact = true,
                    onClick = onBack,
                    focusRequester = backFocusRequester
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            CrescentEmblem(size = 34.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = if (language == AppLanguage.ARABIC) "نور ورحمة TV" else "NOOR WA RAHMA TV",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = NoorColors.SoftGold,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = "$cityName · $hijriDate · $gregorianDate",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                    contentDescription = null,
                    tint = if (isOnline) NoorColors.EmeraldVerified else NoorColors.MutedText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isOnline) {
                        if (language == AppLanguage.ARABIC) "متصل" else "Online"
                    } else {
                        if (language == AppLanguage.ARABIC) "دون اتصال" else "Offline"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp)
                )
            }

            Text(
                text = digitalClock,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 22.sp,
                    color = NoorColors.Ivory,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )

            TvFocusableButton(
                text = if (language == AppLanguage.ARABIC) "الإعدادات" else "Settings",
                icon = Icons.Default.Settings,
                compact = true,
                onClick = onOpenSettings,
                focusRequester = settingsFocusRequester
            )
        }
    }
}

@Composable
fun PersistentAudioBar(
    language: AppLanguage,
    playback: QuranPlaybackState,
    onTogglePlay: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    if (!playback.isPlaying && !playback.isBuffering && playback.positionMs == 0L) return

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = TvSpacing.ButtonRadius,
        color = NoorColors.ElevatedNavy.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, NoorColors.HairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = NoorColors.AntiqueGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                val surahTitle = if (language == AppLanguage.ARABIC) playback.surahNameAr else playback.surahNameEn
                val reciterTitle = if (language == AppLanguage.ARABIC) playback.reciterNameAr else playback.reciterNameEn
                Text(
                    text = "$surahTitle · $reciterTitle",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TvFocusableButton(
                    text = if (playback.isPlaying) {
                        if (language == AppLanguage.ARABIC) "إيقاف مؤقت" else "Pause"
                    } else {
                        if (language == AppLanguage.ARABIC) "متابعة" else "Resume"
                    },
                    icon = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    compact = true,
                    onClick = onTogglePlay
                )
                TvFocusableButton(
                    text = if (language == AppLanguage.ARABIC) "فتح المشغل" else "Open Player",
                    compact = true,
                    isPrimary = true,
                    onClick = onOpenPlayer
                )
            }
        }
    }
}

@Composable
fun AdhanFullScreenOverlay(
    language: AppLanguage,
    prayerType: PrayerType,
    digitalClock: String,
    cityName: String,
    onStopAdhan: () -> Unit
) {
    BackHandler(enabled = true, onBack = onStopAdhan)

    val stopFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { stopFocusRequester.requestFocus() }
    }

    Box(modifier = Modifier.fillMaxSize().background(NoorColors.MidnightNavy)) {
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
                    Brush.radialGradient(
                        colors = listOf(
                            NoorColors.MidnightNavy.copy(alpha = 0.50f),
                            NoorColors.MidnightNavy.copy(alpha = 0.90f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 64.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CrescentEmblem(size = 84.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = digitalClock,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 62.sp,
                    color = NoorColors.Ivory
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            val heading = if (language == AppLanguage.ARABIC) {
                "حان الآن موعد صلاة ${prayerType.nameAr}"
            } else {
                "It is now time for ${prayerType.nameEn} prayer"
            }
            Text(
                text = heading,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 38.sp,
                    color = NoorColors.SoftGold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = cityName,
                style = MaterialTheme.typography.headlineMedium.copy(color = NoorColors.MutedText)
            )
            Spacer(modifier = Modifier.height(32.dp))
            TvFocusableButton(
                text = if (language == AppLanguage.ARABIC) "إيقاف الأذان والإغلاق" else "Stop Adhan & Dismiss",
                icon = Icons.Default.Stop,
                isPrimary = true,
                focusRequester = stopFocusRequester,
                onClick = onStopAdhan
            )
        }
    }
}
