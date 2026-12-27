package com.example.birthday

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.example.data.model.UserProfile
import com.example.ui.components.BentoTone
import com.example.ui.components.FreshSectionLabel
import com.example.ui.components.rememberBentoPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileDobSection(
    profile: UserProfile,
    onSaveDob: (String, (DobSaveResult) -> Unit) -> Unit,
    onOpenBirthdayCelebration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { BirthdayLogic.currentToday() }
    val todayUtcEndMillis = remember(today) {
        BirthdayLogic.dobToUtcMillis(today) + 86_399_999L
    }
    val minUtcMillis = remember {
        BirthdayLogic.dobToUtcMillis(LocalDob(BirthdayLogic.MIN_BIRTH_YEAR, 1, 1))
    }

    val parsedDob = remember(profile.dobIso) { BirthdayLogic.parseIsoDate(profile.dobIso) }
    val hasDob = parsedDob != null
    val changesUsed = profile.dobChangesUsed.coerceIn(0, BirthdayLogic.MAX_DOB_CHANGES)
    val remaining = BirthdayLogic.remainingChanges(changesUsed)
    val isLimitReached = hasDob && changesUsed >= BirthdayLogic.MAX_DOB_CHANGES
    val isBirthdayToday = remember(profile.dobIso, today) {
        BirthdayLogic.isBirthdayToday(profile.dobIso, today)
    }
    val daysUntil = remember(profile.dobIso, today) {
        BirthdayLogic.daysUntilNextBirthday(profile.dobIso, today)
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var pendingConfirmDobIso by remember { mutableStateOf<String?>(null) }
    var inlineFeedback by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    val palette = rememberBentoPalette(BentoTone.WARM_PEACH)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FreshSectionLabel(title = stringResource(R.string.dob_section_title))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.container,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_dob_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.badgeBg,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isBirthdayToday) Icons.Rounded.Celebration else Icons.Rounded.Cake,
                                contentDescription = null,
                                tint = palette.badgeIcon,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (hasDob) {
                                BirthdayLogic.formatDisplayDate(profile.dobIso)
                            } else {
                                stringResource(R.string.dob_not_set)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.onContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("profile_dob_value")
                        )
                        Text(
                            text = when {
                                !hasDob -> stringResource(R.string.dob_prompt_subtitle)
                                isBirthdayToday -> stringResource(R.string.dob_today_is_birthday)
                                daysUntil == 1 -> stringResource(R.string.dob_tomorrow_birthday)
                                daysUntil != null -> stringResource(R.string.dob_days_until, daysUntil)
                                else -> ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onContainer.copy(alpha = 0.78f)
                        )
                    }
                }

                // Change Counter Pill + Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isLimitReached) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                        },
                        modifier = Modifier.testTag("profile_dob_change_counter")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isLimitReached) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = stringResource(
                                    R.string.dob_changes_used_format,
                                    changesUsed,
                                    BirthdayLogic.MAX_DOB_CHANGES
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLimitReached) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isBirthdayToday) {
                            Surface(
                                onClick = onOpenBirthdayCelebration,
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_birthday_replay_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Celebration,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.dob_celebrate_cta),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                inlineFeedback = null
                                showDatePicker = true
                            },
                            enabled = !isLimitReached,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("profile_dob_edit_button")
                        ) {
                            Icon(
                                imageVector = if (isLimitReached) Icons.Rounded.Lock else Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    !hasDob -> stringResource(R.string.dob_add_cta)
                                    else -> stringResource(R.string.dob_edit_cta)
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Remaining changes or limit reached notice
                if (isLimitReached) {
                    Text(
                        text = stringResource(R.string.dob_limit_reached_message),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("profile_dob_limit_message")
                    )
                } else if (hasDob) {
                    Text(
                        text = stringResource(R.string.dob_remaining_changes_format, remaining),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onContainer.copy(alpha = 0.72f)
                    )
                }

                // Validation / save status feedback
                val msg = inlineFeedback
                if (!msg.isNullOrBlank()) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (feedbackIsError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }

                // Private server-free device backup note
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = palette.onContainer.copy(alpha = 0.65f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.dob_local_storage_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onContainer.copy(alpha = 0.68f)
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(parsedDob) {
            parsedDob?.let(BirthdayLogic::dobToUtcMillis)
                ?: BirthdayLogic.dobToUtcMillis(LocalDob(2000, 1, 1))
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            yearRange = BirthdayLogic.MIN_BIRTH_YEAR..today.year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis in minUtcMillis..todayUtcEndMillis
                }

                override fun isSelectableYear(year: Int): Boolean {
                    return year in BirthdayLogic.MIN_BIRTH_YEAR..today.year
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        if (selectedMillis == null) {
                            feedbackIsError = true
                            inlineFeedback = "Please pick a valid Date of Birth."
                            showDatePicker = false
                            return@TextButton
                        }
                        val chosen = BirthdayLogic.utcMillisToDob(selectedMillis)
                        val validationError = BirthdayLogic.validateDob(chosen, today)
                        if (validationError != null) {
                            feedbackIsError = true
                            inlineFeedback = validationError
                            showDatePicker = false
                            return@TextButton
                        }
                        val iso = BirthdayLogic.formatIsoDate(chosen.year, chosen.month, chosen.day)
                        showDatePicker = false
                        if (!hasDob) {
                            onSaveDob(iso) { result ->
                                when (result) {
                                    is DobSaveResult.Saved -> {
                                        feedbackIsError = false
                                        inlineFeedback = "Date of Birth saved (0/${BirthdayLogic.MAX_DOB_CHANGES} changes used)."
                                    }
                                    is DobSaveResult.InvalidDate -> {
                                        feedbackIsError = true
                                        inlineFeedback = result.message
                                    }
                                    DobSaveResult.LimitReached -> {
                                        feedbackIsError = true
                                        inlineFeedback = "You have reached the maximum limit of 5 DOB changes."
                                    }
                                    DobSaveResult.Unchanged -> Unit
                                }
                            }
                        } else if (iso != profile.dobIso) {
                            pendingConfirmDobIso = iso
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dob_datepicker_confirm")
                ) {
                    Text(stringResource(R.string.dob_save_cta))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val confirmIso = pendingConfirmDobIso
    if (confirmIso != null) {
        AlertDialog(
            onDismissRequest = { pendingConfirmDobIso = null },
            title = { Text(stringResource(R.string.dob_confirm_update_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(
                            R.string.dob_confirm_update_body,
                            BirthdayLogic.formatDisplayDate(confirmIso),
                            changesUsed + 1,
                            BirthdayLogic.MAX_DOB_CHANGES
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.dob_confirm_update_warning, remaining - 1),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirmDobIso = null
                        onSaveDob(confirmIso) { result ->
                            when (result) {
                                is DobSaveResult.Saved -> {
                                    feedbackIsError = false
                                    inlineFeedback = "DOB updated (${result.changesUsed}/${BirthdayLogic.MAX_DOB_CHANGES} changes used)."
                                }
                                DobSaveResult.LimitReached -> {
                                    feedbackIsError = true
                                    inlineFeedback = "You have reached the maximum limit of 5 DOB changes."
                                }
                                is DobSaveResult.InvalidDate -> {
                                    feedbackIsError = true
                                    inlineFeedback = result.message
                                }
                                DobSaveResult.Unchanged -> Unit
                            }
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dob_confirm_update_button")
                ) {
                    Text(stringResource(R.string.dob_update_confirm_cta))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingConfirmDobIso = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
