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

/* ── Orion-style palette ─────────────────────────────────────────────── */
private val InkDark = Color(0xFF211E33)
private val InkMuted = Color(0xFF5C5872)
private val TealAccent = Color(0xFF1F9C8E)
private val PillDark = Color(0xFF232038)
private val CardBase = Color(0xFFFBF9FF)

private val TilePink = Color(0xFFF9DCE7)
private val TilePinkInk = Color(0xFFB02A57)
private val TileGreen = Color(0xFFD9F3E4)
private val TileGreenInk = Color(0xFF1E8E5A)
private val TileYellow = Color(0xFFFBF1CB)
private val TileYellowInk = Color(0xFFA67C00)
private val TilePurple = Color(0xFFE9DFFB)
private val TilePurpleInk = Color(0xFF6B4BC9)

private val FoilColors =
    listOf(
        Color(0xFFFFD9EE),
        Color(0xFFE6DAFF),
        Color(0xFFD7F6EA),
        Color(0xFFFFF4CD),
        Color(0xFFD9EDFF),
    )

private const val MaxYawDegrees = 16f
private const val MaxPitchDegrees = 13f

/** One listening badge: display, unlock state, and progress toward it. */
private data class BadgeItem(
    val title: String,
    val desc: String,
    val unlocked: Boolean,
    val current: Int,
    val goal: Int,
    val icon: ImageVector,
)

/** N-lobed scalloped "flower" shape used for badges, like Orion's. */
private class ScallopShape(
    private val lobes: Int = 12,
    private val depth: Float = 0.055f,
) : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val base = min(size.width, size.height) / 2f
        val steps = 360
        for (i in 0..steps) {
            val angle = (Math.PI * 2 * i) / steps
            val radius = base * (1f + depth * (cos(lobes * angle).toFloat()))
            val x = (cx + radius * cos(angle)).toFloat()
            val y = (cy + radius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** Gentle device-tilt (accelerometer) so the card follows the phone. The sensor
 *  is registered only while the card's screen is resumed (lifecycle-aware) and
 *  stays off entirely when the app's animation setting disables motion (A5). */
@Composable
private fun rememberDeviceTilt(): Pair<Float, Float> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val disableAnimations by rememberPreference(DisableAnimationsKey, false)
    var yaw by remember { mutableFloatStateOf(0f) }
    var pitch by remember { mutableFloatStateOf(0f) }
    DisposableEffect(lifecycleOwner, disableAnimations) {
        if (disableAnimations) {
            yaw = 0f
            pitch = 0f
            return@DisposableEffect onDispose { }
        }
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener =
            object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val roll = event.values[0] / 9.81f   // tilt left/right
                    val incl = event.values[1] / 9.81f   // tilt forward/back
                    yaw = yaw * 0.85f + (roll * 9f).coerceIn(-8f, 8f) * 0.15f
                    pitch = pitch * 0.85f + (-incl * 7f).coerceIn(-7f, 7f) * 0.15f
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
        var registered = false
        fun register() {
            if (!registered && sensor != null) {
                manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                registered = true
            }
        }
        fun unregister() {
            if (registered) {
                manager.unregisterListener(listener)
                registered = false
            }
        }
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> register()
                    Lifecycle.Event.ON_PAUSE -> unregister()
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }
    return yaw to pitch
}

/**
 * Full Orion-style profile showcase: the holographic pilot card (tilts with
 * phone + finger, tap to flip to the badge side), hint caption, pastel 2×2
 * stat tiles and the wavy badge-collection panel.
 */
@Composable
fun NomaTuneProfileSection(
    playlistCount: Int,
    albumCount: Int,
    artistCount: Int,
    totalPlays: Int,
    qualifiedPlays: Int = totalPlays,
    playsThisMonth: Int,
    persistedUnlocks: Set<String> = emptySet(),
    onBadgeUnlock: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    // Stored XP (A3): the DataStore keeps the running total so future streak
    // and feature XP can be added on top. Seed once from the qualified count;
    // if the count hasn't loaded yet the first play's award seeds it instead.
    val storedXp by
        remember {
            context.dataStore.data.map { it[UserXpKey] }
        }.collectAsState(initial = null)
    LaunchedEffect(storedXp, qualifiedPlays) {
        if (storedXp == null && qualifiedPlays > 0) {
            context.dataStore.edit { it[UserXpKey] = qualifiedPlays.toLong() * 10L }
        }
    }
    // Every qualified play is worth 10 XP; 100 XP (10 plays) is a new level.
    val totalXp = (storedXp ?: qualifiedPlays * 10L).toInt()
    val level = 1 + totalXp / 100
    val tier =
        when {
            level >= 50 -> stringResource(R.string.tier_platinum)
            level >= 30 -> stringResource(R.string.tier_gold)
            level >= 10 -> stringResource(R.string.tier_silver)
            else -> stringResource(R.string.tier_bronze)
        }
    // Listening badges — unlock by playing songs and leveling up. Every unlock
    // is written to badge_unlock so it stays earned forever (A2).
    val computedUnlocked = mutableSetOf<String>()
    fun badge(
        id: String,
        title: String,
        desc: String,
        goal: Int,
        current: Int,
        icon: ImageVector,
    ): BadgeItem {
        val done = current >= goal
        if (done) computedUnlocked += id
        return BadgeItem(title, desc, done || id in persistedUnlocks, current, goal, icon)
    }
    val badgeGroups: List<Pair<String, List<BadgeItem>>> =
        listOf(
            stringResource(R.string.badge_group_first) to
                listOf(
                    badge("first_play", stringResource(R.string.badge_first_name), stringResource(R.string.badge_first_desc), 1, totalPlays, Icons.Filled.MusicNote),
                    badge("warm_up", stringResource(R.string.badge_warm_name), stringResource(R.string.badge_warm_desc), 5, totalPlays, Icons.Filled.Whatshot),
                    badge("ten_plays", stringResource(R.string.badge_ten_name), stringResource(R.string.badge_ten_desc), 10, totalPlays, Icons.Filled.Filter9Plus),
                ),
            stringResource(R.string.badge_group_marathon) to
                listOf(
                    badge("fifty_plays", stringResource(R.string.badge_fifty_name), stringResource(R.string.badge_fifty_desc), 50, totalPlays, Icons.Filled.Speed),
                    badge("hundred_plays", stringResource(R.string.badge_hundred_name), stringResource(R.string.badge_hundred_desc), 100, totalPlays, Icons.Filled.MilitaryTech),
                    badge("plays_250", stringResource(R.string.badge_big_name), stringResource(R.string.badge_big_desc), 250, totalPlays, Icons.Filled.FitnessCenter),
                    badge("plays_500", stringResource(R.string.badge_unstoppable_name), stringResource(R.string.badge_unstoppable_desc), 500, totalPlays, Icons.Filled.RocketLaunch),
                    badge("plays_1000", stringResource(R.string.badge_legend_name), stringResource(R.string.badge_legend_desc), 1000, totalPlays, Icons.Filled.EmojiEvents),
                ),
            stringResource(R.string.badge_group_levels) to
                listOf(
                    badge("level_10", stringResource(R.string.badge_silver_name), stringResource(R.string.badge_silver_desc), 10, level, Icons.Filled.Hearing),
                    badge("level_30", stringResource(R.string.badge_gold_name), stringResource(R.string.badge_gold_desc), 30, level, Icons.Filled.Star),
                    badge("level_50", stringResource(R.string.badge_platinum_name), stringResource(R.string.badge_platinum_desc), 50, level, Icons.Filled.Diamond),
                ),
            stringResource(R.string.badge_group_month) to
                listOf(
                    badge("month_30", stringResource(R.string.badge_month_name), stringResource(R.string.badge_month_desc), 30, playsThisMonth, Icons.Filled.CalendarMonth),
                ),
        )
    val badgeDefs = badgeGroups.flatMap { it.second }
    val badgesUnlocked = badgeDefs.count { it.unlocked }
    // Persist every freshly earned unlock — once in badge_unlock, forever.
    LaunchedEffect(computedUnlocked.size, persistedUnlocks) {
        for (id in computedUnlocked) {
            if (id !in persistedUnlocks) onBadgeUnlock(id)
        }
    }
    var showBadges by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val defaultName = stringResource(R.string.user_card_name)
    val userName by
        remember(defaultName) {
            context.dataStore.data.map { it[UserNameKey] ?: defaultName }
        }.collectAsState(initial = defaultName)
    var editingName by remember { mutableStateOf(false) }

    // Level-up celebration: fires only when the level actually grows.
    var showLevelUp by remember { mutableStateOf(false) }
    LaunchedEffect(level) {
        val stored = context.dataStore.data.first()[LastLevelKey] ?: level
        if (level > stored) {
            context.dataStore.edit { it[LastLevelKey] = level }
            showLevelUp = true
            delay(2_800)
            showLevelUp = false
        } else if (stored != level) {
            context.dataStore.edit { it[LastLevelKey] = level }
        }
    }

    // Song accent colors — the card tints with the playing song the same way
    // the player's buttons do (PlayerColorExtractor + Palette).
    val playerConnection = LocalPlayerConnection.current
    val mediaMetadata =
        if (playerConnection != null) {
            playerConnection.mediaMetadata.collectAsStateWithLifecycle().value
        } else {
            null
        }
    var songAccent by remember { mutableStateOf<List<Color>>(emptyList()) }
    val accentCache = remember { mutableMapOf<String, List<Color>>() }
    val fallbackColor = MaterialTheme.colorScheme.surface.toArgb()
    LaunchedEffect(mediaMetadata?.id, mediaMetadata?.thumbnailUrl) {
        val metadata = mediaMetadata
        val thumbUrl = metadata?.thumbnailUrl
        if (metadata == null || thumbUrl.isNullOrBlank()) {
            songAccent = emptyList()
            return@LaunchedEffect
        }
        accentCache[metadata.id]?.let {
            songAccent = it
            return@LaunchedEffect
        }
        val request =
            ImageRequest.Builder(context)
                .data(thumbUrl)
                .size(PlayerColorExtractor.Config.IMAGE_SIZE, PlayerColorExtractor.Config.IMAGE_SIZE)
                .allowHardware(false)
                .build()
        val extracted =
            runCatching {
                val result = withContext(Dispatchers.IO) { context.imageLoader.execute(request) }
                val bitmap = result.image?.toBitmap() ?: return@runCatching emptyList()
                val palette =
                    withContext(Dispatchers.Default) {
                        Palette.from(bitmap)
                            .maximumColorCount(PlayerColorExtractor.Config.MAX_COLOR_COUNT)
                            .resizeBitmapArea(PlayerColorExtractor.Config.BITMAP_AREA)
                            .generate()
                    }
                PlayerColorExtractor.extractGradientColors(
                    palette = palette,
                    fallbackColor = fallbackColor,
                )
            }.getOrDefault(emptyList())
        if (extracted.isNotEmpty()) {
            accentCache[metadata.id] = extracted
            songAccent = extracted
        }
    }

    // Profile picture (Mochy-style): tap the avatar to pick a photo; stored on disk.
    val avatarPath by
        remember {
            context.dataStore.data.map { it[UserAvatarKey] ?: "" }
        }.collectAsState(initial = "")
    // The path never changes (same file is overwritten), so re-decode whenever a
    // fresh save reports in — otherwise the old photo sticks until app restart.
    var avatarTick by remember { mutableStateOf(0) }
    val avatarBitmap =
        remember(avatarPath, avatarTick) {
            if (avatarPath.isNotEmpty()) {
                runCatching { BitmapFactory.decodeFile(avatarPath)?.asImageBitmap() }.getOrNull()
            } else {
                null
            }
        }
    // Picked photo waits here until the user positions it in the circle crop screen.
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    val avatarPicker =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) pendingCropUri = uri
        }

    val pageMeasurer = rememberTextMeasurer()
    val giantStyle =
        remember {
            TextStyle(
                color = Color(0xFF151515),
                fontSize = 96.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    // Mochy's giant column slides forever: one tile per ~30dp/s (their exact
    // base speed for the single profile row), looping seamlessly.
    val giantTilePx =
        remember(pageMeasurer) { pageMeasurer.measure("NOMATUNE ", giantStyle).size.width }
    val giantDurationMs =
        ((giantTilePx / (LocalDensity.current.density * 30f)) * 1000f)
            .toInt()
            .coerceAtLeast(500)
    val giantClock = rememberInfiniteTransition(label = "giant")
    val giantPhase by
        giantClock.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(animation = tween(giantDurationMs, easing = LinearEasing)),
            label = "giantPhase",
        )
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .drawWithCache {
                    var word = "NOMATUNE "
                    while (
                        pageMeasurer.measure(word, giantStyle).size.width <
                            size.height + giantTilePx
                    ) {
                        word += "NOMATUNE "
                    }
                    val giantLayout = pageMeasurer.measure(word, giantStyle)
                    val step = 17.dp.toPx().roundToInt().coerceAtLeast(4)
                    val tile = ImageBitmap(step, step)
                    androidx.compose.ui.graphics.Canvas(tile)
                        .drawCircle(
                            Offset(step / 2f, step / 2f),
                            1.3.dp.toPx(),
                            Paint().apply {
                                color = Color.White
                                isAntiAlias = true
                            },
                        )
                    val dotBrush =
                        ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
                    val dotFilter = ColorFilter.tint(Color(0xFF161616), BlendMode.SrcIn)
                    onDrawBehind {
                        drawRect(Color(0xFF0A0A0A))
                        val cx = size.width * 0.86f
                        val cy = size.height / 2f
                        // Mochy's slide: shift one tile width then loop, so the
                        // column drifts along its own axis forever.
                        val slide = -giantPhase * giantTilePx
                        rotate(degrees = -90f, pivot = Offset(cx, cy)) {
                            drawText(
                                giantLayout,
                                topLeft =
                                    Offset(
                                        cx - giantLayout.size.width / 2f + slide,
                                        cy - giantLayout.size.height / 2f,
                                    ),
                            )
                        }
                        drawRect(dotBrush, colorFilter = dotFilter)
                    }
                },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 36.dp, bottom = 14.dp),
        ) {
            val cardLayer = rememberGraphicsLayer()
            val shareScope = rememberCoroutineScope()
            val shareContext = LocalContext.current
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(
                        onClick = {
                            shareScope.launch {
                                runCatching {
                                    val image = cardLayer.toImageBitmap()
                                    val file =
                                        File(shareContext.cacheDir, "nomatune_card.png")
                                    file.outputStream().use { out ->
                                        image
                                            .asAndroidBitmap()
                                            .compress(Bitmap.CompressFormat.PNG, 100, out)
                                    }
                                    val uri =
                                        FileProvider.getUriForFile(
                                            shareContext,
                                            "${shareContext.packageName}.FileProvider",
                                            file,
                                        )
                                    val send =
                                        Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                    shareContext.startActivity(
                                        Intent.createChooser(send, null),
                                    )
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.user_card_share),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .drawWithContent {
                                cardLayer.record { this@drawWithContent.drawContent() }
                                drawLayer(cardLayer)
                            },
                ) {
            PilotCard(
                level = level,
                tier = tier,
                totalXp = totalXp,
                playlistCount = playlistCount,
                albumCount = albumCount,
                artistCount = artistCount,
                badgesUnlocked = badgesUnlocked,
                totalPlays = totalPlays,
                playsThisMonth = playsThisMonth,
                name = userName,
                onEditName = { editingName = true },
                accent = songAccent,
                avatarBitmap = avatarBitmap,
                onPickAvatar = { avatarPicker.launch("image/*") },
                )
                }
            }

            if (showLevelUp) {
                var overlayShown by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { overlayShown = true }
                val overlayAlpha by
                    animateFloatAsState(
                        targetValue = if (overlayShown) 1f else 0f,
                        animationSpec = tween(280),
                        label = "levelUpAlpha",
                    )
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .background(Color(0xE6211E33))
                            .graphicsLayer { alpha = overlayAlpha },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🎉", fontSize = 46.sp)
                        Text(
                            text = stringResource(R.string.user_card_level_up),
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                        )
                        Text(
                            text = stringResource(R.string.user_card_level, level),
                            color = Color(0xFFFFD666),
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.user_card_hint),
            color = scheme.onSurfaceVariant,
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
        )

        // Pastel 2×2 stat tiles
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    emoji = "♪",
                    value = playlistCount.toString(),
                    label = stringResource(R.string.user_card_playlists),
                    container = scheme.primaryContainer,
                    ink = scheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    emoji = "◉",
                    value = albumCount.toString(),
                    label = stringResource(R.string.user_card_albums),
                    container = scheme.secondaryContainer,
                    ink = scheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    emoji = "⚡",
                    value = totalXp.toString(),
                    label = stringResource(R.string.user_card_xp_earned),
                    container = scheme.tertiaryContainer,
                    ink = scheme.onTertiaryContainer,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    emoji = "★",
                    value = stringResource(R.string.user_card_rank_short, level),
                    label = stringResource(R.string.user_card_rank),
                    container = scheme.surfaceVariant,
                    ink = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Badge collection panel
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(scheme.surfaceVariant)
                    .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.user_card_badges),
                    color = scheme.onSurface,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier =
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(scheme.primaryContainer)
                            .clickable { showBadges = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "→",
                        color = scheme.onPrimaryContainer,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                text = stringResource(R.string.user_card_badges_count, badgesUnlocked, badgeDefs.size),
                color = scheme.onSurfaceVariant,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
            ThinProgress(
                progress = badgesUnlocked / badgeDefs.size.toFloat(),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                fill = songAccent.firstOrNull() ?: scheme.primary,
                track = scheme.onSurfaceVariant.copy(alpha = 0.25f),
            )
            // Orion-style medallion row: the badges YOU hold come first, locked
            // ones fill the remaining slots.
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                badgeDefs.sortedByDescending { it.unlocked }.take(3).forEach { item ->
                    Box(
                        modifier = Modifier.size(68.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(58.dp)
                                    .clip(if (item.unlocked) ScallopShape() else CircleShape)
                                    .background(
                                        if (item.unlocked) songAccent.firstOrNull() ?: scheme.primary
                                        else scheme.surfaceContainerHighest,
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = if (item.unlocked) Color.White else scheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        // Orion's rule: only locked badges with progress wear
                        // the wavy ring.
                        if (!item.unlocked) {
                            BadgeSnakeRing(
                                fraction = item.current.toFloat() / item.goal,
                                modifier = Modifier.matchParentSize(),
                                color = songAccent.firstOrNull() ?: scheme.primary,
                                track = scheme.surfaceContainerHighest,
                            )
                        }
                        Box(
                            modifier =
                                Modifier
                                    .size(20.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(scheme.surface)
                                    .border(1.dp, scheme.outline.copy(alpha = 0.3f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (item.unlocked) Icons.Filled.Check else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (item.unlocked) scheme.primary else scheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (editingName) {
        EditProfileSheet(
            initial = userName,
            avatarBitmap = avatarBitmap,
            onPickAvatar = { avatarPicker.launch("image/*") },
            onDismiss = { editingName = false },
            onSave = { value ->
                coroutineScope.launch {
                    context.dataStore.edit { it[UserNameKey] = value }
                }
            },
        )
    }

    if (showBadges) {
        BadgeArchiveSheet(
            badgeGroups = badgeGroups,
            badgeDefs = badgeDefs,
            onDismiss = { showBadges = false },
        )
    }

    pendingCropUri?.let { uri ->
        CropProfilePhoto(
            uri = uri,
            onNewImage = { avatarPicker.launch("image/*") },
            onSaved = { avatarTick++ },
            onDismiss = { pendingCropUri = null },
        )
    }
}

/* ── The holographic pilot card ──────────────────────────────────────── */

@Composable
private fun PilotCard(
    level: Int,
    tier: String,
    totalXp: Int,
    playlistCount: Int,
    albumCount: Int,
    artistCount: Int,
    badgesUnlocked: Int,
    totalPlays: Int,
    playsThisMonth: Int,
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
                        accent = accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun PilotCardFront(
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
private fun PilotCardBack(
    level: Int,
    tier: String,
    totalXp: Int,
    badgesUnlocked: Int,
    yaw: Float,
    pitch: Float,
    totalPlays: Int,
    playsThisMonth: Int,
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
        }
    }
}

/* ── Pastel stat tile ────────────────────────────────────────────────── */

@Composable
private fun StatTile(
    emoji: String,
    value: String,
    label: String,
    container: Color,
    ink: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(22.dp))
                .background(container)
                .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(ScallopShape(lobes = 10, depth = 0.05f))
                    .background(ink.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = emoji,
                color = ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = value,
                color = ink,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                text = label,
                color = ink.copy(alpha = 0.85f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

/* ── Wavy progress bar (Orion squiggle) ──────────────────────────────── */

/**
 * Thin progress line — Material3's wavy indicator, the exact same API Orion
 * uses for its loader snake (flowing damped wave, animated by the framework).
 */
@Composable
private fun ThinProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    fill: Color = Color(0xFF4F5BD5),
    track: Color = Color(0x33000000),
) {
    LinearWavyProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier,
        color = fill,
        trackColor = track,
    )
}

/* ── Badge chip ──────────────────────────────────────────────────────── */

@Composable
private fun BadgeChip(
    container: Color,
    ink: Color,
) {
    Box(
        modifier =
            Modifier
                .size(58.dp)
                .clip(ScallopShape())
                .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "々",
            color = ink,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Slightly darken a color (used for the LV pill over song accents). */
private fun Color.darkened(factor: Float): Color =
    Color(red = red * factor, green = green * factor, blue = blue * factor, alpha = alpha)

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
 * Badges sheet opened by the card's "→" button — Orion-style Material3 card grid:
 * every listening badge as a tonal card with its unlock state.
 */
@Composable
private fun BadgeDialog(
    badgeDefs: List<Triple<String, String, Boolean>>,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(28.dp),
            color = scheme.surface,
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.user_card_badges),
                        color = scheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    val unlockedCount = badgeDefs.count { it.third }
                    Box(
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(scheme.secondaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text =
                                stringResource(
                                    R.string.user_card_badges_count,
                                    unlockedCount,
                                    badgeDefs.size,
                                ),
                            color = scheme.onSecondaryContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                badgeDefs.chunked(2).forEach { rowDefs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowDefs.forEach { (title, desc, unlocked) ->
                            BadgeCard(
                                title = title,
                                desc = desc,
                                unlocked = unlocked,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowDefs.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.user_card_close), color = scheme.primary)
                }
            }
        }
    }
}

/** One badge as a rounded tonal Material3 card (Orion quest-card style). */
@Composable
private fun BadgeCard(
    title: String,
    desc: String,
    unlocked: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(24.dp))
                .background(if (unlocked) scheme.primaryContainer else scheme.surfaceVariant)
                .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier =
                    Modifier
                        .size(42.dp)
                        .clip(ScallopShape())
                        .background(if (unlocked) scheme.primary else scheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "々",
                    color = if (unlocked) scheme.onPrimary else scheme.onSurfaceVariant,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (unlocked) scheme.onPrimaryContainer.copy(alpha = 0.12f)
                            else scheme.onSurfaceVariant.copy(alpha = 0.12f),
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text =
                        stringResource(
                            if (unlocked) R.string.user_card_unlocked else R.string.user_card_locked,
                        ),
                    color = if (unlocked) scheme.primary else scheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            color = if (unlocked) scheme.onPrimaryContainer else scheme.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = desc,
            color =
                if (unlocked) scheme.onPrimaryContainer.copy(alpha = 0.75f)
                else scheme.onSurfaceVariant,
            fontSize = 12.sp,
            maxLines = 2,
        )
    }
}

/**
 * Mochy-style "Edit profile" bottom sheet: avatar (tap = change photo),
 * username field, privacy note, Done button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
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
 * Orion-style badge archive sheet: title + count pill, subtitle, thin line,
 * featured "next badge" card, then themed sections of 々 medallions with
 * lock/check chips. Colors follow the current theme (and song).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BadgeArchiveSheet(
    badgeGroups: List<Pair<String, List<BadgeItem>>>,
    badgeDefs: List<BadgeItem>,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val unlockedCount = badgeDefs.count { it.unlocked }
    // Orion's spotlight: opens on the next badge worth chasing; tapping any
    // badge takes it over and the page jumps up so the info is in view.
    var focusTitle by remember {
        mutableStateOf((badgeDefs.firstOrNull { !it.unlocked } ?: badgeDefs.last()).title)
    }
    val featured = badgeDefs.firstOrNull { it.title == focusTitle }
        ?: badgeDefs.firstOrNull { !it.unlocked }
        ?: badgeDefs.last()
    val archiveScroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    BackAwareModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = scheme.surface,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxHeight(0.92f)
                    .verticalScroll(archiveScroll)
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.user_card_archive_title),
                    color = scheme.onSurface,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(scheme.primary)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "$unlockedCount/${badgeDefs.size}",
                        color = scheme.onPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.user_card_archive_sub),
                color = scheme.onSurfaceVariant,
                fontSize = 14.sp,
            )
            Spacer(modifier = Modifier.height(14.dp))
            ThinProgress(
                progress = unlockedCount / badgeDefs.size.toFloat(),
                modifier = Modifier.fillMaxWidth(),
                fill = scheme.primary,
                track = scheme.onSurfaceVariant.copy(alpha = 0.25f),
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Orion's spotlight: the focused badge, large — what it is, how to
            // earn it and how far along the pilot is.
            AnimatedContent(
                targetState = featured.title,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "spot",
            ) { title ->
                val f = badgeDefs.firstOrNull { it.title == title } ?: featured
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(32.dp))
                            .background(
                                if (f.unlocked) scheme.primaryContainer
                                else scheme.surfaceContainerHigh,
                            )
                            .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(
                                    if (f.unlocked) scheme.primary.copy(alpha = 0.16f)
                                    else scheme.surfaceContainerHighest,
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = f.icon,
                            contentDescription = f.title,
                            tint =
                                if (f.unlocked) scheme.primary
                                else scheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(40.dp),
                        )
                    }
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(start = 18.dp),
                    ) {
                        Text(
                            text =
                                stringResource(
                                    if (f.unlocked) R.string.user_card_unlocked
                                    else R.string.user_card_locked,
                                ),
                            color = if (f.unlocked) scheme.primary else scheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = f.title,
                            color = if (f.unlocked) scheme.primary else scheme.onSurface,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = f.desc,
                            color =
                                if (f.unlocked) scheme.primary.copy(alpha = 0.85f)
                                else scheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        if (!f.unlocked) {
                            ThinProgress(
                                progress = (f.current.toFloat() / f.goal).coerceIn(0f, 1f),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 14.dp),
                                fill = scheme.primary,
                                track = scheme.surfaceContainerHighest,
                            )
                            Text(
                                text = "${f.current.coerceAtMost(f.goal)} / ${f.goal}",
                                color = scheme.onSurfaceVariant,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))

            // Themed sections of medallions.
            badgeGroups.forEach { (group, items) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group,
                        color = scheme.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${items.count { it.unlocked }}/${items.size}",
                        color = scheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                items.chunked(4).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { item ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier.size(74.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(64.dp)
                                                .clip(
                                                    if (item.unlocked) ScallopShape()
                                                    else CircleShape,
                                                )
                                                .background(
                                                    if (item.unlocked) scheme.primary
                                                    else scheme.surfaceContainerHighest,
                                                )
                                                .clickable {
                                                    focusTitle = item.title
                                                    scope.launch {
                                                        archiveScroll.animateScrollTo(0)
                                                    }
                                                },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.title,
                                            tint =
                                                if (item.unlocked) scheme.onPrimary
                                                else scheme.onSurfaceVariant,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                    // Orion's rule: only locked badges with
                                    // progress wear the wavy ring.
                                    if (!item.unlocked) {
                                        BadgeSnakeRing(
                                            fraction =
                                                item.current.toFloat() / item.goal,
                                            modifier = Modifier.matchParentSize(),
                                            color = scheme.primary,
                                            track = scheme.surfaceContainerHighest,
                                        )
                                    }
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(20.dp)
                                                .align(Alignment.BottomEnd)
                                                .clip(CircleShape)
                                                .background(scheme.surface)
                                                .border(
                                                    1.dp,
                                                    scheme.outline.copy(alpha = 0.3f),
                                                    CircleShape,
                                                ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector =
                                                if (item.unlocked) Icons.Filled.Check else Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint =
                                                if (item.unlocked) scheme.primary
                                                else scheme.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.title,
                                    color =
                                        if (item.unlocked) scheme.onSurface
                                        else scheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                )
                            }
                        }
                        repeat(4 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

/**
 * Orion's badge ring — Material3's CircularWavyProgressIndicator, the exact
 * API Orion's Medal uses: a wavy circle whose filled arc is the progress.
 * Only locked badges with progress get one (Orion's rule).
 */
@Composable
private fun BadgeSnakeRing(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF7B6CF6),
    track: Color = Color(0x1FFFFFFF),
) {
    CircularWavyProgressIndicator(
        progress = { fraction.coerceIn(0f, 1f) },
        modifier = modifier,
        color = color,
        trackColor = track,
    )
}

/**
 * Mochy-style photo adjust screen: the photo fills the screen behind a bright
 * circular guide, pan/zoom until the face sits in the circle, Done saves
 * exactly that crop as the profile picture.
 */
@Composable
private fun CropProfilePhoto(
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
