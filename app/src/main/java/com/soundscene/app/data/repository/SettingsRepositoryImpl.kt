package com.soundscene.app.data.repository

import com.soundscene.app.data.local.UserPreferencesDataStore
import com.soundscene.app.domain.model.ThemeMode
import com.soundscene.app.domain.model.UserSettings
import com.soundscene.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val preferencesDataStore: UserPreferencesDataStore,
    private val firestoreSyncService: FirestoreSyncService
) : SettingsRepository {

    override val settings: Flow<UserSettings> = preferencesDataStore.settingsFlow

    override suspend fun setThemeMode(mode: ThemeMode) {
        preferencesDataStore.setThemeMode(mode)
        val current = preferencesDataStore.settingsFlow.first()
        if (current.cloudSyncEnabled) {
            firestoreSyncService.ensureUserProfile(mode, true)
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        preferencesDataStore.setOnboardingCompleted(completed)
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        preferencesDataStore.setNotificationsEnabled(enabled)
    }

    override suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        preferencesDataStore.setHapticFeedbackEnabled(enabled)
    }

    override suspend fun setCloudSyncEnabled(enabled: Boolean) {
        preferencesDataStore.setCloudSyncEnabled(enabled)
        val current = preferencesDataStore.settingsFlow.first()
        if (enabled) {
            firestoreSyncService.ensureUserProfile(current.themeMode, true)
        }
    }
}
