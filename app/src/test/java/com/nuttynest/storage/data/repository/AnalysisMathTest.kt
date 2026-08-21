package com.nuttynest.storage.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalysisMathTest {
    @Test
    fun hammingDistance_countsDifferentPerceptualHashBits() {
        assertEquals(0, hammingDistance(0b1010, 0b1010))
        assertEquals(2, hammingDistance(0b1010, 0b0011))
        assertEquals(64, hammingDistance(0L, -1L))
    }

    @Test
    fun normalizedHistogramDistance_isScaleIndependentAndBounded() {
        assertEquals(0.0, normalizedHistogramDistance(intArrayOf(1, 2), intArrayOf(10, 20)), 0.0001)
        assertEquals(1.0, normalizedHistogramDistance(intArrayOf(3, 0), intArrayOf(0, 9)), 0.0001)
    }

    @Test
    fun keepBothName_preservesExtensionAndFindsFirstFreeSuffix() {
        val occupied = setOf("photo.jpg", "photo (1).jpg", "photo (2).jpg")
        assertEquals("photo (3).jpg", keepBothName("photo.jpg", occupied::contains))
        assertEquals("Archive (1)", keepBothName("Archive") { false })
    }
}
