/*
 * NomaTune (2026)
 * © Shahdullah — github.com/shahdullah
 * GPL-3.0 License. Based on ArchiveTune (2026) © Rukamori, GPL-3.0.
 */

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.shahdullah.nomatune.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.shahdullah.nomatune.R
import com.shahdullah.nomatune.models.MediaMetadata
import com.shahdullah.nomatune.utils.makeTimeString

/**
 * Queue header, ported from ArchiveTune's QueueHeader:
 *
 *   Queue
 *   <where the queue came from>
 *   [artwork] <title> / <artists>                     [like]
 *   [lock] [overflow] [trash]        25 songs · 1h 41m
 *   [ shuffle | repeat | continue playing ]
 */
@Composable
internal fun QueueHeader(
    title: String?,
    mediaMetadata: MediaMetadata?,
    liked: Boolean,
    isPlaying: Boolean,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    locked: Boolean,
    songCount: Int,
    durationMs: Long,
    infiniteQueueEnabled: Boolean,
    background: Color,
    onBackground: Color,
    onToggleLike: () -> Unit,
    onLockClick: () -> Unit,
    onMenuClick: () -> Unit,
    onClearQueue: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onInfiniteQueueClick: () -> Unit,
    showPlaybackControls: Boolean,
    modifier: Modifier = Modifier,
    onShowLyrics: () -> Unit = {},
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(
            stringResource(R.string.queue),
            style =
                if (showPlaybackControls) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.titleLarge
                },
            fontWeight = FontWeight.Bold,
            color = onBackground,
        )
        if (!title.isNullOrBlank()) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = onBackground.copy(alpha = 0.65f),
                maxLines = if (showPlaybackControls) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = mediaMetadata?.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(onBackground.copy(alpha = 0.06f)),
            )
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    mediaMetadata?.title.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = onBackground,
                )
                Text(
                    mediaMetadata?.artists?.joinToString(", ") { it.name }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = onBackground.copy(alpha = 0.6f),
                )
            }
            IconButton(onClick = onToggleLike) {
                Icon(
                    painterResource(if (liked) R.drawable.favorite else R.drawable.favorite_border),
                    contentDescription = stringResource(if (liked) R.string.action_remove_like else R.string.action_like),
                    tint = if (liked) MaterialTheme.colorScheme.primary else onBackground,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(onBackground.copy(alpha = 0.08f))
                        .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onLockClick) {
                    Icon(
                        painterResource(if (locked) R.drawable.lock else R.drawable.lock_open),
                        contentDescription = stringResource(R.string.queue_lock),
                        tint = onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(onClick = onMenuClick) {
                    Icon(
                        painterResource(R.drawable.more_vert),
                        contentDescription = stringResource(R.string.more_label),
                        tint = onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(onClick = onClearQueue, enabled = !locked) {
                    Icon(
                        painterResource(R.drawable.delete),
                        contentDescription = stringResource(R.string.clear),
                        tint = if (locked) MaterialTheme.colorScheme.error.copy(alpha = 0.4f) else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                pluralStringResource(R.plurals.n_song, songCount, songCount) + " · " + makeTimeString(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = onBackground.copy(alpha = 0.65f),
            )
        }

        Spacer(Modifier.height(12.dp))

        if (showPlaybackControls) {
            QueuePlaybackControlsRow(
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode,
                infiniteQueueEnabled = infiniteQueueEnabled,
                onShuffleClick = onShuffleClick,
                onRepeatClick = onRepeatClick,
                onInfiniteQueueClick = onInfiniteQueueClick,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.queue_continue_playing),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = onBackground,
                modifier = Modifier.padding(bottom = 2.dp),
            )
            Text(
                stringResource(R.string.queue_autoplaying_similar),
                style = MaterialTheme.typography.bodySmall,
                color = onBackground.copy(alpha = 0.55f),
            )
        }
    }
}

@Composable
internal fun QueuePlaybackControlsRow(
    shuffleEnabled: Boolean,
    repeatMode: Int,
    infiniteQueueEnabled: Boolean,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onInfiniteQueueClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToggleButton(
            checked = shuffleEnabled,
            onCheckedChange = { onShuffleClick() },
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
            modifier = Modifier.weight(1f).height(56.dp),
        ) {
            Icon(painterResource(R.drawable.shuffle), stringResource(R.string.action_shuffle_on))
        }
        ToggleButton(
            checked = repeatMode != Player.REPEAT_MODE_OFF,
            onCheckedChange = { onRepeatClick() },
            shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
            modifier = Modifier.weight(1f).height(56.dp),
        ) {
            Icon(
                painterResource(
                    when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                        Player.REPEAT_MODE_ALL -> R.drawable.repeat_on
                        else -> R.drawable.repeat
                    },
                ),
                stringResource(R.string.repeat_mode_off),
            )
        }
        ToggleButton(
            checked = infiniteQueueEnabled,
            onCheckedChange = { onInfiniteQueueClick() },
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            colors =
                ToggleButtonDefaults.toggleButtonColors(
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            modifier = Modifier.weight(1f).height(56.dp),
        ) {
            Icon(painterResource(R.drawable.all_inclusive), stringResource(R.string.queue_continue_playing))
        }
    }
}

@Composable
internal fun QueueRecommendationChips(
    chips: List<QueueChipRow>,
    guest: Boolean,
    onChip: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (chips.isEmpty()) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        items(chips, key = { it.id }) { chip ->
            FilterChip(
                selected = chip.selected,
                onClick = { onChip(chip.id) },
                enabled = !guest,
                label = { Text(chip.title) },
                shape = MaterialTheme.shapes.small,
                colors =
                    FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        selectedContainerColor = MaterialTheme.colorScheme.inverseSurface,
                        selectedLabelColor = MaterialTheme.colorScheme.inverseOnSurface,
                    ),
            )
        }
    }
}
