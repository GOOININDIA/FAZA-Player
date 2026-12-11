package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.GitHubReleaseEntry
import com.example.data.model.UpdateInfo
import com.example.data.repository.UpdateRepository
import com.example.ui.components.FazaLogoBadge
import com.example.ui.components.openEmailIntent
import com.example.ui.components.openExternalUrl
import com.example.util.AndroidCompatHelper
import com.example.util.ApkDownloadState
import com.example.ui.theme.CoffeeBrown
import com.example.ui.theme.CoffeeGold
import com.example.ui.theme.IndiaGreen
import com.example.ui.theme.IndiaNavy
import com.example.ui.theme.IndiaSaffron
import kotlin.math.cos
import kotlin.math.sin

object FazaContactLinks {
    const val GMAIL = "heyrajbir.me@gmail.com"
    const val FACEBOOK = "https://www.facebook.com/share/1Dh3nV7AC8/"
    const val INSTAGRAM = "https://www.instagram.com/heyrajbir_?bqrl=cTVuYXdqc2lpenVz"
    const val TELEGRAM = "https://t.me/fazaplayer"
    const val GITHUB = "https://github.com/GOOININDIA"
    const val BUY_ME_A_COFFEE = "https://buymeacoffee.com/FGa6Tc98UN"
    const val PRIVACY_POLICY = "https://gooinindia.github.io/FAZA-Player/"
    const val UPI_ID = "rajbirsinghrx-1@okaxis"
    const val UPI_PAYEE_NAME = "Rajbir Singh"
}

@Composable
fun AboutUpdateScreen(
    onOpenBuyMeCoffee: () -> Unit,
    onOpenCheckUpdate: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onBack: () -> Unit
) {
    var showApplicationGuide by rememberSaveable { mutableStateOf(false) }
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    var showPrivateLicense by rememberSaveable { mutableStateOf(false) }
    var showSupportUpi by rememberSaveable { mutableStateOf(false) }

    if (showApplicationGuide) {
        ApplicationGuideScreen(onBack = { showApplicationGuide = false })
        return
    }

    if (showPrivacyPolicy) {
        PrivacyPolicyWebViewScreen(
            url = FazaContactLinks.PRIVACY_POLICY,
            onBack = { showPrivacyPolicy = false }
        )
        return
    }

    if (showPrivateLicense) {
        PrivateLicenseScreen(onBack = { showPrivateLicense = false })
        return
    }

    if (showSupportUpi) {
        SupportUpiScreen(onBack = { showSupportUpi = false })
        return
    }

    BackHandler { onBack() }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("about_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "About & Update",
                style = MaterialTheme.typography.titleLarge
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // App & Developer Hero
            item(key = "about_hero") {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        FazaLogoBadge(size = 76.dp, withCardBackdrop = true)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = formatVersionTag(BuildConfig.VERSION_NAME),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(14.dp))
                        DeveloperMetaRow("Developer Name", stringResource(R.string.developer_name))
                        Spacer(modifier = Modifier.height(8.dp))
                        DeveloperMetaRow("Company", stringResource(R.string.company_name))
                        Spacer(modifier = Modifier.height(8.dp))
                        DeveloperMetaRow("Android Support", AndroidCompatHelper.SUPPORTED_ANDROID_RANGE)
                    }
                }
            }

            // Update & Support Action Row
            item(key = "update_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenCheckUpdate,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("about_check_update_button"),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check Update", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenWhatsNew,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("about_whats_new_button"),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Rounded.NewReleases, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("What's New", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Application Guide Banner Card
            item(key = "application_guide_banner") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showApplicationGuide = true }
                        .testTag("about_app_guide_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = stringResource(R.string.app_guide_title),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_guide_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.app_guide_card_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Buy Me A Coffee Banner Card
            item(key = "coffee_banner") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBuyMeCoffee)
                        .testTag("about_buy_coffee_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = CoffeeGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CoffeeGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(CoffeeGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Coffee,
                                contentDescription = "Buy Me A Coffee",
                                tint = CoffeeBrown,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.buy_me_coffee_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Support FAZA Player development & updates",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Support via UPI Banner Card (Help bring new updates)
            item(key = "upi_support_banner") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSupportUpi = true }
                        .testTag("about_upi_support_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = IndiaGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, IndiaGreen.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(IndiaGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = stringResource(R.string.upi_support_title),
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.upi_support_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.upi_support_card_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FazaContactLinks.UPI_ID,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { copyUpiIdToClipboard(context, FazaContactLinks.UPI_ID) },
                            modifier = Modifier.testTag("about_upi_copy_quick_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.upi_copy_action),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Contact Us Official Links
            item(key = "contact_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Contact Us",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    ) {
                        Column {
                            ContactLinkRow(
                                label = "Gmail",
                                handle = FazaContactLinks.GMAIL,
                                icon = Icons.Rounded.Email,
                                badgeColor = Color(0xFFEA4335),
                                onClick = { openEmailIntent(context, FazaContactLinks.GMAIL, "FAZA Player Support") }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ContactLinkRow(
                                label = "Facebook",
                                handle = "facebook.com/share/1Dh3nV7AC8",
                                icon = Icons.Rounded.Public,
                                badgeColor = Color(0xFF1877F2),
                                onClick = { openExternalUrl(context, FazaContactLinks.FACEBOOK) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ContactLinkRow(
                                label = "Instagram",
                                handle = "@heyrajbir_",
                                icon = Icons.Rounded.CameraAlt,
                                badgeColor = Color(0xFFE1306C),
                                onClick = { openExternalUrl(context, FazaContactLinks.INSTAGRAM) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ContactLinkRow(
                                label = "Telegram",
                                handle = "t.me/fazaplayer",
                                icon = Icons.AutoMirrored.Rounded.Send,
                                badgeColor = Color(0xFF229ED9),
                                onClick = { openExternalUrl(context, FazaContactLinks.TELEGRAM) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ContactLinkRow(
                                label = "GitHub",
                                handle = "github.com/GOOININDIA",
                                icon = Icons.Rounded.Code,
                                badgeColor = Color(0xFF333333),
                                onClick = { openExternalUrl(context, FazaContactLinks.GITHUB) }
                            )
                        }
                    }
                }
            }

            // Privacy & Policy In-App Web Viewer Card
            item(key = "privacy_policy_card") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPrivacyPolicy = true }
                        .testTag("about_privacy_policy_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PrivacyTip,
                                contentDescription = stringResource(R.string.privacy_policy_title),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.privacy_policy_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.privacy_policy_card_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Private License Card
            item(key = "private_license_card") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPrivateLicense = true }
                        .testTag("about_private_license_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Gavel,
                                contentDescription = stringResource(R.string.private_license_title),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.private_license_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.private_license_card_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Made in India Section with subtle Indian-inspired tricolor & Chakra design
            item(key = "made_in_india_card") {
                MadeInIndiaCard()
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MadeInIndiaCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    IndiaSaffron.copy(alpha = 0.75f),
                    Color.White.copy(alpha = 0.5f),
                    IndiaGreen.copy(alpha = 0.75f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle Tricolor Ribbon Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(IndiaSaffron))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(Color.White))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(IndiaGreen))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                // Subtle Ashoka Chakra Geometric Emblem
                Canvas(modifier = Modifier.size(34.dp)) {
                    val radius = size.minDimension / 2f - 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        color = IndiaNavy,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.4f)
                    )
                    drawCircle(
                        color = IndiaNavy,
                        radius = radius * 0.22f,
                        center = center
                    )
                    val spokes = 24
                    for (i in 0 until spokes) {
                        val angle = Math.toRadians((i * (360.0 / spokes)))
                        val end = Offset(
                            x = center.x + (radius * cos(angle)).toFloat(),
                            y = center.y + (radius * sin(angle)).toFloat()
                        )
                        drawLine(
                            color = IndiaNavy,
                            start = center,
                            end = end,
                            strokeWidth = 1.3f
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = stringResource(R.string.made_in_india),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Crafted with pride by Gooin India Pvt. Ltd.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DeveloperMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun ContactLinkRow(
    label: String,
    handle: String,
    icon: ImageVector,
    badgeColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag("contact_${label.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = badgeColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = handle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Open $label",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun BuyMeACoffeeScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("coffee_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = stringResource(R.string.buy_me_coffee_title),
                style = MaterialTheme.typography.titleLarge
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, CoffeeGold.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(CoffeeGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Coffee,
                            contentDescription = "Buy Me A Coffee",
                            tint = CoffeeBrown,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = stringResource(R.string.buy_me_coffee_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.buy_me_coffee_message),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(26.dp))
                    Button(
                        onClick = { openExternalUrl(context, FazaContactLinks.BUY_ME_A_COFFEE) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("buy_me_a_coffee_external_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoffeeGold,
                            contentColor = CoffeeBrown
                        )
                    ) {
                        Icon(Icons.Rounded.Coffee, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.buy_me_coffee_cta),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Opens buymeacoffee.com/FGa6Tc98UN externally",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun CheckUpdateScreen(
    updateInfo: UpdateInfo?,
    isChecking: Boolean,
    apkDownloadState: ApkDownloadState = ApkDownloadState.Idle,
    onCheckUpdates: () -> Unit,
    onStartDirectDownload: (downloadUrl: String, fileName: String?, versionName: String) -> Unit = { _, _, _ -> },
    onCancelDirectDownload: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        if (updateInfo == null) onCheckUpdates()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("github_update_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("update_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.github_update_screen_title),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = updateInfo?.repositoryName ?: UpdateRepository.GITHUB_REPO_SLUG,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = {
                    openExternalUrl(
                        context,
                        updateInfo?.releaseUrl ?: UpdateRepository.OFFICIAL_GITHUB_LATEST_RELEASE
                    )
                },
                modifier = Modifier.testTag("update_open_github_repo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = stringResource(R.string.github_update_browse_releases)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "version_status_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        FazaLogoBadge(size = 64.dp, withCardBackdrop = true)
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "github.com/${updateInfo?.repositoryName ?: UpdateRepository.GITHUB_REPO_SLUG}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        if (isChecking) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.github_update_checking),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val statusIcon = when {
                                updateInfo?.isError == true -> Icons.Rounded.CloudOff
                                updateInfo?.isUpdateAvailable == true -> Icons.Rounded.SystemUpdate
                                else -> Icons.Rounded.CheckCircle
                            }
                            val statusTint = when {
                                updateInfo?.isError == true -> MaterialTheme.colorScheme.error
                                updateInfo?.isUpdateAvailable == true -> MaterialTheme.colorScheme.primary
                                else -> Color(0xFF10B981)
                            }
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusTint,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = updateInfo?.statusMessage
                                    ?: "Tap below to check GitHub for the latest FAZA Player release.",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(12.dp))

                        DeveloperMetaRow("Installed Version", formatVersionTag(BuildConfig.VERSION_NAME))
                        Spacer(modifier = Modifier.height(8.dp))
                        DeveloperMetaRow(
                            "Latest on GitHub",
                            formatVersionTag(updateInfo?.latestVersionName ?: BuildConfig.VERSION_NAME)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        DeveloperMetaRow(
                            "Release Date",
                            updateInfo?.releaseDate ?: UpdateRepository.CURRENT_RELEASE_DATE
                        )
                        if (!updateInfo?.apkAssetName.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val sizeSuffix = UpdateRepository.formatFileSize(updateInfo?.apkSizeBytes ?: 0L)
                            val assetLabel = if (sizeSuffix.isNotBlank()) {
                                "${updateInfo?.apkAssetName} ($sizeSuffix)"
                            } else {
                                updateInfo?.apkAssetName.orEmpty()
                            }
                            DeveloperMetaRow("APK Package", assetLabel)
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        if (apkDownloadState !is ApkDownloadState.Idle) {
                            DirectDownloadProgressCard(
                                downloadState = apkDownloadState,
                                onCancel = onCancelDirectDownload,
                                onOpenDownloads = onOpenDownloads,
                                onRetry = {
                                    val retryUrl = updateInfo?.apkDownloadUrl
                                    if (retryUrl != null) {
                                        onStartDirectDownload(
                                            retryUrl,
                                            updateInfo.apkAssetName,
                                            updateInfo.latestVersionName
                                        )
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                        if (updateInfo?.isUpdateAvailable == true) {
                            val isDownloading = apkDownloadState is ApkDownloadState.Downloading
                            Button(
                                onClick = {
                                    val directUrl = updateInfo.apkDownloadUrl
                                    if (directUrl != null) {
                                        onStartDirectDownload(
                                            directUrl,
                                            updateInfo.apkAssetName,
                                            updateInfo.latestVersionName
                                        )
                                    } else {
                                        openExternalUrl(context, updateInfo.releaseUrl)
                                    }
                                },
                                enabled = !isDownloading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("update_now_official_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isDownloading -> stringResource(R.string.github_update_downloading)
                                        updateInfo.apkDownloadUrl != null -> stringResource(R.string.github_update_download_apk)
                                        else -> stringResource(R.string.github_update_open_release)
                                    }
                                )
                            }
                            if (updateInfo.apkDownloadUrl != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { openExternalUrl(context, updateInfo.releaseUrl) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("view_release_github_button"),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.github_update_open_release))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(
                                onClick = onCheckUpdates,
                                enabled = !isChecking,
                                modifier = Modifier.testTag("check_for_updates_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isChecking) "Checking..." else "Check Again")
                            }
                        } else {
                            Button(
                                onClick = onCheckUpdates,
                                enabled = !isChecking,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("check_for_updates_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (isChecking) "Checking..." else stringResource(R.string.github_update_check_now)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    openExternalUrl(
                                        context,
                                        updateInfo?.releaseUrl ?: UpdateRepository.OFFICIAL_GITHUB_LATEST_RELEASE
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("browse_github_releases_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.github_update_browse_releases))
                            }
                        }
                    }
                }
            }

            // Live Latest Release fetched from GitHub
            val latestRelease = updateInfo?.recentReleases?.firstOrNull()
            if (updateInfo != null && !updateInfo.isError && latestRelease != null) {
                item(key = "github_release_notes") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${stringResource(R.string.github_update_release_notes_title)} • ${formatVersionTag(updateInfo.latestVersionName)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (updateInfo.releaseTitle.isNotBlank()) {
                                    Text(
                                        text = updateInfo.releaseTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = updateInfo.releaseNotes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item(key = "github_history_header") {
                    Text(
                        text = stringResource(R.string.github_update_history_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                item(key = "gh_latest_release_${latestRelease.versionName}_${latestRelease.releaseDate}") {
                    GitHubReleaseRowCard(
                        release = latestRelease,
                        isInstalled = formatVersionTag(latestRelease.versionName)
                            .equals(formatVersionTag(BuildConfig.VERSION_NAME), ignoreCase = true),
                        isLatest = true,
                        onOpenRelease = { openExternalUrl(context, latestRelease.releaseUrl) },
                        onDownloadApk = {
                            val directUrl = latestRelease.apkDownloadUrl
                            if (directUrl != null) {
                                onStartDirectDownload(
                                    directUrl,
                                    latestRelease.apkAssetName,
                                    latestRelease.versionName
                                )
                            } else {
                                openExternalUrl(context, latestRelease.releaseUrl)
                            }
                        }
                    )
                }
            } else {
                item(key = "whats_new_section") {
                    Text(
                        text = "What's New in ${formatVersionTag(updateInfo?.latestVersionName ?: BuildConfig.VERSION_NAME)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                items(UpdateRepository.currentVersionHighlights) { highlight ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = highlight.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = highlight.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = highlight.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GitHubReleaseRowCard(
    release: GitHubReleaseEntry,
    isInstalled: Boolean,
    isLatest: Boolean = false,
    onOpenRelease: () -> Unit,
    onDownloadApk: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenRelease),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = formatVersionTag(release.versionName),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (isLatest) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.github_update_latest_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (isInstalled) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF10B981).copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "Installed",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF10B981),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (release.isPreRelease) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.github_update_prerelease_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = release.releaseDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = release.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = release.releaseNotes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (release.apkDownloadUrl != null) {
                val apkSize = UpdateRepository.formatFileSize(release.apkSizeBytes)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDownloadApk,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (apkSize.isNotBlank()) "APK • $apkSize" else "Download APK",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UpdateAvailablePopupDialog(
    updateInfo: UpdateInfo,
    apkDownloadState: ApkDownloadState = ApkDownloadState.Idle,
    onDownloadNow: () -> Unit,
    onCancelDownload: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onLater: () -> Unit
) {
    val latestLabel = formatVersionTag(updateInfo.latestVersionName)
    val currentLabel = formatVersionTag(updateInfo.currentVersionName)

    AlertDialog(
        onDismissRequest = onLater,
        icon = {
            Icon(
                imageVector = when (apkDownloadState) {
                    is ApkDownloadState.Completed -> Icons.Rounded.CheckCircle
                    is ApkDownloadState.Failed -> Icons.Rounded.ErrorOutline
                    else -> Icons.Rounded.SystemUpdate
                },
                contentDescription = null,
                tint = when (apkDownloadState) {
                    is ApkDownloadState.Completed -> MaterialTheme.colorScheme.tertiary
                    is ApkDownloadState.Failed -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.github_update_popup_title),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$currentLabel → $latestLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "A new FAZA Player release is ready on GitHub (${updateInfo.repositoryName}).",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!updateInfo.apkAssetName.isNullOrBlank()) {
                    val sizeText = UpdateRepository.formatFileSize(updateInfo.apkSizeBytes)
                    Text(
                        text = if (sizeText.isNotBlank()) {
                            "APK: ${updateInfo.apkAssetName} ($sizeText)"
                        } else {
                            "APK: ${updateInfo.apkAssetName}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (apkDownloadState !is ApkDownloadState.Idle) {
                    DirectDownloadProgressCard(
                        downloadState = apkDownloadState,
                        onCancel = onCancelDownload,
                        onOpenDownloads = onOpenDownloads,
                        onRetry = onDownloadNow,
                        showActionButtons = false
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = updateInfo.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (apkDownloadState) {
                is ApkDownloadState.Downloading -> {
                    Button(
                        onClick = onLater,
                        modifier = Modifier.testTag("popup_update_background_button")
                    ) {
                        Text(stringResource(R.string.github_update_background))
                    }
                }
                is ApkDownloadState.Completed -> {
                    Button(
                        onClick = {
                            onOpenDownloads()
                            onLater()
                        },
                        modifier = Modifier.testTag("popup_open_downloads_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.github_update_open_downloads))
                    }
                }
                is ApkDownloadState.Failed -> {
                    Button(
                        onClick = onDownloadNow,
                        modifier = Modifier.testTag("popup_retry_download_button")
                    ) {
                        Text(stringResource(R.string.github_update_retry_download))
                    }
                }
                ApkDownloadState.Idle -> {
                    Button(
                        onClick = onDownloadNow,
                        modifier = Modifier.testTag("popup_update_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (updateInfo.apkDownloadUrl != null) {
                                stringResource(R.string.github_update_download_now)
                            } else {
                                "Open GitHub"
                            }
                        )
                    }
                }
            }
        },
        dismissButton = {
            when (apkDownloadState) {
                is ApkDownloadState.Downloading -> {
                    TextButton(
                        onClick = onCancelDownload,
                        modifier = Modifier.testTag("popup_cancel_download_button")
                    ) {
                        Text(stringResource(R.string.github_update_cancel_download))
                    }
                }
                is ApkDownloadState.Completed -> {
                    TextButton(
                        onClick = onLater,
                        modifier = Modifier.testTag("popup_update_later_button")
                    ) {
                        Text("Done")
                    }
                }
                else -> {
                    TextButton(
                        onClick = onLater,
                        modifier = Modifier.testTag("popup_update_later_button")
                    ) {
                        Text("Later")
                    }
                }
            }
        }
    )
}

@Composable
private fun DirectDownloadProgressCard(
    downloadState: ApkDownloadState,
    onCancel: () -> Unit,
    onOpenDownloads: () -> Unit,
    onRetry: () -> Unit,
    showActionButtons: Boolean = true
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = when (downloadState) {
                is ApkDownloadState.Completed -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
                is ApkDownloadState.Failed -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("direct_download_progress_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (downloadState) {
                is ApkDownloadState.Downloading -> {
                    val pctText = downloadState.progressFraction?.let { "${(it * 100).toInt()}%" } ?: "…"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.github_update_downloading),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = pctText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (downloadState.progressFraction != null) {
                        LinearProgressIndicator(
                            progress = { downloadState.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                    val downloadedLabel = UpdateRepository.formatFileSize(downloadState.downloadedBytes)
                    val totalLabel = UpdateRepository.formatFileSize(downloadState.totalBytes)
                    val byteSummary = when {
                        downloadedLabel.isNotBlank() && totalLabel.isNotBlank() -> "$downloadedLabel / $totalLabel"
                        downloadedLabel.isNotBlank() -> downloadedLabel
                        else -> downloadState.fileName
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = byteSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (showActionButtons) {
                            TextButton(
                                onClick = onCancel,
                                modifier = Modifier.testTag("cancel_direct_download_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.github_update_cancel_download))
                            }
                        }
                    }
                }

                is ApkDownloadState.Completed -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.github_update_download_complete),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Text(
                        text = "Saved to ${downloadState.savedLocationLabel}. Open Downloads and tap the APK file to install.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (showActionButtons) {
                        Button(
                            onClick = onOpenDownloads,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("open_downloads_after_update_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.github_update_open_downloads))
                        }
                    }
                }

                is ApkDownloadState.Failed -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = downloadState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (showActionButtons) {
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("retry_direct_download_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(R.string.github_update_retry_download))
                        }
                    }
                }

                ApkDownloadState.Idle -> Unit
            }
        }
    }
}

@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            FazaLogoBadge(size = 44.dp, withCardBackdrop = true)
        },
        title = {
            Text(
                text = "What's New in ${formatVersionTag(BuildConfig.VERSION_NAME)}",
                textAlign = TextAlign.Center
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(UpdateRepository.currentVersionHighlights) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                            ) {
                                Text(
                                    text = item.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("whats_new_got_it_button")
            ) {
                Text("Awesome!")
            }
        }
    )
}

private fun formatVersionTag(version: String): String {
    val trimmed = version.trim()
    return if (trimmed.startsWith("v", ignoreCase = true)) trimmed else "v$trimmed"
}

