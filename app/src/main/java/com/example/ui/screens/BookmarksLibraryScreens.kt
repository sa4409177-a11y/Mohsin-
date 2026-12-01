package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.ui.components.AyahReferenceBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HidayatTopBar
import com.example.ui.components.OrnamentalDivider
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.UrduNaskhFontFamily
import com.example.ui.theme.UrduNastaliqFontFamily
import com.example.ui.viewmodel.HomeStats
import kotlinx.coroutines.launch

@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    prefs: UserPreferences,
    onOpenInSurah: (Int, Int) -> Unit,
    onUpdateNote: (Long, String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onNavigateQuran: () -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var noteBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }
    val urduFontFamily = if (prefs.useNastaliqUrdu) UrduNastaliqFontFamily else UrduNaskhFontFamily

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HidayatTopBar(
                title = "بک مارک",
                subtitle = "${bookmarks.size} محفوظ آیات",
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        if (bookmarks.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.BookmarkBorder,
                title = "کوئی بک مارک محفوظ نہیں",
                description = "قرآن مجید پڑھتے ہوئے کسی بھی آیت پر بک مارک آئیکن دبائیں تاکہ بعد میں فوراً یہاں سے مطالعہ کر سکیں۔",
                actionLabel = "قرآن مجید کھولیں",
                onAction = onNavigateQuran,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(bookmarks, key = { it.id }) { b ->
                    val surahName = SurahCatalog.allSurahs.find { it.number == b.surahNumber }?.nameUrdu ?: "سورۃ ${b.surahNumber}"
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("bookmark_card_${b.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AyahReferenceBadge(surahName, b.surahNumber, b.ayahNumber)
                                Row {
                                    IconButton(onClick = { noteBookmark = b }) {
                                        Icon(Icons.Default.EditNote, contentDescription = "نوٹ لکھیں")
                                    }
                                    IconButton(onClick = {
                                        val txt = "${b.arabicText}\n\n${b.urduTranslation}\n— $surahName (${b.surahNumber}:${b.ayahNumber})"
                                        clipboard.setText(AnnotatedString(txt))
                                        scope.launch { snackbarHostState.showSnackbar("بک مارک کاپی ہو گیا") }
                                    }) { Icon(Icons.Default.ContentCopy, contentDescription = "کاپی") }
                                    IconButton(onClick = {
                                        val txt = "${b.arabicText}\n\n${b.urduTranslation}\n— $surahName (${b.surahNumber}:${b.ayahNumber})"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, txt)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "شیئر کریں"))
                                    }) { Icon(Icons.Default.Share, contentDescription = "شیئر") }
                                    IconButton(onClick = { onDeleteBookmark(b.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            Text(
                                text = b.arabicText,
                                fontFamily = QuranArabicFontFamily,
                                fontSize = prefs.arabicFontSize.sp,
                                lineHeight = (prefs.arabicFontSize * 1.7f).sp
                            )
                            OrnamentalDivider()
                            Text(
                                text = b.urduTranslation,
                                fontFamily = urduFontFamily,
                                fontSize = prefs.urduFontSize.sp,
                                lineHeight = (prefs.urduFontSize * 1.8f).sp
                            )
                            if (b.note.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = "نوٹ: ${b.note}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            TextButton(onClick = { onOpenInSurah(b.surahNumber, b.ayahNumber) }) {
                                Text("سورت میں مکمل آیت کھولیں")
                            }
                        }
                    }
                }
            }
        }
    }

    noteBookmark?.let { b ->
        var note by remember(b.id) { mutableStateOf(b.note) }
        AlertDialog(
            onDismissRequest = { noteBookmark = null },
            title = { Text("بک مارک نوٹ", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ذاتی نوٹ") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = { onUpdateNote(b.id, note); noteBookmark = null }) { Text("محفوظ کریں") }
            },
            dismissButton = {
                TextButton(onClick = { noteBookmark = null }) { Text("منسوخ") }
            }
        )
    }
}

@Composable
fun MyLibraryScreen(
    stats: HomeStats,
    ayahsWithNotes: List<AyahEntity>,
    relations: List<AyahRelationEntity>,
    onAddRelation: (Int, Int, Int, Int, String) -> Unit,
    onDeleteRelation: (Long) -> Unit,
    onOpenInSurah: (Int, Int) -> Unit,
    onNavigateTopics: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    var showAddRelation by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HidayatTopBar(
                title = "میری لائبریری",
                subtitle = "ذاتی نوٹس، آیات کے باہمی روابط اور تحقیقی خلاصہ",
                onBackClick = onBack,
                actions = {
                    IconButton(onClick = onNavigateAdmin) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = "انتظامی پینل")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("تحقیقی ذخیرے کا خلاصہ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LibraryStatItem("موضوعات", "${stats.topicCount}")
                            LibraryStatItem("موضوعی آیات", "${stats.savedTopicAyahCount}")
                            LibraryStatItem("بک مارکس", "${stats.bookmarkCount}")
                            LibraryStatItem("آف لائن آیات", "${stats.cachedAyahCount}")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onNavigateTopics, modifier = Modifier.weight(1f)) {
                                Text("موضوعاتِ قرآن")
                            }
                            OutlinedButton(onClick = onNavigateAdmin, modifier = Modifier.weight(1f)) {
                                Text("بیک اپ و انتظام")
                            }
                        }
                    }
                }
            }

            // Ayah Relations Section (آیات کے درمیان تعلقات)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("آیات کے باہمی روابط", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    FilledTonalButton(onClick = { showAddRelation = true }) {
                        Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("نیا ربط")
                    }
                }
            }

            if (relations.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(
                            text = "متعلقہ قرآنی آیات کے درمیان علمی روابط محفوظ کرنے کے لیے \"نیا ربط\" دبائیں (مثلاً 2:21 اور 112:1)۔",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(relations, key = { it.id }) { rel ->
                    val fromS = rel.fromAyahId / 1000
                    val fromA = rel.fromAyahId % 1000
                    val toS = rel.toAyahId / 1000
                    val toA = rel.toAyahId % 1000
                    val fromName = SurahCatalog.allSurahs.find { it.number == fromS }?.nameUrdu ?: "سورۃ $fromS"
                    val toName = SurahCatalog.allSurahs.find { it.number == toS }?.nameUrdu ?: "سورۃ $toS"
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "$fromName ($fromS:$fromA) ⟷ $toName ($toS:$toA)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (rel.relationNote.isNotBlank()) {
                                    Text(rel.relationNote, style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onOpenInSurah(fromS, fromA) }) { Text("پہلی آیت") }
                                    TextButton(onClick = { onOpenInSurah(toS, toA) }) { Text("دوسری آیت") }
                                }
                            }
                            IconButton(onClick = { onDeleteRelation(rel.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Personal Notes Section
            item {
                Text(
                    text = "ذاتی قرآنی نوٹس (${ayahsWithNotes.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (ayahsWithNotes.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Text(
                            text = "قرآن مجید پڑھتے ہوئے کسی بھی آیت پر مینو (⋮) سے \"ذاتی نوٹ لکھیں\" منتخب کریں۔",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(ayahsWithNotes, key = { it.id }) { ayah ->
                    val sName = SurahCatalog.allSurahs.find { it.number == ayah.surahNumber }?.nameUrdu ?: "سورۃ ${ayah.surahNumber}"
                    Card(
                        onClick = { onOpenInSurah(ayah.surahNumber, ayah.ayahNumber) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AyahReferenceBadge(sName, ayah.surahNumber, ayah.ayahNumber)
                            Text(ayah.personalNote, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }

    if (showAddRelation) {
        var s1 by remember { mutableStateOf("1") }
        var a1 by remember { mutableStateOf("1") }
        var s2 by remember { mutableStateOf("2") }
        var a2 by remember { mutableStateOf("21") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddRelation = false },
            title = { Text("آیات کا باہمی ربط محفوظ کریں", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = s1, onValueChange = { s1 = it.filter(Char::isDigit) }, label = { Text("پہلی سورت") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = a1, onValueChange = { a1 = it.filter(Char::isDigit) }, label = { Text("آیت") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = s2, onValueChange = { s2 = it.filter(Char::isDigit) }, label = { Text("دوسری سورت") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = a2, onValueChange = { a2 = it.filter(Char::isDigit) }, label = { Text("آیت") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("تعلق کی وضاحت") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val fs = (s1.toIntOrNull() ?: 1).coerceIn(1, 114)
                    val fa = (a1.toIntOrNull() ?: 1).coerceAtLeast(1)
                    val ts = (s2.toIntOrNull() ?: 1).coerceIn(1, 114)
                    val ta = (a2.toIntOrNull() ?: 1).coerceAtLeast(1)
                    onAddRelation(fs, fa, ts, ta, note)
                    showAddRelation = false
                }) { Text("محفوظ کریں") }
            },
            dismissButton = {
                TextButton(onClick = { showAddRelation = false }) { Text("منسوخ") }
            }
        )
    }
}

@Composable
private fun LibraryStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
