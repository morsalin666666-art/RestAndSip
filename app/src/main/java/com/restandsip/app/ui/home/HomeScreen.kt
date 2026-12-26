package com.restandsip.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.restandsip.app.R
import com.restandsip.app.domain.model.ScreenBreakPresets
import com.restandsip.app.domain.model.WaterPresets
import com.restandsip.app.ui.components.AccessibleChipRow
import com.restandsip.app.ui.components.ToggleCardHeader
import com.restandsip.app.ui.components.WaterProgressRing
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onToggleScreenBreak: (Boolean) -> Unit,
    onSelectScreenBreakInterval: (Int) -> Unit,
    onDismissBreak: () -> Unit,
    onToggleWaterReminder: (Boolean) -> Unit,
    onSelectWaterTarget: (Int) -> Unit,
    onSelectWaterInterval: (Int) -> Unit,
    onSelectWaterCupSize: (Int) -> Unit,
    onConfirmWater: () -> Unit,
    onUndoWater: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // App Title Header
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Gentle notification permission prompt (Android 13+)
        if (!hasNotificationPermission) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.notif_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = stringResource(R.string.notif_permission_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRequestNotificationPermission,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.notif_permission_button))
                        }
                    }
                }
            }
        }

        // FEATURE A: Continuous Screen-On Break Reminder Card
        item {
            ScreenBreakCard(
                uiState = uiState,
                onToggle = onToggleScreenBreak,
                onSelectInterval = onSelectScreenBreakInterval,
                onDismissBreak = onDismissBreak
            )
        }

        // FEATURE B: Daily Water Intake Reminder & Tracker Card
        item {
            WaterTrackerCard(
                uiState = uiState,
                onToggleReminder = onToggleWaterReminder,
                onSelectTarget = onSelectWaterTarget,
                onSelectInterval = onSelectWaterInterval,
                onSelectCupSize = onSelectWaterCupSize,
                onConfirmWater = onConfirmWater,
                onUndoWater = onUndoWater
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ScreenBreakCard(
    uiState: HomeUiState,
    onToggle: (Boolean) -> Unit,
    onSelectInterval: (Int) -> Unit,
    onDismissBreak: () -> Unit
) {
    val enabled = uiState.settings.screenBreakEnabled
    val intervalMinutes = uiState.settings.screenBreakIntervalMinutes
    val breakState = uiState.screenBreakState

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            ToggleCardHeader(
                icon = Icons.Rounded.Visibility,
                iconTint = MaterialTheme.colorScheme.primary,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                title = stringResource(R.string.screen_break_title),
                subtitle = stringResource(R.string.screen_break_subtitle),
                checked = enabled,
                onCheckedChange = onToggle
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (enabled) {
                if (breakState.isBreakDue) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.screen_break_due_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.screen_break_due_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                } else {
                    val elapsedText = formatDurationMmSs(breakState.elapsedSeconds)
                    val targetText = formatDurationMmSs(breakState.targetSeconds)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = elapsedText,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.screen_break_elapsed_fmt, elapsedText, targetText),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { breakState.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )

                    if (!breakState.isScreenOn) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.screen_break_paused_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (breakState.isBreakDue) {
                    Button(
                        onClick = onDismissBreak,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_took_break))
                    }
                } else {
                    OutlinedButton(
                        onClick = onDismissBreak,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_took_break))
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.screen_break_off_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            AccessibleChipRow(
                label = stringResource(R.string.screen_break_limit_label),
                options = ScreenBreakPresets.INTERVAL_MINUTES,
                selectedOption = intervalMinutes,
                optionLabel = { minutes ->
                    if (minutes == 30) stringResource(R.string.interval_30_min)
                    else stringResource(R.string.interval_1_hr)
                },
                onSelect = onSelectInterval,
                accentColor = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.screen_break_today_count, uiState.todayLog.screenBreaksCompleted),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WaterTrackerCard(
    uiState: HomeUiState,
    onToggleReminder: (Boolean) -> Unit,
    onSelectTarget: (Int) -> Unit,
    onSelectInterval: (Int) -> Unit,
    onSelectCupSize: (Int) -> Unit,
    onConfirmWater: () -> Unit,
    onUndoWater: () -> Unit
) {
    val settings = uiState.settings
    val log = uiState.todayLog
    val targetLitersText = String.format(
        Locale.getDefault(),
        stringResource(R.string.unit_liters_fmt),
        settings.waterDailyTargetMl / 1000f
    )
    val intakeLitersText = String.format(
        Locale.getDefault(),
        stringResource(R.string.unit_liters_fmt),
        log.waterIntakeMl / 1000f
    )
    val ringColor = if (log.isWaterGoalMet) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.secondary
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            ToggleCardHeader(
                icon = Icons.Rounded.WaterDrop,
                iconTint = MaterialTheme.colorScheme.secondary,
                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                title = stringResource(R.string.water_title),
                subtitle = stringResource(R.string.water_subtitle),
                checked = settings.waterReminderEnabled,
                onCheckedChange = onToggleReminder
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Centered classic progress ring + status text
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WaterProgressRing(
                    progress = log.waterProgressFraction,
                    primaryText = intakeLitersText,
                    secondaryText = stringResource(R.string.water_progress_of, targetLitersText),
                    progressColor = ringColor
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.water_cups_today, log.waterCupsCount),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (log.isWaterGoalMet) {
                    Text(
                        text = stringResource(R.string.water_goal_met),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                } else {
                    val remainingText = String.format(
                        Locale.getDefault(),
                        stringResource(R.string.unit_liters_fmt),
                        log.waterRemainingMl / 1000f
                    )
                    Text(
                        text = stringResource(R.string.water_remaining_fmt, remainingText),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Big, unmistakable "I Drank Water" confirmation button
            Button(
                onClick = onConfirmWater,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_i_drank_water_amount, settings.waterCupSizeMl),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (uiState.canUndoLastWater) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(
                        onClick = onUndoWater,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_undo_last))
                    }
                }
            }

            if (!settings.waterReminderEnabled) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.water_reminder_off_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            AccessibleChipRow(
                label = stringResource(R.string.water_target_label),
                options = WaterPresets.TARGET_ML_OPTIONS,
                selectedOption = settings.waterDailyTargetMl,
                optionLabel = { ml ->
                    String.format(Locale.getDefault(), stringResource(R.string.unit_liters_fmt), ml / 1000f)
                },
                onSelect = onSelectTarget,
                accentColor = MaterialTheme.colorScheme.secondary,
                scrollable = true
            )

            Spacer(modifier = Modifier.height(14.dp))

            AccessibleChipRow(
                label = stringResource(R.string.water_interval_label),
                options = WaterPresets.INTERVAL_MINUTES_OPTIONS,
                selectedOption = settings.waterReminderIntervalMinutes,
                optionLabel = { minutes ->
                    when (minutes) {
                        30 -> stringResource(R.string.interval_30_min)
                        60 -> stringResource(R.string.interval_1_hr)
                        else -> stringResource(R.string.interval_2_hr)
                    }
                },
                onSelect = onSelectInterval,
                accentColor = MaterialTheme.colorScheme.secondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            AccessibleChipRow(
                label = stringResource(R.string.water_cup_size_label),
                options = WaterPresets.CUP_SIZE_ML_OPTIONS,
                selectedOption = settings.waterCupSizeMl,
                optionLabel = { ml -> stringResource(R.string.unit_ml, ml) },
                onSelect = onSelectCupSize,
                accentColor = MaterialTheme.colorScheme.secondary,
                scrollable = true
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.water_midnight_note),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatDurationMmSs(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
}
