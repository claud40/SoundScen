package com.soundscene.app.recognition.music

import com.soundscene.app.domain.model.ExternalListenLink
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.model.RecognitionConfidence
import com.soundscene.app.recognition.audio.AudioSampleRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ShazamMatchOutcome {
    data class Matched(val track: MusicTrack) : ShazamMatchOutcome
    data class NoMatch(val reason: String) : ShazamMatchOutcome
    data class SdkUnavailable(val reason: String) : ShazamMatchOutcome
    data class Failed(val error: String) : ShazamMatchOutcome
}

/**
 * Isolated integration boundary for the Apple ShazamKit Android SDK.
 *
 * Because ShazamKit Android SDK is distributed as a private Apple Developer AAR
 * (`app/libs/shazamkit-android-*.aar`) and requires a signed Apple MusicKit Developer Token,
 * this bridge detects SDK availability cleanly at runtime without breaking Gradle compilation
 * when the AAR is not yet installed.
 *
 * See `docs/SHAZAMKIT_SETUP.md` for full setup instructions.
 */
@Singleton
class ShazamKitBridge @Inject constructor(
    private val audioSampleRecorder: AudioSampleRecorder
) {
    val isSdkPresentOnClasspath: Boolean
        get() = runCatching {
            Class.forName("com.shazam.shazamkit.ShazamKit")
            true
        }.getOrDefault(false)

    suspend fun recognizeWithShazamKit(
        developerToken: String?,
        onListeningProgress: (elapsedSeconds: Int, amplitude: Float) -> Unit
    ): ShazamMatchOutcome = withContext(Dispatchers.IO) {
        if (!isSdkPresentOnClasspath) {
            return@withContext ShazamMatchOutcome.SdkUnavailable(
                "ShazamKit Android SDK (.aar) is not installed in app/libs/. " +
                    "Follow docs/SHAZAMKIT_SETUP.md to add the official Apple ShazamKit AAR."
            )
        }

        if (developerToken.isNullOrBlank()) {
            return@withContext ShazamMatchOutcome.SdkUnavailable(
                "ShazamKit developer token is not configured on the SoundScene backend. " +
                    "Set APPLE_DEVELOPER_TOKEN or ShazamKit ES256 key credentials in backend/.env."
            )
        }

        // Capture 10 seconds of 44.1kHz mono PCM audio for ShazamKit signature matching.
        val wavClip = runCatching {
            audioSampleRecorder.captureWavClip(
                durationSeconds = 10,
                sampleRate = 44100,
                onProgress = onListeningProgress
            )
        }.getOrElse { err ->
            return@withContext ShazamMatchOutcome.Failed(
                err.message ?: "Failed to capture microphone audio."
            )
        }

        if (wavClip.size <= 44) {
            return@withContext ShazamMatchOutcome.Failed("Captured audio sample was empty.")
        }

        // Invoke ShazamKit SDK via reflection when AAR is present so this class compiles
        // cleanly regardless of whether the proprietary AAR has been dropped into app/libs/.
        return@withContext invokeShazamKitReflection(developerToken, wavClip)
    }

    private fun invokeShazamKitReflection(
        developerToken: String,
        wavAudio: ByteArray
    ): ShazamMatchOutcome {
        return try {
            val shazamKitClass = Class.forName("com.shazam.shazamkit.ShazamKit")
            val tokenProviderClass = Class.forName("com.shazam.shazamkit.DeveloperTokenProvider")
            val tokenClass = Class.forName("com.shazam.shazamkit.DeveloperToken")
            val tokenCtor = tokenClass.getConstructor(String::class.java)
            val devTokenObj = tokenCtor.newInstance(developerToken)

            val providerProxy = java.lang.reflect.Proxy.newProxyInstance(
                tokenProviderClass.classLoader,
                arrayOf(tokenProviderClass)
            ) { _, method, _ ->
                if (method.name == "provideDeveloperToken") devTokenObj else null
            }

            val createCatalog = shazamKitClass.getMethod("createShazamCatalog", tokenProviderClass)
            val catalog = createCatalog.invoke(null, providerProxy)

            val catalogInterface = Class.forName("com.shazam.shazamkit.Catalog")
            val createSession = shazamKitClass.getMethod("createSession", catalogInterface)
            val session = createSession.invoke(null, catalog)

            // Signature generation from raw PCM bytes (skip 44-byte WAV header)
            val pcmOnly = wavAudio.copyOfRange(44, wavAudio.size)
            val sigGenMethod = shazamKitClass.getMethod("createSignatureGenerator", Class.forName("com.shazam.shazamkit.AudioSampleRateInHz"))
            val sampleRateEnum = Class.forName("com.shazam.shazamkit.AudioSampleRateInHz")
                .enumConstants?.firstOrNull { it.toString().contains("44100") }
                ?: return ShazamMatchOutcome.Failed("ShazamKit sample rate enum unavailable.")

            val generator = sigGenMethod.invoke(null, sampleRateEnum)
            val appendMethod = generator.javaClass.getMethod("append", ByteArray::class.java, Int::class.javaPrimitiveType, Long::class.javaPrimitiveType)
            appendMethod.invoke(generator, pcmOnly, pcmOnly.size, 0L)
            val signature = generator.javaClass.getMethod("generateSignature").invoke(generator)

            val matchMethod = session.javaClass.getMethod("match", Class.forName("com.shazam.shazamkit.Signature"))
            val resultObj = matchMethod.invoke(session, signature)
            val resultName = resultObj?.javaClass?.simpleName.orEmpty()

            if (resultName.contains("Match")) {
                val matchedItemsField = resultObj.javaClass.getMethod("getMatchedMediaItems").invoke(resultObj) as? List<*>
                val first = matchedItemsField?.firstOrNull()
                if (first != null) {
                    val title = runCatching { first.javaClass.getMethod("getTitle").invoke(first) as? String }.getOrNull() ?: "Unknown Track"
                    val artist = runCatching { first.javaClass.getMethod("getArtist").invoke(first) as? String }.getOrNull() ?: "Unknown Artist"
                    val artworkUrl = runCatching { first.javaClass.getMethod("getArtworkURL").invoke(first)?.toString() }.getOrNull()
                    val genres = runCatching { (first.javaClass.getMethod("getGenres").invoke(first) as? List<*>)?.joinToString(", ") }.getOrNull()
                    val shazamId = runCatching { first.javaClass.getMethod("getShazamID").invoke(first) as? String }.getOrNull() ?: UUID.randomUUID().toString()
                    val isrc = runCatching { first.javaClass.getMethod("getIsrc").invoke(first) as? String }.getOrNull()
                    val webUrl = runCatching { first.javaClass.getMethod("getWebURL").invoke(first)?.toString() }.getOrNull()
                    val appleMusicUrl = runCatching { first.javaClass.getMethod("getAppleMusicURL").invoke(first)?.toString() }.getOrNull()

                    val links = buildList {
                        if (!appleMusicUrl.isNullOrBlank()) add(ExternalListenLink("Apple Music", appleMusicUrl))
                        if (!webUrl.isNullOrBlank()) add(ExternalListenLink("Shazam", webUrl))
                    }
                    ShazamMatchOutcome.Matched(
                        MusicTrack(
                            id = "shazam_$shazamId",
                            title = title,
                            artist = artist,
                            artworkUrl = artworkUrl,
                            genre = genres,
                            externalLinks = links,
                            shazamIsrc = isrc,
                            confidence = RecognitionConfidence.CONFIRMED
                        )
                    )
                } else {
                    ShazamMatchOutcome.NoMatch("No matching track was found in the Shazam catalog.")
                }
            } else if (resultName.contains("NoMatch")) {
                ShazamMatchOutcome.NoMatch("No matching song detected. Try holding your phone closer to the audio source.")
            } else {
                ShazamMatchOutcome.Failed("ShazamKit returned an error during matching.")
            }
        } catch (t: Throwable) {
            ShazamMatchOutcome.Failed(t.cause?.message ?: t.message ?: "ShazamKit matching failed.")
        }
    }
}
