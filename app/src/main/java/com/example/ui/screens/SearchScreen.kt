package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.data.repository.GlobalSearchResults
import com.example.ui.components.AyahReferenceBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HidayatTopBar
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.UrduNaskhFontFamily
import com.example.ui.theme.UrduNastaliqFontFamily

private enum class SearchTab(val label: String) {
    ALL("سب"),
    AYAHS("آیات"),
    SURAHS("سورتیں"),
    TOPICS("موضوعات"),
    TAFSEER("تفاسیر"),
    HADITH("احادیث")
}

@Composable
fun SearchScreen(
    query: String,
    results: GlobalSearchResults,
    isSearching: Boolean,
    cachedAyahCount: Int,
    prefs: UserPreferences,
    onQueryChange: (String) -> Unit,
    onOpenSurah: (Int, Int) -> Unit,
    onOpenTopicBook: (Long) -> Unit,
    onOpenTafseerBook: (Long) -> Unit,
    onOpenHadithBook: (Long) -> Unit,
    onDownloadFullQuran: () -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(SearchTab.ALL) }
    val urduFontFamily = if (prefs.useNastaliqUrdu) UrduNastaliqFontFamily else UrduNaskhFontFamily

    Scaffold(
        topBar = {
            HidayatTopBar(
                title = "تلاش (Search)",
                subtitle = "عربی، اردو، سورت، آیت نمبر (مثلاً 2:255)، موضوع اور تفاسیر",
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 860.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("عربی یا اردو لفظ، 2:255، سورت یا موضوع لکھیں...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "تلاش") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "صاف کریں")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("global_search_input")
            )

            if (cachedAyahCount < 6200) {
                Surface(
                    onClick = onDownloadFullQuran,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "نوٹ: فی الحال $cachedAyahCount / 6236 آیات آف لائن محفوظ ہیں۔ مکمل قرآن میں تلاش کے لیے یہاں کلک کرکے ڈاؤن لوڈ کریں۔",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SearchTab.entries) { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) }
                    )
                }
            }

            if (isSearching) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (query.isBlank()) {
                EmptyStateCard(
                    icon = Icons.Default.ManageSearch,
                    title = "فوری اسلامی تلاش",
                    description = "آپ عربی الفاظ (زیر زبر کے بغیر بھی)، اردو ترجمہ، سورت کا نام، آیت نمبر (مثلاً 2:255)، موضوعات یا تفاسیر میں فوری تلاش کر سکتے ہیں۔"
                )
            } else {
                val hasAny = results.surahs.isNotEmpty() || results.ayahs.isNotEmpty() ||
                    results.topics.isNotEmpty() || results.tafseerEntries.isNotEmpty() ||
                    results.hadithEntries.isNotEmpty()

                if (!hasAny && !isSearching) {
                    EmptyStateCard(
                        icon = Icons.Default.SearchOff,
                        title = "کوئی نتیجہ نہیں ملا",
                        description = "\"$query\" کے لیے کوئی سورت، آیت، موضوع، تفسیر یا حدیث نہیں ملی۔"
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if ((selectedTab == SearchTab.ALL || selectedTab == SearchTab.SURAHS) && results.surahs.isNotEmpty()) {
                            item {
                                Text("سورتیں (${results.surahs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(results.surahs, key = { "surah_${it.number}" }) { surah ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenSurah(surah.number, 1) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${surah.number}. ${surah.nameUrdu} (${surah.ayahCount} آیات)", fontWeight = FontWeight.Bold)
                                        Text(surah.nameArabic, fontFamily = QuranArabicFontFamily, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }

                        if ((selectedTab == SearchTab.ALL || selectedTab == SearchTab.TOPICS) && results.topics.isNotEmpty()) {
                            item {
                                Text("موضوعات (${results.topics.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(results.topics, key = { "topic_${it.id}" }) { topic ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenTopicBook(topic.id) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Default.CollectionsBookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column {
                                            Text(topic.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (topic.description.isNotBlank()) {
                                                Text(topic.description, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if ((selectedTab == SearchTab.ALL || selectedTab == SearchTab.AYAHS) && results.ayahs.isNotEmpty()) {
                            item {
                                Text("قرآنی آیات (${results.ayahs.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(results.ayahs, key = { "ayah_${it.id}" }) { ayah ->
                                val sName = SurahCatalog.allSurahs.find { it.number == ayah.surahNumber }?.nameUrdu ?: "سورۃ ${ayah.surahNumber}"
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenSurah(ayah.surahNumber, ayah.ayahNumber) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AyahReferenceBadge(sName, ayah.surahNumber, ayah.ayahNumber)
                                        Text(ayah.arabicText, fontFamily = QuranArabicFontFamily, fontSize = (prefs.arabicFontSize - 2).sp)
                                        Text(ayah.urduTranslation, fontFamily = urduFontFamily, fontSize = prefs.urduFontSize.sp)
                                    }
                                }
                            }
                        }

                        if ((selectedTab == SearchTab.ALL || selectedTab == SearchTab.TAFSEER) && results.tafseerEntries.isNotEmpty()) {
                            item {
                                Text("تفاسیر (${results.tafseerEntries.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(results.tafseerEntries, key = { "tafseer_${it.id}" }) { entry ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenTafseerBook(entry.bookId) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${entry.bookTitle} • ${entry.heading}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(entry.content, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                                    }
                                }
                            }
                        }

                        if ((selectedTab == SearchTab.ALL || selectedTab == SearchTab.HADITH) && results.hadithEntries.isNotEmpty()) {
                            item {
                                Text("احادیث (${results.hadithEntries.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(results.hadithEntries, key = { "hadith_${it.id}" }) { h ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenHadithBook(h.bookId) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${h.bookTitle} • حدیث ${h.hadithNumber}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                        if (h.arabicText.isNotBlank()) Text(h.arabicText, fontFamily = QuranArabicFontFamily, maxLines = 2)
                                        if (h.urduTranslation.isNotBlank()) Text(h.urduTranslation, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
