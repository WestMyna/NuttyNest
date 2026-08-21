package com.nuttynest.storage.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretPinHasherTest {
    @Test
    fun validatesExactlySixAsciiDigits() {
        assertTrue(SecretPinHasher.validPin("012345".toCharArray()))
        assertFalse(SecretPinHasher.validPin("12345".toCharArray()))
        assertFalse(SecretPinHasher.validPin("12345a".toCharArray()))
    }

    @Test
    fun derivedVerifierMatchesOnlySamePinAndSalt() {
        val salt = ByteArray(16) { it.toByte() }
        val otherSalt = ByteArray(16) { (it + 1).toByte() }
        val expected = SecretPinHasher.derive("246810".toCharArray(), salt)
        val same = SecretPinHasher.derive("246810".toCharArray(), salt)
        val otherPin = SecretPinHasher.derive("135790".toCharArray(), salt)
        val otherSaltValue = SecretPinHasher.derive("246810".toCharArray(), otherSalt)

        assertTrue(SecretPinHasher.matches(expected, same))
        assertFalse(SecretPinHasher.matches(expected, otherPin))
        assertFalse(SecretPinHasher.matches(expected, otherSaltValue))

        listOf(expected, same, otherPin, otherSaltValue).forEach { it.fill(0) }
    }

    @Test
    fun hexRoundTripPreservesVerifierBytes() {
        val bytes = byteArrayOf(0, 1, 15, 16, 127, -1)
        val encoded = with(SecretPinHasher) { bytes.toHex() }
        val decoded = with(SecretPinHasher) { encoded.hexToBytes() }

        assertTrue(bytes.contentEquals(decoded))
    }
}
