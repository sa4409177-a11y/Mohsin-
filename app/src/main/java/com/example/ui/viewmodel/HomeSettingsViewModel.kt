package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferences
import com.example.data.repository.BackupManager
import com.example.data.repository.BackupSummary
import com.example.data.repository.IslamicHidayatRepository
import com.example.data.repository.QuranSyncState
import com.example.data.local.PreferencesRepository
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeStats(
    val topicCount: Int = 0,
    val savedTopicAyahCount: Int = 0,
    val cachedAyahCount: Int = 0,
    val bookmarkCount: Int = 0,
    val tafseerCount: Int = 0,
    val hadithCount: Int = 0
)

class HomeSettingsViewModel(
    private val repository: IslamicHidayatRepository,
    private val prefsRepo: PreferencesRepository,
    private val backupManager: BackupManager
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val syncState: StateFlow<QuranSyncState> = repository.syncState

    val stats: StateFlow<HomeStats> = combine(
        repository.getTopicCount(),
        repository.getTotalSavedTopicAyahsCount(),
        repository.getCachedAyahCount(),
        repository.getAllBookmarks(),
        repository.getAllTafseerBooks(),
        repository.getAllHadithBooks()
    ) { arr ->
        HomeStats(
            topicCount = arr[0] as Int,
            savedTopicAyahCount = arr[1] as Int,
            cachedAyahCount = arr[2] as Int,
            bookmarkCount = (arr[3] as List<*>).size,
            tafseerCount = (arr[4] as List<*>).size,
            hadithCount = (arr[5] as List<*>).size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeStats())

    private val _statusMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val statusMessage: SharedFlow<String> = _statusMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setArabicFontSize(size: Int) = viewModelScope.launch { prefsRepo.setArabicFontSize(size) }
    fun setUrduFontSize(size: Int) = viewModelScope.launch { prefsRepo.setUrduFontSize(size) }
    fun setUseNastaliqUrdu(use: Boolean) = viewModelScope.launch { prefsRepo.setUseNastaliqUrdu(use) }
    fun setArabicScriptEdition(edition: String) = viewModelScope.launch { prefsRepo.setArabicScriptEdition(edition) }
    fun setAyahsPerBookPage(count: Int) = viewModelScope.launch { prefsRepo.setAyahsPerBookPage(count) }

    fun downloadFullQuranOffline() {
        viewModelScope.launch {
            repository.downloadCompleteQuranOffline(preferences.value.arabicScriptEdition)
        }
    }

    fun exportBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) { backupManager.exportToJsonString() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("فائل میں لکھا نہیں جا سکا۔")
                }
                _statusMessage.tryEmit("مکمل ڈیٹا بیک اپ کامیابی سے محفوظ ہو گیا!")
            } catch (e: Exception) {
                _statusMessage.tryEmit("بیک اپ میں خرابی: ${e.message}")
            }
        }
    }

    fun restoreBackup(context: Context, uri: Uri, replaceExisting: Boolean, onRestored: (BackupSummary) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalStateException("بیک اپ فائل پڑھی نہیں جا سکی۔")
                }
                val summary = withContext(Dispatchers.IO) {
                    backupManager.restoreFromJsonString(json, replaceExisting)
                }
                onRestored(summary)
                _statusMessage.tryEmit("بیک اپ بحال ہوگیا: ${summary.topicsCount} موضوعات، ${summary.topicAyahsCount} آیات!")
            } catch (e: Exception) {
                _statusMessage.tryEmit("بحالی میں خرابی: ${e.message}")
            }
        }
    }

    class Factory(
        private val repository: IslamicHidayatRepository,
        private val prefsRepo: PreferencesRepository,
        private val backupManager: BackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeSettingsViewModel(repository, prefsRepo, backupManager) as T
        }
    }
}
