package com.example.ui.navigation

object Routes {
    const val HOME = "home"
    const val QURAN_LIST = "quran_list"
    const val SURAH_READER = "surah_reader/{surahNumber}/{initialAyah}"
    const val TOPICS_LIST = "topics_list"
    const val TOPIC_BOOK = "topic_book/{topicId}"
    const val TAFSEER_LIST = "tafseer_list"
    const val TAFSEER_DETAIL = "tafseer_detail/{bookId}"
    const val TAFSEER_PDF = "tafseer_pdf/{bookId}"
    const val HADITH_LIST = "hadith_list"
    const val HADITH_DETAIL = "hadith_detail/{bookId}"
    const val BOOKMARKS = "bookmarks"
    const val SEARCH = "search"
    const val MY_LIBRARY = "my_library"
    const val SETTINGS = "settings"
    const val ADMIN_PANEL = "admin_panel"

    fun surahReader(surahNumber: Int, initialAyah: Int = 1) = "surah_reader/$surahNumber/$initialAyah"
    fun topicBook(topicId: Long) = "topic_book/$topicId"
    fun tafseerDetail(bookId: Long) = "tafseer_detail/$bookId"
    fun tafseerPdf(bookId: Long) = "tafseer_pdf/$bookId"
    fun hadithDetail(bookId: Long) = "hadith_detail/$bookId"
}
