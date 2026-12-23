package com.rootine.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class HeaderSurfaceStyle(val key: String, val labelRes: Int) {
    SNOW("snow", R.string.surface_snow),
    MAZE("maze", R.string.surface_maze),
    CIRCUIT("circuit", R.string.surface_circuit),
    CODE_RAIN("code_rain", R.string.surface_code_rain),
    STILL("still", R.string.surface_still);

    companion object {
        fun fromKey(key: String): HeaderSurfaceStyle =
            entries.find { it.key == key } ?: CODE_RAIN
    }
}

private data class GlyphCol(
    val xFraction: Float,
    val speed: Float,
    val phaseOffset: Float,
    val length: Int,
    val seed: Int,
    val baseAlpha: Float
)

private data class SnowFlakeSpec(
    val xFraction: Float,
    val phaseOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val swayAmpDp: Float,
    val swayFreq: Float,
    val isCrystal: Boolean,
    val rotSpeed: Float,
    val alpha: Float
)

private data class CircuitTraceSpec(
    val startX: Float,
    val startY: Float,
    val dirRight: Boolean,
    val seg1: Float,
    val diagUp: Int, // -1 up, 0 straight, 1 down
    val diagLen: Float,
    val seg2: Float,
    val hollowEnd: Boolean,
    val pulsePhase: Float
)

private const val RAIN_GLYPHS = "0123456789:·•+–/|<>="

@Composable
fun HeaderSurfaceOverlay(
    surfaceKey: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val style = HeaderSurfaceStyle.fromKey(surfaceKey)
    if (style == HeaderSurfaceStyle.STILL) return

    val infiniteTransition = rememberInfiniteTransition(label = "header_surface_anim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "surface_phase"
    )

    when (style) {
        HeaderSurfaceStyle.CODE_RAIN -> CodeRainCanvas(phase, accentColor, modifier)
        HeaderSurfaceStyle.SNOW -> SnowCanvas(phase, accentColor, modifier)
        HeaderSurfaceStyle.MAZE -> MazeCanvas(phase, accentColor, modifier)
        HeaderSurfaceStyle.CIRCUIT -> CircuitCanvas(phase, accentColor, modifier)
        HeaderSurfaceStyle.STILL -> Unit
    }
}

@Composable
private fun CodeRainCanvas(phase: Float, accent: Color, modifier: Modifier) {
    val columns = remember {
        List(26) { i ->
            val h = abs((i * 73 + 19) * 31)
            GlyphCol(
                xFraction = (i + 0.5f) / 26f,
                speed = 0.45f + (h % 10) * 0.08f,
                phaseOffset = ((h * 17) % 100) / 100f,
                length = 6 + (h % 7),
                seed = h,
                baseAlpha = 0.14f + (h % 5) * 0.045f
            )
        }
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 11.5.sp.toPx()
            typeface = android.graphics.Typeface.MONOSPACE
        }
        val stepY = 14.dp.toPx()
        val totalSpan = h + stepY * 14f

        columns.forEach { col ->
            val x = col.xFraction * w
            val progress = (phase * col.speed + col.phaseOffset) % 1f
            val headY = progress * totalSpan - stepY * 3f

            for (j in 0 until col.length) {
                val y = headY - j * stepY
                if (y < -stepY || y > h + stepY) continue

                val charIdx = (col.seed + j * 13 + (phase * 6).toInt()) % RAIN_GLYPHS.length
                val ch = RAIN_GLYPHS[charIdx].toString()

                val tailFactor = 1f - (j.toFloat() / col.length.toFloat())
                val edgeFactor = minOf(
                    (y / (h * 0.22f)).coerceIn(0f, 1f),
                    ((h - y) / (h * 0.22f)).coerceIn(0f, 1f)
                )
                val alpha = (if (j == 0) col.baseAlpha * 1.9f else col.baseAlpha * tailFactor) * edgeFactor
                paint.color = accent.copy(alpha = alpha.coerceIn(0.02f, 0.44f)).toArgb()
                drawContext.canvas.nativeCanvas.drawText(ch, x, y, paint)
            }
        }
    }
}

@Composable
private fun SnowCanvas(phase: Float, accent: Color, modifier: Modifier) {
    val flakes = remember {
        List(30) { i ->
            val h = abs((i * 97 + 41) * 29)
            val isCrystal = i % 3 == 0
            SnowFlakeSpec(
                xFraction = ((h * 13) % 1000) / 1000f,
                phaseOffset = ((h * 37) % 1000) / 1000f,
                speed = if (isCrystal) 0.55f + (h % 5) * 0.1f else 0.7f + (h % 6) * 0.14f,
                radiusDp = if (isCrystal) 6.5f + (h % 7) * 1.35f else 1.5f + (h % 4) * 0.9f,
                swayAmpDp = 4f + (h % 9) * 1.2f,
                swayFreq = 1f + (h % 3),
                isCrystal = isCrystal,
                rotSpeed = if (h % 2 == 0) 1f else -1f,
                alpha = if (isCrystal) 0.24f + (h % 4) * 0.055f else 0.22f + (h % 5) * 0.06f
            )
        }
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 22.dp.toPx()

        flakes.forEach { flake ->
            val prog = (phase * flake.speed + flake.phaseOffset) % 1f
            val y = prog * (h + pad * 2f) - pad
            val sway = sin((phase * 2f * PI * flake.swayFreq + flake.phaseOffset * 6f).toDouble()).toFloat() * flake.swayAmpDp.dp.toPx()
            val x = flake.xFraction * w + sway
            val r = flake.radiusDp.dp.toPx()
            val edgeFade = minOf(
                ((y + pad) / (h * 0.2f)).coerceIn(0f, 1f),
                ((h + pad - y) / (h * 0.2f)).coerceIn(0f, 1f)
            )
            val color = accent.copy(alpha = (flake.alpha * edgeFade).coerceIn(0.03f, 0.48f))

            if (flake.isCrystal) {
                val angleOffset = phase * 2f * PI.toFloat() * flake.rotSpeed
                drawSnowCrystal(center = Offset(x, y), radius = r, rotationRad = angleOffset, color = color)
            } else {
                drawCircle(color = color, radius = r, center = Offset(x, y))
            }
        }
    }
}

private fun DrawScope.drawSnowCrystal(
    center: Offset,
    radius: Float,
    rotationRad: Float,
    color: Color
) {
    val mainStroke = (radius * 0.13f).coerceIn(1.dp.toPx(), 1.8.dp.toPx())
    val branchLen = radius * 0.38f
    val branchPos = radius * 0.6f

    for (i in 0 until 6) {
        val a = rotationRad + i * (PI.toFloat() / 3f)
        val endX = center.x + cos(a) * radius
        val endY = center.y + sin(a) * radius
        drawLine(
            color = color,
            start = center,
            end = Offset(endX, endY),
            strokeWidth = mainStroke,
            cap = StrokeCap.Round
        )

        val bx = center.x + cos(a) * branchPos
        val by = center.y + sin(a) * branchPos
        val leftA = a + 0.68f
        val rightA = a - 0.68f
        drawLine(
            color = color,
            start = Offset(bx, by),
            end = Offset(bx + cos(leftA) * branchLen, by + sin(leftA) * branchLen),
            strokeWidth = mainStroke * 0.85f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(bx, by),
            end = Offset(bx + cos(rightA) * branchLen, by + sin(rightA) * branchLen),
            strokeWidth = mainStroke * 0.85f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun MazeCanvas(phase: Float, accent: Color, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val cell = 24.dp.toPx()
        val cols = (size.width / cell).toInt() + 2
        val rows = (size.height / cell).toInt() + 2
        val strokeW = 1.5.dp.toPx()
        val waveCenter = phase * (size.width + size.height)

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val hash = abs((r * 131 + c * 977 + 17) * 31)
                val x0 = c * cell
                val y0 = r * cell
                val x1 = x0 + cell
                val y1 = y0 + cell

                val dist = abs((x0 + y0) - waveCenter)
                val pulse = (1f - (dist / (size.width * 0.42f))).coerceIn(0f, 1f)
                val alpha = 0.08f + pulse * 0.14f
                val color = accent.copy(alpha = alpha)

                // Draw orthogonal maze walls leaving natural corridors
                when (hash % 6) {
                    0 -> drawLine(color, Offset(x0, y0), Offset(x1, y0), strokeW, StrokeCap.Square)
                    1 -> drawLine(color, Offset(x0, y0), Offset(x0, y1), strokeW, StrokeCap.Square)
                    2 -> {
                        drawLine(color, Offset(x0, y0), Offset(x1, y0), strokeW, StrokeCap.Square)
                        drawLine(color, Offset(x0, y0), Offset(x0, y1), strokeW, StrokeCap.Square)
                    }
                    3 -> {
                        drawLine(color, Offset(x1, y0), Offset(x1, y1), strokeW, StrokeCap.Square)
                        drawLine(color, Offset(x0, y1), Offset(x1, y1), strokeW, StrokeCap.Square)
                    }
                    4 -> drawLine(color, Offset(x0, y1), Offset(x1, y1), strokeW, StrokeCap.Square)
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun CircuitCanvas(phase: Float, accent: Color, modifier: Modifier) {
    val traces = remember {
        listOf(
            // Left side buses
            CircuitTraceSpec(0.0f, 0.22f, true, 0.14f, 1, 0.06f, 0.09f, true, 0.10f),
            CircuitTraceSpec(0.0f, 0.34f, true, 0.20f, 0, 0f, 0.07f, false, 0.45f),
            CircuitTraceSpec(0.0f, 0.72f, true, 0.11f, -1, 0.07f, 0.08f, true, 0.70f),
            CircuitTraceSpec(0.0f, 0.85f, true, 0.18f, 0, 0f, 0.10f, true, 0.25f),
            // Right side buses
            CircuitTraceSpec(1.0f, 0.18f, false, 0.18f, 1, 0.07f, 0.11f, true, 0.15f),
            CircuitTraceSpec(1.0f, 0.30f, false, 0.12f, 1, 0.06f, 0.14f, false, 0.55f),
            CircuitTraceSpec(1.0f, 0.46f, false, 0.24f, -1, 0.05f, 0.08f, true, 0.82f),
            CircuitTraceSpec(1.0f, 0.62f, false, 0.16f, -1, 0.07f, 0.09f, false, 0.35f),
            CircuitTraceSpec(1.0f, 0.76f, false, 0.22f, 0, 0f, 0.10f, true, 0.60f),
            CircuitTraceSpec(1.0f, 0.90f, false, 0.15f, -1, 0.04f, 0.09f, true, 0.05f)
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val lineStroke = 1.6.dp.toPx()
        val viaRadius = 3.6.dp.toPx()
        val traceColor = accent.copy(alpha = 0.24f)

        traces.forEach { t ->
            val dir = if (t.dirRight) 1f else -1f
            val p0 = Offset(t.startX * w, t.startY * h)
            val p1 = Offset(p0.x + dir * t.seg1 * w, p0.y)
            val p2 = Offset(p1.x + dir * t.diagLen * w, p1.y + t.diagUp * t.diagLen * h * 1.15f)
            val p3 = Offset(p2.x + dir * t.seg2 * w, p2.y)

            val path = Path().apply {
                moveTo(p0.x, p0.y)
                lineTo(p1.x, p1.y)
                if (t.diagLen > 0f) lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
            }
            drawPath(
                path = path,
                color = traceColor,
                style = Stroke(width = lineStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // End node (hollow or solid via)
            if (t.hollowEnd) {
                drawCircle(color = accent.copy(alpha = 0.34f), radius = viaRadius, center = p3, style = Stroke(width = lineStroke))
            } else {
                drawCircle(color = accent.copy(alpha = 0.30f), radius = viaRadius * 0.85f, center = p3)
            }

            // Secondary subtle junction dot
            if (t.diagLen > 0f) {
                drawCircle(color = accent.copy(alpha = 0.22f), radius = 2.dp.toPx(), center = p1)
            }

            // Traveling luminous signal pulse along trace
            val pProg = (phase * 1.4f + t.pulsePhase) % 1f
            val pulsePos = interpolatePolyline(listOf(p0, p1, p2, p3), pProg)
            val fade = sin(pProg * PI).toFloat().coerceIn(0f, 1f)
            drawCircle(
                color = accent.copy(alpha = 0.55f * fade),
                radius = 3.2.dp.toPx(),
                center = pulsePos
            )
            drawCircle(
                color = accent.copy(alpha = 0.20f * fade),
                radius = 7.dp.toPx(),
                center = pulsePos
            )
        }
    }
}

private fun interpolatePolyline(points: List<Offset>, t: Float): Offset {
    if (points.size < 2) return points.firstOrNull() ?: Offset.Zero
    val lengths = FloatArray(points.size - 1)
    var total = 0f
    for (i in 0 until points.size - 1) {
        val dx = points[i + 1].x - points[i].x
        val dy = points[i + 1].y - points[i].y
        val len = kotlin.math.sqrt(dx * dx + dy * dy)
        lengths[i] = len
        total += len
    }
    if (total <= 0f) return points.first()
    var target = t.coerceIn(0f, 1f) * total
    for (i in lengths.indices) {
        val len = lengths[i]
        if (target <= len || i == lengths.lastIndex) {
            val local = if (len > 0f) target / len else 0f
            return Offset(
                points[i].x + (points[i + 1].x - points[i].x) * local,
                points[i].y + (points[i + 1].y - points[i].y) * local
            )
        }
        target -= len
    }
    return points.last()
}
