package com.nuttynest.storage.feature.tidy

import org.junit.Assert.assertEquals
import org.junit.Test

class SimilarSelectionTest {
    private val selectable = setOf("photo-a", "photo-b", "photo-c")

    @Test
    fun partialSelection_selectAllSelectsEveryCandidate() {
        assertEquals(
            selectable,
            toggleAllSimilarSelection(setOf("photo-a"), selectable),
        )
    }

    @Test
    fun fullSelection_selectAllAgainClearsEveryCandidate() {
        assertEquals(
            emptySet<String>(),
            toggleAllSimilarSelection(selectable, selectable),
        )
    }

    @Test
    fun noCandidates_keepsCurrentSelectionStable() {
        assertEquals(
            setOf("existing"),
            toggleAllSimilarSelection(setOf("existing"), emptySet()),
        )
    }
}
