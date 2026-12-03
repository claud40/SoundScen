package com.soundscene.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import com.soundscene.app.data.download.DownloadIntegrationManagerImpl
import com.soundscene.app.data.download.VidMateDownloadProvider
import com.soundscene.app.domain.download.DownloadAvailabilityState
import com.soundscene.app.domain.download.DownloadLaunchOutcome
import com.soundscene.app.domain.download.DownloadMediaQuery
import com.soundscene.app.domain.download.DownloadPlatformProvider
import com.soundscene.app.domain.model.MediaCategory
import com.soundscene.app.utils.NetworkMonitor
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadIntegrationTest {

    private val sampleQuery = DownloadMediaQuery(
        title = "Midnight Echoes",
        subtitle = "Vespera",
        category = MediaCategory.MUSIC,
        releaseYear = "2025",
        externalId = "track_1"
    )

    @Test
    fun `checkAvailability returns Offline when device has no internet connection`() = runTest {
        val context = mockk<Context>(relaxed = true)
        val networkMonitor = mockk<NetworkMonitor> {
            every { isOnline } returns flowOf(false)
        }
        val provider = VidMateDownloadProvider(context, networkMonitor)

        val result = provider.checkAvailability(sampleQuery)

        assertTrue(result is DownloadAvailabilityState.Offline)
    }

    @Test
    fun `checkAvailability returns AppNotInstalled when VidMate is missing`() = runTest {
        val pm = mockk<PackageManager>(relaxed = true) {
            every { getLaunchIntentForPackage(any()) } returns null
        }
        val context = mockk<Context>(relaxed = true) {
            every { packageManager } returns pm
        }
        val networkMonitor = mockk<NetworkMonitor> {
            every { isOnline } returns flowOf(true)
        }
        val provider = VidMateDownloadProvider(context, networkMonitor)

        val result = provider.checkAvailability(sampleQuery)

        assertTrue(result is DownloadAvailabilityState.AppNotInstalled)
        val missing = result as DownloadAvailabilityState.AppNotInstalled
        assertEquals("VidMate is not installed on your device.", missing.message)
        assertEquals(VidMateDownloadProvider.OFFICIAL_INSTALL_URL, missing.officialInstallUrl)
    }

    @Test
    fun `checkAvailability returns VerificationUnsupported instead of fabricating availability when VidMate is installed`() = runTest {
        val launchIntent = mockk<Intent>(relaxed = true)
        val pm = mockk<PackageManager>(relaxed = true) {
            @Suppress("DEPRECATION")
            every { getPackageInfo("com.nemo.vidmate", 0) } returns PackageInfo()
            every { getPackageInfo("com.nemo.vidmate", any<PackageManager.PackageInfoFlags>()) } returns PackageInfo()
            every { getLaunchIntentForPackage("com.nemo.vidmate") } returns launchIntent
        }
        val context = mockk<Context>(relaxed = true) {
            every { packageManager } returns pm
        }
        val networkMonitor = mockk<NetworkMonitor> {
            every { isOnline } returns flowOf(true)
        }
        val provider = VidMateDownloadProvider(context, networkMonitor)

        val result = provider.checkAvailability(sampleQuery)

        assertTrue(result is DownloadAvailabilityState.VerificationUnsupported)
    }

    @Test
    fun `manager cleanly supports multiple download platform providers`() = runTest {
        val secondaryProvider = object : DownloadPlatformProvider {
            override val platformId = "authorized_partner"
            override val displayName = "Authorized Partner"
            override val primaryActionLabel = "Download"
            override val installActionLabel = "Install"
            override val officialInstallUrl = "https://example.com"
            override fun isInstalled() = true
            override suspend fun checkAvailability(query: DownloadMediaQuery) =
                DownloadAvailabilityState.VerifiedAvailable(
                    platformId = platformId,
                    platformName = displayName,
                    statusMessage = "Available for authorized download",
                    authorizedNote = "Verified by rights holder."
                )
            override suspend fun launchDownload(query: DownloadMediaQuery) =
                DownloadLaunchOutcome.Opened("Opened partner")
            override fun openOfficialInstallPage() = DownloadLaunchOutcome.Opened("Install opened")
        }

        val context = mockk<Context>(relaxed = true)
        val networkMonitor = mockk<NetworkMonitor> { every { isOnline } returns flowOf(true) }
        val vidMate = VidMateDownloadProvider(context, networkMonitor)

        val manager = DownloadIntegrationManagerImpl(setOf(vidMate, secondaryProvider))
        val result = manager.checkAvailability("authorized_partner", sampleQuery)

        assertEquals(2, manager.supportedPlatforms().size)
        assertTrue(result is DownloadAvailabilityState.VerifiedAvailable)
    }
}
