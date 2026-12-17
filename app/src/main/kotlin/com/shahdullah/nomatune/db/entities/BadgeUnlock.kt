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

package com.shahdullah.nomatune.db.entities

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A badge unlock is permanent: once earned it stays earned even if history is
 * cleared, a backup is restored, or thresholds change later.
 */
@Immutable
@Entity(tableName = "badge_unlock")
data class BadgeUnlock(
    @PrimaryKey val id: String,
    val unlockedAt: Long,
)
