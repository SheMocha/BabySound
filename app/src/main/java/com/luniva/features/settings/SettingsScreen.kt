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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaNightBlue
import com.luniva.core.theme.LunivaNightBlueDeep
import com.luniva.core.theme.LunivaSoftCloud
import com.luniva.core.theme.LunivaSurfaceCard
import com.luniva.core.theme.LunivaSurfaceSoft
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.core.theme.SoundBgForestGreen
import com.luniva.core.theme.SoundBgTurquoise
import com.luniva.features.common.LunivaUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: LunivaUiState,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onFadeOutChanged: (Boolean) -> Unit,
    onDefaultVolumeChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(LunivaNightBlue, LunivaNightBlueDeep)
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding()
                .then(if (!hasMiniPlayer) Modifier.navigationBarsPadding() else Modifier)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = LunivaSurfaceCard,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("settings_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back),
                            tint = LunivaCreamWhite
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = stringResource(id = R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = LunivaCreamWhite
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("settings_list"),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 6.dp,
                    bottom = if (hasMiniPlayer) 104.dp else 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Timer & Audio
                item {
                    MinimalSettingsBlock(
                        title = stringResource(id = R.string.settings_timer_section),
                        icon = Icons.Rounded.Timer,
                        iconTint = LunivaWarmYellow
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.settings_fade_out_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = LunivaCreamWhite
                                )
                                Text(
                                    text = stringResource(id = R.string.settings_fade_out_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LunivaSoftCloud
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = uiState.timerFadeOutEnabled,
                                onCheckedChange = onFadeOutChanged,
                                modifier = Modifier.testTag("settings_fade_out_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = LunivaNightBlueDeep,
                                    checkedTrackColor = LunivaWarmYellow,
                                    uncheckedThumbColor = LunivaSoftCloud,
                                    uncheckedTrackColor = LunivaNightBlueDeep
                                )
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(id = R.string.settings_default_volume),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = LunivaCreamWhite
                                )
                                Text(
                                    text = "${(uiState.defaultVolume * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LunivaWarmYellow
                                )
                            }
                            Slider(
                                value = uiState.defaultVolume,
                                onValueChange = onDefaultVolumeChanged,
                                valueRange = 0.05f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = LunivaWarmYellow,
                                    activeTrackColor = LunivaWarmYellow,
                                    inactiveTrackColor = LunivaSurfaceSoft
                                ),
                                modifier = Modifier.testTag("settings_default_volume_slider")
                            )
                        }
                    }
                }

                // Language
                item {
                    MinimalSettingsBlock(
                        title = stringResource(id = R.string.settings_language_label),
                        icon = Icons.Rounded.Language,
                        iconTint = SoundBgTurquoise
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_language_value),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LunivaSoftCloud
                        )
                    }
                }

                // Premium Status (Honest Phase 3 note)
                item {
                    MinimalSettingsBlock(
                        title = stringResource(id = R.string.settings_premium_section),
                        icon = Icons.Rounded.WorkspacePremium,
                        iconTint = LunivaWarmYellow
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(id = R.string.settings_premium_status_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = LunivaCreamWhite
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(id = R.string.settings_premium_status_value),
                                style = MaterialTheme.typography.bodySmall,
                                color = LunivaSoftCloud
                            )
                        }
                    }
                }

                // Safe Listening & Version
                item {
                    MinimalSettingsBlock(
                        title = stringResource(id = R.string.settings_legal_section),
                        icon = Icons.Rounded.Shield,
                        iconTint = SoundBgForestGreen
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_safety_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LunivaSoftCloud
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(id = R.string.settings_version_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = LunivaCreamWhite
                            )
                            Text(
                                text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LunivaSoftCloud
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalSettingsBlock(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = LunivaSurfaceCard,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = LunivaCreamWhite
                )
            }
            content()
        }
    }
}
