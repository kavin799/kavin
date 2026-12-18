package com.example.data.repository

import com.example.data.local.GarageCarEntity
import com.example.data.local.PlayerWalletEntity
import com.example.data.local.RaceDao
import com.example.data.local.RaceScoreEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class UpgradeType {
    ENGINE,
    NITRO,
    ARMOR,
}

class GameRepository(private val raceDao: RaceDao) {

    val topScores: Flow<List<RaceScoreEntity>> = raceDao.observeTopScores()

    val garageCars: Flow<List<GarageCarEntity>> = raceDao.observeGarageCars()

    val wallet: Flow<PlayerWalletEntity> = raceDao.observeWallet().map {
        it ?: PlayerWalletEntity()
    }

    suspend fun ensureSeeded() {
        if (raceDao.getGarageCarCount() == 0) {
            raceDao.insertGarageCars(starterCars())
        }
        if (raceDao.getWalletOnce() == null) {
            raceDao.upsertWallet(PlayerWalletEntity(credits = 120))
        }
    }

    suspend fun recordRaceResult(
        trackId: String,
        carId: String,
        carName: String,
        score: Int,
        distanceMeters: Int,
        topSpeedKmh: Int,
        nearMisses: Int,
        coinsEarned: Int,
    ): Boolean {
        val currentWallet = raceDao.getWalletOnce() ?: PlayerWalletEntity()
        val isNewBest = score > currentWallet.bestScore
        raceDao.insertScore(
            RaceScoreEntity(
                trackId = trackId,
                carId = carId,
                carName = carName,
                score = score,
                distanceMeters = distanceMeters,
                topSpeedKmh = topSpeedKmh,
                nearMisses = nearMisses,
                coinsEarned = coinsEarned,
            ),
        )
        raceDao.upsertWallet(
            currentWallet.copy(
                credits = currentWallet.credits + coinsEarned,
                totalRaces = currentWallet.totalRaces + 1,
                totalDistanceMeters = currentWallet.totalDistanceMeters + distanceMeters,
                bestScore = maxOf(currentWallet.bestScore, score),
            ),
        )
        return isNewBest
    }

    suspend fun unlockCar(carId: String): Boolean {
        val car = raceDao.getGarageCarById(carId) ?: return false
        if (car.isUnlocked) return true
        val currentWallet = raceDao.getWalletOnce() ?: return false
        if (currentWallet.credits < car.unlockCost) return false
        raceDao.upsertWallet(currentWallet.copy(credits = currentWallet.credits - car.unlockCost))
        raceDao.updateGarageCar(car.copy(isUnlocked = true))
        return true
    }

    suspend fun upgradeCar(carId: String, type: UpgradeType): Boolean {
        val car = raceDao.getGarageCarById(carId) ?: return false
        if (!car.isUnlocked) return false
        val cost = upgradeCostFor(car, type) ?: return false
        val currentWallet = raceDao.getWalletOnce() ?: return false
        if (currentWallet.credits < cost) return false

        val updatedCar = when (type) {
            UpgradeType.ENGINE -> car.copy(engineLevel = car.engineLevel + 1)
            UpgradeType.NITRO -> car.copy(nitroLevel = car.nitroLevel + 1)
            UpgradeType.ARMOR -> car.copy(armorLevel = car.armorLevel + 1)
        }
        raceDao.upsertWallet(currentWallet.copy(credits = currentWallet.credits - cost))
        raceDao.updateGarageCar(updatedCar)
        return true
    }

    companion object {
        fun upgradeCostFor(car: GarageCarEntity, type: UpgradeType): Int? {
            return when (type) {
                UpgradeType.ENGINE -> if (car.engineLevel >= 5) null else 70 + car.engineLevel * 55
                UpgradeType.NITRO -> if (car.nitroLevel >= 5) null else 60 + car.nitroLevel * 50
                UpgradeType.ARMOR -> if (car.armorLevel >= 3) null else 90 + car.armorLevel * 85
            }
        }

        private fun starterCars(): List<GarageCarEntity> = listOf(
            GarageCarEntity(
                id = "apex_gtr",
                name = "Apex GT-R",
                tagline = "Balanced street coupe with razor cornering",
                unlockCost = 0,
                isUnlocked = true,
                primaryColorHex = 0xFFFF3B30,
                accentColorHex = 0xFF00E5FF,
                baseTopSpeedKmh = 265,
                baseHandling = 1.08f,
                baseNitroSeconds = 3.0f,
            ),
            GarageCarEntity(
                id = "volt_spyder",
                name = "Volt Spyder",
                tagline = "Electric twin-motor drift roadster",
                unlockCost = 180,
                isUnlocked = false,
                primaryColorHex = 0xFF00E5FF,
                accentColorHex = 0xFFFFFFFF,
                baseTopSpeedKmh = 290,
                baseHandling = 1.24f,
                baseNitroSeconds = 3.5f,
            ),
            GarageCarEntity(
                id = "phantom_v12",
                name = "Phantom V12",
                tagline = "Carbon-weave endurance missile",
                unlockCost = 380,
                isUnlocked = false,
                primaryColorHex = 0xFFFFB800,
                accentColorHex = 0xFFFF3B30,
                baseTopSpeedKmh = 320,
                baseHandling = 1.15f,
                baseNitroSeconds = 4.0f,
            ),
            GarageCarEntity(
                id = "hyperion_x",
                name = "Hyperion X",
                tagline = "Prototype hypercar with plasma boost",
                unlockCost = 680,
                isUnlocked = false,
                primaryColorHex = 0xFFA855F7,
                accentColorHex = 0xFF00E5FF,
                baseTopSpeedKmh = 350,
                baseHandling = 1.32f,
                baseNitroSeconds = 4.5f,
            ),
        )
    }
}
