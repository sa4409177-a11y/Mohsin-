package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val nameArabic: String,
    val nameUrdu: String,
    val nameEnglish: String,
    val revelationType: String,
    val ayahCount: Int
)

@Entity(
    tableName = "ayahs",
    indices = [
        Index(value = ["surahNumber"]),
        Index(value = ["surahNumber", "ayahNumber"], unique = true)
    ]
)
data class AyahEntity(
    @PrimaryKey val id: Int, // surahNumber * 1000 + ayahNumber
    val surahNumber: Int,
    val ayahNumber: Int,
    val arabicText: String,
    val urduTranslation: String,
    val arabicNormalized: String,
    val personalNote: String = "",
    val isCustomEdited: Boolean = false
)

@Entity(tableName = "topic_folders")
data class TopicFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "topics",
    foreignKeys = [
        ForeignKey(
            entity = TopicFolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["folderId"]), Index(value = ["parentTopicId"])]
)
data class TopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long? = null,
    val parentTopicId: Long? = null,
    val title: String,
    val description: String = "",
    val sortOrder: Int = 0,
    val sortByQuranOrder: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "topic_ayahs",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["topicId"]),
        Index(value = ["ayahId"]),
        Index(value = ["topicId", "ayahId"], unique = true)
    ]
)
data class TopicAyahCrossRef(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topicId: Long,
    val surahNumber: Int,
    val ayahNumber: Int,
    val ayahId: Int,
    val arabicSnapshot: String,
    val urduSnapshot: String,
    val customOrder: Int = 0,
    val note: String = "",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["ayahId"], unique = true)]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surahNumber: Int,
    val ayahNumber: Int,
    val ayahId: Int,
    val arabicText: String,
    val urduTranslation: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tafseer_books")
data class TafseerBookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String = "",
    val description: String = "",
    val pdfLocalPath: String? = null,
    val pdfPageCount: Int = 0,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tafseer_entries",
    foreignKeys = [
        ForeignKey(
            entity = TafseerBookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bookId"]), Index(value = ["surahNumber", "ayahNumber"])]
)
data class TafseerEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val surahNumber: Int = 0,
    val ayahNumber: Int = 0,
    val heading: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "hadith_books")
data class HadithBookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val compiler: String = "",
    val description: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "hadith_entries",
    foreignKeys = [
        ForeignKey(
            entity = HadithBookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["bookId"])]
)
data class HadithEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val hadithNumber: String,
    val chapterTitle: String = "",
    val arabicText: String,
    val urduTranslation: String,
    val narrator: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ayah_relations",
    indices = [Index(value = ["fromAyahId"]), Index(value = ["toAyahId"])]
)
data class AyahRelationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromAyahId: Int,
    val toAyahId: Int,
    val relationNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class TopicWithMeta(
    val id: Long,
    val folderId: Long?,
    val parentTopicId: Long?,
    val title: String,
    val description: String,
    val sortOrder: Int,
    val sortByQuranOrder: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val ayahCount: Int,
    val folderName: String?
)

data class TopicAyahDisplay(
    val id: Long,
    val topicId: Long,
    val surahNumber: Int,
    val ayahNumber: Int,
    val ayahId: Int,
    val arabicSnapshot: String,
    val urduSnapshot: String,
    val customOrder: Int,
    val note: String,
    val surahNameUrdu: String,
    val surahNameArabic: String
)

data class TafseerEntryDisplay(
    val id: Long,
    val bookId: Long,
    val bookTitle: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val heading: String,
    val content: String,
    val createdAt: Long
)

data class HadithEntryDisplay(
    val id: Long,
    val bookId: Long,
    val bookTitle: String,
    val hadithNumber: String,
    val chapterTitle: String,
    val arabicText: String,
    val urduTranslation: String,
    val narrator: String
)
