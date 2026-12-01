package com.luniva.features.mixstudio

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.luniva.core.theme.LunivaCreamWhite
import com.luniva.core.theme.LunivaSoftCloud
import com.luniva.core.theme.LunivaSurfaceSoft
import com.luniva.core.theme.LunivaWarmYellow
import com.luniva.data.mix.PresetIllustrationType

/**
 * Original storybook Compose Canvas artwork for the 6 built-in Ready Mixes.
 * Designed to match Luniva's colorful, rounded, warm bedtime illustration style.
 */
@Composable
fun PresetArtworkCanvas(
    type: PresetIllustrationType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        when (type) {
            PresetIllustrationType.DEEP_SLEEP -> drawDeepSleepArt()
            PresetIllustrationType.COZY_NIGHT -> drawCozyNightArt()
            PresetIllustrationType.MOTHERS_WOMB -> drawMothersWombArt()
            PresetIllustrationType.RAINY_EVENING -> drawRainyEveningArt()
            PresetIllustrationType.SOFT_COMFORT -> drawSoftComfortArt()
            PresetIllustrationType.NATURE_DREAM -> drawNatureDreamArt()
        }
    }
}

/**
 * Friendly illustrated cloud with floating musical notes and glowing stars for the empty My Mixes state.
 */
@Composable
fun EmptyMyMixesIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawCircle(
            color = LunivaSurfaceSoft,
            radius = w * 0.46f,
            center = Offset(w * 0.50f, h * 0.50f)
        )

        // Concentric sound wave rings
        drawCircle(
            color = LunivaWarmYellow.copy(alpha = 0.22f),
            radius = w * 0.34f,
            center = Offset(w * 0.50f, h * 0.44f),
            style = Stroke(width = w * 0.025f)
        )
        drawCircle(
            color = Color(0xFF63D9D0).copy(alpha = 0.26f),
            radius = w * 0.24f,
            center = Offset(w * 0.50f, h * 0.44f),
            style = Stroke(width = w * 0.025f)
        )

        // Friendly mixer sliders silhouette inside glowing cloud
        val barXs = listOf(w * 0.36f, w * 0.50f, w * 0.64f)
        val knobYs = listOf(h * 0.36f, h * 0.48f, h * 0.32f)
        val knobColors = listOf(LunivaWarmYellow, Color(0xFF63D9D0), Color(0xFFFF8DB6))

        barXs.forEachIndexed { idx, x ->
            drawLine(
                color = LunivaCreamWhite.copy(alpha = 0.72f),
                start = Offset(x, h * 0.26f),
                end = Offset(x, h * 0.58f),
                strokeWidth = w * 0.036f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = knobColors[idx],
                radius = w * 0.062f,
                center = Offset(x, knobYs[idx])
            )
            drawCircle(
                color = LunivaCreamWhite,
                radius = w * 0.024f,
                center = Offset(x, knobYs[idx])
            )
        }

        // Fluffy cloud base
        drawFluffyCloud(
            centerX = w * 0.50f,
            baseY = h * 0.70f,
            scale = w * 0.48f,
            color = LunivaCreamWhite
        )

        // Twinkling stars
        drawFourPointStar(Offset(w * 0.24f, h * 0.28f), w * 0.065f, LunivaWarmYellow)
        drawFourPointStar(Offset(w * 0.78f, h * 0.26f), w * 0.055f, LunivaCreamWhite)
        drawFourPointStar(Offset(w * 0.80f, h * 0.54f), w * 0.045f, LunivaWarmYellow.copy(alpha = 0.85f))
    }
}

private fun DrawScope.drawDeepSleepArt() {
    val w = size.width
    val h = size.height

    // Soft glowing halo
    drawCircle(
        color = LunivaWarmYellow.copy(alpha = 0.22f),
        radius = w * 0.36f,
        center = Offset(w * 0.46f, h * 0.44f)
    )
    // Crescent moon
    val moonC = Offset(w * 0.44f, h * 0.44f)
    val moonR = w * 0.26f
    drawCircle(color = LunivaWarmYellow, radius = moonR, center = moonC)
    drawCircle(
        color = Color(0xFF2C3E8F),
        radius = moonR * 0.80f,
        center = Offset(moonC.x + moonR * 0.44f, moonC.y - moonR * 0.16f)
    )

    // Fluffy cloud at bottom
    drawFluffyCloud(w * 0.55f, h * 0.72f, w * 0.50f, LunivaCreamWhite.copy(alpha = 0.94f))

    // Stars
    drawFourPointStar(Offset(w * 0.76f, h * 0.26f), w * 0.09f, LunivaWarmYellow)
    drawFourPointStar(Offset(w * 0.22f, h * 0.26f), w * 0.055f, LunivaCreamWhite)
    drawFourPointStar(Offset(w * 0.78f, h * 0.50f), w * 0.05f, LunivaSoftCloud)
}

private fun DrawScope.drawCozyNightArt() {
    val w = size.width
    val h = size.height

    // Soft moon behind pines
    drawCircle(
        color = LunivaWarmYellow,
        radius = w * 0.16f,
        center = Offset(w * 0.68f, h * 0.28f)
    )

    // Two cozy layered pine trees
    drawPineTree(centerX = w * 0.36f, bottomY = h * 0.78f, width = w * 0.34f, height = h * 0.48f, color = Color(0xFF47C59E))
    drawPineTree(centerX = w * 0.64f, bottomY = h * 0.80f, width = w * 0.28f, height = h * 0.38f, color = Color(0xFF7BE3C4))

    // Gentle rain droplets
    val dropColor = LunivaSoftCloud.copy(alpha = 0.90f)
    listOf(
        Offset(w * 0.22f, h * 0.24f),
        Offset(w * 0.40f, h * 0.18f),
        Offset(w * 0.82f, h * 0.46f)
    ).forEach { pos ->
        drawLine(
            color = dropColor,
            start = pos,
            end = Offset(pos.x - w * 0.03f, pos.y + h * 0.10f),
            strokeWidth = w * 0.04f,
            cap = StrokeCap.Round
        )
    }
    drawFourPointStar(Offset(w * 0.24f, h * 0.46f), w * 0.06f, LunivaWarmYellow)
}

private fun DrawScope.drawMothersWombArt() {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.50f, h * 0.50f)

    // Warm concentric pulse rings
    drawCircle(color = LunivaCreamWhite.copy(alpha = 0.18f), radius = w * 0.44f, center = c)
    drawCircle(color = LunivaCreamWhite.copy(alpha = 0.24f), radius = w * 0.33f, center = c)

    // Rounded soothing heart in center
    val heartPath = Path().apply {
        moveTo(w * 0.50f, h * 0.74f)
        cubicTo(w * 0.18f, h * 0.56f, w * 0.20f, h * 0.24f, w * 0.50f, h * 0.38f)
        cubicTo(w * 0.80f, h * 0.24f, w * 0.82f, h * 0.56f, w * 0.50f, h * 0.74f)
        close()
    }
    drawPath(heartPath, color = Color(0xFFFFD8E6))

    // Inner warm yellow glow dot
    drawCircle(
        color = LunivaWarmYellow,
        radius = w * 0.08f,
        center = Offset(w * 0.50f, h * 0.52f)
    )
    drawFourPointStar(Offset(w * 0.78f, h * 0.22f), w * 0.065f, LunivaWarmYellow)
}

private fun DrawScope.drawRainyEveningArt() {
    val w = size.width
    val h = size.height

    // Cozy rain cloud
    drawFluffyCloud(w * 0.50f, h * 0.42f, w * 0.62f, LunivaCreamWhite)

    // Soft glowing lightning spark peek + soothing rain drops
    val dropStarts = listOf(w * 0.28f, w * 0.44f, w * 0.60f, w * 0.74f)
    dropStarts.forEachIndexed { i, x ->
        val topY = if (i % 2 == 0) h * 0.56f else h * 0.60f
        drawLine(
            color = if (i == 1) LunivaWarmYellow else Color(0xFF9EE7FF),
            start = Offset(x, topY),
            end = Offset(x - w * 0.05f, topY + h * 0.17f),
            strokeWidth = w * 0.052f,
            cap = StrokeCap.Round
        )
    }
    drawFourPointStar(Offset(w * 0.80f, h * 0.22f), w * 0.06f, LunivaWarmYellow)
}

private fun DrawScope.drawSoftComfortArt() {
    val w = size.width
    val h = size.height

    // Soft pillow cloud + gentle musical wave lines
    drawCircle(
        color = LunivaWarmYellow.copy(alpha = 0.20f),
        radius = w * 0.42f,
        center = Offset(w * 0.50f, h * 0.50f)
    )
    drawFluffyCloud(w * 0.50f, h * 0.54f, w * 0.64f, LunivaCreamWhite)

    // Gentle wavy sound ribbons above cloud
    val wavePath = Path().apply {
        moveTo(w * 0.22f, h * 0.26f)
        quadraticTo(w * 0.36f, h * 0.16f, w * 0.50f, h * 0.26f)
        quadraticTo(w * 0.64f, h * 0.36f, w * 0.78f, h * 0.24f)
    }
    drawPath(
        path = wavePath,
        color = LunivaWarmYellow,
        style = Stroke(width = w * 0.048f, cap = StrokeCap.Round)
    )

    drawFourPointStar(Offset(w * 0.24f, h * 0.76f), w * 0.06f, LunivaWarmYellow)
    drawFourPointStar(Offset(w * 0.76f, h * 0.74f), w * 0.05f, LunivaSoftCloud)
}

private fun DrawScope.drawNatureDreamArt() {
    val w = size.width
    val h = size.height

    // Soft pastel sun/moon orb
    drawCircle(
        color = LunivaWarmYellow,
        radius = w * 0.17f,
        center = Offset(w * 0.32f, h * 0.30f)
    )

    // Peaceful rolling forest hill
    val hillPath = Path().apply {
        moveTo(w * 0.08f, h * 0.72f)
        quadraticTo(w * 0.44f, h * 0.38f, w * 0.92f, h * 0.68f)
        lineTo(w * 0.92f, h * 0.84f)
        lineTo(w * 0.08f, h * 0.84f)
        close()
    }
    drawPath(hillPath, color = Color(0xFF7BE3B5))

    // Gentle ocean wave ribbon across bottom
    val wavePath = Path().apply {
        moveTo(w * 0.12f, h * 0.78f)
        quadraticTo(w * 0.32f, h * 0.68f, w * 0.50f, h * 0.78f)
        quadraticTo(w * 0.68f, h * 0.88f, w * 0.88f, h * 0.76f)
    }
    drawPath(
        path = wavePath,
        color = Color(0xFF8BE2FF),
        style = Stroke(width = w * 0.065f, cap = StrokeCap.Round)
    )

    // Two tiny distant bird silhouettes
    drawTinyBird(Offset(w * 0.64f, h * 0.28f), w * 0.07f, LunivaCreamWhite)
    drawTinyBird(Offset(w * 0.78f, h * 0.38f), w * 0.055f, LunivaCreamWhite.copy(alpha = 0.85f))
}

private fun DrawScope.drawFluffyCloud(
    centerX: Float,
    baseY: Float,
    scale: Float,
    color: Color
) {
    drawCircle(color = color, radius = scale * 0.28f, center = Offset(centerX, baseY - scale * 0.12f))
    drawCircle(color = color, radius = scale * 0.22f, center = Offset(centerX - scale * 0.27f, baseY))
    drawCircle(color = color, radius = scale * 0.22f, center = Offset(centerX + scale * 0.27f, baseY))
    drawRoundRect(
        color = color,
        topLeft = Offset(centerX - scale * 0.44f, baseY - scale * 0.06f),
        size = Size(scale * 0.88f, scale * 0.28f),
        cornerRadius = CornerRadius(scale * 0.14f, scale * 0.14f)
    )
}

private fun DrawScope.drawPineTree(
    centerX: Float,
    bottomY: Float,
    width: Float,
    height: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(centerX, bottomY - height)
        lineTo(centerX + width * 0.5f, bottomY)
        lineTo(centerX - width * 0.5f, bottomY)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawTinyBird(center: Offset, wingSpan: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x - wingSpan, center.y)
        quadraticTo(center.x - wingSpan * 0.4f, center.y - wingSpan * 0.6f, center.x, center.y)
        quadraticTo(center.x + wingSpan * 0.4f, center.y - wingSpan * 0.6f, center.x + wingSpan, center.y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = wingSpan * 0.35f, cap = StrokeCap.Round)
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
    drawPath(path, color)
}
