package com.snupkindeker.ezplorer.ui

import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.data.FileRepository
import com.snupkindeker.ezplorer.data.OverviewCategory
import com.snupkindeker.ezplorer.util.ArchiveManager
import com.snupkindeker.ezplorer.util.FileOpener
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.R

sealed class SearchScope {
    object Everywhere : SearchScope()
    data class Directory(val dir: File) : SearchScope()
    data class Category(val category: OverviewCategory) : SearchScope()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    scope: SearchScope = SearchScope.Everywhere,
    onOpenDirectory: (File) -> Unit,
    onOpenFile: (FileItem) -> Unit = {},
    onBack: (() -> Unit)? = null,
    onSelectionModeChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { FileRepository(context) }
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }
    var isGrid by rememberSaveable { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

//    val rootPath = remember(scope) {
//        when (scope) {
//            is SearchScope.Directory -> scope.dir.absolutePath
//            else -> Environment.getExternalStorageDirectory().absolutePath
//        }
//    }

    LaunchedEffect(query, scope, refreshTrigger) {
        val q = query.trim()
        if (q.isEmpty()) {
            results = emptyList()
            isSearching = false
            hasSearched = false
            return@LaunchedEffect
        }

        isSearching = true
        delay(300.milliseconds)
        hasSearched = true
        val rootDir = when (scope) {
            is SearchScope.Directory -> scope.dir
            else -> Environment.getExternalStorageDirectory()
        }
        val category = when (scope) {
            is SearchScope.Category -> scope.category
            else -> null
        }
        results = repository.searchFiles(q, rootDir = rootDir, category = category)
        isSearching = false
    }

    LaunchedEffect(selectedIds.isNotEmpty()) {
        onSelectionModeChange(selectedIds.isNotEmpty())
    }

    val selectedItems = remember(selectedIds, results) {
        results.filter { it.id in selectedIds }
    }

    fun clearSelection() { selectedIds = emptySet() }

    fun toggleSelection(item: FileItem) {
        selectedIds = if (item.id in selectedIds) selectedIds - item.id
        else selectedIds + item.id
    }

    fun handleClick(item: FileItem) {
        if (selectedIds.isNotEmpty()) toggleSelection(item)
        else if (item.isDirectory) onOpenDirectory(File(item.path))
        else onOpenFile(item)
    }

    fun handleLongClick(item: FileItem) = toggleSelection(item)

    fun doDelete() {
        val toDelete = selectedItems
        clearSelection()
        coroutineScope.launch {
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

    val title = when (scope) {
        SearchScope.Everywhere -> stringResource(R.string.search_title_everywhere)
        is SearchScope.Directory -> stringResource(R.string.search_title_folder, scope.dir.name)
        is SearchScope.Category -> stringResource(R.string.search_title_category, scope.category.displayTitle())
    }

    val hint = when (scope) {
        SearchScope.Everywhere -> stringResource(R.string.search_everywhere_hint)
        is SearchScope.Directory -> stringResource(R.string.search_in_folder_hint)
        is SearchScope.Category -> stringResource(R.string.search_in_category_hint)
    }

    Scaffold(
        topBar = {
            if (selectedIds.isNotEmpty()) {
                SelectionTopBar(count = selectedIds.size, onClose = { clearSelection() })
            } else {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                            }
                        }
                    },
                    actions = {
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
            if (selectedIds.isEmpty()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    query.isBlank() -> Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center).padding(32.dp)
                    )

                    isSearching -> Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.searching),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    results.isEmpty() && hasSearched -> Text(
                        text = stringResource(R.string.nothing_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    results.isNotEmpty() -> {
                        if (isGrid) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    DateHeader(stringResource(R.string.found_count, results.size))
                                }
                                items(results, key = { it.id }) { file ->
                                    FileGridItem(
                                        file = file,
                                        selected = file.id in selectedIds,
                                        onClick = { handleClick(file) },
                                        onLongClick = { handleLongClick(file) },
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        } else {
                            LazyColumn(Modifier.fillMaxSize()) {
                                item(key = "search_header") {
                                    DateHeader(stringResource(R.string.found_count, results.size))
                                }
                                items(results, key = { it.id }) { file ->
                                    FileListRow(
                                        file = file,
                                        selected = file.id in selectedIds,
                                        onClick = { handleClick(file) },
                                        onLongClick = { handleLongClick(file) }
                                    )
                                }
                            }
                        }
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