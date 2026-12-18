package com.example.game

import androidx.compose.ui.graphics.Color

enum class ControlMode {
    TOUCH,
    TILT,
}

enum class TrackId(
    val id: String,
    val title: String,
    val subtitle: String,
    val difficultyLabel: String,
    val trafficDensity: Float,
    val speedScale: Float,
    val isNightTrack: Boolean,
    val asphaltColor: Color,
    val shoulderColor: Color,
    val curbPrimary: Color,
    val curbSecondary: Color,
    val laneLineColor: Color,
    val accentGlow: Color,
) {
    NEON_HIGHWAY(
        id = "neon_highway",
        title = "Neon Highway",
        subtitle = "Midnight 4-lane expressway under city lights",
        difficultyLabel = "PRO",
        trafficDensity = 1.0f,
        speedScale = 1.0f,
        isNightTrack = true,
        asphaltColor = Color(0xFF141821),
        shoulderColor = Color(0xFF0A0D12),
        curbPrimary = Color(0xFFFF3B30),
        curbSecondary = Color(0xFFE2E8F0),
        laneLineColor = Color(0xFF94A3B8),
        accentGlow = Color(0xFF00E5FF),
    ),
    SUNSET_CANYON(
        id = "sunset_canyon",
        title = "Sunset Canyon",
        subtitle = "High-grip desert straightaways & heavy rigs",
        difficultyLabel = "AMATEUR",
        trafficDensity = 0.85f,
        speedScale = 0.94f,
        isNightTrack = false,
        asphaltColor = Color(0xFF232026),
        shoulderColor = Color(0xFF3A2419),
        curbPrimary = Color(0xFFFFB800),
        curbSecondary = Color(0xFF27272A),
        laneLineColor = Color(0xFFFDE68A),
        accentGlow = Color(0xFFFF7A00),
    ),
    CYBER_CIRCUIT(
        id = "cyber_circuit",
        title = "Cyber Circuit",
        subtitle = "Hyper-velocity synthway with interceptors",
        difficultyLabel = "APEX",
        trafficDensity = 1.18f,
        speedScale = 1.12f,
        isNightTrack = true,
        asphaltColor = Color(0xFF0D1322),
        shoulderColor = Color(0xFF060913),
        curbPrimary = Color(0xFF00E5FF),
        curbSecondary = Color(0xFF1E293B),
        laneLineColor = Color(0xFF38BDF8),
        accentGlow = Color(0xFFA855F7),
    );

    companion object {
        fun fromId(id: String): TrackId = entries.firstOrNull { it.id == id } ?: NEON_HIGHWAY
    }
}

enum class TrafficType(
    val widthNorm: Float,
    val heightNorm: Float,
    val baseSpeedFactor: Float,
) {
    SEDAN(widthNorm = 0.145f, heightNorm = 0.115f, baseSpeedFactor = 0.42f),
    SPORTS(widthNorm = 0.145f, heightNorm = 0.11f, baseSpeedFactor = 0.54f),
    TRUCK(widthNorm = 0.17f, heightNorm = 0.185f, baseSpeedFactor = 0.30f),
    INTERCEPTOR(widthNorm = 0.15f, heightNorm = 0.12f, baseSpeedFactor = 0.62f),
}

enum class PickupType {
    COIN,
    NITRO,
    SHIELD,
}

enum class RacePhase {
    READY,
    RUNNING,
    PAUSED,
    FINISHED,
}

enum class RaceEvent {
    COIN_PICKUP,
    NITRO_PICKUP,
    SHIELD_PICKUP,
    NEAR_MISS,
    NITRO_START,
    SHIELD_HIT,
    CRASH,
}

data class CarSpecs(
    val id: String = "apex_gtr",
    val name: String = "Apex GT-R",
    val primaryColor: Color = Color(0xFFFF3B30),
    val accentColor: Color = Color(0xFF00E5FF),
    val topSpeedKmh: Int = 265,
    val handling: Float = 1.08f,
    val nitroDurationSeconds: Float = 3.0f,
    val startingShields: Int = 0,
)

data class TrafficVehicle(
    val id: Long,
    val lane: Int,
    val xNorm: Float,
    val yNorm: Float,
    val type: TrafficType,
    val color: Color,
    val speedKmh: Float,
    val nearMissAwarded: Boolean = false,
)

data class RoadPickup(
    val id: Long,
    val xNorm: Float,
    val yNorm: Float,
    val type: PickupType,
)

data class RaceParticle(
    val xNorm: Float,
    val yNorm: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val radiusDp: Float,
    val color: Color,
)

data class FloatingPopup(
    val id: Long,
    val text: String,
    val xNorm: Float,
    val yNorm: Float,
    val life: Float,
    val color: Color,
)

data class RaceInput(
    val steer: Float = 0f,
    val brake: Boolean = false,
    val nitro: Boolean = false,
)

data class RaceState(
    val phase: RacePhase = RacePhase.READY,
    val track: TrackId = TrackId.NEON_HIGHWAY,
    val carSpecs: CarSpecs = CarSpecs(),
    val playerXNorm: Float = 0.25f, // -1..1 across the 4-lane road
    val playerYNorm: Float = 0.78f,
    val playerTiltDeg: Float = 0f,
    val currentSpeedKmh: Float = 0f,
    val topSpeedReachedKmh: Int = 0,
    val roadScroll: Float = 0f,
    val nitroCharge: Float = 0.75f, // 0..1
    val isNitroActive: Boolean = false,
    val shields: Int = 0,
    val invulnerableTimer: Float = 0f,
    val shakeIntensity: Float = 0f,
    val score: Int = 0,
    val distanceMeters: Float = 0f,
    val coinsCollected: Int = 0,
    val nearMisses: Int = 0,
    val comboCount: Int = 0,
    val comboTimer: Float = 0f,
    val elapsedSeconds: Float = 0f,
    val spawnCooldown: Float = 0.8f,
    val pickupCooldown: Float = 1.4f,
    val nextEntityId: Long = 1L,
    val traffic: List<TrafficVehicle> = emptyList(),
    val pickups: List<RoadPickup> = emptyList(),
    val particles: List<RaceParticle> = emptyList(),
    val popups: List<FloatingPopup> = emptyList(),
    val isNewRecord: Boolean = false,
    val events: List<RaceEvent> = emptyList(),
)
