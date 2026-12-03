package com.soundscene.app.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

enum class PermissionStatus {
    GRANTED,
    SHOULD_SHOW_RATIONALE,
    DENIED_OR_FIRST_ASK,
    PERMANENTLY_DENIED
}

object PermissionHelper {
    fun evaluateStatus(
        context: Context,
        permission: String,
        hasRequestedBefore: Boolean
    ): PermissionStatus {
        val granted = ContextCompat.checkSelfPermission(
            context,
            permission
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) return PermissionStatus.GRANTED

        val activity = context.findActivity()
        val showRationale = activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)

        return when {
            showRationale -> PermissionStatus.SHOULD_SHOW_RATIONALE
            hasRequestedBefore -> PermissionStatus.PERMANENTLY_DENIED
            else -> PermissionStatus.DENIED_OR_FIRST_ASK
        }
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
