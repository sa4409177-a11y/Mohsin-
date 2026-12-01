package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.UrduNaskhFontFamily
import com.example.ui.theme.UrduNastaliqFontFamily
import com.example.ui.viewmodel.SurahReaderUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
fun SurahReaderScreen(
    surahNumber: Int,
    initialAyah: Int,
    uiState: SurahReaderUiState,
    prefs: UserPreferences,
    bookmarkedAyahIds: Set<Int>,
    topics: List<TopicWithMeta>,
    folders: List<TopicFolderEntity>,
    tafseerBooks: List<TafseerBookEntity>,
    getTopicIdsForAyah: (Int) -> Flow<List<Long>>,
    getTafseerForAyah: (Int, Int) -> Flow<List<TafseerEntryDisplay>>,
    onLoadSurah: (Int, Boolean) -> Unit,
    onRecordLastRead: (Int, Int) -> Unit,
    onToggleBookmark: (AyahEntity) -> Unit,
    onAddAyahToTopic: (Long, AyahEntity) -> Unit,
    onCreateTopicAndAdd: (String, Long?, AyahEntity) -> Unit,
    onSavePersonalNote: (Int, String) -> Unit,
    onSaveCustomTranslation: (Int, String) -> Unit,
    onAddTafseerNote: (Long, Int, Int, String, String) -> Unit,
    onAdjustArabicSize: (Int) -> Unit,
    onAdjustUrduSize: (Int) -> Unit,
    onSwitchSurah: (Int) -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var topicPickerAyah by remember { mutableStateOf<AyahEntity?>(null) }
    var tafseerSheetAyah by remember { mutableStateOf<AyahEntity?>(null) }
    var noteEditorAyah by remember { mutableStateOf<AyahEntity?>(null) }
    var translationEditorAyah by remember { mutableStateOf<AyahEntity?>(null) }
    var showJumpDialog by remember { mutableStateOf(false) }

    LaunchedEffect(surahNumber, prefs.arabicScriptEdition) {
        onLoadSurah(surahNumber, false)
    }

    LaunchedEffect(uiState.ayahs.size, initialAyah) {
        if (uiState.ayahs.isNotEmpty() && initialAyah > 1) {
            val targetIdx = uiState.ayahs.indexOfFirst { it.ayahNumber >= initialAyah }.coerceAtLeast(0)
            listState.scrollToItem(targetIdx + 1)
        }
    }

    val surah = uiState.surah
    val surahTitle = surah?.nameUrdu ?: "سورۃ $surahNumber"
    val urduFontFamily = if (prefs.useNastaliqUrdu) UrduNastaliqFontFamily else UrduNaskhFontFamily

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HidayatTopBar(
                title = "$surahTitle ($surahNumber)",
                subtitle = "${surah?.revelationType ?: ""} • ${surah?.ayahCount ?: uiState.ayahs.size} آیات",
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = { showJumpDialog = true },
                        modifier = Modifier.testTag("surah_jump_ayah_btn")
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "آیت پر جائیں")
                    }
                    IconButton(
                        onClick = { onLoadSurah(surahNumber, true) },
                        modifier = Modifier.testTag("surah_refresh_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "دوبارہ لوڈ کریں")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("قرآنی متن اور ترجمہ لوڈ ہو رہا ہے...", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                uiState.error != null && uiState.ayahs.isEmpty() -> {
                    EmptyStateCard(
                        icon = Icons.Default.WifiOff,
                        title = "سورت لوڈ نہ ہو سکی",
                        description = uiState.error,
                        actionLabel = "دوبارہ کوشش کریں",
                        onAction = { onLoadSurah(surahNumber, true) },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 820.dp)
                            .align(Alignment.TopCenter),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Surah Banner + Quick Controls
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = surah?.nameArabic ?: "",
                                        fontFamily = QuranArabicFontFamily,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Text(
                                        text = "مفتی محمد تقی عثمانی کا مستند اردو ترجمہ",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    )

                                    if (surahNumber != 1 && surahNumber != 9) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                        Text(
                                            text = "بِسْمِ اللّٰہِ الرَّحْمٰنِ الرَّحِیْمِ",
                                            fontFamily = QuranArabicFontFamily,
                                            fontSize = (prefs.arabicFontSize + 2).sp,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    // Quick Font Size & Prev/Next Surah controls
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(
                                                onClick = { onAdjustArabicSize(prefs.arabicFontSize - 2) },
                                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)
                                            ) { Text("عربی -") }
                                            TextButton(
                                                onClick = { onAdjustArabicSize(prefs.arabicFontSize + 2) },
                                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)
                                            ) { Text("عربی +") }
                                            TextButton(
                                                onClick = { onAdjustUrduSize(prefs.urduFontSize + 1) },
                                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)
                                            ) { Text("اردو +") }
                                        }
                                        Row {
                                            if (surahNumber > 1) {
                                                IconButton(onClick = { onSwitchSurah(surahNumber - 1) }) {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription = "پچھلی سورت",
                                                        tint = MaterialTheme.colorScheme.onPrimary
                                                    )
                                                }
                                            }
                                            if (surahNumber < 114) {
                                                IconButton(onClick = { onSwitchSurah(surahNumber + 1) }) {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.ArrowForward,
                                                        contentDescription = "اگلی سورت",
                                                        tint = MaterialTheme.colorScheme.onPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(uiState.ayahs, key = { it.id }) { ayah ->
                            val isBookmarked = bookmarkedAyahIds.contains(ayah.id)
                            AyahCard(
                                ayah = ayah,
                                surahNameUrdu = surahTitle,
                                arabicFontSize = prefs.arabicFontSize,
                                urduFontSize = prefs.urduFontSize,
                                urduFontFamily = urduFontFamily,
                                isBookmarked = isBookmarked,
                                onAddToTopic = {
                                    onRecordLastRead(surahNumber, ayah.ayahNumber)
                                    topicPickerAyah = ayah
                                },
                                onBookmark = {
                                    onRecordLastRead(surahNumber, ayah.ayahNumber)
                                    onToggleBookmark(ayah)
                                },
                                onCopy = {
                                    val copied = buildString {
                                        appendLine(ayah.arabicText)
                                        appendLine()
                                        appendLine(ayah.urduTranslation)
                                        append("— $surahTitle (${ayah.surahNumber}) آیت ${ayah.ayahNumber}")
                                    }
                                    clipboard.setText(AnnotatedString(copied))
                                    scope.launch {
                                        snackbarHostState.showSnackbar("آیت اور ترجمہ کاپی ہو گیا")
                                    }
                                },
                                onShare = {
                                    val shareText = buildString {
                                        appendLine(ayah.arabicText)
                                        appendLine()
                                        appendLine(ayah.urduTranslation)
                                        append("— $surahTitle (${ayah.surahNumber})، آیت ${ayah.ayahNumber} (مفتی محمد تقی عثمانی)")
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "آیت شیئر کریں"))
                                },
                                onViewTafseer = { tafseerSheetAyah = ayah },
                                onEditNote = { noteEditorAyah = ayah },
                                onEditTranslation = { translationEditorAyah = ayah }
                            )
                        }

                        // Next/Prev Surah Footer
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (surahNumber > 1) {
                                    OutlinedButton(onClick = { onSwitchSurah(surahNumber - 1) }) {
                                        Text("پچھلی سورت (${surahNumber - 1})")
                                    }
                                } else Spacer(Modifier.width(1.dp))

                                if (surahNumber < 114) {
                                    Button(onClick = { onSwitchSurah(surahNumber + 1) }) {
                                        Text("اگلی سورت (${surahNumber + 1})")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Topic Picker Sheet for adding Ayah to any of 700+ Topics
    topicPickerAyah?.let { selectedAyah ->
        val alreadyIds by getTopicIdsForAyah(selectedAyah.id).collectAsState(initial = emptyList())
        TopicPickerBottomSheet(
            ayahReferenceTitle = "$surahTitle (${selectedAyah.surahNumber}) • آیت ${selectedAyah.ayahNumber}",
            topics = topics,
            folders = folders,
            alreadyInTopicIds = alreadyIds.toSet(),
            onSelectTopic = { topicId ->
                onAddAyahToTopic(topicId, selectedAyah)
            },
            onCreateAndAddTopic = { title, folderId ->
                onCreateTopicAndAdd(title, folderId, selectedAyah)
            },
            onDismiss = { topicPickerAyah = null }
        )
    }

    // Tafseer Sheet for this Ayah
    tafseerSheetAyah?.let { selectedAyah ->
        val entries by getTafseerForAyah(selectedAyah.surahNumber, selectedAyah.ayahNumber)
            .collectAsState(initial = emptyList())
        AyahTafseerBottomSheet(
            ayah = selectedAyah,
            surahNameUrdu = surahTitle,
            entries = entries,
            tafseerBooks = tafseerBooks,
            onAddTafseerNote = { bookId, heading, content ->
                onAddTafseerNote(bookId, selectedAyah.surahNumber, selectedAyah.ayahNumber, heading, content)
            },
            onDismiss = { tafseerSheetAyah = null }
        )
    }

    // Personal Note Editor
    noteEditorAyah?.let { selectedAyah ->
        var noteText by remember(selectedAyah.id) { mutableStateOf(selectedAyah.personalNote) }
        AlertDialog(
            onDismissRequest = { noteEditorAyah = null },
            title = { Text("ذاتی تحقیقی نوٹ • آیت ${selectedAyah.ayahNumber}", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("اپنا نوٹ تحریر کریں") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSavePersonalNote(selectedAyah.id, noteText)
                    noteEditorAyah = null
                }) { Text("محفوظ کریں") }
            },
            dismissButton = {
                TextButton(onClick = { noteEditorAyah = null }) { Text("منسوخ") }
            }
        )
    }

    // Translation Editor (in-app control)
    translationEditorAyah?.let { selectedAyah ->
        var transText by remember(selectedAyah.id) { mutableStateOf(selectedAyah.urduTranslation) }
        AlertDialog(
            onDismissRequest = { translationEditorAyah = null },
            title = { Text("ترجمہ میں ترمیم • آیت ${selectedAyah.ayahNumber}", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = transText,
                    onValueChange = { transText = it },
                    label = { Text("اردو ترجمہ") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveCustomTranslation(selectedAyah.id, transText)
                    translationEditorAyah = null
                }) { Text("تبدیل کریں") }
            },
            dismissButton = {
                TextButton(onClick = { translationEditorAyah = null }) { Text("منسوخ") }
            }
        )
    }

    // Jump to Ayah Dialog
    if (showJumpDialog) {
        var ayahInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("آیت نمبر پر جائیں", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = ayahInput,
                    onValueChange = { ayahInput = it.filter(Char::isDigit) },
                    label = { Text("آیت نمبر (1 تا ${surah?.ayahCount ?: uiState.ayahs.size})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val targetNum = ayahInput.toIntOrNull() ?: 1
                    val idx = uiState.ayahs.indexOfFirst { it.ayahNumber >= targetNum }.coerceAtLeast(0)
                    showJumpDialog = false
                    scope.launch { listState.animateScrollToItem(idx + 1) }
                }) { Text("جائیں") }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text("منسوخ") }
            }
        )
    }
}

@Composable
private fun AyahCard(
    ayah: AyahEntity,
    surahNameUrdu: String,
    arabicFontSize: Int,
    urduFontSize: Int,
    urduFontFamily: androidx.compose.ui.text.font.FontFamily,
    isBookmarked: Boolean,
    onAddToTopic: () -> Unit,
    onBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onViewTafseer: () -> Unit,
    onEditNote: () -> Unit,
    onEditTranslation: () -> Unit
) {
    var showOverflow by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ayah_card_${ayah.surahNumber}_${ayah.ayahNumber}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row with Surah + Ayah Number + overflow
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AyahReferenceBadge(
                    surahNameUrdu = surahNameUrdu,
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber
                )

                Box {
                    IconButton(onClick = { showOverflow = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "مزید اختیارات")
                    }
                    DropdownMenu(expanded = showOverflow, onDismissRequest = { showOverflow = false }) {
                        DropdownMenuItem(
                            text = { Text("ذاتی نوٹ لکھیں") },
                            leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                            onClick = { showOverflow = false; onEditNote() }
                        )
                        DropdownMenuItem(
                            text = { Text("ترجمہ میں ترمیم") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = { showOverflow = false; onEditTranslation() }
                        )
                    }
                }
            }

            // Arabic Text
            Text(
                text = "${ayah.arabicText} ﴿${ayah.ayahNumber}﴾",
                fontFamily = QuranArabicFontFamily,
                fontSize = arabicFontSize.sp,
                lineHeight = (arabicFontSize * 1.75f).sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )

            OrnamentalDivider()

            // Urdu Translation (Mufti Taqi Usmani)
            Text(
                text = ayah.urduTranslation.ifBlank { "ترجمہ دستیاب نہیں" },
                fontFamily = urduFontFamily,
                fontSize = urduFontSize.sp,
                lineHeight = (urduFontSize * 1.85f).sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                modifier = Modifier.fillMaxWidth()
            )

            if (ayah.personalNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.StickyNote2,
                            contentDescription = "ذاتی نوٹ",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = ayah.personalNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // 5 Action Buttons per Ayah
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onAddToTopic,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("ayah_add_topic_${ayah.ayahNumber}")
                ) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = "موضوعات میں شامل کریں", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("موضوعات", style = MaterialTheme.typography.labelLarge)
                }

                IconButton(
                    onClick = onBookmark,
                    modifier = Modifier.testTag("ayah_bookmark_${ayah.ayahNumber}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "بک مارک کریں",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("ayah_copy_${ayah.ayahNumber}")
                ) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = "کاپی کریں",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("ayah_share_${ayah.ayahNumber}")
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "شیئر کریں",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onViewTafseer,
                    modifier = Modifier.testTag("ayah_tafseer_${ayah.ayahNumber}")
                ) {
                    Icon(
                        Icons.Default.LibraryBooks,
                        contentDescription = "آیت کی تفسیر دیکھیں",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
