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

@OptIn(ExperimentalCoroutinesApi::class)
class TopicsViewModel(
    private val repository: IslamicHidayatRepository
) : ViewModel() {

    val folders: StateFlow<List<TopicFolderEntity>> = repository.getAllFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFolderId = MutableStateFlow<Long?>(null)
    val selectedFolderId: StateFlow<Long?> = _selectedFolderId.asStateFlow()

    val allTopics: StateFlow<List<TopicWithMeta>> = repository.getAllTopicsWithMeta()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredTopics: StateFlow<List<TopicWithMeta>> = combine(
        allTopics,
        _searchQuery,
        _selectedFolderId
    ) { topics, query, folderId ->
        val q = query.trim()
        topics.filter { t ->
            val matchesFolder = folderId == null || t.folderId == folderId
            val matchesQuery = q.isEmpty() ||
                t.title.contains(q, ignoreCase = true) ||
                t.description.contains(q, ignoreCase = true) ||
                (t.folderName?.contains(q, ignoreCase = true) == true)
            matchesFolder && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeTopicId = MutableStateFlow(0L)

    val activeTopic: StateFlow<TopicEntity?> = _activeTopicId
        .flatMapLatest { id ->
            if (id <= 0L) flowOf(null) else repository.getTopicFlow(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeTopicAyahs: StateFlow<List<TopicAyahDisplay>> = activeTopic
        .flatMapLatest { topic ->
            if (topic == null) flowOf(emptyList())
            else repository.getTopicAyahs(topic.id, topic.sortByQuranOrder)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun selectFolder(folderId: Long?) {
        _selectedFolderId.value = folderId
    }

    fun openTopic(topicId: Long) {
        _activeTopicId.value = topicId
    }

    fun createTopic(title: String, folderId: Long?, description: String = "", onCreated: (Long) -> Unit = {}) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val id = repository.createTopic(title, folderId, description)
            _events.tryEmit("نیا موضوع \"$title\" بن گیا")
            onCreated(id)
        }
    }

    fun renameTopic(topicId: Long, title: String, description: String, folderId: Long?) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.renameTopic(topicId, title, description, folderId)
            _events.tryEmit("موضوع اپ ڈیٹ ہو گیا")
        }
    }

    fun deleteTopic(topicId: Long) {
        viewModelScope.launch {
            repository.deleteTopic(topicId)
            _events.tryEmit("موضوع حذف کر دیا گیا")
        }
    }

    fun moveTopicOrder(index: Int, moveUp: Boolean) {
        val currentList = filteredTopics.value
        viewModelScope.launch {
            repository.moveTopicOrder(currentList, index, moveUp)
        }
    }

    fun setTopicSortMode(topicId: Long, sortByQuranOrder: Boolean) {
        viewModelScope.launch {
            repository.setTopicSortMode(topicId, sortByQuranOrder)
            _events.tryEmit(
                if (sortByQuranOrder) "آیات خودکار قرآنی ترتیب کے مطابق کر دی گئیں"
                else "ذاتی ترتیب (کسٹم آرڈر) فعال ہو گئی"
            )
        }
    }

    fun removeAyahFromTopic(crossRefId: Long) {
        viewModelScope.launch {
            repository.removeAyahFromTopic(crossRefId)
            _events.tryEmit("آیت موضوع سے ہٹا دی گئی")
        }
    }

    fun moveAyahToTopic(item: TopicAyahDisplay, targetTopicId: Long) {
        viewModelScope.launch {
            when (val res = repository.moveAyahBetweenTopics(item, targetTopicId)) {
                is AddTopicAyahResult.Added ->
                    _events.tryEmit("آیت موضوع \"${res.topicTitle}\" میں منتقل ہو گئی")
                is AddTopicAyahResult.Duplicate ->
                    _events.tryEmit("اطلاع: یہ آیت پہلے سے \"${res.topicTitle}\" میں موجود ہے")
            }
        }
    }

    fun reorderTopicAyah(index: Int, moveUp: Boolean) {
        val list = activeTopicAyahs.value
        viewModelScope.launch {
            repository.reorderTopicAyah(list, index, moveUp)
        }
    }

    fun updateTopicAyahNote(crossRefId: Long, note: String) {
        viewModelScope.launch {
            repository.updateTopicAyahNote(crossRefId, note)
            _events.tryEmit("موضوعی نوٹ محفوظ ہو گیا")
        }
    }

    fun createFolder(name: String, description: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createFolder(name, description)
            _events.tryEmit("نیا فولڈر \"$name\" بن گیا")
        }
    }

    fun updateFolder(folder: TopicFolderEntity) {
        viewModelScope.launch {
            repository.updateFolder(folder)
            _events.tryEmit("فولڈر کا نام تبدیل ہو گیا")
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
            if (_selectedFolderId.value == folderId) _selectedFolderId.value = null
            _events.tryEmit("فولڈر حذف کر دیا گیا")
        }
    }

    fun moveFolderOrder(index: Int, moveUp: Boolean) {
        val currentList = folders.value
        viewModelScope.launch {
            repository.moveFolderOrder(currentList, index, moveUp)
        }
    }

    class Factory(private val repository: IslamicHidayatRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TopicsViewModel(repository) as T
        }
    }
}
