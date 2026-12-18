package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.RaceScoreEntity
import com.example.game.ControlMode
import com.example.game.TrackId
import com.example.ui.theme.ApexCrimson
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.PitSurface
import com.example.ui.theme.PitSurfaceElevated
import com.example.ui.theme.TrophyGold
import com.example.ui.viewmodel.AppUiState

@Composable
fun LeaderboardScreen(
    uiState: AppUiState,
    onSetControlMode: (ControlMode) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetSound: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filterTrack by remember { mutableStateOf<TrackId?>(null) }
    val filteredScores = remember(uiState.topScores, filterTrack) {
        if (filterTrack == null) uiState.topScores
        else uiState.topScores.filter { it.trackId == filterTrack?.id }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonBlack),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = "TELEMETRY & SETTINGS",
                        style = MaterialTheme.typography.labelMedium,
                        color = NitroCyan,
                    )
                    Text(
                        text = "RANKS & RIG",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            // Career Summary Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CareerStatCard(
                        label = stringResource(R.string.label_best_score),
                        value = uiState.wallet.bestScore.toString(),
                        accent = TrophyGold,
                        modifier = Modifier.weight(1f),
                    )
                    CareerStatCard(
                        label = stringResource(R.string.label_races_run),
                        value = uiState.wallet.totalRaces.toString(),
                        accent = ApexCrimson,
                        modifier = Modifier.weight(1f),
                    )
                    CareerStatCard(
                        label = "DISTANCE",
                        value = "${String.format("%.1f", uiState.wallet.totalDistanceMeters / 1000f)} KM",
                        accent = NitroCyan,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Controls & Feedback Settings Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PitSurface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_steering_mode),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SegmentedButton(
                                selected = uiState.settings.controlMode == ControlMode.TOUCH,
                                onClick = { onSetControlMode(ControlMode.TOUCH) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.TouchApp,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                modifier = Modifier.testTag("control_mode_touch"),
                            ) {
                                Text("Touch")
                            }
                            SegmentedButton(
                                selected = uiState.settings.controlMode == ControlMode.TILT,
                                onClick = { onSetControlMode(ControlMode.TILT) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.ScreenRotation,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                modifier = Modifier.testTag("control_mode_tilt"),
                            ) {
                                Text("Tilt")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Vibration,
                                    contentDescription = null,
                                    tint = NitroCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = stringResource(R.string.label_haptics),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Switch(
                                checked = uiState.settings.hapticsEnabled,
                                onCheckedChange = onSetHaptics,
                                modifier = Modifier.testTag("switch_haptics"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeUp,
                                    contentDescription = null,
                                    tint = ApexCrimson,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = stringResource(R.string.label_sound),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Switch(
                                checked = uiState.settings.soundEnabled,
                                onCheckedChange = onSetSound,
                                modifier = Modifier.testTag("switch_sound"),
                            )
                        }
                    }
                }
            }

            // Track Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "HALL OF FAME",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = filterTrack == null,
                                onClick = { filterTrack = null },
                                label = { Text("All Circuits") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ApexCrimson.copy(alpha = 0.22f),
                                    selectedLabelColor = ApexCrimson,
                                ),
                            )
                        }
                        items(TrackId.entries) { track ->
                            FilterChip(
                                selected = filterTrack == track,
                                onClick = { filterTrack = track },
                                label = { Text(track.title) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = track.accentGlow.copy(alpha = 0.22f),
                                    selectedLabelColor = track.accentGlow,
                                ),
                            )
                        }
                    }
                }
            }

            if (filteredScores.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = PitSurface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(PitSurfaceElevated),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = TrophyGold,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.empty_ranks_title),
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.empty_ranks_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(filteredScores, key = { _, item -> item.id }) { index, entry ->
                    ScoreEntryRow(rank = index + 1, entry = entry)
                }
            }
        }
    }
}

@Composable
private fun CareerStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = PitSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
            )
        }
    }
}

@Composable
private fun ScoreEntryRow(
    rank: Int,
    entry: RaceScoreEntity,
) {
    val track = TrackId.fromId(entry.trackId)
    val rankColor = when (rank) {
        1 -> TrophyGold
        2 -> Color(0xFFE2E8F0)
        3 -> Color(0xFFCD7F32)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PitSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(rankColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelLarge,
                    color = rankColor,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "${entry.carName} • ${track.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${entry.distanceMeters}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = NitroCyan,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "${entry.topSpeedKmh} km/h",
                            style = MaterialTheme.typography.labelSmall,
                            color = NitroCyan,
                        )
                    }
                    if (entry.nearMisses > 0) {
                        Text(
                            text = "${entry.nearMisses} near-miss",
                            style = MaterialTheme.typography.labelSmall,
                            color = TrophyGold,
                        )
                    }
                }
            }

            Text(
                text = entry.score.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = TrophyGold,
            )
        }
    }
}
