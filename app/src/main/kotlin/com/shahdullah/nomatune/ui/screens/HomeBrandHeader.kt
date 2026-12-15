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

import android.graphics.BitmapFactory
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahdullah.nomatune.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SymbolFrameCount = 24
private const val SymbolFrameIntervalMs = 55

/**
 * Decodes the pre-rendered rotating 3D symbol frames (produced from the
 * user's 3d-asset.html) once, off the main thread. Returns null while loading
 * or when the assets are missing so callers can fall back to plain text.
 */
@Composable
fun rememberSymbolFrames(): List<androidx.compose.ui.graphics.ImageBitmap>? {
    val context = LocalContext.current
    var frames by remember { mutableStateOf<List<androidx.compose.ui.graphics.ImageBitmap>?>(null) }
    LaunchedEffect(Unit) {
        frames =
            withContext(Dispatchers.IO) {
                (0 until SymbolFrameCount).mapNotNull { index ->
                    try {
                        context.assets
                            .open("symbol_frames/f%02d.webp".format(index))
                            .use { input -> BitmapFactory.decodeStream(input)?.asImageBitmap() }
                    } catch (_: Exception) {
                        null
                    }
                }.takeIf { it.isNotEmpty() }
            }
    }
    return frames
}

/**
 * The rotating polished-metal 々 symbol rendered from a sprite of pre-rendered
 * 3D frames, with a gentle floating bob. Falls back to a text glyph if the
 * frame assets are unavailable.
 */
@Composable
fun Symbol3D(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
) {
    val frames = rememberSymbolFrames()
    val transition = rememberInfiniteTransition(label = "symbol3d")
    val framePosition by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = SymbolFrameCount.toFloat(),
            animationSpec =
                infiniteRepeatable(
                    animation = tween(SymbolFrameCount * SymbolFrameIntervalMs, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "symbolFrame",
        )
    val bob by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(1500, easing = EaseInOutCubic),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "symbolBob",
        )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        if (frames != null) {
            val frame = frames[framePosition.toInt().coerceIn(0, frames.size - 1)]
            Image(
                bitmap = frame,
                contentDescription = stringResource(R.string.app_name),
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = -bob * 5.dp.toPx()
                            alpha = 0.92f + bob * 0.08f
                        },
            )
        } else {
            Text(
                text = "々",
                fontSize = (size.value * 0.62f).sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Home header: the 3D 々 symbol beside the NomaTune title. */
@Composable
fun HomeBrandHeader(modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Symbol3D(size = 56.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
