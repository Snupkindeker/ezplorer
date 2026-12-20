package com.snupkindeker.ezplorer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.util.ArchiveEntry
import com.snupkindeker.ezplorer.util.ArchiveManager
import com.snupkindeker.ezplorer.util.ArchiveOpenResult
import com.snupkindeker.ezplorer.util.formatFileSize
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveViewerScreen(
    archiveFile: FileItem,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<ArchiveEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var password by remember { mutableStateOf<String?>(null) }
    var passwordRequired by remember { mutableStateOf(false) }
    var wrongPassword by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var pendingExtractDest by remember { mutableStateOf<File?>(null) }

    fun load(pwd: String?) {
        scope.launch {
            isLoading = true
            error = null
            when (val result = ArchiveManager.openArchive(File(archiveFile.path), pwd)) {
                is ArchiveOpenResult.Success -> {
                    entries = result.entries
                    passwordRequired = false
                    wrongPassword = false
                }
                is ArchiveOpenResult.PasswordRequired -> {
                    passwordRequired = true
                    wrongPassword = result.wrong
                    showPasswordDialog = true
                }
                is ArchiveOpenResult.Error -> {
                    error = result.message
                }
            }
            isLoading = false
        }
    }

    LaunchedEffect(archiveFile.path) { load(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(archiveFile.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        bottomBar = {
            if (entries.isNotEmpty()) {
                Surface(tonalElevation = 3.dp) {
                    Button(
                        onClick = { showFolderPicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text("Извлечь в...")
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                error != null -> Text(error!!, modifier = Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.error)
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(entries, key = { it.name }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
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
                                Text(formatFileSize(entry.size), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPasswordDialog) {
        var pwd by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text(if (wrongPassword) "Неверный пароль" else "Архив защищён паролем") },
            text = {
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it },
                    singleLine = true,
                    label = { Text("Пароль") },
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showPasswordDialog = false
                    password = pwd
                    load(pwd)
                }) { Text("Открыть") }
            },
            dismissButton = { TextButton(onClick = { showPasswordDialog = false }) { Text("Отмена") } }
        )
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            title = "Извлечь в...",
            confirmLabel = "Извлечь",
            onDismiss = { showFolderPicker = false },
            onFolderSelected = { dest ->
                showFolderPicker = false
                scope.launch {
                    val result = ArchiveManager.extractArchive(
                        File(archiveFile.path),
                        dest,
                        password
                    )
                    if (result.isFailure) {
                        error = result.exceptionOrNull()?.message
                    }
                }
            }
        )
    }
}