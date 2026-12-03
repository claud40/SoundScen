package com.soundscene.app.domain.download

import com.soundscene.app.domain.model.MediaCategory

/**
 * Platform-agnostic query describing recognised media for download platform lookup.
 */
data class DownloadMediaQuery(
    val title: String,
    val subtitle: String,
    val category: MediaCategory,
    val releaseYear: String? = null,
    val externalId: String? = null
)

/**
 * Result of checking installation, connectivity, and availability on a download platform.
 * Never fabricates availability when a platform lacks a verification endpoint.
 */
sealed interface DownloadAvailabilityState {
    val platformId: String
    val platformName: String

    data class Checking(
        override val platformId: String,
        override val platformName: String
    ) : DownloadAvailabilityState

    data class VerifiedAvailable(
        override val platformId: String,
        override val platformName: String,
        val statusMessage: String,
        val authorizedNote: String
    ) : DownloadAvailabilityState

    data class VerificationUnsupported(
        override val platformId: String,
        override val platformName: String,
        val explanation: String,
        val canLaunchApp: Boolean
    ) : DownloadAvailabilityState

    data class Unavailable(
        override val platformId: String,
        override val platformName: String,
        val message: String
    ) : DownloadAvailabilityState

    data class AppNotInstalled(
        override val platformId: String,
        override val platformName: String,
        val message: String,
        val officialInstallUrl: String
    ) : DownloadAvailabilityState

    data class Offline(
        override val platformId: String,
        override val platformName: String,
        val message: String
    ) : DownloadAvailabilityState

    data class Error(
        override val platformId: String,
        override val platformName: String,
        val message: String
    ) : DownloadAvailabilityState
}

/**
 * Result returned after attempting to open a download platform or official install source.
 */
sealed interface DownloadLaunchOutcome {
    data class Opened(val message: String) : DownloadLaunchOutcome
    data class Failed(val message: String) : DownloadLaunchOutcome
}

/**
 * Extensible contract for download platform integrations (initially VidMate).
 * Additional platforms can be registered via Hilt multibinding without modifying UI screens.
 */
interface DownloadPlatformProvider {
    val platformId: String
    val displayName: String
    val primaryActionLabel: String
    val installActionLabel: String
    val officialInstallUrl: String

    fun isInstalled(): Boolean

    suspend fun checkAvailability(query: DownloadMediaQuery): DownloadAvailabilityState

    suspend fun launchDownload(query: DownloadMediaQuery): DownloadLaunchOutcome

    fun openOfficialInstallPage(): DownloadLaunchOutcome
}

/**
 * Coordinates one or more registered DownloadPlatformProviders for the UI layer.
 */
interface DownloadIntegrationManager {
    fun supportedPlatforms(): List<DownloadPlatformProvider>

    suspend fun checkAvailability(
        platformId: String,
        query: DownloadMediaQuery
    ): DownloadAvailabilityState

    suspend fun launchPlatform(
        platformId: String,
        query: DownloadMediaQuery
    ): DownloadLaunchOutcome

    fun openOfficialInstallPage(platformId: String): DownloadLaunchOutcome
}
