package com.soundscene.app.utils

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Validates that external web links use HTTPS with a non-empty host before launching ACTION_VIEW,
 * blocking arbitrary scheme injection (e.g., file://, content://, intent://, javascript:).
 */
fun openSafeHttpsUrl(context: Context, rawUrl: String, newTask: Boolean = false): Boolean {
    val parsed = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull() ?: return false
    if (!parsed.scheme.equals("https", ignoreCase = true) || parsed.host.isNullOrBlank()) {
        return false
    }
    val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
        if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
