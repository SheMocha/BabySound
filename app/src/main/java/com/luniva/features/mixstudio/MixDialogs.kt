package com.luniva.features.mixstudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaNightBlue
import com.luniva.core.theme.LunivaNightBlueDeep
import com.luniva.core.theme.LunivaSoftCloud
import com.luniva.core.theme.LunivaSurfaceCard
import com.luniva.core.theme.LunivaSurfaceSoft
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.data.mix.CustomMix
import com.luniva.features.common.MixerTrackUiModel
import kotlin.math.roundToInt

private val MIX_TIMER_OPTIONS: List<Int?> = listOf(null, 15, 30, 45, 60, 90)

/**
 * Dialog for saving the current multi-sound mixer tracks as a new Custom Mix,
 * or updating an existing saved Custom Mix with clear distinction between:
 * - "Save Changes" (updates existing CustomMix record)
 * - "Save as New Mix" (creates a brand-new CustomMix record without overwriting the original)
 *
 * When saving after modifying a built-in Ready Mix, presets are NEVER overwritten and only
 * "Save as New Mix" is offered.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaveOrEditMixDialog(
    currentTracks: List<MixerTrackUiModel>,
    editingCustomMix: CustomMix?,
    isFromPreset: Boolean,
    initialSuggestedName: String,
    initialTimerMinutes: Int?,
    onSaveAsNew: (name: String, timerMinutes: Int?) -> Unit,
    onSaveChanges: (existingId: String, name: String, timerMinutes: Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val enabledTracks = remember(currentTracks) {
        val active = currentTracks.filter { it.isEnabled }
        if (active.isNotEmpty()) active else currentTracks
    }

    var mixName by remember(editingCustomMix?.id, initialSuggestedName) {
        mutableStateOf(editingCustomMix?.name ?: initialSuggestedName)
    }
    var selectedTimerMinutes by remember(editingCustomMix?.id, initialTimerMinutes) {
        mutableStateOf(editingCustomMix?.timerDurationMinutes ?: initialTimerMinutes)
    }

    val isValidName = mixName.trim().isNotEmpty() && enabledTracks.isNotEmpty()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = LunivaNightBlue,
            border = BorderStroke(1.5.dp, LunivaCreamWhite.copy(alpha = 0.25f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("save_mix_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(LunivaWarmYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (editingCustomMix != null) Icons.Rounded.Save else Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            tint = LunivaNightBlueDeep,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = stringResource(
                            id = if (editingCustomMix != null) {
                                R.string.mix_dialog_edit_title
                            } else {
                                R.string.mix_dialog_save_title
                            }
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        color = LunivaCreamWhite
                    )
                }

                if (isFromPreset && editingCustomMix == null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LunivaSurfaceCard,
                        border = BorderStroke(1.dp, LunivaWarmYellow.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = stringResource(id = R.string.mix_dialog_preset_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = LunivaSoftCloud,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                // Mix Name Text Field
                OutlinedTextField(
                    value = mixName,
                    onValueChange = { if (it.length <= 40) mixName = it },
                    label = {
                        Text(
                            text = stringResource(id = R.string.mix_dialog_name_label),
                            color = LunivaSoftCloud
                        )
                    },
                    placeholder = {
                        Text(
                            text = stringResource(id = R.string.mix_dialog_name_placeholder),
                            color = LunivaSoftCloud.copy(alpha = 0.6f)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LunivaWarmYellow,
                        unfocusedBorderColor = LunivaCreamWhite.copy(alpha = 0.35f),
                        focusedTextColor = LunivaCreamWhite,
                        unfocusedTextColor = LunivaCreamWhite,
                        cursorColor = LunivaWarmYellow,
                        focusedContainerColor = LunivaSurfaceCard,
                        unfocusedContainerColor = LunivaSurfaceCard
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mix_dialog_name_input")
                )

                // Included Sounds & Exact Volumes Preview
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${stringResource(id = R.string.mix_dialog_tracks_preview)} (${enabledTracks.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = LunivaSoftCloud
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        enabledTracks.forEach { track ->
                            val pct = (track.volume * 100f).roundToInt()
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = track.sound.backgroundColor.copy(alpha = 0.90f),
                                border = BorderStroke(1.dp, LunivaCreamWhite.copy(alpha = 0.30f))
                            ) {
                                Text(
                                    text = "${stringResource(id = track.sound.titleRes)} · $pct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LunivaCreamWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Optional Timer Duration Chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.mix_dialog_timer_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = LunivaSoftCloud
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MIX_TIMER_OPTIONS.forEach { minutes ->
                            val selected = selectedTimerMinutes == minutes
                            Surface(
                                onClick = { selectedTimerMinutes = minutes },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) LunivaWarmYellow else LunivaSurfaceCard,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) LunivaWarmYellow else LunivaCreamWhite.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier.testTag("mix_timer_chip_${minutes ?: 0}")
                            ) {
                                Text(
                                    text = if (minutes == null) {
                                        stringResource(id = R.string.player_timer_off)
                                    } else {
                                        stringResource(id = R.string.player_timer_minutes_format, minutes)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) LunivaNightBlueDeep else LunivaCreamWhite,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Action Buttons: clearly distinguish Save Changes vs Save as New Mix
                if (editingCustomMix != null) {
                    Button(
                        onClick = {
                            onSaveChanges(editingCustomMix.id, mixName.trim(), selectedTimerMinutes)
                            onDismiss()
                        },
                        enabled = isValidName,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LunivaWarmYellow,
                            contentColor = LunivaNightBlueDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("mix_dialog_save_changes_button")
                    ) {
                        Text(
                            text = stringResource(id = R.string.mix_save_changes_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            onSaveAsNew(mixName.trim(), selectedTimerMinutes)
                            onDismiss()
                        },
                        enabled = isValidName,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, LunivaCreamWhite.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LunivaCreamWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("mix_dialog_save_as_new_button")
                    ) {
                        Text(
                            text = stringResource(id = R.string.mix_save_as_new_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            onSaveAsNew(mixName.trim(), selectedTimerMinutes)
                            onDismiss()
                        },
                        enabled = isValidName,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LunivaWarmYellow,
                            contentColor = LunivaNightBlueDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("mix_dialog_save_new_button")
                    ) {
                        Text(
                            text = stringResource(
                                id = if (isFromPreset) R.string.mix_save_as_new_button else R.string.mix_save_button
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .testTag("mix_dialog_cancel_button")
                ) {
                    Text(
                        text = stringResource(id = R.string.mix_dialog_cancel),
                        color = LunivaSoftCloud
                    )
                }
            }
        }
    }
}

@Composable
fun RenameMixDialog(
    mix: CustomMix,
    onConfirmRename: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(mix.id) { mutableStateOf(mix.name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LunivaNightBlue,
        titleContentColor = LunivaCreamWhite,
        textContentColor = LunivaSoftCloud,
        title = {
            Text(
                text = stringResource(id = R.string.mix_dialog_rename_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 40) name = it },
                singleLine = true,
                label = {
                    Text(
                        text = stringResource(id = R.string.mix_dialog_name_label),
                        color = LunivaSoftCloud
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LunivaWarmYellow,
                    unfocusedBorderColor = LunivaCreamWhite.copy(alpha = 0.35f),
                    focusedTextColor = LunivaCreamWhite,
                    unfocusedTextColor = LunivaCreamWhite,
                    cursorColor = LunivaWarmYellow,
                    focusedContainerColor = LunivaSurfaceCard,
                    unfocusedContainerColor = LunivaSurfaceCard
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mix_rename_input")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmRename(name.trim())
                    onDismiss()
                },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LunivaWarmYellow,
                    contentColor = LunivaNightBlueDeep
                ),
                modifier = Modifier.testTag("mix_rename_confirm_button")
            ) {
                Text(text = stringResource(id = R.string.mix_dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(id = R.string.mix_dialog_cancel),
                    color = LunivaSoftCloud
                )
            }
        }
    )
}

@Composable
fun DeleteMixConfirmationDialog(
    mix: CustomMix,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LunivaNightBlue,
        titleContentColor = LunivaCreamWhite,
        textContentColor = LunivaSoftCloud,
        title = {
            Text(
                text = stringResource(id = R.string.mix_dialog_delete_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = stringResource(id = R.string.mix_dialog_delete_body, mix.name),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmDelete()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE05263),
                    contentColor = LunivaCreamWhite
                ),
                modifier = Modifier.testTag("mix_delete_confirm_button")
            ) {
                Text(text = stringResource(id = R.string.mix_dialog_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("mix_delete_cancel_button")
            ) {
                Text(
                    text = stringResource(id = R.string.mix_dialog_cancel),
                    color = LunivaSoftCloud
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateNewMixChooserSheet(
    hasCurrentTracks: Boolean,
    onStartEmptyMix: () -> Unit,
    onSaveCurrentMix: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LunivaNightBlue,
        contentColor = LunivaCreamWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(id = R.string.mix_studio_new_mix),
                style = MaterialTheme.typography.headlineSmall,
                color = LunivaCreamWhite
            )

            Surface(
                onClick = {
                    onDismiss()
                    onStartEmptyMix()
                },
                shape = RoundedCornerShape(22.dp),
                color = LunivaSurfaceCard,
                border = BorderStroke(1.2.dp, LunivaCreamWhite.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mix_create_empty_option")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(LunivaWarmYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = LunivaNightBlueDeep,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(id = R.string.mix_studio_start_empty),
                            style = MaterialTheme.typography.titleMedium,
                            color = LunivaCreamWhite
                        )
                        Text(
                            text = stringResource(id = R.string.mix_studio_start_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = LunivaSoftCloud
                        )
                    }
                }
            }

            if (hasCurrentTracks) {
                Surface(
                    onClick = {
                        onDismiss()
                        onSaveCurrentMix()
                    },
                    shape = RoundedCornerShape(22.dp),
                    color = LunivaSurfaceSoft,
                    border = BorderStroke(1.2.dp, LunivaWarmYellow.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mix_create_from_current_option")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF23A9B5)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = LunivaCreamWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(id = R.string.mix_studio_use_current),
                                style = MaterialTheme.typography.titleMedium,
                                color = LunivaCreamWhite
                            )
                            Text(
                                text = stringResource(id = R.string.mix_studio_use_current_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = LunivaSoftCloud
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
