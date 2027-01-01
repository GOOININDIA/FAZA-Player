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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Pinch
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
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
import com.example.ui.components.TabPopUpContent
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.tabPopScale

private enum class GuideCategory(val label: String) {
    ALL("All"),
    FAZA_AI("FAZA Ai"),
    VIDEO_PLAYER("Video Player"),
    GESTURES("Gestures"),
    PHOTOS("Photos & Resize"),
    DOCUMENTS("FAZA Doc"),
    PRIVATE_VAULT("Private Vault"),
    AUDIO_EQ("Audio & EQ"),
    TOOLS("Tools & Widgets"),
    PROFILE("Profile & DOB"),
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
    GestureQuickItem("Right Swipe", "Volume (optional 200% boost)", Icons.AutoMirrored.Rounded.VolumeUp),
    GestureQuickItem("Horizontal Swipe", "Precision timeline scrub", Icons.Rounded.Swipe),
    GestureQuickItem("Single Tap", "Show / hide Playing UI & bar", Icons.Rounded.TouchApp),
    GestureQuickItem("Double-Tap Sides", "Jump -10s / +10s (stackable)", Icons.Rounded.TouchApp),
    GestureQuickItem("Double-Tap Center", "Play / Pause (or reset zoom)", Icons.Rounded.PlayCircleOutline),
    GestureQuickItem("Tap & Swipe", "Adjust speed 0.5x–5.0x live", Icons.Rounded.Speed),
    GestureQuickItem("Long-Press Screen", "2x hold (swipe for speed)", Icons.Rounded.FastForward),
    GestureQuickItem("Pinch Screen", "Zoom 100%–300% + live % HUD", Icons.Rounded.Pinch)
)

private val APP_GUIDE_TOPICS = listOf(
    GuideTopic(
        id = "faza_ai_assistant",
        title = "FAZA Ai — Iridescent Cloud Assistant (BYOK)",
        summary = "Bring your own ChatGPT, Gemini, Claude, or Custom API key stored AES-256 encrypted locally on-device",
        category = GuideCategory.FAZA_AI,
        icon = Icons.Rounded.AutoAwesome,
        steps = listOf(
            "Open the Work tab and tap the FAZA Ai card featuring the animated iridescent cloud emblem to open the provider setup sheet.",
            "Choose your AI provider — ChatGPT (OpenAI), Gemini (Google), Claude (Anthropic), or any Custom OpenAI-compatible API — enter your personal API key (and optional base URL or model ID), and save.",
            "Your API key is encrypted strictly on-device using Android Keystore AES-256-GCM and sent directly over HTTPS only to the provider you selected — zero Firebase SDKs and zero developer proxy servers.",
            "Start chatting with real-time SSE streaming, switch capability modes (General, Creative, Coding, Research, Ideas, Productivity), stop or retry generation, copy responses, manage local conversation history, or expand to full-screen studio view."
        ),
        proTip = "Remove, replace, or switch your configured AI provider and API key anytime from the settings icon inside FAZA Ai."
    ),
    GuideTopic(
        id = "getting_started",
        title = "Getting Started, Quick Search & NEW Tags",
        summary = "Auto-scan folders, filter videos instantly with Quick Folder Search, and track NEW items",
        category = GuideCategory.VIDEO_PLAYER,
        icon = Icons.Rounded.FolderOpen,
        steps = listOf(
            "Grant video library permission on first launch to scan device video folders with the Material You scalloped Emoji Scan screen.",
            "Use the Quick Search bar inside Home folders or inside any opened video folder to filter folders and video files instantly by name.",
            "Tap More Options (top-right slide bar) -> Add New Folder to pin any custom folder via Android Storage Access Framework, or Open File to play a single video directly.",
            "Folders and videos modified within your configured NEW tag period display a glowing NEW badge until you open them."
        ),
        proTip = "Customize the NEW tag period (1, 3, 7, 14, or 30 days) anytime inside Setting -> General."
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
        title = "Playing UI, Pinch-to-Zoom % & Speed Gesture",
        summary = "100%–300% pinch zoom, Tap-to-Hide Playing UI, 0.5x–5x speed, Lock, Rotate & 5s Restart",
        category = GuideCategory.GESTURES,
        icon = Icons.Rounded.TouchApp,
        steps = listOf(
            "Pinch anywhere on the video with two fingers to smoothly zoom between 100% and 300% and pan around with live percentage HUD feedback; double-tap center or tap Reset to return to 100%.",
            "Single-tap reveals controls; enable optional Tap to Hide Playing UI in Player UI Studio to dismiss transparent controls immediately (with an optional toggle to hide landscape overlays too).",
            "Double-tap left/right thirds for stackable ±10s seek, double-tap center to Play/Pause, tap then swipe (or long-press & swipe) for 0.5x–5.0x speed, and tap the 5s Restart pill when resuming to jump to 00:00:00.",
            "Use Show More / Show Less in the transparent top bar to access Aspect Mode (Fit / Fill / Zoom), PiP, Rotate, Screen Lock, Audio Tracks, Subtitles (CC), and the Video Equalizer."
        ),
        proTip = "Practice every gesture live inside Setting -> Player UI & Break Studio -> Controls -> Interactive Gesture Guide."
    ),
    GuideTopic(
        id = "photos_gallery",
        title = "Photos Gallery & Album Viewer",
        summary = "Auto-scan albums, pin custom folders, pinch-to-zoom, inspect EXIF info & share",
        category = GuideCategory.PHOTOS,
        icon = Icons.Rounded.PhotoLibrary,
        steps = listOf(
            "Open the Work tab -> Photos to browse device photo albums automatically, pin custom folders, or pick photos via Android Photo Picker.",
            "Switch between Folders and All Photos views or sort by Newest, Oldest, Folder, Name, or Size.",
            "Tap any photo to open the full-screen viewer with smooth pinch-to-zoom, swipe navigation, EXIF details, and instant Android sharing.",
            "Long-press albums or photos to enter multi-select mode and share or delete multiple items together."
        ),
        proTip = "Customize your default Photos view, grid columns (2–4), and viewer metadata card in Photos Settings."
    ),
    GuideTopic(
        id = "photo_resize",
        title = "Resize Photo — Offline Resize & Share Studio",
        summary = "Resize JPG/PNG/WebP offline by custom px, 480p–4K presets, or KB/MB target & share",
        category = GuideCategory.PHOTOS,
        icon = Icons.Rounded.PhotoSizeSelectLarge,
        steps = listOf(
            "Open the Work tab -> Resize Photo and choose any JPG, PNG, or WebP image using the Android Photo Picker.",
            "Resize by custom W×H pixels (with Aspect Ratio lock), preset resolutions (480p–4K), percentage scaling (25%–200%), or Custom Target File Size (KB / MB) auto-tuning.",
            "Preview Original vs Resized in the Compare tab and inspect exact estimated output dimensions and file size.",
            "Save directly to Pictures/FAZA Player/Resized Photos (keeping the original untouched), or share instantly via Android Share Sheet."
        ),
        proTip = "Custom File Size mode automatically optimizes compression quality and dimensions so your photo fits under strict KB/MB upload limits."
    ),
    GuideTopic(
        id = "status_saver",
        title = "WhatsApp & Business Status Saver",
        summary = "Switch between WhatsApp and WhatsApp Business statuses with separate SAF folder access",
        category = GuideCategory.PHOTOS,
        icon = Icons.Rounded.PhotoLibrary,
        steps = listOf(
            "Open Work tab -> Status Saver and choose your Status Source: WhatsApp or WhatsApp Business using the built-in radio selector.",
            "Grant folder access through Android's system picker (SAF) for each app's .Statuses folder separately — permissions persist across restarts.",
            "Image and video statuses load automatically, deduplicated and sorted newest first, and refresh whenever you return to the screen.",
            "Preview, save to your gallery, or share statuses anytime; switching between WhatsApp and WhatsApp Business never deletes previously saved statuses."
        ),
        proTip = "If an app isn't installed or its .Statuses folder is missing yet, Status Saver safely notifies you and lets you select a folder manually."
    ),
    GuideTopic(
        id = "faza_doc",
        title = "FAZA Doc — Offline Document Scanner",
        summary = "Scan documents via Camera or Gallery, crop, filter, compress, organize & export PDF/JPG",
        category = GuideCategory.DOCUMENTS,
        icon = Icons.Rounded.DocumentScanner,
        steps = listOf(
            "Open the Work tab -> FAZA Doc to launch your private offline document scanner and organizer.",
            "Tap Scan with Camera or Import from Gallery to capture multi-page documents without uploading anything to the cloud.",
            "Adjust corner crop, apply crisp document filters (Original, Enhanced, Grayscale, Black & White), rotate pages, or organize scans into custom folders.",
            "Use Compress to control output quality and file size, then export and share clean multi-page PDF documents or high-resolution JPG pages."
        ),
        proTip = "All FAZA Doc scans, folders, and PDF exports stay strictly inside your device storage — 100% offline and private."
    ),
    GuideTopic(
        id = "private_vault_policy",
        title = "Private Vault & Redesigned PIN Entry",
        summary = "Encrypt private videos, photos, audio & files with AES-256-GCM, refreshed PIN UI, biometrics & recovery code",
        category = GuideCategory.PRIVATE_VAULT,
        icon = Icons.Rounded.Shield,
        steps = listOf(
            "Open Private Vault from the Slide Bar or Me tab to unlock with the redesigned 4-digit PIN entry keypad and anti-shoulder-surfing layout.",
            "Save your one-time 8-character Recovery Code (XXXX-XXXX) in a safe place; enable Fingerprint / Face unlock anytime from the vault settings menu.",
            "Tap Add Files to move videos, photos, audio, or documents into AES-256-GCM encrypted app-private storage, hidden from public galleries and Recents previews.",
            "Tap Privacy & Policy on the lock screen, empty vault view, or top-right settings menu to review Private Vault's offline security guarantees and uninstall warnings."
        ),
        proTip = "Private Vault is intentionally excluded from Android device backups and has no cloud copy—always restore locked files before uninstalling FAZA Player or clearing app data."
    ),
    GuideTopic(
        id = "faza_music_player",
        title = "FAZA Music — Offline, Audius Online & Mini-Player",
        summary = "Stream open-source music via Audius REST API v1 with synced LRCLIB lyrics, playlists & clear (X) mini-player",
        category = GuideCategory.AUDIO_EQ,
        icon = Icons.Rounded.MusicNote,
        steps = listOf(
            "Switch to the Music tab to play Offline device music (Home, Album, Artist, Folder) or browse Online open-source music powered by the keyless public Audius REST API v1.",
            "Explore trending songs, playlists, artists, and search results with direct HTTPS streaming via ExoPlayer (with cross-protocol redirect support) and smart in-memory caching — no account or API key required.",
            "Follow along with synced lyrics powered by LRCLIB, organize favorite tracks and custom playlists locally on your device, and check active provider status in FAZA Music Settings.",
            "Use the persistent mini-player bar at the bottom to Play/Pause, skip Next, reopen Now Playing, or tap Close (X) to cleanly stop playback and dismiss the bar without deleting your songs."
        ),
        proTip = "Open FAZA Music Settings -> Equalizer to shape both Offline and Audius Online playback with the 10-band Audio Equalizer."
    ),
    GuideTopic(
        id = "audio_equalizer",
        title = "Audio Equalizer (10-Band Music & 5-Band Video)",
        summary = "31 Hz–16 kHz Music EQ, 12 presets, Bass Boost, 3D Surround, Preamp & Balance",
        category = GuideCategory.AUDIO_EQ,
        icon = Icons.Rounded.Equalizer,
        steps = listOf(
            "In FAZA Music Settings -> Equalizer, tune 10 vertical frequency sliders (31 Hz to 16 kHz, -12 dB to +12 dB) with 12 presets including Normal, Bass Boost, Vocal, Rock, Pop, Jazz, Classical, Dance, Hip-Hop, Acoustic & Custom.",
            "Fine-tune Bass Boost, Virtualizer / 3D Surround, Preamp (-12 dB to +12 dB), and Left/Right Stereo Balance — Stereo Balance and Preamp run directly inside ExoPlayer across Offline and Online tracks.",
            "While watching a video, tap the Equalizer icon in the player controls to open the live 5-band Video Equalizer (60Hz–14kHz) and optional Bass Boost slider.",
            "Enable Extra Volume optionally inside Setting -> Player UI & Break Studio -> Extra Volume to unlock the Extra Vol control and up to 200% swipe volume boost."
        ),
        proTip = "Adjusting any frequency slider automatically switches the active preset to Custom, and Reset restores all bands and effects cleanly."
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
        id = "player_overlays",
        title = "Player UI, Tap-to-Hide & Overlays Studio",
        summary = "Customize Tap-to-Hide controls, landscape overlays, speed swipe, and optional Extra Volume",
        category = GuideCategory.SETTINGS,
        icon = Icons.Rounded.Tune,
        steps = listOf(
            "Open Setting -> Player UI & Break Studio (or More Options -> Player UI & Break Studio).",
            "Toggle and position permanent on-screen overlays: Now Playing title, Channel Icon & custom name/gradient/PNG logo, Running Time format, and Next Video preview.",
            "Use Controls & Tap to Hide Playing UI to optionally hide on-screen controls on a single tap (and optionally hide landscape overlays until your next tap).",
            "Configure auto-hide timeout, double-tap seek, Tap & Swipe Playback Speed Gesture, and optional Extra Volume (up to 200%)."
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
        proTip = "Customize break intervals, countdown duration, and notification actions anytime."
    ),
    GuideTopic(
        id = "faza_browser_default",
        title = "FAZA Browser & Optional Default Browser",
        summary = "Browse with ad/tracker blocking and choose Use FAZA Browser or Use Other Browser anytime",
        category = GuideCategory.TOOLS,
        icon = Icons.Rounded.Public,
        steps = listOf(
            "Open FAZA Browser from the app tools or tap any supported http/https link inside FAZA Player (such as Privacy Policy or QR web links).",
            "Go to FAZA Browser Settings -> Default Browser to see whether FAZA Browser is currently your Android default browser — status refreshes automatically whenever you return from System Settings.",
            "Choose Use FAZA Browser to prefer the built-in browser for in-app links, or Use Other Browser to always hand links off to your external default browser.",
            "Tap Set as Default Browser (or Already Default • Manage) to open Android's official system browser picker — FAZA Player never changes your default browser without your permission."
        ),
        proTip = "FAZA Browser also includes built-in ad/tracker/popup blocking, custom block rules, Bookmarks, History, Downloads, and automatic WebView Safe Mode crash protection."
    ),
    GuideTopic(
        id = "faza_emi_suite",
        title = "FAZA EMI — Loan, IRR & Flat/Reducing Calculators",
        summary = "Standard EMI, IRR Rate EMI, and Flat / Reducing Balance calculators with amortization schedules & PDF export",
        category = GuideCategory.TOOLS,
        icon = Icons.Rounded.AccountBalance,
        steps = listOf(
            "Open the Work tab -> Smart Utilities -> FAZA EMI to launch the three-calculator financial suite designed in FAZA Player's default Light/Dark theme.",
            "Use Standard EMI Calculator for principal, annual interest rate, tenure (Months/Years), and optional processing fee with real-time Indian Rupee (₹) results and a monthly amortization breakdown.",
            "Use IRR Rate EMI Calculator to compute effective monthly and annualized Internal Rate of Return (IRR) from actual borrower cash flows including processing fees, advance EMI, and other charges.",
            "Switch between Flat Rate and Reducing Balance modes inside Flat / Reducing EMI Calculator, then share, copy results, or export a clean repayment schedule as PDF to Downloads/FAZA EMI."
        ),
        proTip = "All FAZA EMI formulas run 100% offline with zero-interest handling, decimal precision, and Reset / Clear All controls."
    ),
    GuideTopic(
        id = "faza_gprs",
        title = "FAZA GPRS — GPS Map Camera",
        summary = "Stamp live GPS coordinates, maps, weather & custom templates onto photos with an integrated map explorer",
        category = GuideCategory.TOOLS,
        icon = Icons.Rounded.LocationOn,
        steps = listOf(
            "Open the Work tab -> FAZA GPRS and grant Camera and optional Location permissions when prompted to capture geo-tagged photos.",
            "Choose overlay templates, map types, custom watermark text, and location fields directly on the camera viewfinder.",
            "Browse the Map Explorer to inspect locations, search places, and review saved geo-tagged photos in the built-in FAZA GPRS gallery.",
            "Adjust GPS info, save folder name, and privacy controls anytime inside FAZA GPRS Settings — location history can be paused whenever you prefer."
        ),
        proTip = "FAZA GPRS works strictly when opened and lets you disable GPS overlays or pause history anytime inside its settings."
    ),
    GuideTopic(
        id = "tools_utilities",
        title = "Built-in Tools, Utilities & Widgets",
        summary = "Multi-Calendar (with online sync), Normal, GST, Age Calculators & Home Screen widgets",
        category = GuideCategory.TOOLS,
        icon = Icons.Rounded.Calculate,
        steps = listOf(
            "Open the Work tab (or More Options) to launch Calendar, FAZA EMI, FAZA GPRS, and calculators instantly.",
            "Use Calendar for English, Bangla & multi-calendar dates with optional online holiday sync and automatic offline fallback.",
            "Use Normal Calculator for everyday math, GST Calculator for Exclusive/Inclusive CGST/SGST/IGST splits, and Age Calculator for exact Y/M/D age & birthday countdowns.",
            "Tap the Widget pill next to Tools & Utilities to pin a quick-launch bar straight to your Android Home Screen."
        ),
        proTip = "Every calculator includes one-tap summary copy so you can share results easily."
    ),
    GuideTopic(
        id = "profile_setting_birthday",
        title = "Profile Setting, DOB Limit & Birthday Wishes",
        summary = "Edit Name & DOB (strict 5-change limit), private device Backup/Restore & yearly Material 3 birthday celebration",
        category = GuideCategory.PROFILE,
        icon = Icons.Rounded.Cake,
        steps = listOf(
            "Open Setting -> Profile Setting to edit your Display Name, set or update your Date of Birth (DOB), and manage private local profile backups.",
            "DOB uses a Material 3 Date Picker with future-date validation and a confirmation prompt. Your first entry counts as 0/5 changes; each update consumes 1 of 5 permanent changes and locks after 5/5.",
            "Export or restore Name & DOB anytime as a SHA-256-verified JSON file (faza_profile_backup.json) via Android's zero-permission file picker, backed by Android Auto Backup & Device-to-Device Transfer with zero app servers.",
            "When your DOB matches today (Feb 29 celebrates on Feb 28 in non-leap years), FAZA Player triggers a personalized Material 3 Birthday Celebration once per year with confetti, balloons, sparkles, animated candles, and a Celebrate replay button."
        ),
        proTip = "Restoring an older backup merges the change counter monotonically using the higher value so the 5-change DOB limit can never be bypassed."
    ),
    GuideTopic(
        id = "me_profile_stats",
        title = "Me Tab & FAZA CRAZY Material You Emojis",
        summary = "Clean personal dashboard with FAZA CRAZY emoji or photo avatar, local watch stats & privacy summary",
        category = GuideCategory.PROFILE,
        icon = Icons.Rounded.Person,
        steps = listOf(
            "Switch to the Me tab in the bottom navigation bar to view your streamlined dashboard, display name, clean list of Play Time, Watched, and Folders stats, and Privacy card.",
            "Tap your FAZA CRAZY avatar or the Material You Emoji button to pick from 16 geometric vector emojis and 5 dynamic Material You Tone palettes — or choose a photo via Android Photo Picker.",
            "Track your Play Time, Watched videos count, and discovered Folders clearly in a single list layout — calculated purely on your device.",
            "To edit your Name, edit your DOB, or Back Up / Restore your profile, open Setting -> Profile Setting."
        ),
        proTip = "Your FAZA CRAZY avatar, display name, DOB, and watch stats stay 100% private on your device with no account or cloud server."
    ),
    GuideTopic(
        id = "dynamic_color_themes",
        title = "Material You Themes, Launch Intro & Smooth UI",
        summary = "Dynamic Color, responsive two-line descriptions, Launch Intro & Emoji Scan screen",
        category = GuideCategory.SETTINGS,
        icon = Icons.Rounded.Palette,
        steps = listOf(
            "Enjoy a smooth one-time Launch Intro animation each time you open FAZA Player, plus an expressive scalloped Emoji Loading & Scan screen during library scans.",
            "Go to Setting -> Appearance to switch between Light, Dark, and System Default themes, or toggle System Dynamic Color (Material You) on Android 12+.",
            "Pick from 8 curated Accent Presets or fine-tune Hue, Vibrancy, and Tone sliders inside the Custom Primary Color Studio.",
            "Cards and descriptions across all screens adapt responsively with clean two-line descriptions and zero overlapping controls."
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
        title = "Auto Updates, What's New, Privacy & Security",
        summary = "Full-text What's New & Update popups with iridescent cloud emblem, Firebase-free privacy & Apache 2.0",
        category = GuideCategory.SETTINGS,
        icon = Icons.Rounded.SystemUpdate,
        steps = listOf(
            "FAZA Player automatically checks official GitHub releases on launch, network reconnect, and when returning to the app.",
            "When a newer version is available, the redesigned New Update Available popup displays an animated iridescent cloud emblem, version/date/APK metadata chips, and the full untruncated scrollable release notes — tap Download Now for in-app progress, then Open Downloads to install.",
            "After updating, the redesigned What's New dialog opens once with full untruncated release highlights — revisit it anytime in About & Update -> What's New (v1.0.0 includes FAZA Ai BYOK, Firebase removal, zero runtime debug logging, and .gitignore secrets hygiene).",
            "Inside About & Update, open Privacy & Policy to read the updated policy in the built-in viewer, or open License (Apache 2.0) to view open-source license terms."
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth, maxHeight)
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
                    .padding(horizontal = metrics.horizontalPadding)
                    .testTag("guide_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Category Filter Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = metrics.horizontalPadding),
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
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tabPopScale(selected = isSelected)
                            .testTag("guide_category_${category.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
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
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Guide Content List
            TabPopUpContent(
                targetState = selectedCategory,
                modifier = Modifier.weight(1f),
                label = "guide_category_tab_pop_up"
            ) { _ ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 8.dp),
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

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cardMetrics = rememberAdaptiveMetrics(maxWidth, maxHeight)
                val columns = if (cardMetrics.isNarrowPhone || cardMetrics.isLargeFont) 1 else 2
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_GESTURES.chunked(columns).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { gesture ->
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
                                                maxLines = if (columns == 1) 2 else 1,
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
