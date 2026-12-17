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

/** Tap-the-name dialog: keeps the pilot name local and editable. */
@Composable
private fun NameDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.user_card_change_name)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(24) },
                singleLine = true,
                label = { Text(stringResource(R.string.user_card_name)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(text.trim().ifEmpty { initial })
                    onDismiss()
                },
            ) { Text(stringResource(R.string.user_card_name_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.user_card_name_cancel)) }
        },
    )
}
/**
 * Mochy-style "Edit profile" bottom sheet: avatar (tap = change photo),
 * username field, privacy note, Done button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditProfileSheet(
    initial: String,
    avatarBitmap: ImageBitmap?,
    onPickAvatar: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    BackAwareModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = scheme.surface,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 4.dp, bottom = 28.dp),
        ) {
            // Header avatar — tap to pick a new photo.
            Box(
                modifier =
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceVariant)
                        .clickable(onClick = onPickAvatar),
                contentAlignment = Alignment.Center,
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(64.dp)
                                .clip(CircleShape),
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.nt_user_avatar),
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.user_card_edit_profile),
                color = scheme.onSurface,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.user_card_username),
                color = scheme.onSurfaceVariant,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(24) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.user_card_profile_picture),
                color = scheme.onSurfaceVariant,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier =
                    Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceVariant)
                        .clickable(onClick = onPickAvatar),
                contentAlignment = Alignment.Center,
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(96.dp)
                                .clip(CircleShape),
                    )
                } else {
                    Text(
                        text = "+",
                        color = scheme.onSurfaceVariant,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Light,
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.user_card_privacy),
                color = scheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    onSave(text.trim().ifEmpty { initial })
                    onDismiss()
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                shape = RoundedCornerShape(50),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary,
                    ),
            ) {
                Text(
                    text = stringResource(R.string.user_card_done),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
/**
 * Mochy-style photo adjust screen: the photo fills the screen behind a bright
 * circular guide, pan/zoom until the face sits in the circle, Done saves
 * exactly that crop as the profile picture.
 */
@Composable
internal fun CropProfilePhoto(
    uri: Uri,
    onNewImage: () -> Unit,
    onSaved: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var full by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var saving by remember(uri) { mutableStateOf(false) }
    LaunchedEffect(uri) {
        full =
            withContext(Dispatchers.IO) {
                runCatching {
                        context.contentResolver
                            .openInputStream(uri)
                            ?.use { BitmapFactory.decodeStream(it) }
                    }
                    .getOrNull()
            }
    }
    // Mochy's cropper: the photo stays fixed, the CIRCLE grows, shrinks and
    // moves. Same clamps, same start size as their PhotoCropperOverlay.
    val insetPx = with(LocalDensity.current) { 20.dp.toPx() }
    var contW by remember(uri) { mutableStateOf(0f) }
    var contH by remember(uri) { mutableStateOf(0f) }
    var cropCenter by remember(uri) { mutableStateOf(Offset.Zero) }
    var cropRadius by remember(uri) { mutableStateOf(0f) }
    // Half-diagonal of the photo as displayed — the circle must be able to
    // grow at least this big so the WHOLE picture (full face) can be kept.
    var photoNeed by remember(uri) { mutableStateOf(0f) }
    LaunchedEffect(contW, contH, full) {
        val img = full
        if (contW > 0f && cropRadius == 0f) {
            cropCenter = Offset(contW / 2f, contH / 2f)
            cropRadius = (minOf(contW, contH) / 2f - insetPx).coerceAtLeast(100f) * 0.92f
        }
        if (img != null && contW > 0f && img.width > 0) {
            val availW = contW - insetPx * 2f
            val availH = contH - insetPx * 2f
            val k = minOf(availW / img.width, availH / img.height)
            val pw = img.width * k
            val ph = img.height * k
            photoNeed =
                Math.sqrt((pw * pw + ph * ph).toDouble()).toFloat() / 2f
        }
    }

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties =
            DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .onSizeChanged {
                        contW = it.width.toFloat()
                        contH = it.height.toFloat()
                    }
                    .pointerInput(full) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (contW < 1f) return@detectTransformGestures
                            // At least Mochy's container cap, but never smaller
                            // than the photo's own half-diagonal — pinch all the
                            // way out and the full picture fits inside the circle.
                            val maxRadius =
                                maxOf(
                                    minOf(contW / 2f - insetPx, contH / 2f - insetPx)
                                        .coerceAtLeast(100f),
                                    photoNeed,
                                )
                            val newRadius = (cropRadius * zoom).coerceIn(100f, maxRadius)
                            val newCenter = cropCenter + pan
                            fun clamp(value: Float, extent: Float): Float {
                                val lo = insetPx + newRadius
                                val hi = extent - insetPx - newRadius
                                return if (lo >= hi) extent / 2f else value.coerceIn(lo, hi)
                            }
                            cropCenter =
                                Offset(clamp(newCenter.x, contW), clamp(newCenter.y, contH))
                            cropRadius = newRadius
                        }
                    },
        ) {
            val image = full
            if (image == null) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White,
                )
            } else {
                // The photo never moves — Mochy fits it once, inset and rounded.
                Image(
                    bitmap = image.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                            .clip(RoundedCornerShape(28.dp)),
                )
                // Mochy's scrim: 70% black outside the circle, white ring on top.
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    if (cropRadius > 1f) {
                        drawPath(
                            path =
                                Path().apply {
                                    addRect(Rect(0f, 0f, size.width, size.height))
                                    addOval(Rect(cropCenter, cropRadius))
                                    fillType = PathFillType.EvenOdd
                                },
                            color = Color.Black.copy(alpha = 0.7f),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = cropRadius,
                            center = cropCenter,
                            style =
                                androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.user_card_adjust_photo),
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(top = 56.dp),
                )
                Row(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onNewImage,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.user_card_select_new), fontSize = 14.sp)
                    }
                    Button(
                        onClick = {
                            if (contW < 1f || cropRadius < 1f || saving) return@Button
                            saving = true
                            scope.launch(Dispatchers.IO) {
                                val result =
                                    runCatching {
                                        // Mochy's exact save math: circle →
                                        // normalized bitmap coords → square.
                                        val availW = contW - insetPx * 2f
                                        val availH = contH - insetPx * 2f
                                        val k =
                                            minOf(availW / image.width, availH / image.height)
                                        val scaledW = image.width * k
                                        val scaledH = image.height * k
                                        val offsetX = insetPx + (availW - scaledW) / 2f
                                        val offsetY = insetPx + (availH - scaledH) / 2f
                                        val ncx = (cropCenter.x - offsetX) / k
                                        val ncy = (cropCenter.y - offsetY) / k
                                        val nr = cropRadius / k
                                        val left =
                                            (ncx - nr).toInt()
                                                .coerceIn(0, (image.width - 1).coerceAtLeast(0))
                                        val top =
                                            (ncy - nr).toInt()
                                                .coerceIn(0, (image.height - 1).coerceAtLeast(0))
                                        val side =
                                            minOf(
                                                (nr * 2).toInt(),
                                                image.width - left,
                                                image.height - top,
                                            ).coerceAtLeast(1)
                                        val crop =
                                            Bitmap.createBitmap(image, left, top, side, side)
                                        val file = File(context.filesDir, "user_avatar.img")
                                        FileOutputStream(file).use { out ->
                                            crop.compress(Bitmap.CompressFormat.JPEG, 90, out)
                                        }
                                        context.dataStore.edit {
                                            it[UserAvatarKey] = file.absolutePath
                                        }
                                    }
                                withContext(Dispatchers.Main) {
                                    if (result.isSuccess) {
                                        onSaved()
                                        onDismiss()
                                    } else {
                                        saving = false
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black,
                            ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.user_card_done),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}
