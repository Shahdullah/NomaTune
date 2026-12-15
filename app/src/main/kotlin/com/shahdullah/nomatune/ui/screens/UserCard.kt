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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

/**
 * Orion-style gamified user card: gradient 3D panel with avatar, level badge,
 * XP bar, stats tiles and a small badge collection. Stats are derived from the
 * real home-screen content so the numbers move as the library grows.
 */
@Composable
fun NomaTuneUserCard(
    displayName: String,
    playlistCount: Int,
    favoriteCount: Int,
    recentCount: Int,
    quickCount: Int,
    modifier: Modifier = Modifier,
) {
    val totalScore = playlistCount * 12 + favoriteCount * 5 + recentCount * 3 + quickCount * 2
    val level = 1 + totalScore / 60
    val xpInLevel = totalScore % 60
    val xpProgress by
        animateFloatAsState(
            targetValue = xpInLevel / 60f,
            animationSpec = tween(durationMillis = 900),
            label = "xpProgress",
        )

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .shadow(
                    elevation = 10.dp,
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
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                // Badge collection
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UserStatTile(
                    label = stringResource(R.string.user_card_playlists),
                    value = playlistCount,
                    modifier = Modifier.weight(1f),
                )
                UserStatTile(
                    label = stringResource(R.string.user_card_favorites),
                    value = favoriteCount,
                    modifier = Modifier.weight(1f),
                )
                UserStatTile(
                    label = stringResource(R.string.user_card_recent),
                    value = recentCount,
                    modifier = Modifier.weight(1f),
                )
                UserStatTile(
                    label = stringResource(R.string.user_card_quick),
                    value = quickCount,
                    modifier = Modifier.weight(1f),
                )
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
