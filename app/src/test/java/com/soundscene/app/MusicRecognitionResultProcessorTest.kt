package com.soundscene.app

import com.soundscene.app.data.remote.dto.ExternalLinkDto
import com.soundscene.app.data.remote.dto.MusicRecognitionResponseDto
import com.soundscene.app.data.remote.dto.MusicTrackDto
import com.soundscene.app.recognition.music.MusicMatchOutcome
import com.soundscene.app.recognition.music.MusicRecognitionResultProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicRecognitionResultProcessorTest {

    private val processor = MusicRecognitionResultProcessor()

    @Test
    fun `process returns Matched and strips unsafe non-https URLs`() {
        val response = MusicRecognitionResponseDto(
            status = "matched",
            configured = true,
            provider = "audd",
            confidence = "CONFIRMED",
            track = MusicTrackDto(
                id = "audd_1",
                title = "Midnight Echoes",
                artist = "Vespera",
                artworkUrl = "http://insecure.example.com/art.jpg",
                externalLinks = listOf(
                    ExternalLinkDto("Spotify", "https://open.spotify.com/track/123"),
                    ExternalLinkDto("BadLink", "javascript:alert(1)")
                ),
                isrc = "USXX12500001"
            )
        )

        val outcome = processor.process(response)
        assertTrue(outcome is MusicMatchOutcome.Matched)
        val matched = outcome as MusicMatchOutcome.Matched
        assertEquals("Midnight Echoes", matched.track.title)
        assertNull(matched.track.artworkUrl)
        assertEquals(1, matched.track.externalLinks.size)
        assertEquals("Spotify", matched.track.externalLinks.first().provider)
    }

    @Test
    fun `process returns NoMatch with Song Not Found message`() {
        val response = MusicRecognitionResponseDto(
            status = "not_found",
            configured = true,
            provider = "audd",
            message = "Song Not Found. Try again."
        )

        val outcome = processor.process(response)
        assertTrue(outcome is MusicMatchOutcome.NoMatch)
        assertEquals("Song Not Found. Try again.", (outcome as MusicMatchOutcome.NoMatch).reason)
    }

    @Test
    fun `process returns ProviderNotConfigured when backend has no credentials`() {
        val response = MusicRecognitionResponseDto(
            status = "not_configured",
            configured = false,
            message = "Configure AUDD_API_TOKEN or ACRCloud keys."
        )

        val outcome = processor.process(response)
        assertTrue(outcome is MusicMatchOutcome.ProviderNotConfigured)
    }
}
