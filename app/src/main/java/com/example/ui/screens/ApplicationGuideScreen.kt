package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Pinch
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R

private enum class GuideCategory(val label: String) {
    ALL("All"),
    VIDEO_PLAYER("Video Player"),
    GESTURES("Gestures"),
    PHOTOS_TRANSFER("Photos & Transfer"),
    PRIVATE_VAULT("Private Vault"),
    AUDIO_EQ("Audio & EQ"),
    BOOKMARKS("Bookmarks"),
    MUSIC("Music"),
    TOOLS("Tools & Widgets"),
    SETTINGS("Settings")
}

private data class GuideTopic(
    val id: String,
    val title: String,
    val summary: String,
    val category: GuideCategory,
    val icon: ImageVector,
    val steps: List<String>,
    val proTip: String
)

private data class GestureQuickItem(
    val title: String,
    val action: String,
    val icon: ImageVector
)

private val QUICK_GESTURES = listOf(
    GestureQuickItem("Left Swipe", "Adjust screen brightness", Icons.Rounded.Brightness6),
    GestureQuickItem("Right Swipe", "Volume (optional 200% boost)", Icons.Rounded.VolumeUp),
    GestureQuickItem("Horizontal Swipe", "Precision timeline scrub", Icons.Rounded.Swipe),
    GestureQuickItem("Double-Tap Sides", "Jump -10s / +10s (stackable)", Icons.Rounded.TouchApp),
    GestureQuickItem("Tap & Swipe", "Adjust speed 0.5x–5.0x live", Icons.Rounded.Speed),
    GestureQuickItem("Long-Press Screen", "2x hold (swipe for speed)", Icons.Rounded.FastForward),
    GestureQuickItem("Pinch Screen", "Smooth zoom in / fit", Icons.Rounded.Pinch)
)

private val APP_GUIDE_TOPICS = listOf(
    GuideTopic(
        id = "getting_started",
        title = "Getting Started, Video Library & NEW Tags",
        summary = "Auto-scan folders, pin custom storage, and track newly modified videos with NEW tags",
        category = GuideCategory.VIDEO_PLAYER,
        icon = Icons.Rounded.FolderOpen,
        steps = listOf(
            "Grant video library permission on first launch to automatically scan all device video folders.",
            "Tap More Options (top-right slide bar) -> Add New Folder to pin any custom folder via Android Storage Access Framework.",
            "Tap Open File on Home or Open Video File in More Options to play any single video file directly.",
            "Folders and videos modified within your configured NEW tag period display a glowing NEW badge until you open them."
        ),
        proTip = "Customize the NEW tag period (such as 1, 3, 7, 14, or 30 days) anytime inside Setting -> General."
    ),
    GuideTopic(
        id = "continue_playing_button",
        title = "Floating Continue Playing Button",
        summary = "Resume your last video from its exact timestamp with one tap on Home",
        category = GuideCategory.VIDEO_PLAYER,
        icon = Icons.Rounded.PlayCircleOutline,
        steps = listOf(
            "Look for the compact circular FAZA icon button floating at the bottom-right corner of the Home screen.",
            "Tap it anytime to immediately resume your most recently played video from the exact position where you stopped.",
            "If a video is already playing or minimized in the floating mini-player, tapping the button reopens the Now Playing screen without creating a duplicate player.",
            "Your last playback position is saved locally on your device and preserved even after closing and reopening FAZA Player."
        ),
        proTip = "If you haven't watched a video yet, tapping the button displays a quick \"No recently played video\" notice."
    ),
    GuideTopic(
        id = "playback_gestures",
        title = "Video Controls, Speed Gesture & Quick Restart",
        summary = "Use Tap & Swipe speed control, Show Less/More top controls, 5s Restart pill, and PiP",
        category = GuideCategory.GESTURES,
        icon = Icons.Rounded.TouchApp,
        steps = listOf(
            "Tap the screen to toggle the playback HUD; tap Show More / Show Less in the top bar to expand or collapse quick controls on demand.",
            "Tap then swipe (or press-and-hold & swipe) anywhere on the video player to smoothly adjust playback speed from 0.5x up to 5.0x with live speed HUD feedback.",
            "When resuming a video or audio track past the beginning, a compact Restart pill appears for 5 seconds—tap it to jump straight back to 00:00:00.",
            "Use the player controls to cycle Fit / Fill / Zoom aspect ratios, launch the floating Picture-in-Picture mini-player, rotate orientation, or lock touches."
        ),
        proTip = "Enable or disable the Tap & Swipe Playback Speed Gesture anytime inside Setting -> Player UI & Break Studio -> Controls."
    ),
    GuideTopic(
        id = "photos_gallery",
        title = "Photos Gallery & Auto-Scan Folders",
        summary = "Browse all device photo folders automatically, pinch-to-zoom, and pin custom folders",
        category = GuideCategory.PHOTOS_TRANSFER,
        icon = Icons.Rounded.PhotoLibrary,
        steps = listOf(
            "Open More Options (top-right slide bar) -> Photos to launch the built-in Photos gallery.",
            "Grant photo access when prompted to automatically scan and organize all photo folders on your device into Folders and All Photos views.",
            "Use Add Folder to pin additional storage folders via Android Storage Access Framework, or Pick Photos to select individual images.",
            "Tap any photo for full-screen pinch-to-zoom viewing, file details, or one-tap sharing."
        ),
        proTip = "Switch grid density or search by photo or folder name right from the Photos top bar."
    ),
    GuideTopic(
        id = "faza_transfer",
        title = "FAZA TRANSFER — Fast Offline File Sharing",
        summary = "Send & receive videos, photos, installed apps (APKs), and files over local Wi-Fi or hotspot",
        category = GuideCategory.PHOTOS_TRANSFER,
        icon = Icons.Rounded.SwapHoriz,
        steps = listOf(
            "Open More Options (top-right slide bar) -> FAZA TRANSFER to share files offline without mobile data or cables.",
            "On the sending device, choose Videos, Photos, Apps (APKs), Audio, or Any Files and tap Start Local Server to generate a fast LAN link and QR code.",
            "Connect both devices to the same Wi-Fi network or mobile hotspot, then scan the QR code or enter the local transfer address on the receiving device.",
            "Download files at full local Wi-Fi speed directly to the receiving device—compatible with both FAZA Player and any web browser on Android, iOS, or PC."
        ),
        proTip = "FAZA TRANSFER works 100% locally on your private Wi-Fi or hotspot—zero internet bandwidth and zero cloud uploads."
    ),
    GuideTopic(
        id = "private_vault_policy",
        title = "Private Vault & Privacy Policy",
        summary = "Encrypt private videos, photos, audio & files with AES-256-GCM, PIN, biometrics, and recovery code",
        category = GuideCategory.PRIVATE_VAULT,
        icon = Icons.Rounded.Shield,
        steps = listOf(
            "Open Private Vault from the Slide Bar or Me tab and create a 4-digit PIN using the randomized anti-shoulder-surfing keypad.",
            "Save your one-time 8-character Recovery Code (XXXX-XXXX) in a safe place; enable Fingerprint / Face unlock anytime from the vault settings menu.",
            "Tap Add Files to move videos, photos, audio, or documents into AES-256-GCM encrypted app-private storage, hidden from public galleries and Recents previews.",
            "Tap Privacy & Policy on the lock screen, empty vault view, or top-right settings menu to review Private Vault's full offline security guarantees and uninstall warnings."
        ),
        proTip = "Private Vault has no cloud backup—always restore your locked files back to device storage before uninstalling FAZA Player or clearing app data."
    ),
    GuideTopic(
        id = "audio_equalizer",
        title = "Video Audio Equalizer & Optional Extra Volume",
        summary = "Shape sound with Bass Boost, Vocal, Cinema presets, and optional 200% volume boost",
        category = GuideCategory.AUDIO_EQ,
        icon = Icons.Rounded.Equalizer,
        steps = listOf(
            "While watching a video, tap the Equalizer icon in the player controls to open the live 5-band Audio Equalizer overlay.",
            "Pick an instant sound profile: Flat, Bass Boost, Vocal, Cinema, Night Mode, or Crisp Treble.",
            "Drag any of the 5 vertical frequency bands (60Hz to 14kHz) to create your own Custom sound curve, and adjust the Bass Boost slider (0%–100%).",
            "Enable Extra Volume optionally inside Setting -> Player UI & Break Studio -> Extra Volume to unlock the Extra Vol control and up to 200% swipe volume boost."
        ),
        proTip = "Your chosen Video Equalizer profile, custom band levels, and Extra Volume preference are saved automatically across sessions."
    ),
    GuideTopic(
        id = "subtitles_tracks",
        title = "Subtitles & Multi-Audio Tracks",
        summary = "Switch audio languages, customize subtitle styling, or load external .srt files",
        category = GuideCategory.AUDIO_EQ,
        icon = Icons.Rounded.ClosedCaption,
        steps = listOf(
            "Tap the CC icon in the player bar to turn subtitles On/Off, select embedded tracks, or pick a Subtitle Style (Transparent, Shadow, Cinema Yellow, Frosted Box, High Contrast).",
            "Tap Add Custom Subtitle inside the Subtitles panel to import external .srt, .vtt, or .ass subtitle files.",
            "Tap the Audio Note icon next to CC to switch between embedded audio language tracks in multi-audio MKV/MP4 files."
        ),
        proTip = "FAZA Player includes FFmpeg audio decoding for broad format support even when a device lacks hardware codecs."
    ),
    GuideTopic(
        id = "video_bookmarks",
        title = "Video Timestamp Bookmarks",
        summary = "Save exact moments with notes and jump straight back anytime",
        category = GuideCategory.BOOKMARKS,
        icon = Icons.Rounded.Bookmarks,
        steps = listOf(
            "In the video player, tap the Bookmark+ button for a one-tap instant save of the current timestamp.",
            "Tap the Bookmarks button next to it to save a timestamp with a custom note, view all saved marks for the video, or jump using Prev Mark / Next Mark.",
            "Saved timestamps appear as glowing tick markers directly along the video seek bar.",
            "Open More Options -> Video Bookmarks from the Home screen to search, edit, delete, or jump straight into any bookmarked moment across your library."
        ),
        proTip = "Great for long lectures, tutorials, movies, or favorite scenes you want to revisit with one tap."
    ),
    GuideTopic(
        id = "player_overlays",
        title = "Player UI & Custom Overlays Studio",
        summary = "Customize overlays, Playback Speed Gesture, optional Extra Volume, and playback controls",
        category = GuideCategory.SETTINGS,
        icon = Icons.Rounded.Tune,
        steps = listOf(
            "Open Setting -> Player UI & Break Studio (or More Options -> Player UI & Break Studio).",
            "Toggle and position permanent on-screen overlays: Now Playing title, Channel Icon & custom name/gradient/PNG logo, Running Time format, and Next Video preview.",
            "Use the Controls and Extra Volume sections to customize auto-hide timeout, double-tap seek, Tap & Swipe Playback Speed Gesture, and optional Extra Volume (up to 200%)."
        ),
        proTip = "You can upload your own transparent PNG icon for the Channel Badge right inside the Channel tab."
    ),
    GuideTopic(
        id = "auto_break_timer",
        title = "Automatic Break Timer",
        summary = "Protect your eyes with recurring rest reminders and notification controls",
        category = GuideCategory.SETTINGS,
        icon = Icons.Rounded.Timer,
        steps = listOf(
            "Open More Options -> Auto Break Timer (or Setting -> Player UI & Break Studio -> Break tab) to enable mindful viewing breaks.",
            "Choose Recurring Timer (e.g., every 20 minutes), Video Percentage (once), or Custom Timestamp (once).",
            "Set your preferred break countdown duration and decide whether playback auto-resumes when the timer finishes.",
            "Enable Break Notification Alerts to get Resume Now and Snooze +5m controls right in Android notifications."
        ),
        proTip = "You can also apply the same recurring break timer to background Local Music playback."
    ),
    GuideTopic(
        id = "local_online_music",
        title = "Offline Music Player & Quick Restart",
        summary = "Play device audio 100% offline with 5-band EQ, crossfade, playlists, sleep timer & 5s Restart",
        category = GuideCategory.MUSIC,
        icon = Icons.Rounded.LibraryMusic,
        steps = listOf(
            "Open More Options -> Music Player to launch the streamlined 100% offline Local Music Player for your device storage.",
            "Browse local audio by Songs, Albums, Folders, Playlists, or Recent tracks with instant search and sort options.",
            "When opening a playing track past the start, tap the 5-second Restart pill in the Audio Playing UI to jump straight back to 00:00:00.",
            "Open Music Settings inside Music Player to adjust the 5-band Music Equalizer, Bass Boost, Crossfade (0–12s), Skip Silence, and Sleep Timer."
        ),
        proTip = "Local Music continues playing cleanly in the background with lock-screen media notification controls and a Home Screen Widget."
    ),
    GuideTopic(
        id = "tools_utilities",
        title = "Built-in Tools, Utilities & Widgets",
        summary = "Multi-Calendar, Normal, EMI (with IRR), GST, and Age Calculators",
        category = GuideCategory.TOOLS,
        icon = Icons.Rounded.Calculate,
        steps = listOf(
            "Open More Options (top-right slide bar) and scroll to Tools & Utilities to launch any tool instantly.",
            "Use Calendar for English, Bangla & multi-calendar dates with holiday observances.",
            "Use Normal Calculator for everyday math, EMI Calculator for loan schedules & optional IRR, GST Calculator for Exclusive/Inclusive CGST/SGST/IGST splits, and Age Calculator for exact Y/M/D age & birthday countdowns.",
            "Tap the Widget pill next to Tools & Utilities to pin a quick-launch bar straight to your Android Home Screen."
        ),
        proTip = "Every calculator includes one-tap summary copy so you can share results easily."
    ),
    GuideTopic(
        id = "me_profile_stats",
        title = "Me Tab, Local Profile & Watch Stats",
        summary = "Customize your local profile and track your viewing activity privately",
        category = GuideCategory.SETTINGS,
        icon = Icons.Rounded.Person,
        steps = listOf(
            "Switch to the Me tab in the bottom navigation bar to view your personal dashboard.",
            "Tap Edit Profile to customize your display name or pick a local profile photo using Android Photo Picker.",
            "Track your watched videos count, discovered video folders, and total watch time — calculated purely on your device."
        ),
        proTip = "Your profile name, avatar, and watch stats stay 100% local on your phone with no account or sign-in required."
    ),
    GuideTopic(
        id = "dynamic_color_themes",
        title = "Dynamic Color Theme Picker & System Size",
        summary = "Customize primary accent colors with Material You, 8 presets, or Custom HSV sliders",
        category = GuideCategory.SETTINGS,
        icon = Icons.Rounded.Palette,
        steps = listOf(
            "Go to Setting -> Appearance to switch between Light, Dark, and System Default theme modes with a Live Theme Preview card.",
            "On Android 12+, toggle System Dynamic Color (Material You) to automatically match FAZA Player's accent palette to your device wallpaper.",
            "Pick from 8 curated Accent Presets (including FAZA Crimson, Electric Indigo, Emerald Pulse, Royal Violet, and Neon Magenta) or tap the rainbow Custom swatch.",
            "Inside the Custom Primary Color Studio, fine-tune Hue, Vibrancy, and Tone sliders, pick a Quick Shade, or tap Reset Default anytime."
        ),
        proTip = "FAZA Player uses Android's System Default typography scale, automatically adapting text sizes to your phone's System Font & Display Size settings."
    ),
    GuideTopic(
        id = "hw_decoder_controls",
        title = "Hardware & Software Video Decoding",
        summary = "Tune GPU hardware acceleration, software fallback, and display frame-rate matching",
        category = GuideCategory.SETTINGS,
        icon = Icons.Rounded.DeveloperBoard,
        steps = listOf(
            "Open Setting -> HW Settings to select Automatic, Hardware Decoding, or Software Decoding.",
            "Keep Automatic Software Fallback enabled so unsupported video profiles play smoothly without errors.",
            "Toggle Tunneled Video Playback and Match Display Frame Rate for smoother 1080p and 4K playback on compatible displays."
        ),
        proTip = "If an unusual video format stutters on your device, switching Decoder Mode to Software Decoding resolves most codec issues."
    ),
    GuideTopic(
        id = "github_updates_privacy",
        title = "Auto Updates, What's New, Privacy & License",
        summary = "Download official GitHub releases in-app and read Privacy Policy & Apache 2.0 License",
        category = GuideCategory.SETTINGS,
        icon = Icons.Rounded.SystemUpdate,
        steps = listOf(
            "FAZA Player automatically checks official GitHub releases on launch, network reconnect, and when returning to the app.",
            "When a newer release is published, tap Download Now in the Update Available popup to download the APK directly inside the app with live progress, then tap Open Downloads to install.",
            "After updating to a new version, What's New opens automatically once with the full changelog — and you can revisit it anytime in About & Update -> What's New.",
            "Inside About & Update, open Privacy & Policy to read the official policy in the built-in web viewer, or open License (Apache 2.0) to view the open-source license terms."
        ),
        proTip = "Tap Background during an in-app update download to keep watching videos while Android finishes downloading in the notification bar."
    ),
    GuideTopic(
        id = "support_upi_community",
        title = "Support New Updates via UPI & Contact",
        summary = "Help fund faster updates via UPI QR / ID or Buy Me A Coffee, and reach developer support",
        category = GuideCategory.SETTINGS,
        icon = Icons.Rounded.QrCode2,
        steps = listOf(
            "Open Setting -> About & Update and tap Support Updates via UPI to view the official Google Pay QR code and UPI ID (rajbirsinghrx-1@okaxis).",
            "Tap Copy UPI ID for one-tap clipboard copy, or tap Pay with UPI App to open Google Pay, PhonePe, Paytm, BHIM, or any installed UPI app directly.",
            "You can also support development globally through Buy Me A Coffee or reach out via Gmail, GitHub, Telegram, Instagram, and Facebook under Contact Us."
        ),
        proTip = "All support is 100% voluntary — FAZA Player remains completely ad-free and private for every user."
    )
)

@Composable
fun ApplicationGuideScreen(
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryName by rememberSaveable { mutableStateOf(GuideCategory.ALL.name) }
    var expandedTopicId by rememberSaveable { mutableStateOf<String?>(APP_GUIDE_TOPICS.first().id) }

    val selectedCategory = remember(selectedCategoryName) {
        GuideCategory.entries.firstOrNull { it.name == selectedCategoryName } ?: GuideCategory.ALL
    }

    val filteredTopics = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        APP_GUIDE_TOPICS.filter { topic ->
            val matchesCategory = selectedCategory == GuideCategory.ALL || topic.category == selectedCategory
            val matchesQuery = q.isEmpty() ||
                topic.title.lowercase().contains(q) ||
                topic.summary.lowercase().contains(q) ||
                topic.category.label.lowercase().contains(q) ||
                topic.proTip.lowercase().contains(q) ||
                topic.steps.any { it.lowercase().contains(q) }
            matchesCategory && matchesQuery
        }
    }

    val showGestureCheatSheet = searchQuery.isBlank() &&
        (selectedCategory == GuideCategory.ALL || selectedCategory == GuideCategory.GESTURES)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("guide_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_guide_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.app_guide_header_subtitle, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Search Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.app_guide_search_hint),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("guide_search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.app_guide_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .testTag("guide_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Category Filter Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(GuideCategory.entries, key = { it.name }) { category ->
                    val isSelected = selectedCategory == category
                    Surface(
                        onClick = { selectedCategoryName = category.name },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            }
                        ),
                        modifier = Modifier.testTag("guide_category_${category.name.lowercase()}")
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Guide Content List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showGestureCheatSheet) {
                    item(key = "gesture_cheat_sheet") {
                        GestureCheatSheetCard()
                    }
                }

                if (filteredTopics.isEmpty()) {
                    item(key = "guide_empty_state") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    text = stringResource(R.string.app_guide_no_results_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.app_guide_no_results_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                TextButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedCategoryName = GuideCategory.ALL.name
                                    },
                                    modifier = Modifier.testTag("guide_reset_filters_button")
                                ) {
                                    Text(stringResource(R.string.app_guide_reset_filters))
                                }
                            }
                        }
                    }
                } else {
                    items(filteredTopics, key = { it.id }) { topic ->
                        val isExpanded = expandedTopicId == topic.id || searchQuery.isNotBlank()
                        GuideTopicCard(
                            topic = topic,
                            expanded = isExpanded,
                            onToggleExpand = {
                                expandedTopicId = if (expandedTopicId == topic.id) null else topic.id
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun GestureCheatSheetCard() {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.app_guide_gestures_quick_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            QUICK_GESTURES.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { gesture ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = gesture.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = gesture.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = gesture.action,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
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
private fun GuideTopicCard(
    topic: GuideTopic,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "guide_chevron_${topic.id}"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (expanded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_topic_${topic.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = topic.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = topic.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = topic.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) 3 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(arrowRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    topic.steps.forEachIndexed { idx, stepText ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = stepText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Pro Tip Callout
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TipsAndUpdates,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = topic.proTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
