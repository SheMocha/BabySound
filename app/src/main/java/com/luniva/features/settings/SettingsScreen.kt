package com.luniva.features.settings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.luniva.core.theme.LunivaBackground
import com.luniva.core.theme.LunivaOutline
import com.luniva.core.theme.LunivaPrimaryAccent
import com.luniva.core.theme.LunivaSecondaryAccent
import com.luniva.core.theme.LunivaSurface
import com.luniva.core.theme.LunivaSurfaceElevated
import com.luniva.core.theme.LunivaTextPrimary
import com.luniva.core.theme.LunivaTextSecondary
import com.luniva.features.common.LunivaUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: LunivaUiState,
    onFadeOutChanged: (Boolean) -> Unit,
    onDefaultVolumeChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LunivaBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    text = stringResource(id = R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = LunivaTextPrimary
                )
            }

            // Audio & Timer Preferences
            item {
                SettingsCard(
                    title = stringResource(id = R.string.settings_audio_section),
                    icon = Icons.Rounded.Tune
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(id = R.string.settings_fade_out_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = LunivaTextPrimary
                            )
                            Text(
                                text = stringResource(id = R.string.settings_fade_out_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = LunivaTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = uiState.timerFadeOutEnabled,
                            onCheckedChange = onFadeOutChanged,
                            modifier = Modifier.testTag("settings_fade_out_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = LunivaBackground,
                                checkedTrackColor = LunivaPrimaryAccent,
                                uncheckedThumbColor = LunivaTextSecondary,
                                uncheckedTrackColor = LunivaBackground
                            )
                        )
                    }

                    HorizontalDivider(color = LunivaOutline.copy(alpha = 0.7f))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(id = R.string.settings_default_volume),
                                style = MaterialTheme.typography.titleSmall,
                                color = LunivaTextPrimary
                            )
                            Text(
                                text = "${(uiState.defaultVolume * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = LunivaPrimaryAccent
                            )
                        }
                        Slider(
                            value = uiState.defaultVolume,
                            onValueChange = onDefaultVolumeChanged,
                            valueRange = 0.05f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = LunivaPrimaryAccent,
                                activeTrackColor = LunivaPrimaryAccent,
                                inactiveTrackColor = LunivaSurfaceElevated
                            ),
                            modifier = Modifier.testTag("settings_default_volume_slider")
                        )
                    }
                }
            }

            // Safe Listening Guidance & Non-Medical Disclosure
            item {
                SettingsCard(
                    title = stringResource(id = R.string.settings_safety_section),
                    icon = Icons.Rounded.Shield,
                    iconTint = LunivaSecondaryAccent
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_safety_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LunivaTextSecondary
                    )
                }
            }

            // Transparent Milestone Status & Version
            item {
                SettingsCard(
                    title = stringResource(id = R.string.settings_roadmap_section),
                    icon = Icons.Rounded.Info
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_roadmap_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = LunivaTextSecondary
                    )

                    HorizontalDivider(color = LunivaOutline.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_version_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = LunivaTextPrimary
                        )
                        Text(
                            text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LunivaTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color = LunivaPrimaryAccent,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = LunivaSurface,
        border = BorderStroke(1.dp, LunivaOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = LunivaTextPrimary
                )
            }
            content()
        }
    }
}
