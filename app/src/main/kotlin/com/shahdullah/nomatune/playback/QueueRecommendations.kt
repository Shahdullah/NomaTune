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

package com.shahdullah.nomatune.playback

import com.shahdullah.nomatune.innertube.pages.QueueChip

data class QueueRecommendations(
    val chips: List<QueueChip> = emptyList(),
    val loading: Boolean = false,
    val pendingChipId: String? = null,
    val failed: Boolean = false,
) {
    internal fun acceptResponse(returnedChips: List<QueueChip>, requestedChipId: String? = null): QueueRecommendations {
        val available = returnedChips.ifEmpty { chips }
        val requested = chips.firstOrNull { it.id == requestedChipId }
        val updated = if (requested == null || returnedChips.any { it.selected }) {
            available
        } else {
            available.map { chip ->
                val matchesRequest = (chip.id == requested.id && chip.title == requested.title) ||
                    chip.endpoint == requested.endpoint
                chip.copy(selected = !requested.selected && matchesRequest)
            }
        }
        return QueueRecommendations(chips = updated)
    }
}
