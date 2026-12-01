package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        SurahEntity::class,
        AyahEntity::class,
        TopicFolderEntity::class,
        TopicEntity::class,
        TopicAyahCrossRef::class,
        BookmarkEntity::class,
        TafseerBookEntity::class,
        TafseerEntryEntity::class,
        HadithBookEntity::class,
        HadithEntryEntity::class,
        AyahRelationEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class IslamicHidayatDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
    abstract fun topicDao(): TopicDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun tafseerDao(): TafseerDao
    abstract fun hadithDao(): HadithDao
    abstract fun relationDao(): RelationDao

    companion object {
        private val seedMutex = Mutex()

        val ALPHABET_FOLDERS: List<String> = listOf(
            "آ", "ا", "ب", "پ", "ت", "ٹ", "ث",
            "ج", "چ", "ح", "خ", "د", "ڈ", "ذ",
            "ر", "ڑ", "ز", "ژ", "س", "ش", "ص",
            "ض", "ط", "ظ", "ع", "غ", "ف", "ق",
            "ک", "گ", "ل", "م", "ن", "و", "ہ",
            "ی", "ے"
        )

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                resetToAlphabetFolders(db)
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                cleanupDuplicateSeeds(db)
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE topic_ayahs SET arabicSnapshot = ''")
            }
        }

        val MIGRATION_1_3 = object : Migration(1, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                resetToAlphabetFolders(db)
            }
        }

        val MIGRATION_1_4 = object : Migration(1, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                resetToAlphabetFolders(db)
            }
        }

        val MIGRATION_2_4 = object : Migration(2, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                cleanupDuplicateSeeds(db)
                db.execSQL("UPDATE topic_ayahs SET arabicSnapshot = ''")
            }
        }

        private fun cleanupDuplicateSeeds(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                DELETE FROM topic_folders
                WHERE id NOT IN (
                    SELECT MIN(id) FROM topic_folders GROUP BY name
                )
                AND id NOT IN (
                    SELECT DISTINCT folderId FROM topics WHERE folderId IS NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                DELETE FROM tafseer_books
                WHERE pdfLocalPath IS NULL
                AND id NOT IN (
                    SELECT MIN(id) FROM tafseer_books GROUP BY title, author
                )
                AND id NOT IN (
                    SELECT DISTINCT bookId FROM tafseer_entries
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                DELETE FROM hadith_books
                WHERE id NOT IN (
                    SELECT MIN(id) FROM hadith_books GROUP BY title, compiler
                )
                AND id NOT IN (
                    SELECT DISTINCT bookId FROM hadith_entries
                )
                """.trimIndent()
            )
        }

        private fun resetToAlphabetFolders(db: SupportSQLiteDatabase) {
            db.execSQL("DELETE FROM topic_ayahs")
            db.execSQL("DELETE FROM topics")
            db.execSQL("DELETE FROM topic_folders")
            val now = System.currentTimeMillis()
            ALPHABET_FOLDERS.forEachIndexed { index, letter ->
                db.execSQL(
                    "INSERT INTO topic_folders (name, description, sortOrder, createdAt) VALUES (?, '', ?, ?)",
                    arrayOf<Any>(letter, index + 1, now)
                )
            }
        }

        @Volatile
        private var INSTANCE: IslamicHidayatDatabase? = null

        fun getInstance(context: Context): IslamicHidayatDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    IslamicHidayatDatabase::class.java,
                    "islamic_hidayat.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_1_3,
                        MIGRATION_1_4,
                        MIGRATION_2_4
                    )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { seedInitialData(it) }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun seedInitialData(db: IslamicHidayatDatabase) {
            seedMutex.withLock {
                db.withTransaction {
                    db.quranDao().insertSurahs(SurahCatalog.allSurahs)

                    if (db.topicDao().getAllFoldersOnce().isEmpty()) {
                        val folders = ALPHABET_FOLDERS.mapIndexed { index, letter ->
                            TopicFolderEntity(
                                name = letter,
                                description = "",
                                sortOrder = index + 1
                            )
                        }
                        db.topicDao().insertFolders(folders)
                    }

                    if (db.tafseerDao().getAllBooksOnce().isEmpty()) {
                        db.tafseerDao().insertBooks(
                            listOf(
                                TafseerBookEntity(
                                    title = "توضیح القرآن (آسان ترجمہ قرآن)",
                                    author = "مفتی محمد تقی عثمانی",
                                    description = "مفتی محمد تقی عثمانی صاحب کے حواشی و تفسیری نوٹس کے لیے مخصوص کتاب",
                                    sortOrder = 1
                                ),
                                TafseerBookEntity(
                                    title = "معارف القرآن",
                                    author = "مفتی محمد شفیع عثمانی رحمہ اللہ",
                                    description = "تفسیری نکات اور تحقیقی حوالے محفوظ کرنے کے لیے",
                                    sortOrder = 2
                                ),
                                TafseerBookEntity(
                                    title = "ذاتی تفسیری نوٹس",
                                    author = "ذاتی تحقیق",
                                    description = "قرآنی آیات پر آپ کی اپنی تحریر کردہ تشریحات",
                                    sortOrder = 3
                                )
                            )
                        )
                    }

                    if (db.hadithDao().getAllBooksOnce().isEmpty()) {
                        db.hadithDao().insertBooks(
                            listOf(
                                HadithBookEntity(
                                    title = "صحیح بخاری",
                                    compiler = "امام محمد بن اسماعیل بخاری رحمہ اللہ",
                                    description = "منتخب احادیثِ نبویہ محفوظ کرنے کے لیے",
                                    sortOrder = 1
                                ),
                                HadithBookEntity(
                                    title = "صحیح مسلم",
                                    compiler = "امام مسلم بن حجاج رحمہ اللہ",
                                    description = "احادیثِ مبارکہ کا ذاتی ذخیرہ",
                                    sortOrder = 2
                                ),
                                HadithBookEntity(
                                    title = "ریاض الصالحین",
                                    compiler = "امام یحییٰ بن شرف نووی رحمہ اللہ",
                                    description = "اخلاق، عبادات اور آداب کی احادیث",
                                    sortOrder = 3
                                )
                            )
                        )
                    }
                }
            }
        }
    }
}
