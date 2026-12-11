package com.example.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.VideoBookmarkEntity
import com.example.ui.components.formatDuration
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.abs

@Composable
fun VideoBookmarksOverlay(
    visible: Boolean,
    bookmarks: List<VideoBookmarkEntity>,
    currentPositionMs: Long,
    durationMs: Long,
    onAddBookmark: (positionMs: Long, label: String) -> Unit,
    onJumpToBookmark: (VideoBookmarkEntity) -> Unit,
    onRenameBookmark: (Long, String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(150)),
        modifier = modifier.fillMaxSize()
    ) {
        val showHours = durationMs >= 3_600_000L
        var noteInput by remember { mutableStateOf("") }
        var editingBookmark by remember { mutableStateOf<VideoBookmarkEntity?>(null) }
        var editingLabelText by remember { mutableStateOf("") }

        val backdropInteraction = remember { MutableInteractionSource() }
        val cardInteraction = remember { MutableInteractionSource() }

        val sortedBookmarks = remember(bookmarks) {
            bookmarks.sortedBy { it.positionMs }
        }

        val prevBookmark = remember(sortedBookmarks, currentPositionMs) {
            sortedBookmarks.lastOrNull { it.positionMs < currentPositionMs - 1_500L }
        }
        val nextBookmark = remember(sortedBookmarks, currentPositionMs) {
            sortedBookmarks.firstOrNull { it.positionMs > currentPositionMs + 1_500L }
        }

        if (editingBookmark != null) {
            AlertDialog(
                onDismissRequest = { editingBookmark = null },
                title = { Text(stringResource(R.string.bookmark_edit_title)) },
                text = {
                    OutlinedTextField(
                        value = editingLabelText,
                        onValueChange = { editingLabelText = it.take(80) },
                        placeholder = { Text(stringResource(R.string.bookmark_note_placeholder)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_bookmark_edit_input")
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            editingBookmark?.let { target ->
                                onRenameBookmark(target.id, editingLabelText.trim())
                            }
                            editingBookmark = null
                        },
                        modifier = Modifier.testTag("player_bookmark_edit_confirm")
                    ) {
                        Text(stringResource(R.string.bookmark_update_action))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingBookmark = null }) {
                        Text(stringResource(R.string.bookmark_cancel))
                    }
                }
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = backdropInteraction,
                    indication = null,
                    onClick = onDismiss
                )
                .displayCutoutPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxCardHeight = (maxHeight * 0.86f).coerceAtLeast(240.dp)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0E131D).copy(alpha = 0.95f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .clickable(
                        interactionSource = cardInteraction,
                        indication = null,
                        onClick = {}
                    )
                    .testTag("player_bookmarks_overlay_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmarks,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.bookmark_title),
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${sortedBookmarks.size} saved • Now at ${formatDuration(currentPositionMs, showHours)}",
                                color = Color.White.copy(alpha = 0.68f),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("player_bookmarks_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Bookmarks",
                                tint = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // Save Current Timestamp Row
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.bookmark_save_current),
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                ) {
                                    Text(
                                        text = formatDuration(currentPositionMs, showHours),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = noteInput,
                                    onValueChange = { noteInput = it.take(80) },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.bookmark_note_placeholder),
                                            color = Color.White.copy(alpha = 0.48f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            onAddBookmark(currentPositionMs, noteInput.trim())
                                            noteInput = ""
                                        }
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                        cursorColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("player_bookmark_note_input")
                                )

                                Button(
                                    onClick = {
                                        onAddBookmark(currentPositionMs, noteInput.trim())
                                        noteInput = ""
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("player_bookmark_save_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = stringResource(R.string.bookmark_save_action),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(stringResource(R.string.bookmark_save_action))
                                }
                            }
                        }
                    }

                    // Quick Prev / Next Bookmark Jump Controls
                    if (sortedBookmarks.size >= 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { prevBookmark?.let(onJumpToBookmark) },
                                enabled = prevBookmark != null,
                                shape = RoundedCornerShape(12.dp),
                                color = if (prevBookmark != null) {
                                    Color.White.copy(alpha = 0.10f)
                                } else {
                                    Color.White.copy(alpha = 0.04f)
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("player_bookmark_prev_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = stringResource(R.string.bookmark_prev_button),
                                        tint = if (prevBookmark != null) Color.White else Color.White.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = prevBookmark?.let {
                                            formatDuration(it.positionMs, showHours)
                                        } ?: stringResource(R.string.bookmark_prev_button),
                                        color = if (prevBookmark != null) Color.White else Color.White.copy(alpha = 0.35f),
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                onClick = { nextBookmark?.let(onJumpToBookmark) },
                                enabled = nextBookmark != null,
                                shape = RoundedCornerShape(12.dp),
                                color = if (nextBookmark != null) {
                                    Color.White.copy(alpha = 0.10f)
                                } else {
                                    Color.White.copy(alpha = 0.04f)
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("player_bookmark_next_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = nextBookmark?.let {
                                            formatDuration(it.positionMs, showHours)
                                        } ?: stringResource(R.string.bookmark_next_button),
                                        color = if (nextBookmark != null) Color.White else Color.White.copy(alpha = 0.35f),
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = stringResource(R.string.bookmark_next_button),
                                        tint = if (nextBookmark != null) Color.White else Color.White.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    // Bookmark List or Friendly Empty State
                    if (sortedBookmarks.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmarks,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.38f),
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = stringResource(R.string.bookmark_empty_player_title),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.bookmark_empty_player_desc),
                                color = Color.White.copy(alpha = 0.65f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(sortedBookmarks, key = { it.id }) { bookmark ->
                                val isNearCurrent = abs(bookmark.positionMs - currentPositionMs) <= 2_000L
                                Surface(
                                    onClick = { onJumpToBookmark(bookmark) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isNearCurrent) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    } else {
                                        Color.White.copy(alpha = 0.06f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isNearCurrent) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                        } else {
                                            Color.White.copy(alpha = 0.10f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("player_bookmark_item_${bookmark.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = formatDuration(bookmark.positionMs, showHours),
                                                    color = Color.White,
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Text(
                                            text = bookmark.label.ifBlank {
                                                stringResource(R.string.bookmark_default_label)
                                            },
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )

                                        IconButton(
                                            onClick = {
                                                editingBookmark = bookmark
                                                editingLabelText = bookmark.label
                                            },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("player_bookmark_edit_${bookmark.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = stringResource(R.string.bookmark_edit_desc),
                                                tint = Color.White.copy(alpha = 0.72f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { onDeleteBookmark(bookmark.id) },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("player_bookmark_delete_${bookmark.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.bookmark_delete_desc),
                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.88f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
