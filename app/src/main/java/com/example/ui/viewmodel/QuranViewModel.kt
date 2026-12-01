package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.AddTopicAyahResult
import com.example.data.repository.IslamicHidayatRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SurahReaderUiState(
    val surah: SurahEntity? = null,
    val ayahs: List<AyahEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class QuranViewModel(
    private val repository: IslamicHidayatRepository,
    private val prefsRepo: PreferencesRepository
) : ViewModel() {

    private val _surahQuery = MutableStateFlow("")
    val surahQuery: StateFlow<String> = _surahQuery.asStateFlow()

    val surahs: StateFlow<List<SurahEntity>> = combine(
        repository.getAllSurahs(),
        _surahQuery
    ) { list, query ->
        val q = query.trim()
        if (q.isEmpty()) list
        else list.filter {
            it.nameUrdu.contains(q, ignoreCase = true) ||
                it.nameArabic.contains(q, ignoreCase = true) ||
                it.nameEnglish.contains(q, ignoreCase = true) ||
                it.number.toString() == q
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cachedSurahSet: StateFlow<Set<Int>> = repository.getCachedSurahNumbers()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val bookmarkedAyahIds: StateFlow<Set<Int>> = repository.getBookmarkedAyahIds()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private val _activeSurahNumber = MutableStateFlow(1)
    private val _loadingSurah = MutableStateFlow(false)
    private val _surahError = MutableStateFlow<String?>(null)

    val readerState: StateFlow<SurahReaderUiState> = combine(
        _activeSurahNumber.flatMapLatest { num -> repository.getSurahFlow(num) },
        _activeSurahNumber.flatMapLatest { num -> repository.getAyahsBySurah(num) },
        _loadingSurah,
        _surahError
    ) { surah, ayahs, loading, err ->
        SurahReaderUiState(
            surah = surah,
            ayahs = ayahs,
            isLoading = loading && ayahs.isEmpty(),
            error = if (ayahs.isEmpty()) err else null
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SurahReaderUiState(isLoading = true))

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun updateSurahQuery(query: String) {
        _surahQuery.value = query
    }

    fun openSurah(surahNumber: Int, arabicEdition: String, forceRefresh: Boolean = false) {
        _activeSurahNumber.value = surahNumber
        _surahError.value = null
        viewModelScope.launch {
            prefsRepo.setLastRead(surahNumber, 1)
            _loadingSurah.value = true
            try {
                repository.loadSurahIfNeeded(surahNumber, arabicEdition, forceRefresh)
            } catch (e: Exception) {
                _surahError.value = e.message ?: "سورت لوڈ کرنے میں دشواری پیش آئی۔"
            } finally {
                _loadingSurah.value = false
            }
        }
    }

    fun recordLastRead(surahNumber: Int, ayahNumber: Int) {
        viewModelScope.launch {
            prefsRepo.setLastRead(surahNumber, ayahNumber)
        }
    }

    fun toggleBookmark(ayah: AyahEntity) {
        viewModelScope.launch {
            val added = repository.toggleBookmark(ayah)
            _events.tryEmit(if (added) "آیت بک مارک میں محفوظ ہو گئی" else "آیت بک مارک سے ہٹا دی گئی")
        }
    }

    fun addAyahToTopic(topicId: Long, ayah: AyahEntity) {
        viewModelScope.launch {
            when (val res = repository.addAyahToTopic(topicId, ayah)) {
                is AddTopicAyahResult.Added ->
                    _events.tryEmit("آیت موضوع \"${res.topicTitle}\" میں محفوظ ہو گئی")
                is AddTopicAyahResult.Duplicate ->
                    _events.tryEmit("اطلاع: یہ آیت پہلے سے \"${res.topicTitle}\" میں موجود ہے (ڈپلیکیٹ)")
            }
        }
    }

    fun getTopicIdsForAyah(ayahId: Int): Flow<List<Long>> = repository.getTopicIdsForAyah(ayahId)

    fun getTafseerForAyah(surahNumber: Int, ayahNumber: Int): Flow<List<TafseerEntryDisplay>> =
        repository.getTafseerEntriesForAyah(surahNumber, ayahNumber)

    fun saveAyahPersonalNote(ayahId: Int, note: String) {
        viewModelScope.launch {
            repository.updateAyahNote(ayahId, note)
            _events.tryEmit("آیت کا ذاتی نوٹ محفوظ ہو گیا")
        }
    }

    fun saveAyahCustomTranslation(ayahId: Int, translation: String) {
        viewModelScope.launch {
            repository.updateAyahTranslation(ayahId, translation)
            _events.tryEmit("ترجمہ اپ ڈیٹ ہو گیا")
        }
    }

    fun addTafseerNoteForAyah(bookId: Long, surah: Int, ayah: Int, heading: String, content: String) {
        viewModelScope.launch {
            repository.addTafseerEntry(bookId, surah, ayah, heading, content)
            _events.tryEmit("تفسیر کا نوٹ شامل ہو گیا")
        }
    }

    class Factory(
        private val repository: IslamicHidayatRepository,
        private val prefsRepo: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QuranViewModel(repository, prefsRepo) as T
        }
    }
}
