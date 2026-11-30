package com.luniva.features.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.luniva.core.theme.LunivaBackground
import com.luniva.core.theme.LunivaOutline
import com.luniva.core.theme.LunivaPrimaryAccent
import com.luniva.core.theme.LunivaSecondaryAccent
import com.luniva.core.theme.LunivaSurface
import com.luniva.core.theme.LunivaSurfaceElevated
import com.luniva.core.theme.LunivaSurfaceSecondary
import com.luniva.core.theme.LunivaTextPrimary
import com.luniva.core.theme.LunivaTextSecondary
import com.luniva.data.models.SoundCategory
import com.luniva.data.models.SoundItem
import com.luniva.features.common.LunivaUiState
import com.luniva.features.common.SectionHeader
import com.luniva.features.common.SoundCard
import java.util.Calendar

@Composable
fun HomeScreen(
    uiState: LunivaUiState,
    onQuickPlayClick: () -> Unit,
    onSoundClick: (SoundItem) -> Unit,
    onSoundPlayPause: (SoundItem) -> Unit,
    onFavoriteToggle: (String) -> Unit,
    onCategoryClick: (SoundCategory) -> Unit,
    onSeeAllSounds: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPremiumPreviewDialog by remember { mutableStateOf(false) }

    val greetingRes = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.greeting_morning
            in 12..16 -> R.string.greeting_afternoon
            in 17..20 -> R.string.greeting_evening
            else -> R.string.greeting_night
        }
    }

    val quickSound = uiState.activeSound ?: uiState.quickPlaySound
    val isQuickSoundPlaying = quickSound != null &&
        uiState.playback.currentSoundId == quickSound.id &&
        uiState.playback.isPlaying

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
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Brand Header + Greeting
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NightlightRound,
                                contentDescription = null,
                                tint = LunivaPrimaryAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(id = R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = LunivaTextPrimary
                            )
                        }
                        Text(
                            text = stringResource(id = greetingRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LunivaTextSecondary
                        )
                    }
                }
            }

            // Nighttime Illustration Hero + Quick Play Card
            item {
                NightHeroQuickPlayCard(
                    quickSound = quickSound,
                    hasLastPlayedHistory = uiState.hasLastPlayedHistory,
                    isPlaying = isQuickSoundPlaying,
                    onQuickPlayClick = onQuickPlayClick,
                    onOpenPlayer = { quickSound?.let(onSoundClick) }
                )
            }

            // Recently Played Section (shown once user has played sounds)
            if (uiState.recentSounds.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = stringResource(id = R.string.home_recently_played))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.recentSounds, key = { it.id }) { sound ->
                                val isCurrent = uiState.playback.currentSoundId == sound.id
                                RecentSoundChipCard(
                                    sound = sound,
                                    isPlaying = isCurrent && uiState.playback.isPlaying,
                                    onClick = { onSoundClick(sound) },
                                    onPlayToggle = { onSoundPlayPause(sound) }
                                )
                            }
                        }
                    }
                }
            }

            // Popular Sound Categories
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = stringResource(id = R.string.home_categories),
                        actionLabel = stringResource(id = R.string.home_see_all),
                        onActionClick = onSeeAllSounds
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(SoundCategory.entries, key = { it.id }) { category ->
                            CategoryCard(
                                category = category,
                                onClick = { onCategoryClick(category) }
                            )
                        }
                    }
                }
            }

            // Recommended Sounds for Tonight
            item {
                SectionHeader(
                    title = stringResource(id = R.string.home_recommended),
                    actionLabel = stringResource(id = R.string.home_see_all),
                    onActionClick = onSeeAllSounds
                )
            }

            items(uiState.recommendedSounds, key = { it.id }) { sound ->
                SoundCard(
                    sound = sound,
                    isCurrentSound = uiState.playback.currentSoundId == sound.id && uiState.playback.hasActiveSession,
                    isPlaying = uiState.playback.isPlaying,
                    isFavorite = uiState.favoriteIds.contains(sound.id),
                    onCardClick = { onSoundClick(sound) },
                    onPlayPauseClick = { onSoundPlayPause(sound) },
                    onFavoriteClick = { onFavoriteToggle(sound.id) }
                )
            }

            // Premium Upgrade Preview Card
            item {
                PremiumOverviewCard(
                    onExploreClick = { showPremiumPreviewDialog = true }
                )
            }
        }
    }

    if (showPremiumPreviewDialog) {
        AlertDialog(
            onDismissRequest = { showPremiumPreviewDialog = false },
            containerColor = LunivaSurface,
            titleContentColor = LunivaTextPrimary,
            textContentColor = LunivaTextSecondary,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = LunivaPrimaryAccent
                )
            },
            title = {
                Text(
                    text = stringResource(id = R.string.home_premium_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = stringResource(id = R.string.settings_roadmap_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPremiumPreviewDialog = false }) {
                    Text(
                        text = stringResource(id = R.string.home_premium_cta),
                        color = LunivaPrimaryAccent
                    )
                }
            }
        )
    }
}

@Composable
private fun NightHeroQuickPlayCard(
    quickSound: SoundItem?,
    hasLastPlayedHistory: Boolean,
    isPlaying: Boolean,
    onQuickPlayClick: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onOpenPlayer)
            .testTag("home_hero_card"),
        shape = RoundedCornerShape(26.dp),
        color = LunivaSurface,
        border = BorderStroke(1.dp, LunivaOutline),
        shadowElevation = 8.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_night_hero_1796079300223),
                contentDescription = stringResource(id = R.string.cd_night_hero),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Restrained midnight scrim for crisp night readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                LunivaBackground.copy(alpha = 0.25f),
                                LunivaBackground.copy(alpha = 0.52f),
                                LunivaBackground.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(id = R.string.brand_tagline),
                    style = MaterialTheme.typography.labelLarge,
                    color = LunivaPrimaryAccent
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(
                                id = if (hasLastPlayedHistory) {
                                    R.string.home_resume_last
                                } else {
                                    R.string.home_start_tonight
                                }
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = LunivaTextSecondary
                        )
                        if (quickSound != null) {
                            Text(
                                text = stringResource(id = quickSound.titleRes),
                                style = MaterialTheme.typography.headlineSmall,
                                color = LunivaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = onQuickPlayClick,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LunivaPrimaryAccent,
                            contentColor = LunivaBackground
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_quick_play_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                id = if (isPlaying) R.string.cd_pause else R.string.cd_play
                            ),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.home_quick_play),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentSoundChipCard(
    sound: SoundItem,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onPlayToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(174.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("recent_sound_${sound.id}"),
        shape = RoundedCornerShape(18.dp),
        color = if (isPlaying) LunivaSurfaceSecondary else LunivaSurface,
        border = BorderStroke(
            1.dp,
            if (isPlaying) LunivaPrimaryAccent.copy(alpha = 0.6f) else LunivaOutline
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onPlayToggle,
                shape = CircleShape,
                color = if (isPlaying) LunivaPrimaryAccent else LunivaSurfaceElevated,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            id = if (isPlaying) R.string.cd_pause else R.string.cd_play
                        ),
                        tint = if (isPlaying) LunivaBackground else LunivaTextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = sound.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = LunivaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(id = sound.category.labelRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = LunivaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: SoundCategory,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(126.dp)
            .testTag("home_category_${category.id}"),
        shape = RoundedCornerShape(20.dp),
        color = LunivaSurface,
        border = BorderStroke(1.dp, LunivaOutline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(category.accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = null,
                    tint = category.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = stringResource(id = category.labelRes),
                style = MaterialTheme.typography.titleSmall,
                color = LunivaTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PremiumOverviewCard(
    onExploreClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_premium_card"),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, LunivaPrimaryAccent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            LunivaSurfaceSecondary,
                            LunivaPrimaryAccent.copy(alpha = 0.16f),
                            LunivaSecondaryAccent.copy(alpha = 0.12f)
                        )
                    )
                )
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(LunivaPrimaryAccent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = LunivaPrimaryAccent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.home_premium_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = LunivaTextPrimary
                )
                Text(
                    text = stringResource(id = R.string.home_premium_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = LunivaTextSecondary
                )
            }

            Surface(
                onClick = onExploreClick,
                shape = RoundedCornerShape(12.dp),
                color = LunivaPrimaryAccent.copy(alpha = 0.22f),
                modifier = Modifier.testTag("home_premium_explore_button")
            ) {
                Text(
                    text = stringResource(id = R.string.home_premium_cta),
                    style = MaterialTheme.typography.labelLarge,
                    color = LunivaPrimaryAccent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}
