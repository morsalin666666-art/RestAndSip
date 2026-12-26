package com.restandsip.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.restandsip.app.R
import com.restandsip.app.domain.usecase.RecommendationCalculator
import java.util.Locale

/**
 * Simple dialog asking for Age and Weight (kg) after optional sign-in (or offline profile setup),
 * live-calculating gentle water target and screen-break recommendations.
 */
@Composable
fun ProfileSetupDialog(
    initialAge: Int?,
    initialWeightKg: Int?,
    onDismiss: () -> Unit,
    onSave: (age: Int, weightKg: Int, applySuggestions: Boolean, suggestedWaterMl: Int, suggestedBreakMin: Int) -> Unit
) {
    var ageInput by remember { mutableStateOf(initialAge?.toString().orEmpty()) }
    var weightInput by remember { mutableStateOf(initialWeightKg?.toString().orEmpty()) }
    var showError by remember { mutableStateOf(false) }

    val parsedAge = ageInput.toIntOrNull()
    val parsedWeight = weightInput.toIntOrNull()
    val validInputs = parsedAge != null && parsedAge in 10..120 && parsedWeight != null && parsedWeight in 25..250
    val recommendation = if (validInputs) {
        RecommendationCalculator.calculate(parsedAge!!, parsedWeight!!)
    } else {
        null
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Text(
                    text = stringResource(R.string.profile_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.profile_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = ageInput,
                        onValueChange = {
                            if (it.length <= 3 && it.all(Char::isDigit)) {
                                ageInput = it
                                showError = false
                            }
                        },
                        label = { Text(stringResource(R.string.profile_age_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = {
                            if (it.length <= 3 && it.all(Char::isDigit)) {
                                weightInput = it
                                showError = false
                            }
                        },
                        label = { Text(stringResource(R.string.profile_weight_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                if (showError) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.profile_validation_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (recommendation != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.profile_suggestion_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val waterLiters = String.format(
                                Locale.getDefault(),
                                stringResource(R.string.unit_liters_fmt),
                                recommendation.suggestedWaterTargetMl / 1000f
                            )
                            Text(
                                text = stringResource(R.string.profile_suggestion_water_fmt, waterLiters),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (recommendation.isWaterClampedToMin || recommendation.isWaterClampedToMax) {
                                Text(
                                    text = stringResource(
                                        R.string.profile_suggestion_water_raw_fmt,
                                        recommendation.rawWaterEstimateMl / 1000f
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(
                                    R.string.profile_suggestion_break_fmt,
                                    recommendation.suggestedBreakIntervalMinutes
                                ),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (validInputs && recommendation != null) {
                            onSave(
                                parsedAge!!,
                                parsedWeight!!,
                                true,
                                recommendation.suggestedWaterTargetMl,
                                recommendation.suggestedBreakIntervalMinutes
                            )
                        } else {
                            showError = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.profile_suggestion_apply_btn))
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.cancel))
                    }

                    OutlinedButton(
                        onClick = {
                            if (validInputs && recommendation != null) {
                                onSave(
                                    parsedAge!!,
                                    parsedWeight!!,
                                    false,
                                    recommendation.suggestedWaterTargetMl,
                                    recommendation.suggestedBreakIntervalMinutes
                                )
                            } else {
                                showError = true
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.profile_save_only_btn))
                    }
                }
            }
        }
    }
}
