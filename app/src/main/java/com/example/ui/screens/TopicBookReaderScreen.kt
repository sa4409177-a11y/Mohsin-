package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.*

fun buildContinuousTopicBookText(
    ayahs: List<TopicAyahDisplay>,
    surahRefColor: Color,
    ayahNumColor: Color,
    translationColor: Color,
    onOpenInSurah: ((Int, Int) -> Unit)? = null
): AnnotatedString {
    return buildAnnotatedString {
        ayahs.forEachIndexed { index, item ->
            val cleanTranslation = item.urduSnapshot
                .replace(Regex("\\s+"), " ")
                .trim()
            val cleanSurahName = item.surahNameUrdu
                .removePrefix("سورۃ ")
                .trim()
                .ifEmpty { item.surahNameUrdu.trim() }

            val isNewSurahGroup = index == 0 || ayahs[index - 1].surahNumber != item.surahNumber

            val appendReference: AnnotatedString.Builder.() -> Unit = {
                if (isNewSurahGroup) {
                    withStyle(SpanStyle(color = surahRefColor, fontWeight = FontWeight.Bold)) {
                        append("($cleanSurahName :${item.surahNumber})")
                    }
                    append(" ")
                }
                withStyle(SpanStyle(color = ayahNumColor, fontWeight = FontWeight.Bold)) {
                    append("(${item.ayahNumber})")
                }
            }

            if (onOpenInSurah != null) {
                val link = LinkAnnotation.Clickable(
                    tag = "ayah_ref_${item.surahNumber}_${item.ayahNumber}",
                    styles = TextLinkStyles(style = SpanStyle(fontWeight = FontWeight.Bold)),
                    linkInteractionListener = {
                        onOpenInSurah(item.surahNumber, item.ayahNumber)
                    }
                )
                withLink(link) {
                    appendReference()
                }
            } else {
                appendReference()
            }

            if (cleanTranslation.isNotEmpty()) {
                append(" ")
                withStyle(SpanStyle(color = translationColor)) {
                    append(cleanTranslation)
                }
            }

            if (index < ayahs.lastIndex) {
                append(" ")
            }
        }
    }
}

@Composable
fun TopicBookReaderScreen(
    topicId: Long,
    topic: TopicEntity?,
    ayahs: List<TopicAyahDisplay>,
    allTopics: List<TopicWithMeta>,
    folders: List<TopicFolderEntity>,
    prefs: UserPreferences,
    onLoadTopic: (Long) -> Unit,
    onToggleSortMode: (Long, Boolean) -> Unit,
    onReorderAyah: (Int, Boolean) -> Unit,
    onRemoveAyah: (Long) -> Unit,
    onMoveAyahToTopic: (TopicAyahDisplay, Long) -> Unit,
    onUpdateAyahNote: (Long, String) -> Unit,
    onNavigateToQuran: () -> Unit,
    onOpenInSurah: (Int, Int) -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    LaunchedEffect(topicId) {
        onLoadTopic(topicId)
    }

    var isManageMode by remember { mutableStateOf(false) }
    var movingItem by remember { mutableStateOf<TopicAyahDisplay?>(null) }
    var noteEditingItem by remember { mutableStateOf<TopicAyahDisplay?>(null) }

    val urduFontFamily = if (prefs.useNastaliqUrdu) UrduNastaliqFontFamily else UrduNaskhFontFamily
    val isDark = when (prefs.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val bookSurface = if (isDark) DarkBookSurface else ParchmentBookSurface
    val bookBorder = if (isDark) DarkParchmentBorder else ParchmentBorder
    val surahRefColor = MaterialTheme.colorScheme.primary
    val ayahNumColor = if (isDark) Color(0xFFF2C265) else Color(0xFFA85C00)
    val translationColor = MaterialTheme.colorScheme.onSurface

    val continuousBookText = remember(ayahs, surahRefColor, ayahNumColor, translationColor) {
        buildContinuousTopicBookText(
            ayahs = ayahs,
            surahRefColor = surahRefColor,
            ayahNumColor = ayahNumColor,
            translationColor = translationColor,
            onOpenInSurah = onOpenInSurah
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HidayatTopBar(
                title = topic?.title ?: "موضوعاتی کتاب",
                subtitle = null,
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = onNavigateToQuran,
                        modifier = Modifier.testTag("topic_book_add_ayah_btn")
                    ) {
                        Icon(
                            Icons.Default.PlaylistAdd,
                            contentDescription = "قرآن مجید سے آیت شامل کریں"
                        )
                    }
                    FilledTonalButton(
                        onClick = { isManageMode = !isManageMode },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .testTag("topic_book_mode_toggle")
                    ) {
                        Icon(
                            imageVector = if (isManageMode) Icons.Default.MenuBook else Icons.Default.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isManageMode) "کتابی مطالعہ" else "ترتیب و انتظام")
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
            if (isManageMode) {
                // Manage, Reorder, Move, Delete Mode (Urdu translation only)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 820.dp)
                        .align(Alignment.TopCenter)
                ) {
                    topic?.let { t ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (t.sortByQuranOrder) "ترتیب: خودکار قرآنی ترتیب" else "ترتیب: ذاتی کسٹم ترتیب",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (t.sortByQuranOrder) "آیات سورت اور آیت نمبر کے مطابق خودکار مرتب ہیں" else "آپ تیروں سے آیات کی ترتیب بدل سکتے ہیں",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = !t.sortByQuranOrder,
                                    onCheckedChange = { custom -> onToggleSortMode(t.id, !custom) },
                                    modifier = Modifier.testTag("topic_custom_order_switch")
                                )
                            }
                        }
                    }

                    if (ayahs.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.LibraryAdd,
                            title = "اس موضوع میں ابھی کوئی آیت شامل نہیں",
                            description = "قرآن مجید کھول کر کسی بھی آیت پر \"موضوعات\" بٹن دبائیں اور اس موضوع میں محفوظ کریں۔",
                            actionLabel = "قرآن مجید کھولیں",
                            onAction = onNavigateToQuran
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(ayahs, key = { _, item -> item.id }) { index, item ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AyahReferenceBadge(
                                                surahNameUrdu = item.surahNameUrdu,
                                                surahNumber = item.surahNumber,
                                                ayahNumber = item.ayahNumber
                                            )
                                            Row {
                                                if (topic?.sortByQuranOrder == false) {
                                                    IconButton(onClick = { onReorderAyah(index, true) }, enabled = index > 0) {
                                                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "اوپر")
                                                    }
                                                    IconButton(onClick = { onReorderAyah(index, false) }, enabled = index < ayahs.size - 1) {
                                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "نیچے")
                                                    }
                                                }
                                                IconButton(onClick = { noteEditingItem = item }) {
                                                    Icon(Icons.Default.EditNote, contentDescription = "نوٹ لکھیں")
                                                }
                                                IconButton(onClick = { movingItem = item }) {
                                                    Icon(Icons.Default.DriveFileMove, contentDescription = "دوسرے موضوع میں منتقل کریں")
                                                }
                                                IconButton(onClick = { onRemoveAyah(item.id) }) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف کریں", tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                        Text(
                                            text = item.urduSnapshot,
                                            fontFamily = urduFontFamily,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 3
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Single Continuous Scrollable Book Page
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 820.dp)
                        .align(Alignment.TopCenter)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("topic_book_continuous_scroll")
                ) {
                    if (ayahs.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.LibraryAdd,
                            title = "اس موضوع میں ابھی کوئی آیت شامل نہیں",
                            description = "قرآن مجید کھول کر کسی بھی آیت پر \"موضوعات\" بٹن دبائیں اور اس موضوع میں محفوظ کریں۔",
                            actionLabel = "قرآن مجید کھولیں",
                            onAction = onNavigateToQuran
                        )
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = bookSurface,
                            border = BorderStroke(1.5.dp, bookBorder),
                            tonalElevation = 1.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                                    .border(1.dp, bookBorder.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = topic?.title ?: "",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (!topic?.description.isNullOrBlank()) {
                                    Text(
                                        text = topic?.description ?: "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Text(
                                    text = "ترجمہ: مفتی محمد تقی عثمانی",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OrnamentalDivider()

                                SelectionContainer {
                                    Text(
                                        text = continuousBookText,
                                        fontFamily = urduFontFamily,
                                        fontSize = prefs.urduFontSize.sp,
                                        lineHeight = (prefs.urduFontSize * 1.9f).sp,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("topic_book_continuous_text")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Move Ayah to another Topic
    movingItem?.let { item ->
        TopicPickerBottomSheet(
            ayahReferenceTitle = "${item.surahNameUrdu} (${item.surahNumber}) آیت ${item.ayahNumber} منتقل کریں",
            topics = allTopics.filter { it.id != topicId },
            folders = folders,
            alreadyInTopicIds = emptySet(),
            onSelectTopic = { targetId ->
                onMoveAyahToTopic(item, targetId)
                movingItem = null
            },
            onCreateAndAddTopic = { _, _ -> },
            onDismiss = { movingItem = null }
        )
    }

    // Edit note for Topic Ayah
    noteEditingItem?.let { item ->
        var note by remember(item.id) { mutableStateOf(item.note) }
        AlertDialog(
            onDismissRequest = { noteEditingItem = null },
            title = { Text("موضوعی نوٹ • ${item.surahNameUrdu} ${item.ayahNumber}", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("تحقیقی وضاحت یا حوالہ") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAyahNote(item.id, note)
                    noteEditingItem = null
                }) { Text("محفوظ کریں") }
            },
            dismissButton = {
                TextButton(onClick = { noteEditingItem = null }) { Text("منسوخ") }
            }
        )
    }
}
