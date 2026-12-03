package com.soundscene.app.data.download

import com.soundscene.app.domain.download.DownloadAvailabilityState
import com.soundscene.app.domain.download.DownloadIntegrationManager
import com.soundscene.app.domain.download.DownloadLaunchOutcome
import com.soundscene.app.domain.download.DownloadMediaQuery
import com.soundscene.app.domain.download.DownloadPlatformProvider
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DownloadIntegrationManagerImpl @Inject constructor(
    private val providers: Set<@JvmSuppressWildcards DownloadPlatformProvider>
) : DownloadIntegrationManager {

    override fun supportedPlatforms(): List<DownloadPlatformProvider> {
        return providers.sortedBy { it.displayName }
    }

    override suspend fun checkAvailability(
        platformId: String,
        query: DownloadMediaQuery
    ): DownloadAvailabilityState {
        val provider = providers.firstOrNull { it.platformId == platformId }
            ?: return DownloadAvailabilityState.Error(
                platformId = platformId,
                platformName = platformId,
                message = "Download platform \"$platformId\" is not configured."
            )
        return provider.checkAvailability(query)
    }

    override suspend fun launchPlatform(
        platformId: String,
        query: DownloadMediaQuery
    ): DownloadLaunchOutcome {
        val provider = providers.firstOrNull { it.platformId == platformId }
            ?: return DownloadLaunchOutcome.Failed("Download platform \"$platformId\" is not configured.")
        return provider.launchDownload(query)
    }

    override fun openOfficialInstallPage(platformId: String): DownloadLaunchOutcome {
        val provider = providers.firstOrNull { it.platformId == platformId }
            ?: return DownloadLaunchOutcome.Failed("Download platform \"$platformId\" is not configured.")
        return provider.openOfficialInstallPage()
    }
}
