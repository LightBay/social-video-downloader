package com.socialdl.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.socialdl.app.data.DownloadItem
import com.socialdl.app.data.HistoryStore
import com.socialdl.app.data.QualityOption
import com.socialdl.app.data.SocialPlatform
import com.socialdl.app.engine.VideoDownloader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val urlInput: String = "",
    val detectedPlatform: SocialPlatform? = null,
    val selectedQuality: QualityOption = QualityOption.BEST,
    val isDownloading: Boolean = false,
    val progressPercent: Float = 0f,
    val etaSeconds: Long = -1L,
    val statusText: String = "",
    val isUpdatingEngine: Boolean = false,
    val history: List<DownloadItem> = emptyList(),
    val snackbarMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val historyStore = HistoryStore(application)
    private val downloader = VideoDownloader(application)

    private val _uiState = MutableStateFlow(
        MainUiState(history = historyStore.loadAll())
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var downloadJob: Job? = null

    init {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingEngine = true) }
            try {
                val message = downloader.autoUpdateIfNeeded()
                _uiState.update {
                    it.copy(
                        isUpdatingEngine = false,
                        snackbarMessage = message ?: it.snackbarMessage
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isUpdatingEngine = false) }
            }
        }
    }

    fun onUrlChanged(newValue: String) {
        val extracted = downloader.extractUrl(newValue)
        _uiState.update {
            it.copy(
                urlInput = newValue,
                detectedPlatform = extracted?.let { url -> SocialPlatform.detect(url) }
            )
        }
    }

    fun onSharedTextReceived(sharedText: String) {
        val extracted = downloader.extractUrl(sharedText) ?: sharedText.trim()
        _uiState.update {
            it.copy(
                urlInput = extracted,
                detectedPlatform = downloader.extractUrl(extracted)?.let { url ->
                    SocialPlatform.detect(url)
                },
                snackbarMessage = "Paylaşılan bağlantı eklendi. Kalite seçip İndir'e dokunabilirsin."
            )
        }
    }

    fun onQualitySelected(quality: QualityOption) {
        _uiState.update { it.copy(selectedQuality = quality) }
    }

    fun startDownload() {
        val current = _uiState.value
        if (current.isDownloading) return

        val url = downloader.extractUrl(current.urlInput)
        if (url == null) {
            _uiState.update {
                it.copy(snackbarMessage = "Lütfen geçerli bir Instagram, X veya TikTok bağlantısı yapıştır.")
            }
            return
        }

        downloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloading = true,
                    progressPercent = 0f,
                    etaSeconds = -1L,
                    statusText = "İndirme başlatılıyor..."
                )
            }

            try {
                val item = downloader.download(
                    rawInput = url,
                    quality = current.selectedQuality
                ) { progress ->
                    _uiState.update {
                        it.copy(
                            progressPercent = progress.percent,
                            etaSeconds = progress.etaSeconds,
                            statusText = progress.statusText
                        )
                    }
                }

                val updatedHistory = historyStore.add(item)
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        progressPercent = 100f,
                        etaSeconds = 0L,
                        statusText = "",
                        urlInput = "",
                        detectedPlatform = null,
                        history = updatedHistory,
                        snackbarMessage = "Galeriye kaydedildi: ${item.fileName}"
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        statusText = "",
                        snackbarMessage = "İndirme iptal edildi."
                    )
                }
            } catch (e: Exception) {
                val msg = e.localizedMessage?.take(140) ?: "Bilinmeyen hata oluştu."
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        statusText = "",
                        snackbarMessage = "İndirme başarısız: $msg"
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        downloader.cancelActiveDownload()
        downloadJob?.cancel()
    }

    fun updateEngine() {
        if (_uiState.value.isUpdatingEngine || _uiState.value.isDownloading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isUpdatingEngine = true,
                    snackbarMessage = "yt-dlp güncellemeleri kontrol ediliyor..."
                )
            }
            try {
                val resultMessage = downloader.updateEngine()
                _uiState.update {
                    it.copy(
                        isUpdatingEngine = false,
                        snackbarMessage = resultMessage
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUpdatingEngine = false,
                        snackbarMessage = "Güncelleme hatası: ${e.localizedMessage ?: "Bağlantı sorunu"}"
                    )
                }
            }
        }
    }

    fun removeHistoryItem(id: String) {
        val updated = historyStore.remove(id)
        _uiState.update { it.copy(history = updated) }
    }

    fun clearHistory() {
        val updated = historyStore.clearAll()
        _uiState.update {
            it.copy(
                history = updated,
                snackbarMessage = "İndirme geçmişi temizlendi."
            )
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
