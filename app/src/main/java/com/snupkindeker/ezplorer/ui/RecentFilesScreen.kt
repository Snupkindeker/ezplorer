package com.snupkindeker.ezplorer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.data.FileRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentFilesScreen() {
    val context = LocalContext.current
    val repository = remember { FileRepository(context) }

    var files by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isGrid by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        files = repository.getRecentFiles()
        isLoading = false
    }

    val grouped = remember(files) { groupByDate(files) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Недавние") },
                actions = {
                    IconButton(onClick = { isGrid = !isGrid }) {
                        Icon(
                            imageVector = if (isGrid) Icons.AutoMirrored.Filled.List
                            else Icons.Default.GridView,
                            contentDescription = if (isGrid) "Вид списком" else "Вид сеткой"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))

                files.isEmpty() -> Text(
                    text = "Недавних файлов нет",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center)
                )

                isGrid -> RecentGrid(grouped)

                else -> RecentList(grouped)
            }
        }
    }
}

@Composable
private fun RecentList(grouped: Map<String, List<FileItem>>) {
    LazyColumn(Modifier.fillMaxSize()) {
        grouped.forEach { (dateLabel, group) ->
            item(key = "header_$dateLabel") {
                DateHeader(dateLabel)
            }
            items(group, key = { it.id }) { file ->
                FileListRow(file)
            }
        }
    }
}

@Composable
private fun RecentGrid(grouped: Map<String, List<FileItem>>) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        grouped.forEach { (dateLabel, group) ->
            item(
                key = "header_$dateLabel",
                span = { GridItemSpan(maxLineSpan) }
            ) {
                DateHeader(dateLabel)
            }
            items(group, key = { it.id }) { file ->
                FileGridItem(
                    file = file,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun DateHeader(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

@Composable
private fun FileListRow(file: FileItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { /* TODO: открытие файла в следующих пунктах */ }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilePreview(
            file = file,
            size = 48.dp,
            iconSize = 28.dp
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = file.fileTypeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FileGridItem(file: FileItem, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clickable { /* TODO: открытие файла */ }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FilePreview(
            file = file,
            size = 104.dp,
            iconSize = 44.dp,
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 12.dp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = file.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = file.fileTypeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}