package com.akiyama.phichartdl

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.akiyama.phichartdl.ui.MainViewModel
import com.akiyama.phichartdl.ui.screens.MainScreen
import com.akiyama.phichartdl.ui.theme.PhiChartDLTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val pickDirectoryLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                contentResolver.takePersistableUriPermission(uri, flags)
            }
            val current = viewModel.uiState.value.preferences
            viewModel.updatePreferences(
                current.copy(customTreeUri = uri.toString()),
                reloadIfSourceChanged = false
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhiChartDLTheme {
                MainScreen(
                    viewModel = viewModel,
                    onPickExportDirectory = { pickDirectoryLauncher.launch(null) }
                )
            }
        }
    }
}
