package com.soundscene.app

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.soundscene.app.utils.PermissionHelper
import com.soundscene.app.utils.PermissionStatus
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionHelperTest {

    @After
    fun tearDown() {
        unmockkStatic(ContextCompat::class)
    }

    @Test
    fun `evaluateStatus returns GRANTED when permission is granted`() {
        val context = mockk<Context>(relaxed = true)
        mockkStatic(ContextCompat::class)
        every {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO)
        } returns PackageManager.PERMISSION_GRANTED

        val status = PermissionHelper.evaluateStatus(
            context,
            android.Manifest.permission.RECORD_AUDIO,
            hasRequestedBefore = false
        )
        assertEquals(PermissionStatus.GRANTED, status)
    }

    @Test
    fun `evaluateStatus returns PERMANENTLY_DENIED when previously requested and no rationale`() {
        val context = mockk<Context>(relaxed = true)
        mockkStatic(ContextCompat::class)
        every {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA)
        } returns PackageManager.PERMISSION_DENIED

        val status = PermissionHelper.evaluateStatus(
            context,
            android.Manifest.permission.CAMERA,
            hasRequestedBefore = true
        )
        assertEquals(PermissionStatus.PERMANENTLY_DENIED, status)
    }
}
