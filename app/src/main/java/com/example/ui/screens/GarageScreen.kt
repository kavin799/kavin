package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Upgrade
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GarageCarEntity
import com.example.data.repository.GameRepository
import com.example.data.repository.UpgradeType
import com.example.game.CarSpecs
import com.example.game.drawPlayerCar
import com.example.ui.theme.ApexCrimson
import com.example.ui.theme.CarbonBlack
import com.example.ui.theme.EmeraldGo
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.PitSurface
import com.example.ui.theme.PitSurfaceElevated
import com.example.ui.theme.TrophyGold
import com.example.ui.viewmodel.AppUiState

@Composable
fun GarageScreen(
    uiState: AppUiState,
    onSelectCar: (String) -> Unit,
    onUnlockCar: (String) -> Unit,
    onUpgradeCar: (String, UpgradeType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val credits = uiState.wallet.credits
    val equippedId = uiState.equippedCar?.id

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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "PERFORMANCE BAY",
                            style = MaterialTheme.typography.labelMedium,
                            color = NitroCyan,
                        )
                        Text(
                            text = stringResource(R.string.nav_garage).uppercase(),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PitSurface,
                        border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = stringResource(R.string.label_total_coins),
                                tint = TrophyGold,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "$credits CR",
                                style = MaterialTheme.typography.labelLarge,
                                color = TrophyGold,
                            )
                        }
                    }
                }
            }

            items(uiState.garageCars, key = { it.id }) { car ->
                val isEquipped = car.id == equippedId
                GarageCarCard(
                    car = car,
                    isEquipped = isEquipped,
                    credits = credits,
                    onSelect = { onSelectCar(car.id) },
                    onUnlock = { onUnlockCar(car.id) },
                    onUpgrade = { type -> onUpgradeCar(car.id, type) },
                )
            }
        }
    }
}

@Composable
private fun GarageCarCard(
    car: GarageCarEntity,
    isEquipped: Boolean,
    credits: Int,
    onSelect: () -> Unit,
    onUnlock: () -> Unit,
    onUpgrade: (UpgradeType) -> Unit,
) {
    val primary = Color(car.primaryColorHex)
    val accent = Color(car.accentColorHex)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("garage_card_${car.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isEquipped) PitSurfaceElevated else PitSurface,
        ),
        border = BorderStroke(
            width = if (isEquipped) 2.dp else 1.dp,
            color = if (isEquipped) primary else MaterialTheme.colorScheme.outline,
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CarbonBlack.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(72.dp)) {
                        drawPlayerCar(
                            center = Offset(size.width * 0.5f, size.height * 0.52f),
                            carWidth = size.width * 0.48f,
                            carHeight = size.height * 0.74f,
                            tiltDeg = -16f,
                            specs = CarSpecs(
                                id = car.id,
                                name = car.name,
                                primaryColor = primary,
                                accentColor = accent,
                            ),
                            isNight = false,
                            isNitro = isEquipped,
                            hasShield = car.armorLevel > 0,
                            elapsed = 0.2f,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = car.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = car.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    StatProgressRow(
                        label = "SPEED",
                        valueText = "${car.effectiveTopSpeedKmh} KM/H",
                        fraction = (car.effectiveTopSpeedKmh / 410f).coerceIn(0f, 1f),
                        color = ApexCrimson,
                    )
                    StatProgressRow(
                        label = "NITRO",
                        valueText = "${String.format("%.1f", car.effectiveNitroSeconds)}s",
                        fraction = (car.effectiveNitroSeconds / 7.2f).coerceIn(0f, 1f),
                        color = NitroCyan,
                    )
                }
            }

            if (car.isUnlocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UpgradeChipButton(
                        icon = Icons.Default.Speed,
                        title = "Engine",
                        level = car.engineLevel,
                        maxLevel = 5,
                        cost = GameRepository.upgradeCostFor(car, UpgradeType.ENGINE),
                        credits = credits,
                        accent = ApexCrimson,
                        onClick = { onUpgrade(UpgradeType.ENGINE) },
                        modifier = Modifier.weight(1f),
                    )
                    UpgradeChipButton(
                        icon = Icons.Default.Bolt,
                        title = "Nitro",
                        level = car.nitroLevel,
                        maxLevel = 5,
                        cost = GameRepository.upgradeCostFor(car, UpgradeType.NITRO),
                        credits = credits,
                        accent = NitroCyan,
                        onClick = { onUpgrade(UpgradeType.NITRO) },
                        modifier = Modifier.weight(1f),
                    )
                    UpgradeChipButton(
                        icon = Icons.Default.Shield,
                        title = "Shield",
                        level = car.armorLevel,
                        maxLevel = 3,
                        cost = GameRepository.upgradeCostFor(car, UpgradeType.ARMOR),
                        credits = credits,
                        accent = EmeraldGo,
                        onClick = { onUpgrade(UpgradeType.ARMOR) },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (isEquipped) {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldGo.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldGo,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_equipped),
                            color = EmeraldGo,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Button(
                        onClick = onSelect,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("equip_car_${car.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.action_equip),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            } else {
                val canAfford = credits >= car.unlockCost
                Button(
                    onClick = onUnlock,
                    enabled = canAfford,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unlock_car_${car.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TrophyGold,
                        contentColor = CarbonBlack,
                        disabledContainerColor = PitSurfaceElevated,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(R.string.action_unlock)} • ${car.unlockCost} CR",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatProgressRow(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = CarbonBlack,
        )
    }
}

@Composable
private fun UpgradeChipButton(
    icon: ImageVector,
    title: String,
    level: Int,
    maxLevel: Int,
    cost: Int?,
    credits: Int,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canUpgrade = cost != null && credits >= cost
    Surface(
        onClick = { if (canUpgrade) onClick() },
        enabled = canUpgrade,
        modifier = modifier.height(66.dp),
        shape = RoundedCornerShape(12.dp),
        color = CarbonBlack.copy(alpha = 0.6f),
        border = BorderStroke(
            width = 1.dp,
            color = if (canUpgrade) accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "$title L$level/$maxLevel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (cost != null) {
                    Icon(
                        imageVector = Icons.Default.Upgrade,
                        contentDescription = null,
                        tint = if (canUpgrade) TrophyGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "$cost CR",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (canUpgrade) TrophyGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = "MAXED",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldGo,
                    )
                }
            }
        }
    }
}
