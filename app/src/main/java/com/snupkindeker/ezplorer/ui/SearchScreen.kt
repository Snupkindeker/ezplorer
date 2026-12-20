package com.snupkindeker.ezplorer.ui

import android.os.Environment
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.data.FileRepository
import kotlinx.coroutines.delay
import java.io.File

sealed class SearchScope {
    object Everywhere : SearchScope()
    data class Directory(val dir: File) : SearchScope()
    data class Category(val category: String) : SearchScope()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    scope: SearchScope = SearchScope.Everywhere,
    onOpenDirectory: (File) -> Unit,
    onOpenFile: (FileItem) -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val repository = remember { FileRepository(context) }
    val focusManager = LocalFocusManager.current

    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }
    var isGrid by rememberSaveable { mutableStateOf(false) }

    val rootPath = remember(scope) {
        when (scope) {
            is SearchScope.Directory -> scope.dir.absolutePath
            else -> Environment.getExternalStorageDirectory().absolutePath
        }
    }

    LaunchedEffect(query, scope) {
        val q = query.trim()
        if (q.isEmpty()) {
            results = emptyList()
            isSearching = false
            hasSearched = false
            return@LaunchedEffect
        }

        isSearching = true
        delay(300)
        hasSearched = true
        val (rootDir, category) = when (scope) {
            SearchScope.Everywhere -> Environment.getExternalStorageDirectory() to null
            is SearchScope.Directory -> scope.dir to null
            is SearchScope.Category -> Environment.getExternalStorageDirectory() to scope.category
        }
        results = repository.searchFiles(q, rootDir = rootDir, category = category)
        isSearching = false
    }

    val title = when (scope) {
        SearchScope.Everywhere -> "Поиск"
        is SearchScope.Directory -> "Поиск: ${scope.dir.name}"
        is SearchScope.Category -> "Поиск: ${scope.category}"
    }

    val hint = when (scope) {
        SearchScope.Everywhere ->
            "Введите имя файла или папки.\nМаска: *.mp3, photo_*.jpg, ??.txt"
        is SearchScope.Directory ->
            "Поиск в папке «${scope.dir.name}».\nМаска: *.mp3, photo_*.jpg"
        is SearchScope.Category ->
            "Поиск в категории «${scope.category}».\nМаска: *.mp3"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Назад"
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { isGrid = !isGrid }) {
                        Icon(
                            imageVector = if (isGrid) Icons.AutoMirrored.Filled.List
                            else Icons.Default.GridView,
                            contentDescription = if (isGrid) "Вид списком" else "Вид сеткой"
                        )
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
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Имя файла или маска, например *.mp3") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Очистить")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { focusManager.clearFocus() }
                )
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    query.isBlank() -> {
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(32.dp)
                        )
                    }

                    isSearching -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Поиск...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    results.isEmpty() && hasSearched -> {
                        Text(
                            text = "Ничего не найдено",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    results.isNotEmpty() -> {
                        SearchResults(
                            results = results,
                            isGrid = isGrid,
                            rootPath = rootPath,
                            onItemClick = { item ->
                                if (item.isDirectory) {
                                    onOpenDirectory(File(item.path))
                                } else {
                                    onOpenFile(item)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResults(
    results: List<FileItem>,
    isGrid: Boolean,
    rootPath: String,
    onItemClick: (FileItem) -> Unit
) {
    val rootPath = remember { Environment.getExternalStorageDirectory().absolutePath }

    if (isGrid) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                DateHeader("Найдено: ${results.size}")
            }
            items(results, key = { it.id }) { file ->
                FileGridItem(
                    file = file,
                    onClick = { onItemClick(file) },
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            item(key = "search_header") {
                DateHeader("Найдено: ${results.size}")
            }
            items(results, key = { it.id }) { file ->
                FileListRow(
                    file = file,
                    onClick = { onItemClick(file) },
                    subtitle = searchSubtitle(file, rootPath)
                )
            }
        }
    }
}

private fun searchSubtitle(file: FileItem, rootPath: String): String {
    val parent = file.path.substringBeforeLast('/', "")
    val relParent = when {
        parent == rootPath -> ""
        parent.startsWith("$rootPath/") -> parent.removePrefix("$rootPath/")
        parent.isEmpty() -> ""
        else -> parent
    }
    return if (relParent.isEmpty()) file.fileTypeLabel
    else "${file.fileTypeLabel} • $relParent"
}