package com.haji2027.core.network.dto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrPayloadTest {

    @Test
    fun `createUriString formats correct hajj2027 pair URI`() {
        val uri = QrPayload.createUriString(
            tokenId = "tok_9f8c2e1b4a7d",
            targetUid = "usr_ayah_123"
        )
        assertEquals("hajj2027://pair?t=tok_9f8c2e1b4a7d&u=usr_ayah_123", uri)
    }

    @Test
    fun `toUriString on QrPayload returns matching string`() {
        val payload = QrPayload(tokenId = "tok_abc", targetUid = "usr_xyz")
        assertEquals("hajj2027://pair?t=tok_abc&u=usr_xyz", payload.toUriString())
    }

    @Test
    fun `parse extracts tokenId and targetUid successfully`() {
        val qrString = "hajj2027://pair?t=tok_9f8c2e1b4a7d&u=usr_ayah_123"
        val result = QrPayload.parse(qrString)

        assertTrue(result.isSuccess)
        val payload = result.getOrThrow()
        assertEquals("tok_9f8c2e1b4a7d", payload.tokenId)
        assertEquals("usr_ayah_123", payload.targetUid)
    }

    @Test
    fun `parse trims surrounding whitespace`() {
        val qrString = "   hajj2027://pair?t=tok_123&u=usr_456 \n  "
        val result = QrPayload.parse(qrString)

        assertTrue(result.isSuccess)
        assertEquals("tok_123", result.getOrThrow().tokenId)
        assertEquals("usr_456", result.getOrThrow().targetUid)
    }

    @Test
    fun `parse handles swapped query parameter order`() {
        val qrString = "hajj2027://pair?u=usr_ayah_123&t=tok_9f8c2e1b4a7d"
        val result = QrPayload.parse(qrString)

        assertTrue(result.isSuccess)
        val payload = result.getOrThrow()
        assertEquals("tok_9f8c2e1b4a7d", payload.tokenId)
        assertEquals("usr_ayah_123", payload.targetUid)
    }

    @Test
    fun `parse fails when scheme is not hajj2027`() {
        val invalidScheme = "https://pair?t=tok_123&u=usr_456"
        val result = QrPayload.parse(invalidScheme)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `parse fails when query parameters are missing`() {
        val missingParams = "hajj2027://pair"
        val result = QrPayload.parse(missingParams)

        assertTrue(result.isFailure)
    }

    @Test
    fun `parse fails when tokenId is missing`() {
        val missingToken = "hajj2027://pair?u=usr_ayah_123"
        val result = QrPayload.parse(missingToken)

        assertTrue(result.isFailure)
    }

    @Test
    fun `parse fails when targetUid is missing`() {
        val missingUser = "hajj2027://pair?t=tok_123"
        val result = QrPayload.parse(missingUser)

        assertTrue(result.isFailure)
    }

    @Test
    fun `createUriString and parse support optional GPS coordinates`() {
        val uri = QrPayload.createUriString(
            tokenId = "tok_gps_123",
            targetUid = "usr_istri_456",
            latitude = -6.2088,
            longitude = 106.8456,
            accuracyMeters = 8.5f
        )
        assertEquals("hajj2027://pair?t=tok_gps_123&u=usr_istri_456&lat=-6.2088&lng=106.8456&acc=8.5", uri)

        val result = QrPayload.parse(uri)
        assertTrue(result.isSuccess)
        val payload = result.getOrThrow()
        assertEquals("tok_gps_123", payload.tokenId)
        assertEquals("usr_istri_456", payload.targetUid)
        assertEquals(-6.2088, payload.latitude ?: 0.0, 0.0001)
        assertEquals(106.8456, payload.longitude ?: 0.0, 0.0001)
        assertEquals(8.5f, payload.accuracyMeters ?: 0f, 0.01f)
    }

    @Test
    fun `parse fails on null or blank input`() {
        assertTrue(QrPayload.parse(null).isFailure)
        assertTrue(QrPayload.parse("   ").isFailure)
    }
}
