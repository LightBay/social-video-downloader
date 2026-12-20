package com.socialdl.app.engine

import android.content.Context
import com.socialdl.app.SocialDownloaderApp
import com.socialdl.app.data.DownloadItem
import com.socialdl.app.data.MediaSaver
import com.socialdl.app.data.QualityOption
import com.socialdl.app.data.SocialPlatform
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class DownloadProgress(
    val percent: Float,
    val etaSeconds: Long,
    val statusText: String
)

class VideoDownloader(private val context: Context) {

    @Volatile
    private var activeProcessId: String? = null

    fun extractUrl(rawInput: String): String? {
        val match = URL_REGEX.find(rawInput.trim())
        return match?.value?.trimEnd('.', ',', ')', ']', '"', '\'')
    }

    suspend fun download(
        rawInput: String,
        quality: QualityOption,
        onProgress: (DownloadProgress) -> Unit
    ): DownloadItem = withContext(Dispatchers.IO) {
        val initResult = SocialDownloaderApp.engineInitResult.await()
        if (initResult.isFailure) {
            throw IllegalStateException(
                "İndirme motoru başlatılamadı: ${initResult.exceptionOrNull()?.localizedMessage}"
            )
        }

        val url = extractUrl(rawInput)
            ?: throw IllegalArgumentException("Geçerli bir video bağlantısı bulunamadı.")

        val downloadId = UUID.randomUUID().toString()
        val tempDir = File(context.cacheDir, "dl_$downloadId").apply { mkdirs() }
        activeProcessId = downloadId

        try {
            onProgress(DownloadProgress(0f, -1L, "Bağlantı analiz ediliyor..."))

            val request = YoutubeDLRequest(url).apply {
                addOption("-o", "${tempDir.absolutePath}/%(title).70s [%(id)s].%(ext)s")
                addOption("--no-playlist")
                addOption("--restrict-filenames")
                addOption("--no-mtime")

                when (quality) {
                    QualityOption.BEST -> {
                        addOption("-f", "bv*[ext=mp4]+ba[ext=m4a]/b[ext=mp4]/bv*+ba/b")
                        addOption("--merge-output-format", "mp4")
                    }
                    QualityOption.P1080 -> {
                        addOption("-f", "bv*[height<=1080][ext=mp4]+ba[ext=m4a]/b[height<=1080][ext=mp4]/bv*[height<=1080]+ba/b")
                        addOption("--merge-output-format", "mp4")
                    }
                    QualityOption.P720 -> {
                        addOption("-f", "bv*[height<=720][ext=mp4]+ba[ext=m4a]/b[height<=720][ext=mp4]/bv*[height<=720]+ba/b")
                        addOption("--merge-output-format", "mp4")
                    }
                    QualityOption.AUDIO_MP3 -> {
                        addOption("-x")
                        addOption("--audio-format", "mp3")
                        addOption("--audio-quality", "0")
                    }
                }
            }

            YoutubeDL.getInstance().execute(request, downloadId) { progress, etaInSeconds, line ->
                val cleanLine = line?.trim().orEmpty()
                val status = when {
                    progress >= 0f -> "İndiriliyor... %${progress.toInt().coerceIn(0, 100)}"
                    cleanLine.contains("Merger", ignoreCase = true) ||
                        cleanLine.contains("ExtractAudio", ignoreCase = true) -> "Video/Ses dönüştürülüyor..."
                    cleanLine.isNotBlank() -> cleanLine.take(60)
                    else -> "Hazırlanıyor..."
                }
                onProgress(
                    DownloadProgress(
                        percent = progress.coerceIn(0f, 100f),
                        etaSeconds = etaInSeconds,
                        statusText = status
                    )
                )
            }

            onProgress(DownloadProgress(100f, 0L, "Galeriye kaydediliyor..."))

            val downloadedFile = tempDir.listFiles()
                ?.filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
                ?.maxByOrNull { it.length() }
                ?: throw IllegalStateException("İndirilen dosya bulunamadı.")

            val saved = MediaSaver.saveToGallery(
                context = context,
                sourceFile = downloadedFile,
                isAudio = quality.isAudioOnly
            )

            val cleanTitle = downloadedFile.nameWithoutExtension
                .replace('_', ' ')
                .trim()
                .ifBlank { "İndirilen Medya" }

            DownloadItem(
                id = downloadId,
                title = cleanTitle,
                url = url,
                platform = SocialPlatform.detect(url),
                qualityLabel = quality.shortLabel,
                fileName = saved.fileName,
                contentUri = saved.contentUri.toString(),
                mimeType = saved.mimeType,
                fileSizeBytes = saved.fileSizeBytes,
                timestampMs = System.currentTimeMillis()
            )
        } finally {
            activeProcessId = null
            tempDir.deleteRecursively()
        }
    }

    fun cancelActiveDownload(): Boolean {
        val pid = activeProcessId ?: return false
        return YoutubeDL.getInstance().destroyProcessById(pid)
    }

    suspend fun updateEngine(): String = withContext(Dispatchers.IO) {
        val initResult = SocialDownloaderApp.engineInitResult.await()
        if (initResult.isFailure) {
            throw IllegalStateException("İndirme motoru hazır değil.")
        }
        val status = YoutubeDL.getInstance().updateYoutubeDL(context)
        markUpdatedNow()
        when (status) {
            YoutubeDL.UpdateStatus.DONE -> "yt-dlp başarıyla güncellendi!"
            YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "yt-dlp zaten en güncel sürümde."
            null -> "Güncelleme durumu alınamadı."
        }
    }

    suspend fun autoUpdateIfNeeded(): String? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_ENGINE, Context.MODE_PRIVATE)
        val lastCheck = prefs.getLong(KEY_LAST_UPDATE_MS, 0L)
        val now = System.currentTimeMillis()
        if (now - lastCheck < UPDATE_INTERVAL_MS) return@withContext null

        val initResult = SocialDownloaderApp.engineInitResult.await()
        if (initResult.isFailure) return@withContext null

        val status = YoutubeDL.getInstance().updateYoutubeDL(context)
        markUpdatedNow()
        if (status == YoutubeDL.UpdateStatus.DONE) {
            "yt-dlp otomatik olarak son sürüme güncellendi!"
        } else {
            null
        }
    }

    private fun markUpdatedNow() {
        context.getSharedPreferences(PREFS_ENGINE, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_UPDATE_MS, System.currentTimeMillis())
            .apply()
    }

    companion object {
        private val URL_REGEX = Regex("https?://\\S+", RegexOption.IGNORE_CASE)
        private const val PREFS_ENGINE = "social_dl_engine"
        private const val KEY_LAST_UPDATE_MS = "last_ytdlp_update_ms"
        private const val UPDATE_INTERVAL_MS = 24L * 60L * 60L * 1000L
    }
}
