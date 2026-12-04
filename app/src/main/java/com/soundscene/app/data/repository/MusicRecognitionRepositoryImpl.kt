package com.soundscene.app.data.repository

import com.soundscene.app.data.local.dao.RecognisedMusicDao
import com.soundscene.app.data.remote.api.SoundSceneBackendApi
import com.soundscene.app.domain.model.MusicTrack
import com.soundscene.app.domain.repository.MusicIdentificationState
import com.soundscene.app.domain.repository.MusicRecognitionRepository
import com.soundscene.app.recognition.music.MusicFingerprintEngine
import com.soundscene.app.recognition.music.MusicMatchOutcome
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
    private val fingerprintEngine: MusicFingerprintEngine,
    private val backendApi: SoundSceneBackendApi,
    private val musicDao: RecognisedMusicDao,
    private val discoveryHistoryRepository: DiscoveryHistoryRepositoryImpl
) : MusicRecognitionRepository {

    private var activeJob: Job? = null

    override fun identifyMusic(): Flow<MusicIdentificationState> = channelFlow {
        activeJob?.cancel()
        val job = launch(Dispatchers.IO) {
            send(MusicIdentificationState.Listening(elapsedSeconds = 0, amplitudeLevel = 0.1f))

            val outcome = fingerprintEngine.recognizeFromMicrophone(
                onListeningProgress = { elapsed, amp ->
                    trySend(MusicIdentificationState.Listening(elapsed, amp))
                },
                onUploadingForMatch = {
                    trySend(MusicIdentificationState.Matching)
                }
            )

            when (outcome) {
                is MusicMatchOutcome.Matched -> {
                    discoveryHistoryRepository.saveMusicDiscovery(outcome.track)
                    send(MusicIdentificationState.Matched(outcome.track))
                }
                is MusicMatchOutcome.NoMatch -> {
                    send(MusicIdentificationState.NoMatch(outcome.reason))
                }
                is MusicMatchOutcome.ProviderNotConfigured -> {
                    send(
                        MusicIdentificationState.ConfigurationRequired(
                            reason = outcome.reason,
                            setupGuidePath = "docs/API_CONFIGURATION.md"
                        )
                    )
                }
                is MusicMatchOutcome.Failed -> {
                    send(
                        MusicIdentificationState.Error(
                            message = outcome.error,
                            isNetworkError = outcome.isNetworkError
                        )
                    )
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
