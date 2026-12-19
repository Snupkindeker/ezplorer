package com.snupkindeker.ezplorer.ui

import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import java.io.File

@Composable
fun EzplorerApp() {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var browserState by remember { mutableStateOf<BrowserState?>(null) }

    val storageRoot = remember { Environment.getExternalStorageDirectory() }
    val downloadsDir = remember { File(storageRoot, Environment.DIRECTORY_DOWNLOADS) }

    fun handleBack() {
        when (val current = browserState) {
            is BrowserState.Category -> {
                browserState = null
            }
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

    BackHandler(enabled = browserState != null) {
        handleBack()
    }

    if (browserState != null) {
        FileBrowserScreen(
            state = browserState!!,
            onBack = { handleBack() },
            onOpenDirectory = { dir -> browserState = BrowserState.Directory(dir) }
        )
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.History, contentDescription = "Недавние") },
                    label = { Text("Недавние") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Explore, contentDescription = "Обзор") },
                    label = { Text("Обзор") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> RecentFilesScreen()
                1 -> OverviewScreen(
                    onCategoryClick = { category ->
                        browserState = BrowserState.Category(category)
                    },
                    onDownloadsClick = {
                        browserState = BrowserState.Directory(downloadsDir)
                    },
                    onStorageClick = {
                        browserState = BrowserState.Directory(storageRoot)
                    }
                )
            }
        }
    }
}