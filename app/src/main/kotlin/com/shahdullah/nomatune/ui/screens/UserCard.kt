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

import androidx.compose.animation.core.EaseInOutSine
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahdullah.nomatune.R

private val CardGradientStart = Color(0xFF5B2FD6)
private val CardGradientMid = Color(0xFF9B36C4)
private val CardGradientEnd = Color(0xFFD6417E)
private val XpFillColor = Color(0xFFFFE082)
private val LevelBadgeGold = Color(0xFFFFD54F)

private const val MaxYawDegrees = 16f
private const val MaxPitchDegrees = 13f

/**
 * Orion-style full-3D user card: gradient panel that continuously sways in 3D
 * (idle yaw/pitch) and tilts under the finger while dragged, with parallax
 * depth on the avatar row, badge trio, stats and a moving gloss highlight.
 * Stats come from the real account library so the numbers grow with use.
 */
@Composable
fun NomaTuneUserCard(
    displayName: String,
    playlistCount: Int,
    albumCount: Int,
    artistCount: Int,
    modifier: Modifier = Modifier,
) {
    val totalCount = playlistCount + albumCount + artistCount
    val totalScore = playlistCount * 12 + albumCount * 8 + artistCount * 6
    val level = 1 + totalScore / 60
    val xpInLevel = totalScore % 60
    val xpProgress by
        animateFloatAsState(
            targetValue = xpInLevel / 60f,
            animationSpec = tween(durationMillis = 900),
            label = "xpProgress",
        )

    // --- 3D interaction state -------------------------------------------------
    var dragging by remember { mutableStateOf(false) }
    var dragYaw by remember { mutableFloatStateOf(0f) }
    var dragPitch by remember { mutableFloatStateOf(0f) }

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

    // Idle sway so the card keeps moving in 3D even when untouched.
    val sway = rememberInfiniteTransition(label = "cardSway")
    val idleYaw by
        sway.animateFloat(
            initialValue = -7f,
            targetValue = 7f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 4600, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "idleYaw",
        )
    val idlePitch by
        sway.animateFloat(
            initialValue = -3.5f,
            targetValue = 3.5f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 6200, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "idlePitch",
        )

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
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
                        rotationY = idleYaw + dragRotY.value
                        rotationX = idlePitch + dragRotX.value
                        cameraDistance = 10f * density
                    }
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = CardGradientMid,
                        spotColor = CardGradientEnd,
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(CardGradientStart, CardGradientMid, CardGradientEnd),
                        ),
                    ),
        ) {
            // Gloss highlight that sweeps with the tilt (depth: floating above).
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            translationX = (idleYaw + dragRotY.value) * 7f * density
                            translationY = (idlePitch + dragRotX.value) * 4f * density
                        }
                        .background(
                            Brush.linearGradient(
                                colors =
                                    listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.11f),
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.05f),
                                        Color.Transparent,
                                    ),
                            ),
                        ),
            )

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                // Avatar row floats on the front plane (counter-parallax).
                                translationX = -(idleYaw + dragRotY.value) * 2.2f * density
                                translationY = -(idlePitch + dragRotX.value) * 1.8f * density
                            },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Avatar with gold level badge
                    Box {
                        Image(
                            painter = painterResource(R.drawable.nt_user_avatar),
                            contentDescription = null,
                            modifier =
                                Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .border(width = 2.dp, color = Color.White.copy(alpha = 0.9f), shape = CircleShape),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 3.dp, y = 3.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(LevelBadgeGold)
                                    .border(width = 1.5.dp, color = Color(0xFF6B4A00), shape = CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "LV",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF4A3200),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Text(
                            text = stringResource(R.string.user_card_tagline),
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                    // Badge collection — deepest plane, counter-parallax.
                    Row(
                        modifier =
                            Modifier.graphicsLayer {
                                translationX = (idleYaw + dragRotY.value) * 3.4f * density
                                translationY = (idlePitch + dragRotX.value) * 2.6f * density
                            },
                        horizontalArrangement = Arrangement.spacedBy((-6).dp),
                    ) {
                        listOf(
                            Color(0xFFFFD54F),
                            Color(0xFFFF80AB),
                            Color(0xFF80D8FF),
                        ).forEach { badgeColor ->
                            Box(
                                modifier =
                                    Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor.copy(alpha = 0.22f))
                                        .border(width = 1.5.dp, color = badgeColor, shape = CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "々",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.user_card_level, level),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = stringResource(R.string.user_card_xp, xpInLevel),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { xpProgress },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(5.dp)),
                    color = XpFillColor,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    drawStopIndicator = {},
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                // Stats sit slightly behind the front plane.
                                translationX = (idleYaw + dragRotY.value) * 1.4f * density
                                translationY = (idlePitch + dragRotX.value) * 1.2f * density
                            },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UserStatTile(
                        label = stringResource(R.string.user_card_playlists),
                        value = playlistCount,
                        modifier = Modifier.weight(1f),
                    )
                    UserStatTile(
                        label = stringResource(R.string.user_card_albums),
                        value = albumCount,
                        modifier = Modifier.weight(1f),
                    )
                    UserStatTile(
                        label = stringResource(R.string.user_card_artists),
                        value = artistCount,
                        modifier = Modifier.weight(1f),
                    )
                    UserStatTile(
                        label = stringResource(R.string.user_card_total),
                        value = totalCount,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun UserStatTile(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value.toString(),
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}
