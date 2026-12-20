package com.snupkindeker.ezplorer.ui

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
import androidx.compose.ui.unit.dp
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.data.FileRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentFilesScreen(
    onOpenFile: (FileItem) -> Unit = {}
) {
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

                isGrid -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        grouped.forEach { (dateLabel, group) ->
                            item(key = "header_$dateLabel", span = { GridItemSpan(maxLineSpan) }) {
                                DateHeader(dateLabel)
                            }
                            items(group, key = { it.id }) { file ->
                                FileGridItem(
                                    file = file,
                                    onClick = { onOpenFile(file) },
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(Modifier.fillMaxSize()) {
                        grouped.forEach { (dateLabel, group) ->
                            item(key = "header_$dateLabel") { DateHeader(dateLabel) }
                            items(group, key = { it.id }) { file ->
                                FileListRow(file = file, onClick = { onOpenFile(file) })
                            }
                        }
                    }
                }
            }
        }
    }
}