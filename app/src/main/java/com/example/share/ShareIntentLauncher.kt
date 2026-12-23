package com.example.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import com.example.data.db.BatchMediaItemEntity
import com.example.data.media.MediaStager
import java.io.File

data class IncomingSharePayload(
    val uris: List<Uri>,
    val caption: String
)

sealed interface ShareLaunchResult {
    data object LaunchedTarget : ShareLaunchResult
    data object OpenedChooserFallback : ShareLaunchResult
    data class Failed(val message: String) : ShareLaunchResult
}

object ShareIntentLauncher {

    fun extractIncomingShare(intent: Intent?): IncomingSharePayload? {
        if (intent == null) return null
        val action = intent.action ?: return null
        val caption = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()

        val uris = when (action) {
            Intent.ACTION_SEND -> {
                val single = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                listOfNotNull(single)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.filterNotNull()
                    .orEmpty()
            }
            else -> return null
        }

        if (uris.isEmpty()) return null
        return IncomingSharePayload(uris = uris, caption = caption)
    }

    fun copyCaptionToClipboard(context: Context, caption: String): Boolean {
        if (caption.isBlank()) return false
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText("Relay caption", caption))
        return true
    }

    fun launchTargetShare(
        context: Context,
        mediaStager: MediaStager,
        mediaItems: List<BatchMediaItemEntity>,
        caption: String,
        targetPackage: String,
        targetActivity: String,
        chooserTitle: String
    ): ShareLaunchResult {
        val validFiles = mediaItems.mapNotNull { item ->
            val file = File(item.localPath)
            if (file.exists() && file.length() > 0L) file to item.mimeType else null
        }
        if (validFiles.isEmpty()) {
            return ShareLaunchResult.Failed("Media files are no longer available on this device.")
        }

        val uris = validFiles.map { (file, _) -> mediaStager.getShareUri(file) }
        val resolvedMime = computeCommonMimeType(validFiles.map { it.second })

        val baseIntent = buildShareIntent(uris, resolvedMime, caption)

        // Explicitly grant read URI permission to the target package before launching
        grantReadPermissions(context, targetPackage, uris)

        val explicitIntent = Intent(baseIntent).apply {
            if (targetActivity.isNotBlank() && targetPackage.isNotBlank()) {
                component = ComponentName(targetPackage, targetActivity)
            } else if (targetPackage.isNotBlank()) {
                setPackage(targetPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(explicitIntent)
            ShareLaunchResult.LaunchedTarget
        } catch (_: ActivityNotFoundException) {
            // Try package-level share before falling back to system chooser
            tryPackageOrChooser(context, baseIntent, targetPackage, chooserTitle)
        } catch (_: SecurityException) {
            tryPackageOrChooser(context, baseIntent, targetPackage, chooserTitle)
        } catch (e: Exception) {
            tryPackageOrChooser(context, baseIntent, targetPackage, chooserTitle)
        }
    }

    fun launchSystemChooser(
        context: Context,
        mediaStager: MediaStager,
        mediaItems: List<BatchMediaItemEntity>,
        caption: String,
        chooserTitle: String
    ): ShareLaunchResult {
        val validFiles = mediaItems.mapNotNull { item ->
            val file = File(item.localPath)
            if (file.exists() && file.length() > 0L) file to item.mimeType else null
        }
        if (validFiles.isEmpty()) {
            return ShareLaunchResult.Failed("Media files are no longer available on this device.")
        }
        val uris = validFiles.map { (file, _) -> mediaStager.getShareUri(file) }
        val resolvedMime = computeCommonMimeType(validFiles.map { it.second })
        val intent = buildShareIntent(uris, resolvedMime, caption)

        return try {
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            ShareLaunchResult.OpenedChooserFallback
        } catch (e: Exception) {
            ShareLaunchResult.Failed("Could not open share sheet.")
        }
    }

    private fun tryPackageOrChooser(
        context: Context,
        baseIntent: Intent,
        targetPackage: String,
        chooserTitle: String
    ): ShareLaunchResult {
        if (targetPackage.isNotBlank()) {
            val pkgIntent = Intent(baseIntent).apply {
                setPackage(targetPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(pkgIntent)
                return ShareLaunchResult.LaunchedTarget
            } catch (_: Exception) {
                // Fall through to system chooser
            }
        }
        return try {
            val chooser = Intent.createChooser(baseIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            ShareLaunchResult.OpenedChooserFallback
        } catch (_: Exception) {
            ShareLaunchResult.Failed("No compatible app available to share this media.")
        }
    }

    private fun buildShareIntent(
        uris: List<Uri>,
        mimeType: String,
        caption: String
    ): Intent {
        val clipData = ClipData.newUri(
            null,
            "Relay media",
            uris.first()
        ).apply {
            for (i in 1 until uris.size) {
                addItem(ClipData.Item(uris[i]))
            }
        }

        return if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uris.first())
                if (caption.isNotBlank()) {
                    putExtra(Intent.EXTRA_TEXT, caption)
                }
                this.clipData = clipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                if (caption.isNotBlank()) {
                    putExtra(Intent.EXTRA_TEXT, caption)
                }
                this.clipData = clipData
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun grantReadPermissions(
        context: Context,
        targetPackage: String,
        uris: List<Uri>
    ) {
        if (targetPackage.isBlank()) return
        uris.forEach { uri ->
            try {
                context.grantUriPermission(
                    targetPackage,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Non-fatal fallback; ClipData + Intent flag still carry grants
            }
        }
    }

    private fun computeCommonMimeType(mimes: List<String>): String {
        if (mimes.isEmpty()) return "*/*"
        val allImages = mimes.all { it.startsWith("image/") }
        val allVideos = mimes.all { it.startsWith("video/") }
        return when {
            allImages -> if (mimes.distinct().size == 1) mimes.first() else "image/*"
            allVideos -> if (mimes.distinct().size == 1) mimes.first() else "video/*"
            else -> "*/*"
        }
    }
}
