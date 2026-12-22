package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.GitHubReleaseEntry
import com.example.data.model.UpdateInfo
import com.example.data.repository.UpdateRepository
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.BentoTone
import com.example.ui.components.FazaLogoBadge
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.openEmailIntent
import com.example.ui.components.openExternalUrl
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.rememberBentoPalette
import com.example.util.AndroidCompatHelper
import com.example.util.ApkDownloadState
import com.example.ui.theme.CoffeeBrown
import com.example.ui.theme.CoffeeGold
import com.example.ui.theme.IndiaGreen
import com.example.ui.theme.IndiaNavy
import com.example.ui.theme.IndiaSaffron
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveStatusGreen
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

object FazaContactLinks {
    const val GMAIL = "heyrajbir.me@gmail.com"
    const val FACEBOOK = "https://www.facebook.com/share/1Dh3nV7AC8/"
    const val INSTAGRAM = "https://www.instagram.com/heyrajbir_?bqrl=cTVuYXdqc2lpenVz"
    const val TELEGRAM = "https://t.me/fazaplayer"
    const val GITHUB = "https://github.com/GOOININDIA"
    const val WEBSITE = "https://gooinindia.github.io/Gooin-India-Pvt.-Ltd.-/"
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
    var upiCopied by remember { mutableStateOf(false) }

    LaunchedEffect(upiCopied) {
        if (upiCopied) {
            delay(2000L)
            upiCopied = false
        }
    }

    val cardColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val cardBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FreshSubScreenHeader(
                title = "About & Update",
                subtitle = "Releases, support & legal info",
                onBack = onBack,
                backTestTag = "about_back_button",
                badgeText = BuildConfig.VERSION_NAME.substringBefore(" ").ifBlank { "v1.8" },
                modifier = Modifier.widthIn(max = 580.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp),
                contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            // 1. App Identity & Build Info Fresh Hero Card
            item(key = "about_hero") {
                val heroPalette = rememberBentoPalette(BentoTone.SKY_BLUE)
                val heroDivider = heroPalette.onContainer.copy(alpha = 0.14f)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = heroPalette.container,
                    border = BorderStroke(1.dp, heroPalette.border)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = heroPalette.watermark,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(156.dp)
                                .padding(top = 18.dp)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            FazaLogoBadge(size = 68.dp, withCardBackdrop = true)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = heroPalette.onContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = heroPalette.pillBg
                            ) {
                                Text(
                                    text = formatVersionTag(BuildConfig.VERSION_NAME),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = heroPalette.pillText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, heroDivider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    DeveloperMetaRow(
                                        label = "Developer",
                                        value = stringResource(R.string.developer_name),
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                    HorizontalDivider(color = dividerColor)
                                    DeveloperMetaRow(
                                        label = "Company",
                                        value = stringResource(R.string.company_name),
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                    HorizontalDivider(color = dividerColor)
                                    DeveloperMetaRow(
                                        label = "Android Support",
                                        value = AndroidCompatHelper.SUPPORTED_ANDROID_RANGE,
                                        useMonoValue = true,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Primary Actions (Equal 2-column Pill Row, stacks on narrow screens / large fonts)
            item(key = "update_actions") {
                AdaptiveSplitOrStack(
                    shouldStack = metrics.isNarrowPhone || metrics.isLargeFont,
                    spacing = 12.dp,
                    first = { itemModifier ->
                        Button(
                            onClick = onOpenCheckUpdate,
                            modifier = itemModifier
                                .heightIn(min = 48.dp)
                                .testTag("about_check_update_button"),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Check Update",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    second = { itemModifier ->
                        Surface(
                            onClick = onOpenWhatsNew,
                            shape = RoundedCornerShape(999.dp),
                            color = cardColor,
                            border = BorderStroke(1.dp, cardBorderColor),
                            modifier = itemModifier
                                .heightIn(min = 48.dp)
                                .testTag("about_whats_new_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "What's New",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                )
            }

            // 3. Guide & Support (Grouped List Card)
            item(key = "guide_support_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AboutSectionLabel(text = "GUIDE & SUPPORT")

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardColor,
                        border = BorderStroke(1.dp, cardBorderColor),
                        shadowElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Application Guide
                            AboutGroupedActionRow(
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                title = stringResource(R.string.app_guide_title),
                                subtitle = stringResource(R.string.app_guide_card_subtitle),
                                trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                onClick = { showApplicationGuide = true },
                                testTag = "about_app_guide_card"
                            )

                            HorizontalDivider(color = dividerColor)

                            // Buy Me A Coffee
                            AboutGroupedActionRow(
                                icon = Icons.Rounded.Coffee,
                                title = stringResource(R.string.buy_me_coffee_title),
                                subtitle = "Support FAZA Player development & updates",
                                trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                                onClick = onOpenBuyMeCoffee,
                                testTag = "about_buy_coffee_card"
                            )

                            HorizontalDivider(color = dividerColor)

                            // Support Updates via UPI
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showSupportUpi = true }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("about_upi_support_card"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = stringResource(R.string.upi_support_title),
                                        tint = LiveStatusGreen,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.upi_support_card_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.upi_support_card_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        softWrap = true,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = FazaContactLinks.UPI_ID,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    onClick = {
                                        copyUpiIdToClipboard(context, FazaContactLinks.UPI_ID)
                                        upiCopied = true
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("about_upi_copy_quick_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (upiCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.upi_copy_action),
                                            tint = if (upiCopied) LiveStatusGreen else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open UPI QR code",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Contact Us Official Links
            item(key = "contact_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AboutSectionLabel(text = "CONTACT US")

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardColor,
                        border = BorderStroke(1.dp, cardBorderColor),
                        shadowElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ContactLinkRow(
                                label = "Official Website",
                                handle = "gooinindia.github.io/Gooin-India-Pvt.-Ltd.-",
                                icon = Icons.Rounded.Language,
                                onClick = { openExternalUrl(context, FazaContactLinks.WEBSITE) }
                            )
                            HorizontalDivider(color = dividerColor)
                            ContactLinkRow(
                                label = "Gmail",
                                handle = FazaContactLinks.GMAIL,
                                icon = Icons.Rounded.Email,
                                onClick = { openEmailIntent(context, FazaContactLinks.GMAIL, "FAZA Player Support") }
                            )
                            HorizontalDivider(color = dividerColor)
                            ContactLinkRow(
                                label = "Facebook",
                                handle = "facebook.com/share/1Dh3nV7AC8",
                                icon = Icons.Rounded.Public,
                                onClick = { openExternalUrl(context, FazaContactLinks.FACEBOOK) }
                            )
                            HorizontalDivider(color = dividerColor)
                            ContactLinkRow(
                                label = "Instagram",
                                handle = "@heyrajbir_",
                                icon = Icons.Rounded.CameraAlt,
                                onClick = { openExternalUrl(context, FazaContactLinks.INSTAGRAM) }
                            )
                            HorizontalDivider(color = dividerColor)
                            ContactLinkRow(
                                label = "Telegram",
                                handle = "t.me/fazaplayer",
                                icon = Icons.AutoMirrored.Rounded.Send,
                                onClick = { openExternalUrl(context, FazaContactLinks.TELEGRAM) }
                            )
                            HorizontalDivider(color = dividerColor)
                            ContactLinkRow(
                                label = "GitHub",
                                handle = "github.com/GOOININDIA",
                                icon = Icons.Rounded.Code,
                                onClick = { openExternalUrl(context, FazaContactLinks.GITHUB) }
                            )
                        }
                    }
                }
            }

            // 5. Legal & Open Source (Grouped List Card)
            item(key = "legal_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AboutSectionLabel(text = "LEGAL")

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardColor,
                        border = BorderStroke(1.dp, cardBorderColor),
                        shadowElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AboutGroupedActionRow(
                                icon = Icons.Rounded.Shield,
                                title = stringResource(R.string.privacy_policy_title),
                                subtitle = stringResource(R.string.privacy_policy_card_subtitle),
                                trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                compact = true,
                                onClick = { showPrivacyPolicy = true },
                                testTag = "about_privacy_policy_card"
                            )
                            HorizontalDivider(color = dividerColor)
                            AboutGroupedActionRow(
                                icon = Icons.Rounded.Gavel,
                                title = stringResource(R.string.private_license_title),
                                subtitle = stringResource(R.string.private_license_card_subtitle),
                                trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                compact = true,
                                onClick = { showPrivateLicense = true },
                                testTag = "about_private_license_card"
                            )
                        }
                    }
                }
            }

            // 6. Minimalist Origin Footer
            item(key = "made_in_india_card") {
                MadeInIndiaCard()
            }
        }
        }
    }
}

@Composable
private fun AboutSectionLabel(text: String) {
    FreshSectionLabel(
        title = text.lowercase().split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    )
}

@Composable
private fun AboutGroupedActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    compact: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 36.dp else 40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MadeInIndiaCard() {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { openExternalUrl(context, FazaContactLinks.WEBSITE) }
            .padding(top = 4.dp, bottom = 12.dp)
            .testTag("about_company_website_footer"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(R.string.made_in_india),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Crafted with pride by Gooin India Pvt. Ltd.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeveloperMetaRow(
    label: String,
    value: String,
    useMonoValue: Boolean = false,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontFamily = if (useMonoValue) JetBrainsMonoFamily else null,
            fontWeight = FontWeight.Medium,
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
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("contact_${label.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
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
            .displayCutoutPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FreshSubScreenHeader(
            title = stringResource(R.string.buy_me_coffee_title),
            subtitle = "Support FAZA Player development",
            onBack = onBack,
            backTestTag = "coffee_back_button",
            modifier = Modifier.widthIn(max = 580.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, CoffeeGold.copy(alpha = 0.45f)),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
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
                            .heightIn(min = 48.dp)
                            .testTag("buy_me_a_coffee_external_button"),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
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
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Opens buymeacoffee.com/FGa6Tc98UN externally",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("github_update_screen")
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FreshSubScreenHeader(
                title = stringResource(R.string.github_update_screen_title),
                subtitle = updateInfo?.repositoryName ?: UpdateRepository.GITHUB_REPO_SLUG,
                onBack = onBack,
                backTestTag = "update_back_button",
                modifier = Modifier.widthIn(max = 580.dp),
                trailingContent = {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        shadowElevation = 1.dp
                    ) {
                        IconButton(
                            onClick = {
                                openExternalUrl(
                                    context,
                                    updateInfo?.releaseUrl ?: UpdateRepository.OFFICIAL_GITHUB_LATEST_RELEASE
                                )
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("update_open_github_repo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = stringResource(R.string.github_update_browse_releases),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp),
                contentPadding = PaddingValues(horizontal = metrics.horizontalPadding, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            item(key = "version_status_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)),
                    shadowElevation = 1.dp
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
                            val sizeSuffix = UpdateRepository.formatFileSize(updateInfo.apkSizeBytes)
                            val assetLabel = if (sizeSuffix.isNotBlank()) {
                                "${updateInfo.apkAssetName} ($sizeSuffix)"
                            } else {
                                updateInfo.apkAssetName.orEmpty()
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
                                    .heightIn(min = 48.dp)
                                    .testTag("update_now_official_button"),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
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
                                    },
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (updateInfo.apkDownloadUrl != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = { openExternalUrl(context, updateInfo.releaseUrl) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("view_release_github_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.github_update_open_release),
                                        maxLines = 2,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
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
                                    .heightIn(min = 48.dp)
                                    .testTag("check_for_updates_button"),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isChecking) "Checking..." else stringResource(R.string.github_update_check_now),
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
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
                                    .heightIn(min = 48.dp)
                                    .testTag("browse_github_releases_button"),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.github_update_browse_releases),
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                                    overflow = TextOverflow.Ellipsis,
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                softWrap = true,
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

@OptIn(ExperimentalLayoutApi::class)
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
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                Text(
                    text = release.releaseDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically)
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
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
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
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                            maxLines = 2,
                            softWrap = true,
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
                                .heightIn(min = 48.dp)
                                .testTag("open_downloads_after_update_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.github_update_open_downloads),
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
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
                                .heightIn(min = 48.dp)
                                .testTag("retry_direct_download_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.github_update_retry_download),
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "What's New in ${formatVersionTag(BuildConfig.VERSION_NAME)}",
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${UpdateRepository.CHANGELOG_RANGE_LABEL} • ${UpdateRepository.CURRENT_RELEASE_DATE}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 340.dp),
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                softWrap = true,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("whats_new_got_it_button")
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

