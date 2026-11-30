package com.luniva.features.illustrations

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.data.models.SoundIllustrationType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Original playful storybook vector illustrations for all 22 Luniva sounds.
 * Gently animates when [animate] is true (e.g., while playing in the Main Sound Player).
 */
@Composable
fun SoundArtworkCanvas(
    type: SoundIllustrationType,
    modifier: Modifier = Modifier,
    animate: Boolean = false
) {
    val phase: Float
    val pulse: Float

    if (animate) {
        val infinite = rememberInfiniteTransition(label = "sound_art_${type.name}")
        val animatedPhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        val animatedPulse by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
        phase = animatedPhase
        pulse = animatedPulse
    } else {
        phase = 0.25f
        pulse = 0.35f
    }

    Canvas(modifier = modifier) {
        when (type) {
            SoundIllustrationType.HAIR_DRYER -> drawHairDryer(phase, pulse)
            SoundIllustrationType.WASHING_MACHINE -> drawWashingMachine(phase)
            SoundIllustrationType.VACUUM_CLEANER -> drawVacuumCleaner(pulse)
            SoundIllustrationType.ELECTRIC_FAN -> drawElectricFan(phase)
            SoundIllustrationType.SHOWER -> drawShower(phase)
            SoundIllustrationType.AIR_CONDITIONER -> drawAirConditioner(phase)
            SoundIllustrationType.CAR_ENGINE -> drawCarEngine(pulse)
            SoundIllustrationType.TRAIN -> drawTrain(phase, pulse)
            SoundIllustrationType.HEARTBEAT -> drawHeartbeat(pulse)
            SoundIllustrationType.WOMB_SOUND -> drawWombSound(pulse)
            SoundIllustrationType.GENTLE_SHUSHING -> drawGentleShushing(phase)
            SoundIllustrationType.SOFT_BREATHING -> drawSoftBreathing(pulse)
            SoundIllustrationType.WHITE_NOISE -> drawWhiteNoise(pulse)
            SoundIllustrationType.RAIN -> drawRain(phase)
            SoundIllustrationType.OCEAN_WAVES -> drawOceanWaves(phase)
            SoundIllustrationType.FLOWING_WATER -> drawFlowingWater(phase)
            SoundIllustrationType.FOREST -> drawForest(pulse)
            SoundIllustrationType.WIND -> drawWind(phase)
            SoundIllustrationType.BIRDS -> drawBirds(pulse)
            SoundIllustrationType.MUSIC_BOX -> drawMusicBox(pulse)
            SoundIllustrationType.GENTLE_PIANO -> drawGentlePiano(pulse)
            SoundIllustrationType.LULLABY -> drawLullaby(pulse)
        }
    }
}

private fun DrawScope.drawHairDryer(phase: Float, pulse: Float) {
    val w = size.width
    val h = size.height
    // Handle
    drawRoundRect(
        color = LunivaCreamWhite.copy(alpha = 0.92f),
        topLeft = Offset(w * 0.26f, h * 0.46f),
        size = Size(w * 0.14f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
    )
    // Main barrel body
    drawRoundRect(
        color = LunivaCreamWhite,
        topLeft = Offset(w * 0.14f, h * 0.24f),
        size = Size(w * 0.48f, h * 0.28f),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
    )
    // Nozzle tip
    drawRoundRect(
        color = LunivaWarmYellow,
        topLeft = Offset(w * 0.56f, h * 0.28f),
        size = Size(w * 0.11f, h * 0.20f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    // Rear intake ring
    drawCircle(
        color = Color(0xFFFFD4A8),
        radius = w * 0.075f,
        center = Offset(w * 0.27f, h * 0.38f)
    )
    // Power button accent
    drawCircle(
        color = Color(0xFFE05D28),
        radius = w * 0.032f,
        center = Offset(w * 0.33f, h * 0.57f)
    )
    // Warm air stream waves
    val shift = (phase * w * 0.08f)
    for (row in 0..2) {
        val y = h * (0.29f + row * 0.09f)
        val path = Path().apply {
            moveTo(w * 0.72f + shift * 0.4f, y)
            quadraticTo(w * 0.80f + shift * 0.4f, y - h * 0.045f, w * 0.87f + shift * 0.2f, y)
        }
        drawPath(
            path = path,
            color = LunivaWarmYellow.copy(alpha = 0.65f + 0.3f * pulse),
            style = Stroke(width = w * 0.038f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawWashingMachine(phase: Float) {
    val w = size.width
    val h = size.height
    // Cabinet body
    drawRoundRect(
        color = LunivaCreamWhite,
        topLeft = Offset(w * 0.18f, h * 0.14f),
        size = Size(w * 0.64f, h * 0.72f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
    )
    // Top control strip
    drawRoundRect(
        color = Color(0xFFD5EFF7),
        topLeft = Offset(w * 0.23f, h * 0.19f),
        size = Size(w * 0.54f, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    // Control knobs
    drawCircle(color = LunivaWarmYellow, radius = w * 0.03f, center = Offset(w * 0.67f, h * 0.245f))
    drawCircle(color = Color(0xFFE85D8A), radius = w * 0.022f, center = Offset(w * 0.57f, h * 0.245f))
    // Detergent drawer line
    drawRoundRect(
        color = Color(0xFF2E9BB8).copy(alpha = 0.35f),
        topLeft = Offset(w * 0.27f, h * 0.225f),
        size = Size(w * 0.18f, h * 0.04f),
        cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
    )
    // Outer drum ring
    val drumCenter = Offset(w * 0.50f, h * 0.57f)
    drawCircle(color = Color(0xFF9CDCEB), radius = w * 0.22f, center = drumCenter)
    drawCircle(color = Color(0xFF237A96), radius = w * 0.165f, center = drumCenter)
    // Swirling soapy bubbles inside drum
    rotate(degrees = phase * 360f, pivot = drumCenter) {
        drawArc(
            color = Color(0xFF7BE0F2),
            startAngle = 20f,
            sweepAngle = 155f,
            useCenter = true,
            topLeft = Offset(drumCenter.x - w * 0.15f, drumCenter.y - w * 0.15f),
            size = Size(w * 0.30f, w * 0.30f)
        )
        drawCircle(color = LunivaCreamWhite, radius = w * 0.032f, center = Offset(drumCenter.x - w * 0.05f, drumCenter.y - w * 0.04f))
        drawCircle(color = LunivaWarmYellow, radius = w * 0.024f, center = Offset(drumCenter.x + w * 0.06f, drumCenter.y + w * 0.02f))
    }
}

private fun DrawScope.drawVacuumCleaner(pulse: Float) {
    val w = size.width
    val h = size.height
    // Flexible curved hose
    val hose = Path().apply {
        moveTo(w * 0.44f, h * 0.50f)
        cubicTo(w * 0.46f, h * 0.18f, w * 0.78f, h * 0.18f, w * 0.78f, h * 0.52f)
        lineTo(w * 0.78f, h * 0.74f)
    }
    drawPath(
        path = hose,
        color = LunivaCreamWhite.copy(alpha = 0.9f),
        style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Canister dome
    drawRoundRect(
        color = LunivaCreamWhite,
        topLeft = Offset(w * 0.16f, h * 0.44f),
        size = Size(w * 0.40f, h * 0.30f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
    )
    // Wheel
    drawCircle(color = LunivaWarmYellow, radius = w * 0.095f, center = Offset(w * 0.28f, h * 0.72f))
    drawCircle(color = Color(0xFF6B3EC4), radius = w * 0.04f, center = Offset(w * 0.28f, h * 0.72f))
    // Floor nozzle
    drawRoundRect(
        color = LunivaWarmYellow,
        topLeft = Offset(w * 0.66f, h * 0.72f),
        size = Size(w * 0.22f, h * 0.09f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    // Soft sparkle dust dots
    drawCircle(color = LunivaCreamWhite.copy(alpha = 0.5f + 0.4f * pulse), radius = w * 0.022f, center = Offset(w * 0.60f, h * 0.79f))
    drawCircle(color = LunivaWarmYellow.copy(alpha = 0.6f + 0.3f * pulse), radius = w * 0.018f, center = Offset(w * 0.53f, h * 0.74f))
}

private fun DrawScope.drawElectricFan(phase: Float) {
    val w = size.width
    val h = size.height
    val headCenter = Offset(w * 0.50f, h * 0.42f)
    // Stand neck & base
    drawRoundRect(
        color = LunivaCreamWhite.copy(alpha = 0.85f),
        topLeft = Offset(w * 0.455f, h * 0.62f),
        size = Size(w * 0.09f, h * 0.17f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    drawRoundRect(
        color = LunivaCreamWhite,
        topLeft = Offset(w * 0.30f, h * 0.76f),
        size = Size(w * 0.40f, h * 0.10f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
    )
    // Outer protective ring
    drawCircle(
        color = LunivaCreamWhite.copy(alpha = 0.22f),
        radius = w * 0.28f,
        center = headCenter
    )
    drawCircle(
        color = LunivaCreamWhite,
        radius = w * 0.28f,
        center = headCenter,
        style = Stroke(width = w * 0.045f)
    )
    // Rotating 4 fan blades
    rotate(degrees = phase * 360f, pivot = headCenter) {
        for (i in 0 until 4) {
            rotate(degrees = i * 90f, pivot = headCenter) {
                drawOval(
                    color = LunivaCreamWhite.copy(alpha = 0.92f),
                    topLeft = Offset(headCenter.x - w * 0.065f, headCenter.y - w * 0.23f),
                    size = Size(w * 0.13f, w * 0.20f)
                )
            }
        }
    }
    // Center cap
    drawCircle(color = LunivaWarmYellow, radius = w * 0.07f, center = headCenter)
}

private fun DrawScope.drawShower(phase: Float) {
    val w = size.width
    val h = size.height
    // Pipe arc
    val pipe = Path().apply {
        moveTo(w * 0.20f, h * 0.78f)
        lineTo(w * 0.20f, h * 0.34f)
        quadraticTo(w * 0.20f, h * 0.16f, w * 0.42f, h * 0.18f)
        lineTo(w * 0.52f, h * 0.24f)
    }
    drawPath(pipe, color = LunivaCreamWhite, style = Stroke(width = w * 0.06f, cap = StrokeCap.Round))
    // Shower head bell
    val head = Path().apply {
        moveTo(w * 0.42f, h * 0.34f)
        quadraticTo(w * 0.56f, h * 0.16f, w * 0.72f, h * 0.34f)
        close()
    }
    drawPath(head, color = LunivaWarmYellow)
    // Falling shimmering water drops
    val dropOffset = phase * h * 0.14f
    for (col in 0..3) {
        for (row in 0..2) {
            val baseX = w * (0.44f + col * 0.09f)
            val baseY = h * (0.43f + row * 0.14f) + dropOffset
            val wrappedY = if (baseY > h * 0.85f) baseY - h * 0.42f else baseY
            drawLine(
                color = LunivaCreamWhite.copy(alpha = 0.88f),
                start = Offset(baseX, wrappedY),
                end = Offset(baseX + w * 0.02f, wrappedY + h * 0.07f),
                strokeWidth = w * 0.032f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawAirConditioner(phase: Float) {
    val w = size.width
    val h = size.height
    // Main wall unit
    drawRoundRect(
        color = LunivaCreamWhite,
        topLeft = Offset(w * 0.12f, h * 0.22f),
        size = Size(w * 0.76f, h * 0.30f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    // Vent slit
    drawRoundRect(
        color = Color(0xFF3E5DC2),
        topLeft = Offset(w * 0.20f, h * 0.41f),
        size = Size(w * 0.60f, h * 0.055f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
    )
    // Status LED
    drawCircle(color = LunivaWarmYellow, radius = w * 0.028f, center = Offset(w * 0.76f, h * 0.31f))
    // Cool breeze ribbons below
    val sway = sin(phase * 2 * PI).toFloat() * w * 0.03f
    for (i in 0..2) {
        val x = w * (0.30f + i * 0.20f)
        val p = Path().apply {
            moveTo(x, h * 0.55f)
            quadraticTo(x + sway, h * 0.67f, x - sway * 0.8f, h * 0.80f)
        }
        drawPath(p, color = LunivaCreamWhite.copy(alpha = 0.8f), style = Stroke(width = w * 0.038f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawCarEngine(pulse: Float) {
    val w = size.width
    val h = size.height
    val bounce = pulse * h * 0.022f
    // Car cabin roof
    val roof = Path().apply {
        moveTo(w * 0.25f, h * 0.48f - bounce)
        quadraticTo(w * 0.34f, h * 0.26f - bounce, w * 0.50f, h * 0.26f - bounce)
        quadraticTo(w * 0.66f, h * 0.26f - bounce, w * 0.75f, h * 0.48f - bounce)
        close()
    }
    drawPath(roof, color = LunivaCreamWhite.copy(alpha = 0.92f))
    // Car window
    drawRoundRect(
        color = Color(0xFF5A8DEE),
        topLeft = Offset(w * 0.34f, h * 0.32f - bounce),
        size = Size(w * 0.32f, h * 0.14f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
    )
    // Lower body
    drawRoundRect(
        color = LunivaCreamWhite,
        topLeft = Offset(w * 0.14f, h * 0.46f - bounce),
        size = Size(w * 0.72f, h * 0.22f),
        cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
    )
    // Glowing headlight
    drawCircle(color = LunivaWarmYellow, radius = w * 0.048f, center = Offset(w * 0.78f, h * 0.56f - bounce))
    // Wheels
    drawCircle(color = Color(0xFF283759), radius = w * 0.095f, center = Offset(w * 0.30f, h * 0.70f))
    drawCircle(color = LunivaCreamWhite, radius = w * 0.04f, center = Offset(w * 0.30f, h * 0.70f))
    drawCircle(color = Color(0xFF283759), radius = w * 0.095f, center = Offset(w * 0.70f, h * 0.70f))
    drawCircle(color = LunivaCreamWhite, radius = w * 0.04f, center = Offset(w * 0.70f, h * 0.70f))
}

private fun DrawScope.drawTrain(phase: Float, pulse: Float) {
    val w = size.width
    val h = size.height
    val puffShift = phase * w * 0.10f
    // Cute smoke puffs
    drawCircle(color = LunivaCreamWhite.copy(alpha = 0.75f), radius = w * 0.055f, center = Offset(w * 0.64f - puffShift * 0.5f, h * 0.25f))
    drawCircle(color = LunivaCreamWhite.copy(alpha = 0.55f), radius = w * 0.075f, center = Offset(w * 0.52f - puffShift, h * 0.18f))
    // Chimney
    drawRoundRect(
        color = LunivaWarmYellow,
        topLeft = Offset(w * 0.62f, h * 0.31f),
        size = Size(w * 0.10f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
    )
    // Cab
    drawRoundRect(
        color = LunivaCreamWhite,
        topLeft = Offset(w * 0.18f, h * 0.32f),
        size = Size(w * 0.26f, h * 0.36f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
    )
    // Cab window
    drawRoundRect(
        color = Color(0xFF9F336B),
        topLeft = Offset(w * 0.23f, h * 0.38f),
        size = Size(w * 0.15f, h * 0.13f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
    )
    // Boiler
    drawRoundRect(
        color = LunivaCreamWhite.copy(alpha = 0.94f),
        topLeft = Offset(w * 0.40f, h * 0.44f),
        size = Size(w * 0.40f, h * 0.24f),
        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
    )
    // Wheels
    val bob = pulse * h * 0.01f
    for (x in listOf(0.29f, 0.52f, 0.71f)) {
        drawCircle(color = LunivaWarmYellow, radius = w * 0.078f, center = Offset(w * x, h * 0.71f + bob))
        drawCircle(color = Color(0xFF9F336B), radius = w * 0.03f, center = Offset(w * x, h * 0.71f + bob))
    }
}

private fun DrawScope.drawHeartbeat(pulse: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.5f, h * 0.52f)
    val scale = 0.92f + 0.14f * pulse
    // Soft glowing outer halo
    drawCircle(
        color = LunivaCreamWhite.copy(alpha = 0.18f + 0.14f * pulse),
        radius = w * 0.36f * scale,
        center = c
    )
    // Plump friendly heart
    val heart = Path().apply {
        val hw = w * 0.30f * scale
        val hh = h * 0.28f * scale
        moveTo(c.x, c.y + hh * 0.95f)
        cubicTo(c.x - hw * 1.45f, c.y + hh * 0.20f, c.x - hw * 1.15f, c.y - hh * 1.05f, c.x, c.y - hh * 0.28f)
        cubicTo(c.x + hw * 1.15f, c.y - hh * 1.05f, c.x + hw * 1.45f, c.y + hh * 0.20f, c.x, c.y + hh * 0.95f)
        close()
    }
    drawPath(heart, color = LunivaCreamWhite)
    // Inner golden shine
    drawCircle(
        color = LunivaWarmYellow.copy(alpha = 0.75f),
        radius = w * 0.045f,
        center = Offset(c.x - w * 0.10f * scale, c.y - h * 0.07f * scale)
    )
}

private fun DrawScope.drawWombSound(pulse: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.5f, h * 0.5f)
    // Cozy warm cocoon concentric halos
    for (i in 3 downTo 1) {
        val r = w * (0.14f + i * 0.085f + pulse * 0.025f)
        drawCircle(
            color = LunivaCreamWhite.copy(alpha = 0.16f + (4 - i) * 0.12f),
            radius = r,
            center = c
        )
    }
    drawCircle(color = LunivaWarmYellow, radius = w * 0.12f, center = c)
    drawCircle(color = LunivaCreamWhite, radius = w * 0.06f, center = Offset(c.x - w * 0.02f, c.y - h * 0.02f))
}

private fun DrawScope.drawGentleShushing(phase: Float) {
    val w = size.width
    val h = size.height
    // Crescent moon on left
    drawMoonCrescent(center = Offset(w * 0.34f, h * 0.48f), radius = w * 0.20f, moonColor = LunivaWarmYellow, cutoutColor = Color(0xFF946BE8))
    // Flowing soft "shhh" sound arcs on right
    for (i in 0..2) {
        val r = w * (0.16f + i * 0.10f)
        val alpha = 0.45f + 0.45f * sin((phase * 2 * PI - i * 0.8)).toFloat().coerceIn(0f, 1f)
        drawArc(
            color = LunivaCreamWhite.copy(alpha = alpha),
            startAngle = -38f,
            sweepAngle = 76f,
            useCenter = false,
            topLeft = Offset(w * 0.44f - r * 0.2f, h * 0.50f - r),
            size = Size(r * 1.4f, r * 2f),
            style = Stroke(width = w * 0.042f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawSoftBreathing(pulse: Float) {
    val w = size.width
    val h = size.height
    val s = 0.92f + 0.12f * pulse
    // Breathing fluffy cloud
    drawFluffyCloud(
        center = Offset(w * 0.50f, h * 0.52f),
        width = w * 0.66f * s,
        color = LunivaCreamWhite
    )
    // Gentle floating stars above
    drawFourPointStar(Offset(w * 0.28f, h * 0.26f), w * 0.055f, LunivaWarmYellow)
    drawFourPointStar(Offset(w * 0.74f, h * 0.28f), w * 0.045f, LunivaWarmYellow)
}

private fun DrawScope.drawWhiteNoise(pulse: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.5f, h * 0.5f)
    // Calming concentric ripple rings
    for (i in 1..4) {
        val r = w * (0.09f * i + pulse * 0.025f)
        drawCircle(
            color = LunivaCreamWhite.copy(alpha = 0.9f - i * 0.17f),
            radius = r,
            center = c,
            style = Stroke(width = w * 0.036f)
        )
    }
    drawCircle(color = LunivaWarmYellow, radius = w * 0.075f, center = c)
}

private fun DrawScope.drawRain(phase: Float) {
    val w = size.width
    val h = size.height
    // Falling raindrops
    val shift = phase * h * 0.16f
    val xs = listOf(0.30f, 0.44f, 0.58f, 0.72f)
    for ((idx, xf) in xs.withIndex()) {
        val yStart = h * (0.56f + ((idx % 2) * 0.07f)) + shift
        val y = if (yStart > h * 0.80f) yStart - h * 0.24f else yStart
        drawLine(
            color = LunivaWarmYellow.copy(alpha = 0.9f),
            start = Offset(w * xf, y),
            end = Offset(w * (xf - 0.04f), y + h * 0.10f),
            strokeWidth = w * 0.042f,
            cap = StrokeCap.Round
        )
    }
    // Fluffy raincloud
    drawFluffyCloud(
        center = Offset(w * 0.50f, h * 0.38f),
        width = w * 0.66f,
        color = LunivaCreamWhite
    )
}

private fun DrawScope.drawOceanWaves(phase: Float) {
    val w = size.width
    val h = size.height
    // Small glowing moon above the sea
    drawCircle(color = LunivaWarmYellow, radius = w * 0.11f, center = Offset(w * 0.68f, h * 0.28f))
    // 3 rolling wave bands
    for (layer in 0..2) {
        val baseY = h * (0.50f + layer * 0.13f)
        val amp = h * 0.055f
        val offsetPhase = (phase * 2 * PI + layer * 1.4).toFloat()
        val path = Path().apply {
            moveTo(w * 0.10f, baseY)
            for (step in 1..20) {
                val x = w * (0.10f + 0.80f * step / 20f)
                val y = baseY + sin(step * 0.65f + offsetPhase) * amp
                lineTo(x, y)
            }
        }
        drawPath(
            path = path,
            color = LunivaCreamWhite.copy(alpha = 0.55f + layer * 0.22f),
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawFlowingWater(phase: Float) {
    val w = size.width
    val h = size.height
    // Smooth river pebbles at bottom
    drawOval(color = Color(0xFF156958), topLeft = Offset(w * 0.18f, h * 0.70f), size = Size(w * 0.24f, h * 0.12f))
    drawOval(color = Color(0xFF1B7D69), topLeft = Offset(w * 0.54f, h * 0.72f), size = Size(w * 0.28f, h * 0.11f))
    // Flowing ribbons
    val shift = sin(phase * 2 * PI).toFloat() * w * 0.04f
    for (i in 0..2) {
        val y = h * (0.30f + i * 0.15f)
        val path = Path().apply {
            moveTo(w * 0.14f, y)
            cubicTo(w * 0.36f, y - h * 0.08f + shift, w * 0.64f, y + h * 0.08f - shift, w * 0.86f, y)
        }
        drawPath(
            path = path,
            color = LunivaCreamWhite.copy(alpha = 0.65f + i * 0.14f),
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawForest(pulse: Float) {
    val w = size.width
    val h = size.height
    // Back side trees
    drawPineTree(centerX = w * 0.28f, bottomY = h * 0.78f, treeHeight = h * 0.42f, color = Color(0xFFBCE8CE))
    drawPineTree(centerX = w * 0.72f, bottomY = h * 0.78f, treeHeight = h * 0.42f, color = Color(0xFFBCE8CE))
    // Center hero tree
    drawPineTree(centerX = w * 0.50f, bottomY = h * 0.82f, treeHeight = h * 0.54f, color = LunivaCreamWhite)
    // Twinkling fireflies
    drawCircle(color = LunivaWarmYellow.copy(alpha = 0.5f + 0.5f * pulse), radius = w * 0.032f, center = Offset(w * 0.25f, h * 0.25f))
    drawCircle(color = LunivaWarmYellow.copy(alpha = 0.9f - 0.4f * pulse), radius = w * 0.025f, center = Offset(w * 0.76f, h * 0.28f))
}

private fun DrawScope.drawWind(phase: Float) {
    val w = size.width
    val h = size.height
    val drift = sin(phase * 2 * PI).toFloat() * w * 0.03f
    for (i in 0..2) {
        val y = h * (0.32f + i * 0.18f)
        val len = w * (0.58f - i * 0.06f)
        val p = Path().apply {
            moveTo(w * 0.16f + drift, y)
            lineTo(w * 0.16f + len + drift, y)
            quadraticTo(w * 0.24f + len + drift, y, w * 0.24f + len + drift, y - h * 0.07f)
            quadraticTo(w * 0.24f + len + drift, y - h * 0.12f, w * 0.18f + len + drift, y - h * 0.11f)
        }
        drawPath(p, color = LunivaCreamWhite.copy(alpha = 0.85f), style = Stroke(width = w * 0.044f, cap = StrokeCap.Round))
    }
    // Little floating golden leaf
    drawOval(
        color = LunivaWarmYellow,
        topLeft = Offset(w * 0.68f + drift, h * 0.66f),
        size = Size(w * 0.12f, h * 0.07f)
    )
}

private fun DrawScope.drawBirds(pulse: Float) {
    val w = size.width
    val h = size.height
    val bob = pulse * h * 0.02f
    // Cozy twig
    drawLine(
        color = Color(0xFF286939),
        start = Offset(w * 0.16f, h * 0.74f),
        end = Offset(w * 0.84f, h * 0.68f),
        strokeWidth = w * 0.045f,
        cap = StrokeCap.Round
    )
    // Plump cute songbird body
    drawOval(
        color = LunivaCreamWhite,
        topLeft = Offset(w * 0.28f, h * 0.38f - bob),
        size = Size(w * 0.38f, h * 0.30f)
    )
    // Wing
    drawOval(
        color = Color(0xFFBDF2C8),
        topLeft = Offset(w * 0.35f, h * 0.46f - bob),
        size = Size(w * 0.20f, h * 0.15f)
    )
    // Beak
    val beak = Path().apply {
        moveTo(w * 0.64f, h * 0.47f - bob)
        lineTo(w * 0.75f, h * 0.51f - bob)
        lineTo(w * 0.64f, h * 0.55f - bob)
        close()
    }
    drawPath(beak, color = LunivaWarmYellow)
    // Cute eye
    drawCircle(color = Color(0xFF255933), radius = w * 0.026f, center = Offset(w * 0.57f, h * 0.48f - bob))
    // Floating melody note
    drawMusicNote(Offset(w * 0.74f, h * 0.28f - bob * 1.5f), w * 0.13f, LunivaWarmYellow)
}

private fun DrawScope.drawMusicBox(pulse: Float) {
    val w = size.width
    val h = size.height
    // Music box chest
    drawRoundRect(
        color = LunivaCreamWhite,
        topLeft = Offset(w * 0.20f, h * 0.46f),
        size = Size(w * 0.60f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
    )
    // Open lid accent
    drawRoundRect(
        color = LunivaWarmYellow,
        topLeft = Offset(w * 0.24f, h * 0.40f),
        size = Size(w * 0.52f, h * 0.08f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    // Winding key on side
    drawCircle(color = LunivaWarmYellow, radius = w * 0.055f, center = Offset(w * 0.85f, h * 0.63f), style = Stroke(width = w * 0.03f))
    // Floating melody notes
    val rise = pulse * h * 0.05f
    drawMusicNote(Offset(w * 0.42f, h * 0.28f - rise), w * 0.14f, LunivaCreamWhite)
    drawMusicNote(Offset(w * 0.62f, h * 0.22f + rise * 0.6f), w * 0.11f, LunivaWarmYellow)
}

private fun DrawScope.drawGentlePiano(pulse: Float) {
    val w = size.width
    val h = size.height
    // Rounded keyboard frame
    drawRoundRect(
        color = LunivaCreamWhite,
        topLeft = Offset(w * 0.14f, h * 0.40f),
        size = Size(w * 0.72f, h * 0.40f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    // Key dividers
    for (i in 1..4) {
        val x = w * (0.14f + i * (0.72f / 5f))
        drawLine(
            color = Color(0xFF3554B8).copy(alpha = 0.28f),
            start = Offset(x, h * 0.42f),
            end = Offset(x, h * 0.78f),
            strokeWidth = w * 0.016f
        )
    }
    // Black keys
    for (idx in listOf(0, 1, 3)) {
        val x = w * (0.24f + idx * (0.72f / 5f))
        drawRoundRect(
            color = Color(0xFF1B2E6B),
            topLeft = Offset(x, h * 0.40f),
            size = Size(w * 0.09f, h * 0.22f),
            cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
        )
    }
    // Floating musical notes above piano
    val lift = pulse * h * 0.045f
    drawMusicNote(Offset(w * 0.36f, h * 0.25f - lift), w * 0.13f, LunivaWarmYellow)
    drawFourPointStar(Offset(w * 0.68f, h * 0.24f + lift * 0.5f), w * 0.055f, LunivaWarmYellow)
}

private fun DrawScope.drawLullaby(pulse: Float) {
    val w = size.width
    val h = size.height
    // Big cheerful golden moon
    drawMoonCrescent(
        center = Offset(w * 0.46f, h * 0.52f),
        radius = w * 0.27f,
        moonColor = LunivaWarmYellow,
        cutoutColor = Color(0xFF4B46A8)
    )
    // Twinkling stars & melody note
    val twinkle = 0.85f + 0.25f * pulse
    drawFourPointStar(Offset(w * 0.68f, h * 0.30f), w * 0.07f * twinkle, LunivaCreamWhite)
    drawFourPointStar(Offset(w * 0.76f, h * 0.56f), w * 0.055f * (1.8f - twinkle), LunivaWarmYellow)
    drawMusicNote(Offset(w * 0.62f, h * 0.46f), w * 0.13f, LunivaCreamWhite)
}

// ==================== SHARED SHAPE HELPERS ====================

private fun DrawScope.drawFluffyCloud(center: Offset, width: Float, color: Color) {
    val rMain = width * 0.26f
    val rSide = width * 0.20f
    drawCircle(color = color, radius = rMain, center = Offset(center.x, center.y - rMain * 0.35f))
    drawCircle(color = color, radius = rSide, center = Offset(center.x - width * 0.26f, center.y))
    drawCircle(color = color, radius = rSide, center = Offset(center.x + width * 0.26f, center.y))
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - width * 0.42f, center.y - rSide * 0.45f),
        size = Size(width * 0.84f, rSide * 1.45f),
        cornerRadius = CornerRadius(rSide, rSide)
    )
}

private fun DrawScope.drawMoonCrescent(center: Offset, radius: Float, moonColor: Color, cutoutColor: Color) {
    drawCircle(color = moonColor, radius = radius, center = center)
    drawCircle(
        color = cutoutColor,
        radius = radius * 0.82f,
        center = Offset(center.x + radius * 0.42f, center.y - radius * 0.16f)
    )
}

private fun DrawScope.drawFourPointStar(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawPineTree(centerX: Float, bottomY: Float, treeHeight: Float, color: Color) {
    val trunkW = treeHeight * 0.16f
    val trunkH = treeHeight * 0.22f
    drawRoundRect(
        color = Color(0xFF215E3C),
        topLeft = Offset(centerX - trunkW / 2f, bottomY - trunkH),
        size = Size(trunkW, trunkH),
        cornerRadius = CornerRadius(trunkW * 0.3f, trunkW * 0.3f)
    )
    val foliageBottom = bottomY - trunkH * 0.7f
    val foliageH = treeHeight * 0.84f
    val halfW = treeHeight * 0.38f
    val tree = Path().apply {
        moveTo(centerX, foliageBottom - foliageH)
        lineTo(centerX + halfW, foliageBottom)
        lineTo(centerX - halfW, foliageBottom)
        close()
    }
    drawPath(tree, color = color)
}

private fun DrawScope.drawMusicNote(center: Offset, noteSize: Float, color: Color) {
    val headR = noteSize * 0.28f
    drawCircle(color = color, radius = headR, center = Offset(center.x - headR * 0.3f, center.y + noteSize * 0.25f))
    drawLine(
        color = color,
        start = Offset(center.x + headR * 0.55f, center.y + noteSize * 0.25f),
        end = Offset(center.x + headR * 0.55f, center.y - noteSize * 0.45f),
        strokeWidth = noteSize * 0.14f,
        cap = StrokeCap.Round
    )
    val flag = Path().apply {
        moveTo(center.x + headR * 0.55f, center.y - noteSize * 0.45f)
        quadraticTo(center.x + noteSize * 0.65f, center.y - noteSize * 0.35f, center.x + noteSize * 0.48f, center.y - noteSize * 0.05f)
    }
    drawPath(flag, color = color, style = Stroke(width = noteSize * 0.14f, cap = StrokeCap.Round))
}
