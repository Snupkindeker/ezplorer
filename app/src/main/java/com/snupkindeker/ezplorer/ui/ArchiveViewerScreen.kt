package com.snupkindeker.ezplorer.ui

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snupkindeker.ezplorer.R
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.util.ArchiveEntry
import com.snupkindeker.ezplorer.util.ArchiveManager
import com.snupkindeker.ezplorer.util.ArchiveOpenResult
import com.snupkindeker.ezplorer.util.ArchivePasswordRequiredException
import com.snupkindeker.ezplorer.util.formatFileSize
import kotlinx.coroutines.launch
import java.io.File

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveViewerScreen(
    archiveFile: FileItem,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val key = archiveFile.path
    val archive = remember(key) { File(archiveFile.path) }

    var entries by remember(key) { mutableStateOf<List<ArchiveEntry>>(emptyList()) }
    var isLoading by remember(key) { mutableStateOf(true) }
    var isExtracting by remember(key) { mutableStateOf(false) }
    var progress by remember(key) { mutableStateOf(-1f) }
    var error by remember(key) { mutableStateOf<String?>(null) }
    var password by remember(key) { mutableStateOf<String?>(null) }
    var wrongPassword by remember(key) { mutableStateOf(false) }
    var showPasswordDialog by remember(key) { mutableStateOf(false) }
    var showFolderPicker by remember(key) { mutableStateOf(false) }
    // куда извлечь после того, как пользователь введёт пароль
    var pendingDest by remember(key) { mutableStateOf<File?>(null) }

    @SuppressLint("LocalContextGetResourceValueCall")
    fun extract(dest: File, pwd: String?) {
        scope.launch {
            isExtracting = true
            progress = -1f
            val result = ArchiveManager.extractArchive(context, archive, dest, pwd) { p -> progress = p }
            isExtracting = false
            progress = -1f
            result.onSuccess {
                password = pwd
                pendingDest = null
                wrongPassword = false
                snackbarHostState.showSnackbar(
                    context.getString(R.string.archive_extract_success, dest.name)
                )
            }.onFailure { e ->
                if (e is ArchivePasswordRequiredException) {
                    wrongPassword = e.wrong          // ← раньше тут всегда было false
                    pendingDest = dest
                    showPasswordDialog = true
                } else {
                    pendingDest = null
                    snackbarHostState.showSnackbar(
                        e.message ?: context.getString(R.string.archive_error_extract)
                    )
                }
            }
        }
    }

    fun load(pwd: String?) {
        scope.launch {
            isLoading = true
            error = null                            // ← раньше ошибка «залипала» навсегда
            when (val res = ArchiveManager.openArchive(context, archive, pwd)) {
                is ArchiveOpenResult.Success -> {
                    entries = res.entries
                    password = pwd
                    wrongPassword = false
                    isLoading = false
                    pendingDest?.let { extract(it, pwd) } // пароль ввели ради извлечения — продолжаем
                }
                is ArchiveOpenResult.PasswordRequired -> {
                    isLoading = false
                    wrongPassword = res.wrong
                    showPasswordDialog = true
                }
                is ArchiveOpenResult.Error -> {
                    isLoading = false
                    error = res.message
                }
            }
        }
    }

    LaunchedEffect(key) { load(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(archiveFile.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (entries.isNotEmpty()) {
                Surface(tonalElevation = 3.dp) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        if (isExtracting) {
                            Text(
                                stringResource(R.string.archive_extracting),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(Modifier.height(8.dp))
                            if (progress >= 0f) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        Button(
                            onClick = { showFolderPicker = true },
                            enabled = !isExtracting,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.archive_viewer_extract)) }
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Text(
                    error!!,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    color = MaterialTheme.colorScheme.error
                )
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    // составной ключ: в архивах бывают дубликаты имён → иначе краш LazyColumn
                    itemsIndexed(entries, key = { i, e -> "$i:${e.name}" }) { _, entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (entry.encrypted) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = entry.name,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!entry.isDirectory) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    formatFileSize(context, entry.size),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPasswordDialog) {
        ArchivePasswordDialog(
            wrong = wrongPassword,
            onDismiss = {
                showPasswordDialog = false
                pendingDest = null
                if (entries.isEmpty()) error = context.getString(R.string.archive_password_required)
            },
            onConfirm = { pwd ->
                showPasswordDialog = false
                val dest = pendingDest
                if (dest != null) extract(dest, pwd) else load(pwd)
            }
        )
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            title = stringResource(R.string.extract_to_title),
            confirmLabel = stringResource(R.string.extract_confirm),
            onDismiss = { showFolderPicker = false },
            onFolderSelected = { dest ->
                showFolderPicker = false
                extract(dest, password)
            }
        )
    }
}