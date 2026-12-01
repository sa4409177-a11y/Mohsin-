package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {
    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun getAllSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT * FROM surahs WHERE number = :surahNumber LIMIT 1")
    fun getSurahFlow(surahNumber: Int): Flow<SurahEntity?>

    @Query("SELECT * FROM surahs WHERE number = :surahNumber LIMIT 1")
    suspend fun getSurah(surahNumber: Int): SurahEntity?

    @Query(
        "SELECT * FROM surahs WHERE nameUrdu LIKE '%' || :query || '%' OR nameArabic LIKE '%' || :query || '%' OR nameEnglish LIKE '%' || :query || '%' OR CAST(number AS TEXT) = :query ORDER BY number ASC"
    )
    fun searchSurahs(query: String): Flow<List<SurahEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    fun getAyahsBySurah(surahNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getAyahsBySurahOnce(surahNumber: Int): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE id = :ayahId LIMIT 1")
    suspend fun getAyahById(ayahId: Int): AyahEntity?

    @Query("SELECT COUNT(*) FROM ayahs WHERE surahNumber = :surahNumber")
    suspend fun countAyahsInSurah(surahNumber: Int): Int

    @Query("SELECT COUNT(*) FROM ayahs")
    fun getCachedAyahCount(): Flow<Int>

    @Query("SELECT DISTINCT surahNumber FROM ayahs")
    fun getCachedSurahNumbers(): Flow<List<Int>>

    @Query("SELECT * FROM ayahs WHERE personalNote != '' ORDER BY surahNumber ASC, ayahNumber ASC")
    fun getAyahsWithNotes(): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE isCustomEdited = 1")
    suspend fun getCustomEditedAyahs(): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE personalNote != ''")
    suspend fun getAyahsWithNotesOnce(): List<AyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAyahs(ayahs: List<AyahEntity>)

    @Update
    suspend fun updateAyah(ayah: AyahEntity)

    @Query("UPDATE ayahs SET urduTranslation = :translation, isCustomEdited = 1 WHERE id = :ayahId")
    suspend fun updateAyahTranslation(ayahId: Int, translation: String)

    @Query("UPDATE ayahs SET personalNote = :note WHERE id = :ayahId")
    suspend fun updateAyahNote(ayahId: Int, note: String)

    @Query(
        "SELECT * FROM ayahs WHERE urduTranslation LIKE '%' || :query || '%' OR arabicText LIKE '%' || :query || '%' OR arabicNormalized LIKE '%' || :normalizedQuery || '%' ORDER BY surahNumber ASC, ayahNumber ASC LIMIT 120"
    )
    suspend fun searchAyahs(query: String, normalizedQuery: String): List<AyahEntity>
}

@Dao
interface TopicDao {
    @Query("SELECT * FROM topic_folders ORDER BY sortOrder ASC, id ASC")
    fun getAllFolders(): Flow<List<TopicFolderEntity>>

    @Query("SELECT * FROM topic_folders ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllFoldersOnce(): List<TopicFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: TopicFolderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolders(folders: List<TopicFolderEntity>)

    @Update
    suspend fun updateFolder(folder: TopicFolderEntity)

    @Query("DELETE FROM topic_folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query(
        """
        SELECT t.*, 
        (SELECT COUNT(*) FROM topic_ayahs ta WHERE ta.topicId = t.id) AS ayahCount,
        (SELECT tf.name FROM topic_folders tf WHERE tf.id = t.folderId) AS folderName
        FROM topics t
        ORDER BY t.sortOrder ASC, t.id ASC
        """
    )
    fun getAllTopicsWithMeta(): Flow<List<TopicWithMeta>>

    @Query("SELECT * FROM topics ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllTopicsOnce(): List<TopicEntity>

    @Query("SELECT * FROM topics WHERE id = :topicId LIMIT 1")
    fun getTopicFlow(topicId: Long): Flow<TopicEntity?>

    @Query("SELECT * FROM topics WHERE id = :topicId LIMIT 1")
    suspend fun getTopic(topicId: Long): TopicEntity?

    @Query("SELECT COUNT(*) FROM topics")
    fun getTopicCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM topic_ayahs")
    fun getTotalSavedTopicAyahsCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopic(topic: TopicEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopics(topics: List<TopicEntity>)

    @Update
    suspend fun updateTopic(topic: TopicEntity)

    @Query("DELETE FROM topics WHERE id = :topicId")
    suspend fun deleteTopic(topicId: Long)

    @Query("DELETE FROM topics")
    suspend fun deleteAllTopics()

    @Query("DELETE FROM topic_folders")
    suspend fun deleteAllFolders()

    @Query(
        """
        SELECT ta.id, ta.topicId, ta.surahNumber, ta.ayahNumber, ta.ayahId,
        ta.arabicSnapshot, ta.urduSnapshot, ta.customOrder, ta.note,
        s.nameUrdu AS surahNameUrdu, s.nameArabic AS surahNameArabic
        FROM topic_ayahs ta
        INNER JOIN surahs s ON s.number = ta.surahNumber
        WHERE ta.topicId = :topicId
        ORDER BY 
            CASE WHEN :sortByQuranOrder = 1 THEN ta.surahNumber ELSE 0 END ASC,
            CASE WHEN :sortByQuranOrder = 1 THEN ta.ayahNumber ELSE 0 END ASC,
            CASE WHEN :sortByQuranOrder = 0 THEN ta.customOrder ELSE 0 END ASC,
            ta.id ASC
        """
    )
    fun getTopicAyahs(topicId: Long, sortByQuranOrder: Boolean): Flow<List<TopicAyahDisplay>>

    @Query("SELECT * FROM topic_ayahs ORDER BY topicId ASC, customOrder ASC, id ASC")
    suspend fun getAllTopicAyahsOnce(): List<TopicAyahCrossRef>

    @Query("SELECT * FROM topic_ayahs WHERE topicId = :topicId AND ayahId = :ayahId LIMIT 1")
    suspend fun findTopicAyah(topicId: Long, ayahId: Int): TopicAyahCrossRef?

    @Query("SELECT topicId FROM topic_ayahs WHERE ayahId = :ayahId")
    fun getTopicIdsForAyah(ayahId: Int): Flow<List<Long>>

    @Query("SELECT COALESCE(MAX(customOrder), 0) + 1 FROM topic_ayahs WHERE topicId = :topicId")
    suspend fun nextCustomOrder(topicId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTopicAyah(crossRef: TopicAyahCrossRef): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTopicAyahs(crossRefs: List<TopicAyahCrossRef>)

    @Query("DELETE FROM topic_ayahs WHERE id = :crossRefId")
    suspend fun deleteTopicAyahById(crossRefId: Long)

    @Query("UPDATE topic_ayahs SET customOrder = :customOrder WHERE id = :crossRefId")
    suspend fun updateTopicAyahOrder(crossRefId: Long, customOrder: Int)

    @Query("UPDATE topic_ayahs SET note = :note WHERE id = :crossRefId")
    suspend fun updateTopicAyahNote(crossRefId: Long, note: String)

    @Query("UPDATE topic_ayahs SET urduSnapshot = :urduSnapshot WHERE ayahId = :ayahId")
    suspend fun updateUrduSnapshotByAyahId(ayahId: Int, urduSnapshot: String)

    @Transaction
    suspend fun swapTopicAyahOrder(firstId: Long, firstOrder: Int, secondId: Long, secondOrder: Int) {
        updateTopicAyahOrder(firstId, secondOrder)
        updateTopicAyahOrder(secondId, firstOrder)
    }

    @Transaction
    suspend fun swapTopicOrder(first: TopicEntity, second: TopicEntity) {
        updateTopic(first.copy(sortOrder = second.sortOrder))
        updateTopic(second.copy(sortOrder = first.sortOrder))
    }

    @Transaction
    suspend fun swapFolderOrder(first: TopicFolderEntity, second: TopicFolderEntity) {
        updateFolder(first.copy(sortOrder = second.sortOrder))
        updateFolder(second.copy(sortOrder = first.sortOrder))
    }
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    suspend fun getAllBookmarksOnce(): List<BookmarkEntity>

    @Query("SELECT ayahId FROM bookmarks")
    fun getBookmarkedAyahIds(): Flow<List<Int>>

    @Query("SELECT * FROM bookmarks WHERE ayahId = :ayahId LIMIT 1")
    suspend fun findByAyahId(ayahId: Int): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(bookmarks: List<BookmarkEntity>)

    @Query("UPDATE bookmarks SET note = :note WHERE id = :bookmarkId")
    suspend fun updateBookmarkNote(bookmarkId: Long, note: String)

    @Query("DELETE FROM bookmarks WHERE ayahId = :ayahId")
    suspend fun deleteByAyahId(ayahId: Int)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmarks")
    suspend fun deleteAll()
}

@Dao
interface TafseerDao {
    @Query("SELECT * FROM tafseer_books ORDER BY sortOrder ASC, id ASC")
    fun getAllBooks(): Flow<List<TafseerBookEntity>>

    @Query("SELECT * FROM tafseer_books ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllBooksOnce(): List<TafseerBookEntity>

    @Query("SELECT * FROM tafseer_books WHERE id = :bookId LIMIT 1")
    fun getBookFlow(bookId: Long): Flow<TafseerBookEntity?>

    @Query("SELECT * FROM tafseer_books WHERE id = :bookId LIMIT 1")
    suspend fun getBook(bookId: Long): TafseerBookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: TafseerBookEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<TafseerBookEntity>)

    @Update
    suspend fun updateBook(book: TafseerBookEntity)

    @Query("DELETE FROM tafseer_books WHERE id = :bookId")
    suspend fun deleteBook(bookId: Long)

    @Query("DELETE FROM tafseer_books")
    suspend fun deleteAllBooks()

    @Query(
        """
        SELECT te.id, te.bookId, tb.title AS bookTitle, te.surahNumber, te.ayahNumber, te.heading, te.content, te.createdAt
        FROM tafseer_entries te
        INNER JOIN tafseer_books tb ON tb.id = te.bookId
        WHERE te.bookId = :bookId
        ORDER BY te.surahNumber ASC, te.ayahNumber ASC, te.id ASC
        """
    )
    fun getEntriesForBook(bookId: Long): Flow<List<TafseerEntryDisplay>>

    @Query(
        """
        SELECT te.id, te.bookId, tb.title AS bookTitle, te.surahNumber, te.ayahNumber, te.heading, te.content, te.createdAt
        FROM tafseer_entries te
        INNER JOIN tafseer_books tb ON tb.id = te.bookId
        WHERE te.surahNumber = :surahNumber AND te.ayahNumber = :ayahNumber
        ORDER BY tb.sortOrder ASC, te.id ASC
        """
    )
    fun getEntriesForAyah(surahNumber: Int, ayahNumber: Int): Flow<List<TafseerEntryDisplay>>

    @Query(
        """
        SELECT te.id, te.bookId, tb.title AS bookTitle, te.surahNumber, te.ayahNumber, te.heading, te.content, te.createdAt
        FROM tafseer_entries te
        INNER JOIN tafseer_books tb ON tb.id = te.bookId
        WHERE te.heading LIKE '%' || :query || '%' OR te.content LIKE '%' || :query || '%'
        ORDER BY te.surahNumber ASC, te.ayahNumber ASC
        LIMIT 100
        """
    )
    suspend fun searchEntries(query: String): List<TafseerEntryDisplay>

    @Query("SELECT * FROM tafseer_entries ORDER BY id ASC")
    suspend fun getAllEntriesOnce(): List<TafseerEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: TafseerEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<TafseerEntryEntity>)

    @Update
    suspend fun updateEntry(entry: TafseerEntryEntity)

    @Query("DELETE FROM tafseer_entries WHERE id = :entryId")
    suspend fun deleteEntry(entryId: Long)
}

@Dao
interface HadithDao {
    @Query("SELECT * FROM hadith_books ORDER BY sortOrder ASC, id ASC")
    fun getAllBooks(): Flow<List<HadithBookEntity>>

    @Query("SELECT * FROM hadith_books ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllBooksOnce(): List<HadithBookEntity>

    @Query("SELECT * FROM hadith_books WHERE id = :bookId LIMIT 1")
    fun getBookFlow(bookId: Long): Flow<HadithBookEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: HadithBookEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<HadithBookEntity>)

    @Update
    suspend fun updateBook(book: HadithBookEntity)

    @Query("DELETE FROM hadith_books WHERE id = :bookId")
    suspend fun deleteBook(bookId: Long)

    @Query("DELETE FROM hadith_books")
    suspend fun deleteAllBooks()

    @Query(
        """
        SELECT he.id, he.bookId, hb.title AS bookTitle, he.hadithNumber, he.chapterTitle, he.arabicText, he.urduTranslation, he.narrator
        FROM hadith_entries he
        INNER JOIN hadith_books hb ON hb.id = he.bookId
        WHERE he.bookId = :bookId
        ORDER BY he.id ASC
        """
    )
    fun getHadithsByBook(bookId: Long): Flow<List<HadithEntryDisplay>>

    @Query(
        """
        SELECT he.id, he.bookId, hb.title AS bookTitle, he.hadithNumber, he.chapterTitle, he.arabicText, he.urduTranslation, he.narrator
        FROM hadith_entries he
        INNER JOIN hadith_books hb ON hb.id = he.bookId
        WHERE he.arabicText LIKE '%' || :query || '%' OR he.urduTranslation LIKE '%' || :query || '%' OR he.chapterTitle LIKE '%' || :query || '%' OR he.hadithNumber LIKE '%' || :query || '%'
        LIMIT 80
        """
    )
    suspend fun searchHadiths(query: String): List<HadithEntryDisplay>

    @Query("SELECT * FROM hadith_entries ORDER BY id ASC")
    suspend fun getAllEntriesOnce(): List<HadithEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHadith(entry: HadithEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHadiths(entries: List<HadithEntryEntity>)

    @Update
    suspend fun updateHadith(entry: HadithEntryEntity)

    @Query("DELETE FROM hadith_entries WHERE id = :entryId")
    suspend fun deleteHadith(entryId: Long)
}

@Dao
interface RelationDao {
    @Query("SELECT * FROM ayah_relations WHERE fromAyahId = :ayahId OR toAyahId = :ayahId ORDER BY id DESC")
    fun getRelationsForAyah(ayahId: Int): Flow<List<AyahRelationEntity>>

    @Query("SELECT * FROM ayah_relations ORDER BY id DESC")
    fun getAllRelations(): Flow<List<AyahRelationEntity>>

    @Query("SELECT * FROM ayah_relations ORDER BY id ASC")
    suspend fun getAllRelationsOnce(): List<AyahRelationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelation(relation: AyahRelationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelations(relations: List<AyahRelationEntity>)

    @Query("DELETE FROM ayah_relations WHERE id = :id")
    suspend fun deleteRelation(id: Long)

    @Query("DELETE FROM ayah_relations")
    suspend fun deleteAllRelations()
}
