package com.snupkindeker.ezplorer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.data.FileRepository
import java.io.File

sealed class BrowserState {
    data class Directory(val dir: File) : BrowserState()
    data class Category(val category: String) : BrowserState()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileBrowserScreen(
    state: BrowserState,
    onBack: () -> Unit,
    onOpenDirectory: (File) -> Unit,
    onOpenFile: (FileItem) -> Unit = {},
    onSearchClick: (BrowserState) -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { FileRepository(context) }

    var files by remember(state) { mutableStateOf<List<FileItem>>(emptyList()) }
    var isLoading by remember(state) { mutableStateOf(true) }
    var isGrid by rememberSaveable { mutableStateOf(false) }
    var selectedFilter by remember(state) { mutableStateOf("Все") }

    val title = when (state) {
        is BrowserState.Directory -> titleForDirectory(state.dir)
        is BrowserState.Category -> state.category
    }

    LaunchedEffect(state) {
        isLoading = true
        selectedFilter = "Все"
        files = when (state) {
            is BrowserState.Directory -> repository.listDirectory(state.dir)
            is BrowserState.Category -> repository.getCategoryFiles(state.category)
        }
        isLoading = false
    }

    val filteredFiles = remember(files, selectedFilter, state) {
        if (state is BrowserState.Category) {
            CategoryFilters.apply(files, state.category, selectedFilter)
        } else {
            files
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { onSearchClick(state) }) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Поиск"
                        )
                    }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state is BrowserState.Category) {
                CategoryFilterRow(
                    filters = CategoryFilters.filtersFor(state.category),
                    selectedFilter = selectedFilter,
                    onFilterSelected = { selectedFilter = it }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))

                    filteredFiles.isEmpty() -> Text(
                        text = when {
                            state is BrowserState.Directory -> "Папка пуста"
                            selectedFilter != "Все" -> "Файлов этого типа нет"
                            else -> "Файлы не найдены"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    state is BrowserState.Directory -> {
                        DirectoryContent(
                            files = filteredFiles,
                            isGrid = isGrid,
                            onItemClick = { item ->
                                if (item.isDirectory) {
                                    onOpenDirectory(File(item.path))
                                } else {
                                    onOpenFile(item)
                                }
                            }
                        )
                    }

                    state is BrowserState.Category -> {
                        CategoryContent(
                            files = filteredFiles,
                            isGrid = isGrid,
                            onItemClick = { item -> onOpenFile(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterRow(
    filters: List<String>,
    selectedFilter: String,
    onFilterSelected: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(filters, key = { it }) { filter ->
            val selected = filter == selectedFilter
            Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable { onFilterSelected(filter) }
            ) {
                Text(
                    text = filter,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun DirectoryContent(
    files: List<FileItem>,
    isGrid: Boolean,
    onItemClick: (FileItem) -> Unit
) {
    val dirs = remember(files) { files.filter { it.isDirectory } }
    val normalFiles = remember(files) { files.filter { !it.isDirectory } }

    if (isGrid) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (dirs.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { DateHeader("Папки") }
                items(dirs, key = { it.id }) { item ->
                    FileGridItem(
                        file = item,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
            if (normalFiles.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { DateHeader("Файлы") }
                items(normalFiles, key = { it.id }) { item ->
                    FileGridItem(
                        file = item,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            if (dirs.isNotEmpty()) {
                item(key = "header_dirs") { DateHeader("Папки") }
                items(dirs, key = { it.id }) { item ->
                    FileListRow(file = item, onClick = { onItemClick(item) })
                }
            }
            if (normalFiles.isNotEmpty()) {
                item(key = "header_files") { DateHeader("Файлы") }
                items(normalFiles, key = { it.id }) { item ->
                    FileListRow(file = item, onClick = { onItemClick(item) })
                }
            }
        }
    }
}

@Composable
private fun CategoryContent(
    files: List<FileItem>,
    isGrid: Boolean,
    onItemClick: (FileItem) -> Unit
) {
    val grouped = remember(files) { groupByDate(files) }

    if (isGrid) {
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
                        onClick = { onItemClick(file) },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            grouped.forEach { (dateLabel, group) ->
                item(key = "header_$dateLabel") { DateHeader(dateLabel) }
                items(group, key = { it.id }) { file ->
                    FileListRow(file = file, onClick = { onItemClick(file) })
                }
            }
        }
    }
}

private fun titleForDirectory(dir: File): String {
    val root = android.os.Environment.getExternalStorageDirectory()
    return when (dir.absolutePath) {
        root.absolutePath -> "Хранилище"
        File(root, "Downloads").absolutePath -> "Загрузки"
        else -> dir.name.ifEmpty { "Хранилище" }
    }
}