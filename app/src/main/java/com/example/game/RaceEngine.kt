package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.random.Random

class RaceEngine(
    private val random: Random = Random.Default,
) {
    companion object {
        const val PLAYER_WIDTH_NORM = 0.145f
        const val PLAYER_HEIGHT_NORM = 0.115f
        val LANE_CENTERS = floatArrayOf(-0.75f, -0.25f, 0.25f, 0.75f)
        private val TRAFFIC_COLORS = listOf(
            Color(0xFFE2E8F0),
            Color(0xFF38BDF8),
            Color(0xFFF59E0B),
            Color(0xFF10B981),
            Color(0xFF94A3B8),
            Color(0xFFEC4899),
        )
    }

    fun newRace(track: TrackId, carSpecs: CarSpecs): RaceState {
        return RaceState(
            phase = RacePhase.RUNNING,
            track = track,
            carSpecs = carSpecs,
            playerXNorm = 0.25f,
            playerYNorm = 0.78f,
            currentSpeedKmh = 115f,
            topSpeedReachedKmh = 115,
            nitroCharge = 0.85f,
            shields = carSpecs.startingShields,
        )
    }

    fun step(state: RaceState, input: RaceInput, rawDt: Float): RaceState {
        if (state.phase != RacePhase.RUNNING) return state.copy(events = emptyList())
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        val events = mutableListOf<RaceEvent>()

        // 1. Nitro & speed physics
        val wantsNitro = input.nitro && state.nitroCharge > 0.02f && !input.brake
        if (wantsNitro && !state.isNitroActive) {
            events.add(RaceEvent.NITRO_START)
        }
        val nitroActive = wantsNitro
        val nitroDrainPerSec = 1f / state.carSpecs.nitroDurationSeconds.coerceAtLeast(1.5f)
        var nextNitro = if (nitroActive) {
            (state.nitroCharge - nitroDrainPerSec * dt).coerceAtLeast(0f)
        } else {
            (state.nitroCharge + 0.045f * dt).coerceAtMost(1f)
        }

        val difficultyRamp = 1f + (state.distanceMeters / 4500f).coerceAtMost(0.32f)
        val maxTargetSpeed = state.carSpecs.topSpeedKmh * state.track.speedScale * difficultyRamp *
            if (nitroActive) 1.42f else 1f
        val minBrakeSpeed = 85f

        val nextSpeed = when {
            input.brake -> (state.currentSpeedKmh - 260f * dt).coerceAtLeast(minBrakeSpeed)
            nitroActive -> (state.currentSpeedKmh + 320f * dt).coerceAtMost(maxTargetSpeed)
            state.currentSpeedKmh > maxTargetSpeed -> (state.currentSpeedKmh - 140f * dt).coerceAtLeast(maxTargetSpeed)
            else -> (state.currentSpeedKmh + 95f * dt).coerceAtMost(maxTargetSpeed)
        }
        val nextTopSpeed = maxOf(state.topSpeedReachedKmh, nextSpeed.toInt())

        // 2. Lateral steering
        val steerInput = input.steer.coerceIn(-1f, 1f)
        val lateralSpeed = 1.68f * state.carSpecs.handling
        var nextPlayerX = state.playerXNorm + steerInput * lateralSpeed * dt
        val minX = -0.87f
        val maxX = 0.87f
        var curbSpark = false
        if (nextPlayerX < minX) {
            nextPlayerX = minX
            curbSpark = abs(steerInput) > 0.1f
        } else if (nextPlayerX > maxX) {
            nextPlayerX = maxX
            curbSpark = abs(steerInput) > 0.1f
        }
        val targetTilt = steerInput * 13f
        val nextTilt = state.playerTiltDeg + (targetTilt - state.playerTiltDeg) * (dt * 12f).coerceAtMost(1f)

        // 3. Distance, road scroll, combo decay
        val metersThisFrame = (nextSpeed / 3.6f) * dt
        val nextDistance = state.distanceMeters + metersThisFrame
        val worldSpeedNormPerSec = (nextSpeed / 220f) * 0.92f
        val nextRoadScroll = (state.roadScroll + worldSpeedNormPerSec * dt * 2.6f) % 1f

        var nextComboTimer = (state.comboTimer - dt).coerceAtLeast(0f)
        var nextComboCount = if (nextComboTimer <= 0f) 0 else state.comboCount
        val nextInvuln = (state.invulnerableTimer - dt).coerceAtLeast(0f)
        var nextShake = (state.shakeIntensity - dt * 2.8f).coerceAtLeast(0f)

        // 4. Advance traffic & check collisions / near misses
        var nextId = state.nextEntityId
        var nextShields = state.shields
        var nextNearMisses = state.nearMisses
        var bonusScore = 0
        var nextCoins = state.coinsCollected
        var crashed = false

        val newParticles = state.particles.mapNotNull { p ->
            val nl = p.life - dt
            if (nl <= 0f) null
            else p.copy(
                xNorm = p.xNorm + p.vx * dt,
                yNorm = p.yNorm + p.vy * dt,
                life = nl,
            )
        }.toMutableList()

        val newPopups = state.popups.mapNotNull { pop ->
            val nl = pop.life - dt
            if (nl <= 0f) null else pop.copy(yNorm = pop.yNorm - 0.12f * dt, life = nl)
        }.toMutableList()

        if (nitroActive && random.nextFloat() < 0.85f) {
            repeat(2) {
                val offset = if (it == 0) -0.045f else 0.045f
                newParticles.add(
                    RaceParticle(
                        xNorm = nextPlayerX + offset + (random.nextFloat() - 0.5f) * 0.02f,
                        yNorm = state.playerYNorm + PLAYER_HEIGHT_NORM * 0.52f,
                        vx = (random.nextFloat() - 0.5f) * 0.18f,
                        vy = 0.7f + random.nextFloat() * 0.5f,
                        life = 0.22f,
                        maxLife = 0.22f,
                        radiusDp = 4.5f,
                        color = if (random.nextBoolean()) Color(0xFF00E5FF) else Color(0xFFFF3B30),
                    ),
                )
            }
        }

        if (curbSpark) {
            newParticles.add(
                RaceParticle(
                    xNorm = nextPlayerX + if (nextPlayerX < 0) -0.08f else 0.08f,
                    yNorm = state.playerYNorm + 0.02f,
                    vx = if (nextPlayerX < 0) 0.3f else -0.3f,
                    vy = 0.45f,
                    life = 0.2f,
                    maxLife = 0.2f,
                    radiusDp = 3.5f,
                    color = Color(0xFFFFB800),
                ),
            )
        }

        val updatedTraffic = mutableListOf<TrafficVehicle>()
        var hitInvuln = nextInvuln

        for (car in state.traffic) {
            val relSpeedNorm = ((nextSpeed - car.speedKmh) / 220f) * 0.92f
            val newY = car.yNorm + relSpeedNorm * dt
            if (newY > 1.25f || newY < -0.5f) continue

            val dx = abs(nextPlayerX - car.xNorm)
            val dy = abs(state.playerYNorm - newY)
            // Road half-width in normalized units is 1.0, lane width = 0.5 -> car width in [-1..1] space is widthNorm * 2
            val halfW = (PLAYER_WIDTH_NORM + car.type.widthNorm) * 0.86f
            val halfH = (PLAYER_HEIGHT_NORM + car.type.heightNorm) * 0.44f

            if (dx < halfW && dy < halfH) {
                if (hitInvuln > 0f) {
                    updatedTraffic.add(car.copy(yNorm = newY))
                } else if (nextShields > 0) {
                    nextShields -= 1
                    hitInvuln = 1.4f
                    nextShake = 0.7f
                    events.add(RaceEvent.SHIELD_HIT)
                    repeat(14) {
                        newParticles.add(
                            RaceParticle(
                                xNorm = nextPlayerX,
                                yNorm = state.playerYNorm,
                                vx = (random.nextFloat() - 0.5f) * 1.6f,
                                vy = (random.nextFloat() - 0.5f) * 1.1f,
                                life = 0.4f,
                                maxLife = 0.4f,
                                radiusDp = 5f,
                                color = Color(0xFF00E5FF),
                            ),
                        )
                    }
                    newPopups.add(
                        FloatingPopup(
                            id = nextId++,
                            text = "SHIELD SAVED!",
                            xNorm = nextPlayerX,
                            yNorm = state.playerYNorm - 0.08f,
                            life = 0.9f,
                            color = Color(0xFF00E5FF),
                        ),
                    )
                } else {
                    crashed = true
                    nextShake = 1.0f
                    events.add(RaceEvent.CRASH)
                    repeat(26) {
                        newParticles.add(
                            RaceParticle(
                                xNorm = nextPlayerX,
                                yNorm = state.playerYNorm,
                                vx = (random.nextFloat() - 0.5f) * 2.1f,
                                vy = (random.nextFloat() - 0.5f) * 1.4f,
                                life = 0.55f,
                                maxLife = 0.55f,
                                radiusDp = 6f,
                                color = if (it % 2 == 0) Color(0xFFFF3B30) else Color(0xFFFFB800),
                            ),
                        )
                    }
                    updatedTraffic.add(car.copy(yNorm = newY))
                }
                continue
            }

            // Near miss check
            var awardedCar = car.copy(yNorm = newY)
            if (!car.nearMissAwarded && dy < halfH * 1.45f && dx < halfW * 1.55f && nextSpeed >= 135f) {
                awardedCar = awardedCar.copy(nearMissAwarded = true)
                nextNearMisses += 1
                nextComboCount += 1
                nextComboTimer = 3.2f
                val pts = 120 * nextComboCount.coerceAtMost(6)
                bonusScore += pts
                nextNitro = (nextNitro + 0.16f).coerceAtMost(1f)
                events.add(RaceEvent.NEAR_MISS)
                val label = if (nextComboCount > 1) "NEAR MISS x$nextComboCount +$pts" else "NEAR MISS +$pts"
                newPopups.add(
                    FloatingPopup(
                        id = nextId++,
                        text = label,
                        xNorm = nextPlayerX,
                        yNorm = state.playerYNorm - 0.09f,
                        life = 0.85f,
                        color = Color(0xFF00E5FF),
                    ),
                )
            }
            updatedTraffic.add(awardedCar)
        }

        // 5. Pickups movement & collection
        val updatedPickups = mutableListOf<RoadPickup>()
        for (pickup in state.pickups) {
            val newY = pickup.yNorm + worldSpeedNormPerSec * 0.72f * dt
            if (newY > 1.2f) continue

            val dx = abs(nextPlayerX - pickup.xNorm)
            val dy = abs(state.playerYNorm - newY)
            if (dx < 0.24f && dy < 0.085f) {
                when (pickup.type) {
                    PickupType.COIN -> {
                        nextCoins += 15
                        bonusScore += 75
                        events.add(RaceEvent.COIN_PICKUP)
                        newPopups.add(
                            FloatingPopup(
                                id = nextId++,
                                text = "+15 CR",
                                xNorm = pickup.xNorm,
                                yNorm = newY - 0.04f,
                                life = 0.7f,
                                color = Color(0xFFFFB800),
                            ),
                        )
                    }
                    PickupType.NITRO -> {
                        nextNitro = (nextNitro + 0.38f).coerceAtMost(1f)
                        bonusScore += 90
                        events.add(RaceEvent.NITRO_PICKUP)
                        newPopups.add(
                            FloatingPopup(
                                id = nextId++,
                                text = "NITRO +38%",
                                xNorm = pickup.xNorm,
                                yNorm = newY - 0.04f,
                                life = 0.7f,
                                color = Color(0xFF00E5FF),
                            ),
                        )
                    }
                    PickupType.SHIELD -> {
                        nextShields = (nextShields + 1).coerceAtMost(3)
                        bonusScore += 100
                        events.add(RaceEvent.SHIELD_PICKUP)
                        newPopups.add(
                            FloatingPopup(
                                id = nextId++,
                                text = "SHIELD +1",
                                xNorm = pickup.xNorm,
                                yNorm = newY - 0.04f,
                                life = 0.75f,
                                color = Color(0xFF00E676),
                            ),
                        )
                    }
                }
            } else {
                updatedPickups.add(pickup.copy(yNorm = newY))
            }
        }

        // 6. Traffic spawning with guaranteed passable lane
        var nextSpawnCooldown = state.spawnCooldown - dt
        if (!crashed && nextSpawnCooldown <= 0f) {
            val densityFactor = (state.track.trafficDensity * difficultyRamp).coerceAtMost(1.5f)
            nextSpawnCooldown = (1.05f / densityFactor - random.nextFloat() * 0.25f).coerceIn(0.42f, 1.15f)
            val blockedNearTop = updatedTraffic.filter { it.yNorm < 0.22f }.map { it.lane }.toSet()
            val candidateLanes = (0..3).filter { it !in blockedNearTop }
            // Keep at least 1 lane completely open near top
            if (candidateLanes.size >= 2) {
                val chosenLane = candidateLanes[random.nextInt(candidateLanes.size)]
                val typeRoll = random.nextFloat()
                val type = when {
                    typeRoll < 0.42f -> TrafficType.SEDAN
                    typeRoll < 0.68f -> TrafficType.SPORTS
                    typeRoll < 0.88f -> TrafficType.TRUCK
                    else -> TrafficType.INTERCEPTOR
                }
                val trafficSpeed = state.carSpecs.topSpeedKmh * type.baseSpeedFactor * state.track.speedScale +
                    (random.nextFloat() * 18f - 9f)
                val color = if (type == TrafficType.INTERCEPTOR) Color(0xFF1E293B)
                else TRAFFIC_COLORS[random.nextInt(TRAFFIC_COLORS.size)]

                updatedTraffic.add(
                    TrafficVehicle(
                        id = nextId++,
                        lane = chosenLane,
                        xNorm = LANE_CENTERS[chosenLane],
                        yNorm = -0.22f,
                        type = type,
                        color = color,
                        speedKmh = trafficSpeed,
                    ),
                )
            }
        }

        // 7. Pickup spawning
        var nextPickupCooldown = state.pickupCooldown - dt
        if (!crashed && nextPickupCooldown <= 0f) {
            nextPickupCooldown = 1.6f + random.nextFloat() * 1.4f
            val freeLanes = (0..3).filter { lane ->
                updatedTraffic.none { it.lane == lane && it.yNorm < 0.15f }
            }
            if (freeLanes.isNotEmpty()) {
                val lane = freeLanes[random.nextInt(freeLanes.size)]
                val roll = random.nextFloat()
                val pickupType = when {
                    roll < 0.62f -> PickupType.COIN
                    roll < 0.88f -> PickupType.NITRO
                    else -> PickupType.SHIELD
                }
                updatedPickups.add(
                    RoadPickup(
                        id = nextId++,
                        xNorm = LANE_CENTERS[lane],
                        yNorm = -0.1f,
                        type = pickupType,
                    ),
                )
            }
        }

        val distanceScore = (metersThisFrame * (if (nitroActive) 2.2f else 1.2f)).toInt()
        val nextScore = state.score + distanceScore + bonusScore

        // Milestone coin reward every 250m
        val prevMilestone = (state.distanceMeters / 250f).toInt()
        val nextMilestone = (nextDistance / 250f).toInt()
        if (nextMilestone > prevMilestone) {
            nextCoins += 10
        }

        return state.copy(
            phase = if (crashed) RacePhase.FINISHED else RacePhase.RUNNING,
            playerXNorm = nextPlayerX,
            playerTiltDeg = nextTilt,
            currentSpeedKmh = nextSpeed,
            topSpeedReachedKmh = nextTopSpeed,
            roadScroll = nextRoadScroll,
            nitroCharge = nextNitro,
            isNitroActive = nitroActive,
            shields = nextShields,
            invulnerableTimer = hitInvuln,
            shakeIntensity = nextShake,
            score = nextScore,
            distanceMeters = nextDistance,
            coinsCollected = nextCoins,
            nearMisses = nextNearMisses,
            comboCount = nextComboCount,
            comboTimer = nextComboTimer,
            elapsedSeconds = state.elapsedSeconds + dt,
            spawnCooldown = nextSpawnCooldown,
            pickupCooldown = nextPickupCooldown,
            nextEntityId = nextId,
            traffic = updatedTraffic,
            pickups = updatedPickups,
            particles = newParticles,
            popups = newPopups,
            events = events,
        )
    }
}
