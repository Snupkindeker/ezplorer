package com.snupkindeker.ezplorer

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.snupkindeker.ezplorer.ui.PermissionScreen
import com.snupkindeker.ezplorer.ui.RecentFilesScreen
import com.snupkindeker.ezplorer.ui.theme.EzplorerTheme

class MainActivity : ComponentActivity() {

    private var hasAllFilesAccess by mutableStateOf(false)

    private val settingsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // Пользователь вернулся из настроек — проверяем разрешение снова
        hasAllFilesAccess = checkAllFilesAccess()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        hasAllFilesAccess = checkAllFilesAccess()

        setContent {
            EzplorerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (hasAllFilesAccess) {
                        RecentFilesScreen()
                    } else {
                        PermissionScreen(
                            onRequestPermission = { requestAllFilesAccess() }
                        )
                    }
                }
            }
        }

        // Если разрешения нет — сразу перенаправляем в настройки
        if (!hasAllFilesAccess) {
            requestAllFilesAccess()
        }
    }

    private fun checkAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            // Для Android 10 и ниже можно проверить READ_EXTERNAL_STORAGE,
            // но с minSdk 29 этот путь практически не используется
            true
        }
    }

    private fun requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:$packageName")
            }
            settingsLauncher.launch(intent)
        }
    }
}