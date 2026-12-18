package com.example

import androidx.compose.ui.graphics.Color
import com.example.game.CarSpecs
import com.example.game.RaceEngine
import com.example.game.RaceEvent
import com.example.game.RaceInput
import com.example.game.RacePhase
import com.example.game.TrackId
import com.example.game.TrafficType
import com.example.game.TrafficVehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RaceEngineTest {

    @Test
    fun steeringClampsWithinRoadBounds() {
        val engine = RaceEngine(Random(42))
        var state = engine.newRace(TrackId.NEON_HIGHWAY, CarSpecs())

        repeat(40) {
            state = engine.step(state, RaceInput(steer = 1f), 0.03f)
        }
        assertTrue(state.playerXNorm <= 0.87f)

        repeat(80) {
            state = engine.step(state, RaceInput(steer = -1f), 0.03f)
        }
        assertTrue(state.playerXNorm >= -0.87f)
    }

    @Test
    fun nitroAcceleratesAndConsumesCharge() {
        val engine = RaceEngine(Random(7))
        val initial = engine.newRace(TrackId.NEON_HIGHWAY, CarSpecs(topSpeedKmh = 260))
        val afterNitro = engine.step(initial, RaceInput(nitro = true), 0.04f)

        assertTrue(afterNitro.isNitroActive)
        assertTrue(afterNitro.currentSpeedKmh > initial.currentSpeedKmh)
        assertTrue(afterNitro.nitroCharge < initial.nitroCharge)
        assertTrue(RaceEvent.NITRO_START in afterNitro.events)
    }

    @Test
    fun shieldAbsorbsCollisionAndPreventsImmediateCrash() {
        val engine = RaceEngine(Random(9))
        val base = engine.newRace(TrackId.NEON_HIGHWAY, CarSpecs(startingShields = 1))
        val stateWithCar = base.copy(
            playerXNorm = 0.25f,
            traffic = listOf(
                TrafficVehicle(
                    id = 99L,
                    lane = 2,
                    xNorm = 0.25f,
                    yNorm = base.playerYNorm,
                    type = TrafficType.SEDAN,
                    color = Color.White,
                    speedKmh = 90f,
                ),
            ),
        )

        val afterHit = engine.step(stateWithCar, RaceInput(), 0.016f)

        assertEquals(RacePhase.RUNNING, afterHit.phase)
        assertEquals(0, afterHit.shields)
        assertTrue(afterHit.invulnerableTimer > 0f)
        assertTrue(RaceEvent.SHIELD_HIT in afterHit.events)
    }

    @Test
    fun unshieldedCollisionEndsRace() {
        val engine = RaceEngine(Random(9))
        val base = engine.newRace(TrackId.NEON_HIGHWAY, CarSpecs(startingShields = 0))
        val stateWithCar = base.copy(
            playerXNorm = -0.25f,
            traffic = listOf(
                TrafficVehicle(
                    id = 100L,
                    lane = 1,
                    xNorm = -0.25f,
                    yNorm = base.playerYNorm,
                    type = TrafficType.TRUCK,
                    color = Color.Gray,
                    speedKmh = 80f,
                ),
            ),
        )

        val afterHit = engine.step(stateWithCar, RaceInput(), 0.016f)

        assertEquals(RacePhase.FINISHED, afterHit.phase)
        assertTrue(RaceEvent.CRASH in afterHit.events)
    }

    @Test
    fun nearMissAwardsComboAndNitro() {
        val engine = RaceEngine(Random(11))
        val base = engine.newRace(TrackId.NEON_HIGHWAY, CarSpecs()).copy(
            playerXNorm = 0.25f,
            currentSpeedKmh = 200f,
            nitroCharge = 0.2f,
            traffic = listOf(
                TrafficVehicle(
                    id = 101L,
                    lane = 1,
                    xNorm = -0.05f,
                    yNorm = 0.78f,
                    type = TrafficType.SEDAN,
                    color = Color.Cyan,
                    speedKmh = 100f,
                ),
            ),
        )

        val afterPass = engine.step(base, RaceInput(), 0.016f)

        assertEquals(RacePhase.RUNNING, afterPass.phase)
        assertEquals(1, afterPass.nearMisses)
        assertEquals(1, afterPass.comboCount)
        assertTrue(afterPass.nitroCharge > 0.3f)
        assertTrue(RaceEvent.NEAR_MISS in afterPass.events)
    }
}
