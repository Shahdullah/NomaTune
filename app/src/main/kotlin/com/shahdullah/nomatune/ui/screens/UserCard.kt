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
import androidx.compose.material.icons.filled.HelpOutline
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
import com.shahdullah.nomatune.constants.LastFMSessionKey
import com.shahdullah.nomatune.constants.PinnedBadgesKey
import com.shahdullah.nomatune.constants.LastLevelKey
import com.shahdullah.nomatune.constants.SpotifySpDcKey
import com.shahdullah.nomatune.constants.UserAvatarKey
import com.shahdullah.nomatune.constants.UserNameKey
import com.shahdullah.nomatune.constants.UserXpKey
import com.shahdullah.nomatune.ui.screens.musicrecognition.MusicRecognitionHistoryJsonKey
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

/* ── Holographic palette ─────────────────────────────────────────────── */
internal val InkDark = Color(0xFF211E33)
internal val InkMuted = Color(0xFF5C5872)
internal val TealAccent = Color(0xFF1F9C8E)
internal val PillDark = Color(0xFF232038)
internal val CardBase = Color(0xFFFBF9FF)

internal val TilePink = Color(0xFFF9DCE7)
internal val TilePinkInk = Color(0xFFB02A57)
internal val TileGreen = Color(0xFFD9F3E4)
internal val TileGreenInk = Color(0xFF1E8E5A)
internal val TileYellow = Color(0xFFFBF1CB)
internal val TileYellowInk = Color(0xFFA67C00)
internal val TilePurple = Color(0xFFE9DFFB)
internal val TilePurpleInk = Color(0xFF6B4BC9)

internal val FoilColors =
    listOf(
        Color(0xFFFFD9EE),
        Color(0xFFE6DAFF),
        Color(0xFFD7F6EA),
        Color(0xFFFFF4CD),
        Color(0xFFD9EDFF),
    )

internal const val MaxYawDegrees = 16f
internal const val MaxPitchDegrees = 13f
/** Gentle device-tilt (accelerometer) so the card follows the phone. The sensor
 *  is registered only while the card's screen is resumed (lifecycle-aware) and
 *  stays off entirely when the app's animation setting disables motion (A5). */
@Composable
internal fun rememberDeviceTilt(): Pair<Float, Float> {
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
 * Profile showcase: the holographic pilot card (tilts with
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
    // Section C: badge statistics for the new streak/discovery/time/loyalty
    // and library badges — all fed from AccountViewModel's Room flows.
    streakDays: Int = 0,
    distinctArtists: Int = 0,
    newArtistToday: Int = 0,
    nightPlays: Int = 0,
    dawnPlays: Int = 0,
    albumCompleted: Int = 0,
    maxSongPlays: Int = 0,
    likedCount: Int = 0,
    localPlaylistCount: Int = 0,
    downloadedCount: Int = 0,
    topSong: String = "\u2014",
    topArtist: String = "\u2014",
    listeningTimeMs: Long = 0L,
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
            context.dataStore.edit { it[UserXpKey] = ProfileLevel.xpForPlays(qualifiedPlays).toLong() }
        }
    }
    // Feature badges with live state (C): connected accounts and the music
    // recognition history are read straight from the DataStore so users who
    // already did these things earn the badge without re-doing them.
    val liveFeatures by
        remember {
            context.dataStore.data.map { prefs ->
                setOfNotNull(
                    "feature_lastfm".takeIf { !prefs[LastFMSessionKey].isNullOrEmpty() },
                    "feature_spotify".takeIf { !prefs[SpotifySpDcKey].isNullOrEmpty() },
                    "feature_recognize".takeIf { !prefs[MusicRecognitionHistoryJsonKey].isNullOrEmpty() },
                )
            }
        }.collectAsState(initial = emptySet())
    // Pinned badges (C): up to three ids, stored in pin order, shown on the card.
    val pinnedIds by
        remember {
            context.dataStore.data.map { prefs ->
                prefs[PinnedBadgesKey].orEmpty().split(',').filter { it.isNotEmpty() }
            }
        }.collectAsState(initial = emptyList())
    val pinScope = rememberCoroutineScope()
    fun togglePin(id: String) {
        val current = pinnedIds
        val next = if (id in current) current - id else (current + id).takeLast(3)
        pinScope.launch { context.dataStore.edit { it[PinnedBadgesKey] = next.joinToString(",") } }
    }
    // Every qualified play is worth 10 XP; 100 XP (10 plays) is a new level.
    // All math lives in ProfileLevel so unit tests can pin it down (B8).
    val totalXp = (storedXp ?: ProfileLevel.xpForPlays(qualifiedPlays).toLong()).toInt()
    val level = ProfileLevel.levelForXp(totalXp)
    val tier =
        stringResource(
            when (ProfileLevel.tierForLevel(level)) {
                Tier.PLATINUM -> R.string.tier_platinum
                Tier.GOLD -> R.string.tier_gold
                Tier.SILVER -> R.string.tier_silver
                Tier.BRONZE -> R.string.tier_bronze
            },
        )
    // Listening badges come from the plain BadgeDefs list (B8); every new
    // unlock is written to badge_unlock so it stays earned forever (A2).
    val computedUnlocked = mutableSetOf<String>()
    fun metricValue(def: BadgeDef): Int =
        when (def.metric) {
            BadgeMetric.TOTAL_PLAYS -> totalPlays
            BadgeMetric.LEVEL -> level
            BadgeMetric.PLAYS_THIS_MONTH -> playsThisMonth
            BadgeMetric.STREAK_DAYS -> streakDays
            BadgeMetric.DISTINCT_ARTISTS -> distinctArtists
            BadgeMetric.NEW_ARTIST_TODAY -> newArtistToday
            BadgeMetric.NIGHT_PLAYS -> nightPlays
            BadgeMetric.DAWN_PLAYS -> dawnPlays
            BadgeMetric.ALBUM_COMPLETED -> albumCompleted
            BadgeMetric.MAX_SONG_PLAYS -> maxSongPlays
            BadgeMetric.LIKED_SONGS -> likedCount
            BadgeMetric.LOCAL_PLAYLISTS -> localPlaylistCount
            BadgeMetric.DOWNLOADED_SONGS -> downloadedCount
            BadgeMetric.FEATURE ->
                if (def.id in persistedUnlocks || def.id in liveFeatures) 1 else 0
        }
    val badgeGroups: List<Pair<String, List<BadgeItem>>> =
        BadgeDefs.groupBy { it.groupRes }.map { (groupRes, defs) ->
            stringResource(groupRes) to
                defs.map { def ->
                    val current = metricValue(def)
                    val done = ProfileLevel.badgeUnlocked(current, def.goal)
                    if (done) computedUnlocked += def.id
                    val unlocked = done || def.id in persistedUnlocks
                    // Hidden badges stay "???" until they are earned (section C).
                    val hidden = def.hidden && !unlocked
                    BadgeItem(
                        id = def.id,
                        title = if (hidden) stringResource(R.string.badge_hidden_name) else stringResource(def.nameRes),
                        desc = if (hidden) stringResource(R.string.badge_hidden_desc) else stringResource(def.descRes),
                        unlocked = unlocked,
                        current = current,
                        goal = def.goal,
                        icon = if (hidden) Icons.Filled.HelpOutline else def.icon,
                        rarity = def.rarity,
                        hidden = hidden,
                    )
                }
        }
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
    val fallbackColor = MaterialTheme.colorScheme.surface.toArgb()
    LaunchedEffect(mediaMetadata?.id, mediaMetadata?.thumbnailUrl) {
        val metadata = mediaMetadata
        val thumbUrl = metadata?.thumbnailUrl
        if (metadata == null || thumbUrl.isNullOrBlank()) {
            songAccent = emptyList()
            return@LaunchedEffect
        }
        // One shared helper + song-id cache — MusicService reuses the same
        // extraction for the dynamic theme instead of running Palette twice (A6).
        val extracted =
            runCatching {
                PlayerColorExtractor.gradientColorsFor(
                    key = metadata.id,
                    thumbUrl = thumbUrl,
                    context = context,
                    imageLoader = context.imageLoader,
                    fallbackColor = fallbackColor,
                )
            }.getOrDefault(emptyList())
        if (extracted.isNotEmpty()) {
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
                topSong = topSong,
                topArtist = topArtist,
                listeningTimeMs = listeningTimeMs,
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
            // Medallion row: the badges YOU hold come first, locked
            // ones fill the remaining slots.
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Pinned badges come first (in pin order), then unlocked ones.
                val rowItems =
                    (
                        pinnedIds.mapNotNull { id -> badgeDefs.firstOrNull { it.id == id } } +
                            badgeDefs.filter { it.unlocked && it.id !in pinnedIds.toSet() }
                    ).distinct().take(3)
                rowItems.forEach { item ->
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
                                    )
                                    // Rarity frame colour (section C).
                                    .border(
                                        2.dp,
                                        rarityFrameColor(item.rarity),
                                        if (item.unlocked) ScallopShape() else CircleShape,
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
                        // Only locked badges with progress wear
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
            pinnedIds = pinnedIds,
            onTogglePin = { togglePin(it) },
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

/* ── Wavy progress bar ──────────────────────────────── */
