package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.FazaLogoBadge
import com.example.ui.components.openEmailIntent

private data class LicenseClause(
    val number: String,
    val title: String,
    val body: String,
    val bullets: List<String> = emptyList()
)

private val fazaPrivateLicenseClauses = listOf(
    LicenseClause(
        number = "1",
        title = "Ownership & Intellectual Property",
        body = "This software, including all source code, compiled APK packages, user interface designs, layouts, graphics, icons, logos, branding (\"FAZA Player\"), text, documentation, and associated assets (collectively, the \"Software\"), is the exclusive proprietary property of Gooin India Pvt. Ltd. and Mr. Rajbir Singh (the \"Licensor\"). All rights not expressly granted under this License are strictly reserved by the Licensor."
    ),
    LicenseClause(
        number = "2",
        title = "Limited End-User License (Personal Use Only)",
        body = "The Licensor grants end users a limited, revocable, non-exclusive, non-transferable, non-sublicensable license to download, install, and run official unmodified APK releases of FAZA Player—obtained solely from authorized distribution channels (such as the official GitHub Releases page)—strictly for personal, non-commercial use on Android devices owned or controlled by the user. This License does not grant any right to use, copy, modify, publish, or redistribute the source code."
    ),
    LicenseClause(
        number = "3",
        title = "Strict Restrictions",
        body = "Without explicit prior written permission from the Licensor, you may NOT:",
        bullets = listOf(
            "Copy, reproduce, mirror, host, upload, or redistribute the Software (source code or compiled APK binaries) on any website, app store, repository, Telegram channel, or third-party platform.",
            "Modify, adapt, translate, rebrand, repackage, white-label, or create derivative works based on any part of the Software.",
            "Sell, rent, lease, lend, sublicense, or commercially exploit the Software or any portion thereof.",
            "Decompile, disassemble, reverse engineer, tamper with, or attempt to extract proprietary logic, signing certificates, or assets from the Software, except where expressly permitted by applicable law.",
            "Remove, alter, or obscure any copyright notice, brand name, logo, privacy policy link, or attribution contained in the Software.",
            "Use the source code or assets to train machine learning models or build competing software products."
        )
    ),
    LicenseClause(
        number = "4",
        title = "Third-Party Open-Source Libraries",
        body = "FAZA Player incorporates certain third-party open-source libraries (such as Kotlin, Jetpack Compose, AndroidX, Room, and AndroidX Media3 / ExoPlayer). Those third-party components remain subject to their respective open-source licenses (such as the Apache License 2.0). Nothing in this License limits your rights under, or grants you rights that supersede, the licenses of those third-party libraries."
    ),
    LicenseClause(
        number = "5",
        title = "No Warranty (\"As Is\")",
        body = "The Software is provided \"AS IS\" and \"AS AVAILABLE\", without warranty of any kind, express or implied, including but not limited to the warranties of merchantability, fitness for a particular purpose, title, and non-infringement. BETA releases may contain bugs or incomplete features and are used at your own risk."
    ),
    LicenseClause(
        number = "6",
        title = "Limitation of Liability",
        body = "To the maximum extent permitted by applicable law, in no event shall the Licensor (Gooin India Pvt. Ltd. or Mr. Rajbir Singh) be liable for any direct, indirect, incidental, special, exemplary, or consequential damages (including loss of data, media, device functionality, or profits) arising out of or in connection with the use or inability to use the Software."
    ),
    LicenseClause(
        number = "7",
        title = "Termination",
        body = "This License is effective until terminated. Your rights under this License will terminate automatically without notice if you fail to comply with any of its terms. Upon termination, you must cease all use of the Software and destroy all copies in your possession or control."
    ),
    LicenseClause(
        number = "8",
        title = "Governing Law",
        body = "This License shall be governed by and construed in accordance with the laws of India, without regard to conflict-of-law principles."
    ),
    LicenseClause(
        number = "9",
        title = "Licensing Inquiries & Permissions",
        body = "For commercial licensing, enterprise distribution, partnerships, or written permission requests, please contact Mr. Rajbir Singh at Gooin India Pvt. Ltd. via email at heyrajbir.me@gmail.com."
    )
)

@Composable
fun PrivateLicenseScreen(
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("private_license_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("private_license_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Text(
                text = stringResource(R.string.private_license_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "license_header_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        FazaLogoBadge(size = 58.dp, withCardBackdrop = true)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.private_license_banner_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.private_license_all_rights_reserved),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LicenseMetaRow("Copyright", "© 2026 Gooin India Pvt. Ltd.")
                        Spacer(modifier = Modifier.height(6.dp))
                        LicenseMetaRow("Author", stringResource(R.string.developer_name))
                        Spacer(modifier = Modifier.height(6.dp))
                        LicenseMetaRow("Package ID", BuildConfig.APPLICATION_ID)
                        Spacer(modifier = Modifier.height(6.dp))
                        LicenseMetaRow("License Type", "Proprietary / Private")
                    }
                }
            }

            itemsIndexed(
                items = fazaPrivateLicenseClauses,
                key = { _, clause -> "clause_${clause.number}" }
            ) { _, clause ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = clause.number,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = clause.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = clause.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (clause.bullets.isNotEmpty()) {
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                clause.bullets.forEach { bullet ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "license_contact_cta") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = stringResource(R.string.private_license_permission_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.private_license_permission_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = {
                                openEmailIntent(
                                    context = context,
                                    email = FazaContactLinks.GMAIL,
                                    subject = "FAZA Player — Private License Inquiry"
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("private_license_contact_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.private_license_contact_cta))
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LicenseMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
    }
}
