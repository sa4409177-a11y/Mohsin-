package com.example.data.repository

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.data.local.*
import com.example.data.remote.QuranApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed interface AddTopicAyahResult {
    data class Added(val topicTitle: String) : AddTopicAyahResult
    data class Duplicate(val topicTitle: String) : AddTopicAyahResult
}

data class QuranSyncState(
    val isSyncing: Boolean = false,
    val progressMessage: String = "",
    val progressFraction: Float = 0f,
    val error: String? = null
)

data class GlobalSearchResults(
    val surahs: List<SurahEntity> = emptyList(),
    val ayahs: List<AyahEntity> = emptyList(),
    val topics: List<TopicWithMeta> = emptyList(),
    val tafseerEntries: List<TafseerEntryDisplay> = emptyList(),
    val hadithEntries: List<HadithEntryDisplay> = emptyList()
)

class IslamicHidayatRepository(
    private val context: Context,
    private val db: IslamicHidayatDatabase,
    private val api: QuranApiService
) {
    private val quranDao = db.quranDao()
    private val topicDao = db.topicDao()
    private val bookmarkDao = db.bookmarkDao()
    private val tafseerDao = db.tafseerDao()
    private val hadithDao = db.hadithDao()
    private val relationDao = db.relationDao()

    private val _syncState = MutableStateFlow(QuranSyncState())
    val syncState: StateFlow<QuranSyncState> = _syncState.asStateFlow()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        IslamicHidayatDatabase.seedInitialData(db)
    }

    // --- Quran ---
    fun getAllSurahs(): Flow<List<SurahEntity>> = quranDao.getAllSurahs()
    fun getSurahFlow(surahNumber: Int): Flow<SurahEntity?> = quranDao.getSurahFlow(surahNumber)
    fun getAyahsBySurah(surahNumber: Int): Flow<List<AyahEntity>> = quranDao.getAyahsBySurah(surahNumber)
    fun getCachedAyahCount(): Flow<Int> = quranDao.getCachedAyahCount()
    fun getCachedSurahNumbers(): Flow<List<Int>> = quranDao.getCachedSurahNumbers()
    fun getAyahsWithNotes(): Flow<List<AyahEntity>> = quranDao.getAyahsWithNotes()

    suspend fun loadSurahIfNeeded(surahNumber: Int, arabicEdition: String, forceRefresh: Boolean = false) {
        val existingCount = quranDao.countAyahsInSurah(surahNumber)
        val expected = SurahCatalog.allSurahs.find { it.number == surahNumber }?.ayahCount ?: 0
        if (!forceRefresh && existingCount >= expected && existingCount > 0) return

        val existingMap = quranDao.getAyahsBySurahOnce(surahNumber).associateBy { it.id }

        coroutineScope {
            val arabicDeferred = async { api.fetchSurah(arabicEdition, surahNumber) }
            val urduDeferred = async { api.fetchSurah(QuranApiService.URDU_TAQI_USMANI_EDITION, surahNumber) }

            val arabicList = arabicDeferred.await()
            val urduList = urduDeferred.await()
            val urduMap = urduList.associateBy { it.verse }

            val merged = arabicList.map { ar ->
                val ayahId = surahNumber * 1000 + ar.verse
                val prev = existingMap[ayahId]
                val finalUrdu = if (prev?.isCustomEdited == true) {
                    prev.urduTranslation
                } else {
                    urduMap[ar.verse]?.text ?: prev?.urduTranslation ?: ""
                }
                AyahEntity(
                    id = ayahId,
                    surahNumber = surahNumber,
                    ayahNumber = ar.verse,
                    arabicText = ar.text,
                    urduTranslation = finalUrdu,
                    arabicNormalized = normalizeArabic(ar.text),
                    personalNote = prev?.personalNote ?: "",
                    isCustomEdited = prev?.isCustomEdited ?: false
                )
            }
            if (merged.isNotEmpty()) {
                quranDao.upsertAyahs(merged)
            }
        }
    }

    suspend fun downloadCompleteQuranOffline(arabicEdition: String) {
        if (_syncState.value.isSyncing) return
        _syncState.value = QuranSyncState(
            isSyncing = true,
            progressMessage = "مستند قرآنی عربی متن ڈاؤن لوڈ ہو رہا ہے...",
            progressFraction = 0.15f
        )
        try {
            val customEdits = quranDao.getCustomEditedAyahs().associateBy { it.id }
            val notesMap = quranDao.getAyahsWithNotesOnce().associateBy { it.id }

            val arabicAll = api.fetchFullQuran(arabicEdition)
            _syncState.value = QuranSyncState(
                isSyncing = true,
                progressMessage = "مفتی محمد تقی عثمانی کا اردو ترجمہ ڈاؤن لوڈ ہو رہا ہے...",
                progressFraction = 0.55f
            )
            val urduAll = api.fetchFullQuran(QuranApiService.URDU_TAQI_USMANI_EDITION)
            val urduMap = urduAll.associateBy { it.chapter * 1000 + it.verse }

            _syncState.value = QuranSyncState(
                isSyncing = true,
                progressMessage = "تمام 6,236 آیات آف لائن محفوظ کی جا رہی ہیں...",
                progressFraction = 0.82f
            )

            val entities = arabicAll.map { ar ->
                val ayahId = ar.chapter * 1000 + ar.verse
                val custom = customEdits[ayahId]
                val note = notesMap[ayahId]?.personalNote ?: ""
                val urduText = if (custom?.isCustomEdited == true) {
                    custom.urduTranslation
                } else {
                    urduMap[ayahId]?.text ?: ""
                }
                AyahEntity(
                    id = ayahId,
                    surahNumber = ar.chapter,
                    ayahNumber = ar.verse,
                    arabicText = ar.text,
                    urduTranslation = urduText,
                    arabicNormalized = normalizeArabic(ar.text),
                    personalNote = note,
                    isCustomEdited = custom?.isCustomEdited ?: false
                )
            }

            withContext(Dispatchers.IO) {
                entities.chunked(500).forEach { chunk ->
                    quranDao.upsertAyahs(chunk)
                }
            }
            _syncState.value = QuranSyncState(
                isSyncing = false,
                progressMessage = "مکمل قرآن مجید کامیابی سے آف لائن محفوظ ہو گیا!",
                progressFraction = 1f
            )
        } catch (e: Exception) {
            _syncState.value = QuranSyncState(
                isSyncing = false,
                progressMessage = "",
                progressFraction = 0f,
                error = e.message ?: "ڈاؤن لوڈ کے دوران خرابی پیش آئی"
            )
        }
    }

    suspend fun updateAyahTranslation(ayahId: Int, newTranslation: String) {
        quranDao.updateAyahTranslation(ayahId, newTranslation)
        topicDao.updateUrduSnapshotByAyahId(ayahId, newTranslation)
    }

    suspend fun updateAyahNote(ayahId: Int, note: String) {
        quranDao.updateAyahNote(ayahId, note)
    }

    suspend fun getAyahBySurahAndNumber(surah: Int, ayah: Int): AyahEntity? {
        return quranDao.getAyahById(surah * 1000 + ayah)
    }

    // --- Topics (700+ supported) ---
    fun getAllFolders(): Flow<List<TopicFolderEntity>> = topicDao.getAllFolders()
    fun getAllTopicsWithMeta(): Flow<List<TopicWithMeta>> = topicDao.getAllTopicsWithMeta()
    fun getTopicFlow(topicId: Long): Flow<TopicEntity?> = topicDao.getTopicFlow(topicId)
    fun getTopicCount(): Flow<Int> = topicDao.getTopicCount()
    fun getTotalSavedTopicAyahsCount(): Flow<Int> = topicDao.getTotalSavedTopicAyahsCount()
    fun getTopicAyahs(topicId: Long, sortByQuranOrder: Boolean): Flow<List<TopicAyahDisplay>> =
        topicDao.getTopicAyahs(topicId, sortByQuranOrder)
    fun getTopicIdsForAyah(ayahId: Int): Flow<List<Long>> = topicDao.getTopicIdsForAyah(ayahId)

    suspend fun createFolder(name: String, description: String = ""): Long {
        val nextOrder = (topicDao.getAllFoldersOnce().maxOfOrNull { it.sortOrder } ?: 0) + 1
        return topicDao.insertFolder(
            TopicFolderEntity(name = name.trim(), description = description.trim(), sortOrder = nextOrder)
        )
    }

    suspend fun updateFolder(folder: TopicFolderEntity) = topicDao.updateFolder(folder)
    suspend fun deleteFolder(folderId: Long) = topicDao.deleteFolder(folderId)

    suspend fun moveFolderOrder(folders: List<TopicFolderEntity>, index: Int, moveUp: Boolean) {
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (index !in folders.indices || targetIndex !in folders.indices) return
        val first = folders[index]
        val second = folders[targetIndex]
        val firstOrder = if (first.sortOrder == second.sortOrder) index + 1 else first.sortOrder
        val secondOrder = if (first.sortOrder == second.sortOrder) targetIndex + 1 else second.sortOrder
        topicDao.swapFolderOrder(first.copy(sortOrder = firstOrder), second.copy(sortOrder = secondOrder))
    }

    suspend fun createTopic(title: String, folderId: Long?, description: String = ""): Long {
        val nextOrder = (topicDao.getAllTopicsOnce().maxOfOrNull { it.sortOrder } ?: 0) + 1
        return topicDao.insertTopic(
            TopicEntity(
                title = title.trim(),
                folderId = folderId,
                description = description.trim(),
                sortOrder = nextOrder
            )
        )
    }

    suspend fun renameTopic(topicId: Long, newTitle: String, newDescription: String, folderId: Long?) {
        val existing = topicDao.getTopic(topicId) ?: return
        topicDao.updateTopic(
            existing.copy(
                title = newTitle.trim(),
                description = newDescription.trim(),
                folderId = folderId,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun setTopicSortMode(topicId: Long, sortByQuranOrder: Boolean) {
        val existing = topicDao.getTopic(topicId) ?: return
        topicDao.updateTopic(existing.copy(sortByQuranOrder = sortByQuranOrder, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteTopic(topicId: Long) = topicDao.deleteTopic(topicId)

    suspend fun moveTopicOrder(topics: List<TopicWithMeta>, index: Int, moveUp: Boolean) {
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (index !in topics.indices || targetIndex !in topics.indices) return
        val first = topicDao.getTopic(topics[index].id) ?: return
        val second = topicDao.getTopic(topics[targetIndex].id) ?: return
        val firstOrder = if (first.sortOrder == second.sortOrder) index else first.sortOrder
        val secondOrder = if (first.sortOrder == second.sortOrder) targetIndex else second.sortOrder
        topicDao.swapTopicOrder(first.copy(sortOrder = firstOrder), second.copy(sortOrder = secondOrder))
    }

    suspend fun addAyahToTopic(topicId: Long, ayah: AyahEntity): AddTopicAyahResult {
        val topic = topicDao.getTopic(topicId)
            ?: return AddTopicAyahResult.Duplicate("نامعلوم موضوع")
        val existing = topicDao.findTopicAyah(topicId, ayah.id)
        if (existing != null) {
            return AddTopicAyahResult.Duplicate(topic.title)
        }
        val nextOrder = topicDao.nextCustomOrder(topicId)
        topicDao.insertTopicAyah(
            TopicAyahCrossRef(
                topicId = topicId,
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                ayahId = ayah.id,
                arabicSnapshot = "",
                urduSnapshot = ayah.urduTranslation,
                customOrder = nextOrder
            )
        )
        return AddTopicAyahResult.Added(topic.title)
    }

    suspend fun removeAyahFromTopic(crossRefId: Long) = topicDao.deleteTopicAyahById(crossRefId)

    suspend fun moveAyahBetweenTopics(item: TopicAyahDisplay, targetTopicId: Long): AddTopicAyahResult {
        val targetTopic = topicDao.getTopic(targetTopicId)
            ?: return AddTopicAyahResult.Duplicate("نامعلوم موضوع")
        val duplicate = topicDao.findTopicAyah(targetTopicId, item.ayahId)
        if (duplicate != null) {
            return AddTopicAyahResult.Duplicate(targetTopic.title)
        }
        val nextOrder = topicDao.nextCustomOrder(targetTopicId)
        topicDao.insertTopicAyah(
            TopicAyahCrossRef(
                topicId = targetTopicId,
                surahNumber = item.surahNumber,
                ayahNumber = item.ayahNumber,
                ayahId = item.ayahId,
                arabicSnapshot = "",
                urduSnapshot = item.urduSnapshot,
                customOrder = nextOrder,
                note = item.note
            )
        )
        topicDao.deleteTopicAyahById(item.id)
        return AddTopicAyahResult.Added(targetTopic.title)
    }

    suspend fun reorderTopicAyah(items: List<TopicAyahDisplay>, index: Int, moveUp: Boolean) {
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (index !in items.indices || targetIndex !in items.indices) return
        val first = items[index]
        val second = items[targetIndex]
        val firstOrder = if (first.customOrder == second.customOrder) index + 1 else first.customOrder
        val secondOrder = if (first.customOrder == second.customOrder) targetIndex + 1 else second.customOrder
        topicDao.swapTopicAyahOrder(first.id, firstOrder, second.id, secondOrder)
    }

    suspend fun updateTopicAyahNote(crossRefId: Long, note: String) {
        topicDao.updateTopicAyahNote(crossRefId, note)
    }

    // --- Bookmarks ---
    fun getAllBookmarks(): Flow<List<BookmarkEntity>> = bookmarkDao.getAllBookmarks()
    fun getBookmarkedAyahIds(): Flow<List<Int>> = bookmarkDao.getBookmarkedAyahIds()

    suspend fun toggleBookmark(ayah: AyahEntity): Boolean {
        val existing = bookmarkDao.findByAyahId(ayah.id)
        return if (existing != null) {
            bookmarkDao.deleteByAyahId(ayah.id)
            false
        } else {
            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber,
                    ayahId = ayah.id,
                    arabicText = ayah.arabicText,
                    urduTranslation = ayah.urduTranslation
                )
            )
            true
        }
    }

    suspend fun updateBookmarkNote(id: Long, note: String) = bookmarkDao.updateBookmarkNote(id, note)
    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteById(id)

    // --- Tafseer ---
    fun getAllTafseerBooks(): Flow<List<TafseerBookEntity>> = tafseerDao.getAllBooks()
    fun getTafseerBookFlow(bookId: Long): Flow<TafseerBookEntity?> = tafseerDao.getBookFlow(bookId)
    fun getTafseerEntriesForBook(bookId: Long): Flow<List<TafseerEntryDisplay>> = tafseerDao.getEntriesForBook(bookId)
    fun getTafseerEntriesForAyah(surah: Int, ayah: Int): Flow<List<TafseerEntryDisplay>> =
        tafseerDao.getEntriesForAyah(surah, ayah)

    suspend fun addTafseerBook(title: String, author: String, description: String): Long {
        val nextOrder = (tafseerDao.getAllBooksOnce().maxOfOrNull { it.sortOrder } ?: 0) + 1
        return tafseerDao.insertBook(
            TafseerBookEntity(title = title.trim(), author = author.trim(), description = description.trim(), sortOrder = nextOrder)
        )
    }

    suspend fun importTafseerPdf(uri: Uri, title: String, author: String): Long = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "tafseer_pdfs").apply { mkdirs() }
        val destFile = File(dir, "${UUID.randomUUID()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("PDF فائل کھولی نہیں جا سکی۔")

        var pageCount = 0
        runCatching {
            ParcelFileDescriptor.open(destFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount
                }
            }
        }
        val nextOrder = (tafseerDao.getAllBooksOnce().maxOfOrNull { it.sortOrder } ?: 0) + 1
        tafseerDao.insertBook(
            TafseerBookEntity(
                title = title.trim().ifEmpty { "تفسیر PDF کتاب" },
                author = author.trim(),
                description = "درآمد شدہ PDF کتاب ($pageCount صفحات)",
                pdfLocalPath = destFile.absolutePath,
                pdfPageCount = pageCount,
                sortOrder = nextOrder
            )
        )
    }

    suspend fun updateTafseerBook(book: TafseerBookEntity) = tafseerDao.updateBook(book)

    suspend fun deleteTafseerBook(book: TafseerBookEntity) = withContext(Dispatchers.IO) {
        book.pdfLocalPath?.let { path ->
            runCatching { File(path).delete() }
        }
        tafseerDao.deleteBook(book.id)
    }

    suspend fun addTafseerEntry(bookId: Long, surah: Int, ayah: Int, heading: String, content: String): Long {
        return tafseerDao.insertEntry(
            TafseerEntryEntity(
                bookId = bookId,
                surahNumber = surah,
                ayahNumber = ayah,
                heading = heading.trim(),
                content = content.trim()
            )
        )
    }

    suspend fun updateTafseerEntry(entry: TafseerEntryEntity) = tafseerDao.updateEntry(entry)
    suspend fun deleteTafseerEntry(entryId: Long) = tafseerDao.deleteEntry(entryId)

    // --- Hadith ---
    fun getAllHadithBooks(): Flow<List<HadithBookEntity>> = hadithDao.getAllBooks()
    fun getHadithBookFlow(bookId: Long): Flow<HadithBookEntity?> = hadithDao.getBookFlow(bookId)
    fun getHadithsByBook(bookId: Long): Flow<List<HadithEntryDisplay>> = hadithDao.getHadithsByBook(bookId)

    suspend fun addHadithBook(title: String, compiler: String, description: String): Long {
        val nextOrder = (hadithDao.getAllBooksOnce().maxOfOrNull { it.sortOrder } ?: 0) + 1
        return hadithDao.insertBook(
            HadithBookEntity(title = title.trim(), compiler = compiler.trim(), description = description.trim(), sortOrder = nextOrder)
        )
    }

    suspend fun updateHadithBook(book: HadithBookEntity) = hadithDao.updateBook(book)
    suspend fun deleteHadithBook(bookId: Long) = hadithDao.deleteBook(bookId)

    suspend fun addHadithEntry(
        bookId: Long,
        hadithNumber: String,
        chapterTitle: String,
        arabicText: String,
        urduTranslation: String,
        narrator: String
    ): Long {
        return hadithDao.insertHadith(
            HadithEntryEntity(
                bookId = bookId,
                hadithNumber = hadithNumber.trim(),
                chapterTitle = chapterTitle.trim(),
                arabicText = arabicText.trim(),
                urduTranslation = urduTranslation.trim(),
                narrator = narrator.trim()
            )
        )
    }

    suspend fun deleteHadithEntry(entryId: Long) = hadithDao.deleteHadith(entryId)

    // --- Ayah Relations ---
    fun getRelationsForAyah(ayahId: Int): Flow<List<AyahRelationEntity>> = relationDao.getRelationsForAyah(ayahId)
    fun getAllRelations(): Flow<List<AyahRelationEntity>> = relationDao.getAllRelations()

    suspend fun addAyahRelation(fromSurah: Int, fromAyah: Int, toSurah: Int, toAyah: Int, note: String) {
        relationDao.insertRelation(
            AyahRelationEntity(
                fromAyahId = fromSurah * 1000 + fromAyah,
                toAyahId = toSurah * 1000 + toAyah,
                relationNote = note.trim()
            )
        )
    }

    suspend fun deleteAyahRelation(id: Long) = relationDao.deleteRelation(id)

    // --- Global Search ---
    suspend fun globalSearch(rawQuery: String): GlobalSearchResults = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return@withContext GlobalSearchResults()

        val normalized = normalizeArabic(query)

        // Check direct Surah:Ayah reference like "2:255" or "2 255"
        val refMatch = Regex("^(\\d{1,3})\\s*[:\\-]\\s*(\\d{1,3})$").find(query)
        val directAyah = if (refMatch != null) {
            val s = refMatch.groupValues[1].toIntOrNull() ?: 0
            val a = refMatch.groupValues[2].toIntOrNull() ?: 0
            if (s in 1..114 && a >= 1) quranDao.getAyahById(s * 1000 + a) else null
        } else null

        val ayahsFound = buildList {
            if (directAyah != null) add(directAyah)
            val searched = quranDao.searchAyahs(query, normalized)
            searched.forEach { if (it.id != directAyah?.id) add(it) }
        }

        val allSurahs = SurahCatalog.allSurahs.filter {
            it.nameUrdu.contains(query, ignoreCase = true) ||
                it.nameArabic.contains(query, ignoreCase = true) ||
                it.nameEnglish.contains(query, ignoreCase = true) ||
                it.number.toString() == query
        }

        val topicsMatched = topicDao.getAllTopicsOnce()
            .filter { it.title.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true) }
            .map { t ->
                TopicWithMeta(
                    id = t.id,
                    folderId = t.folderId,
                    parentTopicId = t.parentTopicId,
                    title = t.title,
                    description = t.description,
                    sortOrder = t.sortOrder,
                    sortByQuranOrder = t.sortByQuranOrder,
                    createdAt = t.createdAt,
                    updatedAt = t.updatedAt,
                    ayahCount = 0,
                    folderName = null
                )
            }

        val tafseerMatched = tafseerDao.searchEntries(query)
        val hadithMatched = hadithDao.searchHadiths(query)

        GlobalSearchResults(
            surahs = allSurahs,
            ayahs = ayahsFound,
            topics = topicsMatched,
            tafseerEntries = tafseerMatched,
            hadithEntries = hadithMatched
        )
    }

    companion object {
        private val ARABIC_DIACRITICS = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")

        fun normalizeArabic(input: String): String {
            return input
                .replace(ARABIC_DIACRITICS, "")
                .replace('أ', 'ا')
                .replace('إ', 'ا')
                .replace('آ', 'ا')
                .replace('ٱ', 'ا')
                .replace('ى', 'ي')
                .replace('ة', 'ه')
                .trim()
        }
    }
}
