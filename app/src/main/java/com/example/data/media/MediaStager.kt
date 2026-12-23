package com.example.data.media

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class StagedMedia(
    val id: String = UUID.randomUUID().toString(),
    val localPath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long
) {
    val isVideo: Boolean
        get() = mimeType.startsWith("video/")

    val file: File
        get() = File(localPath)

    val exists: Boolean
        get() = file.exists() && file.length() > 0L
}

class MediaStager(private val context: Context) {

    private val batchesRoot: File
        get() = File(context.filesDir, "batches").apply { mkdirs() }

    private val draftDir: File
        get() = File(batchesRoot, "draft").apply { mkdirs() }

    val fileProviderAuthority: String
        get() = "${context.packageName}.fileprovider"

    suspend fun stageDraftUris(
        uris: List<Uri>,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> }
    ): List<StagedMedia> = withContext(Dispatchers.IO) {
        val results = mutableListOf<StagedMedia>()
        uris.forEachIndexed { index, uri ->
            copyUriToDirectory(uri, draftDir)?.let { results.add(it) }
            onProgress(index + 1, uris.size)
        }
        results
    }

    suspend fun promoteDraftsToBatch(
        batchKey: String,
        items: List<StagedMedia>
    ): List<StagedMedia> = withContext(Dispatchers.IO) {
        val batchDir = File(batchesRoot, batchKey).apply { mkdirs() }
        items.mapNotNull { item ->
            val source = File(item.localPath)
            if (!source.exists()) return@mapNotNull null

            // If item already belongs to a saved batch directory (e.g. re-send), clone it so deleting one batch won't break another
            val targetName = "${UUID.randomUUID().toString().take(8)}_${sanitizeFileName(source.name)}"
            val target = File(batchDir, targetName)
            try {
                if (source.parentFile?.absolutePath == draftDir.absolutePath) {
                    if (!source.renameTo(target)) {
                        source.copyTo(target, overwrite = true)
                        source.delete()
                    }
                } else {
                    source.copyTo(target, overwrite = true)
                }
                item.copy(
                    localPath = target.absolutePath,
                    sizeBytes = target.length()
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    fun getShareUri(file: File): Uri {
        return FileProvider.getUriForFile(context, fileProviderAuthority, file)
    }

    suspend fun deleteFileSafely(path: String) = withContext(Dispatchers.IO) {
        try {
            val file = File(path)
            if (file.exists() && isInsideBatchesRoot(file)) {
                val parent = file.parentFile
                file.delete()
                if (parent != null && parent != batchesRoot && parent != draftDir && parent.listFiles().isNullOrEmpty()) {
                    parent.delete()
                }
            }
        } catch (_: Exception) {
            // Ignore cleanup errors
        }
    }

    suspend fun deleteFilesSafely(paths: List<String>) = withContext(Dispatchers.IO) {
        paths.forEach { deleteFileSafely(it) }
    }

    suspend fun clearAllBatchFiles() = withContext(Dispatchers.IO) {
        try {
            batchesRoot.listFiles()?.forEach { child ->
                if (child.name != "draft") {
                    child.deleteRecursively()
                }
            }
        } catch (_: Exception) {
            // Ignore cleanup errors
        }
    }

    suspend fun clearDraftFiles() = withContext(Dispatchers.IO) {
        try {
            draftDir.listFiles()?.forEach { it.delete() }
        } catch (_: Exception) {
            // Ignore cleanup errors
        }
    }

    private fun copyUriToDirectory(uri: Uri, targetDir: File): StagedMedia? {
        return try {
            val resolver = context.contentResolver
            val detectedMime = resolver.getType(uri)
                ?: guessMimeFromUri(uri)
                ?: "image/jpeg"
            val rawName = queryDisplayName(uri) ?: "media_${System.currentTimeMillis()}"
            val extension = extensionFor(rawName, detectedMime)
            val cleanBase = sanitizeFileName(rawName.substringBeforeLast('.').ifBlank { "media" })
            val fileName = "${UUID.randomUUID().toString().take(8)}_${cleanBase}.$extension"
            val outFile = File(targetDir, fileName)

            val copiedBytes = resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            } ?: return null

            if (copiedBytes <= 0L) {
                outFile.delete()
                return null
            }

            StagedMedia(
                localPath = outFile.absolutePath,
                displayName = "$cleanBase.$extension",
                mimeType = detectedMime,
                sizeBytes = copiedBytes
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun guessMimeFromUri(uri: Uri): String? {
        val ext = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
        if (ext.isNullOrBlank()) return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext.lowercase())
    }

    private fun extensionFor(displayName: String, mimeType: String): String {
        val fromName = displayName.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        if (fromName.length in 2..5 && fromName.all { it.isLetterOrDigit() }) {
            return fromName
        }
        val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        return when {
            !fromMime.isNullOrBlank() -> fromMime
            mimeType.startsWith("video/") -> "mp4"
            else -> "jpg"
        }
    }

    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(48).ifBlank { "media" }
    }

    private fun isInsideBatchesRoot(file: File): Boolean {
        return file.canonicalPath.startsWith(batchesRoot.canonicalPath)
    }
}
