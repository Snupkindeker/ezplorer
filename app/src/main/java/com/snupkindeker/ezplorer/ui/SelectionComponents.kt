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
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionTopBar(count: Int, onClose: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.selected_count, count)) },
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear_selection))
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
                label = stringResource(R.string.action_share),
                onClick = onShare
            )
            SelectionActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                label = stringResource(R.string.action_move),
                onClick = onMove
            )
            SelectionActionButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Delete,
                label = stringResource(R.string.action_delete),
                onClick = onDelete
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                SelectionActionButton(
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.MoreVert,
                    label = stringResource(R.string.action_more),
                    onClick = { showMore = true }
                )
                DropdownMenu(
                    expanded = showMore,
                    onDismissRequest = { showMore = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_copy_path)) },
                        onClick = { showMore = false; onCopyPath() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_copy_to)) },
                        onClick = { showMore = false; onCopyTo() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_rename)) },
                        onClick = { showMore = false; onRename() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_open_with)) },
                        onClick = { showMore = false; onOpenWith() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_details)) },
                        onClick = { showMore = false; onDetails() }
                    )

                    if (showExtractAction) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_extract)) },
                            onClick = { showMore = false; onExtract() }
                        )
                    }
                    if (showArchiveActions) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_add_to_archive)) },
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
        title = { Text(stringResource(R.string.delete_dialog_title)) },
        text = {
            Text(
                if (count == 1) stringResource(R.string.delete_dialog_single)
                else stringResource(R.string.delete_dialog_multi, count)
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}