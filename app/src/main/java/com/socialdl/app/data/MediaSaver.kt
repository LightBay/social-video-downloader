package com.socialdl.app.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

data class SavedMedia(
    val contentUri: Uri,
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long
)

object MediaSaver {

    private const val APP_FOLDER = "SocialDownloader"

    fun saveToGallery(context: Context, sourceFile: File, isAudio: Boolean): SavedMedia {
        val ext = sourceFile.extension.lowercase().ifBlank { if (isAudio) "mp3" else "mp4" }
        val mimeType = when (ext) {
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "opus", "ogg" -> "audio/ogg"
            "webm" -> if (isAudio) "audio/webm" else "video/webm"
            "mkv" -> "video/x-matroska"
            else -> if (isAudio) "audio/mpeg" else "video/mp4"
        }
        val safeName = sanitizeFileName(sourceFile.name)
        val fileSize = sourceFile.length()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveWithMediaStore(context, sourceFile, safeName, mimeType, isAudio, fileSize)
        } else {
            saveLegacyExternal(context, sourceFile, safeName, mimeType, isAudio, fileSize)
        }
    }

    private fun saveWithMediaStore(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
        isAudio: Boolean,
        fileSize: Long
    ): SavedMedia {
        val resolver = context.contentResolver
        val collection = if (isAudio) {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val relativeDir = if (isAudio) {
            "${Environment.DIRECTORY_MUSIC}/$APP_FOLDER"
        } else {
            "${Environment.DIRECTORY_MOVIES}/$APP_FOLDER"
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val uri = resolver.insert(collection, values)
            ?: throw IllegalStateException("MediaStore kaydı oluşturulamadı.")

        try {
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: throw IllegalStateException("Dosya yazma akışı açılamadı.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val completeValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(uri, completeValues, null, null)
            }
            return SavedMedia(uri, fileName, mimeType, fileSize)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    @Suppress("DEPRECATION")
    private fun saveLegacyExternal(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
        isAudio: Boolean,
        fileSize: Long
    ): SavedMedia {
        val baseDir = Environment.getExternalStoragePublicDirectory(
            if (isAudio) Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_MOVIES
        )
        val targetDir = File(baseDir, APP_FOLDER).apply { mkdirs() }
        var targetFile = File(targetDir, fileName)
        if (targetFile.exists()) {
            val base = fileName.substringBeforeLast('.')
            val ext = fileName.substringAfterLast('.', "")
            targetFile = File(targetDir, "${base}_${System.currentTimeMillis()}.$ext")
        }
        sourceFile.copyTo(targetFile, overwrite = true)

        MediaScannerConnection.scanFile(
            context,
            arrayOf(targetFile.absolutePath),
            arrayOf(mimeType),
            null
        )

        return SavedMedia(
            contentUri = Uri.fromFile(targetFile),
            fileName = targetFile.name,
            mimeType = mimeType,
            fileSizeBytes = fileSize
        )
    }

    private fun sanitizeFileName(name: String): String {
        return name
            .replace(Regex("[^a-zA-Z0-9._\\- ()]"), "_")
            .take(120)
            .ifBlank { "video_${System.currentTimeMillis()}.mp4" }
    }
}
