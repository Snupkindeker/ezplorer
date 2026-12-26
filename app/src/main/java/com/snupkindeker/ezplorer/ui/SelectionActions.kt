package com.snupkindeker.ezplorer.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.data.FileRepository
import com.snupkindeker.ezplorer.util.ArchiveManager
import com.snupkindeker.ezplorer.util.CreateArchiveFormat
import com.snupkindeker.ezplorer.util.FileOpener
import com.snupkindeker.ezplorer.util.copyPathsToClipboard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.R

sealed class PendingFileOperation {
    data class Move(val items: List<FileItem>) : PendingFileOperation()
    data class Copy(val items: List<FileItem>) : PendingFileOperation()
}

data class CreateArchiveRequest(
    val items: List<FileItem>,
    val parentDir: File
)

data class ExtractRequest(
    val archives: List<FileItem>,
    val destination: File? = null,
    val password: String? = null,
    val wrongPassword: Boolean = false
)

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
    var createArchiveRequest by mutableStateOf<CreateArchiveRequest?>(null)
        private set
    var extractRequest by mutableStateOf<ExtractRequest?>(null)
        private set

    fun move(items: List<FileItem>) { pendingOperation = PendingFileOperation.Move(items) }
    fun copyTo(items: List<FileItem>) { pendingOperation = PendingFileOperation.Copy(items) }

    fun copyPath(items: List<FileItem>) {
        copyPathsToClipboard(context, items)
        clearSelection()
    }

    fun rename(items: List<FileItem>) {
        val item = items.singleOrNull()
        if (item == null) Toast.makeText(context, context.getString(R.string.toast_choose_one_file), Toast.LENGTH_SHORT).show()
        else renameTarget = item
    }

    fun openWith(items: List<FileItem>) {
        val item = items.singleOrNull()
        if (item == null) {
            Toast.makeText(context, context.getString(R.string.toast_choose_one_file), Toast.LENGTH_SHORT).show()
            return
        }
        FileOpener.openFileWithChooser(context, item)
    }

    fun details(items: List<FileItem>) {
        val item = items.singleOrNull()
        if (item == null) Toast.makeText(context, context.getString(R.string.toast_choose_one_file), Toast.LENGTH_SHORT).show()
        else detailsTarget = item
    }

    fun addToArchive(items: List<FileItem>) {
        val parent = File(items.first().path).parentFile ?: return
        createArchiveRequest = CreateArchiveRequest(items, parent)
    }

    fun extractArchives(items: List<FileItem>) {
        val archives = items.filter { ArchiveManager.isArchive(it) }
        if (archives.isEmpty()) {
            Toast.makeText(context, context.getString(R.string.toast_no_archives_selected), Toast.LENGTH_SHORT).show()
            return
        }
        extractRequest = ExtractRequest(archives = archives)
    }

    fun dismissPending() { pendingOperation = null }
    fun dismissRename() { renameTarget = null }
    fun dismissDetails() { detailsTarget = null }
    fun dismissCreateArchive() { createArchiveRequest = null }
    fun dismissExtract() { extractRequest = null }

    fun confirmRename(newName: String) {
        val target = renameTarget ?: return
        renameTarget = null
        scope.launch {
            val ok = repository.renameFile(target, newName)
            if (ok) {
                clearSelection()
                onRefresh()
            } else {
                Toast.makeText(context, context.getString(R.string.toast_rename_failed), Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, context.getString(R.string.toast_failed_count, result.failed), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, context.getString(R.string.toast_done), Toast.LENGTH_SHORT).show()
            }
            onRefresh()
        }
    }

    fun confirmCreateArchive(name: String, format: CreateArchiveFormat, password: String?) {
        val req = createArchiveRequest ?: return
        createArchiveRequest = null
        clearSelection()
        scope.launch {
            val cleanName = if (name.endsWith(".${format.extension}", ignoreCase = true)) name
            else "$name.${format.extension}"
            val dest = File(req.parentDir, cleanName)
            val sources = req.items.map { File(it.path) }
            val result = ArchiveManager.createArchive(context, sources, dest, format, password)
            if (result.isFailure) {
                Toast.makeText(
                    context,
                    result.exceptionOrNull()?.message ?: context.getString(R.string.archive_error_create),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                Toast.makeText(context, context.getString(R.string.toast_archive_created), Toast.LENGTH_SHORT).show()
            }
            onRefresh()
        }
    }

    fun confirmExtractFolder(dest: File) {
        val req = extractRequest ?: return
        extractRequest = req.copy(destination = dest)
    }

    fun confirmExtractWithPassword(pwd: String) {
        val req = extractRequest ?: return
        extractRequest = req.copy(password = pwd, wrongPassword = false)
        runExtraction()
    }

    fun runExtraction() {
        val req = extractRequest ?: return
        val dest = req.destination ?: return
        extractRequest = null
        clearSelection()
        scope.launch {
            var failed = 0
            var passwordError = false
            var lastError: String? = null

            req.archives.forEach { item ->
                val baseDest = if (req.archives.size == 1) dest
                else File(dest, item.name.substringBeforeLast('.')).apply { mkdirs() }

                val result = ArchiveManager.extractArchive(
                    context,
                    File(item.path),
                    baseDest,
                    req.password
                )
                if (result.isFailure) {
                    val msg = result.exceptionOrNull()?.message.orEmpty()
                    if (msg.contains("пароль", true) ||
                        msg.contains("password", true) ||
                        msg.contains("encrypted", true) ||
                        msg.contains("шифр", true)
                    ) {
                        passwordError = true
                    } else {
                        failed++
                        lastError = msg
                    }
                }
            }

            if (passwordError) {
                extractRequest = req.copy(destination = dest, wrongPassword = req.password != null)
            } else {
                if (failed > 0) {
                    Toast.makeText(
                        context,
                        lastError ?: context.getString(R.string.toast_extract_failed_count, failed),
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.toast_extracted), Toast.LENGTH_SHORT).show()
                }
                onRefresh()
            }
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
            title = if (isMove) stringResource(R.string.action_move) else stringResource(R.string.action_copy_to),
            confirmLabel = if (isMove) stringResource(R.string.move_confirm) else stringResource(R.string.copy_confirm),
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

    controller.createArchiveRequest?.let { req ->
        val defaultName = if (req.items.size == 1)
            req.items.first().name.substringBeforeLast('.', req.items.first().name)
        else "archive"

        CreateArchiveDialog(
            defaultName = defaultName,
            onDismiss = controller::dismissCreateArchive,
            onConfirm = controller::confirmCreateArchive
        )
    }

    controller.extractRequest?.let { req ->
        if (req.destination == null) {
            FolderPickerDialog(
                title = stringResource(R.string.action_extract),
                confirmLabel = stringResource(R.string.extract_confirm),
                onDismiss = controller::dismissExtract,
                onFolderSelected = controller::confirmExtractFolder
            )
        } else if (req.password == null || req.wrongPassword) {
            ArchivePasswordDialog(
                wrong = req.wrongPassword,
                onDismiss = controller::dismissExtract,
                onConfirm = controller::confirmExtractWithPassword
            )
        } else {
            LaunchedEffect(req.destination, req.password) {
                controller.runExtraction()
            }
        }
    }
}