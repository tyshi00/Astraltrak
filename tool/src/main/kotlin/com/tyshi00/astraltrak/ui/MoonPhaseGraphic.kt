package com.tyshi00.astraltrak.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.tyshi00.astraltrak.astro.MoonCalculator
import kotlin.math.abs

/**
 * Draws a moon phase circle. The illuminated portion is drawn in the
 * content color and the shadowed portion in the background color.
 *
 * @param age Moon age in days (0 = new, ~14.76 = full)
 * @param contentColor The "lit" color (usually white on dark themes)
 * @param backgroundColor The "shadow" color (usually black on dark themes)
 * @param sizeDp Diameter in dp
 */
@Composable
fun MoonPhaseGraphic(
    age: Double,
    contentColor: Color,
    backgroundColor: Color,
    sizeDp: Float = 80f,
) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        drawMoonPhase(age, contentColor, backgroundColor)
    }
}

private fun DrawScope.drawMoonPhase(
    age: Double,
    contentColor: Color,
    backgroundColor: Color,
) {
    val w = size.width
    val h = size.height
    val r = w / 2f
    val cx = r
    val cy = h / 2f

    // Draw full circle as background (dark side)
    drawCircle(color = backgroundColor, radius = r, center = Offset(cx, cy))

    // Draw outline
    drawCircle(
        color = contentColor,
        radius = r,
        center = Offset(cx, cy),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f),
    )

    val fraction = age / MoonCalculator.SYNODIC_MONTH // 0..1 through the cycle
    // illumination: 0 at new, 1 at full, 0 at new again
    val illumination = MoonCalculator.illumination(age)

    // Waxing (0-0.5 fraction): illuminated from right
    // Waning (0.5-1.0 fraction): illuminated from left
    val waxing = fraction < 0.5

    // We draw the illuminated part using oval clipping approach.
    // For simplicity, draw vertical slices.
    val sliceCount = (w / 2).toInt().coerceAtLeast(40)

    for (i in 0..sliceCount) {
        val xNorm = i.toFloat() / sliceCount // 0..1 across diameter
        val x = xNorm * w

        // y-extent of the moon circle at this x
        val dx = x - cx
        if (abs(dx) >= r) continue
        val halfHeight = kotlin.math.sqrt((r * r - dx * dx).toDouble()).toFloat()

        // Determine if this slice is illuminated
        val isLit = if (waxing) {
            // Right side lights up first
            xNorm >= (1.0f - illumination.toFloat())
        } else {
            // Left side stays lit, right goes dark
            xNorm <= illumination.toFloat()
        }

        if (isLit) {
            drawLine(
                color = contentColor,
                start = Offset(x, cy - halfHeight),
                end = Offset(x, cy + halfHeight),
                strokeWidth = 2f,
            )
        }
    }
}
