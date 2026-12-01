package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HadithBookEntity
import com.example.data.local.HadithEntryDisplay
import com.example.data.local.UserPreferences
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HidayatTopBar
import com.example.ui.components.OrnamentalDivider
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.UrduNaskhFontFamily
import com.example.ui.theme.UrduNastaliqFontFamily
import kotlinx.coroutines.launch

@Composable
fun HadithListScreen(
    books: List<HadithBookEntity>,
    onOpenBook: (Long) -> Unit,
    onAddBook: (String, String, String) -> Unit,
    onRenameBook: (HadithBookEntity, String, String) -> Unit,
    onDeleteBook: (Long) -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<HadithBookEntity?>(null) }
    var deletingBook by remember { mutableStateOf<HadithBookEntity?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HidayatTopBar(
                title = "حدیث کی کتابیں",
                subtitle = "احادیثِ مبارکہ کا ذاتی تحقیقی ذخیرہ",
                onBackClick = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("نئی حدیث کی کتاب") },
                modifier = Modifier.testTag("hadith_add_book_fab")
            )
        }
    ) { innerPadding ->
        if (books.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.AutoStories,
                title = "کوئی حدیث کی کتاب موجود نہیں",
                description = "نئی حدیث کی کتاب شامل کرنے کے لیے نیچے بٹن دبائیں۔",
                actionLabel = "نئی کتاب بنائیں",
                onAction = { showAddDialog = true },
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(books, key = { it.id }) { book ->
                    var menuOpen by remember { mutableStateOf(false) }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenBook(book.id) }
                            .testTag("hadith_book_${book.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(book.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (book.compiler.isNotBlank()) {
                                    Text(book.compiler, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                                if (book.description.isNotBlank()) {
                                    Text(book.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "اختیارات")
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text("نام تبدیل کریں") },
                                        onClick = { menuOpen = false; editingBook = book }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("حذف کریں") },
                                        onClick = { menuOpen = false; deletingBook = book }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        HadithBookEditorDialog(
            title = "نئی حدیث کی کتاب",
            initialName = "",
            initialCompiler = "",
            initialDesc = "",
            onSave = { n, c, d -> onAddBook(n, c, d); showAddDialog = false },
            onDismiss = { showAddDialog = false }
        )
    }

    editingBook?.let { book ->
        HadithBookEditorDialog(
            title = "کتاب میں ترمیم",
            initialName = book.title,
            initialCompiler = book.compiler,
            initialDesc = book.description,
            onSave = { n, c, _ -> onRenameBook(book, n, c); editingBook = null },
            onDismiss = { editingBook = null }
        )
    }

    deletingBook?.let { book ->
        ConfirmDeleteDialog(
            title = "کتاب حذف کریں؟",
            message = "کیا آپ واقعی \"${book.title}\" کو حذف کرنا چاہتے ہیں؟",
            onConfirm = { onDeleteBook(book.id); deletingBook = null },
            onDismiss = { deletingBook = null }
        )
    }
}

@Composable
fun HadithDetailScreen(
    bookId: Long,
    book: HadithBookEntity?,
    entries: List<HadithEntryDisplay>,
    searchQuery: String,
    prefs: UserPreferences,
    onLoadBook: (Long) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddHadith: (Long, String, String, String, String, String) -> Unit,
    onDeleteHadith: (Long) -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    LaunchedEffect(bookId) { onLoadBook(bookId) }
    var showAddHadithDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val urduFontFamily = if (prefs.useNastaliqUrdu) UrduNastaliqFontFamily else UrduNaskhFontFamily

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HidayatTopBar(
                title = book?.title ?: "احادیث",
                subtitle = "${entries.size} محفوظ احادیث",
                onBackClick = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddHadithDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("نئی حدیث محفوظ کریں") },
                modifier = Modifier.testTag("hadith_add_entry_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 840.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("حدیث نمبر، عربی یا اردو متن تلاش کریں...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "تلاش") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )

            if (entries.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.AutoStories,
                    title = "اس کتاب میں ابھی کوئی حدیث درج نہیں",
                    description = "عربی متن، اردو ترجمہ، کتاب کا نام اور حدیث نمبر محفوظ کرنے کے لیے نیچے بٹن دبائیں۔",
                    actionLabel = "حدیث شامل کریں",
                    onAction = { showAddHadithDialog = true }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(entries, key = { it.id }) { h ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "${h.bookTitle} • حدیث نمبر ${h.hadithNumber}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            val text = "${h.arabicText}\n\n${h.urduTranslation}\n— ${h.bookTitle} (${h.hadithNumber})"
                                            clipboard.setText(AnnotatedString(text))
                                            scope.launch { snackbarHostState.showSnackbar("حدیث کاپی ہو گئی") }
                                        }) { Icon(Icons.Default.ContentCopy, contentDescription = "کاپی") }
                                        IconButton(onClick = {
                                            val text = "${h.arabicText}\n\n${h.urduTranslation}\n— ${h.bookTitle} (${h.hadithNumber})"
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, text)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "حدیث شیئر کریں"))
                                        }) { Icon(Icons.Default.Share, contentDescription = "شیئر") }
                                        IconButton(onClick = { onDeleteHadith(h.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                if (h.chapterTitle.isNotBlank()) {
                                    Text(h.chapterTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                                }
                                if (h.arabicText.isNotBlank()) {
                                    Text(
                                        text = h.arabicText,
                                        fontFamily = QuranArabicFontFamily,
                                        fontSize = prefs.arabicFontSize.sp,
                                        lineHeight = (prefs.arabicFontSize * 1.7f).sp
                                    )
                                }
                                if (h.arabicText.isNotBlank() && h.urduTranslation.isNotBlank()) {
                                    OrnamentalDivider()
                                }
                                if (h.urduTranslation.isNotBlank()) {
                                    Text(
                                        text = h.urduTranslation,
                                        fontFamily = urduFontFamily,
                                        fontSize = prefs.urduFontSize.sp,
                                        lineHeight = (prefs.urduFontSize * 1.8f).sp
                                    )
                                }
                                if (h.narrator.isNotBlank()) {
                                    Text("راوی: ${h.narrator}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddHadithDialog) {
        var hadithNo by remember { mutableStateOf("") }
        var chapter by remember { mutableStateOf("") }
        var narrator by remember { mutableStateOf("") }
        var arabic by remember { mutableStateOf("") }
        var urdu by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddHadithDialog = false },
            title = { Text("حدیث محفوظ کریں", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hadithNo,
                            onValueChange = { hadithNo = it },
                            label = { Text("حدیث نمبر") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = narrator,
                            onValueChange = { narrator = it },
                            label = { Text("راوی (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = chapter,
                        onValueChange = { chapter = it },
                        label = { Text("باب / عنوان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = arabic,
                        onValueChange = { arabic = it },
                        label = { Text("عربی متن") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = urdu,
                        onValueChange = { urdu = it },
                        label = { Text("اردو ترجمہ") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (arabic.isNotBlank() || urdu.isNotBlank()) {
                        onAddHadith(bookId, hadithNo.ifBlank { "1" }, chapter, arabic, urdu, narrator)
                        showAddHadithDialog = false
                    }
                }) { Text("محفوظ کریں") }
            },
            dismissButton = {
                TextButton(onClick = { showAddHadithDialog = false }) { Text("منسوخ") }
            }
        )
    }
}

@Composable
private fun HadithBookEditorDialog(
    title: String,
    initialName: String,
    initialCompiler: String,
    initialDesc: String,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var compiler by remember { mutableStateOf(initialCompiler) }
    var desc by remember { mutableStateOf(initialDesc) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("کتاب کا نام") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = compiler, onValueChange = { compiler = it }, label = { Text("مؤلف / امام") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("تفصیل") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSave(name, compiler, desc) }) { Text("محفوظ کریں") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("منسوخ") }
        }
    )
}
