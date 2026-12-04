package com.soundscene.app.recognition.music

import android.net.Uri
import com.soundscene.app.data.remote.dto.MusicRecognitionResponseDto
import com.soundscene.app.data.repository.parseConfidence
import com.soundscene.app.data.repository.toDomain
import com.soundscene.app.domain.model.RecognitionConfidence
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Normalizes and validates responses returned by the SoundScene music recognition backend
 * into clean domain models.
 */
@Singleton
class MusicRecognitionResultProcessor @Inject constructor() {

    fun process(response: MusicRecognitionResponseDto): MusicMatchOutcome {
        return when (response.status.lowercase()) {
            "not_configured" -> MusicMatchOutcome.ProviderNotConfigured(
                reason = response.message?.takeIf { it.isNotBlank() }
                    ?: "Music fingerprinting is not configured yet on the SoundScene backend. Set AUDD_API_TOKEN or ACRCloud credentials in backend/.env."
            )

            "not_found" -> MusicMatchOutcome.NoMatch(
                reason = response.message?.takeIf { it.isNotBlank() }
                    ?: "Song Not Found. Try holding your device closer to the audio source."
            )

            "matched" -> {
                val trackDto = response.track ?: return MusicMatchOutcome.NoMatch(
                    "Song Not Found. No track metadata was returned."
                )
                val confidence = parseConfidence(response.confidence).let { parsed ->
                    if (parsed == RecognitionConfidence.INCONCLUSIVE) RecognitionConfidence.CONFIRMED else parsed
                }
                val domainTrack = trackDto.toDomain().copy(
                    artworkUrl = sanitizeHttpsUrl(trackDto.artworkUrl),
                    externalLinks = trackDto.externalLinks.filter { link ->
                        sanitizeHttpsUrl(link.url) != null
                    },
                    confidence = confidence,
                    recognisedAtMillis = System.currentTimeMillis()
                )
                MusicMatchOutcome.Matched(domainTrack)
            }

            else -> MusicMatchOutcome.Failed(
                error = response.message?.takeIf { it.isNotBlank() }
                    ?: "Unexpected recognition status returned by the SoundScene backend."
            )
        }
    }

    private fun sanitizeHttpsUrl(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val parsed = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull() ?: return null
        return if (parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()) {
            parsed.toString()
        } else {
            null
        }
    }
}
