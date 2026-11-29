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

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.shahdullah.nomatune.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.materialkolor.ktx.toColor
import com.materialkolor.ktx.toHct
import com.shahdullah.nomatune.LocalPlayerConnection
import com.shahdullah.nomatune.R
import com.shahdullah.nomatune.extensions.metadata
import com.shahdullah.nomatune.ui.component.BottomSheetState
import com.shahdullah.nomatune.ui.component.LocalBottomSheetPageState
import com.shahdullah.nomatune.ui.component.LocalMenuState
import com.shahdullah.nomatune.ui.menu.PlayerMenu
import com.shahdullah.nomatune.ui.utils.ShowMediaInfo
import com.shahdullah.nomatune.utils.joinByBullet
import androidx.navigation.NavController
import sh.calvin.reorderable.DragGestureDetector
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import com.shahdullah.nomatune.extensions.toggleRepeatMode
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.ModalBottomSheetProperties

/**
 * The queue, laid out and behaving the way the reference player does it.
 *
 * This is a direct port of ArchiveTune's QueueScreen / QueueHeader / QueueSongRow, wired to
 * NomaTune's player instead of ArchiveTune's queue view model: one list, segmented rows, the
 * current song highlighted in the accent container, drag to reorder, swipe to remove, a
 * selection toolbar, and chips that actually switch the queue.
 *
 * It is hosted in a modal sheet opened by a flag. The previous queue was a second sheet nested
 * inside the player sheet, and opening it depended on animating two offsets at once; on a tall
 * phone those bounds collapsed and the queue never appeared even though the tap registered.
 */
@Composable
fun QueueSheetScreen(
    visible: Boolean,
    onDismiss: () -> Unit,
    navController: NavController,
    playerBottomSheetState: BottomSheetState,
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val background = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface

    DisposableEffect(Unit) {
        onDispose { scope.launch { sheetState.hide() } }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = BottomSheetDefaults.SheetMaxWidth,
        containerColor = background,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
        modifier = modifier.fillMaxSize(),
    ) {
        BackHandler(enabled = sheetState.isVisible) {
            scope.launch { sheetState.hide() }.invokeOnCompletion {
                if (!sheetState.isVisible) onDismiss()
            }
        }
        QueueSheetBody(
            navController = navController,
            playerBottomSheetState = playerBottomSheetState,
            pureBlack = pureBlack,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun QueueSheetBody(
    navController: NavController,
    playerBottomSheetState: BottomSheetState,
    pureBlack: Boolean,
    onDismiss: () -> Unit,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current

    val background = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface
    val isPlaying by playerConnection.isPlaying.collectAsStateWithLifecycle()
    val repeatMode by playerConnection.repeatMode.collectAsStateWithLifecycle()
    val currentWindowIndex by playerConnection.currentWindowIndex.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()
    val currentSong by playerConnection.currentSong.collectAsStateWithLifecycle(initialValue = null)
    val queueTitle by playerConnection.queueTitle.collectAsStateWithLifecycle()
    val chips by playerConnection.service.queueChips.collectAsStateWithLifecycle()
    val queueWindows by playerConnection.queueWindows.collectAsStateWithLifecycle()
    val togetherState by playerConnection.service.togetherSessionState.collectAsStateWithLifecycle()
    var locked by
        com.shahdullah.nomatune.utils.rememberPreference(
            com.shahdullah.nomatune.constants.QueueEditLockKey,
            defaultValue = true,
        )
    var infiniteQueueEnabled by
        com.shahdullah.nomatune.utils.rememberPreference(
            com.shahdullah.nomatune.constants.AutoLoadMoreKey,
            defaultValue = true,
        )

    val guest =
        togetherState is com.shahdullah.nomatune.together.TogetherSessionState.Joined &&
            (togetherState as com.shahdullah.nomatune.together.TogetherSessionState.Joined).role is
            com.shahdullah.nomatune.together.TogetherRole.Guest
    val effectiveLocked = locked || guest

    val entries =
        remember(queueWindows) {
            queueWindows.map { window ->
                val metadata = window.mediaItem.metadata
                QueueRowEntry(
                    id = window.uid.toString(),
                    uid = window.uid.toString(),
                    title = metadata?.title.orEmpty(),
                    artists = metadata?.artists?.joinToString(", ") { it.name }.orEmpty(),
                    duration = metadata?.duration?.let { com.shahdullah.nomatune.utils.makeTimeString(it * 1000L) }.orEmpty(),
                    artworkUrl = metadata?.thumbnailUrl,
                    current = window.uid == queueWindows.getOrNull(currentWindowIndex)?.uid,
                    recommended = false,
                    selected = false,
                )
            }
        }

    val currentIndex = remember(entries) { entries.indexOfFirst { it.current } }
    val duration: Long =
        remember(queueWindows) {
            var total = 0L
            for (window in queueWindows) {
                total += window.mediaItem.mediaMetadata.durationMs ?: 0L
            }
            total
        }

    var selectionCount by rememberSaveable { mutableIntStateOf(0) }
    val selectedIds = remember { mutableStateListOf<String>() }

    BackHandler(enabled = selectionCount > 0) {
        selectedIds.clear()
        selectionCount = 0
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(background),
    ) {
        val scrollingHeader = maxHeight < 560.dp || LocalDensity.current.fontScale >= 1.5f
        val listState = rememberLazyListState()
        val reorderable = rememberReorderableLazyListState(listState) { from, to ->
            val source = from.key as? String
            val target = to.key as? String
            if (source != null && target != null && !effectiveLocked) {
                val fromIndex = queueWindows.indexOfFirst { it.uid.toString() == source }
                val toIndex = queueWindows.indexOfFirst { it.uid.toString() == target }
                if (fromIndex >= 0 && toIndex >= 0) {
                    playerConnection.player.moveMediaItem(fromIndex, toIndex)
                }
            }
        }
        LaunchedEffect(Unit) {
            if (currentIndex >= 0) {
                listState.scrollToItem(currentIndex + if (scrollingHeader) 1 else 0)
            }
        }

        Scaffold(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    ),
            containerColor = background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (selectionCount > 0) {
                    QueueSelectionToolbar(
                        count = selectionCount,
                        guest = guest,
                        onClear = {
                            selectedIds.clear()
                            selectionCount = 0
                        },
                        onSelectAll = {
                            val ids = entries.map { it.id }
                            if (selectedIds.size == entries.size) {
                                selectedIds.clear()
                                selectionCount = 0
                            } else {
                                selectedIds.clear()
                                selectedIds.addAll(ids)
                                selectionCount = ids.size
                            }
                        },
                        onRemove = {
                            val toRemove = queueWindows.filter { selectedIds.contains(it.uid.toString()) }
                            toRemove.reversed().forEach { window ->
                                runCatching { playerConnection.player.removeMediaItem(window.firstPeriodIndex) }
                            }
                            selectedIds.clear()
                            selectionCount = 0
                        },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(8.dp),
                    )
                }
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
                QueueHeader(
                    title = queueTitle,
                    mediaMetadata = mediaMetadata,
                    liked = currentSong?.song?.liked == true,
                    isPlaying = isPlaying,
                    repeatMode = repeatMode,
                    shuffleEnabled = playerConnection.player.shuffleModeEnabled,
                    locked = effectiveLocked,
                    songCount = queueWindows.size,
                    durationMs = duration,
                    infiniteQueueEnabled = infiniteQueueEnabled,
                    background = background,
                    onBackground = MaterialTheme.colorScheme.onSurface,
                    onToggleLike = { playerConnection.service.toggleLike() },
                    onLockClick = { locked = !locked },
                    onMenuClick = {
                        menuState.show {
                            PlayerMenu(
                                mediaMetadata = mediaMetadata,
                                navController = navController,
                                playerBottomSheetState = playerBottomSheetState,
                                isQueueTrigger = true,
                                onRemoveFromQueue = {
                                    queueWindows.getOrNull(currentWindowIndex)?.let { window ->
                                        playerConnection.player.removeMediaItem(window.firstPeriodIndex)
                                    }
                                },
                                onShowDetailsDialog = {
                                    mediaMetadata?.id?.let { id ->
                                        bottomSheetPageState.show { ShowMediaInfo(id) }
                                    }
                                },
                                onDismiss = menuState::dismiss,
                            )
                        }
                    },
                    onClearQueue = {
                        if (!effectiveLocked) {
                            queueWindows
                                .filterIndexed { index, _ -> index != currentWindowIndex }
                                .reversed()
                                .forEach { window ->
                                    runCatching { playerConnection.player.removeMediaItem(window.firstPeriodIndex) }
                                }
                        }
                    },
                    onShuffleClick = {
                        playerConnection.player.shuffleModeEnabled = !playerConnection.player.shuffleModeEnabled
                    },
                    onRepeatClick = { playerConnection.player.toggleRepeatMode() },
                    onInfiniteQueueClick = {
                        infiniteQueueEnabled = !infiniteQueueEnabled
                        if (infiniteQueueEnabled) {
                            playerConnection.service.onInfiniteQueueEnabled()
                        } else {
                            playerConnection.service.onInfiniteQueueDisabled()
                        }
                    },
                    showPlaybackControls = !scrollingHeader,
                )

                if (!scrollingHeader && infiniteQueueEnabled) {
                    QueueRecommendationChips(
                        chips = chips.map { QueueChipRow(it.id, it.title, it.selected) },
                        guest = guest,
                        onChip = { id ->
                            chips.firstOrNull { it.id == id }?.let { chip ->
                                if (chip.selected) {
                                    chip.deselectEndpoint?.let { playerConnection.service.selectQueueChip(it) }
                                } else {
                                    playerConnection.service.selectQueueChip(chip.endpoint)
                                }
                            }
                        },
                    )
                }

                LazyColumn(
                    state = listState,
                    contentPadding =
                        PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = padding.calculateBottomPadding() + 32.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f).navigationBarsPadding(),
                ) {
                    if (scrollingHeader) {
                        item(key = "queue_header", contentType = "queue_header") {
                            Column {
                                QueuePlaybackControlsRow(
                                    shuffleEnabled = playerConnection.player.shuffleModeEnabled,
                                    repeatMode = repeatMode,
                                    infiniteQueueEnabled = infiniteQueueEnabled,
                                    onShuffleClick = {
                                        playerConnection.player.shuffleModeEnabled =
                                            !playerConnection.player.shuffleModeEnabled
                                    },
                                    onRepeatClick = { playerConnection.player.toggleRepeatMode() },
                                    onInfiniteQueueClick = {
                                        infiniteQueueEnabled = !infiniteQueueEnabled
                                        if (infiniteQueueEnabled) {
                                            playerConnection.service.onInfiniteQueueEnabled()
                                        } else {
                                            playerConnection.service.onInfiniteQueueDisabled()
                                        }
                                    },
                                )
                                if (infiniteQueueEnabled) {
                                    QueueRecommendationChips(
                                        chips = chips.map { QueueChipRow(it.id, it.title, it.selected) },
                                        guest = guest,
                                        onChip = { id ->
                                            chips.firstOrNull { it.id == id }?.let { chip ->
                                                if (chip.selected) {
                                                    chip.deselectEndpoint?.let {
                                                        playerConnection.service.selectQueueChip(it)
                                                    }
                                                } else {
                                                    playerConnection.service.selectQueueChip(chip.endpoint)
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(
                        entries,
                        key = { _, row -> row.id },
                        contentType = { _, row -> if (row.current) "queue_current" else "queue_song" },
                    ) { index, entry ->
                        ReorderableItem(
                            reorderable,
                            key = entry.id,
                            modifier = Modifier.padding(vertical = if (entry.current) 4.dp else 0.dp),
                        ) { dragging ->
                            val swipe = rememberSwipeToDismissBoxState(positionalThreshold = { it * 0.8f })
                            LaunchedEffect(swipe.currentValue) {
                                if (swipe.currentValue != SwipeToDismissBoxValue.Settled && !effectiveLocked) {
                                    queueWindows.getOrNull(index)?.let { window ->
                                        playerConnection.player.removeMediaItem(window.firstPeriodIndex)
                                    }
                                }
                            }
                            val handle =
                                Modifier.draggableHandle(
                                    enabled = !effectiveLocked,
                                    dragGestureDetector = QueueDragGestureDetector,
                                )
                            val previousId = entries.getOrNull(index - 1)?.id
                            val nextId = entries.getOrNull(index + 1)?.id
                            val groupIndex =
                                when {
                                    entry.current -> 0
                                    currentIndex < 0 || index < currentIndex -> index
                                    else -> index - currentIndex - 1
                                }
                            val groupCount =
                                when {
                                    entry.current -> 1
                                    currentIndex < 0 -> entries.size
                                    index < currentIndex -> currentIndex
                                    else -> entries.size - currentIndex - 1
                                }
                            SwipeToDismissBox(
                                state = swipe,
                                gesturesEnabled = !effectiveLocked && selectionCount == 0 && !reorderable.isAnyItemDragging,
                                backgroundContent = {
                                    if (swipe.dismissDirection != SwipeToDismissBoxValue.Settled) {
                                        Box(
                                            modifier =
                                                Modifier
                                                    .fillMaxSize()
                                                    .clip(MaterialTheme.shapes.large)
                                                    .background(MaterialTheme.colorScheme.errorContainer)
                                                    .padding(16.dp),
                                            contentAlignment =
                                                if (swipe.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                                                    Alignment.CenterStart
                                                } else {
                                                    Alignment.CenterEnd
                                                },
                                        ) {
                                            Icon(
                                                painterResource(R.drawable.delete),
                                                null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                        }
                                    }
                                },
                            ) {
                                QueueSongRow(
                                    entry = entry,
                                    index = groupIndex,
                                    count = groupCount,
                                    playing = isPlaying,
                                    liked = currentSong?.song?.liked == true,
                                    locked = effectiveLocked,
                                    selecting = selectionCount > 0,
                                    selected = selectedIds.contains(entry.id),
                                    dragging = dragging,
                                    pureBlack = pureBlack,
                                    loadArtwork = true,
                                    onPlay = { playerConnection.player.seekTo(index, 0L) },
                                    onSelect = {
                                        if (selectedIds.contains(entry.id)) {
                                            selectedIds.remove(entry.id)
                                        } else {
                                            selectedIds.add(entry.id)
                                        }
                                        selectionCount = selectedIds.size
                                    },
                                    onMenu = {
                                        val metadata = queueWindows.getOrNull(index)?.mediaItem?.metadata
                                        menuState.show {
                                            PlayerMenu(
                                                mediaMetadata = metadata,
                                                navController = navController,
                                                playerBottomSheetState = playerBottomSheetState,
                                                isQueueTrigger = true,
                                                onRemoveFromQueue = {
                                                    queueWindows.getOrNull(index)?.let { window ->
                                                        playerConnection.player.removeMediaItem(window.firstPeriodIndex)
                                                    }
                                                },
                                                onShowDetailsDialog = {
                                                    metadata?.id?.let { id ->
                                                        bottomSheetPageState.show { ShowMediaInfo(id) }
                                                    }
                                                },
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                                    onToggleLike = { playerConnection.service.toggleLike() },
                                    onMoveUp = {
                                        previousId?.let { id ->
                                            val target = queueWindows.indexOfFirst { it.uid.toString() == id }
                                            if (target >= 0) playerConnection.player.moveMediaItem(index, target)
                                        }
                                    },
                                    onMoveDown = {
                                        nextId?.let { id ->
                                            val target = queueWindows.indexOfFirst { it.uid.toString() == id }
                                            if (target >= 0) playerConnection.player.moveMediaItem(index, target)
                                        }
                                    },
                                    handle = handle,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val QueueDragGestureDetector =
    DragGestureDetector { onDragStart, onDragEnd, onDragCancel, onDrag ->
        detectDragGestures(
            orientationLock = Orientation.Vertical,
            shouldAwaitTouchSlop = { false },
            onDragStart = { _, change, _ -> onDragStart(change.position) },
            onDragEnd = { onDragEnd() },
            onDragCancel = onDragCancel,
            onDrag = onDrag,
        )
    }

@Immutable
internal data class QueueRowEntry(
    val id: String,
    val uid: String,
    val title: String,
    val artists: String,
    val duration: String,
    val artworkUrl: String?,
    val current: Boolean,
    val recommended: Boolean,
    val selected: Boolean,
)

@Immutable
internal data class QueueChipRow(
    val id: String,
    val title: String,
    val selected: Boolean,
)

@Composable
private fun QueueSongRow(
    entry: QueueRowEntry,
    index: Int,
    count: Int,
    playing: Boolean,
    liked: Boolean,
    locked: Boolean,
    selecting: Boolean,
    selected: Boolean,
    dragging: Boolean,
    pureBlack: Boolean,
    loadArtwork: Boolean,
    onPlay: () -> Unit,
    onSelect: () -> Unit,
    onMenu: () -> Unit,
    onToggleLike: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    handle: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val highlight = remember(colors.surface, colors.primaryContainer, colors.onPrimaryContainer) { colors.queueHighlight() }
    val target =
        when {
            dragging -> colors.surfaceContainerHighest
            entry.current -> highlight.container
            pureBlack -> colors.surface
            entry.recommended -> colors.surfaceContainer
            else -> colors.surfaceContainerLow
        }
    val container by animateColorAsState(target, MaterialTheme.motionScheme.fastEffectsSpec(), label = "QueueRowColor")
    val highlighted = entry.current && !dragging
    val content by
        animateColorAsState(
            if (highlighted) highlight.content else colors.onSurface,
            MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "QueueRowContentColor",
        )
    val secondaryContent by
        animateColorAsState(
            if (highlighted) highlight.content else colors.onSurfaceVariant,
            MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "QueueRowSecondaryContentColor",
        )

    val moveUp = stringResource(R.string.queue_move_up)
    val moveDown = stringResource(R.string.queue_move_down)
    val reorderDescription = stringResource(R.string.queue_reorder)
    val accessibility =
        remember(locked, onMoveUp, onMoveDown, moveUp, moveDown) {
            buildList {
                if (!locked) {
                    add(
                        CustomAccessibilityAction(moveUp) {
                            onMoveUp()
                            true
                        },
                    )
                    add(
                        CustomAccessibilityAction(moveDown) {
                            onMoveDown()
                            true
                        },
                    )
                }
            }
        }
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count)
    val defaultPadding = ListItemDefaults.ContentPadding
    val layoutDirection = LocalLayoutDirection.current
    val handleSpacing = defaultPadding.calculateStartPadding(layoutDirection) / 2
    val contentPadding =
        if (locked) {
            defaultPadding
        } else {
            PaddingValues(
                start = handleSpacing,
                top = defaultPadding.calculateTopPadding(),
                end = defaultPadding.calculateEndPadding(layoutDirection),
                bottom = defaultPadding.calculateBottomPadding(),
            )
        }

    SegmentedListItem(
        selected = selected,
        onClick = onPlay,
        onLongClick = onSelect,
        onLongClickLabel = stringResource(R.string.queue_select_song),
        shapes = shapes,
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = contentPadding,
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { customActions = accessibility },
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = container,
                contentColor = content,
                leadingContentColor = secondaryContent,
                trailingContentColor = secondaryContent,
                overlineContentColor = secondaryContent,
                supportingContentColor = secondaryContent,
            ),
        leadingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!locked) {
                    Box(
                        modifier =
                            handle
                                .size(48.dp)
                                .semantics { contentDescription = reorderDescription },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.drag_handle), null, Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(handleSpacing))
                }
                QueueArtwork(entry.artworkUrl, entry.current && locked, loadArtwork)
            }
        },
        overlineContent =
            if (entry.current) {
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painterResource(if (playing) R.drawable.play else R.drawable.pause),
                            null,
                            Modifier.size(16.dp),
                        )
                        Text(
                            stringResource(if (playing) R.string.playing_desc else R.string.together_playback_paused),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
            } else {
                null
            },
        supportingContent = {
            val metadata = remember(entry.artists, entry.duration) { joinByBullet(entry.artists, entry.duration) }
            Text(
                metadata,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selecting) {
                    Checkbox(checked = selected, onCheckedChange = { onSelect() })
                } else {
                    if (entry.current) {
                        IconButton(onClick = onToggleLike) {
                            Icon(
                                painterResource(if (liked) R.drawable.favorite else R.drawable.favorite_border),
                                stringResource(if (liked) R.string.action_remove_like else R.string.action_like),
                            )
                        }
                    }
                    IconButton(onClick = onMenu) {
                        Icon(painterResource(R.drawable.more_vert), stringResource(R.string.more_label))
                    }
                }
            }
        },
    ) {
        Text(
            entry.title,
            style = if (entry.current) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (entry.current) FontWeight.Bold else FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Immutable
private data class QueueHighlight(val container: Color, val content: Color)

private fun ColorScheme.queueHighlight(): QueueHighlight {
    val darkTheme = surface.luminance() < MidToneLuminance
    val darkContainer = primaryContainer.luminance() < MidToneLuminance
    if (darkTheme == darkContainer) return QueueHighlight(primaryContainer, onPrimaryContainer)
    val hct = primaryContainer.toHct()
    return QueueHighlight(
        container = hct.withTone(if (darkTheme) 30.0 else 90.0).toColor(),
        content = hct.withTone(if (darkTheme) 90.0 else 10.0).toColor(),
    )
}

private const val MidToneLuminance = 0.18f

@Composable
private fun QueueArtwork(
    url: String?,
    current: Boolean,
    load: Boolean,
) {
    val context = LocalContext.current
    val size = if (current) 64.dp else 52.dp
    val pixels = with(LocalDensity.current) { size.roundToPx() }
    val request =
        remember(context, url, pixels, load) {
            ImageRequest.Builder(context).data(url.takeIf { load }).size(pixels).build()
        }
    AsyncImage(
        request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
            Modifier
                .size(size)
                .clip(if (current) MaterialTheme.shapes.large else MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}

@Composable
private fun QueueSelectionToolbar(
    count: Int,
    guest: Boolean,
    onClear: () -> Unit,
    onSelectAll: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            pluralStringResource(R.plurals.n_selected, count, count),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        HorizontalFloatingToolbar(
            expanded = true,
            floatingActionButton = {
                FloatingToolbarDefaults.VibrantFloatingActionButton(onClick = onClear) {
                    Icon(painterResource(R.drawable.close), stringResource(R.string.close))
                }
            },
        ) {
            IconButton(onClick = onSelectAll) {
                Icon(painterResource(R.drawable.select_all), stringResource(R.string.queue_select_all))
            }
            IconButton(
                onClick = onRemove,
                enabled = !guest,
            ) {
                Icon(painterResource(R.drawable.delete), stringResource(R.string.delete))
            }
        }
    }
}
