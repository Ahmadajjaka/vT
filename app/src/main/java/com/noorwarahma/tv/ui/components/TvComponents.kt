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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.noorwarahma.tv.R
import com.noorwarahma.tv.domain.model.AppLanguage
import com.noorwarahma.tv.domain.model.PrayerType
import com.noorwarahma.tv.media.QuranPlaybackState
import com.noorwarahma.tv.ui.theme.KfgqpcUthmaniFontFamily
import com.noorwarahma.tv.ui.theme.NoorColors
import com.noorwarahma.tv.ui.theme.TvSpacing
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

data class SidebarNavItem(
    val route: String,
    val labelAr: String,
    val labelEn: String,
    val icon: ImageVector
)

val primarySidebarItems = listOf(
    SidebarNavItem("home", "الرئيسية", "Home", Icons.Default.Home),
    SidebarNavItem("prayer_times", "مواقيت الصلاة", "Prayer Times", Icons.Default.AccessTime),
    SidebarNavItem("quran_hub", "القرآن الكريم", "Holy Quran", Icons.AutoMirrored.Filled.MenuBook),
    SidebarNavItem("qibla", "القبلة", "Qibla", Icons.Default.Explore),
    SidebarNavItem("adhkar", "الأذكار", "Adhkar", Icons.Default.AutoAwesome),
    SidebarNavItem("settings", "الإعدادات", "Settings", Icons.Default.Settings)
)

/**
 * Persistent Right-hand TV Navigation Shell (RTL right, LTR left) matching the 6-screen reference.
 */
@Composable
fun TvSidebarScaffold(
    language: AppLanguage,
    currentRoute: String,
    onNavigateSidebar: (String) -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val isMushafFullscreenRoute = currentRoute.startsWith("quran_reader")
    val normalizedRoute = when {
        currentRoute.startsWith("quran_reader") || currentRoute == "quran_player" -> "quran_hub"
        currentRoute in listOf("duas", "tasbih", "library", "assistant") -> "settings"
        else -> currentRoute
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Persistent Navigation Sidebar (hidden automatically during fullscreen Mushaf reading)
        if (!isMushafFullscreenRoute) {
            Surface(
                modifier = Modifier
                    .width(TvSpacing.SidebarWidth)
                    .fillMaxHeight(),
                color = NoorColors.SidebarSurface,
                border = BorderStroke(0.5.dp, NoorColors.SubtleHairline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Brand Crest matching top-right logo lockup in reference screens
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp, bottom = 26.dp)
                    ) {
                        Text(
                            text = if (isAr) "نور ورحمة" else "NOOR TV",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = NoorColors.SoftGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            maxLines = 1
                        )
                        CrescentEmblem(size = 24.dp, tint = NoorColors.AntiqueGold)
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        primarySidebarItems.forEach { item ->
                            val active = normalizedRoute == item.route
                            SidebarNavRow(
                                item = item,
                                isAr = isAr,
                                isActive = active,
                                onClick = { onNavigateSidebar(item.route) }
                            )
                        }
                    }
                }
            }
        }

        // Screen Content Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            content()
        }
    }
}

@Composable
private fun SidebarNavRow(
    item: SidebarNavItem,
    isAr: Boolean,
    isActive: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor = when {
        isActive -> NoorColors.ActiveOliveFill
        isFocused -> NoorColors.ElevatedEmerald
        else -> Color.Transparent
    }
    val borderColor = when {
        isFocused -> NoorColors.AntiqueGold
        isActive -> NoorColors.MutedGold.copy(alpha = 0.55f)
        else -> Color.Transparent
    }
    val textColor = when {
        isActive || isFocused -> NoorColors.Ivory
        else -> NoorColors.MutedText
    }
    val iconColor = when {
        isActive || isFocused -> NoorColors.SoftGold
        else -> NoorColors.MutedText
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = if (borderColor != Color.Transparent) BorderStroke(1.2.dp, borderColor) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (isAr) item.labelAr else item.labelEn,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    color = textColor,
                    fontWeight = if (isActive || isFocused) FontWeight.SemiBold else FontWeight.Normal
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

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
    containerColor: Color = NoorColors.CardEmerald,
    focusedContainerColor: Color = NoorColors.ElevatedEmerald,
    isSelected: Boolean = false,
    padding: PaddingValues = PaddingValues(14.dp),
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.02f else 1.0f,
        animationSpec = tween(durationMillis = 140),
        label = "tv_card_scale"
    )
    val borderColor = when {
        isFocused -> NoorColors.AntiqueGold
        isSelected -> NoorColors.AntiqueGold.copy(alpha = 0.78f)
        else -> NoorColors.SubtleHairline
    }
    val borderWidth = if (isFocused || isSelected) 1.6.dp else 1.dp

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
        tonalElevation = if (isFocused) 4.dp else 0.dp,
        shadowElevation = if (isFocused) 8.dp else 0.dp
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
        targetValue = if (isFocused) 1.03f else 1f,
        animationSpec = tween(durationMillis = 130),
        label = "tv_btn_scale"
    )

    val bgColor = when {
        isFocused && isPrimary -> NoorColors.SoftGold
        isPrimary -> NoorColors.AntiqueGold
        isFocused -> NoorColors.ElevatedEmerald
        isSelected -> NoorColors.ActiveOliveFill
        else -> NoorColors.CardEmerald
    }
    val textColor = if (isPrimary) NoorColors.EmeraldCanvas else NoorColors.Ivory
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
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        shadowElevation = if (isFocused) 6.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 16.dp,
                vertical = if (compact) 7.dp else 9.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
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
fun TvCircularIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    isHighlighted: Boolean = false,
    focusRequester: FocusRequester? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.07f else 1f,
        animationSpec = tween(durationMillis = 130),
        label = "tv_circle_btn"
    )
    Surface(
        modifier = modifier
            .size(size)
            .scale(scale)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        shape = CircleShape,
        color = when {
            isFocused -> NoorColors.ElevatedEmerald
            isHighlighted -> NoorColors.ActiveOliveFill
            else -> NoorColors.CardEmerald
        },
        border = BorderStroke(
            width = if (isFocused || isHighlighted) 1.8.dp else 1.dp,
            color = if (isFocused || isHighlighted) NoorColors.AntiqueGold else NoorColors.SubtleHairline
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isFocused || isHighlighted) NoorColors.SoftGold else NoorColors.Ivory,
                modifier = Modifier.size(size * 0.46f)
            )
        }
    }
}

/**
 * Ornate 8-point Islamic geometric rosette holding the Surah number (matches Panel 3 Surah list).
 */
@Composable
fun OrnamentalSurahMedallion(
    number: Int,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    tint: Color = NoorColors.AntiqueGold
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension * 0.44f
            // Two overlapping rotated squares forming an 8-point Islamic Rub' el Hizb star
            drawRect(
                color = tint.copy(alpha = 0.72f),
                topLeft = Offset(c.x - r * 0.70f, c.y - r * 0.70f),
                size = Size(r * 1.40f, r * 1.40f),
                style = Stroke(width = 1.6f)
            )
            val diamond = Path().apply {
                moveTo(c.x, c.y - r)
                lineTo(c.x + r, c.y)
                lineTo(c.x, c.y + r)
                lineTo(c.x - r, c.y)
                close()
            }
            drawPath(diamond, color = tint.copy(alpha = 0.72f), style = Stroke(width = 1.6f))
            drawCircle(color = tint.copy(alpha = 0.35f), radius = r * 0.62f, style = Stroke(width = 1.0f))
        }
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = NoorColors.SoftGold,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

/**
 * Subtle ornate Islamic double border + corner arabesque filigree around the Mushaf canvas (Panel 4).
 */
@Composable
fun OrnateMushafBorder(
    borderColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val outer = 10f
        val inner = 20f
        drawRoundRect(
            color = borderColor.copy(alpha = 0.75f),
            topLeft = Offset(outer, outer),
            size = Size(size.width - outer * 2f, size.height - outer * 2f),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 2.0f)
        )
        drawRoundRect(
            color = accentColor.copy(alpha = 0.55f),
            topLeft = Offset(inner, inner),
            size = Size(size.width - inner * 2f, size.height - inner * 2f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 1.2f)
        )
        // Four delicate corner floral medallions
        val cornerRadius = 15f
        val corners = listOf(
            Offset(inner + 14f, inner + 14f),
            Offset(size.width - inner - 14f, inner + 14f),
            Offset(inner + 14f, size.height - inner - 14f),
            Offset(size.width - inner - 14f, size.height - inner - 14f)
        )
        corners.forEach { pt ->
            drawCircle(
                color = borderColor.copy(alpha = 0.55f),
                radius = cornerRadius,
                center = pt,
                style = Stroke(width = 1.4f)
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.45f),
                radius = cornerRadius * 0.48f,
                center = pt,
                style = Stroke(width = 1.1f)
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
            color = tint.copy(alpha = 0.35f),
            radius = r,
            style = Stroke(width = 1.5f)
        )
        drawCircle(
            color = tint,
            radius = r * 0.54f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = NoorColors.SidebarSurface,
            radius = r * 0.42f,
            center = Offset(cx + r * 0.22f, cy - r * 0.1f)
        )
        val starX = cx + r * 0.30f
        val starY = cy - r * 0.12f
        val starR = r * 0.15f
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
    Box(modifier = modifier.fillMaxSize().background(NoorColors.EmeraldCanvas)) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.08f
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NoorColors.DeepEmerald.copy(alpha = 0.78f),
                            NoorColors.EmeraldCanvas.copy(alpha = 0.96f)
                        )
                    )
                )
        )
        // Subtle diagonal geometric diamond lattice matching the Emerald texture in Panels 1-6
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 120f
            val lineColor = Color(0x0EE9D39D)
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(
                    color = lineColor,
                    start = Offset(x, 0f),
                    end = Offset(x + size.height, size.height),
                    strokeWidth = 1f
                )
                drawLine(
                    color = lineColor,
                    start = Offset(x + size.height, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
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
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                contentDescription = null,
                tint = if (isOnline) NoorColors.EmeraldVerified else NoorColors.MutedText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = digitalClock,
                style = MaterialTheme.typography.titleLarge.copy(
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
        color = NoorColors.CardEmerald.copy(alpha = 0.96f),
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
                val ayahLabel = if (playback.isPerAyahMode) {
                    if (language == AppLanguage.ARABIC) " · آية ${playback.activeAyahInSurah}" else " · Ayah ${playback.activeAyahInSurah}"
                } else ""
                Text(
                    text = "$surahTitle$ayahLabel · $reciterTitle",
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

    Box(modifier = Modifier.fillMaxSize().background(NoorColors.EmeraldCanvas)) {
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
                            NoorColors.EmeraldCanvas.copy(alpha = 0.55f),
                            NoorColors.EmeraldCanvas.copy(alpha = 0.92f)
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
                    fontSize = 36.sp,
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

/**
 * Fullscreen 16:9 TCL TV Splash Screen displaying the attached Noor artwork
 * while reciting Surah Al-Isra (17:9) offline in Sheikh Yasser Al-Dosari's voice.
 */
@Composable
fun NoorTvSplashOverlay(
    language: AppLanguage,
    volume: Float,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val isAr = language == AppLanguage.ARABIC
    val skipFocusRequester = remember { FocusRequester() }
    var dismissed by remember { mutableStateOf(false) }

    fun finishOnce() {
        if (!dismissed) {
            dismissed = true
            onFinished()
        }
    }

    BackHandler(enabled = true, onBack = { finishOnce() })

    val splashPlayer = remember {
        val rawUri = Uri.parse("android.resource://${context.packageName}/${R.raw.splash_ayah_dosari}")
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .build().apply {
                this.volume = volume.coerceIn(0f, 1f)
                setMediaItem(MediaItem.fromUri(rawUri))
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            finishOnce()
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        finishOnce()
                    }
                })
                prepare()
                play()
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                splashPlayer.stop()
                splashPlayer.release()
            }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { skipFocusRequester.requestFocus() }
        // Safety fallback so TV startup never gets stuck if hardware audio stalls
        delay(22_000L)
        finishOnce()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NoorColors.EmeraldCanvas)
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_tcl_noor),
            contentDescription = if (isAr) "شاشة ترحيب نور ورحمة TV" else "Noor Wa Rahma TV Splash",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Minimal translucent footer strip preserving the centerpiece Noor artwork cleanly
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 40.dp, vertical = 18.dp)
                .fillMaxWidth(0.84f),
            shape = RoundedCornerShape(14.dp),
            color = NoorColors.EmeraldCanvas.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, NoorColors.AntiqueGold.copy(alpha = 0.72f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "﴿ إِنَّ هَٰذَا ٱلۡقُرۡءَانَ يَهۡدِي لِلَّتِي هِيَ أَقۡوَمُ وَيُبَشِّرُ ٱلۡمُؤۡمِنِينَ ٱلَّذِينَ يَعۡمَلُونَ ٱلصَّٰلِحَٰتِ أَنَّ لَهُمۡ أَجۡرٗا كَبِيرٗا ﴾",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = KfgqpcUthmaniFontFamily,
                            color = NoorColors.Ivory,
                            fontSize = 16.sp
                        ),
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isAr) {
                            "سورة الإسراء (٩) · بصوت الشيخ ياسر الدوسري"
                        } else {
                            "Surah Al-Isra (17:9) · Recited by Sheikh Yasser Al-Dosari"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = NoorColors.SoftGold,
                            fontSize = 12.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                TvFocusableButton(
                    text = if (isAr) "تخطي (OK)" else "Skip (OK)",
                    compact = true,
                    isPrimary = true,
                    focusRequester = skipFocusRequester,
                    onClick = { finishOnce() }
                )
            }
        }
    }
}
