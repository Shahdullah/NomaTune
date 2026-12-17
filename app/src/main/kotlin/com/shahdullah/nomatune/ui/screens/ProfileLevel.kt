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

/**
 * XP, level, tier, play-qualification and badge-threshold math for the Pilot
 * card — plain Kotlin with no Android or Compose dependencies so unit tests
 * can cover every rule (B8/B9).
 */
object ProfileLevel {
    const val XP_PER_QUALIFIED_PLAY = 10
    const val XP_PER_LEVEL = 100

    /** XP granted for N qualified plays. */
    fun xpForPlays(qualifiedPlays: Int): Int = qualifiedPlays * XP_PER_QUALIFIED_PLAY

    /** Level curve stays `1 + xp / 100`. */
    fun levelForXp(xp: Int): Int = 1 + xp / XP_PER_LEVEL

    fun tierForLevel(level: Int): Tier =
        when {
            level >= 50 -> Tier.PLATINUM
            level >= 30 -> Tier.GOLD
            level >= 10 -> Tier.SILVER
            else -> Tier.BRONZE
        }

    /**
     * A play earns XP only when it ran at least 30 seconds, or at least half
     * the song's length when the duration is known. Skips and accidental taps
     * give nothing.
     */
    fun isQualifiedPlay(playMs: Long, songDurationSeconds: Int): Boolean =
        playMs >= 30_000L ||
            (songDurationSeconds > 0 && playMs >= songDurationSeconds * 500L)

    /** Badge unlock threshold: current progress reaches the goal. */
    fun badgeUnlocked(current: Int, goal: Int): Boolean = current >= goal

    /**
     * Consecutive-day streak over local-day ordinals (`LocalDate.toEpochDay()`,
     * newest first). A day without a play today still counts through yesterday,
     * so the streak only breaks once a full day is missed.
     */
    fun currentStreakDays(playDaysDesc: List<Long>, todayEpochDay: Long): Int {
        var expected = todayEpochDay
        if (playDaysDesc.firstOrNull() != expected) expected -= 1
        var streak = 0
        for (day in playDaysDesc) {
            if (day != expected) break
            streak++
            expected--
        }
        return streak
    }
}

/** Card tier shown next to the level — driven by [ProfileLevel.tierForLevel]. */
enum class Tier { BRONZE, SILVER, GOLD, PLATINUM }
