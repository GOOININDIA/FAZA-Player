package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.MaterialYouEmojiTone
import com.example.data.model.UserProfile
import com.example.ui.components.BentoOrganicShape
import com.example.ui.components.BentoTone
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.ExpressiveBentoCard
import com.example.ui.components.FAZA_CRAZY_MATERIAL_YOU_EMOJIS
import com.example.ui.components.FazaCrazyLabelBadge
import com.example.ui.components.FazaCrazyProfileAvatar
import com.example.ui.components.FreshActionCard
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.MaterialYouProfileEmojiArtwork
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.TopRightSlideBarButton
import com.example.ui.components.formatDuration
import com.example.ui.components.rememberBentoPalette
import com.example.ui.components.rememberMaterialYouEmojiColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveStatusGreen
import com.example.ui.theme.OutfitFontFamily
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeScreen(
    profile: UserProfile,
    watchedCount: Int,
    folderCount: Int,
    totalWatchedMs: Long,
    onSaveProfileName: (String) -> Unit,
    onSelectProfilePhoto: (Uri) -> Unit,
    onRemoveProfilePhoto: () -> Unit,
    onSelectProfileEmoji: (String) -> Unit,
    onSelectProfileEmojiTone: (MaterialYouEmojiTone) -> Unit,
    onOpenSlideBar: (() -> Unit)? = null,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 110.dp)
) {
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showPhotoOptionsSheet by remember { mutableStateOf(false) }
    var draftName by remember(profile.displayName) { mutableStateOf(profile.displayName) }

    val hasCustomPhoto = remember(profile.avatarPath) {
        profile.avatarPath
            ?.takeIf { it.isNotBlank() }
            ?.let { File(it) }
            ?.let { it.exists() && it.length() > 0L }
            ?: false
    }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSelectProfilePhoto(uri)
        }
    }

    val launchPhotoPicker: () -> Unit = {
        runCatching {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    val heroPalette = rememberBentoPalette(BentoTone.SKY_BLUE)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        ExpressiveAmbientHeaderBackdrop(
            tone = BentoTone.SKY_BLUE,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 24.dp,
                bottom = bottomContentPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "me_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "My Profile",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Local stats & personal customization",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (onOpenSlideBar != null) {
                        TopRightSlideBarButton(
                            onClick = onOpenSlideBar,
                            testTag = "profile_slide_bar_button"
                        )
                    }
                }
            }

            // Optional FAZA CRAZY Material You Emoji / Profile Photo Hero Card
            item(key = "profile_hero") {
                StaggeredEntrance(index = 0) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = heroPalette.container,
                        border = BorderStroke(1.dp, heroPalette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = heroPalette.watermark,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(156.dp)
                                .offset(x = 24.dp, y = 26.dp)
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Stylish Circular FAZA CRAZY Material You Emoji / Photo Avatar
                            Box(
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(CircleShape)
                                    .testTag("profile_avatar_picker")
                                    .clickable { showPhotoOptionsSheet = true },
                                contentAlignment = Alignment.Center
                            ) {
                                FazaCrazyProfileAvatar(
                                    avatarPath = profile.avatarPath,
                                    avatarEmoji = profile.avatarEmoji,
                                    avatarEmojiTone = profile.avatarEmojiTone,
                                    size = 108.dp,
                                    borderWidth = 3.dp,
                                    contentDescription = stringResource(R.string.profile_faza_crazy_avatar_desc)
                                )

                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 2.dp, bottom = 2.dp)
                                        .size(34.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    border = BorderStroke(
                                        width = 2.dp,
                                        color = heroPalette.container
                                    ),
                                    shadowElevation = 4.dp
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEmotions,
                                            contentDescription = stringResource(R.string.profile_faza_crazy_edit_desc),
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // FAZA CRAZY Identity Label
                            FazaCrazyLabelBadge(
                                modifier = Modifier.testTag("profile_faza_crazy_label")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Editable Profile Display Name
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = profile.displayName,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = heroPalette.onContainer,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = {
                                        draftName = profile.displayName
                                        showEditNameDialog = true
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("edit_profile_name_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit Name",
                                        tint = heroPalette.badgeIcon,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Action Pills: Material You Emoji + Choose / Change / Remove Photo
                            AnimatedContent(
                                targetState = hasCustomPhoto,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(220))
                                        .togetherWith(fadeOut(animationSpec = tween(160)))
                                },
                                label = "profile_photo_actions_transition"
                            ) { customPhotoActive ->
                                if (!customPhotoActive) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ProfilePhotoActionPill(
                                            label = stringResource(R.string.profile_edit_emoji),
                                            icon = Icons.Rounded.EmojiEmotions,
                                            containerColor = heroPalette.pillBg,
                                            contentColor = heroPalette.pillText,
                                            borderColor = Color.Transparent,
                                            onClick = { showPhotoOptionsSheet = true },
                                            testTag = "profile_edit_emoji_button"
                                        )
                                        ProfilePhotoActionPill(
                                            label = stringResource(R.string.profile_choose_photo),
                                            icon = Icons.Rounded.AddPhotoAlternate,
                                            containerColor = heroPalette.badgeBg,
                                            contentColor = heroPalette.onContainer,
                                            borderColor = heroPalette.border,
                                            onClick = launchPhotoPicker,
                                            testTag = "profile_choose_photo_button"
                                        )
                                    }
                                } else {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ProfilePhotoActionPill(
                                            label = stringResource(R.string.profile_change_photo),
                                            icon = Icons.Rounded.PhotoLibrary,
                                            containerColor = heroPalette.pillBg,
                                            contentColor = heroPalette.pillText,
                                            borderColor = Color.Transparent,
                                            onClick = launchPhotoPicker,
                                            testTag = "profile_change_photo_button"
                                        )
                                        ProfilePhotoActionPill(
                                            label = stringResource(R.string.profile_remove_photo),
                                            icon = Icons.Rounded.DeleteOutline,
                                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.28f),
                                            onClick = onRemoveProfilePhoto,
                                            testTag = "profile_remove_photo_button"
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = heroPalette.badgeBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(LiveStatusGreen)
                                    )
                                    Text(
                                        text = "On-device profile • No account required",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = heroPalette.onContainer,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }

            // Library Overview Bento Stats Grid
            item(key = "local_stats") {
                StaggeredEntrance(index = 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FreshSectionLabel(title = "Library Overview")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Tall Left Card: Total Play Time (Lavender)
                        ExpressiveBentoCard(
                            tone = BentoTone.LAVENDER,
                            organicShape = BentoOrganicShape.SCALLOP_FLOWER,
                            icon = Icons.Rounded.Schedule,
                            title = "Play Time",
                            subtitle = "Total local playback",
                            watermarkSize = 140.dp,
                            watermarkOffsetX = 24.dp,
                            watermarkOffsetY = 26.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(276.dp)
                        ) { palette ->
                            Text(
                                text = formatDuration(totalWatchedMs),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.onContainer
                            )
                        }

                        // Stacked Right Cards: Watched + Folders
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExpressiveBentoCard(
                                tone = BentoTone.MINT_TEAL,
                                organicShape = BentoOrganicShape.CLOUD_CLOVER,
                                icon = Icons.Rounded.PlayCircle,
                                title = "$watchedCount",
                                subtitle = if (watchedCount == 1) "Video watched" else "Videos watched",
                                watermarkSize = 112.dp,
                                watermarkOffsetX = 20.dp,
                                watermarkOffsetY = 20.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                            )

                            ExpressiveBentoCard(
                                tone = BentoTone.WARM_PEACH,
                                organicShape = BentoOrganicShape.SOFT_HEXAGON,
                                icon = Icons.Rounded.Folder,
                                title = "$folderCount",
                                subtitle = if (folderCount == 1) "Video folder" else "Video folders",
                                watermarkSize = 112.dp,
                                watermarkOffsetX = 20.dp,
                                watermarkOffsetY = 20.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                            )
                        }
                    }
                }
                }
            }

            // Fresh & Clean Privacy Assurance Card
            item(key = "me_privacy_card") {
                StaggeredEntrance(index = 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FreshSectionLabel(title = "Privacy & Security")
                        FreshActionCard(
                            tone = BentoTone.SAGE_GREEN,
                            icon = Icons.Rounded.Shield,
                            title = "Private by Design",
                            subtitle = "Your name, avatar, watch history & bookmarks never leave this device.",
                            circularIconBadge = true,
                            showChevron = false
                        )
                    }
                }
            }
        }
    }

    if (showPhotoOptionsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPhotoOptionsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Avatar Preview Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FazaCrazyProfileAvatar(
                        avatarPath = profile.avatarPath,
                        avatarEmoji = profile.avatarEmoji,
                        avatarEmojiTone = profile.avatarEmojiTone,
                        size = 62.dp,
                        borderWidth = 2.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.profile_photo_sheet_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.profile_photo_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )

                // Material You Tone Swatches
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.profile_emoji_tone_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MaterialYouEmojiTone.entries.forEach { tone ->
                            val swatchColors = rememberMaterialYouEmojiColors(tone)
                            val isSelected = !hasCustomPhoto && profile.avatarEmojiTone == tone
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .testTag("emoji_tone_${tone.name.lowercase()}")
                                    .clickable { onSelectProfileEmojiTone(tone) },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = swatchColors.containerStart,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            swatchColors.ringStart.copy(alpha = 0.45f)
                                        }
                                    ),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = tone.label,
                                                tint = swatchColors.ringStart,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchColors.swatchFill)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Material You Emoji Grid (4 x 4)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.profile_emoji_section_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val activeColors = rememberMaterialYouEmojiColors(profile.avatarEmojiTone)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FAZA_CRAZY_MATERIAL_YOU_EMOJIS.chunked(4).forEachIndexed { rowIdx, rowEmojis ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowEmojis.forEachIndexed { colIdx, emoji ->
                                    val isSelected = !hasCustomPhoto && profile.avatarEmoji == emoji
                                    Surface(
                                        onClick = { onSelectProfileEmoji(emoji) },
                                        shape = RoundedCornerShape(20.dp),
                                        color = if (isSelected) {
                                            activeColors.containerStart
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLowest
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) {
                                                activeColors.ringStart
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(60.dp)
                                            .testTag("emoji_option_${rowIdx * 4 + colIdx}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            MaterialYouProfileEmojiArtwork(
                                                emojiKey = emoji,
                                                colors = activeColors,
                                                size = 38.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )

                // Optional Device Photo Section
                Text(
                    text = stringResource(R.string.profile_device_photo_section_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!hasCustomPhoto) {
                    PhotoSheetOptionRow(
                        title = stringResource(R.string.profile_choose_photo),
                        subtitle = stringResource(R.string.profile_photo_choose_subtitle),
                        icon = Icons.Rounded.AddPhotoAlternate,
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        onClick = {
                            showPhotoOptionsSheet = false
                            launchPhotoPicker()
                        },
                        testTag = "sheet_choose_photo_option"
                    )
                } else {
                    PhotoSheetOptionRow(
                        title = stringResource(R.string.profile_change_photo),
                        subtitle = stringResource(R.string.profile_photo_change_subtitle),
                        icon = Icons.Rounded.PhotoLibrary,
                        iconTint = MaterialTheme.colorScheme.primary,
                        iconBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        onClick = {
                            showPhotoOptionsSheet = false
                            launchPhotoPicker()
                        },
                        testTag = "sheet_change_photo_option"
                    )
                    PhotoSheetOptionRow(
                        title = stringResource(R.string.profile_remove_photo),
                        subtitle = stringResource(R.string.profile_photo_remove_subtitle),
                        icon = Icons.Rounded.DeleteOutline,
                        iconTint = MaterialTheme.colorScheme.error,
                        iconBg = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        titleColor = MaterialTheme.colorScheme.error,
                        onClick = {
                            showPhotoOptionsSheet = false
                            onRemoveProfilePhoto()
                        },
                        testTag = "sheet_remove_photo_option"
                    )
                }
            }
        }
    }

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Edit Profile Name") },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { if (it.length <= 36) draftName = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_text_field")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfileName(draftName)
                        showEditNameDialog = false
                    },
                    modifier = Modifier.testTag("save_profile_name_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProfilePhotoActionPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = if (borderColor != Color.Transparent) BorderStroke(1.dp, borderColor) else null,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun PhotoSheetOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    testTag: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconBg,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
