package com.example.data.repository

import com.example.data.local.*
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val foldersCount: Int,
    val topicsCount: Int,
    val topicAyahsCount: Int,
    val bookmarksCount: Int,
    val tafseerBooksCount: Int,
    val tafseerEntriesCount: Int,
    val hadithBooksCount: Int,
    val hadithEntriesCount: Int,
    val customAyahEditsCount: Int,
    val relationsCount: Int
)

class BackupManager(private val db: IslamicHidayatDatabase) {

    suspend fun exportToJsonString(): String {
        val root = JSONObject()
        root.put("app", "Islamic Hidayat")
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        // Folders
        val foldersArr = JSONArray()
        db.topicDao().getAllFoldersOnce().forEach { f ->
            foldersArr.put(JSONObject().apply {
                put("id", f.id)
                put("name", f.name)
                put("description", f.description)
                put("sortOrder", f.sortOrder)
                put("createdAt", f.createdAt)
            })
        }
        root.put("folders", foldersArr)

        // Topics
        val topicsArr = JSONArray()
        db.topicDao().getAllTopicsOnce().forEach { t ->
            topicsArr.put(JSONObject().apply {
                put("id", t.id)
                put("folderId", t.folderId ?: JSONObject.NULL)
                put("parentTopicId", t.parentTopicId ?: JSONObject.NULL)
                put("title", t.title)
                put("description", t.description)
                put("sortOrder", t.sortOrder)
                put("sortByQuranOrder", t.sortByQuranOrder)
                put("createdAt", t.createdAt)
                put("updatedAt", t.updatedAt)
            })
        }
        root.put("topics", topicsArr)

        // Topic Ayahs
        val topicAyahsArr = JSONArray()
        db.topicDao().getAllTopicAyahsOnce().forEach { ta ->
            topicAyahsArr.put(JSONObject().apply {
                put("topicId", ta.topicId)
                put("surahNumber", ta.surahNumber)
                put("ayahNumber", ta.ayahNumber)
                put("ayahId", ta.ayahId)
                put("arabicSnapshot", ta.arabicSnapshot)
                put("urduSnapshot", ta.urduSnapshot)
                put("customOrder", ta.customOrder)
                put("note", ta.note)
                put("addedAt", ta.addedAt)
            })
        }
        root.put("topicAyahs", topicAyahsArr)

        // Bookmarks
        val bookmarksArr = JSONArray()
        db.bookmarkDao().getAllBookmarksOnce().forEach { b ->
            bookmarksArr.put(JSONObject().apply {
                put("surahNumber", b.surahNumber)
                put("ayahNumber", b.ayahNumber)
                put("ayahId", b.ayahId)
                put("arabicText", b.arabicText)
                put("urduTranslation", b.urduTranslation)
                put("note", b.note)
                put("createdAt", b.createdAt)
            })
        }
        root.put("bookmarks", bookmarksArr)

        // Custom edited ayahs & notes
        val ayahOverrides = mutableMapOf<Int, AyahEntity>()
        db.quranDao().getCustomEditedAyahs().forEach { ayahOverrides[it.id] = it }
        db.quranDao().getAyahsWithNotesOnce().forEach { ayahOverrides[it.id] = it }
        val customAyahsArr = JSONArray()
        ayahOverrides.values.forEach { a ->
            customAyahsArr.put(JSONObject().apply {
                put("id", a.id)
                put("surahNumber", a.surahNumber)
                put("ayahNumber", a.ayahNumber)
                put("arabicText", a.arabicText)
                put("urduTranslation", a.urduTranslation)
                put("personalNote", a.personalNote)
                put("isCustomEdited", a.isCustomEdited)
            })
        }
        root.put("customAyahs", customAyahsArr)

        // Tafseer books & entries
        val tBooksArr = JSONArray()
        db.tafseerDao().getAllBooksOnce().forEach { b ->
            tBooksArr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("author", b.author)
                put("description", b.description)
                put("sortOrder", b.sortOrder)
                put("createdAt", b.createdAt)
            })
        }
        root.put("tafseerBooks", tBooksArr)

        val tEntriesArr = JSONArray()
        db.tafseerDao().getAllEntriesOnce().forEach { e ->
            tEntriesArr.put(JSONObject().apply {
                put("bookId", e.bookId)
                put("surahNumber", e.surahNumber)
                put("ayahNumber", e.ayahNumber)
                put("heading", e.heading)
                put("content", e.content)
                put("createdAt", e.createdAt)
            })
        }
        root.put("tafseerEntries", tEntriesArr)

        // Hadith books & entries
        val hBooksArr = JSONArray()
        db.hadithDao().getAllBooksOnce().forEach { b ->
            hBooksArr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("compiler", b.compiler)
                put("description", b.description)
                put("sortOrder", b.sortOrder)
                put("createdAt", b.createdAt)
            })
        }
        root.put("hadithBooks", hBooksArr)

        val hEntriesArr = JSONArray()
        db.hadithDao().getAllEntriesOnce().forEach { e ->
            hEntriesArr.put(JSONObject().apply {
                put("bookId", e.bookId)
                put("hadithNumber", e.hadithNumber)
                put("chapterTitle", e.chapterTitle)
                put("arabicText", e.arabicText)
                put("urduTranslation", e.urduTranslation)
                put("narrator", e.narrator)
                put("createdAt", e.createdAt)
            })
        }
        root.put("hadithEntries", hEntriesArr)

        // Relations
        val relationsArr = JSONArray()
        db.relationDao().getAllRelationsOnce().forEach { r ->
            relationsArr.put(JSONObject().apply {
                put("fromAyahId", r.fromAyahId)
                put("toAyahId", r.toAyahId)
                put("relationNote", r.relationNote)
                put("createdAt", r.createdAt)
            })
        }
        root.put("ayahRelations", relationsArr)

        return root.toString(2)
    }

    suspend fun restoreFromJsonString(jsonStr: String, replaceExisting: Boolean): BackupSummary {
        val root = JSONObject(jsonStr)
        if (root.optString("app") != "Islamic Hidayat" && !root.has("topics")) {
            throw IllegalArgumentException("یہ بیک اپ فائل درست فارمیٹ میں نہیں ہے۔")
        }

        if (replaceExisting) {
            db.topicDao().deleteAllTopics()
            db.topicDao().deleteAllFolders()
            db.bookmarkDao().deleteAll()
            db.tafseerDao().deleteAllBooks()
            db.hadithDao().deleteAllBooks()
            db.relationDao().deleteAllRelations()
        }

        val folderIdMap = mutableMapOf<Long, Long>()
        val foldersArr = root.optJSONArray("folders") ?: JSONArray()
        for (i in 0 until foldersArr.length()) {
            val obj = foldersArr.getJSONObject(i)
            val oldId = obj.optLong("id", 0L)
            val newId = db.topicDao().insertFolder(
                TopicFolderEntity(
                    name = obj.getString("name"),
                    description = obj.optString("description", ""),
                    sortOrder = obj.optInt("sortOrder", i),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
            if (oldId > 0) folderIdMap[oldId] = newId
        }

        val topicIdMap = mutableMapOf<Long, Long>()
        val topicsArr = root.optJSONArray("topics") ?: JSONArray()
        for (i in 0 until topicsArr.length()) {
            val obj = topicsArr.getJSONObject(i)
            val oldId = obj.optLong("id", 0L)
            val oldFolderId = if (obj.isNull("folderId")) null else obj.optLong("folderId")
            val mappedFolderId = oldFolderId?.let { folderIdMap[it] }
            val newId = db.topicDao().insertTopic(
                TopicEntity(
                    folderId = mappedFolderId,
                    parentTopicId = if (obj.isNull("parentTopicId")) null else obj.optLong("parentTopicId"),
                    title = obj.getString("title"),
                    description = obj.optString("description", ""),
                    sortOrder = obj.optInt("sortOrder", i),
                    sortByQuranOrder = obj.optBoolean("sortByQuranOrder", true),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
            if (oldId > 0) topicIdMap[oldId] = newId
        }

        var topicAyahCount = 0
        val topicAyahsArr = root.optJSONArray("topicAyahs") ?: JSONArray()
        val crossRefsToInsert = mutableListOf<TopicAyahCrossRef>()
        for (i in 0 until topicAyahsArr.length()) {
            val obj = topicAyahsArr.getJSONObject(i)
            val oldTopicId = obj.optLong("topicId", 0L)
            val mappedTopicId = topicIdMap[oldTopicId] ?: continue
            crossRefsToInsert.add(
                TopicAyahCrossRef(
                    topicId = mappedTopicId,
                    surahNumber = obj.getInt("surahNumber"),
                    ayahNumber = obj.getInt("ayahNumber"),
                    ayahId = obj.getInt("ayahId"),
                    arabicSnapshot = obj.optString("arabicSnapshot", ""),
                    urduSnapshot = obj.optString("urduSnapshot", ""),
                    customOrder = obj.optInt("customOrder", i),
                    note = obj.optString("note", ""),
                    addedAt = obj.optLong("addedAt", System.currentTimeMillis())
                )
            )
            topicAyahCount++
        }
        if (crossRefsToInsert.isNotEmpty()) {
            db.topicDao().insertTopicAyahs(crossRefsToInsert)
        }

        val bookmarksArr = root.optJSONArray("bookmarks") ?: JSONArray()
        val bookmarks = mutableListOf<BookmarkEntity>()
        for (i in 0 until bookmarksArr.length()) {
            val obj = bookmarksArr.getJSONObject(i)
            bookmarks.add(
                BookmarkEntity(
                    surahNumber = obj.getInt("surahNumber"),
                    ayahNumber = obj.getInt("ayahNumber"),
                    ayahId = obj.getInt("ayahId"),
                    arabicText = obj.optString("arabicText", ""),
                    urduTranslation = obj.optString("urduTranslation", ""),
                    note = obj.optString("note", ""),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        if (bookmarks.isNotEmpty()) {
            db.bookmarkDao().insertBookmarks(bookmarks)
        }

        val customAyahsArr = root.optJSONArray("customAyahs") ?: JSONArray()
        for (i in 0 until customAyahsArr.length()) {
            val obj = customAyahsArr.getJSONObject(i)
            val id = obj.getInt("id")
            val existing = db.quranDao().getAyahById(id)
            if (existing != null) {
                db.quranDao().updateAyah(
                    existing.copy(
                        urduTranslation = obj.optString("urduTranslation", existing.urduTranslation),
                        personalNote = obj.optString("personalNote", existing.personalNote),
                        isCustomEdited = obj.optBoolean("isCustomEdited", existing.isCustomEdited)
                    )
                )
            } else {
                val arabic = obj.optString("arabicText", "")
                db.quranDao().upsertAyahs(
                    listOf(
                        AyahEntity(
                            id = id,
                            surahNumber = obj.getInt("surahNumber"),
                            ayahNumber = obj.getInt("ayahNumber"),
                            arabicText = arabic,
                            urduTranslation = obj.optString("urduTranslation", ""),
                            arabicNormalized = IslamicHidayatRepository.normalizeArabic(arabic),
                            personalNote = obj.optString("personalNote", ""),
                            isCustomEdited = obj.optBoolean("isCustomEdited", false)
                        )
                    )
                )
            }
        }

        val tBookMap = mutableMapOf<Long, Long>()
        val tBooksArr = root.optJSONArray("tafseerBooks") ?: JSONArray()
        for (i in 0 until tBooksArr.length()) {
            val obj = tBooksArr.getJSONObject(i)
            val oldId = obj.optLong("id", 0L)
            val newId = db.tafseerDao().insertBook(
                TafseerBookEntity(
                    title = obj.getString("title"),
                    author = obj.optString("author", ""),
                    description = obj.optString("description", ""),
                    sortOrder = obj.optInt("sortOrder", i),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
            if (oldId > 0) tBookMap[oldId] = newId
        }

        val tEntriesArr = root.optJSONArray("tafseerEntries") ?: JSONArray()
        val tEntries = mutableListOf<TafseerEntryEntity>()
        for (i in 0 until tEntriesArr.length()) {
            val obj = tEntriesArr.getJSONObject(i)
            val mappedBook = tBookMap[obj.optLong("bookId", 0L)] ?: continue
            tEntries.add(
                TafseerEntryEntity(
                    bookId = mappedBook,
                    surahNumber = obj.optInt("surahNumber", 0),
                    ayahNumber = obj.optInt("ayahNumber", 0),
                    heading = obj.optString("heading", ""),
                    content = obj.optString("content", ""),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        if (tEntries.isNotEmpty()) db.tafseerDao().insertEntries(tEntries)

        val hBookMap = mutableMapOf<Long, Long>()
        val hBooksArr = root.optJSONArray("hadithBooks") ?: JSONArray()
        for (i in 0 until hBooksArr.length()) {
            val obj = hBooksArr.getJSONObject(i)
            val oldId = obj.optLong("id", 0L)
            val newId = db.hadithDao().insertBook(
                HadithBookEntity(
                    title = obj.getString("title"),
                    compiler = obj.optString("compiler", ""),
                    description = obj.optString("description", ""),
                    sortOrder = obj.optInt("sortOrder", i),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
            if (oldId > 0) hBookMap[oldId] = newId
        }

        val hEntriesArr = root.optJSONArray("hadithEntries") ?: JSONArray()
        val hEntries = mutableListOf<HadithEntryEntity>()
        for (i in 0 until hEntriesArr.length()) {
            val obj = hEntriesArr.getJSONObject(i)
            val mappedBook = hBookMap[obj.optLong("bookId", 0L)] ?: continue
            hEntries.add(
                HadithEntryEntity(
                    bookId = mappedBook,
                    hadithNumber = obj.optString("hadithNumber", ""),
                    chapterTitle = obj.optString("chapterTitle", ""),
                    arabicText = obj.optString("arabicText", ""),
                    urduTranslation = obj.optString("urduTranslation", ""),
                    narrator = obj.optString("narrator", ""),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        if (hEntries.isNotEmpty()) db.hadithDao().insertHadiths(hEntries)

        val relationsArr = root.optJSONArray("ayahRelations") ?: JSONArray()
        val relations = mutableListOf<AyahRelationEntity>()
        for (i in 0 until relationsArr.length()) {
            val obj = relationsArr.getJSONObject(i)
            relations.add(
                AyahRelationEntity(
                    fromAyahId = obj.getInt("fromAyahId"),
                    toAyahId = obj.getInt("toAyahId"),
                    relationNote = obj.optString("relationNote", ""),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        if (relations.isNotEmpty()) db.relationDao().insertRelations(relations)

        return BackupSummary(
            foldersCount = foldersArr.length(),
            topicsCount = topicsArr.length(),
            topicAyahsCount = topicAyahCount,
            bookmarksCount = bookmarks.size,
            tafseerBooksCount = tBooksArr.length(),
            tafseerEntriesCount = tEntries.size,
            hadithBooksCount = hBooksArr.length(),
            hadithEntriesCount = hEntries.size,
            customAyahEditsCount = customAyahsArr.length(),
            relationsCount = relations.size
        )
    }
}
