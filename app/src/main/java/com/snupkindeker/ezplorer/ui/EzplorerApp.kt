package com.snupkindeker.ezplorer.ui

import android.content.Intent
import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import com.snupkindeker.ezplorer.R
import com.snupkindeker.ezplorer.data.FileItem
import com.snupkindeker.ezplorer.util.ArchiveManager
import com.snupkindeker.ezplorer.util.FileOpener
import com.snupkindeker.ezplorer.data.SettingsRepository
import java.io.File

@Composable
fun EzplorerApp(settingsRepository: SettingsRepository) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var browserState by remember { mutableStateOf<BrowserState?>(null) }
    var searchScope by remember { mutableStateOf<SearchScope?>(null) }
    var tabSelectionActive by remember { mutableStateOf(false) }

    val settings by settingsRepository.settings.collectAsState()
    var showSettings by remember { mutableStateOf(false) }

    val saveableStateHolder = rememberSaveableStateHolder()
    val storageRoot = remember { Environment.getExternalStorageDirectory() }
    val downloadsDir = remember { File(storageRoot, Environment.DIRECTORY_DOWNLOADS) }
    var archiveToView by remember { mutableStateOf<FileItem?>(null) }

    fun closeBrowserLevel() {
        when (val current = browserState) {
            is BrowserState.Category -> browserState = null
            is BrowserState.Directory -> {
                val parent = current.dir.parentFile
                val rootPath = storageRoot.absolutePath
                if (parent != null && parent.absolutePath.startsWith(rootPath)) {
                    browserState = BrowserState.Directory(parent)
                } else {
                    browserState = null
                }
            }
            null -> Unit
        }
    }

    fun openFileSmart(file: FileItem) {
        if (ArchiveManager.isArchive(file)) {
            if (FileOpener.hasDefaultArchiveViewer(context, file)) {
                FileOpener.openFile(context, file)
            } else {
                archiveToView = file
            }
        } else {
            FileOpener.openFile(context, file)
        }
    }

    if (archiveToView != null) {
        ArchiveViewerScreen(
            archiveFile = archiveToView!!,
            onBack = { archiveToView = null }
        )
        return
    }

    BackHandler(enabled = showSettings || searchScope != null || browserState != null) {
        when {
            showSettings -> showSettings = false
            searchScope != null -> searchScope = null
            else -> closeBrowserLevel()
        }
    }

    if (showSettings) {
        SettingsScreen(
            repository = settingsRepository,
            onBack = { showSettings = false }
        )
        return
    }

    if (searchScope != null) {
        SearchScreen(
            scope = searchScope!!,
            onOpenDirectory = { dir ->
                searchScope = null
                browserState = BrowserState.Directory(dir)
            },
            onOpenFile = { file ->
                if (ArchiveManager.isArchive(file)) {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(file.path)), "*/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    if (intent.resolveActivity(context.packageManager) != null) {
                        openFileSmart(file) // откроется системным приложением
                    } else {
                        archiveToView = file // открыть ArchiveViewerScreen
                    }
                } else {
                    openFileSmart(file)
                }
            },
            onBack = { searchScope = null }
        )
        return
    }

    if (browserState != null) {
        FileBrowserScreen(
            state = browserState!!,
            onBack = { closeBrowserLevel() },
            onOpenDirectory = { dir -> browserState = BrowserState.Directory(dir) },
            onOpenFile = { file ->
                if (ArchiveManager.isArchive(file)) {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(file.path)), "*/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    if (intent.resolveActivity(context.packageManager) != null) {
                        openFileSmart(file) // откроется системным приложением
                    } else {
                        archiveToView = file // открыть ArchiveViewerScreen
                    }
                } else {
                    openFileSmart(file)
                }
            },
            onSearchClick = { current ->
                searchScope = when (current) {
                    is BrowserState.Directory -> SearchScope.Directory(current.dir)
                    is BrowserState.Category -> SearchScope.Category(current.category)
                }
            }
        )
        return
    }

    Scaffold(
        bottomBar = {
            if (!tabSelectionActive) {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.History, contentDescription = stringResource(R.string.tab_recent)) },
                        label = { Text(stringResource(R.string.tab_recent)) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.Explore, contentDescription = stringResource(R.string.tab_overview)) },
                        label = { Text(stringResource(R.string.tab_overview)) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.tab_search)) },
                        label = { Text(stringResource(R.string.tab_search)) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            saveableStateHolder.SaveableStateProvider(selectedTab) {
                when (selectedTab) {
                    0 -> RecentFilesScreen(
                        onOpenFile = { file -> openFileSmart(file) },
                        onSelectionModeChange = { tabSelectionActive = it }
                    )
                    1 -> OverviewScreen(
                        categories = settings.categories,
                        onCategoryClick = { category ->
                            browserState = BrowserState.Category(category)
                        },
                        onDownloadsClick = {
                            browserState = BrowserState.Directory(downloadsDir)
                        },
                        onStorageClick = {
                            browserState = BrowserState.Directory(storageRoot)
                        },
                        onSettingsClick = { showSettings = true }
                    )
                    2 -> SearchScreen(
                        scope = SearchScope.Everywhere,
                        onOpenDirectory = { dir -> browserState = BrowserState.Directory(dir) },
                        onOpenFile = { file ->
                            if (ArchiveManager.isArchive(file)) {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(file.path)), "*/*")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                if (intent.resolveActivity(context.packageManager) != null) {
                                    openFileSmart(file) // откроется системным приложением
                                } else {
                                    archiveToView = file // открыть ArchiveViewerScreen
                                }
                            } else {
                                openFileSmart(file)
                            }
                        },
                        onSelectionModeChange = { tabSelectionActive = it }
                    )
                }
            }
        }
    }
}