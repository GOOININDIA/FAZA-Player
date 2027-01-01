package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.luminance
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
import com.example.ui.components.ExpressiveAmbientHeaderBackdrop
import com.example.ui.components.FazaLogoBadge
import com.example.ui.components.FreshSubScreenHeader
import com.example.ui.components.SocialContactButtons
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.openEmailIntent
import com.example.ui.components.openExternalUrl
import com.example.ui.components.rememberAdaptiveMetrics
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

    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val cardColor = cs.surfaceContainerLowest
    val cardBorderColor = if (isDark) cs.outlineVariant.copy(alpha = 0.45f) else Color(0xFFE1E8F0)
    val dividerColor = cs.outlineVariant.copy(alpha = 0.35f)
    val cardElevation = 0.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        ExpressiveAmbientHeaderBackdrop(
            modifier = Modifier.align(Alignment.TopCenter)
        )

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
                badgeText = BuildConfig.VERSION_NAME.substringBefore(" ").ifBlank { "v1.0.0" },
                modifier = Modifier.widthIn(max = 600.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(
                    start = metrics.horizontalPadding,
                    end = metrics.horizontalPadding,
                    top = 8.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Clean Minimalist App Identity Hero Card
                item(key = "about_hero") {
                    StaggeredEntrance(index = 0) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = cardColor,
                            border = BorderStroke(1.dp, cardBorderColor),
                            shadowElevation = cardElevation
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Subtle Royal Cobalt radial halo behind app logo
                                Box(
                                    modifier = Modifier
                                        .size(92.dp)
                                        .background(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    cs.primary.copy(alpha = if (isDark) 0.24f else 0.14f),
                                                    Color.Transparent
                                                )
                                            ),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    FazaLogoBadge(size = 66.dp, withCardBackdrop = true)
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = cs.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(cs.primary)
                                        )
                                        Text(
                                            text = formatVersionTag(BuildConfig.VERSION_NAME),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDark) cs.onPrimaryContainer else cs.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                // Clean 3-column metadata strip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AboutMetaTile(
                                        label = "Developer",
                                        value = stringResource(R.string.developer_name),
                                        modifier = Modifier.weight(1f)
                                    )
                                    AboutMetaTile(
                                        label = "Company",
                                        value = stringResource(R.string.company_name),
                                        modifier = Modifier.weight(1f)
                                    )
                                    AboutMetaTile(
                                        label = "Android",
                                        value = AndroidCompatHelper.SUPPORTED_ANDROID_RANGE,
                                        useMonoValue = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Primary Actions
                item(key = "update_actions") {
                    StaggeredEntrance(index = 1) {
                        AdaptiveSplitOrStack(
                            shouldStack = metrics.isNarrowPhone || metrics.isLargeFont,
                            spacing = 10.dp,
                            first = { itemModifier ->
                                Button(
                                    onClick = onOpenCheckUpdate,
                                    modifier = itemModifier
                                        .heightIn(min = 50.dp)
                                        .testTag("about_check_update_button"),
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cs.primary,
                                        contentColor = cs.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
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
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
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
                                    shadowElevation = cardElevation,
                                    modifier = itemModifier
                                        .heightIn(min = 50.dp)
                                        .testTag("about_whats_new_button")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = cs.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "What's New",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        )
                    }
                }

                // 3. Guide & Support
                item(key = "guide_support_section") {
                    StaggeredEntrance(index = 2) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AboutSectionLabel(text = "GUIDE & SUPPORT")

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = cardColor,
                                border = BorderStroke(1.dp, cardBorderColor),
                                shadowElevation = cardElevation
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    AboutGroupedActionRow(
                                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                                        title = stringResource(R.string.app_guide_title),
                                        subtitle = stringResource(R.string.app_guide_card_subtitle),
                                        trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        onClick = { showApplicationGuide = true },
                                        testTag = "about_app_guide_card"
                                    )

                                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 18.dp))

                                    AboutGroupedActionRow(
                                        icon = Icons.Rounded.Coffee,
                                        title = stringResource(R.string.buy_me_coffee_title),
                                        subtitle = "Support FAZA Player development & updates",
                                        trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                                        onClick = onOpenBuyMeCoffee,
                                        testTag = "about_buy_coffee_card"
                                    )

                                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 18.dp))

                                    // Support via UPI with quick copy pill button
                                    val copyBg by animateColorAsState(
                                        targetValue = if (upiCopied) cs.primary else cs.primaryContainer.copy(alpha = 0.72f),
                                        animationSpec = tween(180),
                                        label = "upi_copy_bg"
                                    )
                                    val copyTint by animateColorAsState(
                                        targetValue = if (upiCopied) cs.onPrimary else cs.primary,
                                        animationSpec = tween(180),
                                        label = "upi_copy_tint"
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showSupportUpi = true }
                                            .padding(horizontal = 18.dp, vertical = 14.dp)
                                            .testTag("about_upi_support_card"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AboutIconBadge(icon = Icons.Rounded.QrCode2)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.upi_support_card_title),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = cs.onSurface
                                            )
                                            Text(
                                                text = FazaContactLinks.UPI_ID,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Medium,
                                                color = cs.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        IconButton(
                                            onClick = {
                                                copyUpiIdToClipboard(context, FazaContactLinks.UPI_ID)
                                                upiCopied = true
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("about_upi_copy_quick_button")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(copyBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (upiCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                                    contentDescription = stringResource(R.string.upi_copy_action),
                                                    tint = copyTint,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = "Open UPI QR code",
                                            tint = cs.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Connect — Clean 2x2 Grid + Social Row
                item(key = "contact_section") {
                    StaggeredEntrance(index = 3) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AboutSectionLabel(text = "CONNECT")

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ContactGridCard(
                                    label = "Website",
                                    handle = "gooinindia.github.io",
                                    icon = Icons.Rounded.Language,
                                    testTag = "contact_official website",
                                    onClick = { openExternalUrl(context, FazaContactLinks.WEBSITE) },
                                    modifier = Modifier.weight(1f)
                                )
                                ContactGridCard(
                                    label = "Gmail",
                                    handle = "heyrajbir.me",
                                    icon = Icons.Rounded.Email,
                                    testTag = "contact_gmail",
                                    onClick = { openEmailIntent(context, FazaContactLinks.GMAIL, "FAZA Player Support") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ContactGridCard(
                                    label = "Telegram",
                                    handle = "@fazaplayer",
                                    icon = Icons.AutoMirrored.Rounded.Send,
                                    testTag = "contact_telegram",
                                    onClick = { openExternalUrl(context, FazaContactLinks.TELEGRAM) },
                                    modifier = Modifier.weight(1f)
                                )
                                ContactGridCard(
                                    label = "GitHub",
                                    handle = "GOOININDIA",
                                    icon = Icons.Rounded.Code,
                                    testTag = "contact_github",
                                    onClick = { openExternalUrl(context, FazaContactLinks.GITHUB) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            SocialContactButtons(
                                onFacebookClick = { openExternalUrl(context, FazaContactLinks.FACEBOOK) },
                                onInstagramClick = { openExternalUrl(context, FazaContactLinks.INSTAGRAM) }
                            )
                        }
                    }
                }

                // 5. Legal
                item(key = "legal_section") {
                    StaggeredEntrance(index = 4) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AboutSectionLabel(text = "LEGAL")

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = cardColor,
                                border = BorderStroke(1.dp, cardBorderColor),
                                shadowElevation = cardElevation
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    AboutGroupedActionRow(
                                        icon = Icons.Rounded.Shield,
                                        title = stringResource(R.string.privacy_policy_title),
                                        subtitle = stringResource(R.string.privacy_policy_card_subtitle),
                                        trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        onClick = { showPrivacyPolicy = true },
                                        testTag = "about_privacy_policy_card"
                                    )
                                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 18.dp))
                                    AboutGroupedActionRow(
                                        icon = Icons.Rounded.Gavel,
                                        title = stringResource(R.string.private_license_title),
                                        subtitle = stringResource(R.string.private_license_card_subtitle),
                                        trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        onClick = { showPrivateLicense = true },
                                        testTag = "about_private_license_card"
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Clean Origin Footer
                item(key = "made_in_india_card") {
                    MadeInIndiaCard()
                }
            }
        }
    }
}

@Composable
private fun AboutSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 6.dp)
    )
}

@Composable
private fun AboutIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(cs.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = cs.onPrimaryContainer,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun AboutMetaTile(
    label: String,
    value: String,
    useMonoValue: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = if (useMonoValue) JetBrainsMonoFamily else null,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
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
private fun AboutGroupedActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AboutIconBadge(icon = icon)
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 2,
                softWrap = true,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = cs.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ContactGridCard(
    label: String,
    handle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (isDark) cs.outlineVariant.copy(alpha = 0.45f) else Color(0xFFE1E8F0)),
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AboutIconBadge(icon = icon)
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open $label",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = handle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MadeInIndiaCard() {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = { openExternalUrl(context, FazaContactLinks.WEBSITE) },
            shape = RoundedCornerShape(999.dp),
            color = cs.surfaceContainerLow,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("about_company_website_footer")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.made_in_india),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Crafted by Gooin India Pvt. Ltd.",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.primary,
                    textAlign = TextAlign.Center
                )
            }
        }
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
                shadowElevation = 0.dp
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
                        shadowElevation = 0.dp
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
                    shadowElevation = 0.dp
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
                            val emeraldStatus = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
                                Color(0xFF34D399)
                            } else {
                                Color(0xFF047857)
                            }
                            val statusTint = when {
                                updateInfo?.isError == true -> MaterialTheme.colorScheme.error
                                updateInfo?.isUpdateAvailable == true -> MaterialTheme.colorScheme.primary
                                else -> emeraldStatus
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
                    WhatsNewSectionBannerCard(
                        versionTag = formatVersionTag(updateInfo?.latestVersionName ?: BuildConfig.VERSION_NAME),
                        releaseRange = UpdateRepository.CHANGELOG_RANGE_LABEL,
                        releaseDate = UpdateRepository.CURRENT_RELEASE_DATE,
                        highlightCount = UpdateRepository.currentVersionHighlights.size
                    )
                }

                itemsIndexed(UpdateRepository.currentVersionHighlights) { index, highlight ->
                    WhatsNewHighlightCard(
                        highlight = highlight,
                        index = index
                    )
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
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    val installedBg = if (isDarkTheme) {
                        Color(0xFF34D399).copy(alpha = 0.16f)
                    } else {
                        Color(0xFFD1FAE5)
                    }
                    val installedFg = if (isDarkTheme) {
                        Color(0xFF34D399)
                    } else {
                        Color(0xFF047857)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = installedBg
                    ) {
                        Text(
                            text = "Installed",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = installedFg,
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
                softWrap = true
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
internal fun DirectDownloadProgressCard(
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
                            softWrap = true,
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

private fun formatVersionTag(version: String): String {
    val trimmed = version.trim()
    return if (trimmed.startsWith("v", ignoreCase = true)) trimmed else "v$trimmed"
}

