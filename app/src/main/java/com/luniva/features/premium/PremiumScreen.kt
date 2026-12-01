package com.luniva.features.premium

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaNightBlue
import com.luniva.core.theme.LunivaNightBlueDeep
import com.luniva.core.theme.LunivaSoftCloud
import com.luniva.core.theme.LunivaSurfaceCard
import com.luniva.core.theme.LunivaSurfaceSoft
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.core.theme.SoundBgForestGreen
import com.luniva.core.theme.SoundBgOrange
import com.luniva.core.theme.SoundBgPurple
import com.luniva.core.theme.SoundBgRosePink
import com.luniva.core.theme.SoundBgTurquoise
import com.luniva.features.common.LunivaUiState
import com.luniva.monetization.billing.BillingStatusMessage
import com.luniva.monetization.billing.StoreProductUiModel
import com.luniva.monetization.config.MonetizationConfig
import com.luniva.monetization.entitlement.EntitlementVerificationSource
import com.luniva.monetization.entitlement.PremiumAccessLevel

private enum class PremiumLegalDialog {
    PRIVACY,
    TERMS
}

@Composable
fun PremiumScreen(
    uiState: LunivaUiState,
    hasMiniPlayer: Boolean,
    onClose: () -> Unit,
    onPurchaseProduct: (StoreProductUiModel) -> Unit,
    onRestorePurchases: () -> Unit,
    onRetryLoadProducts: () -> Unit,
    onDismissStatusMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val billing = uiState.billing
    val entitlement = uiState.entitlement
    val context = LocalContext.current
    var legalDialog by remember { mutableStateOf<PremiumLegalDialog?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(LunivaNightBlue, Color(0xFF212B6B), LunivaNightBlueDeep)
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
            // Easy-to-close top bar (zero aggressive/hidden close tricks)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = LunivaWarmYellow,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(id = R.string.premium_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = LunivaCreamWhite
                    )
                }

                Surface(
                    onClick = onClose,
                    shape = CircleShape,
                    color = LunivaSurfaceCard,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("premium_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(id = R.string.cd_close),
                            tint = LunivaCreamWhite
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("premium_content_list"),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = if (hasMiniPlayer) 108.dp else 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero storybook illustration & friendly headline
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PremiumHeroIllustration(
                            modifier = Modifier.size(136.dp)
                        )
                        Text(
                            text = stringResource(id = R.string.premium_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = LunivaSoftCloud,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }

                // Active Premium status banner
                if (entitlement.isPremium) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = SoundBgForestGreen.copy(alpha = 0.28f),
                            border = BorderStroke(1.5.dp, SoundBgForestGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("premium_active_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = LunivaWarmYellow,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = stringResource(id = R.string.premium_active_banner_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = LunivaCreamWhite
                                    )
                                }
                                Text(
                                    text = stringResource(id = R.string.premium_active_banner_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LunivaCreamWhite.copy(alpha = 0.9f)
                                )
                                if (entitlement.source == EntitlementVerificationSource.OFFLINE_GRACE_CACHE) {
                                    Text(
                                        text = stringResource(id = R.string.premium_offline_cache_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LunivaWarmYellow
                                    )
                                }
                                if (entitlement.accessLevel.isSubscription) {
                                    TextButton(
                                        onClick = {
                                            runCatching {
                                                val intent = Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse(MonetizationConfig.PLAY_SUBSCRIPTIONS_URL)
                                                )
                                                context.startActivity(intent)
                                            }
                                        },
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.settings_premium_manage),
                                            color = LunivaWarmYellow
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pending purchase notice (NEVER unlocks Premium early)
                if (entitlement.hasPendingPurchase) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = SoundBgOrange.copy(alpha = 0.25f),
                            border = BorderStroke(1.5.dp, SoundBgOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("premium_pending_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HourglassTop,
                                    contentDescription = null,
                                    tint = LunivaWarmYellow,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(id = R.string.premium_pending_banner_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = LunivaCreamWhite
                                    )
                                    Text(
                                        text = stringResource(id = R.string.premium_pending_banner_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LunivaCreamWhite.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Billing feedback message banner
                if (billing.statusMessage != BillingStatusMessage.NONE) {
                    item {
                        val msgRes = billingStatusToStringRes(billing.statusMessage)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = LunivaSurfaceSoft,
                            border = BorderStroke(1.dp, LunivaWarmYellow.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("premium_status_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(id = msgRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LunivaCreamWhite,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onDismissStatusMessage) {
                                    Text(
                                        text = stringResource(id = R.string.common_close),
                                        color = LunivaWarmYellow
                                    )
                                }
                            }
                        }
                    }
                }

                // Benefits Card
                item {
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
                            Text(
                                text = stringResource(id = R.string.premium_benefits_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = LunivaCreamWhite
                            )
                            BenefitRow(
                                icon = Icons.Rounded.MusicNote,
                                iconTint = SoundBgTurquoise,
                                text = stringResource(id = R.string.premium_benefit_sounds)
                            )
                            BenefitRow(
                                icon = Icons.Rounded.Block,
                                iconTint = SoundBgRosePink,
                                text = stringResource(id = R.string.premium_benefit_no_ads)
                            )
                            BenefitRow(
                                icon = Icons.Rounded.CloudOff,
                                iconTint = SoundBgPurple,
                                text = stringResource(id = R.string.premium_benefit_offline)
                            )
                            BenefitRow(
                                icon = Icons.Rounded.Favorite,
                                iconTint = LunivaWarmYellow,
                                text = stringResource(id = R.string.premium_benefit_support)
                            )
                        }
                    }
                }

                // Plans Section (Dynamic Prices Exclusively From Google Play)
                item {
                    Text(
                        text = stringResource(id = R.string.premium_plans_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = LunivaCreamWhite
                    )
                }

                if (billing.isLoadingProducts || billing.isConnecting) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = LunivaSurfaceCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("premium_loading_state")
                        ) {
                            Row(
                                modifier = Modifier.padding(22.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = LunivaWarmYellow,
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 3.dp
                                )
                                Text(
                                    text = stringResource(id = R.string.premium_loading_products),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LunivaCreamWhite
                                )
                            }
                        }
                    }
                } else if (!billing.hasAnyAvailableProduct) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = LunivaSurfaceCard,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("premium_unavailable_state")
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.premium_products_unavailable_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = LunivaWarmYellow
                                )
                                Text(
                                    text = stringResource(id = R.string.premium_products_unavailable_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LunivaSoftCloud
                                )
                                OutlinedButton(
                                    onClick = onRetryLoadProducts,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, LunivaWarmYellow),
                                    modifier = Modifier.testTag("premium_retry_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = LunivaWarmYellow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(id = R.string.premium_retry_products),
                                        color = LunivaWarmYellow
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // 1. Monthly Recurring Subscription Card
                    billing.monthlyProduct?.let { product ->
                        item {
                            PlanCard(
                                title = stringResource(id = R.string.premium_plan_monthly_title),
                                description = stringResource(id = R.string.premium_plan_monthly_desc),
                                priceLabel = product.formattedPrice,
                                periodLabel = stringResource(id = R.string.premium_period_monthly),
                                badgeLabel = null,
                                accentColor = SoundBgTurquoise,
                                isCurrentPlan = entitlement.accessLevel == PremiumAccessLevel.PREMIUM_MONTHLY,
                                ctaLabel = stringResource(id = R.string.premium_cta_subscribe),
                                enabled = !billing.isLaunchingPurchase &&
                                    entitlement.accessLevel != PremiumAccessLevel.PREMIUM_LIFETIME &&
                                    entitlement.accessLevel != PremiumAccessLevel.PREMIUM_MONTHLY,
                                onPurchase = { onPurchaseProduct(product) },
                                testTag = "premium_plan_monthly"
                            )
                        }
                    }

                    // 2. Yearly Recurring Subscription Card
                    billing.yearlyProduct?.let { product ->
                        item {
                            PlanCard(
                                title = stringResource(id = R.string.premium_plan_yearly_title),
                                description = stringResource(id = R.string.premium_plan_yearly_desc),
                                priceLabel = product.formattedPrice,
                                periodLabel = stringResource(id = R.string.premium_period_yearly),
                                badgeLabel = null,
                                accentColor = SoundBgPurple,
                                isCurrentPlan = entitlement.accessLevel == PremiumAccessLevel.PREMIUM_YEARLY,
                                ctaLabel = stringResource(id = R.string.premium_cta_subscribe),
                                enabled = !billing.isLaunchingPurchase &&
                                    entitlement.accessLevel != PremiumAccessLevel.PREMIUM_LIFETIME &&
                                    entitlement.accessLevel != PremiumAccessLevel.PREMIUM_YEARLY,
                                onPurchase = { onPurchaseProduct(product) },
                                testTag = "premium_plan_yearly"
                            )
                        }
                    }

                    // 3. Lifetime One-Time Purchase Card (Clearly Distinct From Subscriptions)
                    billing.lifetimeProduct?.let { product ->
                        item {
                            PlanCard(
                                title = stringResource(id = R.string.premium_plan_lifetime_title),
                                description = stringResource(id = R.string.premium_plan_lifetime_desc),
                                priceLabel = product.formattedPrice,
                                periodLabel = stringResource(id = R.string.premium_period_one_time),
                                badgeLabel = stringResource(id = R.string.premium_plan_lifetime_badge),
                                accentColor = LunivaWarmYellow,
                                isCurrentPlan = entitlement.accessLevel == PremiumAccessLevel.PREMIUM_LIFETIME,
                                ctaLabel = stringResource(id = R.string.premium_cta_buy_lifetime),
                                enabled = !billing.isLaunchingPurchase &&
                                    entitlement.accessLevel != PremiumAccessLevel.PREMIUM_LIFETIME,
                                onPurchase = { onPurchaseProduct(product) },
                                testTag = "premium_plan_lifetime"
                            )
                        }
                    }
                }

                // Restore Purchases & Legal Links
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRestorePurchases,
                            enabled = !billing.isRestoring,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, LunivaCreamWhite.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("premium_restore_button")
                        ) {
                            if (billing.isRestoring) {
                                CircularProgressIndicator(
                                    color = LunivaWarmYellow,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = null,
                                    tint = LunivaCreamWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.settings_restore_purchases),
                                style = MaterialTheme.typography.labelLarge,
                                color = LunivaCreamWhite
                            )
                        }

                        // Clear subscription renewal & cancellation disclosure
                        Text(
                            text = stringResource(id = R.string.premium_cancellation_info),
                            style = MaterialTheme.typography.bodySmall,
                            color = LunivaSoftCloud.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { legalDialog = PremiumLegalDialog.TERMS },
                                modifier = Modifier.testTag("premium_terms_link")
                            ) {
                                Text(
                                    text = stringResource(id = R.string.settings_terms_of_service),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LunivaWarmYellow
                                )
                            }
                            Text(text = "•", color = LunivaSoftCloud)
                            TextButton(
                                onClick = { legalDialog = PremiumLegalDialog.PRIVACY },
                                modifier = Modifier.testTag("premium_privacy_link")
                            ) {
                                Text(
                                    text = stringResource(id = R.string.settings_privacy_policy),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LunivaWarmYellow
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    when (legalDialog) {
        PremiumLegalDialog.PRIVACY -> {
            LegalInfoDialog(
                title = stringResource(id = R.string.settings_privacy_policy),
                body = stringResource(id = R.string.settings_privacy_body),
                onDismiss = { legalDialog = null }
            )
        }
        PremiumLegalDialog.TERMS -> {
            LegalInfoDialog(
                title = stringResource(id = R.string.settings_terms_of_service),
                body = stringResource(id = R.string.settings_terms_body),
                onDismiss = { legalDialog = null }
            )
        }
        null -> Unit
    }
}

@Composable
private fun BenefitRow(
    icon: ImageVector,
    iconTint: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = iconTint.copy(alpha = 0.2f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = LunivaCreamWhite
        )
    }
}

@Composable
private fun PlanCard(
    title: String,
    description: String,
    priceLabel: String,
    periodLabel: String,
    badgeLabel: String?,
    accentColor: Color,
    isCurrentPlan: Boolean,
    ctaLabel: String,
    enabled: Boolean,
    onPurchase: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = LunivaSurfaceCard,
        border = BorderStroke(
            width = if (isCurrentPlan || badgeLabel != null) 2.dp else 1.dp,
            color = if (isCurrentPlan || badgeLabel != null) accentColor else Color.White.copy(alpha = 0.18f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (badgeLabel != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = LunivaCreamWhite
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = LunivaCreamWhite
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = LunivaSoftCloud
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = priceLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        color = LunivaWarmYellow
                    )
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = LunivaSoftCloud
                    )
                }
            }

            Button(
                onClick = onPurchase,
                enabled = enabled,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (accentColor == LunivaWarmYellow) LunivaWarmYellow else accentColor,
                    contentColor = if (accentColor == LunivaWarmYellow) LunivaNightBlueDeep else LunivaCreamWhite,
                    disabledContainerColor = LunivaSurfaceSoft,
                    disabledContentColor = LunivaSoftCloud
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("${testTag}_cta")
            ) {
                Text(
                    text = if (isCurrentPlan) {
                        stringResource(id = R.string.premium_cta_current_plan)
                    } else {
                        ctaLabel
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun LegalInfoDialog(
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
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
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

/**
 * Original storybook illustration for the Premium screen:
 * glowing golden moon wearing a gentle bedtime crown over a cloud with twinkling stars.
 */
@Composable
private fun PremiumHeroIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Soft glowing night halo
        drawCircle(
            color = LunivaWarmYellow.copy(alpha = 0.16f),
            radius = w * 0.48f,
            center = Offset(w * 0.5f, h * 0.52f)
        )
        drawCircle(
            color = SoundBgPurple.copy(alpha = 0.22f),
            radius = w * 0.36f,
            center = Offset(w * 0.5f, h * 0.52f)
        )

        // Glowing crescent moon
        val moonCenter = Offset(w * 0.48f, h * 0.52f)
        val moonR = w * 0.25f
        drawCircle(color = LunivaWarmYellow, radius = moonR, center = moonCenter)
        drawCircle(
            color = LunivaNightBlue,
            radius = moonR * 0.78f,
            center = Offset(moonCenter.x + moonR * 0.44f, moonCenter.y - moonR * 0.14f)
        )

        // Playful golden bedtime crown perched gently atop the moon
        val crownPath = Path().apply {
            moveTo(w * 0.34f, h * 0.28f)
            lineTo(w * 0.38f, h * 0.16f)
            lineTo(w * 0.46f, h * 0.23f)
            lineTo(w * 0.50f, h * 0.13f)
            lineTo(w * 0.55f, h * 0.23f)
            lineTo(w * 0.62f, h * 0.16f)
            lineTo(w * 0.64f, h * 0.28f)
            close()
        }
        drawPath(crownPath, SoundBgOrange)
        drawCircle(color = LunivaWarmYellow, radius = w * 0.025f, center = Offset(w * 0.50f, h * 0.12f))

        // Fluffy bedtime cloud underneath
        val cloudY = h * 0.74f
        drawCircle(color = LunivaCreamWhite, radius = w * 0.13f, center = Offset(w * 0.50f, cloudY - w * 0.04f))
        drawCircle(color = LunivaCreamWhite, radius = w * 0.10f, center = Offset(w * 0.34f, cloudY))
        drawCircle(color = LunivaCreamWhite, radius = w * 0.10f, center = Offset(w * 0.66f, cloudY))
        drawRoundRect(
            color = LunivaCreamWhite,
            topLeft = Offset(w * 0.27f, cloudY - w * 0.04f),
            size = Size(w * 0.46f, w * 0.14f),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
        )

        // Twinkling storybook stars
        fun drawStar(c: Offset, r: Float, color: Color) {
            val path = Path().apply {
                moveTo(c.x, c.y - r)
                quadraticTo(c.x, c.y, c.x + r, c.y)
                quadraticTo(c.x, c.y, c.x, c.y + r)
                quadraticTo(c.x, c.y, c.x - r, c.y)
                quadraticTo(c.x, c.y, c.x, c.y - r)
                close()
            }
            drawPath(path, color)
        }

        drawStar(Offset(w * 0.78f, h * 0.30f), w * 0.08f, LunivaWarmYellow)
        drawStar(Offset(w * 0.20f, h * 0.36f), w * 0.06f, SoundBgTurquoise)
        drawStar(Offset(w * 0.80f, h * 0.56f), w * 0.05f, LunivaCreamWhite)
    }
}

fun billingStatusToStringRes(status: BillingStatusMessage): Int {
    return when (status) {
        BillingStatusMessage.NONE -> R.string.app_name
        BillingStatusMessage.PURCHASE_SUCCESS -> R.string.billing_msg_purchase_success
        BillingStatusMessage.PURCHASE_PENDING -> R.string.billing_msg_purchase_pending
        BillingStatusMessage.PURCHASE_CANCELLED -> R.string.billing_msg_purchase_cancelled
        BillingStatusMessage.ITEM_ALREADY_OWNED -> R.string.billing_msg_already_owned
        BillingStatusMessage.RESTORE_SUCCESS -> R.string.billing_msg_restore_success
        BillingStatusMessage.RESTORE_NONE_FOUND -> R.string.billing_msg_restore_none
        BillingStatusMessage.BILLING_UNAVAILABLE -> R.string.billing_msg_unavailable
        BillingStatusMessage.PRODUCTS_UNAVAILABLE -> R.string.billing_msg_products_unavailable
        BillingStatusMessage.GENERIC_ERROR -> R.string.billing_msg_generic_error
    }
}
