package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.GlobalSearchResults
import com.example.data.repository.IslamicHidayatRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ResearchViewModel(
    private val repository: IslamicHidayatRepository
) : ViewModel() {

    // --- Bookmarks ---
    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.getAllBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Notes & Relations (My Library) ---
    val ayahsWithNotes: StateFlow<List<AyahEntity>> = repository.getAyahsWithNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ayahRelations: StateFlow<List<AyahRelationEntity>> = repository.getAllRelations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Tafseer ---
    val tafseerBooks: StateFlow<List<TafseerBookEntity>> = repository.getAllTafseerBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeTafseerBookId = MutableStateFlow(0L)
    val activeTafseerBook: StateFlow<TafseerBookEntity?> = _activeTafseerBookId
        .flatMapLatest { id -> if (id <= 0L) flowOf(null) else repository.getTafseerBookFlow(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _tafseerSearchQuery = MutableStateFlow("")
    val tafseerSearchQuery: StateFlow<String> = _tafseerSearchQuery.asStateFlow()

    val activeTafseerEntries: StateFlow<List<TafseerEntryDisplay>> = combine(
        _activeTafseerBookId.flatMapLatest { id ->
            if (id <= 0L) flowOf(emptyList()) else repository.getTafseerEntriesForBook(id)
        },
        _tafseerSearchQuery
    ) { entries, q ->
        val query = q.trim()
        if (query.isEmpty()) entries
        else entries.filter {
            it.heading.contains(query, ignoreCase = true) ||
                it.content.contains(query, ignoreCase = true) ||
                "${it.surahNumber}:${it.ayahNumber}".contains(query)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Hadith ---
    val hadithBooks: StateFlow<List<HadithBookEntity>> = repository.getAllHadithBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeHadithBookId = MutableStateFlow(0L)
    val activeHadithBook: StateFlow<HadithBookEntity?> = _activeHadithBookId
        .flatMapLatest { id -> if (id <= 0L) flowOf(null) else repository.getHadithBookFlow(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _hadithSearchQuery = MutableStateFlow("")
    val hadithSearchQuery: StateFlow<String> = _hadithSearchQuery.asStateFlow()

    val activeHadithEntries: StateFlow<List<HadithEntryDisplay>> = combine(
        _activeHadithBookId.flatMapLatest { id ->
            if (id <= 0L) flowOf(emptyList()) else repository.getHadithsByBook(id)
        },
        _hadithSearchQuery
    ) { list, q ->
        val query = q.trim()
        if (query.isEmpty()) list
        else list.filter {
            it.arabicText.contains(query, ignoreCase = true) ||
                it.urduTranslation.contains(query, ignoreCase = true) ||
                it.chapterTitle.contains(query, ignoreCase = true) ||
                it.hadithNumber.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Global Search ---
    private val _globalQuery = MutableStateFlow("")
    val globalQuery: StateFlow<String> = _globalQuery.asStateFlow()

    private val _searchResults = MutableStateFlow(GlobalSearchResults())
    val searchResults: StateFlow<GlobalSearchResults> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    // --- Actions ---
    fun updateBookmarkNote(id: Long, note: String) = viewModelScope.launch {
        repository.updateBookmarkNote(id, note)
        _events.tryEmit("بک مارک نوٹ محفوظ ہو گیا")
    }

    fun deleteBookmark(id: Long) = viewModelScope.launch {
        repository.deleteBookmark(id)
        _events.tryEmit("بک مارک حذف کر دیا گیا")
    }

    fun openTafseerBook(bookId: Long) {
        _activeTafseerBookId.value = bookId
        _tafseerSearchQuery.value = ""
    }

    fun setTafseerSearchQuery(q: String) {
        _tafseerSearchQuery.value = q
    }

    fun addTafseerBook(title: String, author: String, description: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTafseerBook(title, author, description)
            _events.tryEmit("تفسیر کی کتاب شامل ہو گئی")
        }
    }

    fun importTafseerPdf(uri: Uri, title: String, author: String) {
        viewModelScope.launch {
            try {
                repository.importTafseerPdf(uri, title, author)
                _events.tryEmit("PDF تفسیر کتاب لائبریری میں محفوظ ہو گئی")
            } catch (e: Exception) {
                _events.tryEmit("PDF شامل کرنے میں خرابی: ${e.message}")
            }
        }
    }

    fun renameTafseerBook(book: TafseerBookEntity, newTitle: String, newAuthor: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.updateTafseerBook(book.copy(title = newTitle.trim(), author = newAuthor.trim()))
            _events.tryEmit("تفسیر کی کتاب اپ ڈیٹ ہو گئی")
        }
    }

    fun deleteTafseerBook(book: TafseerBookEntity) {
        viewModelScope.launch {
            repository.deleteTafseerBook(book)
            _events.tryEmit("تفسیر کی کتاب حذف ہو گئی")
        }
    }

    fun addTafseerEntry(bookId: Long, surah: Int, ayah: Int, heading: String, content: String) {
        if (heading.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            repository.addTafseerEntry(bookId, surah, ayah, heading, content)
            _events.tryEmit("تفسیری اندراج محفوظ ہو گیا")
        }
    }

    fun deleteTafseerEntry(entryId: Long) {
        viewModelScope.launch {
            repository.deleteTafseerEntry(entryId)
            _events.tryEmit("تفسیری اندراج حذف ہو گیا")
        }
    }

    fun openHadithBook(bookId: Long) {
        _activeHadithBookId.value = bookId
        _hadithSearchQuery.value = ""
    }

    fun setHadithSearchQuery(q: String) {
        _hadithSearchQuery.value = q
    }

    fun addHadithBook(title: String, compiler: String, description: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addHadithBook(title, compiler, description)
            _events.tryEmit("حدیث کی کتاب شامل ہو گئی")
        }
    }

    fun renameHadithBook(book: HadithBookEntity, newTitle: String, newCompiler: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.updateHadithBook(book.copy(title = newTitle.trim(), compiler = newCompiler.trim()))
            _events.tryEmit("حدیث کی کتاب اپ ڈیٹ ہو گئی")
        }
    }

    fun deleteHadithBook(bookId: Long) {
        viewModelScope.launch {
            repository.deleteHadithBook(bookId)
            _events.tryEmit("حدیث کی کتاب حذف ہو گئی")
        }
    }

    fun addHadithEntry(
        bookId: Long,
        hadithNumber: String,
        chapterTitle: String,
        arabicText: String,
        urduTranslation: String,
        narrator: String
    ) {
        if (arabicText.isBlank() && urduTranslation.isBlank()) return
        viewModelScope.launch {
            repository.addHadithEntry(bookId, hadithNumber, chapterTitle, arabicText, urduTranslation, narrator)
            _events.tryEmit("حدیث محفوظ ہو گئی")
        }
    }

    fun deleteHadithEntry(entryId: Long) {
        viewModelScope.launch {
            repository.deleteHadithEntry(entryId)
            _events.tryEmit("حدیث حذف کر دی گئی")
        }
    }

    fun addAyahRelation(fromSurah: Int, fromAyah: Int, toSurah: Int, toAyah: Int, note: String) {
        viewModelScope.launch {
            repository.addAyahRelation(fromSurah, fromAyah, toSurah, toAyah, note)
            _events.tryEmit("آیات کا باہمی تعلق محفوظ ہو گیا")
        }
    }

    fun deleteAyahRelation(id: Long) {
        viewModelScope.launch {
            repository.deleteAyahRelation(id)
            _events.tryEmit("تعلق حذف کر دیا گیا")
        }
    }

    fun performGlobalSearch(query: String) {
        _globalQuery.value = query
        viewModelScope.launch {
            if (query.isBlank()) {
                _searchResults.value = GlobalSearchResults()
                return@launch
            }
            _isSearching.value = true
            try {
                _searchResults.value = repository.globalSearch(query)
            } finally {
                _isSearching.value = false
            }
        }
    }

    class Factory(private val repository: IslamicHidayatRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ResearchViewModel(repository) as T
        }
    }
}
