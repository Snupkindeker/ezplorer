package com.snupkindeker.ezplorer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.snupkindeker.ezplorer.util.CreateArchiveFormat

@Composable
fun CreateArchiveDialog(
    defaultName: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, format: CreateArchiveFormat, password: String?) -> Unit
) {
    var name by remember { mutableStateOf(defaultName) }
    var format by remember { mutableStateOf(CreateArchiveFormat.ZIP) }
    var usePassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    val passwordSupported = format == CreateArchiveFormat.ZIP ||
            format == CreateArchiveFormat.SEVEN_ZIP

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить в архив") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Имя архива") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Формат: ${format.label}")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        CreateArchiveFormat.entries.forEach { f ->
                            DropdownMenuItem(
                                text = { Text(f.label) },
                                onClick = {
                                    format = f
                                    if (f != CreateArchiveFormat.ZIP &&
                                        f != CreateArchiveFormat.SEVEN_ZIP
                                    ) usePassword = false
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = usePassword,
                        onCheckedChange = { usePassword = it },
                        enabled = passwordSupported
                    )
                    Text(
                        text = if (passwordSupported) "Задать пароль"
                        else "Пароль поддерживается только для ZIP и 7z"
                    )
                }
                if (usePassword && passwordSupported) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Пароль") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalName = name.trim()
                    if (finalName.isNotEmpty()) {
                        onConfirm(
                            finalName,
                            format,
                            if (usePassword && passwordSupported) password else null
                        )
                    }
                },
                enabled = name.trim().isNotEmpty() &&
                        (!usePassword || !passwordSupported || password.isNotEmpty())
            ) { Text("Создать") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}