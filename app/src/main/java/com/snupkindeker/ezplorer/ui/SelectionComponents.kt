package com.snupkindeker.ezplorer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionTopBar(count: Int, onClose: () -> Unit) {
    TopAppBar(
        title = { Text("$count выбрано") },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Отменить выбор")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    )
}

@Composable
fun SelectionActionBar(
    onShare: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onCopyPath: () -> Unit,
    onCopyTo: () -> Unit,
    onRename: () -> Unit,
    onOpenWith: () -> Unit,
    onDetails: () -> Unit,
    onExtract: () -> Unit = {},
    onAddToArchive: () -> Unit = {},
    showArchiveActions: Boolean = false,
    showExtractAction: Boolean = false
) {
    var showMore by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SelectionActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.IosShare,
                label = "Отправить",
                onClick = onShare
            )
            SelectionActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                label = "Переместить",
                onClick = onMove
            )
            SelectionActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Delete,
                label = "Удалить",
                onClick = onDelete
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                SelectionActionButton(
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.MoreVert,
                    label = "Ещё",
                    onClick = { showMore = true }
                )
                DropdownMenu(
                    expanded = showMore,
                    onDismissRequest = { showMore = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Копировать в буфер обмена") },
                        onClick = { showMore = false; onCopyPath() }
                    )
                    DropdownMenuItem(
                        text = { Text("Копировать в...") },
                        onClick = { showMore = false; onCopyTo() }
                    )
                    DropdownMenuItem(
                        text = { Text("Переименовать") },
                        onClick = { showMore = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text("Открыть в другом приложении") },
                        onClick = { showMore = false; onOpenWith() }
                    )
                    DropdownMenuItem(
                        text = { Text("Сведения") },
                        onClick = { showMore = false; onDetails() }
                    )

                    if (showExtractAction) {
                        DropdownMenuItem(
                            text = { Text("Извлечь в...") },
                            onClick = { showMore = false; onExtract() }
                        )
                    }
                    if (showArchiveActions) {
                        DropdownMenuItem(
                            text = { Text("Добавить в архив") },
                            onClick = { showMore = false; onAddToArchive() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionActionButton(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun DeleteConfirmDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Удалить?") },
        text = {
            Text(
                if (count == 1) "Удалить выбранный файл?"
                else "Удалить выбранные файлы ($count)?"
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Удалить", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}