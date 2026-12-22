package com.example.browser.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.RemoveModerator
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.model.AdBlockRuleType
import com.example.browser.model.BrowserCustomBlockRule

private val ElementSelectorPresets = listOf(
    ".ad-banner",
    "[id*=\"popup\"]",
    ".promo-overlay",
    ".sponsored-box"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowserCustomBlockOverlay(
    rules: List<BrowserCustomBlockRule>,
    onBack: () -> Unit,
    onSaveRule: (
        id: Long,
        type: AdBlockRuleType,
        pattern: String,
        targetDomain: String,
        enabled: Boolean
    ) -> Boolean,
    onToggleRule: (id: Long, enabled: Boolean) -> Unit,
    onDeleteRule: (id: Long) -> Unit
) {
    var selectedFilter by remember { mutableStateOf<AdBlockRuleType?>(null) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<BrowserCustomBlockRule?>(null) }
    var initialRuleType by remember { mutableStateOf(AdBlockRuleType.BLOCK_WEBSITE) }

    val filteredRules = remember(rules, selectedFilter) {
        if (selectedFilter == null) rules else rules.filter { it.type == selectedFilter }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("browser_custom_block_screen")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
            BrowserOverlayTopBar(
                title = stringResource(R.string.browser_adblock_custom_block_title),
                onBack = onBack,
                trailingAction = {
                    IconButton(
                        onClick = {
                            editingRule = null
                            initialRuleType = selectedFilter ?: AdBlockRuleType.BLOCK_WEBSITE
                            showAddEditDialog = true
                        },
                        modifier = Modifier.testTag("browser_custom_block_add")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.browser_adblock_add_rule_cd)
                        )
                    }
                }
            )
            HorizontalDivider()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text(stringResource(R.string.browser_adblock_filter_all)) },
                        modifier = Modifier.testTag("browser_custom_filter_ALL")
                    )
                    AdBlockRuleType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedFilter == type,
                            onClick = { selectedFilter = type },
                            label = { Text(ruleTypeLabel(type)) },
                            modifier = Modifier.testTag("browser_custom_filter_${type.name}")
                        )
                    }
                }

                // Quick-add buttons for the four Custom Block rule categories
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AdBlockRuleType.entries.forEach { type ->
                        AssistChip(
                            onClick = {
                                editingRule = null
                                initialRuleType = type
                                showAddEditDialog = true
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(ruleTypeLabel(type)) },
                            modifier = Modifier.testTag("browser_quick_add_${type.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (filteredRules.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.browser_adblock_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.browser_adblock_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        FilledTonalButton(
                            onClick = {
                                editingRule = null
                                initialRuleType = selectedFilter ?: AdBlockRuleType.BLOCK_WEBSITE
                                showAddEditDialog = true
                            },
                            modifier = Modifier.testTag("browser_empty_add_rule_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(stringResource(R.string.browser_adblock_add_rule_title))
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredRules, key = { it.id }) { rule ->
                            CustomBlockRuleCard(
                                rule = rule,
                                onToggle = { enabled -> onToggleRule(rule.id, enabled) },
                                onEdit = {
                                    editingRule = rule
                                    initialRuleType = rule.type
                                    showAddEditDialog = true
                                },
                                onDelete = { onDeleteRule(rule.id) }
                            )
                        }
                    }
                }
            }
        }
    }

        if (showAddEditDialog) {
            AddEditCustomBlockRuleDialog(
                existingRule = editingRule,
                defaultType = initialRuleType,
                onDismiss = { showAddEditDialog = false },
                onConfirm = { type, pattern, targetDomain ->
                    val rule = editingRule
                    val ok = onSaveRule(
                        rule?.id ?: 0L,
                        type,
                        pattern,
                        targetDomain,
                        rule?.enabled ?: true
                    )
                    if (ok) {
                        showAddEditDialog = false
                    }
                    ok
                }
            )
        }
    }
}

@Composable
private fun CustomBlockRuleCard(
    rule: BrowserCustomBlockRule,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeBg = when (rule.type) {
        AdBlockRuleType.BLOCK_WEBSITE -> MaterialTheme.colorScheme.errorContainer
        AdBlockRuleType.BLOCK_ELEMENT -> MaterialTheme.colorScheme.secondaryContainer
        AdBlockRuleType.CUSTOM_URL_FILTER -> MaterialTheme.colorScheme.primaryContainer
        AdBlockRuleType.WHITELIST_WEBSITE -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val badgeText = when (rule.type) {
        AdBlockRuleType.BLOCK_WEBSITE -> MaterialTheme.colorScheme.onErrorContainer
        AdBlockRuleType.BLOCK_ELEMENT -> MaterialTheme.colorScheme.onSecondaryContainer
        AdBlockRuleType.CUSTOM_URL_FILTER -> MaterialTheme.colorScheme.onPrimaryContainer
        AdBlockRuleType.WHITELIST_WEBSITE -> MaterialTheme.colorScheme.onTertiaryContainer
    }
    val badgeIcon = when (rule.type) {
        AdBlockRuleType.BLOCK_WEBSITE -> Icons.Rounded.Block
        AdBlockRuleType.BLOCK_ELEMENT -> Icons.Rounded.Tune
        AdBlockRuleType.CUSTOM_URL_FILTER -> Icons.Rounded.FilterList
        AdBlockRuleType.WHITELIST_WEBSITE -> Icons.Rounded.VerifiedUser
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("browser_rule_card_${rule.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeText,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = ruleTypeLabel(rule.type),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeText
                        )
                    }
                }
                Text(
                    text = rule.pattern,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (rule.type == AdBlockRuleType.BLOCK_ELEMENT) {
                    Text(
                        text = if (rule.targetDomain.isNotBlank()) {
                            stringResource(R.string.browser_adblock_applies_on_domain, rule.targetDomain)
                        } else {
                            stringResource(R.string.browser_adblock_applies_all_sites)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Switch(
                checked = rule.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("browser_rule_toggle_${rule.id}")
            )
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("browser_rule_edit_${rule.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.browser_adblock_edit_rule_cd),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("browser_rule_delete_${rule.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.browser_adblock_delete_rule_cd),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddEditCustomBlockRuleDialog(
    existingRule: BrowserCustomBlockRule?,
    defaultType: AdBlockRuleType,
    onDismiss: () -> Unit,
    onConfirm: (AdBlockRuleType, String, String) -> Boolean
) {
    var selectedType by remember(existingRule, defaultType) {
        mutableStateOf(existingRule?.type ?: defaultType)
    }
    var patternText by remember(existingRule) {
        mutableStateOf(existingRule?.pattern.orEmpty())
    }
    var targetDomainText by remember(existingRule) {
        mutableStateOf(existingRule?.targetDomain.orEmpty())
    }
    var showValidationError by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .imePadding()
            .padding(24.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(
                        if (existingRule == null) R.string.browser_adblock_add_rule_title
                        else R.string.browser_adblock_edit_rule_title
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.browser_adblock_rule_type_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AdBlockRuleType.entries.chunked(2).forEach { rowTypes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowTypes.forEach { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = {
                                        selectedType = type
                                        showValidationError = false
                                    },
                                    label = {
                                        Text(
                                            text = ruleTypeLabel(type),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("browser_dialog_type_${type.name}")
                                )
                            }
                        }
                    }
                }

                val patternLabel = when (selectedType) {
                    AdBlockRuleType.BLOCK_WEBSITE -> stringResource(R.string.browser_adblock_domain_label)
                    AdBlockRuleType.BLOCK_ELEMENT -> stringResource(R.string.browser_adblock_selector_label)
                    AdBlockRuleType.CUSTOM_URL_FILTER -> stringResource(R.string.browser_adblock_url_filter_label)
                    AdBlockRuleType.WHITELIST_WEBSITE -> stringResource(R.string.browser_adblock_whitelist_label)
                }
                val patternHint = when (selectedType) {
                    AdBlockRuleType.BLOCK_WEBSITE -> stringResource(R.string.browser_adblock_domain_hint)
                    AdBlockRuleType.BLOCK_ELEMENT -> stringResource(R.string.browser_adblock_selector_hint)
                    AdBlockRuleType.CUSTOM_URL_FILTER -> stringResource(R.string.browser_adblock_url_filter_hint)
                    AdBlockRuleType.WHITELIST_WEBSITE -> stringResource(R.string.browser_adblock_whitelist_hint)
                }

                OutlinedTextField(
                    value = patternText,
                    onValueChange = {
                        patternText = it
                        showValidationError = false
                    },
                    label = { Text(patternLabel) },
                    placeholder = { Text(patternHint) },
                    singleLine = true,
                    isError = showValidationError,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("browser_rule_pattern_input")
                )

                if (selectedType == AdBlockRuleType.BLOCK_ELEMENT) {
                    OutlinedTextField(
                        value = targetDomainText,
                        onValueChange = { targetDomainText = it },
                        label = { Text(stringResource(R.string.browser_adblock_target_domain_label)) },
                        placeholder = { Text(stringResource(R.string.browser_adblock_target_domain_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("browser_rule_domain_input")
                    )

                    Text(
                        text = stringResource(R.string.browser_adblock_presets_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ElementSelectorPresets.chunked(2).forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowPresets.forEach { preset ->
                                    AssistChip(
                                        onClick = {
                                            patternText = preset
                                            showValidationError = false
                                        },
                                        label = {
                                            Text(
                                                text = preset,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (showValidationError) {
                    val errorMsg = when (selectedType) {
                        AdBlockRuleType.BLOCK_WEBSITE,
                        AdBlockRuleType.WHITELIST_WEBSITE -> stringResource(R.string.browser_adblock_invalid_domain)
                        AdBlockRuleType.BLOCK_ELEMENT -> stringResource(R.string.browser_adblock_invalid_selector)
                        AdBlockRuleType.CUSTOM_URL_FILTER -> stringResource(R.string.browser_adblock_invalid_url_filter)
                    }
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.browser_action_cancel))
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Button(
                        onClick = {
                            val saved = onConfirm(selectedType, patternText, targetDomainText)
                            if (!saved) {
                                showValidationError = true
                            }
                        },
                        modifier = Modifier.testTag("browser_rule_save_btn")
                    ) {
                        Text(stringResource(R.string.browser_action_save))
                    }
                }
            }
        }
    }
}

@Composable
fun BrowserSiteAdBlockDialog(
    siteHost: String,
    blockedOnPage: Int,
    adBlockEnabled: Boolean,
    isSiteWhitelisted: Boolean,
    onDismiss: () -> Unit,
    onToggleGlobalAdBlock: (Boolean) -> Unit,
    onToggleWhitelistCurrentSite: () -> Unit,
    onOpenCustomBlock: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val protectionActive = adBlockEnabled && !isSiteWhitelisted

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(24.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = when {
                            !adBlockEnabled -> Icons.Rounded.Shield
                            isSiteWhitelisted -> Icons.Rounded.RemoveModerator
                            else -> Icons.Rounded.GppGood
                        },
                        contentDescription = null,
                        tint = if (protectionActive) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = siteHost.ifBlank { stringResource(R.string.browser_adblock_site_dialog_title) },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (protectionActive) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = when {
                                !adBlockEnabled -> stringResource(R.string.browser_adblock_site_status_off)
                                isSiteWhitelisted -> stringResource(R.string.browser_adblock_site_status_whitelisted)
                                else -> stringResource(R.string.browser_adblock_site_status_active)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.browser_adblock_site_blocked_count, blockedOnPage),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.browser_adblock_toggle_title),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Switch(
                        checked = adBlockEnabled,
                        onCheckedChange = onToggleGlobalAdBlock,
                        modifier = Modifier.testTag("browser_site_dialog_adblock_switch")
                    )
                }

                if (siteHost.isNotBlank()) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.browser_adblock_disable_on_site_label),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.browser_adblock_disable_on_site_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isSiteWhitelisted,
                            onCheckedChange = { onToggleWhitelistCurrentSite() },
                            modifier = Modifier.testTag("browser_site_dialog_whitelist_switch")
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenCustomBlock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("browser_site_dialog_manage_custom")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(R.string.browser_adblock_manage_custom_btn))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.browser_action_close))
                    }
                }
            }
        }
    }
}

@Composable
private fun ruleTypeLabel(type: AdBlockRuleType): String = when (type) {
    AdBlockRuleType.BLOCK_WEBSITE -> stringResource(R.string.browser_adblock_type_block_website)
    AdBlockRuleType.BLOCK_ELEMENT -> stringResource(R.string.browser_adblock_type_block_element)
    AdBlockRuleType.CUSTOM_URL_FILTER -> stringResource(R.string.browser_adblock_type_custom_url)
    AdBlockRuleType.WHITELIST_WEBSITE -> stringResource(R.string.browser_adblock_type_whitelist)
}
