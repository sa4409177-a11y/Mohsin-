package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TafseerBookEntity
import com.example.data.local.TafseerEntryDisplay
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HidayatTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun TafseerListScreen(
    books: List<TafseerBookEntity>,
    onOpenBook: (Long) -> Unit,
    onOpenPdf: (Long) -> Unit,
    onAddBook: (String, String, String) -> Unit,
    onImportPdf: (Uri, String, String) -> Unit,
    onRenameBook: (TafseerBookEntity, String, String) -> Unit,
    onDeleteBook: (TafseerBookEntity) -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    var showAddBookDialog by remember { mutableStateOf(false) }
    var pendingPdfUri by remember { mutableStateOf<Uri?>(null) }
    var editingBook by remember { mutableStateOf<TafseerBookEntity?>(null) }
    var deletingBook by remember { mutableStateOf<TafseerBookEntity?>(null) }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingPdfUri = uri
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HidayatTopBar(
                title = "تفاسیر کا فولڈر",
                subtitle = "کتبِ تفسیر، ذاتی حواشی اور PDF کتب",
                onBackClick = onBack,
                actions = {
                    IconButton(
                        onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.testTag("tafseer_import_pdf_btn")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF کتاب شامل کریں")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddBookDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("نئی تفسیر") },
                modifier = Modifier.testTag("tafseer_add_book_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 840.dp)
        ) {
            Surface(
                onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تفسیر کی PDF یا کتاب شامل کریں", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("موبائل سے کوئی بھی PDF تفسیر ایپ میں محفوظ کریں", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (books.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.LibraryBooks,
                    title = "ابھی کوئی تفسیر شامل نہیں",
                    description = "نئی تفسیر کتاب بنائیں یا اپنے فون سے PDF تفسیر شامل کریں۔"
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(books, key = { it.id }) { book ->
                        var menuOpen by remember { mutableStateOf(false) }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (!book.pdfLocalPath.isNullOrBlank()) onOpenPdf(book.id)
                                    else onOpenBook(book.id)
                                }
                                .testTag("tafseer_book_${book.id}"),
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
                                        .background(
                                            if (!book.pdfLocalPath.isNullOrBlank()) MaterialTheme.colorScheme.secondaryContainer
                                            else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (!book.pdfLocalPath.isNullOrBlank()) Icons.Default.PictureAsPdf else Icons.Default.LibraryBooks,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(book.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (book.author.isNotBlank()) {
                                        Text(book.author, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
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
                                        if (!book.pdfLocalPath.isNullOrBlank()) {
                                            DropdownMenuItem(
                                                text = { Text("PDF کتاب پڑھیں") },
                                                onClick = { menuOpen = false; onOpenPdf(book.id) }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("تفسیری نوٹس دیکھیں") },
                                            onClick = { menuOpen = false; onOpenBook(book.id) }
                                        )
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
    }

    if (showAddBookDialog) {
        TafseerBookDialog(
            title = "نئی تفسیر شامل کریں",
            initialName = "",
            initialAuthor = "",
            initialDesc = "",
            showDescription = true,
            onSave = { name, author, desc ->
                onAddBook(name, author, desc)
                showAddBookDialog = false
            },
            onDismiss = { showAddBookDialog = false }
        )
    }

    pendingPdfUri?.let { uri ->
        TafseerBookDialog(
            title = "PDF تفسیر کا نام درج کریں",
            initialName = "",
            initialAuthor = "",
            initialDesc = "",
            showDescription = false,
            onSave = { name, author, _ ->
                onImportPdf(uri, name, author)
                pendingPdfUri = null
            },
            onDismiss = { pendingPdfUri = null }
        )
    }

    editingBook?.let { book ->
        TafseerBookDialog(
            title = "تفسیر کا نام تبدیل کریں",
            initialName = book.title,
            initialAuthor = book.author,
            initialDesc = book.description,
            showDescription = false,
            onSave = { name, author, _ ->
                onRenameBook(book, name, author)
                editingBook = null
            },
            onDismiss = { editingBook = null }
        )
    }

    deletingBook?.let { book ->
        ConfirmDeleteDialog(
            title = "تفسیر حذف کریں؟",
            message = "کیا آپ واقعی \"${book.title}\" کو حذف کرنا چاہتے ہیں؟",
            onConfirm = {
                onDeleteBook(book)
                deletingBook = null
            },
            onDismiss = { deletingBook = null }
        )
    }
}

@Composable
fun TafseerDetailScreen(
    bookId: Long,
    book: TafseerBookEntity?,
    entries: List<TafseerEntryDisplay>,
    searchQuery: String,
    onLoadBook: (Long) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddEntry: (Long, Int, Int, String, String) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onOpenPdf: (Long) -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    LaunchedEffect(bookId) { onLoadBook(bookId) }
    var showAddEntryDialog by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HidayatTopBar(
                title = book?.title ?: "تفسیر",
                subtitle = book?.author?.takeIf { it.isNotBlank() },
                onBackClick = onBack,
                actions = {
                    if (!book?.pdfLocalPath.isNullOrBlank()) {
                        IconButton(onClick = { onOpenPdf(bookId) }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF کھولیں")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddEntryDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("تفسیری اندراج") }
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
                placeholder = { Text("اس تفسیر کے اندر لفظ یا سورت:آیت تلاش کریں...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "تلاش") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )

            if (entries.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.MenuBook,
                    title = "کوئی تفسیری اندراج موجود نہیں",
                    description = "اس کتاب میں آیات کی تفسیر یا تحقیقی نوٹس شامل کرنے کے لیے نیچے بٹن دبائیں۔",
                    actionLabel = "تفسیری نوٹ لکھیں",
                    onAction = { showAddEntryDialog = true }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(entries, key = { it.id }) { entry ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (entry.surahNumber > 0) "سورۃ ${entry.surahNumber} • آیت ${entry.ayahNumber}" else "عمومی تفسیری نوٹ",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف کریں", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Text(entry.heading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(entry.content, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEntryDialog) {
        var surahStr by remember { mutableStateOf("1") }
        var ayahStr by remember { mutableStateOf("1") }
        var heading by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddEntryDialog = false },
            title = { Text("تفسیری اندراج شامل کریں", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = surahStr,
                            onValueChange = { surahStr = it.filter(Char::isDigit) },
                            label = { Text("سورت نمبر") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ayahStr,
                            onValueChange = { ayahStr = it.filter(Char::isDigit) },
                            label = { Text("آیت نمبر") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = heading,
                        onValueChange = { heading = it },
                        label = { Text("عنوان") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("تفسیر / تشریح") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val s = (surahStr.toIntOrNull() ?: 0).coerceIn(0, 114)
                    val a = (ayahStr.toIntOrNull() ?: 0).coerceAtLeast(0)
                    if (heading.isNotBlank() && content.isNotBlank()) {
                        onAddEntry(bookId, s, a, heading, content)
                        showAddEntryDialog = false
                    }
                }) { Text("محفوظ کریں") }
            },
            dismissButton = {
                TextButton(onClick = { showAddEntryDialog = false }) { Text("منسوخ") }
            }
        )
    }
}

@Composable
fun TafseerPdfViewerScreen(
    bookId: Long,
    book: TafseerBookEntity?,
    onLoadBook: (Long) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(bookId) { onLoadBook(bookId) }
    var currentPage by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    val pdfPath = book?.pdfLocalPath

    LaunchedEffect(pdfPath, currentPage, zoomScale) {
        if (pdfPath.isNullOrBlank()) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val file = File(pdfPath)
            if (!file.exists()) return@withContext
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        pageCount = renderer.pageCount
                        if (currentPage in 0 until renderer.pageCount) {
                            renderer.openPage(currentPage).use { page ->
                                val width = (page.width * 2 * zoomScale).toInt().coerceIn(400, 2400)
                                val height = (page.height * 2 * zoomScale).toInt().coerceIn(400, 3400)
                                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmap = bmp
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            HidayatTopBar(
                title = book?.title ?: "PDF مطالعہ",
                subtitle = if (pageCount > 0) "صفحہ ${currentPage + 1} از $pageCount" else null,
                onBackClick = onBack,
                actions = {
                    IconButton(onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(0.75f) }) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "زوم کم کریں")
                    }
                    IconButton(onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(2.0f) }) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "زوم بڑھائیں")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFFECEAE4))
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                val bmp = bitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "PDF صفحہ ${currentPage + 1}",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    )
                } else {
                    CircularProgressIndicator()
                }
            }

            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (currentPage > 0) currentPage-- },
                        enabled = currentPage > 0
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "پچھلا صفحہ")
                    }
                    Text(
                        text = "صفحہ ${currentPage + 1} / ${pageCount.coerceAtLeast(1)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { if (currentPage < pageCount - 1) currentPage++ },
                        enabled = currentPage < pageCount - 1
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "اگلا صفحہ")
                    }
                }
            }
        }
    }
}

@Composable
private fun TafseerBookDialog(
    title: String,
    initialName: String,
    initialAuthor: String,
    initialDesc: String,
    showDescription: Boolean,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var author by remember { mutableStateOf(initialAuthor) }
    var desc by remember { mutableStateOf(initialDesc) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("کتاب کا نام") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("مصنف / مفسر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showDescription) {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("مختصر تعارف") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSave(name, author, desc) }) { Text("محفوظ کریں") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("منسوخ") }
        }
    )
}
