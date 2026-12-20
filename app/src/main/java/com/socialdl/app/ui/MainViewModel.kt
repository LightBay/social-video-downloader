package com.socialdl.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.socialdl.app.data.AppLanguage
import com.socialdl.app.data.AppSettings
import com.socialdl.app.data.DownloadItem
import com.socialdl.app.data.HistoryStore
import com.socialdl.app.data.QualityOption
import com.socialdl.app.data.SettingsStore
import com.socialdl.app.data.SocialPlatform
import com.socialdl.app.data.ThemeMode
import com.socialdl.app.data.ThemePalette
import com.socialdl.app.engine.VideoDownloader
import com.socialdl.app.ui.i18n.AppStrings
import com.socialdl.app.ui.i18n.stringsFor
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
    val searchQuery: String = "",
    val platformFilter: SocialPlatform? = null,
    val settings: AppSettings = AppSettings(),
    val showSettingsDialog: Boolean = false,
    val snackbarMessage: String? = null
) {
    val filteredHistory: List<DownloadItem>
        get() {
            val q = searchQuery.trim().lowercase()
            return history.filter { item ->
                val matchesPlatform = platformFilter == null || item.platform == platformFilter
                val matchesQuery = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.fileName.lowercase().contains(q) ||
                    item.qualityLabel.lowercase().contains(q) ||
                    item.platform.displayName.lowercase().contains(q)
                matchesPlatform && matchesQuery
            }
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val historyStore = HistoryStore(application)
    private val settingsStore = SettingsStore(application)
    private val downloader = VideoDownloader(application)

    private val _uiState = MutableStateFlow(
        MainUiState(
            history = historyStore.loadAll(),
            settings = settingsStore.load()
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var downloadJob: Job? = null

    private fun currentStrings(): AppStrings = stringsFor(_uiState.value.settings.language)

    init {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingEngine = true) }
            try {
                val updated = downloader.autoUpdateIfNeeded() != null
                _uiState.update {
                    it.copy(
                        isUpdatingEngine = false,
                        snackbarMessage = if (updated) currentStrings().statusUpdatedAuto else it.snackbarMessage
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
                snackbarMessage = currentStrings().snackbarSharedAdded
            )
        }
    }

    fun onQualitySelected(quality: QualityOption) {
        _uiState.update { it.copy(selectedQuality = quality) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onPlatformFilterSelected(platform: SocialPlatform?) {
        _uiState.update { it.copy(platformFilter = platform) }
    }

    fun openSettings() {
        _uiState.update { it.copy(showSettingsDialog = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettingsDialog = false) }
    }

    fun onLanguageSelected(language: AppLanguage) {
        val updated = _uiState.value.settings.copy(language = language)
        settingsStore.save(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        val updated = _uiState.value.settings.copy(themeMode = mode)
        settingsStore.save(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun onThemePaletteSelected(palette: ThemePalette) {
        val updated = _uiState.value.settings.copy(themePalette = palette)
        settingsStore.save(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun startDownload() {
        val current = _uiState.value
        if (current.isDownloading) return

        val strings = currentStrings()
        val url = downloader.extractUrl(current.urlInput)
        if (url == null) {
            _uiState.update {
                it.copy(snackbarMessage = strings.snackbarInvalidLink)
            }
            return
        }

        downloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloading = true,
                    progressPercent = 0f,
                    etaSeconds = -1L,
                    statusText = strings.statusStarting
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
                        snackbarMessage = "${currentStrings().snackbarSavedToGallery}: ${item.fileName}"
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        statusText = "",
                        snackbarMessage = currentStrings().snackbarCancelled
                    )
                }
            } catch (e: Exception) {
                val msg = e.localizedMessage?.take(140) ?: "Error"
                _uiState.update {
                    it.copy(
                        isDownloading = false,
                        statusText = "",
                        snackbarMessage = "${currentStrings().snackbarFailedPrefix}: $msg"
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
                    snackbarMessage = currentStrings().snackbarCheckingUpdates
                )
            }
            try {
                val rawResult = downloader.updateEngine()
                val strings = currentStrings()
                val localized = when {
                    rawResult.contains("başarıyla") -> strings.statusUpdatedManual
                    rawResult.contains("zaten") -> strings.statusAlreadyUpToDate
                    else -> rawResult
                }
                _uiState.update {
                    it.copy(
                        isUpdatingEngine = false,
                        snackbarMessage = localized
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUpdatingEngine = false,
                        snackbarMessage = "${currentStrings().snackbarUpdateErrorPrefix}: ${e.localizedMessage ?: ""}"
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
                searchQuery = "",
                platformFilter = null,
                snackbarMessage = currentStrings().snackbarHistoryCleared
            )
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
