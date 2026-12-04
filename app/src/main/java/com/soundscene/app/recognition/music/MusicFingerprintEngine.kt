package com.soundscene.app.recognition.music

import com.soundscene.app.domain.model.MusicTrack

sealed interface MusicMatchOutcome {
    data class Matched(val track: MusicTrack) : MusicMatchOutcome
    data class NoMatch(val reason: String) : MusicMatchOutcome
    data class ProviderNotConfigured(val reason: String) : MusicMatchOutcome
    data class Failed(val error: String, val isNetworkError: Boolean = false) : MusicMatchOutcome
}

/**
 * Replaceable acoustic fingerprinting engine contract so SoundScene can swap
 * or upgrade recognition providers without changing UI or repository callers.
 */
interface MusicFingerprintEngine {
    suspend fun recognizeFromMicrophone(
        onListeningProgress: (elapsedSeconds: Int, amplitude: Float) -> Unit,
        onUploadingForMatch: () -> Unit
    ): MusicMatchOutcome
}
