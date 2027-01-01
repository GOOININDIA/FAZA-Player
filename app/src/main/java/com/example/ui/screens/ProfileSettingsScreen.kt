package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.birthday.BirthdayLogic
import com.example.birthday.DobBackupPayload
import com.example.birthday.DobSaveResult
import com.example.birthday.ProfileDobSection
import com.example.data.model.UserProfile
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.FreshActionCard
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.rememberBentoPalette

@Composable
fun ProfileSettingsScreen(
    profile: UserProfile,
    onSaveProfileName: (String) -> Unit,
    onSaveDob: (String, (DobSaveResult) -> Unit) -> Unit,
    onOpenBirthdayCelebration: () -> Unit,
    onExportProfileBackup: (Uri, (Result<Unit>) -> Unit) -> Unit,
    onRestoreProfileBackup: (Uri, (Result<DobBackupPayload>) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showEditNameDialog by remember { mutableStateOf(false) }
    var draftName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var backupFeedback by remember { mutableStateOf<String?>(null) }
    var backupIsError by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportProfileBackup(uri) { result ->
                result.fold(
                    onSuccess = {
                        backupIsError = false
                        backupFeedback = "Profile backup (Name & DOB) saved to your device."
                    },
                    onFailure = { err ->
                        backupIsError = true
                        backupFeedback = err.message ?: "Could not save profile backup."
                    }
                )
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onRestoreProfileBackup(uri) { result ->
                result.fold(
                    onSuccess = { restored ->
                        backupIsError = false
                        val restoredDobText = restored.dobIso?.let(BirthdayLogic::formatDisplayDate) ?: "Not set"
                        val restoredNameText = restored.displayName ?: profile.displayName
                        backupFeedback = "Restored $restoredNameText • DOB: $restoredDobText (${restored.changesUsed}/${BirthdayLogic.MAX_DOB_CHANGES} changes used)."
                    },
                    onFailure = { err ->
                        backupIsError = true
                        backupFeedback = err.message ?: "Could not restore profile backup."
                    }
                )
            }
        }
    }

    val namePalette = rememberBentoPalette(BentoTone.SKY_BLUE)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        ExpressiveAmbientHeaderBackdrop(
            tone = BentoTone.SKY_BLUE,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding(),
            contentPadding = PaddingValues(
                start = metrics.horizontalPadding,
                end = metrics.horizontalPadding,
                top = 6.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "profile_settings_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_profile_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.settings_profile_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 1. Name Edit Card
            item(key = "profile_settings_name") {
                StaggeredEntrance(index = 0) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FreshSectionLabel(title = stringResource(R.string.settings_profile_name_section))
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = namePalette.container,
                            border = BorderStroke(1.dp, namePalette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_settings_name_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = namePalette.badgeBg,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = namePalette.badgeIcon,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = namePalette.onContainer,
                                        maxLines = 2,
                                        softWrap = true,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("profile_settings_name_value")
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_profile_name_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = namePalette.onContainer.copy(alpha = 0.76f)
                                    )
                                }
                                Button(
                                    onClick = {
                                        draftName = profile.displayName
                                        showEditNameDialog = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("profile_settings_edit_name_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.dob_edit_cta),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. DOB Edit Section (reuses existing date picker & strict 5-change limit)
            item(key = "profile_settings_dob") {
                StaggeredEntrance(index = 1) {
                    ProfileDobSection(
                        profile = profile,
                        onSaveDob = onSaveDob,
                        onOpenBirthdayCelebration = onOpenBirthdayCelebration
                    )
                }
            }

            // 3. Profile Backup & Restore (Name & DOB)
            item(key = "profile_settings_backup") {
                StaggeredEntrance(index = 2) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FreshSectionLabel(title = stringResource(R.string.settings_section_privacy_backup))
                        FreshActionCard(
                            tone = BentoTone.SAGE_GREEN,
                            icon = Icons.Rounded.Shield,
                            title = stringResource(R.string.settings_profile_backup_title),
                            subtitle = stringResource(R.string.settings_profile_backup_subtitle),
                            circularIconBadge = true,
                            showChevron = false,
                            testTag = "profile_settings_backup_card"
                        ) { _ ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (metrics.isNarrowPhone) 0.dp else 56.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = { exportBackupLauncher.launch("faza_profile_backup.json") },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("profile_settings_backup_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.FileUpload,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.profile_backup_cta),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                softWrap = true,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("profile_settings_restore_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.FileDownload,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.dob_restore_cta),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                softWrap = true,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                val msg = backupFeedback
                                if (!msg.isNullOrBlank()) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (backupIsError) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Edit Profile Name") },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { if (it.length <= DobBackupPayload.MAX_DISPLAY_NAME_LENGTH) draftName = it },
                        label = { Text("Your Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_settings_name_text_field")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfileName(draftName)
                        showEditNameDialog = false
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("profile_settings_save_name_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditNameDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
