package com.snupkindeker.ezplorer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private data class OverviewCategory(
    val title: String,
    val icon: ImageVector,
    val tint: Color
)

private val categories = listOf(
    OverviewCategory("Документы",  Icons.Rounded.Description, Color(0xFF2196F3)),
    OverviewCategory("Изображения", Icons.Rounded.Image,       Color(0xFF4CAF50)),
    OverviewCategory("Видео",       Icons.Rounded.Movie,       Color(0xFFE91E63)),
    OverviewCategory("Музыка",      Icons.Rounded.AudioFile,   Color(0xFFFF9800)),
    OverviewCategory("Архивы",      Icons.Rounded.FolderZip,   Color(0xFFFFC107)),
    OverviewCategory("APK",         Icons.Rounded.Android,     Color(0xFF3DDC84))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewScreen(
    onCategoryClick: (String) -> Unit = {},
    onDownloadsClick: () -> Unit = {},
    onStorageClick: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Обзор") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 3 ряда по 2 кнопки
            items(categories, key = { it.title }) { category ->
                CategoryTile(
                    category = category,
                    onClick = { onCategoryClick(category.title) }
                )
            }

            // Кнопка «Загрузки»
            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(Modifier.height(4.dp))
                WideActionTile(
                    title = "Загрузки",
                    icon = Icons.Rounded.Download,
                    tint = Color(0xFF4CAF50),
                    onClick = onDownloadsClick
                )
            }

            // Кнопка «Хранилище»
            item(span = { GridItemSpan(maxLineSpan) }) {
                WideActionTile(
                    title = "Хранилище",
                    icon = Icons.Rounded.Storage,
                    tint = Color(0xFF7E57C2),
                    onClick = onStorageClick
                )
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: OverviewCategory,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = category.title,
                tint = category.tint,
                modifier = Modifier.size(38.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = category.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WideActionTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}