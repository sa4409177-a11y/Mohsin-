package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.AyahEntity
import com.example.data.local.SurahCatalog
import com.example.data.repository.AddTopicAyahResult
import com.example.ui.navigation.Routes
import com.example.ui.screens.*
import com.example.ui.theme.IslamicHidayatTheme
import com.example.ui.viewmodel.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = AppContainer(applicationContext)

        setContent {
            val homeSettingsVm: HomeSettingsViewModel = viewModel(
                factory = HomeSettingsViewModel.Factory(
                    container.repository,
                    container.preferencesRepository,
                    container.backupManager
                )
            )
            val quranVm: QuranViewModel = viewModel(
                factory = QuranViewModel.Factory(
                    container.repository,
                    container.preferencesRepository
                )
            )
            val topicsVm: TopicsViewModel = viewModel(
                factory = TopicsViewModel.Factory(container.repository)
            )
            val researchVm: ResearchViewModel = viewModel(
                factory = ResearchViewModel.Factory(container.repository)
            )

            val prefs by homeSettingsVm.preferences.collectAsStateWithLifecycle()
            val stats by homeSettingsVm.stats.collectAsStateWithLifecycle()
            val syncState by homeSettingsVm.syncState.collectAsStateWithLifecycle()

            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                launch { quranVm.events.collectLatest { snackbarHostState.showSnackbar(it) } }
                launch { topicsVm.events.collectLatest { snackbarHostState.showSnackbar(it) } }
                launch { researchVm.events.collectLatest { snackbarHostState.showSnackbar(it) } }
                launch { homeSettingsVm.statusMessage.collectLatest { snackbarHostState.showSnackbar(it) } }
            }

            IslamicHidayatTheme(themeMode = prefs.themeMode) {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            stats = stats,
                            prefs = prefs,
                            onNavigateQuran = { navController.navigate(Routes.QURAN_LIST) { launchSingleTop = true } },
                            onNavigateLastRead = { s, a -> navController.navigate(Routes.surahReader(s, a)) { launchSingleTop = true } },
                            onNavigateTopics = { navController.navigate(Routes.TOPICS_LIST) { launchSingleTop = true } },
                            onNavigateTafseer = { navController.navigate(Routes.TAFSEER_LIST) { launchSingleTop = true } },
                            onNavigateHadith = { navController.navigate(Routes.HADITH_LIST) { launchSingleTop = true } },
                            onNavigateBookmarks = { navController.navigate(Routes.BOOKMARKS) { launchSingleTop = true } },
                            onNavigateSearch = { navController.navigate(Routes.SEARCH) { launchSingleTop = true } },
                            onNavigateLibrary = { navController.navigate(Routes.MY_LIBRARY) { launchSingleTop = true } },
                            onNavigateSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                            onNavigateAdmin = { navController.navigate(Routes.ADMIN_PANEL) { launchSingleTop = true } },
                            onQuickCreateTopic = { title ->
                                topicsVm.createTopic(title, null) { newId ->
                                    navController.navigate(Routes.topicBook(newId))
                                }
                            }
                        )
                    }

                    composable(Routes.QURAN_LIST) {
                        val surahs by quranVm.surahs.collectAsStateWithLifecycle()
                        val query by quranVm.surahQuery.collectAsStateWithLifecycle()
                        val cachedSet by quranVm.cachedSurahSet.collectAsStateWithLifecycle()

                        QuranListScreen(
                            surahs = surahs,
                            searchQuery = query,
                            cachedSurahSet = cachedSet,
                            cachedAyahCount = stats.cachedAyahCount,
                            syncState = syncState,
                            onSearchChange = quranVm::updateSurahQuery,
                            onDownloadFullQuran = homeSettingsVm::downloadFullQuranOffline,
                            onSelectSurah = { num -> navController.navigate(Routes.surahReader(num, 1)) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Routes.SURAH_READER,
                        arguments = listOf(
                            navArgument("surahNumber") { type = NavType.IntType },
                            navArgument("initialAyah") { type = NavType.IntType }
                        )
                    ) { backStack ->
                        val surahNum = backStack.arguments?.getInt("surahNumber") ?: 1
                        val initAyah = backStack.arguments?.getInt("initialAyah") ?: 1
                        val readerState by quranVm.readerState.collectAsStateWithLifecycle()
                        val bookmarkedIds by quranVm.bookmarkedAyahIds.collectAsStateWithLifecycle()
                        val allTopics by topicsVm.allTopics.collectAsStateWithLifecycle()
                        val folders by topicsVm.folders.collectAsStateWithLifecycle()
                        val tafseerBooks by researchVm.tafseerBooks.collectAsStateWithLifecycle()

                        SurahReaderScreen(
                            surahNumber = surahNum,
                            initialAyah = initAyah,
                            uiState = readerState,
                            prefs = prefs,
                            bookmarkedAyahIds = bookmarkedIds,
                            topics = allTopics,
                            folders = folders,
                            tafseerBooks = tafseerBooks,
                            getTopicIdsForAyah = quranVm::getTopicIdsForAyah,
                            getTafseerForAyah = quranVm::getTafseerForAyah,
                            onLoadSurah = { num, force ->
                                quranVm.openSurah(num, prefs.arabicScriptEdition, force)
                            },
                            onRecordLastRead = quranVm::recordLastRead,
                            onToggleBookmark = quranVm::toggleBookmark,
                            onAddAyahToTopic = quranVm::addAyahToTopic,
                            onCreateTopicAndAdd = { title, folderId, ayah ->
                                topicsVm.createTopic(title, folderId) { newTopicId ->
                                    quranVm.addAyahToTopic(newTopicId, ayah)
                                }
                            },
                            onSavePersonalNote = quranVm::saveAyahPersonalNote,
                            onSaveCustomTranslation = quranVm::saveAyahCustomTranslation,
                            onAddTafseerNote = quranVm::addTafseerNoteForAyah,
                            onAdjustArabicSize = homeSettingsVm::setArabicFontSize,
                            onAdjustUrduSize = homeSettingsVm::setUrduFontSize,
                            onSwitchSurah = { nextNum ->
                                navController.navigate(Routes.surahReader(nextNum, 1)) {
                                    popUpTo(Routes.SURAH_READER) { inclusive = true }
                                }
                            },
                            onBack = { navController.popBackStack() },
                            snackbarHostState = snackbarHostState
                        )
                    }

                    composable(Routes.TOPICS_LIST) {
                        val topics by topicsVm.filteredTopics.collectAsStateWithLifecycle()
                        val folders by topicsVm.folders.collectAsStateWithLifecycle()
                        val query by topicsVm.searchQuery.collectAsStateWithLifecycle()
                        val selectedFolderId by topicsVm.selectedFolderId.collectAsStateWithLifecycle()

                        TopicsListScreen(
                            topics = topics,
                            folders = folders,
                            searchQuery = query,
                            selectedFolderId = selectedFolderId,
                            onSearchChange = topicsVm::setSearchQuery,
                            onSelectFolder = topicsVm::selectFolder,
                            onOpenTopicBook = { id -> navController.navigate(Routes.topicBook(id)) },
                            onCreateTopic = { title, folderId, desc ->
                                topicsVm.createTopic(title, folderId, desc)
                            },
                            onRenameTopic = topicsVm::renameTopic,
                            onDeleteTopic = topicsVm::deleteTopic,
                            onMoveTopicOrder = topicsVm::moveTopicOrder,
                            onCreateFolder = { name -> topicsVm.createFolder(name) },
                            onRenameFolder = { folder, newName ->
                                topicsVm.updateFolder(folder.copy(name = newName))
                            },
                            onDeleteFolder = topicsVm::deleteFolder,
                            onMoveFolderOrder = topicsVm::moveFolderOrder,
                            onAddAyahToTopicNavigate = { navController.navigate(Routes.QURAN_LIST) },
                            onBack = { navController.popBackStack() },
                            snackbarHostState = snackbarHostState
                        )
                    }

                    composable(
                        route = Routes.TOPIC_BOOK,
                        arguments = listOf(navArgument("topicId") { type = NavType.LongType })
                    ) { backStack ->
                        val topicId = backStack.arguments?.getLong("topicId") ?: 0L
                        val activeTopic by topicsVm.activeTopic.collectAsStateWithLifecycle()
                        val ayahs by topicsVm.activeTopicAyahs.collectAsStateWithLifecycle()
                        val allTopics by topicsVm.allTopics.collectAsStateWithLifecycle()
                        val folders by topicsVm.folders.collectAsStateWithLifecycle()

                        TopicBookReaderScreen(
                            topicId = topicId,
                            topic = activeTopic,
                            ayahs = ayahs,
                            allTopics = allTopics,
                            folders = folders,
                            prefs = prefs,
                            onLoadTopic = topicsVm::openTopic,
                            onToggleSortMode = topicsVm::setTopicSortMode,
                            onReorderAyah = topicsVm::reorderTopicAyah,
                            onRemoveAyah = topicsVm::removeAyahFromTopic,
                            onMoveAyahToTopic = topicsVm::moveAyahToTopic,
                            onUpdateAyahNote = topicsVm::updateTopicAyahNote,
                            onNavigateToQuran = { navController.navigate(Routes.QURAN_LIST) },
                            onOpenInSurah = { s, a -> navController.navigate(Routes.surahReader(s, a)) },
                            onBack = { navController.popBackStack() },
                            snackbarHostState = snackbarHostState
                        )
                    }

                    composable(Routes.TAFSEER_LIST) {
                        val books by researchVm.tafseerBooks.collectAsStateWithLifecycle()
                        TafseerListScreen(
                            books = books,
                            onOpenBook = { id -> navController.navigate(Routes.tafseerDetail(id)) },
                            onOpenPdf = { id -> navController.navigate(Routes.tafseerPdf(id)) },
                            onAddBook = researchVm::addTafseerBook,
                            onImportPdf = researchVm::importTafseerPdf,
                            onRenameBook = researchVm::renameTafseerBook,
                            onDeleteBook = researchVm::deleteTafseerBook,
                            onBack = { navController.popBackStack() },
                            snackbarHostState = snackbarHostState
                        )
                    }

                    composable(
                        route = Routes.TAFSEER_DETAIL,
                        arguments = listOf(navArgument("bookId") { type = NavType.LongType })
                    ) { backStack ->
                        val bookId = backStack.arguments?.getLong("bookId") ?: 0L
                        val book by researchVm.activeTafseerBook.collectAsStateWithLifecycle()
                        val entries by researchVm.activeTafseerEntries.collectAsStateWithLifecycle()
                        val query by researchVm.tafseerSearchQuery.collectAsStateWithLifecycle()

                        TafseerDetailScreen(
                            bookId = bookId,
                            book = book,
                            entries = entries,
                            searchQuery = query,
                            onLoadBook = researchVm::openTafseerBook,
                            onSearchChange = researchVm::setTafseerSearchQuery,
                            onAddEntry = researchVm::addTafseerEntry,
                            onDeleteEntry = researchVm::deleteTafseerEntry,
                            onOpenPdf = { id -> navController.navigate(Routes.tafseerPdf(id)) },
                            onBack = { navController.popBackStack() },
                            snackbarHostState = snackbarHostState
                        )
                    }

                    composable(
                        route = Routes.TAFSEER_PDF,
                        arguments = listOf(navArgument("bookId") { type = NavType.LongType })
                    ) { backStack ->
                        val bookId = backStack.arguments?.getLong("bookId") ?: 0L
                        val book by researchVm.activeTafseerBook.collectAsStateWithLifecycle()
                        TafseerPdfViewerScreen(
                            bookId = bookId,
                            book = book,
                            onLoadBook = researchVm::openTafseerBook,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.HADITH_LIST) {
                        val books by researchVm.hadithBooks.collectAsStateWithLifecycle()
                        HadithListScreen(
                            books = books,
                            onOpenBook = { id -> navController.navigate(Routes.hadithDetail(id)) },
                            onAddBook = researchVm::addHadithBook,
                            onRenameBook = researchVm::renameHadithBook,
                            onDeleteBook = researchVm::deleteHadithBook,
                            onBack = { navController.popBackStack() },
                            snackbarHostState = snackbarHostState
                        )
                    }

                    composable(
                        route = Routes.HADITH_DETAIL,
                        arguments = listOf(navArgument("bookId") { type = NavType.LongType })
                    ) { backStack ->
                        val bookId = backStack.arguments?.getLong("bookId") ?: 0L
                        val book by researchVm.activeHadithBook.collectAsStateWithLifecycle()
                        val entries by researchVm.activeHadithEntries.collectAsStateWithLifecycle()
                        val query by researchVm.hadithSearchQuery.collectAsStateWithLifecycle()

                        HadithDetailScreen(
                            bookId = bookId,
                            book = book,
                            entries = entries,
                            searchQuery = query,
                            prefs = prefs,
                            onLoadBook = researchVm::openHadithBook,
                            onSearchChange = researchVm::setHadithSearchQuery,
                            onAddHadith = researchVm::addHadithEntry,
                            onDeleteHadith = researchVm::deleteHadithEntry,
                            onBack = { navController.popBackStack() },
                            snackbarHostState = snackbarHostState
                        )
                    }

                    composable(Routes.BOOKMARKS) {
                        val bookmarks by researchVm.bookmarks.collectAsStateWithLifecycle()
                        BookmarksScreen(
                            bookmarks = bookmarks,
                            prefs = prefs,
                            onOpenInSurah = { s, a -> navController.navigate(Routes.surahReader(s, a)) },
                            onUpdateNote = researchVm::updateBookmarkNote,
                            onDeleteBookmark = researchVm::deleteBookmark,
                            onNavigateQuran = { navController.navigate(Routes.QURAN_LIST) },
                            onBack = { navController.popBackStack() },
                            snackbarHostState = snackbarHostState
                        )
                    }

                    composable(Routes.SEARCH) {
                        val query by researchVm.globalQuery.collectAsStateWithLifecycle()
                        val results by researchVm.searchResults.collectAsStateWithLifecycle()
                        val isSearching by researchVm.isSearching.collectAsStateWithLifecycle()

                        SearchScreen(
                            query = query,
                            results = results,
                            isSearching = isSearching,
                            cachedAyahCount = stats.cachedAyahCount,
                            prefs = prefs,
                            onQueryChange = researchVm::performGlobalSearch,
                            onOpenSurah = { s, a -> navController.navigate(Routes.surahReader(s, a)) },
                            onOpenTopicBook = { id -> navController.navigate(Routes.topicBook(id)) },
                            onOpenTafseerBook = { id -> navController.navigate(Routes.tafseerDetail(id)) },
                            onOpenHadithBook = { id -> navController.navigate(Routes.hadithDetail(id)) },
                            onDownloadFullQuran = homeSettingsVm::downloadFullQuranOffline,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.MY_LIBRARY) {
                        val ayahsWithNotes by researchVm.ayahsWithNotes.collectAsStateWithLifecycle()
                        val relations by researchVm.ayahRelations.collectAsStateWithLifecycle()

                        MyLibraryScreen(
                            stats = stats,
                            ayahsWithNotes = ayahsWithNotes,
                            relations = relations,
                            onAddRelation = researchVm::addAyahRelation,
                            onDeleteRelation = researchVm::deleteAyahRelation,
                            onOpenInSurah = { s, a -> navController.navigate(Routes.surahReader(s, a)) },
                            onNavigateTopics = { navController.navigate(Routes.TOPICS_LIST) },
                            onNavigateAdmin = { navController.navigate(Routes.ADMIN_PANEL) },
                            onBack = { navController.popBackStack() },
                            snackbarHostState = snackbarHostState
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            prefs = prefs,
                            stats = stats,
                            syncState = syncState,
                            onSetThemeMode = homeSettingsVm::setThemeMode,
                            onSetArabicSize = homeSettingsVm::setArabicFontSize,
                            onSetUrduSize = homeSettingsVm::setUrduFontSize,
                            onSetUseNastaliq = homeSettingsVm::setUseNastaliqUrdu,
                            onSetArabicEdition = homeSettingsVm::setArabicScriptEdition,
                            onSetAyahsPerBookPage = homeSettingsVm::setAyahsPerBookPage,
                            onDownloadFullQuran = homeSettingsVm::downloadFullQuranOffline,
                            onOpenAdminPanel = { navController.navigate(Routes.ADMIN_PANEL) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ADMIN_PANEL) {
                        val folders by topicsVm.folders.collectAsStateWithLifecycle()
                        val topics by topicsVm.allTopics.collectAsStateWithLifecycle()
                        val tafseerBooks by researchVm.tafseerBooks.collectAsStateWithLifecycle()
                        val hadithBooks by researchVm.hadithBooks.collectAsStateWithLifecycle()

                        AdminPanelScreen(
                            folders = folders,
                            topics = topics,
                            tafseerBooks = tafseerBooks,
                            hadithBooks = hadithBooks,
                            onCreateFolder = topicsVm::createFolder,
                            onRenameFolder = { f, name -> topicsVm.updateFolder(f.copy(name = name)) },
                            onDeleteFolder = topicsVm::deleteFolder,
                            onCreateTopic = { title, fId, desc -> topicsVm.createTopic(title, fId, desc) },
                            onDeleteTopic = topicsVm::deleteTopic,
                            onLookupAyah = { s, a ->
                                container.repository.getAyahBySurahAndNumber(s, a)
                            },
                            onSaveAyahTranslation = quranVm::saveAyahCustomTranslation,
                            onAddAyahToTopicByRef = { topicId, surah, ayah ->
                                val existing = container.repository.getAyahBySurahAndNumber(surah, ayah)
                                val targetAyah: AyahEntity? = existing ?: runCatching {
                                    container.repository.loadSurahIfNeeded(surah, prefs.arabicScriptEdition)
                                    container.repository.getAyahBySurahAndNumber(surah, ayah)
                                }.getOrNull()
                                if (targetAyah == null) {
                                    "آیت نہیں ملی (سورت ڈاؤن لوڈ کریں یا درست نمبر درج کریں)"
                                } else {
                                    when (val res = container.repository.addAyahToTopic(topicId, targetAyah)) {
                                        is AddTopicAyahResult.Added -> "آیت ${SurahCatalog.allSurahs[surah - 1].nameUrdu} ($surah:$ayah) موضوع \"${res.topicTitle}\" میں شامل ہو گئی"
                                        is AddTopicAyahResult.Duplicate -> "اطلاع: یہ آیت پہلے سے \"${res.topicTitle}\" میں موجود ہے"
                                    }
                                }
                            },
                            onAddTafseerBook = researchVm::addTafseerBook,
                            onDeleteTafseerBook = researchVm::deleteTafseerBook,
                            onAddHadithBook = researchVm::addHadithBook,
                            onDeleteHadithBook = researchVm::deleteHadithBook,
                            onExportBackup = { uri -> homeSettingsVm.exportBackup(this@MainActivity, uri) },
                            onRestoreBackup = { uri, replace ->
                                homeSettingsVm.restoreBackup(this@MainActivity, uri, replace)
                            },
                            onBack = { navController.popBackStack() },
                            snackbarHostState = snackbarHostState
                        )
                    }
                }
            }
        }
    }
}
