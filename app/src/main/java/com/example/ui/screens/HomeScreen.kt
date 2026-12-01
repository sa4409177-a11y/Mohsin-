package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SurahCatalog
import com.example.data.local.UserPreferences
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.viewmodel.HomeStats

private data class HomeSectionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    stats: HomeStats,
    prefs: UserPreferences,
    onNavigateQuran: () -> Unit,
    onNavigateLastRead: (Int, Int) -> Unit,
    onNavigateTopics: () -> Unit,
    onNavigateTafseer: () -> Unit,
    onNavigateHadith: () -> Unit,
    onNavigateBookmarks: () -> Unit,
    onNavigateSearch: () -> Unit,
    onNavigateLibrary: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onQuickCreateTopic: (String) -> Unit
) {
    var showNewTopicDialog by remember { mutableStateOf(false) }
    var quickTopicName by remember { mutableStateOf("") }

    val lastSurah = remember(prefs.lastReadSurah) {
        SurahCatalog.allSurahs.find { it.number == prefs.lastReadSurah } ?: SurahCatalog.allSurahs.first()
    }

    val sections = listOf(
        HomeSectionItem(
            id = "quran",
            title = "قرآن مجید",
            subtitle = "114 سورتیں • ترجمہ مفتی تقی عثمانی",
            icon = Icons.AutoMirrored.Filled.MenuBook,
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = onNavigateQuran
        ),
        HomeSectionItem(
            id = "topics",
            title = "موضوعاتِ قرآن",
            subtitle = "حروفِ ابجد کے مطابق موضوعات و کتابی مطالعہ",
            icon = Icons.Default.CollectionsBookmark,
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = onNavigateTopics
        ),
        HomeSectionItem(
            id = "tafseer",
            title = "تفاسیر",
            subtitle = "${stats.tafseerCount} کتب و PDF لائبریری",
            icon = Icons.Default.LibraryBooks,
            accentColor = MaterialTheme.colorScheme.tertiary,
            onClick = onNavigateTafseer
        ),
        HomeSectionItem(
            id = "hadith",
            title = "حدیث کی کتابیں",
            subtitle = "${stats.hadithCount} مجموعے و احادیث",
            icon = Icons.Default.AutoStories,
            accentColor = Color(0xFF2B6F57),
            onClick = onNavigateHadith
        ),
        HomeSectionItem(
            id = "bookmarks",
            title = "بک مارک",
            subtitle = "${stats.bookmarkCount} محفوظ آیات",
            icon = Icons.Default.Bookmark,
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = onNavigateBookmarks
        ),
        HomeSectionItem(
            id = "search",
            title = "تلاش (Search)",
            subtitle = "عربی، اردو، سورت، موضوع، تفسیر",
            icon = Icons.Default.Search,
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = onNavigateSearch
        ),
        HomeSectionItem(
            id = "library",
            title = "میری لائبریری",
            subtitle = "ذاتی نوٹس، روابط اور آف لائن ڈیٹا",
            icon = Icons.Default.FolderSpecial,
            accentColor = MaterialTheme.colorScheme.tertiary,
            onClick = onNavigateLibrary
        ),
        HomeSectionItem(
            id = "settings",
            title = "سیٹنگز",
            subtitle = "تھیم، فونٹ، بیک اپ و بحالی",
            icon = Icons.Default.Settings,
            accentColor = Color(0xFF4B5E57),
            onClick = onNavigateSettings
        )
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWide = maxWidth >= 600.dp
            val columnCount = if (isWide) 4 else 2

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp)
                    .align(Alignment.TopCenter)
                    .testTag("home_lazy_column"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Islamic Banner Card
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(186.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_home_banner),
                                contentDescription = "اسلامی ہدایت بینر",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xB3062C20),
                                                Color(0xD905241A)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "بِسْمِ اللّٰہِ الرَّحْمٰنِ الرَّحِیْمِ",
                                        fontFamily = QuranArabicFontFamily,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color(0xFFF3D58D)
                                    )
                                    Surface(
                                        onClick = onNavigateAdmin,
                                        shape = RoundedCornerShape(50),
                                        color = Color(0x33FFFFFF),
                                        border = BorderStroke(1.dp, Color(0x80F3D58D)),
                                        modifier = Modifier.testTag("home_admin_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.AdminPanelSettings,
                                                contentDescription = "انتظامی پینل",
                                                tint = Color(0xFFF3D58D),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "انتظامی پینل",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "اسلامی ہدایت",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "قرآن مجید، موضوعات، تفاسیر اور ذاتی تحقیقی کتب خانہ",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFE6EFEA)
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Search Bar + Continue Reading Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onNavigateSearch,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("home_search_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "تلاش",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "آیت، سورت یا موضوع تلاش کریں...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            onClick = { onNavigateLastRead(lastSurah.number, prefs.lastReadAyah) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("home_continue_reading")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.PlayCircleOutline,
                                    contentDescription = "مطالعہ جاری رکھیں",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = lastSurah.nameUrdu,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Prominent Featured Section: موضوعاتِ قرآن
                item {
                    Card(
                        onClick = onNavigateTopics,
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_featured_topics_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0x2BFFFFFF)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.CollectionsBookmark,
                                            contentDescription = null,
                                            tint = Color(0xFFF6D98E),
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "قرآن مجید کے موضوعات",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "حروفِ ابجد کے مطابق موضوعاتی فولڈرز اور کتابی مطالعہ",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFFD6EFE5)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onNavigateTopics,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE6C167),
                                        contentColor = Color(0xFF1D1502)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_open_topics_btn")
                                ) {
                                    Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("کتابی مطالعہ کھولیں", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { showNewTopicDialog = true },
                                    border = BorderStroke(1.dp, Color(0x99F6D98E)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier.testTag("home_quick_new_topic_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("نیا موضوع")
                                }
                            }
                        }
                    }
                }

                // Offline Cache Status Pill (if not yet fully cached)
                if (stats.cachedAyahCount < 6200) {
                    item {
                        Surface(
                            onClick = onNavigateQuran,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "آف لائن محفوظ شدہ آیات: ${stats.cachedAyahCount} / 6236 — مکمل قرآن ڈاؤن لوڈ کرنے کے لیے قرآن مجید کھولیں",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 8 Main Sections Header
                item {
                    Text(
                        text = "مرکزی شعبہ جات",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // 8 Main Sections Grid (2 or 4 columns)
                val rows = sections.chunked(columnCount)
                items(rows.size) { rowIdx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rows[rowIdx].forEach { item ->
                            HomeSectionCard(
                                item = item,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columnCount - rows[rowIdx].size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    if (showNewTopicDialog) {
        AlertDialog(
            onDismissRequest = { showNewTopicDialog = false },
            title = { Text("نیا قرآنی موضوع بنائیں", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = quickTopicName,
                    onValueChange = { quickTopicName = it },
                    label = { Text("موضوع کا نام (مثلاً توحید، صبر)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_new_topic_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (quickTopicName.isNotBlank()) {
                            onQuickCreateTopic(quickTopicName.trim())
                            quickTopicName = ""
                            showNewTopicDialog = false
                        }
                    },
                    modifier = Modifier.testTag("home_new_topic_confirm")
                ) {
                    Text("بنائیں")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewTopicDialog = false }) {
                    Text("منسوخ")
                }
            }
        )
    }
}

@Composable
private fun HomeSectionCard(
    item: HomeSectionItem,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = item.onClick,
        modifier = modifier
            .height(138.dp)
            .testTag("home_section_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(item.accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = item.accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
