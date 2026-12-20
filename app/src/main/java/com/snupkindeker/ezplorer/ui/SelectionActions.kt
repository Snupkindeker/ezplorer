package com.snupkindeker.ezplorer.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.data.FileRepository
import com.snupkindeker.ezplorer.util.FileOpener
import com.snupkindeker.ezplorer.util.copyPathsToClipboard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File

sealed class PendingFileOperation {
    data class Move(val items: List<FileItem>) : PendingFileOperation()
    data class Copy(val items: List<FileItem>) : PendingFileOperation()
}

@Stable
class SelectionActionController(
    private val repository: FileRepository,
    private val context: Context,
    private val scope: CoroutineScope,
    private val onRefresh: () -> Unit,
    private val clearSelection: () -> Unit
) {
    var pendingOperation by mutableStateOf<PendingFileOperation?>(null)
        private set
    var renameTarget by mutableStateOf<FileItem?>(null)
        private set
    var detailsTarget by mutableStateOf<FileItem?>(null)
        private set

    fun move(items: List<FileItem>) {
        pendingOperation = PendingFileOperation.Move(items)
    }

    fun copyTo(items: List<FileItem>) {
        pendingOperation = PendingFileOperation.Copy(items)
    }

    fun copyPath(items: List<FileItem>) {
        copyPathsToClipboard(context, items)
        clearSelection()
    }

    fun rename(items: List<FileItem>) {
        val item = items.singleOrNull()
        if (item == null) {
            Toast.makeText(context, "Выберите один файл", Toast.LENGTH_SHORT).show()
        } else {
            renameTarget = item
        }
    }

    fun openWith(items: List<FileItem>) {
        val item = items.singleOrNull()
        if (item == null) {
            Toast.makeText(context, "Выберите один файл", Toast.LENGTH_SHORT).show()
        } else {
            FileOpener.openFileWithChooser(context, item)
        }
    }

    fun details(items: List<FileItem>) {
        val item = items.singleOrNull()
        if (item == null) {
            Toast.makeText(context, "Выберите один файл", Toast.LENGTH_SHORT).show()
        } else {
            detailsTarget = item
        }
    }

    fun dismissPending() { pendingOperation = null }
    fun dismissRename() { renameTarget = null }
    fun dismissDetails() { detailsTarget = null }

    fun confirmRename(newName: String) {
        val target = renameTarget ?: return
        renameTarget = null
        scope.launch {
            val ok = repository.renameFile(target, newName)
            if (ok) {
                clearSelection()
                onRefresh()
            } else {
                Toast.makeText(context, "Не удалось переименовать", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun confirmPendingFolder(dest: File) {
        val op = pendingOperation ?: return
        pendingOperation = null
        clearSelection()
        scope.launch {
            val result = when (op) {
                is PendingFileOperation.Move -> repository.moveFiles(op.items, dest)
                is PendingFileOperation.Copy -> repository.copyFiles(op.items, dest)
            }
            if (result.failed > 0) {
                Toast.makeText(context, "Не удалось: ${result.failed}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Готово", Toast.LENGTH_SHORT).show()
            }
            onRefresh()
        }
    }
}

@Composable
fun rememberSelectionActionController(
    repository: FileRepository,
    clearSelection: () -> Unit,
    onRefresh: () -> Unit
): SelectionActionController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clearState = rememberUpdatedState(clearSelection)
    val refreshState = rememberUpdatedState(onRefresh)
    return remember(repository) {
        SelectionActionController(
            repository = repository,
            context = context,
            scope = scope,
            onRefresh = { refreshState.value() },
            clearSelection = { clearState.value() }
        )
    }
}

@Composable
fun SelectionActionDialogs(controller: SelectionActionController) {
    controller.pendingOperation?.let { op ->
        val isMove = op is PendingFileOperation.Move
        FolderPickerDialog(
            title = if (isMove) "Переместить в..." else "Копировать в...",
            confirmLabel = if (isMove) "Переместить" else "Копировать",
            onDismiss = controller::dismissPending,
            onFolderSelected = controller::confirmPendingFolder
        )
    }
    controller.renameTarget?.let { target ->
        RenameDialog(
            file = target,
            onDismiss = controller::dismissRename,
            onConfirm = controller::confirmRename
        )
    }
    controller.detailsTarget?.let { file ->
        FileDetailsDialog(file = file, onDismiss = controller::dismissDetails)
    }
}