/*
 * NomaTune (2026)
 * © Shahdullah — github.com/shahdullah
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Based on ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.shahdullah.nomatune.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Filter9Plus
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import com.shahdullah.nomatune.ui.component.BackAwareModalBottomSheet
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.graphicsLayer
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.withContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.datastore.preferences.core.edit
import android.graphics.BitmapFactory
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.shahdullah.nomatune.LocalPlayerConnection
import com.shahdullah.nomatune.R
import com.shahdullah.nomatune.constants.DisableAnimationsKey
import com.shahdullah.nomatune.constants.LastLevelKey
import com.shahdullah.nomatune.constants.UserAvatarKey
import com.shahdullah.nomatune.constants.UserNameKey
import com.shahdullah.nomatune.constants.UserXpKey
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import com.shahdullah.nomatune.ui.theme.PlayerColorExtractor
import com.shahdullah.nomatune.utils.dataStore
import com.shahdullah.nomatune.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.min

@Composable
internal fun PilotCard(
    level: Int,
    tier: String,
    totalXp: Int,
    playlistCount: Int,
    albumCount: Int,
    artistCount: Int,
    badgesUnlocked: Int,
    totalPlays: Int,
    playsThisMonth: Int,
    topSong: String,
    topArtist: String,
    listeningTimeMs: Long,
    name: String,
    onEditName: () -> Unit,
    accent: List<Color>,
    avatarBitmap: ImageBitmap?,
    onPickAvatar: () -> Unit,
) {
    var flipped by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragYaw by remember { mutableFloatStateOf(0f) }
    var dragPitch by remember { mutableFloatStateOf(0f) }

    val (deviceYaw, devicePitch) = rememberDeviceTilt()

    val dragRotY =
        animateFloatAsState(
            targetValue = if (dragging) dragYaw else 0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            label = "dragYaw",
        )
    val dragRotX =
        animateFloatAsState(
            targetValue = if (dragging) dragPitch else 0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            label = "dragPitch",
        )
    val flipAngle by
        animateFloatAsState(
            targetValue = if (flipped) 180f else 0f,
            animationSpec = tween(durationMillis = 650, easing = EaseInOut),
            label = "flip",
        )

    // Idle sway keeps a whisper of motion even on a flat desk.
    val sway = rememberInfiniteTransition(label = "sway")
    val idleYaw by
        sway.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec =
                infiniteRepeatable(tween(5000, easing = EaseInOutSine), RepeatMode.Reverse),
            label = "idleYaw",
        )
    val idlePitch by
        sway.animateFloat(
            initialValue = -2.2f,
            targetValue = 2.2f,
            animationSpec =
                infiniteRepeatable(tween(6800, easing = EaseInOutSine), RepeatMode.Reverse),
            label = "idlePitch",
        )

    val yaw = idleYaw + dragRotY.value + deviceYaw
    val pitch = idlePitch + dragRotX.value + devicePitch
    val showingBack = flipAngle > 90f

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { dragging = true },
                            onDrag = { change, amount ->
                                change.consume()
                                dragYaw = (dragYaw + amount.x * 0.35f).coerceIn(-MaxYawDegrees, MaxYawDegrees)
                                dragPitch = (dragPitch - amount.y * 0.30f).coerceIn(-MaxPitchDegrees, MaxPitchDegrees)
                            },
                            onDragEnd = { dragging = false },
                            onDragCancel = { dragging = false },
                        )
                    }
                    .graphicsLayer {
                        rotationY = yaw + flipAngle
                        rotationX = pitch
                        cameraDistance = 10f * density
                    }
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = Color(0xFFB9A7E8),
                        spotColor = Color(0xFF8E7BD6),
                    )
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color.Black)
                    .pointerInput(Unit) {
                        detectTapGestures { flipped = !flipped }
                    },
        ) {
            if (!showingBack) {
                PilotCardFront(
                    level = level,
                    tier = tier,
                    totalXp = totalXp,
                    playlistCount = playlistCount,
                    albumCount = albumCount,
                    artistCount = artistCount,
                    yaw = yaw,
                    pitch = pitch,
                    name = name,
                    onEditName = onEditName,
                    accent = accent,
                    avatarBitmap = avatarBitmap,
                    onPickAvatar = onPickAvatar,
                )
            } else {
                // Mirror back so its content reads correctly at 180°.
                Box(modifier = Modifier.graphicsLayer { scaleX = -1f }) {
                    PilotCardBack(
                        level = level,
                        tier = tier,
                        totalXp = totalXp,
                        badgesUnlocked = badgesUnlocked,
                        yaw = yaw,
                        pitch = pitch,
                        totalPlays = totalPlays,
                        playsThisMonth = playsThisMonth,
                        topSong = topSong,
                        topArtist = topArtist,
                        listeningTimeMs = listeningTimeMs,
                        accent = accent,
                    )
                }
            }
        }
    }
}
@Composable
internal fun PilotCardFront(
    level: Int,
    tier: String,
    totalXp: Int,
    playlistCount: Int,
    albumCount: Int,
    artistCount: Int,
    yaw: Float,
    pitch: Float,
    name: String,
    onEditName: () -> Unit,
    accent: List<Color>,
    avatarBitmap: ImageBitmap?,
    onPickAvatar: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()
    Box(modifier = Modifier.fillMaxWidth()) {
        // Mochy's ID-card face: dark grey surface (never pure black) with the
        // wavy-edged brand strip down the right edge.
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        drawRect(Color(0xFF171717))
                        val stripW = size.width * 0.26f
                        val baseX = size.width - stripW
                        val waves = 6
                        val waveH = size.height / waves
                        val amp = waveH * 0.18f
                        val strip = Path()
                        var edgeX = baseX + amp
                        strip.moveTo(size.width, 0f)
                        strip.lineTo(edgeX, 0f)
                        for (i in 0 until waves) {
                            val y1 = (i + 1) * waveH
                            val x1 = if (i % 2 == 0) baseX - amp else baseX + amp
                            strip.cubicTo(edgeX, y1 - waveH / 2f, x1, y1 - waveH / 2f, x1, y1)
                            edgeX = x1
                        }
                        strip.lineTo(size.width, size.height)
                        strip.close()
                        drawPath(strip, Color(0xFF222222))
                        // Brand column turned on its side, exactly like Mochy's.
                        var label = "NOMATUNE   "
                        val labelStyle =
                            TextStyle(
                                color = Color(0xFFDCDCDC),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 3.sp,
                            )
                        while (textMeasurer.measure(label, labelStyle).size.width < size.height) {
                            label += "NOMATUNE   "
                        }
                        val layout = textMeasurer.measure(label, labelStyle)
                        val cx = size.width - stripW / 2f
                        val cy = size.height / 2f
                        rotate(degrees = -90f, pivot = Offset(cx, cy)) {
                            drawText(
                                layout,
                                topLeft =
                                    Offset(
                                        cx - layout.size.width / 2f,
                                        cy - layout.size.height / 2f,
                                    ),
                            )
                        }
                    },
        )

        Column(modifier = Modifier.padding(start = 20.dp, top = 20.dp, end = 64.dp, bottom = 20.dp)) {
            // Header: logo + NOMATUNE · TIER + LV pill
            // Adaptive launcher icons are XML — painterResource can't load them
            // (only vectors / PNG / JPG / WEBP), so rasterize once to a bitmap.
            val context = LocalContext.current
            val logo = remember(context) {
                runCatching {
                    context.getDrawable(R.mipmap.ic_launcher)?.let { d ->
                        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                        d.setBounds(0, 0, 96, 96)
                        d.draw(android.graphics.Canvas(bmp))
                        bmp.asImageBitmap()
                    }
                }.getOrNull()
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                logo?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp)),
                    )
                }
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = stringResource(R.string.user_card_header, tier),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = stringResource(R.string.user_card_level, level),
                        color = Color.Black,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Avatar with squiggle ring + name block
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Mochy's card photo: 84 of their 332-unit card — medium, not
                // a tiny dot. Same proportion, photo fills the whole circle.
                Box(
                    modifier =
                        Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A1A1E))
                            .clickable(onClick = onPickAvatar),
                    contentAlignment = Alignment.Center,
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap,
                            contentDescription = stringResource(R.string.user_card_name),
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.nt_user_avatar),
                            contentDescription = stringResource(R.string.user_card_name),
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.clickable(onClick = onEditName)) {
                    Text(
                        text = name,
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.user_card_tier_xp, tier, totalXp),
                        color = Color.White,
                        fontSize = 15.sp,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Since (the old 1·0·0 counters are gone — nothing but white here)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.user_card_since),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}
@Composable
internal fun PilotCardBack(
    level: Int,
    tier: String,
    totalXp: Int,
    badgesUnlocked: Int,
    yaw: Float,
    pitch: Float,
    totalPlays: Int,
    playsThisMonth: Int,
    topSong: String,
    topArtist: String,
    listeningTimeMs: Long,
    accent: List<Color>,
) {
    val scheme = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        // Mochy's dark grey back — flat, never pure black.
                        drawRect(Color(0xFF171717))
                    },
        )

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Monthly recap — flipped side of the card.
            Text(
                text = stringResource(R.string.user_card_recap),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = playsThisMonth.toString(),
                color = accent.firstOrNull() ?: Color(0xFF9EC1FF),
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.user_card_this_month),
                color = Color(0xFF9A9AA5),
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.user_card_songs_played, totalPlays),
                color = Color.White,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.user_card_level, level),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent.firstOrNull()?.darkened(0.6f) ?: Color(0xFF26262B))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.user_card_tier_xp, tier, totalXp),
                    color = Color.White,
                    fontSize = 14.sp,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            ThinProgress(
                progress = (totalXp % 100) / 100f,
                modifier = Modifier.fillMaxWidth(),
                fill = accent.firstOrNull() ?: Color(0xFF9EC1FF),
                track = Color.White.copy(alpha = 0.15f),
            )
            Text(
                text =
                    stringResource(
                        R.string.user_card_songs_to_next,
                        (level * 100 - totalXp) / 10,
                        level + 1,
                    ),
                color = Color(0xFF9A9AA5),
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            // Section D: what the pilot has been into — top song, top artist
            // and total time in the ears.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BackStat(
                    label = stringResource(R.string.user_card_top_song),
                    value = topSong,
                    modifier = Modifier.weight(1f),
                )
                BackStat(
                    label = stringResource(R.string.user_card_top_artist),
                    value = topArtist,
                    modifier = Modifier.weight(1f),
                )
                BackStat(
                    label = stringResource(R.string.user_card_listened),
                    value =
                        if (listeningTimeMs >= 3_600_000L) {
                            stringResource(
                                R.string.user_card_time_hm,
                                listeningTimeMs / 3_600_000L,
                                (listeningTimeMs % 3_600_000L) / 60_000L,
                            )
                        } else {
                            stringResource(R.string.user_card_time_m, listeningTimeMs / 60_000L)
                        },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            // Section D: this month's challenge — one hundred plays a month.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.user_card_challenge),
                    color = Color(0xFF9A9AA5),
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        stringResource(
                            R.string.user_card_challenge_value,
                            playsThisMonth.coerceAtMost(100),
                        ),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { playsThisMonth.coerceAtMost(100) / 100f },
                modifier =
                    Modifier.fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                color = accent.lastOrNull() ?: Color(0xFF4FC3F7),
                trackColor = Color(0xFF2A2A33),
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

/** One tiny labelled stat on the back of the card. */
@Composable
private fun BackStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            color = Color(0xFF9A9AA5),
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/* ── Pastel stat tile ────────────────────────────────────────────────── */
/** Slightly darken a color (used for the LV pill over song accents). */
private fun Color.darkened(factor: Float): Color =
    Color(red = red * factor, green = green * factor, blue = blue * factor, alpha = alpha)
