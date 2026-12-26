package com.snupkindeker.ezplorer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.util.formatDateTime
import com.snupkindeker.ezplorer.util.formatFileSize
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.R

@Composable
fun FileDetailsDialog(
    file: FileItem,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.details_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow(stringResource(R.string.details_name), file.name)
                DetailRow(stringResource(R.string.details_path), file.path)
                DetailRow(stringResource(R.string.details_type), file.fileTypeLabel)
                DetailRow(stringResource(R.string.details_size), if (file.isDirectory) stringResource(R.string.details_empty_value) else formatFileSize(context, file.size))
                DetailRow(stringResource(R.string.details_modified), formatDateTime(file.dateModifiedMillis))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.details_close)) }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}