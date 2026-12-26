package com.snupkindeker.ezplorer.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import com.snupkindeker.ezplorer.util.FileOpener
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentFilesScreen(
    onOpenFile: (FileItem) -> Unit = {},
    onSelectionModeChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { FileRepository(context) }
    val scope = rememberCoroutineScope()

    var files by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isGrid by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    var refreshTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit, refreshTrigger) {
        files = repository.getRecentFiles()
        isLoading = false
    }

    LaunchedEffect(selectedIds.isNotEmpty()) {
        onSelectionModeChange(selectedIds.isNotEmpty())
    }

    val selectedItems = remember(selectedIds, files) {
        files.filter { it.id in selectedIds }
    }

    fun clearSelection() { selectedIds = emptySet() }

    fun toggleSelection(item: FileItem) {
        selectedIds = if (item.id in selectedIds) selectedIds - item.id
        else selectedIds + item.id
    }

    fun handleClick(item: FileItem) {
        if (selectedIds.isNotEmpty()) toggleSelection(item) else onOpenFile(item)
    }

    fun handleLongClick(item: FileItem) = toggleSelection(item)

    fun doDelete() {
        val toDelete = selectedItems
        clearSelection()
        scope.launch {
            val result = repository.deleteFiles(toDelete)
            files = repository.getRecentFiles()
            if (result.failed > 0) {
                Toast.makeText(
                    context,
                    "Не удалось удалить: ${result.failed}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    BackHandler(enabled = selectedIds.isNotEmpty()) { clearSelection() }

    val actions = rememberSelectionActionController(
        repository = repository,
        clearSelection = { clearSelection() },
        onRefresh = { refreshTrigger++ }
    )

    val grouped = remember(files) { groupByDate(files) }

    Scaffold(
        topBar = {
            if (selectedIds.isNotEmpty()) {
                SelectionTopBar(
                    count = selectedIds.size,
                    onClose = { clearSelection() }
                )
            } else {
                TopAppBar(
                    title = { Text(stringResource(R.string.tab_recent)) },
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
                    onExtract = {},
                    onAddToArchive = {},
                    showArchiveActions = false,
                    showExtractAction = false
                )
            }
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
                    text = stringResource(R.string.recent_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center)
                )

                isGrid -> LazyVerticalGrid(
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
                                onClick = { handleClick(file) },
                                onLongClick = { handleLongClick(file) },
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }

                else -> LazyColumn(Modifier.fillMaxSize()) {
                    grouped.forEach { (dateLabel, group) ->
                        item(key = "header_$dateLabel") { DateHeader(dateLabel) }
                        items(group, key = { it.id }) { file ->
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

    if (showDeleteDialog) {
        DeleteConfirmDialog(
            count = selectedIds.size,
            onConfirm = { showDeleteDialog = false; doDelete() },
            onDismiss = { showDeleteDialog = false }
        )
    }
    SelectionActionDialogs(actions)
}