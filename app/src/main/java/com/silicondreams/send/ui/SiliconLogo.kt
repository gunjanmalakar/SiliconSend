package com.silicondreams.send.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.silicondreams.send.ui.theme.SiliconCyan
import com.silicondreams.send.ui.theme.SiliconIndigo
import kotlin.math.cos
import kotlin.math.sin

/**
 * The animated Silicon Send logo: a paper plane in a gradient squircle with a motion trail,
 * sweeping shimmer, orbiting signal dots and a gentle "fly" bob. Matches branding/logo_master.svg.
 */
@Composable
fun SiliconLogo(modifier: Modifier = Modifier, animated: Boolean = true) {
    val scale = remember { Animatable(if (animated) 0.62f else 1f) }
    val alpha = remember { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(animated) {
        if (animated) {
            alpha.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(animated) {
        if (animated) scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow))
    }

    val t = rememberInfiniteTransition(label = "logo")
    val shimmer by t.animateFloat(
        -0.4f, 1.4f,
        infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "shimmer"
    )
    val bob by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob"
    )
    val orbit by t.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart), label = "orbit"
    )

    Canvas(modifier) {
        val s = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f
        scale(if (animated) scale.value else 1f, Offset(cx, cy)) {
            drawLogo(s, cx, cy, shimmer, bob, orbit, if (animated) alpha.value else 1f)
        }
    }
}

private fun DrawScope.drawLogo(s: Float, cx: Float, cy: Float, shimmer: Float, bob: Float, orbit: Float, a: Float) {
    val pad = s * 0.07f
    val left = cx - s / 2f + pad
    val top = cy - s / 2f + pad
    val side = s - pad * 2f
    val radius = side * 0.265f

    val badge = Path().apply {
        addRoundRect(RoundRect(Rect(left, top, left + side, top + side), CornerRadius(radius, radius)))
    }

    // badge gradient
    drawPath(
        badge,
        Brush.linearGradient(
            colors = listOf(SiliconIndigo, Color(0xFF2563EB), SiliconCyan),
            start = Offset(left, top),
            end = Offset(left + side, top + side),
        ),
        alpha = a,
    )
    // top-left highlight
    drawPath(
        badge,
        Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(left + side * 0.3f, top + side * 0.26f),
            radius = side * 0.7f,
        ),
        alpha = a,
    )

    // sweeping shimmer, clipped to badge
    clipPath(badge) {
        val bandW = side * 0.33f
        val x = left + shimmer * side
        rotate(18f, Offset(x, cy)) {
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.16f * a), Color.Transparent),
                    startX = x - bandW, endX = x + bandW,
                ),
                topLeft = Offset(x - bandW, top - side),
                size = androidx.compose.ui.geometry.Size(bandW * 2, side * 3),
            )
        }
    }

    // orbiting signal dots
    val orbR = side * 0.40f
    for (i in 0 until 2) {
        val ang = Math.toRadians((orbit + i * 180f).toDouble())
        val ox = cx + cos(ang).toFloat() * orbR
        val oy = cy + sin(ang).toFloat() * orbR
        drawCircle(Color.White.copy(alpha = 0.75f * a), radius = side * (0.018f - i * 0.004f), center = Offset(ox, oy))
    }

    // plane group: slight bob + rotation, drawn in a 24-unit coordinate scaled up
    val planeScale = side / 24f * 0.62f
    val bobDx = (bob - 0.5f) * side * 0.04f
    translate(cx - side * 0.07f + bobDx, cy + bobDx * 0.6f) {
        rotate(-8f, Offset(0f, 0f)) {
            scale(planeScale, planeScale, Offset(0f, 0f)) {
                // motion trail (in plane-local units, behind the tail)
                for (i in 0 until 2) {
                    drawLine(
                        Color.White.copy(alpha = (0.30f + i * 0.15f) * a),
                        start = Offset(-13f - i * 0.5f, 10f + i * 4f),
                        end = Offset(-4f, 9f + i * 4f),
                        strokeWidth = 1.8f, cap = StrokeCap.Round,
                    )
                }
                // Material "send" paper-plane glyph, centered on its own ~(9,12)
                translate(-9f, -12f) {
                    val plane = Path().apply {
                        moveTo(2.01f, 21f); lineTo(23f, 12f); lineTo(2.01f, 3f)
                        lineTo(2f, 10f); lineTo(17f, 12f); lineTo(2f, 14f); close()
                    }
                    drawPath(plane, Color.White.copy(alpha = a))
                    // crease shadow
                    val crease = Path().apply { moveTo(2f, 10f); lineTo(17f, 12f); lineTo(2f, 14f); close() }
                    drawPath(crease, Color(0xFF9FC0FF).copy(alpha = 0.55f * a))
                }
            }
        }
    }
}
