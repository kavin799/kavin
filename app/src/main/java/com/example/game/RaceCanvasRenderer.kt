package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChakraPetchFontFamily
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RaceCanvas(
    state: RaceState,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val track = state.track

        // Subtle impact camera shake
        val shakeX = if (state.shakeIntensity > 0f) {
            sin(state.elapsedSeconds * 55f) * state.shakeIntensity * 14f
        } else 0f
        val shakeY = if (state.shakeIntensity > 0f) {
            cos(state.elapsedSeconds * 48f) * state.shakeIntensity * 10f
        } else 0f

        val roadLeft = w * 0.09f + shakeX
        val roadRight = w * 0.91f + shakeX
        val roadWidth = roadRight - roadLeft
        val roadCenterX = (roadLeft + roadRight) * 0.5f

        // 1. Track shoulders
        drawRect(
            color = track.shoulderColor,
            size = size,
        )

        // 2. Road asphalt surface
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    track.asphaltColor.copy(alpha = 0.92f),
                    track.asphaltColor,
                    track.asphaltColor.copy(alpha = 0.98f),
                ),
            ),
            topLeft = Offset(roadLeft, 0f),
            size = Size(roadWidth, h),
        )

        // 3. Alternating racing curbs along road edges
        val curbWidth = w * 0.025f
        val curbSegmentH = h * 0.08f
        val curbOffset = state.roadScroll * curbSegmentH * 2f
        var yPos = -curbSegmentH * 2f + curbOffset
        var segmentIndex = 0
        while (yPos < h + curbSegmentH) {
            val cColor = if (segmentIndex % 2 == 0) track.curbPrimary else track.curbSecondary
            drawRect(
                color = cColor,
                topLeft = Offset(roadLeft - curbWidth, yPos + shakeY),
                size = Size(curbWidth, curbSegmentH + 1f),
            )
            drawRect(
                color = cColor,
                topLeft = Offset(roadRight, yPos + shakeY),
                size = Size(curbWidth, curbSegmentH + 1f),
            )

            // Roadside light pylons every 3 segments
            if (segmentIndex % 3 == 0) {
                val pylonY = yPos + curbSegmentH * 0.5f + shakeY
                drawCircle(
                    color = track.accentGlow.copy(alpha = 0.35f),
                    radius = w * 0.022f,
                    center = Offset(roadLeft - curbWidth * 1.9f, pylonY),
                )
                drawCircle(
                    color = track.accentGlow,
                    radius = w * 0.008f,
                    center = Offset(roadLeft - curbWidth * 1.9f, pylonY),
                )
                drawCircle(
                    color = track.accentGlow.copy(alpha = 0.35f),
                    radius = w * 0.022f,
                    center = Offset(roadRight + curbWidth * 1.9f, pylonY),
                )
                drawCircle(
                    color = track.accentGlow,
                    radius = w * 0.008f,
                    center = Offset(roadRight + curbWidth * 1.9f, pylonY),
                )
            }
            yPos += curbSegmentH
            segmentIndex++
        }

        // 4. Lane dividers (4 lanes -> 3 inner dividers)
        val dashH = h * 0.055f
        val dashGap = h * 0.055f
        val dashPeriod = dashH + dashGap
        val dashStart = -dashPeriod + state.roadScroll * dashPeriod
        for (divider in 1..3) {
            val laneX = roadLeft + roadWidth * (divider / 4f)
            val isCenterLine = divider == 2
            var dy = dashStart
            while (dy < h + dashPeriod) {
                drawRoundRect(
                    color = if (isCenterLine) track.accentGlow.copy(alpha = 0.65f)
                    else track.laneLineColor.copy(alpha = 0.48f),
                    topLeft = Offset(laneX - (if (isCenterLine) 3f else 2f), dy + shakeY),
                    size = Size(if (isCenterLine) 6f else 4f, dashH),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                dy += dashPeriod
            }
        }

        // 5. Speed lines during Nitro
        if (state.isNitroActive) {
            for (i in 0..9) {
                val lx = roadLeft + roadWidth * ((i + 0.5f) / 10f)
                val ly = ((state.roadScroll * 2.5f + i * 0.19f) % 1f) * h
                drawLine(
                    color = Color(0xFF00E5FF).copy(alpha = 0.28f),
                    start = Offset(lx, ly),
                    end = Offset(lx, ly + h * 0.12f),
                    strokeWidth = 3f,
                )
            }
        }

        // 6. Pickups on track
        for (pickup in state.pickups) {
            val px = roadCenterX + pickup.xNorm * (roadWidth * 0.5f)
            val py = pickup.yNorm * h + shakeY
            drawPickup(
                center = Offset(px, py),
                radius = w * 0.036f,
                type = pickup.type,
                pulse = state.elapsedSeconds,
            )
        }

        // 7. Traffic vehicles
        for (car in state.traffic) {
            val cx = roadCenterX + car.xNorm * (roadWidth * 0.5f)
            val cy = car.yNorm * h + shakeY
            val cw = car.type.widthNorm * roadWidth
            val ch = car.type.heightNorm * h
            drawTrafficCar(
                center = Offset(cx, cy),
                carWidth = cw,
                carHeight = ch,
                vehicle = car,
                isNight = track.isNightTrack,
                elapsed = state.elapsedSeconds,
            )
        }

        // 8. Player car (blink when invulnerable after shield save)
        val blinkVisible = state.invulnerableTimer <= 0f || ((state.invulnerableTimer * 16f).toInt() % 2 == 0)
        if (blinkVisible) {
            val px = roadCenterX + state.playerXNorm * (roadWidth * 0.5f)
            val py = state.playerYNorm * h + shakeY
            val pw = RaceEngine.PLAYER_WIDTH_NORM * roadWidth
            val ph = RaceEngine.PLAYER_HEIGHT_NORM * h

            drawPlayerCar(
                center = Offset(px, py),
                carWidth = pw,
                carHeight = ph,
                tiltDeg = state.playerTiltDeg,
                specs = state.carSpecs,
                isNight = track.isNightTrack,
                isNitro = state.isNitroActive,
                hasShield = state.shields > 0,
                elapsed = state.elapsedSeconds,
            )
        }

        // 9. Particles
        for (p in state.particles) {
            val px = roadCenterX + p.xNorm * (roadWidth * 0.5f)
            val py = p.yNorm * h + shakeY
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.radiusDp * density * (0.5f + 0.5f * alpha),
                center = Offset(px, py),
            )
        }

        // 10. Floating combo / pickup popups
        for (pop in state.popups) {
            val px = roadCenterX + pop.xNorm * (roadWidth * 0.5f)
            val py = pop.yNorm * h + shakeY
            drawFloatingLabel(
                textMeasurer = textMeasurer,
                text = pop.text,
                center = Offset(px, py),
                color = pop.color.copy(alpha = (pop.life / 0.85f).coerceIn(0f, 1f)),
            )
        }
    }
}

private fun DrawScope.drawPickup(
    center: Offset,
    radius: Float,
    type: PickupType,
    pulse: Float,
) {
    val scale = 1f + 0.08f * sin(pulse * 7f)
    val r = radius * scale
    val (outer, inner) = when (type) {
        PickupType.COIN -> Color(0xFFFFB800) to Color(0xFFFFF59D)
        PickupType.NITRO -> Color(0xFF00E5FF) to Color(0xFFE0F7FA)
        PickupType.SHIELD -> Color(0xFF00E676) to Color(0xFFE8F5E9)
    }

    drawCircle(color = outer.copy(alpha = 0.28f), radius = r * 1.45f, center = center)
    drawCircle(color = outer, radius = r, center = center)
    drawCircle(color = inner, radius = r * 0.52f, center = center)
}

private fun DrawScope.drawTrafficCar(
    center: Offset,
    carWidth: Float,
    carHeight: Float,
    vehicle: TrafficVehicle,
    isNight: Boolean,
    elapsed: Float,
) {
    val left = center.x - carWidth * 0.5f
    val top = center.y - carHeight * 0.5f

    // Headlight cones (pointing forward/up)
    if (isNight) {
        val beamH = carHeight * 0.9f
        val beamPath = Path().apply {
            moveTo(left + carWidth * 0.15f, top)
            lineTo(left - carWidth * 0.15f, top - beamH)
            lineTo(left + carWidth * 1.15f, top - beamH)
            lineTo(left + carWidth * 0.85f, top)
            close()
        }
        drawPath(
            path = beamPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0x44FFFDE7)),
                startY = top - beamH,
                endY = top,
            ),
        )
    }

    // Wheels
    val wheelW = carWidth * 0.14f
    val wheelH = carHeight * 0.2f
    drawRoundRect(
        color = Color(0xFF090B0E),
        topLeft = Offset(left - wheelW * 0.35f, top + carHeight * 0.14f),
        size = Size(wheelW, wheelH),
        cornerRadius = CornerRadius(4f, 4f),
    )
    drawRoundRect(
        color = Color(0xFF090B0E),
        topLeft = Offset(left + carWidth - wheelW * 0.65f, top + carHeight * 0.14f),
        size = Size(wheelW, wheelH),
        cornerRadius = CornerRadius(4f, 4f),
    )
    drawRoundRect(
        color = Color(0xFF090B0E),
        topLeft = Offset(left - wheelW * 0.35f, top + carHeight * 0.68f),
        size = Size(wheelW, wheelH),
        cornerRadius = CornerRadius(4f, 4f),
    )
    drawRoundRect(
        color = Color(0xFF090B0E),
        topLeft = Offset(left + carWidth - wheelW * 0.65f, top + carHeight * 0.68f),
        size = Size(wheelW, wheelH),
        cornerRadius = CornerRadius(4f, 4f),
    )

    // Main chassis
    drawRoundRect(
        color = vehicle.color,
        topLeft = Offset(left, top),
        size = Size(carWidth, carHeight),
        cornerRadius = CornerRadius(carWidth * 0.24f, carWidth * 0.24f),
    )

    if (vehicle.type == TrafficType.TRUCK) {
        // Cab & cargo container
        drawRoundRect(
            color = Color(0xFFCBD5E1),
            topLeft = Offset(left + carWidth * 0.08f, top + carHeight * 0.26f),
            size = Size(carWidth * 0.84f, carHeight * 0.68f),
            cornerRadius = CornerRadius(8f, 8f),
        )
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(left + carWidth * 0.14f, top + carHeight * 0.09f),
            size = Size(carWidth * 0.72f, carHeight * 0.12f),
            cornerRadius = CornerRadius(6f, 6f),
        )
    } else {
        // Windshield + cabin roof
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(left + carWidth * 0.15f, top + carHeight * 0.24f),
            size = Size(carWidth * 0.70f, carHeight * 0.44f),
            cornerRadius = CornerRadius(8f, 8f),
        )
        drawRoundRect(
            color = vehicle.color.copy(alpha = 0.85f),
            topLeft = Offset(left + carWidth * 0.22f, top + carHeight * 0.37f),
            size = Size(carWidth * 0.56f, carHeight * 0.24f),
            cornerRadius = CornerRadius(6f, 6f),
        )
    }

    // Police Interceptor flashing roof bar
    if (vehicle.type == TrafficType.INTERCEPTOR) {
        val flashRed = ((elapsed * 9f).toInt() % 2 == 0)
        drawRoundRect(
            color = if (flashRed) Color(0xFFFF1744) else Color(0xFF00E5FF),
            topLeft = Offset(left + carWidth * 0.20f, top + carHeight * 0.44f),
            size = Size(carWidth * 0.30f, carHeight * 0.08f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = if (flashRed) Color(0xFF00E5FF) else Color(0xFFFF1744),
            topLeft = Offset(left + carWidth * 0.50f, top + carHeight * 0.44f),
            size = Size(carWidth * 0.30f, carHeight * 0.08f),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }

    // Red tail lights
    drawRoundRect(
        color = Color(0xFFFF2A44),
        topLeft = Offset(left + carWidth * 0.10f, top + carHeight - 7f),
        size = Size(carWidth * 0.24f, 6f),
        cornerRadius = CornerRadius(3f, 3f),
    )
    drawRoundRect(
        color = Color(0xFFFF2A44),
        topLeft = Offset(left + carWidth * 0.66f, top + carHeight - 7f),
        size = Size(carWidth * 0.24f, 6f),
        cornerRadius = CornerRadius(3f, 3f),
    )
}

fun DrawScope.drawPlayerCar(
    center: Offset,
    carWidth: Float,
    carHeight: Float,
    tiltDeg: Float,
    specs: CarSpecs,
    isNight: Boolean,
    isNitro: Boolean,
    hasShield: Boolean,
    elapsed: Float,
) {
    rotate(degrees = tiltDeg, pivot = center) {
        val left = center.x - carWidth * 0.5f
        val top = center.y - carHeight * 0.5f

        // Night headlight cones
        if (isNight) {
            val beamH = carHeight * 1.9f
            val beamPath = Path().apply {
                moveTo(left + carWidth * 0.14f, top)
                lineTo(left - carWidth * 0.45f, top - beamH)
                lineTo(left + carWidth * 1.45f, top - beamH)
                lineTo(left + carWidth * 0.86f, top)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0x55E0F7FA)),
                    startY = top - beamH,
                    endY = top,
                ),
            )
        }

        // Nitro twin exhaust flames
        if (isNitro) {
            val flameH = carHeight * (0.45f + 0.18f * sin(elapsed * 45f))
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF00E5FF), Color(0xFFFF3B30), Color.Transparent),
                ),
                topLeft = Offset(left + carWidth * 0.16f, top + carHeight * 0.96f),
                size = Size(carWidth * 0.20f, flameH),
            )
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF00E5FF), Color(0xFFFF3B30), Color.Transparent),
                ),
                topLeft = Offset(left + carWidth * 0.64f, top + carHeight * 0.96f),
                size = Size(carWidth * 0.20f, flameH),
            )
        }

        // Tires
        val wheelW = carWidth * 0.15f
        val wheelH = carHeight * 0.22f
        drawRoundRect(
            color = Color(0xFF05070A),
            topLeft = Offset(left - wheelW * 0.35f, top + carHeight * 0.14f),
            size = Size(wheelW, wheelH),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = Color(0xFF05070A),
            topLeft = Offset(left + carWidth - wheelW * 0.65f, top + carHeight * 0.14f),
            size = Size(wheelW, wheelH),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = Color(0xFF05070A),
            topLeft = Offset(left - wheelW * 0.35f, top + carHeight * 0.67f),
            size = Size(wheelW, wheelH),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawRoundRect(
            color = Color(0xFF05070A),
            topLeft = Offset(left + carWidth - wheelW * 0.65f, top + carHeight * 0.67f),
            size = Size(wheelW, wheelH),
            cornerRadius = CornerRadius(4f, 4f),
        )

        // Aerodynamic supercar body
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    specs.primaryColor,
                    specs.primaryColor.copy(alpha = 0.86f),
                ),
            ),
            topLeft = Offset(left, top),
            size = Size(carWidth, carHeight),
            cornerRadius = CornerRadius(carWidth * 0.30f, carWidth * 0.30f),
        )

        // Racing center stripe
        drawRect(
            color = specs.accentColor.copy(alpha = 0.9f),
            topLeft = Offset(center.x - carWidth * 0.06f, top + carHeight * 0.04f),
            size = Size(carWidth * 0.12f, carHeight * 0.90f),
        )

        // Windshield + dark canopy
        drawRoundRect(
            color = Color(0xFF090D16),
            topLeft = Offset(left + carWidth * 0.15f, top + carHeight * 0.23f),
            size = Size(carWidth * 0.70f, carHeight * 0.45f),
            cornerRadius = CornerRadius(10f, 10f),
        )

        // Canopy glass reflection
        drawRoundRect(
            color = specs.primaryColor.copy(alpha = 0.9f),
            topLeft = Offset(left + carWidth * 0.24f, top + carHeight * 0.39f),
            size = Size(carWidth * 0.52f, carHeight * 0.22f),
            cornerRadius = CornerRadius(6f, 6f),
        )

        // Rear carbon wing spoiler
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(left + carWidth * 0.05f, top + carHeight * 0.84f),
            size = Size(carWidth * 0.90f, carHeight * 0.11f),
            cornerRadius = CornerRadius(4f, 4f),
        )

        // Headlights
        drawRoundRect(
            color = Color(0xFFE0F7FA),
            topLeft = Offset(left + carWidth * 0.12f, top + 2f),
            size = Size(carWidth * 0.20f, 6f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = Color(0xFFE0F7FA),
            topLeft = Offset(left + carWidth * 0.68f, top + 2f),
            size = Size(carWidth * 0.20f, 6f),
            cornerRadius = CornerRadius(3f, 3f),
        )

        // Tail lights
        drawRoundRect(
            color = Color(0xFFFF1744),
            topLeft = Offset(left + carWidth * 0.12f, top + carHeight - 6f),
            size = Size(carWidth * 0.22f, 5f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = Color(0xFFFF1744),
            topLeft = Offset(left + carWidth * 0.66f, top + carHeight - 6f),
            size = Size(carWidth * 0.22f, 5f),
            cornerRadius = CornerRadius(3f, 3f),
        )

        // Shield energy ring
        if (hasShield) {
            drawCircle(
                color = Color(0xFF00E676).copy(alpha = 0.22f + 0.08f * sin(elapsed * 8f)),
                radius = maxOf(carWidth, carHeight) * 0.72f,
                center = center,
            )
            drawCircle(
                color = Color(0xFF00E676).copy(alpha = 0.75f),
                radius = maxOf(carWidth, carHeight) * 0.72f,
                center = center,
                style = Stroke(width = 3f),
            )
        }
    }
}

private fun DrawScope.drawFloatingLabel(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    color: Color,
) {
    val result = textMeasurer.measure(
        text = text,
        style = TextStyle(
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = color,
        ),
    )
    val topLeft = Offset(
        x = (center.x - result.size.width * 0.5f).coerceIn(12f, size.width - result.size.width - 12f),
        y = (center.y - result.size.height * 0.5f).coerceAtLeast(16f),
    )
    drawText(
        textLayoutResult = result,
        topLeft = topLeft,
    )
}
