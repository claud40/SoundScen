package com.soundscene.app.data.repository

import com.soundscene.app.data.local.dao.RecognisedMusicDao
import com.soundscene.app.data.remote.api.SoundSceneBackendApi
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.repository.MusicIdentificationState
import com.soundscene.app.domain.repository.MusicRecognitionRepository
import com.soundscene.app.recognition.music.ShazamKitBridge
import com.soundscene.app.recognition.music.ShazamMatchOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRecognitionRepositoryImpl @Inject constructor(
    private val shazamKitBridge: ShazamKitBridge,
    private val backendApi: SoundSceneBackendApi,
    private val musicDao: RecognisedMusicDao,
    private val discoveryHistoryRepository: DiscoveryHistoryRepositoryImpl
) : MusicRecognitionRepository {

    private var activeJob: Job? = null

    override val isShazamSdkAvailable: Boolean
        get() = shazamKitBridge.isShazamSdkAvailable

    override fun identifyMusic(): Flow<MusicIdentificationState> = channelFlow {
        activeJob?.cancel()
        val job = launch(Dispatchers.IO) {
            send(MusicIdentificationState.Listening(elapsedSeconds = 0, amplitudeLevel = 0.1f))

            if (!shazamKitBridge.isShazamSdkAvailable) {
                send(
                    MusicIdentificationState.ConfigurationRequired(
                        reason = "ShazamKit Android SDK (.aar) is required in app/libs/ for live audio fingerprinting.",
                        setupGuidePath = "docs/SHAZAMKIT_SETUP.md"
                    )
                )
                return@launch
            }

            val tokenResult = runCatching { backendApi.getShazamDeveloperToken() }
            val tokenDto = tokenResult.getOrNull()
            if (tokenResult.isFailure || tokenDto == null) {
                val errMsg = tokenResult.exceptionOrNull()?.toReadableNetworkError()
                    ?: "Could not reach backend to retrieve ShazamKit token."
                send(MusicIdentificationState.Error(errMsg, isNetworkError = true))
                return@launch
            }

            if (!tokenDto.configured || tokenDto.developerToken.isNullOrBlank()) {
                send(
                    MusicIdentificationState.ConfigurationRequired(
                        reason = tokenDto.message
                            ?: "Apple ShazamKit developer token is not configured on the backend.",
                        setupGuidePath = "docs/SHAZAMKIT_SETUP.md"
                    )
                )
                return@launch
            }

            val outcome = shazamKitBridge.recognizeWithShazamKit(
                developerToken = tokenDto.developerToken,
                onListeningProgress = { elapsed, amp ->
                    trySend(MusicIdentificationState.Listening(elapsed, amp))
                }
            )

            send(MusicIdentificationState.Matching)

            when (outcome) {
                is ShazamMatchOutcome.Matched -> {
                    discoveryHistoryRepository.saveMusicDiscovery(outcome.track)
                    send(MusicIdentificationState.Matched(outcome.track))
                }
                is ShazamMatchOutcome.NoMatch -> {
                    send(MusicIdentificationState.NoMatch(outcome.reason))
                }
                is ShazamMatchOutcome.SdkUnavailable -> {
                    send(
                        MusicIdentificationState.ConfigurationRequired(
                            reason = outcome.reason,
                            setupGuidePath = "docs/SHAZAMKIT_SETUP.md"
                        )
                    )
                }
                is ShazamMatchOutcome.Failed -> {
                    send(MusicIdentificationState.Error(outcome.error))
                }
            }
        }
        activeJob = job
        awaitClose { job.cancel() }
    }

    override suspend fun cancelIdentification() {
        activeJob?.cancel()
        activeJob = null
    }

    override suspend fun searchMusic(query: String): Result<List<MusicTrack>> =
        withContext(Dispatchers.IO) {
            runCatching {
                backendApi.searchMusic(query.trim()).results.map { it.toDomain() }
            }.recoverCatching { throw IllegalStateException(it.toReadableNetworkError(), it) }
        }

    override suspend fun getTrackById(id: String): MusicTrack? = withContext(Dispatchers.IO) {
        musicDao.getById(id)?.toMusicTrack()
    }
}
