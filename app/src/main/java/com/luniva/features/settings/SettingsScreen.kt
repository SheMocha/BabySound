package com.luniva.features.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.luniva.core.utils.AppLanguage
import com.luniva.data.preferences.LunivaPreferences
import com.luniva.features.common.LunivaUiState
import com.luniva.features.premium.billingStatusToStringRes
import com.luniva.monetization.ads.LunivaAdBanner
import com.luniva.monetization.billing.BillingStatusMessage
import com.luniva.monetization.config.MonetizationConfig
import com.luniva.monetization.entitlement.PremiumAccessLevel
import kotlin.math.roundToInt

private enum class SettingsDialogType {
    PRIVACY_POLICY,
    TERMS_OF_SERVICE,
    SUPPORT
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: LunivaUiState,
    hasMiniPlayer: Boolean,
    onBack: () -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit,
    onDefaultTimerChanged: (Int) -> Unit,
    onFadeOutChanged: (Boolean) -> Unit,
    onDefaultVolumeChanged: (Float) -> Unit,
    onOpenPremium: () -> Unit,
    onRestorePurchases: () -> Unit,
    onDismissBillingMessage: () -> Unit,
    onOpenAdPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeDialog by remember { mutableStateOf<SettingsDialogType?>(null) }
    var noEmailClientMessage by remember { mutableStateOf(false) }
    val context = LocalContext.current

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
            // Top bar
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
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("settings_list"),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 6.dp,
                    bottom = if (hasMiniPlayer) 104.dp else 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Language Selection (System / English / Türkçe)
                item {
                    MinimalSettingsBlock(
                        title = stringResource(id = R.string.settings_language_label),
                        icon = Icons.Rounded.Language,
                        iconTint = SoundBgTurquoise
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val options = listOf(
                                AppLanguage.SYSTEM to R.string.settings_language_system,
                                AppLanguage.ENGLISH to R.string.settings_language_english,
                                AppLanguage.TURKISH to R.string.settings_language_turkish
                            )
                            options.forEach { (lang, labelRes) ->
                                val selected = uiState.language == lang
                                ChoicePill(
                                    label = stringResource(id = labelRes),
                                    selected = selected,
                                    onClick = { onLanguageChanged(lang) },
                                    testTag = "settings_lang_${lang.code}"
                                )
                            }
                        }
                    }
                }

                // 2. Timer & Audio Preferences (Default Timer, Fade-out, Volume)
                item {
                    MinimalSettingsBlock(
                        title = stringResource(id = R.string.settings_timer_section),
                        icon = Icons.Rounded.Timer,
                        iconTint = LunivaWarmYellow
                    ) {
                        // Default Timer Duration
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(id = R.string.settings_default_timer_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = LunivaCreamWhite
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LunivaPreferences.SUPPORTED_DEFAULT_TIMERS.forEach { minutes ->
                                    val label = if (minutes == 0) {
                                        stringResource(id = R.string.player_timer_off)
                                    } else {
                                        stringResource(id = R.string.player_timer_minutes_format, minutes)
                                    }
                                    ChoicePill(
                                        label = label,
                                        selected = uiState.defaultTimerMinutes == minutes,
                                        onClick = { onDefaultTimerChanged(minutes) },
                                        testTag = "settings_default_timer_$minutes"
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                        // Fade-out preference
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

                        // Volume preference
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

                // 3. Premium Status, Plans & Real Google Play Restore Purchases
                item {
                    val statusLabelRes = when {
                        uiState.entitlement.accessLevel == PremiumAccessLevel.PREMIUM_LIFETIME ->
                            R.string.settings_premium_status_lifetime
                        uiState.entitlement.accessLevel == PremiumAccessLevel.PREMIUM_YEARLY ->
                            R.string.settings_premium_status_yearly
                        uiState.entitlement.accessLevel == PremiumAccessLevel.PREMIUM_MONTHLY ->
                            R.string.settings_premium_status_monthly
                        uiState.entitlement.hasPendingPurchase ->
                            R.string.settings_premium_status_pending
                        else ->
                            R.string.settings_premium_status_free
                    }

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
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (uiState.isPremium) SoundBgForestGreen.copy(alpha = 0.35f) else LunivaSurfaceSoft
                            ) {
                                Text(
                                    text = stringResource(id = statusLabelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = LunivaWarmYellow,
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                        .testTag("settings_premium_status_badge")
                                )
                            }
                        }

                        if (uiState.billing.statusMessage != BillingStatusMessage.NONE) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = LunivaSurfaceSoft,
                                border = BorderStroke(1.dp, LunivaWarmYellow.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(id = billingStatusToStringRes(uiState.billing.statusMessage)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LunivaCreamWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onDismissBillingMessage) {
                                        Text(
                                            text = stringResource(id = R.string.common_close),
                                            color = LunivaWarmYellow
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                        SettingsActionRow(
                            icon = Icons.Rounded.WorkspacePremium,
                            label = stringResource(id = R.string.settings_premium_explore),
                            onClick = onOpenPremium,
                            testTag = "settings_open_premium"
                        )

                        if (uiState.entitlement.accessLevel.isSubscription) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            SettingsActionRow(
                                icon = Icons.Rounded.Description,
                                label = stringResource(id = R.string.settings_premium_manage),
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(MonetizationConfig.PLAY_SUBSCRIPTIONS_URL)
                                            )
                                        )
                                    }
                                },
                                testTag = "settings_manage_subscription"
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                        SettingsActionRow(
                            icon = Icons.Rounded.Restore,
                            label = stringResource(id = R.string.settings_restore_purchases),
                            onClick = onRestorePurchases,
                            testTag = "settings_restore_purchases"
                        )
                    }
                }

                // 4. Legal, Ad Privacy, Support & App Version
                item {
                    MinimalSettingsBlock(
                        title = stringResource(id = R.string.settings_legal_section),
                        icon = Icons.Rounded.Shield,
                        iconTint = SoundBgForestGreen
                    ) {
                        if (uiState.ads.isPrivacyOptionsRequired) {
                            SettingsActionRow(
                                icon = Icons.Rounded.Shield,
                                label = stringResource(id = R.string.settings_ad_privacy_options),
                                onClick = onOpenAdPrivacy,
                                testTag = "settings_ad_privacy_options"
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        }
                        SettingsActionRow(
                            icon = Icons.Rounded.PrivacyTip,
                            label = stringResource(id = R.string.settings_privacy_policy),
                            onClick = { activeDialog = SettingsDialogType.PRIVACY_POLICY },
                            testTag = "settings_privacy_policy"
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        SettingsActionRow(
                            icon = Icons.Rounded.Description,
                            label = stringResource(id = R.string.settings_terms_of_service),
                            onClick = { activeDialog = SettingsDialogType.TERMS_OF_SERVICE },
                            testTag = "settings_terms_of_service"
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        SettingsActionRow(
                            icon = Icons.Rounded.Email,
                            label = stringResource(id = R.string.settings_contact_support),
                            onClick = {
                                noEmailClientMessage = false
                                activeDialog = SettingsDialogType.SUPPORT
                            },
                            testTag = "settings_contact_support"
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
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

            if (!hasMiniPlayer) {
                LunivaAdBanner(
                    isPremium = uiState.isPremium,
                    isAudioPlaying = uiState.playback.isPlaying,
                    isTimerActive = uiState.playback.timerState.isActive,
                    canRequestAds = uiState.ads.canRequestAds,
                    isMobileAdsInitialized = uiState.ads.isMobileAdsInitialized
                )
            }
        }
    }

    // Dialogs for Privacy Policy, Terms of Service, and Contact/Support
    when (activeDialog) {
        SettingsDialogType.PRIVACY_POLICY -> {
            SettingsInfoDialog(
                title = stringResource(id = R.string.settings_privacy_policy),
                body = stringResource(id = R.string.settings_privacy_body),
                onDismiss = { activeDialog = null }
            )
        }
        SettingsDialogType.TERMS_OF_SERVICE -> {
            SettingsInfoDialog(
                title = stringResource(id = R.string.settings_terms_of_service),
                body = stringResource(id = R.string.settings_terms_body),
                onDismiss = { activeDialog = null }
            )
        }
        SettingsDialogType.SUPPORT -> {
            val supportEmail = stringResource(id = R.string.settings_support_email)
            val supportSubject = stringResource(id = R.string.settings_support_subject)
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = LunivaNightBlue,
                titleContentColor = LunivaCreamWhite,
                textContentColor = LunivaSoftCloud,
                title = {
                    Text(
                        text = stringResource(id = R.string.settings_contact_support),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(id = R.string.settings_support_body),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (noEmailClientMessage) {
                            Text(
                                text = stringResource(id = R.string.settings_support_no_email_app),
                                style = MaterialTheme.typography.bodySmall,
                                color = LunivaWarmYellow
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$supportEmail")
                                putExtra(Intent.EXTRA_SUBJECT, supportSubject)
                            }
                            runCatching {
                                context.startActivity(mailIntent)
                                activeDialog = null
                            }.onFailure {
                                noEmailClientMessage = true
                            }
                        }
                    ) {
                        Text(
                            text = stringResource(id = R.string.settings_support_email_cta),
                            color = LunivaWarmYellow
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text(
                            text = stringResource(id = R.string.common_close),
                            color = LunivaSoftCloud
                        )
                    }
                }
            )
        }
        null -> Unit
    }
}

@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) LunivaWarmYellow else LunivaSurfaceSoft,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) LunivaCreamWhite else Color.White.copy(alpha = 0.16f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) LunivaNightBlueDeep else LunivaCreamWhite,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LunivaSoftCloud,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = LunivaCreamWhite
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = stringResource(id = R.string.cd_open_item),
            tint = LunivaSoftCloud
        )
    }
}

@Composable
private fun SettingsInfoDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LunivaNightBlue,
        titleContentColor = LunivaCreamWhite,
        textContentColor = LunivaSoftCloud,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(id = R.string.common_close),
                    color = LunivaWarmYellow
                )
            }
        }
    )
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
