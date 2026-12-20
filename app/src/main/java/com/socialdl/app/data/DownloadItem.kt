package com.socialdl.app.data

enum class QualityOption(
    val label: String,
    val shortLabel: String,
    val isAudioOnly: Boolean = false
) {
    BEST("En İyi Kalite", "En İyi", false),
    P1080("1080p Full HD", "1080p", false),
    P720("720p HD", "720p", false),
    AUDIO_MP3("Sadece Ses (MP3)", "MP3", true)
}

enum class SocialPlatform(val displayName: String) {
    INSTAGRAM("Instagram"),
    TWITTER("X / Twitter"),
    TIKTOK("TikTok"),
    OTHER("Diğer");

    companion object {
        fun detect(url: String): SocialPlatform {
            val lower = url.lowercase()
            return when {
                lower.contains("instagram.com") || lower.contains("instagr.am") -> INSTAGRAM
                lower.contains("twitter.com") || lower.contains("x.com") || lower.contains("t.co/") -> TWITTER
                lower.contains("tiktok.com") -> TIKTOK
                else -> OTHER
            }
        }
    }
}

data class DownloadItem(
    val id: String,
    val title: String,
    val url: String,
    val platform: SocialPlatform,
    val qualityLabel: String,
    val fileName: String,
    val contentUri: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val timestampMs: Long
)
