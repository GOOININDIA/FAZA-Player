package com.example.extra.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.extra.model.DocAlign
import com.example.extra.model.DocBlock
import com.example.extra.model.DocBlockType
import com.example.extra.model.ExtraUiState
import com.example.extra.viewmodel.FazaExtraViewModel

private val WORD_TEXT_COLORS = listOf(0xFF1A1C1E, 0xFF1D4ED8, 0xFF047857, 0xFFB91C1C, 0xFF6D28D9, 0xFF92400E)

@Composable
fun FazaExtraWordEditorScreen(
    state: ExtraUiState,
    viewModel: FazaExtraViewModel,
    onBack: () -> Unit
) {
    val doc = state.editingWordDoc
    val selectedBlock = doc.blocks.firstOrNull { it.id == state.selectedBlockId } ?: doc.blocks.firstOrNull()
    var showMetaDialog by remember { mutableStateOf(false) }
    var titleDraft by remember { mutableStateOf(doc.title) }
    var headerDraft by remember { mutableStateOf(doc.headerText) }
    var footerDraft by remember { mutableStateOf(doc.footerText) }
    var showColorMenu by remember { mutableStateOf(false) }

    // Zero-permission Photo Picker for inserting images into Word doc
    val insertImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.insertImageBlockFromUri(uri)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("extra_word_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        titleDraft = doc.title
                        headerDraft = doc.headerText
                        footerDraft = doc.footerText
                        showMetaDialog = true
                    }
            ) {
                Text(
                    text = doc.title + if (state.isWordDirty) " *" else "",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tap for title, header & footer • .docx",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { viewModel.saveWordDocument(exportToDownloads = false) },
                modifier = Modifier.testTag("extra_word_save")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = "Save Word")
            }
            IconButton(
                onClick = { viewModel.saveWordDocument(exportToDownloads = true) },
                modifier = Modifier.testTag("extra_word_download")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = "Export .docx")
            }
            IconButton(
                onClick = viewModel::exportEditingWordToPdf,
                modifier = Modifier.testTag("extra_word_export_pdf")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export PDF")
            }
        }
        HorizontalDivider()

        // Formatting toolbar
        if (selectedBlock != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Block style chips
                listOf(
                    DocBlockType.PARAGRAPH,
                    DocBlockType.HEADING_1,
                    DocBlockType.HEADING_2,
                    DocBlockType.HEADING_3,
                    DocBlockType.BULLET,
                    DocBlockType.NUMBERED
                ).forEach { type ->
                    FilterChip(
                        selected = selectedBlock.type == type,
                        onClick = {
                            viewModel.updateBlock(selectedBlock.id) { b ->
                                val nextSize = when (type) {
                                    DocBlockType.HEADING_1 -> 22
                                    DocBlockType.HEADING_2 -> 18
                                    DocBlockType.HEADING_3 -> 15
                                    else -> 12
                                }
                                b.copy(
                                    type = type,
                                    bold = type in setOf(DocBlockType.HEADING_1, DocBlockType.HEADING_2, DocBlockType.HEADING_3),
                                    fontSizeSp = nextSize
                                )
                            }
                        },
                        label = { Text(type.label) },
                        modifier = Modifier.padding(end = 2.dp)
                    )
                }

                IconButton(onClick = {
                    viewModel.updateBlock(selectedBlock.id) { it.copy(bold = !it.bold) }
                }) {
                    Icon(
                        Icons.Rounded.FormatBold,
                        contentDescription = "Bold",
                        tint = if (selectedBlock.bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = {
                    viewModel.updateBlock(selectedBlock.id) { it.copy(italic = !it.italic) }
                }) {
                    Icon(
                        Icons.Rounded.FormatItalic,
                        contentDescription = "Italic",
                        tint = if (selectedBlock.italic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = {
                    viewModel.updateBlock(selectedBlock.id) { it.copy(underline = !it.underline) }
                }) {
                    Icon(
                        Icons.Rounded.FormatUnderlined,
                        contentDescription = "Underline",
                        tint = if (selectedBlock.underline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }

                TextButton(onClick = {
                    viewModel.updateBlock(selectedBlock.id) {
                        val nextFont = when (it.fontFamily) {
                            "Sans" -> "Serif"
                            "Serif" -> "Mono"
                            else -> "Sans"
                        }
                        it.copy(fontFamily = nextFont)
                    }
                }) { Text(selectedBlock.fontFamily) }

                TextButton(onClick = {
                    viewModel.updateBlock(selectedBlock.id) {
                        it.copy(fontSizeSp = (it.fontSizeSp - 1).coerceAtLeast(8))
                    }
                }) { Text("A-") }
                Text("${selectedBlock.fontSizeSp}", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = {
                    viewModel.updateBlock(selectedBlock.id) {
                        it.copy(fontSizeSp = (it.fontSizeSp + 1).coerceAtMost(36))
                    }
                }) { Text("A+") }

                Box {
                    IconButton(onClick = { showColorMenu = true }) {
                        Icon(Icons.Rounded.FormatColorText, contentDescription = "Text color")
                    }
                    DropdownMenu(expanded = showColorMenu, onDismissRequest = { showColorMenu = false }) {
                        Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WORD_TEXT_COLORS.forEach { argb ->
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        .clickable {
                                            viewModel.updateBlock(selectedBlock.id) { it.copy(textColorArgb = argb) }
                                            showColorMenu = false
                                        }
                                )
                            }
                        }
                    }
                }

                IconButton(onClick = { viewModel.updateBlock(selectedBlock.id) { it.copy(align = DocAlign.LEFT) } }) {
                    Icon(Icons.AutoMirrored.Rounded.FormatAlignLeft, contentDescription = "Align left")
                }
                IconButton(onClick = { viewModel.updateBlock(selectedBlock.id) { it.copy(align = DocAlign.CENTER) } }) {
                    Icon(Icons.Rounded.FormatAlignCenter, contentDescription = "Align center")
                }
                IconButton(onClick = { viewModel.updateBlock(selectedBlock.id) { it.copy(align = DocAlign.RIGHT) } }) {
                    Icon(Icons.AutoMirrored.Rounded.FormatAlignRight, contentDescription = "Align right")
                }
                IconButton(onClick = { viewModel.updateBlock(selectedBlock.id) { it.copy(align = DocAlign.JUSTIFY) } }) {
                    Icon(Icons.Rounded.FormatAlignJustify, contentDescription = "Justify")
                }

                TextButton(onClick = {
                    viewModel.updateBlock(selectedBlock.id) {
                        it.copy(spacingAfterDp = if (it.spacingAfterDp >= 24) 4 else it.spacingAfterDp + 4)
                    }
                }) { Text("Sp:${selectedBlock.spacingAfterDp}") }
            }
            HorizontalDivider()
        }

        // Document body canvas
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (doc.headerText.isNotBlank()) {
                    item(key = "doc_header_preview") {
                        Text(
                            text = doc.headerText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                var numberCounter = 0
                items(doc.blocks, key = { it.id }) { block ->
                    val isSelected = block.id == selectedBlock?.id
                    val listNum = if (block.type == DocBlockType.NUMBERED) {
                        numberCounter++
                        numberCounter
                    } else {
                        numberCounter = 0
                        0
                    }

                    WordBlockCard(
                        block = block,
                        listNumber = listNum,
                        isSelected = isSelected,
                        onSelect = { viewModel.selectBlock(block.id) },
                        onUpdate = { transform -> viewModel.updateBlock(block.id, transform) },
                        onMoveUp = { viewModel.moveBlock(block.id, -1) },
                        onMoveDown = { viewModel.moveBlock(block.id, 1) },
                        onDelete = { viewModel.deleteBlock(block.id) }
                    )
                }

                if (doc.footerText.isNotBlank()) {
                    item(key = "doc_footer_preview") {
                        Text(
                            text = doc.footerText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Bottom insert toolbar
        HorizontalDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TextButton(onClick = { viewModel.addBlock(DocBlockType.PARAGRAPH) }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Paragraph")
            }
            TextButton(onClick = { viewModel.addBlock(DocBlockType.HEADING_1) }) {
                Icon(Icons.Rounded.Title, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Heading")
            }
            TextButton(onClick = { viewModel.addBlock(DocBlockType.BULLET) }) {
                Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Bullet")
            }
            TextButton(onClick = { viewModel.addBlock(DocBlockType.NUMBERED) }) {
                Icon(Icons.Rounded.FormatListNumbered, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Number")
            }
            TextButton(onClick = { viewModel.addBlock(DocBlockType.TABLE) }) {
                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Table")
            }
            TextButton(onClick = {
                insertImageLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Image")
            }
        }
    }

    if (showMetaDialog) {
        AlertDialog(
            onDismissRequest = { showMetaDialog = false },
            title = { Text("Document Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        singleLine = true,
                        label = { Text("Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = headerDraft,
                        onValueChange = { headerDraft = it },
                        singleLine = true,
                        label = { Text("Page Header (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = footerDraft,
                        onValueChange = { footerDraft = it },
                        singleLine = true,
                        label = { Text("Page Footer (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateWordMetadata(titleDraft, headerDraft, footerDraft)
                    showMetaDialog = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showMetaDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun WordBlockCard(
    block: DocBlock,
    listNumber: Int,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onUpdate: ((DocBlock) -> DocBlock) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 0.75.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            when (block.type) {
                DocBlockType.TABLE -> {
                    val colCount = block.tableRows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        block.tableRows.forEachIndexed { rIdx, row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                for (cIdx in 0 until colCount) {
                                    val value = row.getOrNull(cIdx).orEmpty()
                                    BasicTextField(
                                        value = value,
                                        onValueChange = { nextText ->
                                            onSelect()
                                            onUpdate { cur ->
                                                val mutableRows = cur.tableRows.map { it.toMutableList() }.toMutableList()
                                                while (mutableRows[rIdx].size < colCount) mutableRows[rIdx].add("")
                                                mutableRows[rIdx][cIdx] = nextText
                                                cur.copy(tableRows = mutableRows)
                                            }
                                        },
                                        textStyle = TextStyle(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 12.sp,
                                            fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .width(110.dp)
                                            .background(
                                                if (rIdx == 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                else MaterialTheme.colorScheme.surfaceContainerLowest
                                            )
                                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                            .padding(6.dp)
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = {
                            onUpdate { cur ->
                                val cols = cur.tableRows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 2
                                cur.copy(tableRows = cur.tableRows + listOf(List(cols) { "" }))
                            }
                        }) { Text("+ Row") }
                        OutlinedButton(onClick = {
                            onUpdate { cur ->
                                cur.copy(tableRows = cur.tableRows.map { it + "" })
                            }
                        }) { Text("+ Column") }
                    }
                }

                DocBlockType.IMAGE -> {
                    val bmp = remember(block.imageBytes) {
                        block.imageBytes?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size) }.getOrNull() }
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = block.imageCaption.ifBlank { "Document image" },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = block.imageCaption,
                        onValueChange = { cap -> onUpdate { it.copy(imageCaption = cap) } },
                        placeholder = { Text("Image caption (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                else -> {
                    val family = when (block.fontFamily) {
                        "Serif" -> FontFamily.Serif
                        "Mono" -> FontFamily.Monospace
                        else -> FontFamily.SansSerif
                    }
                    val align = when (block.align) {
                        DocAlign.CENTER -> TextAlign.Center
                        DocAlign.RIGHT -> TextAlign.End
                        DocAlign.JUSTIFY -> TextAlign.Justify
                        DocAlign.LEFT -> TextAlign.Start
                    }
                    val style = TextStyle(
                        color = if (block.textColorArgb == 0xFF1A1C1E) MaterialTheme.colorScheme.onSurface else Color(block.textColorArgb),
                        fontSize = block.fontSizeSp.sp,
                        fontFamily = family,
                        fontWeight = if (block.bold || block.type in setOf(DocBlockType.HEADING_1, DocBlockType.HEADING_2, DocBlockType.HEADING_3)) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        },
                        fontStyle = if (block.italic) FontStyle.Italic else FontStyle.Normal,
                        textDecoration = if (block.underline) TextDecoration.Underline else TextDecoration.None,
                        textAlign = align
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (block.type) {
                            DocBlockType.BULLET -> Text("•", style = style, modifier = Modifier.padding(top = 2.dp))
                            DocBlockType.NUMBERED -> Text("$listNumber.", style = style, modifier = Modifier.padding(top = 2.dp))
                            else -> Unit
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            if (block.text.isEmpty()) {
                                Text(
                                    text = when (block.type) {
                                        DocBlockType.HEADING_1 -> "Heading 1…"
                                        DocBlockType.HEADING_2 -> "Heading 2…"
                                        DocBlockType.HEADING_3 -> "Heading 3…"
                                        else -> "Type here…"
                                    },
                                    style = style.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
                                )
                            }
                            BasicTextField(
                                value = block.text,
                                onValueChange = { txt ->
                                    onSelect()
                                    onUpdate { it.copy(text = txt) }
                                },
                                textStyle = style,
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (isSelected) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = block.type.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move block up", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move block down", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete block",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
