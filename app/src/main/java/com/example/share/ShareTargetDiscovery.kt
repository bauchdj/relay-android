package com.example.share

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ShareTargetApp(
    val packageName: String,
    val activityName: String,
    val appName: String,
    val activityLabel: String,
    val supportsMultiple: Boolean,
    val supportsVideo: Boolean,
    val supportsImage: Boolean,
    val isLikelyMessaging: Boolean
) {
    val uniqueKey: String
        get() = "$packageName/$activityName"
}

class ShareTargetDiscovery(private val context: Context) {

    private val iconCache = mutableMapOf<String, Drawable?>()

    private val preferredMessagingKeywords = listOf(
        "whatsapp", "telegram", "signal", "messenger", "orca", "mms",
        "messaging", "messages", "discord", "slack", "teams", "viber",
        "line", "wechat", "snapchat", "instagram", "twitter", "x.com",
        "threads", "bluesky", "gmail", "mail", "email", "drive", "photos",
        "keep", "notes"
    )

    suspend fun discoverShareTargets(): List<ShareTargetApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName

        val singleImage = querySendActivities(pm, Intent.ACTION_SEND, "image/*")
        val singleVideo = querySendActivities(pm, Intent.ACTION_SEND, "video/*")
        val multiImage = querySendActivities(pm, Intent.ACTION_SEND_MULTIPLE, "image/*")
        val multiVideo = querySendActivities(pm, Intent.ACTION_SEND_MULTIPLE, "video/*")

        val allEntries = linkedMapOf<String, MutableTargetBuilder>()

        fun merge(list: List<ResolveInfo>, isMulti: Boolean, isVideo: Boolean, isImage: Boolean) {
            list.forEach { info ->
                val activityInfo = info.activityInfo ?: return@forEach
                if (!activityInfo.exported) return@forEach
                if (activityInfo.packageName == selfPackage) return@forEach

                val key = "${activityInfo.packageName}/${activityInfo.name}"
                val builder = allEntries.getOrPut(key) {
                    val appLabel = try {
                        pm.getApplicationLabel(activityInfo.applicationInfo).toString()
                    } catch (_: Exception) {
                        activityInfo.packageName
                    }
                    val actLabel = try {
                        info.loadLabel(pm).toString()
                    } catch (_: Exception) {
                        appLabel
                    }
                    val lower = "${activityInfo.packageName} $appLabel $actLabel".lowercase()
                    val isLikelyChat = preferredMessagingKeywords.any { lower.contains(it) }
                    MutableTargetBuilder(
                        packageName = activityInfo.packageName,
                        activityName = activityInfo.name,
                        appName = appLabel.ifBlank { actLabel },
                        activityLabel = actLabel.ifBlank { appLabel },
                        isLikelyMessaging = isLikelyChat
                    )
                }
                if (isMulti) builder.supportsMultiple = true
                if (isVideo) builder.supportsVideo = true
                if (isImage) builder.supportsImage = true
            }
        }

        merge(singleImage, isMulti = false, isVideo = false, isImage = true)
        merge(singleVideo, isMulti = false, isVideo = true, isImage = false)
        merge(multiImage, isMulti = true, isVideo = false, isImage = true)
        merge(multiVideo, isMulti = true, isVideo = true, isImage = false)

        // Collapse redundant activities from the same app when the label matches exactly
        allEntries.values
            .map {
                ShareTargetApp(
                    packageName = it.packageName,
                    activityName = it.activityName,
                    appName = it.appName,
                    activityLabel = it.activityLabel,
                    supportsMultiple = it.supportsMultiple,
                    supportsVideo = it.supportsVideo,
                    supportsImage = it.supportsImage,
                    isLikelyMessaging = it.isLikelyMessaging
                )
            }
            .sortedWith(
                compareByDescending<ShareTargetApp> { it.isLikelyMessaging }
                    .thenByDescending { it.supportsMultiple }
                    .thenBy { it.appName.lowercase() }
                    .thenBy { it.activityLabel.lowercase() }
            )
    }

    fun loadAppIcon(packageName: String, activityName: String): Drawable? {
        val cacheKey = "$packageName/$activityName"
        if (iconCache.containsKey(cacheKey)) {
            return iconCache[cacheKey]
        }
        val pm = context.packageManager
        val drawable = try {
            val component = android.content.ComponentName(packageName, activityName)
            pm.getActivityIcon(component)
        } catch (_: Exception) {
            try {
                pm.getApplicationIcon(packageName)
            } catch (_: Exception) {
                null
            }
        }
        iconCache[cacheKey] = drawable
        return drawable
    }

    private fun querySendActivities(
        pm: PackageManager,
        action: String,
        mimeType: String
    ): List<ResolveInfo> {
        val intent = Intent(action).apply {
            type = mimeType
            addCategory(Intent.CATEGORY_DEFAULT)
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private class MutableTargetBuilder(
        val packageName: String,
        val activityName: String,
        val appName: String,
        val activityLabel: String,
        val isLikelyMessaging: Boolean,
        var supportsMultiple: Boolean = false,
        var supportsVideo: Boolean = false,
        var supportsImage: Boolean = false
    )
}
