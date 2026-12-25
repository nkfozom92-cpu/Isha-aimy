package com.example.device

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.MediaStore
import android.provider.Settings

sealed class LaunchResult {
    data class Launched(val appName: String) : LaunchResult()
    data class NotFound(val query: String) : LaunchResult()
}

class AppLauncher(private val context: Context) {

    private val knownPackages = mapOf(
        "youtube" to "com.google.android.youtube",
        "yt" to "com.google.android.youtube",
        "whatsapp" to "com.whatsapp",
        "chrome" to "com.android.chrome",
        "browser" to "com.android.chrome",
        "maps" to "com.google.android.apps.maps",
        "google maps" to "com.google.android.apps.maps",
        "gmail" to "com.google.android.gm",
        "spotify" to "com.spotify.music",
        "instagram" to "com.instagram.android",
        "telegram" to "org.telegram.messenger",
        "play store" to "com.android.vending",
        "clock" to "com.google.android.deskclock",
        "calendar" to "com.google.android.calendar",
        "calculator" to "com.google.android.calculator",
        "photos" to "com.google.android.apps.photos"
    )

    fun launch(targetName: String): LaunchResult {
        val cleaned = targetName.trim()
        if (cleaned.isEmpty()) return LaunchResult.NotFound(targetName)
        val lower = cleaned.lowercase()

        // System intents
        when {
            lower == "settings" || lower == "setting" -> {
                val intent = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                return startIntent(intent, "Settings")
            }
            lower == "camera" -> {
                val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                return startIntent(intent, "Camera")
            }
        }

        val pm = context.packageManager

        // Direct known package lookup
        knownPackages[lower]?.let { pkg ->
            pm.getLaunchIntentForPackage(pkg)?.let { intent ->
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return startIntent(intent, cleaned)
            }
        }

        // Dynamic search across installed launcher apps
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val match = resolveInfos.firstOrNull { info ->
            val label = info.loadLabel(pm)?.toString().orEmpty().lowercase()
            label == lower || label.contains(lower) || lower.contains(label)
        }
        if (match != null) {
            val pkg = match.activityInfo.packageName
            val appLabel = match.loadLabel(pm)?.toString().orEmpty().ifBlank { cleaned }
            pm.getLaunchIntentForPackage(pkg)?.let { intent ->
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return startIntent(intent, appLabel)
            }
        }

        return LaunchResult.NotFound(cleaned)
    }

    private fun startIntent(intent: Intent, displayName: String): LaunchResult {
        return runCatching {
            context.startActivity(intent)
            LaunchResult.Launched(displayName)
        }.getOrElse {
            LaunchResult.NotFound(displayName)
        }
    }
}
