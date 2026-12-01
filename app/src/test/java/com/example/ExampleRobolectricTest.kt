package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.*
import com.example.data.remote.QuranApiService
import com.example.data.repository.AddTopicAyahResult
import com.example.data.repository.BackupManager
import com.example.data.repository.IslamicHidayatRepository
import com.example.ui.screens.buildContinuousTopicBookText
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var context: Context
    private lateinit var db: IslamicHidayatDatabase
    private lateinit var repository: IslamicHidayatRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, IslamicHidayatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = IslamicHidayatRepository(context, db, QuranApiService())
        backupManager = BackupManager(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches Islamic Hidayat`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Islamic Hidayat", appName)
    }

    @Test
    fun `seeding creates 114 surahs and exact 37 alphabetical folders with zero pre-seeded topics`() = runBlocking {
        repository.ensureSeeded()
        val surahs = db.quranDao().getAllSurahs().first()
        assertEquals(114, surahs.size)

        val folders = db.topicDao().getAllFoldersOnce()
        val expectedLetters = listOf(
            "آ", "ا", "ب", "پ", "ت", "ٹ", "ث",
            "ج", "چ", "ح", "خ", "د", "ڈ", "ذ",
            "ر", "ڑ", "ز", "ژ", "س", "ش", "ص",
            "ض", "ط", "ظ", "ع", "غ", "ف", "ق",
            "ک", "گ", "ل", "م", "ن", "و", "ہ",
            "ی", "ے"
        )
        assertEquals(expectedLetters, folders.map { it.name })

        val topics = db.topicDao().getAllTopicsOnce()
        assertTrue(topics.isEmpty())
    }

    @Test
    fun `user can create topics inside alphabetical folders and add ayahs with duplicate detection`() = runBlocking {
        repository.ensureSeeded()
        val folderB = db.topicDao().getAllFoldersOnce().first { it.name == "ب" }

        val barzakhId = repository.createTopic("برزخ", folderB.id)
        val topics = db.topicDao().getAllTopicsOnce()
        assertEquals(1, topics.size)
        assertEquals("برزخ", topics.first().title)
        assertEquals(folderB.id, topics.first().folderId)

        val ayah2 = AyahEntity(23100, 23, 100, "وَمِن وَرَائِهِم بَرْزَخٌ", "اور ان کے پیچھے ایک آڑ (برزخ) ہوگی", "ومن ورائهم برزخ")
        val ayah1 = AyahEntity(1002, 1, 2, "الْحَمْدُ لِلَّهِ", "تمام تعریفیں اللہ کے لیے ہیں", "الحمد لله")

        val res1 = repository.addAyahToTopic(barzakhId, ayah2)
        val res2 = repository.addAyahToTopic(barzakhId, ayah1)
        assertTrue(res1 is AddTopicAyahResult.Added)
        assertTrue(res2 is AddTopicAyahResult.Added)

        val dup = repository.addAyahToTopic(barzakhId, ayah2)
        assertTrue(dup is AddTopicAyahResult.Duplicate)

        val ordered = db.topicDao().getTopicAyahs(barzakhId, sortByQuranOrder = true).first()
        assertEquals(2, ordered.size)
        assertEquals(1, ordered[0].surahNumber)
        assertEquals(23, ordered[1].surahNumber)
        assertEquals("", ordered[0].arabicSnapshot)
        assertEquals("", ordered[1].arabicSnapshot)
    }

    @Test
    fun `backup export and restore preserves alphabetical folders topics bookmarks tafseer and hadith`() = runBlocking {
        repository.ensureSeeded()
        val folderB = db.topicDao().getAllFoldersOnce().first { it.name == "ب" }
        val topicId = repository.createTopic("بندگی", folderB.id)
        val ayah = AyahEntity(112001, 112, 1, "قُلْ هُوَ اللَّهُ أَحَدٌ", "کہو کہ وہ اللہ ایک ہے", "قل هو الله احد")
        repository.addAyahToTopic(topicId, ayah)
        repository.toggleBookmark(ayah)

        val json = backupManager.exportToJsonString()
        val summary = backupManager.restoreFromJsonString(json, replaceExisting = true)

        assertEquals(37, summary.foldersCount)
        assertEquals(1, summary.topicsCount)
        assertEquals(1, summary.topicAyahsCount)
        assertEquals(1, summary.bookmarksCount)
    }

    @Test
    fun `main activity home clicks and topics folder navigation work end to end`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_featured_topics_card").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("قرآن مجید کے موضوعات").assertIsDisplayed()
        composeRule.onNodeWithTag("alphabet_folders_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("alphabet_folder_ب").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("topics_create_fab").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("topic_editor_title_input").performTextInput("برزخ")
        composeRule.onNodeWithTag("topic_editor_save_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("برزخ").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("topic_book_continuous_scroll").assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_bar_back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_bar_back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_featured_topics_card").assertIsDisplayed()
    }

    @Test
    fun `all home cards and sections open and navigate back properly`() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_admin_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_bar_back").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_search_bar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("global_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_back").performClick()
        composeRule.waitForIdle()

        val sectionChecks = listOf(
            "home_section_quran" to "quran_surah_search",
            "home_section_topics" to "alphabet_folders_grid",
            "home_section_tafseer" to "tafseer_add_book_fab",
            "home_section_hadith" to "hadith_add_book_fab",
            "home_section_bookmarks" to "top_bar_back",
            "home_section_search" to "global_search_input",
            "home_section_library" to "top_bar_back",
            "home_section_settings" to "top_bar_back"
        )

        sectionChecks.forEachIndexed { idx, (cardTag, targetTag) ->
            val rowIndex = 5 + (idx / 2)
            composeRule.onNodeWithTag("home_lazy_column")
                .performScrollToIndex(rowIndex)
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(cardTag).assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(targetTag).assertIsDisplayed()
            composeRule.onNodeWithTag("top_bar_back").performClick()
            composeRule.waitForIdle()
        }
    }

    @Test
    fun `migration 1 to 3 and 2 to 3 clean starter and duplicate folders safely`() {
        val dbFile = context.getDatabasePath("test_migration_hidayat.db")
        dbFile.delete()

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `topic_folders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `topics` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `folderId` INTEGER, `parentTopicId` INTEGER, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `sortByQuranOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `topic_ayahs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `topicId` INTEGER NOT NULL, `surahNumber` INTEGER NOT NULL, `ayahNumber` INTEGER NOT NULL, `ayahId` INTEGER NOT NULL, `arabicSnapshot` TEXT NOT NULL, `urduSnapshot` TEXT NOT NULL, `customOrder` INTEGER NOT NULL, `note` TEXT NOT NULL, `addedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `tafseer_books` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `author` TEXT NOT NULL, `description` TEXT NOT NULL, `pdfLocalPath` TEXT, `pdfPageCount` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `tafseer_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `surahNumber` INTEGER NOT NULL, `ayahNumber` INTEGER NOT NULL, `heading` TEXT NOT NULL, `content` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `hadith_books` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `compiler` TEXT NOT NULL, `description` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `hadith_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `hadithNumber` TEXT NOT NULL, `chapterTitle` TEXT NOT NULL, `arabicText` TEXT NOT NULL, `urduTranslation` TEXT NOT NULL, `narrator` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")

                        // Simulate duplicate folders from v2 concurrent seed
                        IslamicHidayatDatabase.ALPHABET_FOLDERS.forEachIndexed { idx, l ->
                            db.execSQL("INSERT INTO topic_folders (name, description, sortOrder, createdAt) VALUES (?, '', ?, 1)", arrayOf<Any>(l, idx + 1))
                        }
                        IslamicHidayatDatabase.ALPHABET_FOLDERS.forEachIndexed { idx, l ->
                            db.execSQL("INSERT INTO topic_folders (name, description, sortOrder, createdAt) VALUES (?, '', ?, 2)", arrayOf<Any>(l, idx + 1))
                        }
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )

        val sqliteDb = helper.writableDatabase
        IslamicHidayatDatabase.MIGRATION_2_3.migrate(sqliteDb)
        sqliteDb.query("SELECT COUNT(*) FROM topic_folders").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(37, c.getInt(0))
        }

        IslamicHidayatDatabase.MIGRATION_1_3.migrate(sqliteDb)
        sqliteDb.query("SELECT COUNT(*) FROM topic_folders").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(37, c.getInt(0))
        }

        sqliteDb.execSQL("INSERT INTO topics (folderId, title, description, sortOrder, sortByQuranOrder, createdAt, updatedAt) VALUES (1, 'توحید', '', 1, 1, 1, 1)")
        sqliteDb.execSQL("INSERT INTO topic_ayahs (topicId, surahNumber, ayahNumber, ayahId, arabicSnapshot, urduSnapshot, customOrder, note, addedAt) VALUES (1, 1, 1, 1001, 'بِسْمِ اللَّهِ', 'اللہ کے نام سے', 1, '', 1)")
        IslamicHidayatDatabase.MIGRATION_3_4.migrate(sqliteDb)
        sqliteDb.query("SELECT arabicSnapshot, urduSnapshot FROM topic_ayahs WHERE topicId = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("", c.getString(0))
            assertEquals("اللہ کے نام سے", c.getString(1))
        }

        helper.close()
        dbFile.delete()
    }

    @Test
    fun `continuous topic text uses Urdu only, groups surah names once, separates colors, and has no newlines`() {
        val sampleAyahs = listOf(
            TopicAyahDisplay(
                id = 1,
                topicId = 10,
                surahNumber = 1,
                ayahNumber = 1,
                ayahId = 1001,
                arabicSnapshot = "بِسْمِ اللَّهِ",
                urduSnapshot = "پہلی آیت کا ترجمہ۔",
                customOrder = 1,
                note = "",
                surahNameUrdu = "سورۃ الفاتحہ",
                surahNameArabic = "الفاتحة"
            ),
            TopicAyahDisplay(
                id = 2,
                topicId = 10,
                surahNumber = 1,
                ayahNumber = 2,
                ayahId = 1002,
                arabicSnapshot = "الْحَمْدُ لِلَّهِ",
                urduSnapshot = "دوسری آیت کا ترجمہ۔",
                customOrder = 2,
                note = "",
                surahNameUrdu = "سورۃ الفاتحہ",
                surahNameArabic = "الفاتحة"
            ),
            TopicAyahDisplay(
                id = 3,
                topicId = 10,
                surahNumber = 2,
                ayahNumber = 21,
                ayahId = 2021,
                arabicSnapshot = "يَا أَيُّهَا النَّاسُ",
                urduSnapshot = "بقرہ کی آیت کا ترجمہ۔",
                customOrder = 3,
                note = "",
                surahNameUrdu = "سورۃ البقرہ",
                surahNameArabic = "البقرة"
            )
        )

        val surahColor = Color(0xFF0B5D43)
        val ayahColor = Color(0xFFA85C00)
        val bodyColor = Color(0xFF181D1A)

        val annotated = buildContinuousTopicBookText(
            ayahs = sampleAyahs,
            surahRefColor = surahColor,
            ayahNumColor = ayahColor,
            translationColor = bodyColor
        )

        val text = annotated.text
        assertFalse(text.contains('\n'))
        assertFalse(text.contains("بِسْمِ اللَّهِ"))
        assertFalse(text.contains("الْحَمْدُ لِلَّهِ"))
        assertEquals(
            "(الفاتحہ :1) (1) پہلی آیت کا ترجمہ۔ (2) دوسری آیت کا ترجمہ۔ (البقرہ :2) (21) بقرہ کی آیت کا ترجمہ۔",
            text
        )

        val surahSpans = annotated.spanStyles.filter { it.item.color == surahColor }
        val ayahSpans = annotated.spanStyles.filter { it.item.color == ayahColor }
        assertEquals(2, surahSpans.size) // (الفاتحہ :1) and (البقرہ :2)
        assertEquals(3, ayahSpans.size)  // (1), (2), (21)
    }
}
