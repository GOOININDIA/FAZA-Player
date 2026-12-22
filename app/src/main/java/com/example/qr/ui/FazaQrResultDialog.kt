package com.example.qr.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.qr.viewmodel.ActiveQrResult
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FazaQrResultDialog(
    result: ActiveQrResult,
    onDismiss: () -> Unit,
    onScanAgain: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val formattedDate = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        .format(Date(result.scannedAtMs))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerHigh,
        modifier = Modifier.testTag("qr_result_dialog"),
        icon = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = cs.onPrimaryContainer
                    )
                }
            }
        },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.qr_result_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cs.primaryContainer
                    ) {
                        Text(
                            text = result.format.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cs.secondaryContainer
                    ) {
                        Text(
                            text = result.metadata.contentType.displayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        result.metadata.detailLines.forEach { (label, value) ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = cs.onSurface
                                )
                            }
                        }
                        if (result.rawValue != result.metadata.detailLines.firstOrNull()?.second) {
                            Text(
                                text = stringResource(R.string.qr_result_raw_label, result.rawValue),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = "${result.source.label} • $formattedDate",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            copyToClipboard(context, result.rawValue)
                            Toast.makeText(
                                context,
                                context.getString(R.string.qr_copied_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("qr_result_copy_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.qr_action_copy))
                    }

                    result.metadata.launchableUrl?.let { url ->
                        Button(
                            onClick = { openExternalUrl(context, url) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("qr_result_open_url_button")
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.qr_action_open_url))
                        }
                    }

                    result.metadata.dialNumber?.let { number ->
                        OutlinedButton(
                            onClick = { launchActionView(context, "tel:$number") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.qr_action_call))
                        }
                    }

                    result.metadata.mailtoUri?.let { mailto ->
                        OutlinedButton(
                            onClick = { launchActionView(context, mailto) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.qr_action_email))
                        }
                    }

                    result.metadata.smsUri?.let { sms ->
                        OutlinedButton(
                            onClick = { launchActionView(context, sms) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.qr_action_sms))
                        }
                    }

                    result.metadata.geoUri?.let { geo ->
                        OutlinedButton(
                            onClick = { launchActionView(context, geo) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.qr_action_map))
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, result.rawValue)
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(sendIntent, context.getString(R.string.qr_share_chooser_title))
                                )
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("qr_result_share_text_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.qr_action_share))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onScanAgain,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("qr_result_scan_again_button")
            ) {
                Text(stringResource(R.string.qr_action_scan_again))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("qr_result_close_button")
            ) {
                Text(stringResource(R.string.qr_action_close))
            }
        }
    )
}

internal fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("FAZA QR", text))
}

private fun launchActionView(context: Context, uriString: String) {
    val parsed = runCatching { Uri.parse(uriString) }.getOrNull()
    if (com.example.browser.engine.DefaultBrowserHelper.isSafeIncomingWebUri(parsed)) {
        com.example.browser.engine.DefaultBrowserHelper.openUrl(context, uriString)
        return
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, parsed ?: Uri.parse(uriString)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "No compatible app found for this action", Toast.LENGTH_SHORT).show()
    }
}
