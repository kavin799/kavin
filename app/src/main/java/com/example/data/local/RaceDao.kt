package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RaceDao {
    @Query("SELECT * FROM race_scores ORDER BY score DESC LIMIT 50")
    fun observeTopScores(): Flow<List<RaceScoreEntity>>

    @Query("SELECT * FROM race_scores WHERE trackId = :trackId ORDER BY score DESC LIMIT 25")
    fun observeTopScoresForTrack(trackId: String): Flow<List<RaceScoreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(score: RaceScoreEntity)

    @Query("SELECT * FROM garage_cars ORDER BY unlockCost ASC")
    fun observeGarageCars(): Flow<List<GarageCarEntity>>

    @Query("SELECT COUNT(*) FROM garage_cars")
    suspend fun getGarageCarCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGarageCars(cars: List<GarageCarEntity>)

    @Update
    suspend fun updateGarageCar(car: GarageCarEntity)

    @Query("SELECT * FROM garage_cars WHERE id = :carId LIMIT 1")
    suspend fun getGarageCarById(carId: String): GarageCarEntity?

    @Query("SELECT * FROM player_wallet WHERE id = 1 LIMIT 1")
    fun observeWallet(): Flow<PlayerWalletEntity?>

    @Query("SELECT * FROM player_wallet WHERE id = 1 LIMIT 1")
    suspend fun getWalletOnce(): PlayerWalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: PlayerWalletEntity)
}
