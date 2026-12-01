package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TopicFolderEntity
import com.example.data.local.TopicWithMeta
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HidayatTopBar

@Composable
fun TopicsListScreen(
    topics: List<TopicWithMeta>,
    folders: List<TopicFolderEntity>,
    searchQuery: String,
    selectedFolderId: Long?,
    onSearchChange: (String) -> Unit,
    onSelectFolder: (Long?) -> Unit,
    onOpenTopicBook: (Long) -> Unit,
    onCreateTopic: (title: String, folderId: Long?, description: String) -> Unit,
    onRenameTopic: (topicId: Long, title: String, description: String, folderId: Long?) -> Unit,
    onDeleteTopic: (Long) -> Unit,
    onMoveTopicOrder: (Int, Boolean) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFolder: (TopicFolderEntity, String) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    onMoveFolderOrder: (Int, Boolean) -> Unit,
    onAddAyahToTopicNavigate: () -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val activeFolder = remember(folders, selectedFolderId) {
        folders.find { it.id == selectedFolderId }
    }

    // System Back inside a letter folder returns to the alphabetical folders grid
    BackHandler(enabled = activeFolder != null) {
        onSearchChange("")
        onSelectFolder(null)
    }

    var reorderMode by remember { mutableStateOf(false) }
    var showCreateTopicDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var editingTopic by remember { mutableStateOf<TopicWithMeta?>(null) }
    var deletingTopic by remember { mutableStateOf<TopicWithMeta?>(null) }
    var editingFolder by remember { mutableStateOf<TopicFolderEntity?>(null) }
    var deletingFolder by remember { mutableStateOf<TopicFolderEntity?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HidayatTopBar(
                title = if (activeFolder != null) activeFolder.name else "قرآن مجید کے موضوعات",
                subtitle = null,
                onBackClick = {
                    if (activeFolder != null) {
                        onSearchChange("")
                        onSelectFolder(null)
                    } else {
                        onBack()
                    }
                },
                actions = {
                    if (activeFolder == null) {
                        IconButton(
                            onClick = { showCreateFolderDialog = true },
                            modifier = Modifier.testTag("topics_add_folder_btn")
                        ) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = "نیا فولڈر بنائیں")
                        }
                    }
                    IconButton(
                        onClick = { reorderMode = !reorderMode },
                        modifier = Modifier.testTag("topics_reorder_toggle")
                    ) {
                        Icon(
                            Icons.Default.SwapVert,
                            contentDescription = "ترتیب تبدیل کریں",
                            tint = if (reorderMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeFolder != null) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateTopicDialog = true },
                    icon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null) },
                    text = { Text("نیا موضوع") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("topics_create_fab")
                )
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWide = maxWidth >= 600.dp
            val gridColumns = if (isWide) 5 else 3

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
                    .align(Alignment.TopCenter)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            if (activeFolder != null) "اس فولڈر میں موضوع تلاش کریں..."
                            else "فولڈر یا موضوع تلاش کریں..."
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "تلاش") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "صاف کریں")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("topics_search_input")
                )

                if (reorderMode) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (activeFolder == null) "فولڈرز کی ترتیب تبدیل کرنے کے لیے تیروں کا استعمال کریں" else "موضوعات کی ترتیب تبدیل کرنے کے لیے تیروں کا استعمال کریں",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (activeFolder == null && searchQuery.isBlank()) {
                    // Level 1: Alphabetical Folders Grid
                    if (folders.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.FolderOpen,
                            title = "کوئی فولڈر موجود نہیں",
                            description = "نیا فولڈر بنانے کے لیے اوپر نیا فولڈر بٹن دبائیں۔",
                            actionLabel = "نیا فولڈر بنائیں",
                            onAction = { showCreateFolderDialog = true }
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridColumns),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("alphabet_folders_grid")
                        ) {
                            gridItemsIndexed(folders, key = { _, f -> f.id }) { index, folder ->
                                AlphabetFolderCard(
                                    folder = folder,
                                    index = index,
                                    total = folders.size,
                                    reorderMode = reorderMode,
                                    onOpen = {
                                        reorderMode = false
                                        onSelectFolder(folder.id)
                                    },
                                    onRename = { editingFolder = folder },
                                    onDelete = { deletingFolder = folder },
                                    onMoveUp = { onMoveFolderOrder(index, true) },
                                    onMoveDown = { onMoveFolderOrder(index, false) }
                                )
                            }
                        }
                    }
                } else if (activeFolder == null && searchQuery.isNotBlank()) {
                    // Search across folders and created topics
                    val q = searchQuery.trim()
                    val matchedFolders = folders.filter { it.name.contains(q, ignoreCase = true) }
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (matchedFolders.isNotEmpty()) {
                            item {
                                Text("فولڈرز", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            items(matchedFolders, key = { "f_${it.id}" }) { folder ->
                                Card(
                                    onClick = {
                                        onSearchChange("")
                                        onSelectFolder(folder.id)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text(folder.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (topics.isNotEmpty()) {
                            item {
                                Text("موضوعات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            itemsIndexed(topics, key = { _, item -> item.id }) { index, topic ->
                                TopicListCard(
                                    topic = topic,
                                    index = index,
                                    total = topics.size,
                                    reorderMode = false,
                                    onOpen = { onOpenTopicBook(topic.id) },
                                    onAddAyah = onAddAyahToTopicNavigate,
                                    onEdit = { editingTopic = topic },
                                    onDelete = { deletingTopic = topic },
                                    onMoveUp = {},
                                    onMoveDown = {}
                                )
                            }
                        }

                        if (matchedFolders.isEmpty() && topics.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Default.SearchOff,
                                    title = "کوئی نتیجہ نہیں ملا",
                                    description = "اس نام کا کوئی فولڈر یا موضوع ابھی موجود نہیں۔"
                                )
                            }
                        }
                    }
                } else {
                    // Level 2: Inside a Letter Folder (e.g., ب)
                    if (topics.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.CreateNewFolder,
                            title = "فولڈر \"${activeFolder?.name}\" ابھی خالی ہے",
                            description = "اس حرف کے اندر اپنا موضوع بنانے کے لیے نیچے \"نیا موضوع بنائیں\" بٹن دبائیں۔",
                            actionLabel = "نیا موضوع بنائیں",
                            onAction = { showCreateTopicDialog = true }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(topics, key = { _, item -> item.id }) { index, topic ->
                                TopicListCard(
                                    topic = topic,
                                    index = index,
                                    total = topics.size,
                                    reorderMode = reorderMode,
                                    onOpen = { onOpenTopicBook(topic.id) },
                                    onAddAyah = onAddAyahToTopicNavigate,
                                    onEdit = { editingTopic = topic },
                                    onDelete = { deletingTopic = topic },
                                    onMoveUp = { onMoveTopicOrder(index, true) },
                                    onMoveDown = { onMoveTopicOrder(index, false) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateTopicDialog) {
        TopicEditorDialog(
            dialogTitle = "نیا موضوع بنائیں",
            initialTitle = "",
            initialDescription = "",
            initialFolderId = selectedFolderId,
            folders = folders,
            onSave = { title, desc, folderId ->
                onCreateTopic(title, folderId, desc)
                showCreateTopicDialog = false
            },
            onDismiss = { showCreateTopicDialog = false }
        )
    }

    editingTopic?.let { topic ->
        TopicEditorDialog(
            dialogTitle = "موضوع کا نام تبدیل کریں",
            initialTitle = topic.title,
            initialDescription = topic.description,
            initialFolderId = topic.folderId,
            folders = folders,
            onSave = { title, desc, folderId ->
                onRenameTopic(topic.id, title, desc, folderId)
                editingTopic = null
            },
            onDismiss = { editingTopic = null }
        )
    }

    deletingTopic?.let { topic ->
        ConfirmDeleteDialog(
            title = "موضوع حذف کریں؟",
            message = "کیا آپ واقعی موضوع \"${topic.title}\" کو حذف کرنا چاہتے ہیں؟",
            onConfirm = {
                onDeleteTopic(topic.id)
                deletingTopic = null
            },
            onDismiss = { deletingTopic = null }
        )
    }

    if (showCreateFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("نیا فولڈر بنائیں", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("فولڈر کا نام") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (folderName.isNotBlank()) {
                        onCreateFolder(folderName.trim())
                        showCreateFolderDialog = false
                    }
                }) { Text("بنائیں") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("منسوخ") }
            }
        )
    }

    editingFolder?.let { folder ->
        var name by remember(folder.id) { mutableStateOf(folder.name) }
        AlertDialog(
            onDismissRequest = { editingFolder = null },
            title = { Text("فولڈر کا نام تبدیل کریں", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("فولڈر کا نام") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onRenameFolder(folder, name.trim())
                        editingFolder = null
                    }
                }) { Text("محفوظ کریں") }
            },
            dismissButton = {
                TextButton(onClick = { editingFolder = null }) { Text("منسوخ") }
            }
        )
    }

    deletingFolder?.let { folder ->
        ConfirmDeleteDialog(
            title = "فولڈر حذف کریں؟",
            message = "کیا آپ واقعی فولڈر \"${folder.name}\" کو حذف کرنا چاہتے ہیں؟",
            onConfirm = {
                onDeleteFolder(folder.id)
                deletingFolder = null
            },
            onDismiss = { deletingFolder = null }
        )
    }
}

@Composable
private fun AlphabetFolderCard(
    folder: TopicFolderEntity,
    index: Int,
    total: Int,
    reorderMode: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.02f)
            .testTag("alphabet_folder_${folder.name}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle menu in corner
            if (!reorderMode) {
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "فولڈر اختیارات",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("فولڈر کھولیں") },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                            onClick = { menuExpanded = false; onOpen() }
                        )
                        DropdownMenuItem(
                            text = { Text("نام تبدیل کریں") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = { menuExpanded = false; onRename() }
                        )
                        DropdownMenuItem(
                            text = { Text("حذف کریں") },
                            leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = folder.name,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                }

                if (reorderMode) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = index > 0,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "آگے کریں")
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = index < total - 1,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "پیچھے کریں")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicListCard(
    topic: TopicWithMeta,
    index: Int,
    total: Int,
    reorderMode: Boolean,
    onOpen: () -> Unit,
    onAddAyah: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("topic_card_${topic.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = topic.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (topic.description.isNotBlank()) {
                    Text(
                        text = topic.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (topic.ayahCount > 0) {
                    Text(
                        text = "${topic.ayahCount} محفوظ آیات",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (reorderMode) {
                Row {
                    IconButton(onClick = onMoveUp, enabled = index > 0) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "اوپر کریں")
                    }
                    IconButton(onClick = onMoveDown, enabled = index < total - 1) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "نیچے کریں")
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onAddAyah) {
                        Icon(
                            Icons.Default.PlaylistAdd,
                            contentDescription = "قرآن مجید سے آیت شامل کریں",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "اختیارات")
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("موضوع کھولیں") },
                                leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                                onClick = { menuExpanded = false; onOpen() }
                            )
                            DropdownMenuItem(
                                text = { Text("قرآن سے آیات شامل کریں") },
                                leadingIcon = { Icon(Icons.Default.PlaylistAdd, contentDescription = null) },
                                onClick = { menuExpanded = false; onAddAyah() }
                            )
                            DropdownMenuItem(
                                text = { Text("نام تبدیل کریں") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = { menuExpanded = false; onEdit() }
                            )
                            DropdownMenuItem(
                                text = { Text("حذف کریں") },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { menuExpanded = false; onDelete() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicEditorDialog(
    dialogTitle: String,
    initialTitle: String,
    initialDescription: String,
    initialFolderId: Long?,
    folders: List<TopicFolderEntity>,
    onSave: (String, String, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf(initialDescription) }
    var selectedFolderId by remember { mutableStateOf(initialFolderId ?: folders.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("موضوع کا نام") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("topic_editor_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("مختصر تفصیل (اختیاری)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (folders.isNotEmpty()) {
                    Text("حرف / فولڈر:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(folders, key = { it.id }) { f ->
                            FilterChip(
                                selected = selectedFolderId == f.id,
                                onClick = { selectedFolderId = f.id },
                                label = { Text(f.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onSave(title, description, selectedFolderId) },
                modifier = Modifier.testTag("topic_editor_save_btn")
            ) { Text("محفوظ کریں") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("منسوخ") }
        }
    )
}
