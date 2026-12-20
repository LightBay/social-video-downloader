package com.socialdl.app

import android.app.Application
import android.util.Log
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SocialDownloaderApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            try {
                YoutubeDL.getInstance().init(this@SocialDownloaderApp)
                FFmpeg.getInstance().init(this@SocialDownloaderApp)
                engineInitResult.complete(Result.success(Unit))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize yt-dlp/FFmpeg", e)
                engineInitResult.complete(Result.failure(e))
            }
        }
    }

    companion object {
        private const val TAG = "SocialDownloaderApp"
        val engineInitResult = CompletableDeferred<Result<Unit>>()
    }
}
