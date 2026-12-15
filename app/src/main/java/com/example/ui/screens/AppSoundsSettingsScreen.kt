package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.FazaUiSoundEngine
import com.example.audio.UiSoundCue
import com.example.data.model.AppSettings
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.expressiveGroupedItemShape
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.roundToInt

private data class SoundsVisualPalette(
    val isDark: Boolean,
    val background: Color,
    val heroTop: Color,
    val heroMid: Color,
    val heroBlob: Color,
    val pebbleFill: Color,
    val pebbleIcon: Color,
    val sectionLabel: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val iconCircleBg: Color,
    val iconTint: Color,
    val titleText: Color,
    val subtitleText: Color,
    val switchCheckedTrack: Color,
    val switchCheckedThumb: Color,
    val switchCheckedIcon: Color,
    val switchUncheckedTrack: Color,
    val switchUncheckedThumb: Color,
    val sliderActiveTrack: Color,
    val sliderInactiveTrack: Color,
    val sliderActiveDot: Color,
    val sliderInactiveDot: Color,
    val sliderHandle: Color,
    val percentText: Color
)

@Composable
private fun rememberSoundsPalette(): SoundsVisualPalette {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(isDark) {
        if (isDark) {
            SoundsVisualPalette(
                isDark = true,
                background = Color(0xFF0C0C12),
                heroTop = Color(0xFF3E1959),
                heroMid = Color(0xFF1A1026),
                heroBlob = Color(0xFF6B2FA0).copy(alpha = 0.28f),
                pebbleFill = Color(0xFF532875).copy(alpha = 0.78f),
                pebbleIcon = Color(0xFFF0D4FF),
                sectionLabel = Color(0xFFDDB6FF),
                cardSurface = Color(0xFF15151E),
                cardBorder = Color(0xFF2E2940).copy(alpha = 0.80f),
                iconCircleBg = Color(0xFF42215E),
                iconTint = Color(0xFFEAC8FF),
                titleText = Color(0xFFF3F3F8),
                subtitleText = Color(0xFFA3A2B7),
                switchCheckedTrack = Color(0xFFD5A8FF),
                switchCheckedThumb = Color(0xFF351454),
                switchCheckedIcon = Color(0xFFF6E8FF),
                switchUncheckedTrack = Color(0xFF2D2B3A),
                switchUncheckedThumb = Color(0xFF9390A6),
                sliderActiveTrack = Color(0xFFD5A8FF),
                sliderInactiveTrack = Color(0xFF262435),
                sliderActiveDot = Color(0xFF351454),
                sliderInactiveDot = Color(0xFF6D6982),
                sliderHandle = Color(0xFFE4C6FF),
                percentText = Color(0xFFDDB6FF)
            )
        } else {
            SoundsVisualPalette(
                isDark = false,
                background = Color(0xFFF6F6FB),
                heroTop = Color(0xFFEDE0FA),
                heroMid = Color(0xFFF4ECFB),
                heroBlob = Color(0xFFCFA5EE).copy(alpha = 0.34f),
                pebbleFill = Color(0xFFE4CAF7),
                pebbleIcon = Color(0xFF63208A),
                sectionLabel = Color(0xFF6F249C),
                cardSurface = Color(0xFFFFFFFF),
                cardBorder = Color(0xFFE3DDF0),
                iconCircleBg = Color(0xFFF2E2FC),
                iconTint = Color(0xFF6F249C),
                titleText = Color(0xFF151520),
                subtitleText = Color(0xFF5A596D),
                switchCheckedTrack = Color(0xFF6F249C),
                switchCheckedThumb = Color(0xFFFFFFFF),
                switchCheckedIcon = Color(0xFF5A1A82),
                switchUncheckedTrack = Color(0xFFE2DFEE),
                switchUncheckedThumb = Color(0xFF77748A),
                sliderActiveTrack = Color(0xFF6F249C),
                sliderInactiveTrack = Color(0xFFE8E2F3),
                sliderActiveDot = Color(0xFFF3E6FF),
                sliderInactiveDot = Color(0xFF9B93B0),
                sliderHandle = Color(0xFF5A1A82),
                percentText = Color(0xFF6F249C)
            )
        }
    }
}

@Composable
fun AppSoundsSettingsScreen(
    settings: AppSettings,
    onSetSoundEffectsEnabled: (Boolean) -> Unit,
    onSetMuteInSilentAndDnd: (Boolean) -> Unit,
    onSetSoundEffectsVolume: (Float) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val palette = rememberSoundsPalette()
    var sliderVolume by remember(settings.soundEffectsVolume) {
        mutableFloatStateOf(settings.soundEffectsVolume.coerceIn(0f, 1f))
    }
    var lastSpokenStep by remember {
        mutableIntStateOf((settings.soundEffectsVolume * 10f).roundToInt())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 32.dp)
        ) {
            // Expressive Gradient Hero Header with Ambient Organic Blob & Pebble Emblem
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.heroTop,
                                palette.heroMid,
                                palette.background
                            )
                        )
                    )
                    .statusBarsPadding()
            ) {
                // Soft ambient organic blob on the right side (matches reference mockup)
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                ) {
                    val w = size.width
                    val h = size.height
                    val blobPath = Path().apply {
                        moveTo(w * 0.62f, -h * 0.10f)
                        cubicTo(
                            w * 0.42f, h * 0.16f,
                            w * 0.45f, h * 0.68f,
                            w * 0.72f, h * 0.86f
                        )
                        cubicTo(
                            w * 0.90f, h * 0.98f,
                            w * 1.12f, h * 0.84f,
                            w * 1.12f, h * 0.45f
                        )
                        lineTo(w * 1.12f, -h * 0.10f)
                        close()
                    }
                    drawPath(path = blobPath, color = palette.heroBlob)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 10.dp, bottom = 28.dp)
                ) {
                    // Subtle Back Pill
                    Surface(
                        shape = CircleShape,
                        color = palette.pebbleFill.copy(alpha = 0.55f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        IconButton(
                            onClick = {
                                FazaUiSoundEngine.play(context, settings, UiSoundCue.TAP)
                                onBack()
                            },
                            modifier = Modifier.testTag("app_sounds_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = palette.titleText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Organic Pebble Squircle Music Note Badge
                    Box(
                        modifier = Modifier.size(76.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val pebble = Path().apply {
                                moveTo(w * 0.52f, h * 0.04f)
                                cubicTo(w * 0.88f, h * 0.02f, w * 0.99f, h * 0.30f, w * 0.94f, h * 0.58f)
                                cubicTo(w * 0.88f, h * 0.86f, w * 0.62f, h * 0.99f, w * 0.34f, h * 0.94f)
                                cubicTo(w * 0.06f, h * 0.88f, w * 0.01f, h * 0.56f, w * 0.10f, h * 0.30f)
                                cubicTo(w * 0.18f, h * 0.08f, w * 0.34f, h * 0.05f, w * 0.52f, h * 0.04f)
                                close()
                            }
                            drawPath(path = pebble, color = palette.pebbleFill)
                        }
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = palette.pebbleIcon,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = stringResource(R.string.app_setting_sounds_title),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 38.sp,
                        letterSpacing = (-0.5).sp,
                        color = palette.titleText
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.app_setting_sounds_subtitle),
                        fontFamily = OutfitFontFamily,
                        fontSize = 15.sp,
                        color = palette.subtitleText
                    )
                }
            }

            // Section Title ("Sound effects")
            Text(
                text = stringResource(R.string.app_sounds_section_effects),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = palette.sectionLabel,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .padding(top = 6.dp, bottom = 12.dp)
            )

            // Material 3 Expressive Segmented Stacked Cards (3dp gaps, outer 26dp / inner 6dp radii)
            StaggeredEntrance(index = 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    // Card 1: Sound effects toggle
                    SoundsExpressiveToggleCard(
                        shape = expressiveGroupedItemShape(index = 0, totalCount = 3),
                        icon = Icons.Rounded.MusicNote,
                        title = stringResource(R.string.app_sounds_effects_title),
                        subtitle = stringResource(R.string.app_sounds_effects_subtitle),
                        checked = settings.soundEffectsEnabled,
                        enabled = true,
                        palette = palette,
                        testTag = "app_sounds_effects_toggle",
                        onCheckedChange = { enabled ->
                            onSetSoundEffectsEnabled(enabled)
                            if (enabled) {
                                FazaUiSoundEngine.play(
                                    context = context,
                                    enabled = true,
                                    muteInSilentOrDnd = settings.muteSoundEffectsInSilentOrDnd,
                                    volume = sliderVolume,
                                    cue = UiSoundCue.TOGGLE_ON
                                )
                            }
                        }
                    )

                    // Card 2: Mute in silent and Do Not Disturb
                    SoundsExpressiveToggleCard(
                        shape = expressiveGroupedItemShape(index = 1, totalCount = 3),
                        icon = Icons.Rounded.NotificationsOff,
                        title = stringResource(R.string.app_sounds_mute_dnd_title),
                        subtitle = stringResource(R.string.app_sounds_mute_dnd_subtitle),
                        checked = settings.muteSoundEffectsInSilentOrDnd,
                        enabled = settings.soundEffectsEnabled,
                        palette = palette,
                        testTag = "app_sounds_mute_dnd_toggle",
                        onCheckedChange = { mute ->
                            onSetMuteInSilentAndDnd(mute)
                            FazaUiSoundEngine.play(
                                context = context,
                                enabled = settings.soundEffectsEnabled,
                                muteInSilentOrDnd = mute,
                                volume = sliderVolume,
                                cue = if (mute) UiSoundCue.TOGGLE_ON else UiSoundCue.TOGGLE_OFF
                            )
                        }
                    )

                    // Card 3: Volume with Expressive Dotted Track Slider
                    Surface(
                        shape = expressiveGroupedItemShape(index = 2, totalCount = 3),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                    val contentAlpha = if (settings.soundEffectsEnabled) 1f else 0.48f
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(contentAlpha)
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(palette.iconCircleBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = palette.iconTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.app_sounds_volume_title),
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 17.sp,
                                    color = palette.titleText
                                )
                                Text(
                                    text = stringResource(R.string.app_sounds_volume_subtitle),
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp,
                                    color = palette.subtitleText
                                )
                            }

                            Text(
                                text = "${(sliderVolume * 100f).roundToInt()}%",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = palette.percentText,
                                modifier = Modifier.testTag("app_sounds_volume_percent")
                            )
                        }

                        // Expressive Dotted Pill Slider + Vertical Handle Bar
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExpressiveDottedVolumeSlider(
                                value = sliderVolume,
                                enabled = settings.soundEffectsEnabled,
                                palette = palette,
                                onValueChange = { updated ->
                                    sliderVolume = updated
                                    val step = (updated * 10f).roundToInt()
                                    if (step != lastSpokenStep) {
                                        lastSpokenStep = step
                                        FazaUiSoundEngine.play(
                                            context = context,
                                            enabled = settings.soundEffectsEnabled,
                                            muteInSilentOrDnd = settings.muteSoundEffectsInSilentOrDnd,
                                            volume = updated,
                                            cue = UiSoundCue.TICK
                                        )
                                    }
                                },
                                onValueChangeFinished = { finalVol ->
                                    onSetSoundEffectsVolume(finalVol)
                                    FazaUiSoundEngine.play(
                                        context = context,
                                        enabled = settings.soundEffectsEnabled,
                                        muteInSilentOrDnd = settings.muteSoundEffectsInSilentOrDnd,
                                        volume = finalVol,
                                        cue = UiSoundCue.TOGGLE_ON
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_sounds_volume_slider")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.app_sounds_volume_muted),
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 13.sp,
                                    color = palette.subtitleText
                                )
                                Text(
                                    text = stringResource(R.string.app_sounds_volume_loud),
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 13.sp,
                                    color = palette.subtitleText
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

@Composable
private fun SoundsExpressiveToggleCard(
    shape: RoundedCornerShape,
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    palette: SoundsVisualPalette,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = shape,
        color = palette.cardSurface,
        border = BorderStroke(1.dp, palette.cardBorder),
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 82.dp)
                .alpha(if (enabled) 1f else 0.48f)
                .clickable(enabled = enabled, role = Role.Switch) {
                    onCheckedChange(!checked)
                }
                .padding(horizontal = 18.dp, vertical = 18.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(palette.iconCircleBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    color = palette.titleText
                )
                Text(
                    text = subtitle,
                    fontFamily = OutfitFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    color = palette.subtitleText
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = if (enabled) onCheckedChange else null,
                enabled = enabled,
                thumbContent = if (checked) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.switchCheckedIcon,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    null
                },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = palette.switchCheckedTrack,
                    checkedThumbColor = palette.switchCheckedThumb,
                    checkedBorderColor = Color.Transparent,
                    uncheckedTrackColor = palette.switchUncheckedTrack,
                    uncheckedThumbColor = palette.switchUncheckedThumb,
                    uncheckedBorderColor = Color.Transparent,
                    disabledCheckedTrackColor = palette.switchCheckedTrack,
                    disabledCheckedThumbColor = palette.switchCheckedThumb,
                    disabledUncheckedTrackColor = palette.switchUncheckedTrack,
                    disabledUncheckedThumbColor = palette.switchUncheckedThumb
                )
            )
        }
    }
}

@Composable
private fun ExpressiveDottedVolumeSlider(
    value: Float,
    enabled: Boolean,
    palette: SoundsVisualPalette,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = value.coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sound_volume_fraction"
    )
    var latestDragValue by remember { mutableFloatStateOf(clamped) }

    Box(
        modifier = modifier
            .height(48.dp)
            .semantics {
                contentDescription = "Sound effects volume ${(clamped * 100f).roundToInt()} percent"
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val usableW = (size.width - 16.dp.toPx()).coerceAtLeast(1f)
                    val newVal = ((offset.x - 8.dp.toPx()) / usableW).coerceIn(0f, 1f)
                    val snapped = (newVal * 20f).roundToInt() / 20f
                    latestDragValue = snapped
                    onValueChange(snapped)
                    onValueChangeFinished(snapped)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        val usableW = (size.width - 16.dp.toPx()).coerceAtLeast(1f)
                        val newVal = ((start.x - 8.dp.toPx()) / usableW).coerceIn(0f, 1f)
                        latestDragValue = newVal
                        onValueChange(newVal)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val usableW = (size.width - 16.dp.toPx()).coerceAtLeast(1f)
                        val newVal = ((change.position.x - 8.dp.toPx()) / usableW).coerceIn(0f, 1f)
                        latestDragValue = newVal
                        onValueChange(newVal)
                    },
                    onDragEnd = {
                        val snapped = (latestDragValue * 20f).roundToInt() / 20f
                        onValueChange(snapped)
                        onValueChangeFinished(snapped)
                    },
                    onDragCancel = {
                        onValueChangeFinished(latestDragValue)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cy = h / 2f

            val trackHeight = 16.dp.toPx()
            val handleWidth = 4.5.dp.toPx()
            val handleHeight = 36.dp.toPx()
            val handleGap = 7.dp.toPx()
            val sideInset = handleWidth / 2f + 2.dp.toPx()
            val usableW = (w - sideInset * 2f).coerceAtLeast(1f)
            val handleX = sideInset + usableW * animatedFraction

            val activeRight = (handleX - handleGap).coerceAtLeast(sideInset)
            val inactiveLeft = (handleX + handleGap).coerceAtMost(w - sideInset)
            val trackTop = cy - trackHeight / 2f
            val activeRadius = trackHeight / 2f

            // Active thick pill track (left of handle)
            if (activeRight > sideInset + 4.dp.toPx()) {
                drawRoundRect(
                    color = palette.sliderActiveTrack,
                    topLeft = Offset(sideInset, trackTop),
                    size = Size(activeRight - sideInset, trackHeight),
                    cornerRadius = CornerRadius(activeRadius, activeRadius)
                )
            }

            // Inactive thick pill track (right of handle)
            if (w - sideInset - inactiveLeft > 4.dp.toPx()) {
                drawRoundRect(
                    color = palette.sliderInactiveTrack,
                    topLeft = Offset(inactiveLeft, trackTop),
                    size = Size((w - sideInset) - inactiveLeft, trackHeight),
                    cornerRadius = CornerRadius(activeRadius, activeRadius)
                )
            }

            // Evenly spaced expressive tick dots along the track (21 steps: 0%..100%)
            val dotCount = 21
            val dotRadius = 2.1.dp.toPx()
            val dotStart = sideInset + 10.dp.toPx()
            val dotEnd = w - sideInset - 10.dp.toPx()
            val dotSpan = (dotEnd - dotStart).coerceAtLeast(1f)
            for (i in 0 until dotCount) {
                val dotX = dotStart + (dotSpan * i / (dotCount - 1))
                // Skip dots obscured by the handle gap
                if (dotX in (handleX - handleGap - 3.dp.toPx())..(handleX + handleGap + 3.dp.toPx())) {
                    continue
                }
                val isActive = dotX < handleX
                drawCircle(
                    color = if (isActive) palette.sliderActiveDot else palette.sliderInactiveDot,
                    radius = dotRadius,
                    center = Offset(dotX, cy)
                )
            }

            // Expressive vertical pill handle
            drawRoundRect(
                color = palette.sliderHandle,
                topLeft = Offset(handleX - handleWidth / 2f, cy - handleHeight / 2f),
                size = Size(handleWidth, handleHeight),
                cornerRadius = CornerRadius(handleWidth / 2f, handleWidth / 2f)
            )
        }
    }
}
