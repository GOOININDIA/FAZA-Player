package com.example.editz.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.editz.model.EditzProject
import com.example.editz.viewmodel.EditzEditorViewModel
import com.example.editz.viewmodel.EditzExportViewModel

@Composable
fun FazaEditzHost(
    editorViewModel: EditzEditorViewModel,
    exportViewModel: EditzExportViewModel,
    onBackToWork: () -> Unit
) {
    var exportingProject by remember { mutableStateOf<EditzProject?>(null) }

    val activeExport = exportingProject
    if (activeExport != null) {
        FazaEditzExportScreen(
            project = activeExport,
            viewModel = exportViewModel,
            onBack = { exportingProject = null }
        )
    } else {
        FazaEditzEditorScreen(
            viewModel = editorViewModel,
            onOpenExport = { project -> exportingProject = project },
            onBack = onBackToWork
        )
    }
}
