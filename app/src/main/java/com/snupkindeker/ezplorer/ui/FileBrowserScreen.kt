package com.snupkindeker.ezplorer.ui

import android.content.Context
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import com.snupkindeker.ezplorer.data.OverviewCategory
import com.snupkindeker.ezplorer.util.ArchiveManager
import com.snupkindeker.ezplorer.util.FileOpener
import kotlinx.coroutines.launch
import java.io.File
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.R

sealed class BrowserState {
    data class Directory(val dir: File) : BrowserState()
    data class Category(val category: OverviewCategory) : BrowserState()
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
    val scope = rememberCoroutineScope()

    var files by remember(state) { mutableStateOf<List<FileItem>>(emptyList()) }
    var isLoading by remember(state) { mutableStateOf(true) }
    var isGrid by rememberSaveable { mutableStateOf(false) }
    var selectedFilter by remember(state) { mutableStateOf(CategoryFilters.ALL_FILTER) }
    var selectedIds by remember(state) { mutableStateOf<Set<String>>(emptySet()) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var refreshTrigger by remember(state) { mutableIntStateOf(0) }

    val title = when (state) {
        is BrowserState.Directory -> titleForDirectory(state.dir)
        is BrowserState.Category -> state.category.title
    }

    LaunchedEffect(state, refreshTrigger) {
        isLoading = true
        files = when (state) {
            is BrowserState.Directory -> repository.listDirectory(context, state.dir)
            is BrowserState.Category -> repository.getCategoryFiles(state.category)
        }
        isLoading = false
    }

    val filteredFiles = remember(files, selectedFilter, state) {
        if (state is BrowserState.Category) {
            CategoryFilters.apply(files, state.category, selectedFilter)
        } else files
    }

    val selectedItems = remember(selectedIds, filteredFiles) {
        filteredFiles.filter { it.id in selectedIds }
    }

    fun clearSelection() { selectedIds = emptySet() }

    fun toggleSelection(item: FileItem) {
        selectedIds = if (item.id in selectedIds) selectedIds - item.id
        else selectedIds + item.id
    }

    fun handleClick(item: FileItem) {
        if (selectedIds.isNotEmpty()) {
            toggleSelection(item)
        } else if (item.isDirectory) {
            onOpenDirectory(File(item.path))
        } else {
            onOpenFile(item)
        }
    }

    fun handleLongClick(item: FileItem) = toggleSelection(item)

    fun doDelete() {
        val toDelete = selectedItems
        clearSelection()
        scope.launch {
            val result = repository.deleteFiles(toDelete)
            refreshTrigger++
            if (result.failed > 0) {
                Toast.makeText(context, "Не удалось удалить: ${result.failed}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler(enabled = selectedIds.isNotEmpty()) { clearSelection() }

    val actions = rememberSelectionActionController(
        repository = repository,
        clearSelection = { clearSelection() },
        onRefresh = { refreshTrigger++ }
    )

    val archiveItems = remember(selectedItems) {
        selectedItems.filter { ArchiveManager.isArchive(it) }
    }

    Scaffold(
        topBar = {
            if (selectedIds.isNotEmpty()) {
                SelectionTopBar(count = selectedIds.size, onClose = { clearSelection() })
            } else {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
                        IconButton(onClick = { onSearchClick(state) }) {
                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.search))
                        }
                        IconButton(onClick = { isGrid = !isGrid }) {
                            Icon(
                                imageVector = if (isGrid) Icons.AutoMirrored.Filled.List
                                else Icons.Default.GridView,
                                contentDescription = if (isGrid) stringResource(R.string.view_list) else stringResource(R.string.view_grid)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        bottomBar = {
            if (selectedIds.isNotEmpty()) {
                SelectionActionBar(
                    onShare = { FileOpener.shareFiles(context, selectedItems) },
                    onMove = { actions.move(selectedItems) },
                    onDelete = { showDeleteDialog = true },
                    onCopyPath = { actions.copyPath(selectedItems) },
                    onCopyTo = { actions.copyTo(selectedItems) },
                    onRename = { actions.rename(selectedItems) },
                    onOpenWith = { actions.openWith(selectedItems) },
                    onDetails = { actions.details(selectedItems) },
                    onExtract = { actions.extractArchives(selectedItems) },
                    onAddToArchive = { actions.addToArchive(selectedItems) },
                    showArchiveActions = selectedItems.isNotEmpty(),
                    showExtractAction = archiveItems.isNotEmpty()
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state is BrowserState.Category && selectedIds.isEmpty()) {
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
                            state is BrowserState.Directory -> stringResource(R.string.folder_empty)
                            selectedFilter != CategoryFilters.ALL_FILTER -> stringResource(R.string.no_files_of_type)
                            else -> stringResource(R.string.files_not_found)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    state is BrowserState.Directory -> {
                        DirectoryContent(
                            files = filteredFiles,
                            isGrid = isGrid,
                            selectedIds = selectedIds,
                            onClick = { item -> handleClick(item) },
                            onLongClick = { item -> handleLongClick(item) }
                        )
                    }

                    state is BrowserState.Category -> {
                        CategoryContent(
                            files = filteredFiles,
                            isGrid = isGrid,
                            selectedIds = selectedIds,
                            onClick = { item -> handleClick(item) },
                            onLongClick = { item -> handleLongClick(item) }
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        DeleteConfirmDialog(
            count = selectedIds.size,
            onConfirm = { showDeleteDialog = false; doDelete() },
            onDismiss = { showDeleteDialog = false }
        )
    }
    SelectionActionDialogs(actions)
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
                    text = categoryFilterLabel(filter),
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
    selectedIds: Set<String>,
    onClick: (FileItem) -> Unit,
    onLongClick: (FileItem) -> Unit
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
                item(span = { GridItemSpan(maxLineSpan) }) { DateHeader(stringResource(R.string.section_folders)) }
                items(dirs, key = { it.id }) { item ->
                    FileGridItem(
                        file = item,
                        selected = item.id in selectedIds,
                        onClick = { onClick(item) },
                        onLongClick = { onLongClick(item) },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
            if (normalFiles.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { DateHeader(stringResource(R.string.section_files)) }
                items(normalFiles, key = { it.id }) { item ->
                    FileGridItem(
                        file = item,
                        selected = item.id in selectedIds,
                        onClick = { onClick(item) },
                        onLongClick = { onLongClick(item) },
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            if (dirs.isNotEmpty()) {
                item(key = "header_dirs") { DateHeader(stringResource(R.string.section_folders)) }
                items(dirs, key = { it.id }) { item ->
                    FileListRow(
                        file = item,
                        selected = item.id in selectedIds,
                        onClick = { onClick(item) },
                        onLongClick = { onLongClick(item) }
                    )
                }
            }
            if (normalFiles.isNotEmpty()) {
                item(key = "header_files") { DateHeader(stringResource(R.string.section_files)) }
                items(normalFiles, key = { it.id }) { item ->
                    FileListRow(
                        file = item,
                        selected = item.id in selectedIds,
                        onClick = { onClick(item) },
                        onLongClick = { onLongClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryContent(
    files: List<FileItem>,
    isGrid: Boolean,
    selectedIds: Set<String>,
    onClick: (FileItem) -> Unit,
    onLongClick: (FileItem) -> Unit
) {
    val grouped = groupByDate(files)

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
                        selected = file.id in selectedIds,
                        onClick = { onClick(file) },
                        onLongClick = { onLongClick(file) },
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
                    FileListRow(
                        file = file,
                        selected = file.id in selectedIds,
                        onClick = { onClick(file) },
                        onLongClick = { onLongClick(file) }
                    )
                }
            }
        }
    }
}

@Composable
private fun titleForDirectory(dir: File): String {
    val root = Environment.getExternalStorageDirectory()
    return when (dir.absolutePath) {
        root.absolutePath -> stringResource(R.string.overview_storage)
        File(root, Environment.DIRECTORY_DOWNLOADS).absolutePath -> stringResource(R.string.overview_downloads)
        else -> dir.name.ifEmpty { stringResource(R.string.overview_storage) }
    }
}