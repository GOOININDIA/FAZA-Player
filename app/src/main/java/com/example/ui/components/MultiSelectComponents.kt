package com.example.ui.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.R
import java.io.File

/**
 * Action descriptor for [FreshSelectionActionBar].
 */
data class SelectionBarAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val isDestructive: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

/**
 * Unified Fresh & Clean contextual top bar shown whenever multi-selection mode is active.
 */
@Composable
fun FreshSelectionTopBar(
    selectedCount: Int,
    totalCount: Int,
    allSelected: Boolean,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
    includeStatusBarsPadding: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (includeStatusBarsPadding) Modifier.statusBarsPadding() else Modifier)
            .displayCutoutPadding()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClick = onClearSelection
                    )
                    .testTag("${testTagPrefix}_selection_close"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.multi_select_exit_desc),
                    tint = cs.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                AutoFitText(
                    text = stringResource(R.string.multi_select_count, selectedCount),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    minVisualSizeDp = 9.5.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                if (totalCount > 0) {
                    AutoFitText(
                        text = stringResource(R.string.multi_select_of_total, totalCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        minVisualSizeDp = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Surface(
                onClick = onToggleSelectAll,
                shape = RoundedCornerShape(14.dp),
                color = if (allSelected) cs.surfaceContainerHigh else cs.primaryContainer.copy(alpha = 0.85f),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .widthIn(max = 152.dp)
                    .testTag("${testTagPrefix}_selection_select_all")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (allSelected) Icons.Rounded.RemoveDone else Icons.Rounded.DoneAll,
                        contentDescription = null,
                        tint = if (allSelected) cs.onSurfaceVariant else cs.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    AutoFitText(
                        text = stringResource(
                            if (allSelected) R.string.multi_select_deselect_all else R.string.multi_select_select_all
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (allSelected) cs.onSurfaceVariant else cs.onPrimaryContainer,
                        minVisualSizeDp = 8.dp
                    )
                }
            }
        }
    }
}

/**
 * Floating Fresh & Clean contextual bottom action bar for batch multi-selection operations.
 */
@Composable
fun FreshSelectionActionBar(
    visible: Boolean,
    actions: List<SelectionBarAction>,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
    includeNavigationBarsPadding: Boolean = true,
    bottomPadding: Dp = 14.dp
) {
    val cs = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = visible && actions.isNotEmpty(),
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (includeNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomPadding),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.5.dp, cs.outlineVariant.copy(alpha = 0.85f)),
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    actions.forEach { action ->
                        val activeTint = when {
                            !action.enabled -> cs.onSurfaceVariant.copy(alpha = 0.38f)
                            action.isDestructive -> cs.error
                            else -> cs.onSurface
                        }
                        val iconBg = when {
                            !action.enabled -> Color.Transparent
                            action.isDestructive -> cs.errorContainer.copy(alpha = 0.45f)
                            else -> cs.primaryContainer.copy(alpha = 0.45f)
                        }
                        val iconTint = when {
                            !action.enabled -> cs.onSurfaceVariant.copy(alpha = 0.38f)
                            action.isDestructive -> cs.error
                            else -> cs.primary
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minWidth = 48.dp, minHeight = 56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(
                                    enabled = action.enabled,
                                    role = Role.Button,
                                    onClick = action.onClick
                                )
                                .padding(horizontal = 3.dp, vertical = 6.dp)
                                .testTag("${testTagPrefix}_action_${action.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(iconBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = action.icon,
                                    contentDescription = action.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            AutoFitText(
                                text = action.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ),
                                color = activeTint,
                                textAlign = TextAlign.Center,
                                minVisualSizeDp = 7.5.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean circular check indicator for grid thumbnails and list rows in selection mode.
 */
@Composable
fun SelectionCheckBadge(
    selected: Boolean,
    modifier: Modifier = Modifier,
    onMediaOverlay: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val bgColor = when {
        selected -> cs.primary
        onMediaOverlay -> Color.Black.copy(alpha = 0.42f)
        else -> cs.surfaceContainerHigh.copy(alpha = 0.85f)
    }
    val borderColor = when {
        selected -> cs.primary
        onMediaOverlay -> Color.White.copy(alpha = 0.88f)
        else -> cs.outline.copy(alpha = 0.7f)
    }
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(width = 1.75.dp, color = borderColor, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.multi_select_selected_desc),
                tint = cs.onPrimary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

/**
 * Reusable sharing & scoped-storage MediaStore batch deletion helpers for multi-selection actions.
 */
object MultiSelectMediaHelper {

    fun toShareableUri(context: Context, uri: Uri): Uri? {
        return when (uri.scheme?.lowercase()) {
            "content" -> uri
            "file" -> {
                val path = uri.path ?: return null
                val file = File(path)
                if (!file.exists()) return null
                runCatching {
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                }.getOrNull()
            }
            else -> null
        }
    }

    fun shareUris(
        context: Context,
        uris: List<Uri>,
        mimeType: String,
        chooserTitle: String
    ) {
        val shareable = uris.mapNotNull { toShareableUri(context, it) }
        if (shareable.isEmpty()) {
            Toast.makeText(
                context,
                context.getString(R.string.multi_select_nothing_to_share),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val intent = if (shareable.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, shareable.first())
                clipData = ClipData.newRawUri(chooserTitle, shareable.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            val arrayList = ArrayList<Uri>(shareable)
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayList)
                val clip = ClipData.newRawUri(chooserTitle, arrayList.first())
                for (i in 1 until arrayList.size) {
                    clip.addItem(ClipData.Item(arrayList[i]))
                }
                clipData = clip
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        runCatching {
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(
                context,
                context.getString(R.string.multi_select_share_failed),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun shareFiles(
        context: Context,
        files: List<File>,
        mimeType: String,
        chooserTitle: String
    ) {
        val uris = files.mapNotNull { file ->
            if (!file.exists()) null
            else runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()
        }
        shareUris(context, uris, mimeType, chooserTitle)
    }

    /**
     * Builds a system-approved Android 11+ MediaStore delete confirmation IntentSender for
     * public MediaStore URIs (`content://media/...`). Returns null on older APIs or if no
     * MediaStore URIs are present.
     */
    fun createMediaStoreDeleteSender(context: Context, uris: List<Uri>): IntentSender? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val mediaUris = uris.filter {
            it.scheme == "content" && it.authority == MediaStore.AUTHORITY
        }
        if (mediaUris.isEmpty()) return null
        return runCatching {
            MediaStore.createDeleteRequest(context.contentResolver, mediaUris).intentSender
        }.getOrNull()
    }
}
