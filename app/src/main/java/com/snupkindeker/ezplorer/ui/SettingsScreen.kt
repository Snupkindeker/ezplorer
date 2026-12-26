package com.snupkindeker.ezplorer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snupkindeker.ezplorer.data.*
import java.util.Locale
import androidx.compose.ui.res.stringResource
import com.snupkindeker.ezplorer.R
import androidx.annotation.StringRes

private data class CategoryIconChoice(val key: String, @StringRes val labelRes: Int)

@Composable
private fun categoryIconChoices(): List<CategoryIconChoice> = listOf(
    CategoryIconChoice("folder", R.string.settings_icon_folder),
    CategoryIconChoice("document", R.string.settings_icon_document),
    CategoryIconChoice("image", R.string.settings_icon_image),
    CategoryIconChoice("video", R.string.settings_icon_video),
    CategoryIconChoice("audio", R.string.settings_icon_audio),
    CategoryIconChoice("archive", R.string.settings_icon_archive),
    CategoryIconChoice("apk", R.string.settings_icon_apk),
    CategoryIconChoice("code", R.string.settings_icon_code),
    CategoryIconChoice("book", R.string.settings_icon_book),
    CategoryIconChoice("star", R.string.settings_icon_star)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    repository: SettingsRepository,
    onBack: () -> Unit
) {
    val settings by repository.settings.collectAsState()

    var showCustomColorDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // ---------- ТЕМА ----------
            SectionTitle(stringResource(R.string.settings_theme_section))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { repository.setThemeMode(mode) },
                        label = { Text(stringResource(mode.labelRes)) }
                    )
                }
            }

            // ---------- АКЦЕНТ ----------
            SectionTitle(stringResource(R.string.settings_accent_section))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DEFAULT_ACCENTS.forEach { preset ->
                    val selected = settings.accentColor == preset.argb
                    val color = Color(preset.argb)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                            .clickable { repository.setAccentColor(preset.argb) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (color.luminance() > 0.5f) Color.Black else Color.White
                            )
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { showCustomColorDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.settings_custom_color))
            }

            // ---------- КАТЕГОРИИ ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle(stringResource(R.string.settings_categories_section), Modifier.weight(1f))
                TextButton(onClick = { repository.resetCategories() }) {
                    Text(stringResource(R.string.reset))
                }
            }

            if (settings.categories.isEmpty()) {
                Text(
                    stringResource(R.string.settings_no_categories),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                settings.categories.forEach { category ->
                    CategoryRow(
                        category = category,
                        onDelete = {
                            repository.saveCategories(
                                settings.categories.filterNot { it.id == category.id }
                            )
                        }
                    )
                }
            }

            Button(
                onClick = { showAddCategoryDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.settings_add_category))
            }
        }
    }

    if (showCustomColorDialog) {
        CustomColorDialog(
            initialColor = settings.accentColor,
            onDismiss = { showCustomColorDialog = false },
            onConfirm = { argb ->
                repository.setAccentColor(argb)
                showCustomColorDialog = false
            }
        )
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { title, iconKey, extensions ->
                val newCat = OverviewCategory(
                    id = "custom_${System.currentTimeMillis()}",
                    title = title,
                    iconKey = iconKey,
                    extensions = extensions,
                    isBuiltin = false
                )
                repository.saveCategories(settings.categories + newCat)
                showAddCategoryDialog = false
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}

@Composable
private fun CategoryRow(
    category: OverviewCategory,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = FileIconMapper.iconForCategory(category.iconKey),
                contentDescription = null,
                tint = FileIconMapper.colorForCategory(category.iconKey),
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = category.extensions.joinToString(", ") { it.uppercase() },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.settings_delete_category),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun CustomColorDialog(
    initialColor: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initial = Color(initialColor)
    var red by remember { mutableFloatStateOf(initial.red * 255f) }
    var green by remember { mutableFloatStateOf(initial.green * 255f) }
    var blue by remember { mutableFloatStateOf(initial.blue * 255f) }

    val preview = Color(red.toInt(), green.toInt(), blue.toInt())
    val hex = String.format(
        Locale.US, "#%02X%02X%02X",
        red.toInt().coerceIn(0, 255),
        green.toInt().coerceIn(0, 255),
        blue.toInt().coerceIn(0, 255)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_custom_color_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(preview)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                )
                Text(hex, style = MaterialTheme.typography.labelLarge)
                ColorSlider("R", red) { red = it }
                ColorSlider("G", green) { green = it }
                ColorSlider("B", blue) { blue = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val argb = preview.toArgb().toLong() and 0xFFFFFFFFL
                onConfirm(argb)
            }) { Text(stringResource(R.string.apply)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun ColorSlider(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.width(20.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f)
        )
        Text(
            value.toInt().toString().padStart(3, ' '),
            modifier = Modifier.width(36.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

private fun parseExtensions(input: String): List<String> =
    input.split(',', ';', ' ', '\n')
        .map { it.trim().lowercase().removePrefix("*.").removePrefix(".") }
        .filter { it.isNotEmpty() }
        .distinct()

@Composable
private fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, iconKey: String, extensions: List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var extensionsText by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("folder") }

    val parsed = remember(extensionsText) { parseExtensions(extensionsText) }
    val canConfirm = title.trim().isNotEmpty() && parsed.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_new_category_title)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.settings_category_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = extensionsText,
                    onValueChange = { extensionsText = it },
                    label = { Text(stringResource(R.string.settings_category_extensions)) },
                    placeholder = { Text(stringResource(R.string.settings_category_extensions_placeholder)) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (parsed.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            id = R.string.settings_category_extensions_preview,
                            parsed.joinToString(separator = ", ") { it.uppercase() }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("Иконка", style = MaterialTheme.typography.titleSmall)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categoryIconChoices().chunked(2).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { choice ->
                                FilterChip(
                                    selected = selectedIcon == choice.key,
                                    onClick = { selectedIcon = choice.key },
                                    label = { Text(stringResource(choice.labelRes)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = FileIconMapper.iconForCategory(choice.key),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = FileIconMapper.colorForCategory(choice.key)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title.trim(), selectedIcon, parsed) },
                enabled = canConfirm
            ) { Text(stringResource(R.string.add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}