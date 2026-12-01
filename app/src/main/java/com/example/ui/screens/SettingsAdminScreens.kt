package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.*
import com.example.data.remote.QuranApiService
import com.example.data.repository.QuranSyncState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.HidayatTopBar
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.UrduNaskhFontFamily
import com.example.ui.theme.UrduNastaliqFontFamily
import com.example.ui.viewmodel.HomeStats
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    stats: HomeStats,
    syncState: QuranSyncState,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetArabicSize: (Int) -> Unit,
    onSetUrduSize: (Int) -> Unit,
    onSetUseNastaliq: (Boolean) -> Unit,
    onSetArabicEdition: (String) -> Unit,
    onSetAyahsPerBookPage: (Int) -> Unit,
    onDownloadFullQuran: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onBack: () -> Unit
) {
    val urduFontFamily = if (prefs.useNastaliqUrdu) UrduNastaliqFontFamily else UrduNaskhFontFamily

    Scaffold(
        topBar = {
            HidayatTopBar(
                title = "سیٹنگز",
                subtitle = "ڈیزائن، فونٹ، رسم الخط اور ذاتی انتظام",
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme Selection
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ایپ کا تھیم (ڈارک / لائٹ موڈ)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = prefs.themeMode == ThemeMode.SYSTEM,
                                onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                                label = { Text("سسٹم") }
                            )
                            FilterChip(
                                selected = prefs.themeMode == ThemeMode.LIGHT,
                                onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                                label = { Text("لائٹ موڈ") }
                            )
                            FilterChip(
                                selected = prefs.themeMode == ThemeMode.DARK,
                                onClick = { onSetThemeMode(ThemeMode.DARK) },
                                label = { Text("ڈارک موڈ") }
                            )
                        }
                    }
                }
            }

            // Font Sizing & Urdu Font Style
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("عربی اور اردو فونٹ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                        Text("عربی متن کا سائز: ${prefs.arabicFontSize}", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = prefs.arabicFontSize.toFloat(),
                            onValueChange = { onSetArabicSize(it.toInt()) },
                            valueRange = 18f..42f
                        )

                        Text("اردو ترجمے کا سائز: ${prefs.urduFontSize}", style = MaterialTheme.typography.labelLarge)
                        Slider(
                            value = prefs.urduFontSize.toFloat(),
                            onValueChange = { onSetUrduSize(it.toInt()) },
                            valueRange = 14f..30f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("اردو خطِ نستعلیق استعمال کریں", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("بند ہونے پر واضح خطِ نسخ استعمال ہوگا", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = prefs.useNastaliqUrdu,
                                onCheckedChange = onSetUseNastaliq
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "اَلْحَمْدُ لِلّٰہِ رَبِّ الْعٰلَمِیْنَ",
                                    fontFamily = QuranArabicFontFamily,
                                    fontSize = prefs.arabicFontSize.sp
                                )
                                Text(
                                    text = "تمام تعریفیں اللہ کے لیے ہیں جو تمام جہانوں کا رب ہے",
                                    fontFamily = urduFontFamily,
                                    fontSize = prefs.urduFontSize.sp
                                )
                            }
                        }
                    }
                }
            }

            // Arabic Script & Book Pagination
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("قرآنی رسم الخط اور کتابی صفحہ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = prefs.arabicScriptEdition == QuranApiService.ARABIC_UTHMANI_EDITION,
                                onClick = { onSetArabicEdition(QuranApiService.ARABIC_UTHMANI_EDITION) },
                                label = { Text("عثمانی رسم الخط") }
                            )
                            FilterChip(
                                selected = prefs.arabicScriptEdition == QuranApiService.ARABIC_INDOPAK_EDITION,
                                onClick = { onSetArabicEdition(QuranApiService.ARABIC_INDOPAK_EDITION) },
                                label = { Text("انڈو پاک رسم الخط") }
                            )
                        }
                        Text("موضوعاتی کتاب کے ایک صفحے پر آیات: ${prefs.ayahsPerBookPage}", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4, 5).forEach { count ->
                                FilterChip(
                                    selected = prefs.ayahsPerBookPage == count,
                                    onClick = { onSetAyahsPerBookPage(count) },
                                    label = { Text("$count آیات") }
                                )
                            }
                        }
                    }
                }
            }

            // Offline Quran & Admin Panel
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("آف لائن ڈیٹا اور انتظامی کنٹرول", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("آف لائن محفوظ آیات: ${stats.cachedAyahCount} / 6236", style = MaterialTheme.typography.bodyMedium)
                        if (syncState.isSyncing) {
                            LinearProgressIndicator(progress = { syncState.progressFraction }, modifier = Modifier.fillMaxWidth())
                            Text(syncState.progressMessage, style = MaterialTheme.typography.labelMedium)
                        } else {
                            Button(onClick = onDownloadFullQuran, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("مکمل قرآن مجید آف لائن ڈاؤن لوڈ کریں")
                            }
                        }
                        FilledTonalButton(
                            onClick = onOpenAdminPanel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_open_admin_btn")
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ذاتی انتظامی پینل و بیک اپ کھولیں")
                        }
                    }
                }
            }
        }
    }
}

private enum class AdminTab(val label: String) {
    BACKUP("بیک اپ و بحالی"),
    FOLDERS("فولڈرز"),
    TOPICS("موضوعات"),
    TRANSLATION("ترجمہ ترمیم"),
    BOOKS("کتب و احادیث")
}

@Composable
fun AdminPanelScreen(
    folders: List<TopicFolderEntity>,
    topics: List<TopicWithMeta>,
    tafseerBooks: List<TafseerBookEntity>,
    hadithBooks: List<HadithBookEntity>,
    onCreateFolder: (String, String) -> Unit,
    onRenameFolder: (TopicFolderEntity, String) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    onCreateTopic: (String, Long?, String) -> Unit,
    onDeleteTopic: (Long) -> Unit,
    onLookupAyah: suspend (Int, Int) -> AyahEntity?,
    onSaveAyahTranslation: (Int, String) -> Unit,
    onAddAyahToTopicByRef: suspend (Long, Int, Int) -> String,
    onAddTafseerBook: (String, String, String) -> Unit,
    onDeleteTafseerBook: (TafseerBookEntity) -> Unit,
    onAddHadithBook: (String, String, String) -> Unit,
    onDeleteHadithBook: (Long) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri, Boolean) -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    var selectedTab by remember { mutableStateOf(AdminTab.BACKUP) }
    var replaceOnRestore by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreBackup(uri, replaceOnRestore)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HidayatTopBar(
                title = "ذاتی انتظامی پینل",
                subtitle = "مکمل مواد، فولڈرز، تراجم، کتب اور بیک اپ پر اختیار",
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
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AdminTab.entries) { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("admin_tab_${tab.name}")
                    )
                }
            }

            when (selectedTab) {
                AdminTab.BACKUP -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("مکمل ڈیٹا بیک اپ (JSON)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "آپ کے تمام موضوعات (${topics.size})، فولڈرز (${folders.size})، محفوظ آیات، بک مارکس، ذاتی نوٹس، تفاسیر اور احادیث ایک محفوظ JSON فائل میں ایکسپورٹ ہوں گے۔",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Button(
                                        onClick = {
                                            exportLauncher.launch("islamic_hidayat_backup_${System.currentTimeMillis()}.json")
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_export_backup_btn")
                                    ) {
                                        Icon(Icons.Default.Backup, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("بیک اپ فائل محفوظ کریں")
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("بیک اپ سے ڈیٹا بحال کریں", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("پہلے سے موجود ڈیٹا صاف کرکے بحال کریں؟", modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = replaceOnRestore,
                                            onCheckedChange = { replaceOnRestore = it }
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_restore_backup_btn")
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("بیک اپ فائل منتخب کرکے بحال کریں")
                                    }
                                }
                            }
                        }
                    }
                }

                AdminTab.FOLDERS -> {
                    var newFolder by remember { mutableStateOf("") }
                    var renameTarget by remember { mutableStateOf<TopicFolderEntity?>(null) }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newFolder,
                                    onValueChange = { newFolder = it },
                                    label = { Text("نیا فولڈر بنائیں") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = {
                                    if (newFolder.isNotBlank()) {
                                        onCreateFolder(newFolder, "")
                                        newFolder = ""
                                    }
                                }) { Text("شامل کریں") }
                            }
                        }

                        items(folders, key = { it.id }) { f ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(f.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Row {
                                        IconButton(onClick = { renameTarget = f }) {
                                            Icon(Icons.Default.Edit, contentDescription = "نام تبدیل کریں")
                                        }
                                        IconButton(onClick = { onDeleteFolder(f.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف کریں", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    renameTarget?.let { folder ->
                        var name by remember(folder.id) { mutableStateOf(folder.name) }
                        AlertDialog(
                            onDismissRequest = { renameTarget = null },
                            title = { Text("فولڈر کا نام تبدیل کریں") },
                            text = {
                                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            },
                            confirmButton = {
                                Button(onClick = {
                                    if (name.isNotBlank()) onRenameFolder(folder, name)
                                    renameTarget = null
                                }) { Text("محفوظ کریں") }
                            },
                            dismissButton = {
                                TextButton(onClick = { renameTarget = null }) { Text("منسوخ") }
                            }
                        )
                    }
                }

                AdminTab.TOPICS -> {
                    var newTopicTitle by remember { mutableStateOf("") }
                    var selectedTopicId by remember(topics) { mutableStateOf(topics.firstOrNull()?.id ?: 0L) }
                    var surahInput by remember { mutableStateOf("2") }
                    var ayahInput by remember { mutableStateOf("255") }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("موضوع میں نیا اضافہ", fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = newTopicTitle,
                                            onValueChange = { newTopicTitle = it },
                                            label = { Text("نئے موضوع کا نام") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(onClick = {
                                            if (newTopicTitle.isNotBlank()) {
                                                onCreateTopic(newTopicTitle, null, "")
                                                newTopicTitle = ""
                                            }
                                        }) { Text("بنائیں") }
                                    }
                                }
                            }
                        }

                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("براہِ راست سورت و آیت نمبر سے موضوع میں شامل کریں", fontWeight = FontWeight.Bold)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(topics.take(40), key = { it.id }) { t ->
                                            FilterChip(
                                                selected = selectedTopicId == t.id,
                                                onClick = { selectedTopicId = t.id },
                                                label = { Text(t.title) }
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = surahInput,
                                            onValueChange = { surahInput = it.filter(Char::isDigit) },
                                            label = { Text("سورت") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = ayahInput,
                                            onValueChange = { ayahInput = it.filter(Char::isDigit) },
                                            label = { Text("آیت") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(onClick = {
                                            val s = surahInput.toIntOrNull() ?: 0
                                            val a = ayahInput.toIntOrNull() ?: 0
                                            if (selectedTopicId > 0 && s in 1..114 && a >= 1) {
                                                scope.launch {
                                                    val msg = onAddAyahToTopicByRef(selectedTopicId, s, a)
                                                    snackbarHostState.showSnackbar(msg)
                                                }
                                            }
                                        }) { Text("شامل کریں") }
                                    }
                                }
                            }
                        }

                        items(topics, key = { it.id }) { t ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.title, fontWeight = FontWeight.Bold)
                                        Text("${t.ayahCount} آیات", style = MaterialTheme.typography.labelMedium)
                                    }
                                    IconButton(onClick = { onDeleteTopic(t.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف کریں", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                AdminTab.TRANSLATION -> {
                    var surahStr by remember { mutableStateOf("1") }
                    var ayahStr by remember { mutableStateOf("1") }
                    var loadedAyah by remember { mutableStateOf<AyahEntity?>(null) }
                    var editableTranslation by remember { mutableStateOf("") }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("آیت کے ترجمے میں ذاتی ترمیم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = surahStr,
                                            onValueChange = { surahStr = it.filter(Char::isDigit) },
                                            label = { Text("سورت (1-114)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = ayahStr,
                                            onValueChange = { ayahStr = it.filter(Char::isDigit) },
                                            label = { Text("آیت") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(onClick = {
                                            val s = surahStr.toIntOrNull() ?: 1
                                            val a = ayahStr.toIntOrNull() ?: 1
                                            scope.launch {
                                                val found = onLookupAyah(s, a)
                                                loadedAyah = found
                                                editableTranslation = found?.urduTranslation ?: ""
                                                if (found == null) {
                                                    snackbarHostState.showSnackbar("یہ سورت ابھی آف لائن محفوظ نہیں، پہلے قرآن مجید میں اس سورت کو کھولیں۔")
                                                }
                                            }
                                        }) { Text("تلاش کریں") }
                                    }

                                    loadedAyah?.let { ay ->
                                        Text(ay.arabicText, fontFamily = QuranArabicFontFamily, fontSize = 22.sp)
                                        OutlinedTextField(
                                            value = editableTranslation,
                                            onValueChange = { editableTranslation = it },
                                            label = { Text("اردو ترجمہ") },
                                            minLines = 4,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Button(
                                            onClick = {
                                                onSaveAyahTranslation(ay.id, editableTranslation)
                                                scope.launch { snackbarHostState.showSnackbar("ترجمہ کامیابی سے محفوظ ہو گیا") }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("ترجمہ محفوظ کریں") }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminTab.BOOKS -> {
                    var newTafseerTitle by remember { mutableStateOf("") }
                    var newHadithTitle by remember { mutableStateOf("") }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text("تفاسیر کی کتابیں (${tafseerBooks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newTafseerTitle,
                                    onValueChange = { newTafseerTitle = it },
                                    label = { Text("نئی تفسیر کی کتاب") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = {
                                    if (newTafseerTitle.isNotBlank()) {
                                        onAddTafseerBook(newTafseerTitle, "", "")
                                        newTafseerTitle = ""
                                    }
                                }) { Text("شامل کریں") }
                            }
                        }
                        items(tafseerBooks, key = { "tb_${it.id}" }) { b ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(b.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteTafseerBook(b) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(Modifier.height(8.dp))
                            Text("حدیث کی کتابیں (${hadithBooks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newHadithTitle,
                                    onValueChange = { newHadithTitle = it },
                                    label = { Text("نئی حدیث کی کتاب") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = {
                                    if (newHadithTitle.isNotBlank()) {
                                        onAddHadithBook(newHadithTitle, "", "")
                                        newHadithTitle = ""
                                    }
                                }) { Text("شامل کریں") }
                            }
                        }
                        items(hadithBooks, key = { "hb_${it.id}" }) { b ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(b.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteHadithBook(b.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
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
