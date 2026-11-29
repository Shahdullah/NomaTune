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

package com.shahdullah.nomatune.extensions

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueUndoTest {
    @Test
    fun buildRestoredShuffleOrderIndices_preservesQueueSequence() {
        val originalShuffleOrder = listOf(4, 1, 3, 0, 2)
        val restored = buildRestoredShuffleOrderIndices(originalShuffleOrder)

        assertArrayEquals(intArrayOf(4, 1, 3, 0, 2), restored)
        assertEquals(5, restored.size)
    }

    @Test
    fun buildRestoredShuffleOrderIndices_handlesEmptyList() {
        val restored = buildRestoredShuffleOrderIndices(emptyList())

        assertArrayEquals(intArrayOf(), restored)
        assertEquals(0, restored.size)
    }

    @Test
    fun queueUndo_restoresSingleItemOrder_withoutReShuffling() {
        val originalQueueTimelineIndices = listOf(3, 0, 2, 1)
        val removedTimelineIndex = 0
        val remainingQueue = originalQueueTimelineIndices.filter { it != removedTimelineIndex }
        assertEquals(listOf(3, 2, 1), remainingQueue)

        val restoredOrder = buildRestoredShuffleOrderIndices(originalQueueTimelineIndices)
        assertArrayEquals(intArrayOf(3, 0, 2, 1), restoredOrder)
    }

    @Test
    fun queueUndo_restoresMultipleItemsOrder_withoutReShuffling() {
        val originalQueueTimelineIndices = listOf(5, 2, 0, 4, 1, 3)
        val removedIndices = setOf(2, 4)
        val remainingQueue = originalQueueTimelineIndices.filter { it !in removedIndices }
        assertEquals(listOf(5, 0, 1, 3), remainingQueue)

        val restoredOrder = buildRestoredShuffleOrderIndices(originalQueueTimelineIndices)
        assertArrayEquals(intArrayOf(5, 2, 0, 4, 1, 3), restoredOrder)
    }
}
