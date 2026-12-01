package com.luniva.features.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.audio.timer.SleepTimerState
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaMutedCloud
import com.luniva.core.theme.LunivaNightBlue
import com.luniva.core.theme.LunivaNightBlueDeep
import com.luniva.core.theme.LunivaSoftCloud
import com.luniva.core.theme.LunivaSurfaceCard
import com.luniva.core.theme.LunivaSurfaceSoft
import com.luniva.core.theme.LunivaWarmYellow

private val TIMER_PRESETS_MINUTES = listOf(15, 30, 45, 60, 90)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SleepTimerSheet(
    timerState: SleepTimerState,
    defaultTimerMinutes: Int,
    fadeOutEnabled: Boolean,
    onSelectDurationMinutes: (Int) -> Unit,
    onToggleFadeOut: (Boolean) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customMinutesText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LunivaNightBlue,
        contentColor = LunivaCreamWhite,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = LunivaWarmYellow
                )
                Column {
                    Text(
                        text = stringResource(id = R.string.player_timer_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = LunivaCreamWhite
                    )
                    if (timerState.isActive) {
                        Text(
                            text = stringResource(
                                id = R.string.player_timer_remaining,
                                timerState.formattedRemaining()
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LunivaWarmYellow
                        )
                    }
                }
            }

            // Preset pills: 15, 30, 45, 60, 90 min (highlights user's default timer duration)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TIMER_PRESETS_MINUTES.forEach { minutes ->
                    val isDefault = minutes == defaultTimerMinutes
                    Surface(
                        onClick = {
                            onSelectDurationMinutes(minutes)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("timer_preset_$minutes"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDefault) LunivaWarmYellow else LunivaSurfaceCard,
                        border = BorderStroke(
                            width = if (isDefault) 1.5.dp else 1.dp,
                            color = if (isDefault) LunivaCreamWhite else LunivaMutedCloud.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(id = R.string.player_timer_minutes_format, minutes),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDefault) LunivaNightBlueDeep else LunivaCreamWhite
                            )
                            if (isDefault) {
                                Text(
                                    text = "★",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LunivaNightBlueDeep
                                )
                            }
                        }
                    }
                }
            }

            // Custom duration input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = customMinutesText,
                    onValueChange = { input ->
                        customMinutesText = input.filter { it.isDigit() }.take(3)
                    },
                    label = { Text(text = stringResource(id = R.string.player_timer_custom)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LunivaWarmYellow,
                        unfocusedBorderColor = LunivaMutedCloud.copy(alpha = 0.45f),
                        focusedTextColor = LunivaCreamWhite,
                        unfocusedTextColor = LunivaCreamWhite,
                        focusedLabelColor = LunivaWarmYellow,
                        unfocusedLabelColor = LunivaSoftCloud
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("timer_custom_input")
                )

                val parsedCustom = customMinutesText.toIntOrNull()
                Button(
                    onClick = {
                        if (parsedCustom != null && parsedCustom in 1..480) {
                            onSelectDurationMinutes(parsedCustom)
                            onDismiss()
                        }
                    },
                    enabled = parsedCustom != null && parsedCustom in 1..480,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LunivaWarmYellow,
                        contentColor = LunivaNightBlueDeep,
                        disabledContainerColor = LunivaSurfaceSoft,
                        disabledContentColor = LunivaMutedCloud
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("timer_custom_apply")
                ) {
                    Text(
                        text = stringResource(id = R.string.player_timer_apply),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Gradual fade-out toggle
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = LunivaSurfaceCard,
                border = BorderStroke(1.dp, LunivaMutedCloud.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(id = R.string.player_timer_fade_out),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LunivaCreamWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = fadeOutEnabled,
                        onCheckedChange = onToggleFadeOut,
                        modifier = Modifier.testTag("timer_fade_out_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = LunivaNightBlueDeep,
                            checkedTrackColor = LunivaWarmYellow,
                            uncheckedThumbColor = LunivaSoftCloud,
                            uncheckedTrackColor = LunivaNightBlueDeep
                        )
                    )
                }
            }

            if (timerState.isActive) {
                OutlinedButton(
                    onClick = {
                        onCancelTimer()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, LunivaCreamWhite.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("timer_cancel_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TimerOff,
                        contentDescription = null,
                        tint = LunivaCreamWhite
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.player_timer_cancel),
                        color = LunivaCreamWhite
                    )
                }
            }
        }
    }
}
