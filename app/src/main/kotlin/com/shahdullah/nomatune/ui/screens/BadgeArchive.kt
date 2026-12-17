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
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.material3.IconButton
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

/** One listening badge: display, unlock state, and progress toward it. */
internal data class BadgeItem(
    val id: String,
    val title: String,
    val desc: String,
    val unlocked: Boolean,
    val current: Int,
    val goal: Int,
    val icon: ImageVector,
    val rarity: BadgeRarity,
    val hidden: Boolean,
)

/** What a badge counts — evaluated against live stats in the profile section. */
enum class BadgeMetric {
    TOTAL_PLAYS,
    LEVEL,
    PLAYS_THIS_MONTH,
    STREAK_DAYS,
    DISTINCT_ARTISTS,
    NEW_ARTIST_TODAY,
    NIGHT_PLAYS,
    DAWN_PLAYS,
    ALBUM_COMPLETED,
    MAX_SONG_PLAYS,
    LIKED_SONGS,
    LOCAL_PLAYLISTS,
    DOWNLOADED_SONGS,
    FEATURE,
}

/** Frame rarity for badge art — common / rare / epic, with different frame colors. */
enum class BadgeRarity { COMMON, RARE, EPIC }

/** Plain badge definition — data, not UI, so it lives outside any composable. */
data class BadgeDef(
    val id: String,
    val nameRes: Int,
    val descRes: Int,
    val icon: ImageVector,
    val groupRes: Int,
    val rarity: BadgeRarity,
    val goal: Int,
    val metric: BadgeMetric,
    val hidden: Boolean = false,
)

/** Frame colour per rarity — the "different frame colors" from section C. */
internal fun rarityFrameColor(rarity: BadgeRarity): Color =
    when (rarity) {
        BadgeRarity.COMMON -> Color(0xFF9AA0A6)
        BadgeRarity.RARE -> Color(0xFF3B82F6)
        BadgeRarity.EPIC -> Color(0xFFA855F7)
    }

/** Every badge in display order; groups follow first appearance. */
val BadgeDefs: List<BadgeDef> =
    listOf(
        BadgeDef("first_play", R.string.badge_first_name, R.string.badge_first_desc, Icons.Filled.MusicNote, R.string.badge_group_first, BadgeRarity.COMMON, 1, BadgeMetric.TOTAL_PLAYS),
        BadgeDef("warm_up", R.string.badge_warm_name, R.string.badge_warm_desc, Icons.Filled.Whatshot, R.string.badge_group_first, BadgeRarity.COMMON, 5, BadgeMetric.TOTAL_PLAYS),
        BadgeDef("ten_plays", R.string.badge_ten_name, R.string.badge_ten_desc, Icons.Filled.Filter9Plus, R.string.badge_group_first, BadgeRarity.COMMON, 10, BadgeMetric.TOTAL_PLAYS),
        BadgeDef("fifty_plays", R.string.badge_fifty_name, R.string.badge_fifty_desc, Icons.Filled.Speed, R.string.badge_group_marathon, BadgeRarity.RARE, 50, BadgeMetric.TOTAL_PLAYS),
        BadgeDef("hundred_plays", R.string.badge_hundred_name, R.string.badge_hundred_desc, Icons.Filled.MilitaryTech, R.string.badge_group_marathon, BadgeRarity.RARE, 100, BadgeMetric.TOTAL_PLAYS),
        BadgeDef("plays_250", R.string.badge_big_name, R.string.badge_big_desc, Icons.Filled.FitnessCenter, R.string.badge_group_marathon, BadgeRarity.RARE, 250, BadgeMetric.TOTAL_PLAYS),
        BadgeDef("plays_500", R.string.badge_unstoppable_name, R.string.badge_unstoppable_desc, Icons.Filled.RocketLaunch, R.string.badge_group_marathon, BadgeRarity.EPIC, 500, BadgeMetric.TOTAL_PLAYS),
        BadgeDef("plays_1000", R.string.badge_legend_name, R.string.badge_legend_desc, Icons.Filled.EmojiEvents, R.string.badge_group_marathon, BadgeRarity.EPIC, 1000, BadgeMetric.TOTAL_PLAYS),
        BadgeDef("level_10", R.string.badge_silver_name, R.string.badge_silver_desc, Icons.Filled.Hearing, R.string.badge_group_levels, BadgeRarity.RARE, 10, BadgeMetric.LEVEL),
        BadgeDef("level_30", R.string.badge_gold_name, R.string.badge_gold_desc, Icons.Filled.Star, R.string.badge_group_levels, BadgeRarity.EPIC, 30, BadgeMetric.LEVEL),
        BadgeDef("level_50", R.string.badge_platinum_name, R.string.badge_platinum_desc, Icons.Filled.Diamond, R.string.badge_group_levels, BadgeRarity.EPIC, 50, BadgeMetric.LEVEL),
        BadgeDef("month_30", R.string.badge_month_name, R.string.badge_month_desc, Icons.Filled.CalendarMonth, R.string.badge_group_month, BadgeRarity.RARE, 30, BadgeMetric.PLAYS_THIS_MONTH),
        // Streak: consecutive local days with a qualified play (section C).
        BadgeDef("streak_3", R.string.badge_streak3_name, R.string.badge_streak3_desc, Icons.Filled.LocalFireDepartment, R.string.badge_group_streak, BadgeRarity.COMMON, 3, BadgeMetric.STREAK_DAYS),
        BadgeDef("streak_7", R.string.badge_streak7_name, R.string.badge_streak7_desc, Icons.Filled.LocalFireDepartment, R.string.badge_group_streak, BadgeRarity.COMMON, 7, BadgeMetric.STREAK_DAYS),
        BadgeDef("streak_30", R.string.badge_streak30_name, R.string.badge_streak30_desc, Icons.Filled.LocalFireDepartment, R.string.badge_group_streak, BadgeRarity.RARE, 30, BadgeMetric.STREAK_DAYS),
        BadgeDef("streak_100", R.string.badge_streak100_name, R.string.badge_streak100_desc, Icons.Filled.LocalFireDepartment, R.string.badge_group_streak, BadgeRarity.EPIC, 100, BadgeMetric.STREAK_DAYS, hidden = true),
        // Discovery: different artists + a fresh artist on the day.
        BadgeDef("artists_10", R.string.badge_artists10_name, R.string.badge_artists10_desc, Icons.Filled.Explore, R.string.badge_group_discovery, BadgeRarity.COMMON, 10, BadgeMetric.DISTINCT_ARTISTS),
        BadgeDef("artists_50", R.string.badge_artists50_name, R.string.badge_artists50_desc, Icons.Filled.Explore, R.string.badge_group_discovery, BadgeRarity.RARE, 50, BadgeMetric.DISTINCT_ARTISTS),
        BadgeDef("artists_100", R.string.badge_artists100_name, R.string.badge_artists100_desc, Icons.Filled.Explore, R.string.badge_group_discovery, BadgeRarity.EPIC, 100, BadgeMetric.DISTINCT_ARTISTS),
        BadgeDef("new_artist_today", R.string.badge_newartist_name, R.string.badge_newartist_desc, Icons.Filled.NewReleases, R.string.badge_group_discovery, BadgeRarity.RARE, 1, BadgeMetric.NEW_ARTIST_TODAY, hidden = true),
        // Time of day: night owls, early birds, full albums.
        BadgeDef("night_owl", R.string.badge_nightowl_name, R.string.badge_nightowl_desc, Icons.Filled.Nightlight, R.string.badge_group_time, BadgeRarity.RARE, 3, BadgeMetric.NIGHT_PLAYS),
        BadgeDef("early_bird", R.string.badge_earlybird_name, R.string.badge_earlybird_desc, Icons.Filled.WbSunny, R.string.badge_group_time, BadgeRarity.RARE, 3, BadgeMetric.DAWN_PLAYS),
        BadgeDef("album_full", R.string.badge_albumfull_name, R.string.badge_albumfull_desc, Icons.Filled.Album, R.string.badge_group_time, BadgeRarity.RARE, 1, BadgeMetric.ALBUM_COMPLETED, hidden = true),
        // Loyalty: one song, over and over.
        BadgeDef("song_50", R.string.badge_loyalty_name, R.string.badge_loyalty_desc, Icons.Filled.Favorite, R.string.badge_group_loyalty, BadgeRarity.RARE, 50, BadgeMetric.MAX_SONG_PLAYS),
        // Feature badges: first time each thing happens.
        BadgeDef("feature_lyrics", R.string.badge_lyrics_name, R.string.badge_lyrics_desc, Icons.Filled.Lyrics, R.string.badge_group_feature, BadgeRarity.COMMON, 1, BadgeMetric.FEATURE),
        BadgeDef("feature_download", R.string.badge_downloaded_name, R.string.badge_downloaded_desc, Icons.Filled.Download, R.string.badge_group_feature, BadgeRarity.COMMON, 1, BadgeMetric.DOWNLOADED_SONGS),
        BadgeDef("feature_recognize", R.string.badge_recognize_name, R.string.badge_recognize_desc, Icons.Filled.GraphicEq, R.string.badge_group_feature, BadgeRarity.RARE, 1, BadgeMetric.FEATURE),
        BadgeDef("feature_spotify", R.string.badge_spotify_name, R.string.badge_spotify_desc, Icons.Filled.LibraryMusic, R.string.badge_group_feature, BadgeRarity.RARE, 1, BadgeMetric.FEATURE),
        BadgeDef("feature_lastfm", R.string.badge_lastfm_name, R.string.badge_lastfm_desc, Icons.Filled.Cloud, R.string.badge_group_feature, BadgeRarity.RARE, 1, BadgeMetric.FEATURE),
        // Library: likes, playlists, downloads.
        BadgeDef("liked_10", R.string.badge_liked10_name, R.string.badge_liked10_desc, Icons.Filled.FavoriteBorder, R.string.badge_group_library, BadgeRarity.COMMON, 10, BadgeMetric.LIKED_SONGS),
        BadgeDef("playlists_5", R.string.badge_playlists5_name, R.string.badge_playlists5_desc, Icons.Filled.QueueMusic, R.string.badge_group_library, BadgeRarity.COMMON, 5, BadgeMetric.LOCAL_PLAYLISTS),
        BadgeDef("downloads_100", R.string.badge_downloads100_name, R.string.badge_downloads100_desc, Icons.Filled.DownloadForOffline, R.string.badge_group_library, BadgeRarity.RARE, 100, BadgeMetric.DOWNLOADED_SONGS),
    )

/** N-lobed scalloped "flower" shape used for badges. */
internal class ScallopShape(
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
/**
 * Thin progress line — Material3's wavy indicator, (flowing damped wave, animated by the framework).
 */
@Composable
internal fun ThinProgress(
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
/**
 * Badges sheet opened by the card's "→" button — Material3 card grid:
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
/** One badge as a rounded tonal Material3 card. */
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
 * Badge archive sheet: title + count pill, subtitle, thin line,
 * featured "next badge" card, then themed sections of 々 medallions with
 * lock/check chips. Colors follow the current theme (and song).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BadgeArchiveSheet(
    badgeGroups: List<Pair<String, List<BadgeItem>>>,
    badgeDefs: List<BadgeItem>,
    pinnedIds: List<String>,
    onTogglePin: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val unlockedCount = badgeDefs.count { it.unlocked }
    // Spotlight: opens on the next badge worth chasing; tapping any
    // badge takes it over and the page jumps up so the info is in view.
    // Keyed by id (not title) so hidden "???" badges stay distinguishable.
    var focusId by remember {
        mutableStateOf((badgeDefs.firstOrNull { !it.unlocked } ?: badgeDefs.last()).id)
    }
    val featured = badgeDefs.firstOrNull { it.id == focusId }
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

            // Spotlight: the focused badge, large — what it is, how to
            // earn it and how far along the pilot is.
            AnimatedContent(
                targetState = featured.id,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "spot",
            ) { id ->
                val f = badgeDefs.firstOrNull { it.id == id } ?: featured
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
                                )
                                .border(2.5.dp, rarityFrameColor(f.rarity), CircleShape),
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
                        // Hidden badges keep their progress secret too.
                        if (!f.unlocked && !f.hidden) {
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
                    // Pin up to three badges to the card (section C).
                    val isPinned = f.id in pinnedIds
                    IconButton(onClick = { onTogglePin(f.id) }) {
                        Icon(
                            imageVector =
                                if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription =
                                stringResource(
                                    if (isPinned) R.string.user_card_unpin
                                    else R.string.user_card_pin,
                                ),
                            tint = if (isPinned) scheme.primary else scheme.onSurfaceVariant,
                        )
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
                                            .let { m ->
                                                val shape =
                                                    if (item.unlocked) ScallopShape()
                                                    else CircleShape
                                                m
                                                    .clip(shape)
                                                    .background(
                                                        if (item.unlocked) scheme.primary
                                                        else scheme.surfaceContainerHighest,
                                                    )
                                                    // Rarity frame colour (section C).
                                                    .border(2.dp, rarityFrameColor(item.rarity), shape)
                                                    .clickable {
                                                        focusId = item.id
                                                        scope.launch {
                                                            archiveScroll.animateScrollTo(0)
                                                        }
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
                                    // Only locked badges with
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
 * Badge progress ring — Material3's CircularWavyProgressIndicator: a wavy
 * circle whose filled arc is the progress. Only locked badges with progress
 * get one.
 */
@Composable
internal fun BadgeSnakeRing(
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
