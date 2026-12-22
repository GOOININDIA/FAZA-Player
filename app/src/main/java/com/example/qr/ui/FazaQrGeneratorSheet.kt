package com.example.qr.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.qr.model.QrBarcodeFormat
import com.example.qr.model.QrColorPresets
import com.example.qr.model.QrGeneratorCategory
import com.example.qr.model.QrGeneratorMode
import com.example.qr.model.WifiSecurityType
import com.example.qr.viewmodel.QrGeneratorState
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily

private val foregroundPaletteColors = listOf(
    0xFF0B0E14.toInt(),
    0xFF0A2463.toInt(),
    0xFF064E3B.toInt(),
    0xFF3B0764.toInt(),
    0xFF7F1D1D.toInt(),
    0xFF67E8F9.toInt(),
    0xFFFFFFFF.toInt()
)

private val backgroundPaletteColors = listOf(
    0xFFFFFFFF.toInt(),
    0xFFF4F8FF.toInt(),
    0xFFECFDF5.toInt(),
    0xFFFAF5FF.toInt(),
    0xFFFFF7ED.toInt(),
    0xFF0F172A.toInt(),
    0xFF000000.toInt()
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FazaQrGeneratorSheet(
    state: QrGeneratorState,
    onUpdateState: ((QrGeneratorState) -> QrGeneratorState) -> Unit,
    onGenerate: () -> Unit,
    onSaveToGallery: () -> Unit,
    onShareImage: () -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    BackHandler(onBack = onBack)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("qr_generator_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            FreshSubScreenHeader(
                title = stringResource(R.string.qr_generator_title),
                subtitle = stringResource(R.string.qr_generator_subtitle),
                onBack = onBack,
                backTestTag = "qr_generator_back_button"
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mode switch: QR Code vs Barcode
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QrGeneratorMode.entries.forEach { mode ->
                            val selected = state.mode == mode
                            Surface(
                                onClick = { onUpdateState { it.copy(mode = mode) } },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) cs.primaryContainer else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("qr_gen_mode_${mode.name.lowercase()}")
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(vertical = 10.dp)
                                        .fillMaxWidth(),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Category or Barcode Format selector
                if (state.mode == QrGeneratorMode.QR) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.qr_category_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QrGeneratorCategory.entries.forEach { category ->
                                FilterChip(
                                    selected = state.category == category,
                                    onClick = { onUpdateState { it.copy(category = category) } },
                                    label = { Text(category.displayName) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("qr_category_${category.name.lowercase()}")
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.qr_barcode_format_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QrBarcodeFormat.barcodeOnlyFormats.forEach { fmt ->
                                FilterChip(
                                    selected = state.barcodeFormat == fmt,
                                    onClick = { onUpdateState { it.copy(barcodeFormat = fmt) } },
                                    label = { Text(fmt.displayName) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("qr_barcode_fmt_${fmt.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Input Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.mode == QrGeneratorMode.QR) {
                            when (state.category) {
                                QrGeneratorCategory.TEXT -> {
                                    OutlinedTextField(
                                        value = state.textInput,
                                        onValueChange = { v -> onUpdateState { it.copy(textInput = v) } },
                                        label = { Text("Text content") },
                                        placeholder = { Text("Write any message or note") },
                                        minLines = 2,
                                        maxLines = 5,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("qr_input_text")
                                    )
                                }

                                QrGeneratorCategory.URL -> {
                                    OutlinedTextField(
                                        value = state.urlInput,
                                        onValueChange = { v -> onUpdateState { it.copy(urlInput = v) } },
                                        label = { Text("Website URL") },
                                        placeholder = { Text("https://example.com") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("qr_input_url")
                                    )
                                }

                                QrGeneratorCategory.CONTACT -> {
                                    OutlinedTextField(
                                        value = state.contactName,
                                        onValueChange = { v -> onUpdateState { it.copy(contactName = v) } },
                                        label = { Text("Full Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = state.contactPhone,
                                        onValueChange = { v -> onUpdateState { it.copy(contactPhone = v) } },
                                        label = { Text("Phone Number") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = state.contactEmail,
                                        onValueChange = { v -> onUpdateState { it.copy(contactEmail = v) } },
                                        label = { Text("Email") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = state.contactOrg,
                                        onValueChange = { v -> onUpdateState { it.copy(contactOrg = v) } },
                                        label = { Text("Organization (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                QrGeneratorCategory.PHONE -> {
                                    OutlinedTextField(
                                        value = state.phoneInput,
                                        onValueChange = { v -> onUpdateState { it.copy(phoneInput = v) } },
                                        label = { Text("Phone Number") },
                                        placeholder = { Text("+1 555 014 8920") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("qr_input_phone")
                                    )
                                }

                                QrGeneratorCategory.EMAIL -> {
                                    OutlinedTextField(
                                        value = state.emailAddress,
                                        onValueChange = { v -> onUpdateState { it.copy(emailAddress = v) } },
                                        label = { Text("Recipient Email") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = state.emailSubject,
                                        onValueChange = { v -> onUpdateState { it.copy(emailSubject = v) } },
                                        label = { Text("Subject (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = state.emailBody,
                                        onValueChange = { v -> onUpdateState { it.copy(emailBody = v) } },
                                        label = { Text("Message (optional)") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                QrGeneratorCategory.SMS -> {
                                    OutlinedTextField(
                                        value = state.smsPhone,
                                        onValueChange = { v -> onUpdateState { it.copy(smsPhone = v) } },
                                        label = { Text("Recipient Number") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = state.smsMessage,
                                        onValueChange = { v -> onUpdateState { it.copy(smsMessage = v) } },
                                        label = { Text("SMS Body (optional)") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                QrGeneratorCategory.WIFI -> {
                                    OutlinedTextField(
                                        value = state.wifiSsid,
                                        onValueChange = { v -> onUpdateState { it.copy(wifiSsid = v) } },
                                        label = { Text("Wi-Fi Name (SSID)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("qr_input_wifi_ssid")
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        WifiSecurityType.entries.forEach { sec ->
                                            FilterChip(
                                                selected = state.wifiSecurity == sec,
                                                onClick = { onUpdateState { it.copy(wifiSecurity = sec) } },
                                                label = { Text(sec.label) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            )
                                        }
                                    }
                                    if (state.wifiSecurity != WifiSecurityType.NONE) {
                                        OutlinedTextField(
                                            value = state.wifiPassword,
                                            onValueChange = { v -> onUpdateState { it.copy(wifiPassword = v) } },
                                            label = { Text("Password") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("qr_input_wifi_password")
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Hidden SSID",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = cs.onSurface
                                        )
                                        Switch(
                                            checked = state.wifiHidden,
                                            onCheckedChange = { checked -> onUpdateState { it.copy(wifiHidden = checked) } }
                                        )
                                    }
                                }

                                QrGeneratorCategory.LOCATION -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = state.locationLat,
                                            onValueChange = { v -> onUpdateState { it.copy(locationLat = v) } },
                                            label = { Text("Latitude") },
                                            placeholder = { Text("22.5726") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = state.locationLng,
                                            onValueChange = { v -> onUpdateState { it.copy(locationLng = v) } },
                                            label = { Text("Longitude") },
                                            placeholder = { Text("88.3639") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    OutlinedTextField(
                                        value = state.locationLabel,
                                        onValueChange = { v -> onUpdateState { it.copy(locationLabel = v) } },
                                        label = { Text("Place Label (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = state.barcodeFormat.helperHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        onUpdateState { it.copy(barcodeInput = it.barcodeFormat.sampleValue) }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Sample")
                                }
                            }
                            OutlinedTextField(
                                value = state.barcodeInput,
                                onValueChange = { v -> onUpdateState { it.copy(barcodeInput = v) } },
                                label = { Text("${state.barcodeFormat.displayName} Value") },
                                placeholder = { Text(state.barcodeFormat.sampleValue) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("qr_input_barcode")
                            )
                        }

                        if (!state.errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }

                // Color Customization Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.qr_colors_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                        }

                        // Quick Theme Presets
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QrColorPresets.presets.forEach { preset ->
                                val selected = state.foregroundArgb == preset.foregroundArgb &&
                                    state.backgroundArgb == preset.backgroundArgb
                                Surface(
                                    onClick = {
                                        onUpdateState {
                                            it.copy(
                                                foregroundArgb = preset.foregroundArgb,
                                                backgroundArgb = preset.backgroundArgb
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = if (selected) BorderStroke(1.5.dp, cs.primary) else null,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(Color(preset.foregroundArgb))
                                                .border(1.5.dp, Color(preset.backgroundArgb), CircleShape)
                                        )
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) cs.onPrimaryContainer else cs.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // Foreground swatches
                        ColorSwatchRow(
                            label = stringResource(R.string.qr_color_foreground),
                            colors = foregroundPaletteColors,
                            selectedArgb = state.foregroundArgb,
                            onSelect = { argb -> onUpdateState { it.copy(foregroundArgb = argb) } }
                        )

                        // Background swatches
                        ColorSwatchRow(
                            label = stringResource(R.string.qr_color_background),
                            colors = backgroundPaletteColors,
                            selectedArgb = state.backgroundArgb,
                            onSelect = { argb -> onUpdateState { it.copy(backgroundArgb = argb) } }
                        )

                        if (state.foregroundArgb == state.backgroundArgb) {
                            Text(
                                text = "Choose contrasting foreground and background colors so scanners can read your code.",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.error
                            )
                        }
                    }
                }

                // Generate Button
                Button(
                    onClick = onGenerate,
                    enabled = !state.isGenerating && state.foregroundArgb != state.backgroundArgb,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("qr_create_code_button")
                ) {
                    if (state.isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = cs.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.mode == QrGeneratorMode.QR) {
                            stringResource(R.string.qr_generate_qr_action)
                        } else {
                            stringResource(R.string.qr_generate_barcode_action, state.barcodeFormat.displayName)
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Live Preview & Export Actions
                val generatedBitmap = state.generatedBitmap
                if (generatedBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cs.surfaceContainerHigh,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qr_generated_preview_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = state.generatedFormat.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = cs.primary
                                )
                            }

                            val imageBitmap = remember(generatedBitmap) { generatedBitmap.asImageBitmap() }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(state.backgroundArgb),
                                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f))
                            ) {
                                Image(
                                    bitmap = imageBitmap,
                                    contentDescription = "Generated ${state.generatedFormat.displayName}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .size(
                                            width = 240.dp,
                                            height = if (state.generatedFormat.is2D) 240.dp else 130.dp
                                        )
                                )
                            }

                            state.generatedPayload?.let { payload ->
                                Text(
                                    text = payload,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 3
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onSaveToGallery,
                                    enabled = !state.isSaving,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("qr_save_image_button")
                                ) {
                                    if (state.isSaving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.qr_action_save))
                                }

                                OutlinedButton(
                                    onClick = onShareImage,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("qr_share_image_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.qr_action_share))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    colors: List<Int>,
    selectedArgb: Int,
    onSelect: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = cs.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            colors.forEach { argb ->
                val isSelected = argb == selectedArgb
                val color = Color(argb)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) cs.primary else cs.outlineVariant,
                            shape = CircleShape
                        )
                        .clickable { onSelect(argb) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        val isLight = ((argb shr 16 and 0xFF) * 0.299 +
                            (argb shr 8 and 0xFF) * 0.587 +
                            (argb and 0xFF) * 0.114) > 150
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected color",
                            tint = if (isLight) Color.Black else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

internal fun shareQrImageUri(context: Context, uri: android.net.Uri) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(
            Intent.createChooser(shareIntent, context.getString(R.string.qr_share_image_chooser_title))
        )
    }
}
