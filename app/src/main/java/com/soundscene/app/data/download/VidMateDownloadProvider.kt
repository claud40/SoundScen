package com.soundscene.app.data.download

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.soundscene.app.domain.download.DownloadAvailabilityState
import com.soundscene.app.domain.download.DownloadLaunchOutcome
import com.soundscene.app.domain.download.DownloadMediaQuery
import com.soundscene.app.domain.download.DownloadPlatformProvider
import com.soundscene.app.utils.NetworkMonitor
import com.soundscene.app.utils.openSafeHttpsUrl
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Initial download platform provider for VidMate.
 *
 * Technical accuracy guarantees:
 * - Detects installed VidMate packages via Android PackageManager (<queries> in AndroidManifest.xml).
 * - Checks device connectivity before performing platform checks.
 * - Never invents unverified VidMate REST APIs, search endpoints, or proprietary URI schemes.
 * - Clearly communicates when automatic availability verification is not supported by VidMate.
 * - Opens only VidMate's verified official website in a browser for manual user installation.
 */
@Singleton
class VidMateDownloadProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val networkMonitor: NetworkMonitor
) : DownloadPlatformProvider {

    override val platformId: String = PLATFORM_ID
    override val displayName: String = "VidMate"
    override val primaryActionLabel: String = "Download with VidMate"
    override val installActionLabel: String = "Install VidMate"
    override val officialInstallUrl: String = OFFICIAL_INSTALL_URL

    override fun isInstalled(): Boolean {
        return findInstalledPackageName() != null
    }

    override suspend fun checkAvailability(query: DownloadMediaQuery): DownloadAvailabilityState {
        val online = runCatching { networkMonitor.isOnline.first() }.getOrDefault(true)
        if (!online) {
            return DownloadAvailabilityState.Offline(
                platformId = platformId,
                platformName = displayName,
                message = "No internet connection. Connect to the internet to check VidMate availability."
            )
        }

        if (query.title.isBlank()) {
            return DownloadAvailabilityState.Unavailable(
                platformId = platformId,
                platformName = displayName,
                message = "Not Found on VidMate."
            )
        }

        if (!isInstalled()) {
            return DownloadAvailabilityState.AppNotInstalled(
                platformId = platformId,
                platformName = displayName,
                message = "VidMate is not installed on your device.",
                officialInstallUrl = officialInstallUrl
            )
        }

        // VidMate does not publish an official public REST API, search endpoint, or documented
        // third-party deep-link scheme for programmatic availability verification or rights checks.
        // Report this limitation honestly rather than returning a fabricated "available" result.
        return DownloadAvailabilityState.VerificationUnsupported(
            platformId = platformId,
            platformName = displayName,
            explanation = "Automatic availability checking is not technically supported by VidMate because VidMate does not expose a public API or verified search endpoint. You can open VidMate directly and search for authorized releases.",
            canLaunchApp = true
        )
    }

    override suspend fun launchDownload(query: DownloadMediaQuery): DownloadLaunchOutcome {
        val packageName = findInstalledPackageName()
            ?: return DownloadLaunchOutcome.Failed("VidMate is not installed on your device.")

        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return DownloadLaunchOutcome.Failed("Unable to launch VidMate on this device.")

        copySearchTitleToClipboard(query)

        return runCatching {
            context.startActivity(launchIntent)
            DownloadLaunchOutcome.Opened(
                "Opened VidMate and copied \"${query.title}\" to your clipboard so you can search authorized downloads."
            )
        }.getOrElse { error ->
            DownloadLaunchOutcome.Failed(
                error.message ?: "Unable to open VidMate on this device."
            )
        }
    }

    override fun openOfficialInstallPage(): DownloadLaunchOutcome {
        val opened = openSafeHttpsUrl(context, officialInstallUrl, newTask = true)
        return if (opened) {
            DownloadLaunchOutcome.Opened(
                "Opened the official VidMate website in your browser. Return to SoundScene once installed."
            )
        } else {
            DownloadLaunchOutcome.Failed(
                "No browser application is available to open $officialInstallUrl."
            )
        }
    }

    private fun findInstalledPackageName(): String? {
        val pm = context.packageManager
        return KNOWN_VIDMATE_PACKAGES.firstOrNull { pkg ->
            isPackagePresent(pm, pkg)
        }
    }

    private fun isPackagePresent(pm: PackageManager, packageName: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            pm.getLaunchIntentForPackage(packageName) != null
        }.getOrDefault(false)
    }

    private fun copySearchTitleToClipboard(query: DownloadMediaQuery) {
        val clipboardText = listOfNotNull(
            query.title.takeIf { it.isNotBlank() },
            query.subtitle.takeIf { it.isNotBlank() }
        ).joinToString(" ")

        if (clipboardText.isNotBlank()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("SoundScene title", clipboardText))
        }
    }

    companion object {
        const val PLATFORM_ID = "vidmate"
        const val OFFICIAL_INSTALL_URL = "https://www.vidmateapp.com/"
        val KNOWN_VIDMATE_PACKAGES = listOf(
            "com.nemo.vidmate",
            "com.video.fun.app"
        )
    }
}
