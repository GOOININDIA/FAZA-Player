package com.example.extra.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.extra.engine.FormulaEvaluator
import com.example.extra.model.CellAlign
import com.example.extra.model.CellCoord
import com.example.extra.model.ExtraSheet
import com.example.extra.model.ExtraUiState
import com.example.extra.viewmodel.FazaExtraViewModel

private val TEXT_COLORS = listOf(0xFF1A1C1E, 0xFF1D4ED8, 0xFF047857, 0xFFB91C1C, 0xFF7C3AED, 0xFF92400E)
private val FILL_COLORS = listOf(0x00000000, 0xFFFEF3C7, 0xFFDBEAFE, 0xFFD1FAE5, 0xFFFEE2E2, 0xFFEDE9FE)

@Composable
fun FazaExtraExcelEditorScreen(
    state: ExtraUiState,
    viewModel: FazaExtraViewModel,
    onBack: () -> Unit
) {
    val workbook = state.editingWorkbook
    val sheet: ExtraSheet = workbook.sheets.getOrNull(state.activeSheetIndex) ?: ExtraSheet("Sheet1")
    val selected = state.selectedCell
    val selectedCellData = sheet.cellAt(selected.row, selected.col)
    val hScroll = rememberScrollState()

    val rowCount = maxOf(sheet.maxRow + 8, 25)
    val colCount = maxOf(sheet.maxCol + 5, 10)

    var showRenameSheetDialog by remember { mutableStateOf(false) }
    var renameSheetDraft by remember { mutableStateOf(sheet.name) }
    var showRenameBookDialog by remember { mutableStateOf(false) }
    var renameBookDraft by remember { mutableStateOf(workbook.title) }
    var showTextColorMenu by remember { mutableStateOf(false) }
    var showFillColorMenu by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("extra_excel_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        renameBookDraft = workbook.title
                        showRenameBookDialog = true
                    }
            ) {
                Text(
                    text = workbook.title + if (state.isExcelDirty) " *" else "",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tap title to rename • .xlsx",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { viewModel.saveExcelWorkbook(exportToDownloads = false) },
                modifier = Modifier.testTag("extra_excel_save")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "Save Excel")
            }
            IconButton(
                onClick = { viewModel.saveExcelWorkbook(exportToDownloads = true) },
                modifier = Modifier.testTag("extra_excel_download")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = "Export .xlsx")
            }
            IconButton(
                onClick = viewModel::exportEditingExcelToPdf,
                modifier = Modifier.testTag("extra_excel_export_pdf")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF")
            }
        }
        HorizontalDivider()

        // Formula bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = FormulaEvaluator.cellRefLabel(selected.row, selected.col),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
            OutlinedTextField(
                value = selectedCellData.rawValue,
                onValueChange = viewModel::updateSelectedCellValue,
                placeholder = { Text("Enter text, number, or =SUM(A1:A5)") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("extra_excel_formula_input")
            )
        }

        // Quick formula chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("SUM", "AVERAGE", "MIN", "MAX", "COUNT").forEach { fn ->
                FilterChip(
                    selected = false,
                    onClick = { viewModel.updateSelectedCellValue("=$fn(A1:A5)") },
                    label = { Text("=$fn") }
                )
            }
        }

        // Formatting & clipboard toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.copySelectedCell(isCut = false) }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy cell")
            }
            IconButton(onClick = { viewModel.copySelectedCell(isCut = true) }) {
                Icon(Icons.Rounded.ContentCut, contentDescription = "Cut cell")
            }
            IconButton(
                onClick = viewModel::pasteToSelectedCell,
                enabled = state.clipboard != null
            ) {
                Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste cell")
            }
            IconButton(
                onClick = { viewModel.updateSelectedCellStyle { it.copy(bold = !it.bold) } }
            ) {
                Icon(
                    Icons.Rounded.FormatBold,
                    contentDescription = "Bold",
                    tint = if (selectedCellData.style.bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(
                onClick = { viewModel.updateSelectedCellStyle { it.copy(italic = !it.italic) } }
            ) {
                Icon(
                    Icons.Rounded.FormatItalic,
                    contentDescription = "Italic",
                    tint = if (selectedCellData.style.italic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
            TextButton(onClick = {
                viewModel.updateSelectedCellStyle { it.copy(fontSizeSp = (it.fontSizeSp - 1).coerceAtLeast(8)) }
            }) { Text("A-") }
            Text("${selectedCellData.style.fontSizeSp}", style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = {
                viewModel.updateSelectedCellStyle { it.copy(fontSizeSp = (it.fontSizeSp + 1).coerceAtMost(28)) }
            }) { Text("A+") }

            IconButton(onClick = { viewModel.updateSelectedCellStyle { it.copy(align = CellAlign.LEFT) } }) {
                Icon(Icons.AutoMirrored.Rounded.FormatAlignLeft, contentDescription = "Align left")
            }
            IconButton(onClick = { viewModel.updateSelectedCellStyle { it.copy(align = CellAlign.CENTER) } }) {
                Icon(Icons.Rounded.FormatAlignCenter, contentDescription = "Align center")
            }
            IconButton(onClick = { viewModel.updateSelectedCellStyle { it.copy(align = CellAlign.RIGHT) } }) {
                Icon(Icons.AutoMirrored.Rounded.FormatAlignRight, contentDescription = "Align right")
            }

            Box {
                IconButton(onClick = { showTextColorMenu = true }) {
                    Icon(Icons.Rounded.FormatColorText, contentDescription = "Text color")
                }
                DropdownMenu(expanded = showTextColorMenu, onDismissRequest = { showTextColorMenu = false }) {
                    Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TEXT_COLORS.forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .clickable {
                                        viewModel.updateSelectedCellStyle { it.copy(textColorArgb = argb) }
                                        showTextColorMenu = false
                                    }
                            )
                        }
                    }
                }
            }

            Box {
                IconButton(onClick = { showFillColorMenu = true }) {
                    Icon(Icons.Rounded.FormatColorFill, contentDescription = "Cell fill color")
                }
                DropdownMenu(expanded = showFillColorMenu, onDismissRequest = { showFillColorMenu = false }) {
                    Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FILL_COLORS.forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (argb == 0L) Color.White else Color(argb))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .clickable {
                                        viewModel.updateSelectedCellStyle { it.copy(bgColorArgb = argb) }
                                        showFillColorMenu = false
                                    }
                            )
                        }
                    }
                }
            }

            IconButton(onClick = { viewModel.adjustSelectedColumnWidth(20f) }) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = "Widen column")
            }
            TextButton(onClick = { viewModel.adjustSelectedColumnWidth(-16f) }) { Text("W-") }
            IconButton(onClick = { viewModel.adjustSelectedRowHeight(10f) }) {
                Icon(Icons.Rounded.Height, contentDescription = "Increase row height")
            }
            TextButton(onClick = { viewModel.adjustSelectedRowHeight(-8f) }) { Text("H-") }
        }
        HorizontalDivider()

        // Column headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .horizontalScroll(hScroll)
        ) {
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(34.dp)
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                contentAlignment = Alignment.Center
            ) {
                Text("#", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            for (c in 0 until colCount) {
                val colW = sheet.widthOf(c).dp
                val isSelectedCol = c == selected.col
                Box(
                    modifier = Modifier
                        .width(colW)
                        .height(34.dp)
                        .background(
                            if (isSelectedCol) MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent
                        )
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = FormulaEvaluator.columnIndexToLabel(c),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelectedCol) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Scrollable rows
        LazyColumn(modifier = Modifier.weight(1f)) {
            itemsIndexed(List(rowCount) { it }) { r, _ ->
                val rowH = sheet.heightOf(r).dp
                val isSelectedRow = r == selected.row
                Row(modifier = Modifier.horizontalScroll(hScroll)) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(rowH)
                            .background(
                                if (isSelectedRow) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${r + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelectedRow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    for (c in 0 until colCount) {
                        val coord = CellCoord(r, c)
                        val isSelected = coord == selected
                        val cell = sheet.cellAt(r, c)
                        val display = remember(sheet, r, c) {
                            FormulaEvaluator.displayValue(sheet, r, c)
                        }
                        val colW = sheet.widthOf(c).dp
                        val bg = when {
                            cell.style.bgColorArgb != 0L -> Color(cell.style.bgColorArgb)
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val textAlign = when (cell.style.align) {
                            CellAlign.CENTER -> TextAlign.Center
                            CellAlign.RIGHT -> TextAlign.End
                            CellAlign.LEFT -> TextAlign.Start
                        }

                        Box(
                            modifier = Modifier
                                .width(colW)
                                .height(rowH)
                                .background(bg)
                                .border(
                                    width = if (isSelected) 2.dp else 0.5.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                                .clickable { viewModel.selectCell(coord) }
                                .padding(horizontal = 6.dp),
                            contentAlignment = when (cell.style.align) {
                                CellAlign.CENTER -> Alignment.Center
                                CellAlign.RIGHT -> Alignment.CenterEnd
                                CellAlign.LEFT -> Alignment.CenterStart
                            }
                        ) {
                            Text(
                                text = display,
                                color = if (cell.style.bgColorArgb != 0L) Color(cell.style.textColorArgb)
                                else MaterialTheme.colorScheme.onSurface,
                                fontSize = cell.style.fontSizeSp.sp,
                                fontWeight = if (cell.style.bold) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (cell.style.italic) FontStyle.Italic else FontStyle.Normal,
                                textAlign = textAlign,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Bottom worksheet tabs bar
        HorizontalDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            workbook.sheets.forEachIndexed { idx, s ->
                FilterChip(
                    selected = idx == state.activeSheetIndex,
                    onClick = { viewModel.selectSheet(idx) },
                    label = { Text(s.name) }
                )
            }
            IconButton(
                onClick = viewModel::addSheet,
                modifier = Modifier.testTag("extra_excel_add_sheet")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add worksheet")
            }
            IconButton(onClick = {
                renameSheetDraft = sheet.name
                showRenameSheetDialog = true
            }) {
                Icon(Icons.Rounded.Edit, contentDescription = "Rename active worksheet")
            }
            if (workbook.sheets.size > 1) {
                IconButton(onClick = viewModel::deleteActiveSheet) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete active worksheet", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
    }

    if (showRenameSheetDialog) {
        AlertDialog(
            onDismissRequest = { showRenameSheetDialog = false },
            title = { Text("Rename Worksheet") },
            text = {
                OutlinedTextField(
                    value = renameSheetDraft,
                    onValueChange = { renameSheetDraft = it },
                    singleLine = true,
                    label = { Text("Sheet name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameActiveSheet(renameSheetDraft)
                    showRenameSheetDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameSheetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRenameBookDialog) {
        AlertDialog(
            onDismissRequest = { showRenameBookDialog = false },
            title = { Text("Rename Workbook") },
            text = {
                OutlinedTextField(
                    value = renameBookDraft,
                    onValueChange = { renameBookDraft = it },
                    singleLine = true,
                    label = { Text("Workbook title") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameWorkbookTitle(renameBookDraft)
                    showRenameBookDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameBookDialog = false }) { Text("Cancel") }
            }
        )
    }
}
