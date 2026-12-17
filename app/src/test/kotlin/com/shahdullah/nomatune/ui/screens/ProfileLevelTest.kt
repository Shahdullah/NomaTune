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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pins the XP, level, tier and qualification maths that power the profile card. */
class ProfileLevelTest {
    @Test
    fun levelForXp_startsAtOneAndGrowsEvery100Xp() {
        assertEquals(1, ProfileLevel.levelForXp(0))
        assertEquals(1, ProfileLevel.levelForXp(99))
        assertEquals(2, ProfileLevel.levelForXp(100))
        assertEquals(2, ProfileLevel.levelForXp(199))
        assertEquals(51, ProfileLevel.levelForXp(5_000))
    }

    @Test
    fun tierForLevel_switchesAt10_30And50() {
        assertEquals(Tier.BRONZE, ProfileLevel.tierForLevel(1))
        assertEquals(Tier.BRONZE, ProfileLevel.tierForLevel(9))
        assertEquals(Tier.SILVER, ProfileLevel.tierForLevel(10))
        assertEquals(Tier.SILVER, ProfileLevel.tierForLevel(29))
        assertEquals(Tier.GOLD, ProfileLevel.tierForLevel(30))
        assertEquals(Tier.GOLD, ProfileLevel.tierForLevel(49))
        assertEquals(Tier.PLATINUM, ProfileLevel.tierForLevel(50))
        assertEquals(Tier.PLATINUM, ProfileLevel.tierForLevel(999))
    }

    @Test
    fun xpForPlays_isTenXpPerQualifiedPlay() {
        assertEquals(0, ProfileLevel.xpForPlays(0))
        assertEquals(10, ProfileLevel.xpForPlays(1))
        assertEquals(100, ProfileLevel.xpForPlays(10))
        assertEquals(1_000, ProfileLevel.xpForPlays(100))
    }

    @Test
    fun isQualifiedPlay_requires30sOrHalfTheSong() {
        // Below both rules — no XP.
        assertFalse(ProfileLevel.isQualifiedPlay(10_000, 200))
        assertFalse(ProfileLevel.isQualifiedPlay(29_999, 600))
        // The 30-second rule, independent of song length.
        assertTrue(ProfileLevel.isQualifiedPlay(30_000, 600))
        // Half-the-song rule for short songs (and even exact half counts).
        assertTrue(ProfileLevel.isQualifiedPlay(20_000, 30))
        assertTrue(ProfileLevel.isQualifiedPlay(15_000, 30))
        assertFalse(ProfileLevel.isQualifiedPlay(14_999, 30))
        // Unknown duration: only the 30-second rule can qualify.
        assertTrue(ProfileLevel.isQualifiedPlay(45_000, -1))
        assertFalse(ProfileLevel.isQualifiedPlay(25_000, -1))
        assertFalse(ProfileLevel.isQualifiedPlay(25_000, 0))
    }

    @Test
    fun badgeUnlocked_isCurrentAtOrPastGoal() {
        assertFalse(ProfileLevel.badgeUnlocked(0, 1))
        assertTrue(ProfileLevel.badgeUnlocked(1, 1))
        assertFalse(ProfileLevel.badgeUnlocked(99, 100))
        assertTrue(ProfileLevel.badgeUnlocked(100, 100))
        assertTrue(ProfileLevel.badgeUnlocked(250, 100))
    }

    @Test
    fun currentStreakDays_countsBackFromTodayOrYesterday() {
        val today = 20_000L
        // Nothing played yet today: yesterday keeps the streak alive.
        assertEquals(4, ProfileLevel.currentStreakDays(listOf(19_999L, 19_998L, 19_997L, 19_996L), today))
        // Played today and the days before it.
        assertEquals(3, ProfileLevel.currentStreakDays(listOf(today, today - 1, today - 2), today))
        // A gap breaks the streak even if older days exist.
        assertEquals(1, ProfileLevel.currentStreakDays(listOf(today, today - 2, today - 3), today))
        assertEquals(0, ProfileLevel.currentStreakDays(listOf(today - 5, today - 6), today))
        assertEquals(0, ProfileLevel.currentStreakDays(emptyList(), today))
    }
}
