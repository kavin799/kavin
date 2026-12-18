package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "race_scores")
data class RaceScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: String,
    val carId: String,
    val carName: String,
    val score: Int,
    val distanceMeters: Int,
    val topSpeedKmh: Int,
    val nearMisses: Int,
    val coinsEarned: Int,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "garage_cars")
data class GarageCarEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tagline: String,
    val unlockCost: Int,
    val isUnlocked: Boolean,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val baseTopSpeedKmh: Int,
    val baseHandling: Float,
    val baseNitroSeconds: Float,
    val engineLevel: Int = 1,
    val nitroLevel: Int = 1,
    val armorLevel: Int = 0,
) {
    val effectiveTopSpeedKmh: Int
        get() = baseTopSpeedKmh + (engineLevel - 1) * 14

    val effectiveHandling: Float
        get() = baseHandling + (engineLevel - 1) * 0.06f

    val effectiveNitroSeconds: Float
        get() = baseNitroSeconds + (nitroLevel - 1) * 0.65f

    val startingShields: Int
        get() = armorLevel
}

@Entity(tableName = "player_wallet")
data class PlayerWalletEntity(
    @PrimaryKey val id: Int = 1,
    val credits: Int = 100,
    val totalRaces: Int = 0,
    val totalDistanceMeters: Long = 0L,
    val bestScore: Int = 0,
)
