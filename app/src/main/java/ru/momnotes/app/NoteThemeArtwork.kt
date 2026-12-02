package ru.momnotes.app

import androidx.compose.runtime.State
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private fun DrawScope.drawPalmTree(
    baseX: Float,
    baseY: Float,
    topX: Float,
    topY: Float,
    ctrlX: Float,
    ctrlY: Float,
    frondLen: Float,
    trunkColor: Color,
    leafDark: Color,
    leafLight: Color,
    scale: Float,
    swayDeg: Float = 0f,
    scratch: Path
) {
    scratch.reset()
    scratch.moveTo(baseX - 9f * scale, baseY)
    scratch.quadraticBezierTo(ctrlX - 4f * scale, ctrlY, topX - 2.5f * scale, topY)
    scratch.lineTo(topX + 2.5f * scale, topY)
    scratch.quadraticBezierTo(ctrlX + 5f * scale, ctrlY, baseX + 10f * scale, baseY)
    scratch.close()
    drawPath(scratch, trunkColor)

    val ringStroke = (1.5f * scale).coerceAtLeast(0.7f)
    for (i in 1..6) {
        val t = i / 7f
        val omt = 1f - t
        val px = omt * omt * baseX + 2f * omt * t * ctrlX + t * t * topX
        val py = omt * omt * baseY + 2f * omt * t * ctrlY + t * t * topY
        val hw = (9f - 6f * t) * scale
        drawLine(
            color = Color.Black.copy(alpha = 0.16f),
            start = Offset(px - hw, py),
            end = Offset(px + hw, py - 2f * scale),
            strokeWidth = ringStroke
        )
    }

    val cocoColor = Color(0xFF2A1C16).copy(alpha = 0.72f)
    drawCircle(cocoColor, (4.8f * scale).coerceAtLeast(1.2f), Offset(topX - 4f * scale, topY + 5f * scale))
    drawCircle(cocoColor, (4.4f * scale).coerceAtLeast(1.2f), Offset(topX + 4f * scale, topY + 5.5f * scale))
    drawCircle(cocoColor, (4.2f * scale).coerceAtLeast(1.1f), Offset(topX, topY + 8f * scale))

    val frondAngles = listOf(-155f, -122f, -86f, -52f, -18f, 15f, 152f)
    frondAngles.forEachIndexed { idx, baseDeg ->
        val deg = baseDeg + swayDeg * (if (idx % 2 == 0) 1f else 0.7f)
        val rad = deg * (PI / 180.0).toFloat()
        val endX = topX + cos(rad) * frondLen
        val endY = topY + sin(rad) * frondLen * 0.75f + frondLen * 0.22f
        val bendX = topX + cos(rad) * frondLen * 0.52f
        val bendY = topY + sin(rad) * frondLen * 0.35f - frondLen * 0.14f
        val color = if (idx % 2 == 0) leafLight else leafDark

        scratch.reset()
        scratch.moveTo(topX, topY)
        scratch.quadraticBezierTo(bendX, bendY - 8f * scale, endX, endY)
        scratch.quadraticBezierTo(bendX, bendY + 9f * scale, topX, topY)
        scratch.close()
        drawPath(scratch, color)

        val leafletColor = color.copy(alpha = 0.90f)
        for (step in 2..7) {
            val t = step / 8f
            val omt = 1f - t
            val rx = omt * omt * topX + 2f * omt * t * bendX + t * t * endX
            val ry = omt * omt * topY + 2f * omt * t * bendY + t * t * endY
            val drop = (12f + (1f - t) * 14f) * scale
            val spread = (if (cos(rad) >= 0f) 1f else -1f) * 5f * scale
            scratch.reset()
            scratch.moveTo(rx, ry)
            scratch.quadraticBezierTo(rx + spread, ry + drop * 0.45f, rx + spread * 0.4f, ry + drop)
            scratch.lineTo(rx - spread * 0.4f, ry + drop * 0.35f)
            scratch.close()
            drawPath(scratch, leafletColor)
        }
    }
}

private fun DrawScope.drawSakuraBlossom(
    cx: Float,
    cy: Float,
    radius: Float,
    petalColor: Color,
    innerColor: Color,
    scratch: Path
) {
    scratch.reset()
    scratch.moveTo(cx, cy)
    scratch.cubicTo(
        cx - radius * 0.58f, cy - radius * 0.35f,
        cx - radius * 0.50f, cy - radius * 1.05f,
        cx - radius * 0.08f, cy - radius * 0.96f
    )
    scratch.lineTo(cx, cy - radius * 0.80f)
    scratch.lineTo(cx + radius * 0.08f, cy - radius * 0.96f)
    scratch.cubicTo(
        cx + radius * 0.50f, cy - radius * 1.05f,
        cx + radius * 0.58f, cy - radius * 0.35f,
        cx, cy
    )
    scratch.close()
    for (i in 0 until 5) {
        val angle = i * 72f - 18f
        rotate(degrees = angle, pivot = Offset(cx, cy)) {
            drawPath(scratch, petalColor)
        }
    }
    drawCircle(innerColor, (radius * 0.22f).coerceAtLeast(1f), Offset(cx, cy))
    val stamenStroke = (radius * 0.06f).coerceAtLeast(0.6f)
    val stamenTipR = (radius * 0.08f).coerceAtLeast(0.7f)
    for (i in 0 until 5) {
        val a = (i * 72f + 18f) * (PI / 180.0).toFloat()
        val sx = cx + cos(a) * radius * 0.34f
        val sy = cy + sin(a) * radius * 0.34f
        drawLine(innerColor, Offset(cx, cy), Offset(sx, sy), stamenStroke)
        drawCircle(Color(0xFFFFD87A), stamenTipR, Offset(sx, sy))
    }
}

private fun DrawScope.drawFourPointStar(cx: Float, cy: Float, r: Float, color: Color, scratch: Path) {
    scratch.reset()
    scratch.moveTo(cx, cy - r)
    scratch.quadraticBezierTo(cx, cy, cx + r, cy)
    scratch.quadraticBezierTo(cx, cy, cx, cy + r)
    scratch.quadraticBezierTo(cx, cy, cx - r, cy)
    scratch.quadraticBezierTo(cx, cy, cx, cy - r)
    scratch.close()
    drawPath(scratch, color)
}

private fun DrawScope.drawWhiteBlossom(
    cx: Float,
    cy: Float,
    radius: Float,
    scale: Float,
    rotDeg: Float,
    alphaMul: Float = 1f,
    scratch: Path
) {
    drawCircle(
        color = Color(0xFF5D7A68).copy(alpha = 0.18f * alphaMul),
        radius = (radius * 1.10f).coerceAtLeast(2f),
        center = Offset(cx + 2.5f * scale, cy + 4.5f * scale)
    )
    scratch.reset()
    scratch.moveTo(cx, cy)
    scratch.cubicTo(
        cx - radius * 0.46f, cy - radius * 0.28f,
        cx - radius * 0.44f, cy - radius * 0.96f,
        cx, cy - radius
    )
    scratch.cubicTo(
        cx + radius * 0.44f, cy - radius * 0.96f,
        cx + radius * 0.46f, cy - radius * 0.28f,
        cx, cy
    )
    scratch.close()

    val outlineStroke = Stroke(width = (1.0f * scale).coerceAtLeast(0.45f))
    val outerPetal = Color(0xFFE9F0EB).copy(alpha = 0.95f * alphaMul)
    val innerPetal = Color(0xFFFFFFFF).copy(alpha = 0.98f * alphaMul)
    val edgeColor = Color(0xFFB1C8B9).copy(alpha = 0.72f * alphaMul)

    for (i in 0 until 6) {
        rotate(degrees = rotDeg + i * 60f, pivot = Offset(cx, cy)) {
            drawPath(scratch, outerPetal)
            drawPath(scratch, edgeColor, style = outlineStroke)
        }
    }

    val innerR = radius * 0.74f
    scratch.reset()
    scratch.moveTo(cx, cy)
    scratch.cubicTo(
        cx - innerR * 0.42f, cy - innerR * 0.28f,
        cx - innerR * 0.38f, cy - innerR * 0.96f,
        cx, cy - innerR
    )
    scratch.cubicTo(
        cx + innerR * 0.38f, cy - innerR * 0.96f,
        cx + innerR * 0.42f, cy - innerR * 0.28f,
        cx, cy
    )
    scratch.close()

    for (i in 0 until 5) {
        rotate(degrees = rotDeg + 30f + i * 72f, pivot = Offset(cx, cy)) {
            drawPath(scratch, innerPetal)
            drawPath(scratch, edgeColor, style = outlineStroke)
        }
    }

    drawCircle(Color(0xFFDCF0B4).copy(alpha = alphaMul), (radius * 0.24f).coerceAtLeast(1.2f), Offset(cx, cy))
    drawCircle(Color(0xFFFEF08A).copy(alpha = alphaMul), (radius * 0.16f).coerceAtLeast(0.9f), Offset(cx, cy))
    val stStroke = (0.9f * scale).coerceAtLeast(0.4f)
    val tipR = (1.15f * scale).coerceAtLeast(0.5f)
    for (i in 0 until 6) {
        val a = (rotDeg + i * 60f) * (PI / 180.0).toFloat()
        val sx = cx + cos(a) * radius * 0.34f
        val sy = cy + sin(a) * radius * 0.34f
        drawLine(Color(0xFFD97706).copy(alpha = 0.55f * alphaMul), Offset(cx, cy), Offset(sx, sy), stStroke, StrokeCap.Round)
        drawCircle(Color(0xFFFDE047).copy(alpha = alphaMul), tipR, Offset(sx, sy))
    }
}

private fun DrawScope.drawWhiteBud(
    cx: Float,
    cy: Float,
    len: Float,
    angleDeg: Float,
    scale: Float,
    scratch: Path
) {
    rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
        scratch.reset()
        scratch.moveTo(cx, cy)
        scratch.cubicTo(cx - len * 0.36f, cy - len * 0.28f, cx - len * 0.26f, cy - len * 0.85f, cx, cy - len)
        scratch.cubicTo(cx + len * 0.26f, cy - len * 0.85f, cx + len * 0.36f, cy - len * 0.28f, cx, cy)
        scratch.close()
        drawPath(scratch, Color(0xFFFFFFFF).copy(alpha = 0.96f))
        drawPath(scratch, Color(0xFFB4C9BC).copy(alpha = 0.70f), style = Stroke((0.9f * scale).coerceAtLeast(0.4f)))

        scratch.reset()
        scratch.moveTo(cx, cy)
        scratch.quadraticBezierTo(cx - len * 0.34f, cy - len * 0.20f, cx - len * 0.18f, cy - len * 0.42f)
        scratch.lineTo(cx, cy - len * 0.26f)
        scratch.lineTo(cx + len * 0.18f, cy - len * 0.42f)
        scratch.quadraticBezierTo(cx + len * 0.34f, cy - len * 0.20f, cx, cy)
        scratch.close()
        drawPath(scratch, Color(0xFF5D8768).copy(alpha = 0.85f))
    }
}

private fun DrawScope.drawGardenButterfly(
    cx: Float,
    cy: Float,
    wingSize: Float,
    tiltDeg: Float,
    flap: Float,
    scale: Float,
    scratch: Path
) {
    rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
        val wMul = flap.coerceIn(0.32f, 1.0f)
        val wingFill = Color(0xFFFFFFFF).copy(alpha = 0.92f)
        val wingShade = Color(0xFFFEF3C7).copy(alpha = 0.75f)
        val wingEdge = Stroke((0.9f * scale).coerceAtLeast(0.4f))
        val edgeCol = Color(0xFF8AA893).copy(alpha = 0.60f)

        for (dir in listOf(-1f, 1f)) {
            scratch.reset()
            scratch.moveTo(cx, cy)
            scratch.cubicTo(
                cx + dir * wingSize * 0.55f * wMul, cy - wingSize * 0.95f,
                cx + dir * wingSize * 1.15f * wMul, cy - wingSize * 0.45f,
                cx + dir * wingSize * 0.72f * wMul, cy + wingSize * 0.12f
            )
            scratch.close()
            drawPath(scratch, wingFill)
            drawPath(scratch, edgeCol, style = wingEdge)

            scratch.reset()
            scratch.moveTo(cx, cy + wingSize * 0.05f)
            scratch.cubicTo(
                cx + dir * wingSize * 0.65f * wMul, cy + wingSize * 0.10f,
                cx + dir * wingSize * 0.60f * wMul, cy + wingSize * 0.65f,
                cx + dir * wingSize * 0.16f * wMul, cy + wingSize * 0.55f
            )
            scratch.close()
            drawPath(scratch, wingShade)
            drawPath(scratch, edgeCol, style = wingEdge)
        }
        drawLine(
            Color(0xFF4F6657).copy(alpha = 0.80f),
            Offset(cx, cy - wingSize * 0.25f),
            Offset(cx, cy + wingSize * 0.42f),
            (1.6f * scale).coerceAtLeast(0.6f),
            StrokeCap.Round
        )
    }
}

internal fun CacheDrawScope.buildBuiltInThemeDrawResult(
    themeId: String,
    isMiniPreview: Boolean,
    animActive: Boolean,
    phaseState: State<Float>,
    defaultBg: Color,
    defaultSurface: Color,
    accentCol: Color
): DrawResult {
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)
    val s = (minOf(w, h) / 360f).coerceIn(0.22f, 1.5f)
    val twoPi = (2.0 * PI).toFloat()
    val scratch1 = Path()
    val scratch2 = Path()
    val scratch3 = Path()

    return when (themeId) {
        "tokyo_rain" -> {
            val bgBrush = Brush.verticalGradient(
                listOf(Color(0xFF060917), Color(0xFF0E142D), Color(0xFF14112B), Color(0xFF080B18))
            )
            val roadY = h * 0.80f
            val roadBrush = Brush.verticalGradient(
                listOf(Color(0xFF090D1C), Color(0xFF05070F)),
                startY = roadY,
                endY = h
            )
            data class Building(val x: Float, val width: Float, val top: Float, val col: Color, val cols: Int)
            val buildings = listOf(
                Building(0.00f, 0.17f, 0.36f, Color(0xFF0B1023), 2),
                Building(0.15f, 0.19f, 0.24f, Color(0xFF0E152E), 3),
                Building(0.32f, 0.16f, 0.42f, Color(0xFF0A0F20), 2),
                Building(0.46f, 0.20f, 0.18f, Color(0xFF101834), 3),
                Building(0.64f, 0.18f, 0.30f, Color(0xFF0C1228), 3),
                Building(0.80f, 0.22f, 0.22f, Color(0xFF0F1733), 3)
            )
            val rainStreaks = listOf(
                0.08f to 0.10f, 0.18f to 0.42f, 0.27f to 0.18f, 0.36f to 0.60f,
                0.47f to 0.25f, 0.58f to 0.50f, 0.69f to 0.14f, 0.79f to 0.46f,
                0.90f to 0.22f, 0.14f to 0.74f, 0.42f to 0.78f, 0.74f to 0.70f,
                0.85f to 0.84f, 0.53f to 0.08f
            )
            val rainStroke = (1.6f * s).coerceAtLeast(0.6f)
            val neonStroke = Stroke((2.0f * s).coerceAtLeast(0.7f))

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFEC4899).copy(alpha = 0.20f + 0.05f * wave), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.35f),
                        radius = maxOf(w * 0.52f, 1f)
                    ),
                    radius = maxOf(w * 0.52f, 1f),
                    center = Offset(w * 0.22f, h * 0.35f)
                )
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF06B6D4).copy(alpha = 0.22f + 0.06f * fastWave), Color.Transparent),
                        center = Offset(w * 0.78f, h * 0.30f),
                        radius = maxOf(w * 0.55f, 1f)
                    ),
                    radius = maxOf(w * 0.55f, 1f),
                    center = Offset(w * 0.78f, h * 0.30f)
                )

                buildings.forEachIndexed { bIdx, b ->
                    val bx = w * b.x
                    val bw = w * b.width
                    val bt = h * b.top
                    val bh = roadY - bt
                    drawRect(b.col, topLeft = Offset(bx, bt), size = Size(bw, bh))
                    val winW = (bw / (b.cols * 2.2f)).coerceAtLeast(2.5f)
                    val winH = (4.5f * s).coerceAtLeast(2f)
                    val stepY = (11f * s).coerceAtLeast(4.5f)
                    var wy = bt + 10f * s
                    var row = 0
                    while (wy < roadY - 12f * s) {
                        for (c in 0 until b.cols) {
                            val hash = (bIdx * 31 + row * 17 + c * 13) % 7
                            if (hash != 0 && hash != 3) {
                                val wx = bx + bw * 0.16f + c * (winW * 1.85f)
                                val winCol = when (hash) {
                                    1 -> Color(0xFFFDE68A).copy(alpha = 0.55f)
                                    2 -> Color(0xFF38BDF8).copy(alpha = 0.45f)
                                    4 -> Color(0xFFF472B6).copy(alpha = 0.42f)
                                    else -> Color(0xFFFED7AA).copy(alpha = 0.32f)
                                }
                                drawRect(winCol, topLeft = Offset(wx, wy), size = Size(winW, winH))
                            }
                        }
                        wy += stepY
                        row++
                    }
                }

                val sign1Pulse = if (animActive) 0.72f + 0.28f * fastWave else 0.9f
                val sign2Pulse = if (animActive) 0.75f + 0.25f * wave else 0.9f
                drawRoundRect(
                    color = Color(0xFFEC4899).copy(alpha = 0.26f * sign1Pulse),
                    topLeft = Offset(w * 0.17f, h * 0.32f),
                    size = Size(14f * s, 56f * s),
                    cornerRadius = CornerRadius(4f * s)
                )
                drawRoundRect(
                    color = Color(0xFFF472B6).copy(alpha = 0.85f * sign1Pulse),
                    topLeft = Offset(w * 0.17f, h * 0.32f),
                    size = Size(14f * s, 56f * s),
                    cornerRadius = CornerRadius(4f * s),
                    style = neonStroke
                )
                drawRoundRect(
                    color = Color(0xFF06B6D4).copy(alpha = 0.26f * sign2Pulse),
                    topLeft = Offset(w * 0.76f, h * 0.25f),
                    size = Size(16f * s, 66f * s),
                    cornerRadius = CornerRadius(4f * s)
                )
                drawRoundRect(
                    color = Color(0xFF38BDF8).copy(alpha = 0.88f * sign2Pulse),
                    topLeft = Offset(w * 0.76f, h * 0.25f),
                    size = Size(16f * s, 66f * s),
                    cornerRadius = CornerRadius(4f * s),
                    style = neonStroke
                )

                drawCircle(Color(0xFFFB7185).copy(alpha = 0.40f), (11f * s).coerceAtLeast(3f), Offset(w * 0.42f, h * 0.66f))
                drawCircle(Color(0xFFFBBF24).copy(alpha = 0.38f), (9f * s).coerceAtLeast(2.5f), Offset(w * 0.56f, h * 0.70f))
                drawCircle(Color(0xFF38BDF8).copy(alpha = 0.36f), (10f * s).coerceAtLeast(3f), Offset(w * 0.68f, h * 0.65f))

                drawRect(roadBrush, topLeft = Offset(0f, roadY), size = Size(w, h - roadY))
                for (r in 0..5) {
                    val ry = roadY + (r + 1) * (h - roadY) * 0.15f
                    val sway = if (animActive) sin((phase * 3f + r * 0.4f) * twoPi) * 10f * s else 0f
                    drawLine(
                        Color(0xFFF472B6).copy(alpha = 0.38f - r * 0.04f),
                        Offset(w * 0.14f + sway, ry),
                        Offset(w * 0.24f + sway, ry),
                        (2.5f * s).coerceAtLeast(0.9f),
                        StrokeCap.Round
                    )
                    drawLine(
                        Color(0xFF38BDF8).copy(alpha = 0.42f - r * 0.04f),
                        Offset(w * 0.70f - sway, ry),
                        Offset(w * 0.84f - sway, ry),
                        (2.5f * s).coerceAtLeast(0.9f),
                        StrokeCap.Round
                    )
                }

                rainStreaks.forEachIndexed { idx, (rx, ry) ->
                    val t = if (animActive) (ry + phase * 3.5f + idx * 0.11f) % 1f else ry
                    val dx = w * rx - t * 22f * s
                    val dy = h * t
                    val len = (26f + (idx % 3) * 12f) * s
                    val rAlpha = if (animActive) (0.48f * sin(t * PI.toFloat())).coerceAtLeast(0.06f) else 0.30f
                    val rCol = if (idx % 3 == 0) Color(0xFFF9A8D4) else Color(0xFF7DD3FC)
                    drawLine(
                        rCol.copy(alpha = rAlpha),
                        Offset(dx, dy),
                        Offset(dx - 5f * s, dy + len),
                        rainStroke,
                        StrokeCap.Round
                    )
                }
            }
        }

        "secret_library" -> {
            val bgBrush = Brush.verticalGradient(
                listOf(Color(0xFF160D09), Color(0xFF21130C), Color(0xFF120A06))
            )
            val bookColors = listOf(
                Color(0xFF7F1D1D), Color(0xFF14532D), Color(0xFF1E3A5F),
                Color(0xFF78350F), Color(0xFF4C1D95), Color(0xFF831843)
            )
            val dustMotes = listOf(
                0.34f to 0.28f, 0.48f to 0.38f, 0.62f to 0.24f,
                0.56f to 0.52f, 0.42f to 0.64f, 0.68f to 0.46f,
                0.28f to 0.56f, 0.72f to 0.62f
            )
            val archStroke = Stroke((3.0f * s).coerceAtLeast(1.0f))

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2.5f) else 0f

                drawRect(bgBrush)

                val shelfX1 = w * 0.04f
                val shelfW1 = w * 0.24f
                val shelfX2 = w * 0.72f
                val shelfW2 = w * 0.24f
                listOf(0.26f, 0.44f, 0.62f, 0.80f).forEachIndexed { sIdx, syFrac ->
                    val sy = h * syFrac
                    listOf(shelfX1 to shelfW1, shelfX2 to shelfW2).forEachIndexed { sideIdx, (sx, sw) ->
                        var bx = sx + 4f * s
                        var bIdx = 0
                        while (bx < sx + sw - 10f * s) {
                            val bw = (7f + ((bIdx + sIdx) % 3) * 3.5f) * s
                            val bh = (32f + ((bIdx * 2 + sideIdx) % 4) * 6f) * s
                            val bCol = bookColors[(bIdx + sIdx * 2 + sideIdx) % bookColors.size].copy(alpha = 0.52f)
                            drawRoundRect(
                                bCol,
                                topLeft = Offset(bx, sy - bh),
                                size = Size(bw, bh),
                                cornerRadius = CornerRadius(1.5f * s)
                            )
                            drawLine(
                                Color(0xFFFBBF24).copy(alpha = 0.28f),
                                Offset(bx + 1.5f * s, sy - bh + 5f * s),
                                Offset(bx + bw - 1.5f * s, sy - bh + 5f * s),
                                (1.1f * s).coerceAtLeast(0.5f)
                            )
                            bx += bw + 2f * s
                            bIdx++
                        }
                        drawRect(
                            Color(0xFF3E2416).copy(alpha = 0.85f),
                            topLeft = Offset(sx, sy),
                            size = Size(sw, 5f * s)
                        )
                    }
                }

                val winCx = w * 0.50f
                val winTop = h * 0.08f
                val winR = w * 0.16f
                drawArc(
                    color = Color(0xFF1C2B4D).copy(alpha = 0.65f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(winCx - winR, winTop),
                    size = Size(winR * 2f, winR * 2f)
                )
                drawRect(
                    Color(0xFF17233E).copy(alpha = 0.55f),
                    topLeft = Offset(winCx - winR, winTop + winR),
                    size = Size(winR * 2f, h * 0.18f)
                )
                drawArc(
                    color = Color(0xFF4A2F1F).copy(alpha = 0.85f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(winCx - winR, winTop),
                    size = Size(winR * 2f, winR * 2f),
                    style = archStroke
                )

                val swayAng = wave * 4.5f
                rotate(swayAng, Offset(winCx, 0f)) {
                    val lampY = h * 0.22f
                    val haloR = maxOf(w * (0.46f + 0.06f * fastWave), 1f)
                    drawCircle(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFFFFC15E).copy(alpha = 0.34f + 0.08f * fastWave),
                                Color(0xFFD97706).copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(winCx, lampY),
                            radius = haloR
                        ),
                        radius = haloR,
                        center = Offset(winCx, lampY)
                    )
                    drawLine(Color(0xFF926239), Offset(winCx, 0f), Offset(winCx, lampY - 12f * s), (2f * s).coerceAtLeast(0.8f))
                    drawRoundRect(
                        Color(0xFFFDE68A).copy(alpha = 0.88f),
                        topLeft = Offset(winCx - 8f * s, lampY - 10f * s),
                        size = Size(16f * s, 20f * s),
                        cornerRadius = CornerRadius(4f * s)
                    )
                    drawRoundRect(
                        Color(0xFF78492A),
                        topLeft = Offset(winCx - 10f * s, lampY - 12f * s),
                        size = Size(20f * s, 24f * s),
                        cornerRadius = CornerRadius(4f * s),
                        style = Stroke((2f * s).coerceAtLeast(0.8f))
                    )
                }

                val deskY = h * 0.86f
                drawRect(Color(0xFF28170E).copy(alpha = 0.90f), topLeft = Offset(0f, deskY), size = Size(w, h - deskY))
                val cx = w * 0.80f
                val cy = deskY - 22f * s
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFB74D).copy(alpha = 0.34f + 0.10f * fastWave), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = maxOf(46f * s, 1f)
                    ),
                    radius = maxOf(46f * s, 1f),
                    center = Offset(cx, cy)
                )
                drawRoundRect(Color(0xFFF3E5AB).copy(alpha = 0.85f), topLeft = Offset(cx - 5f * s, cy + 4f * s), size = Size(10f * s, 18f * s), cornerRadius = CornerRadius(2f * s))
                drawOval(Color(0xFFFFD54F).copy(alpha = 0.92f), topLeft = Offset(cx - 3.5f * s + fastWave * 1.2f * s, cy - 8f * s), size = Size(7f * s, 12f * s))

                dustMotes.forEachIndexed { idx, (mx, my) ->
                    val prog = if (animActive) (my - phase * 0.6f + idx * 0.19f + 2f) % 1f else my
                    val dx = if (animActive) sin((phase * 2f + idx * 0.4f) * twoPi) * 16f * s else 0f
                    val mAlpha = 0.72f * (if (animActive) sin(prog * PI.toFloat()).coerceAtLeast(0.1f) else 0.7f)
                    drawCircle(Color(0xFFFDE68A).copy(alpha = mAlpha), (2.4f * s).coerceAtLeast(0.9f), Offset(w * mx + dx, h * prog))
                }
            }
        }

        "coral_reef" -> {
            val bgBrush = Brush.verticalGradient(
                listOf(Color(0xFF0A4D68), Color(0xFF06324A), Color(0xFF031B29))
            )
            val bubbles = listOf(
                0.16f to 0.78f to 7f, 0.24f to 0.44f to 4.5f, 0.48f to 0.82f to 8f,
                0.62f to 0.36f to 5f, 0.78f to 0.64f to 6.5f, 0.86f to 0.28f to 4f
            )
            val plankton = listOf(0.20f to 0.32f, 0.44f to 0.22f, 0.66f to 0.48f, 0.82f to 0.42f, 0.32f to 0.60f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val wave2 = if (animActive) cos(phase * twoPi) else 1f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)

                for (rayIdx in 0..3) {
                    val rx = w * (0.14f + rayIdx * 0.23f) + wave * 18f * s
                    scratch1.reset()
                    scratch1.moveTo(rx - 14f * s, 0f)
                    scratch1.lineTo(rx + 22f * s, 0f)
                    scratch1.lineTo(rx + 78f * s, h * 0.78f)
                    scratch1.lineTo(rx + 10f * s, h * 0.78f)
                    scratch1.close()
                    drawPath(
                        scratch1,
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF67E8F9).copy(alpha = 0.18f + 0.05f * (if (rayIdx % 2 == 0) fastWave else -fastWave)),
                                Color.Transparent
                            )
                        )
                    )
                }

                scratch1.reset()
                scratch1.moveTo(0f, h * 0.86f)
                scratch1.quadraticBezierTo(w * 0.30f, h * 0.80f, w * 0.62f, h * 0.86f)
                scratch1.quadraticBezierTo(w * 0.84f, h * 0.90f, w, h * 0.83f)
                scratch1.lineTo(w, h)
                scratch1.lineTo(0f, h)
                scratch1.close()
                drawPath(scratch1, Color(0xFF031722).copy(alpha = 0.92f))

                fun drawKelp(kx: Float, kh: Float, col: Color, offsetPhase: Float) {
                    val sway = (if (animActive) sin((phase + offsetPhase) * twoPi) else 0.3f) * 14f * s
                    scratch2.reset()
                    scratch2.moveTo(kx, h)
                    scratch2.cubicTo(
                        kx - 14f * s + sway * 0.4f, h - kh * 0.35f,
                        kx + 16f * s + sway * 0.8f, h - kh * 0.70f,
                        kx + sway, h - kh
                    )
                    drawPath(scratch2, col, style = Stroke((6.5f * s).coerceAtLeast(2f), cap = StrokeCap.Round))
                }
                drawKelp(w * 0.10f, h * 0.36f, Color(0xFF0D7C66).copy(alpha = 0.75f), 0f)
                drawKelp(w * 0.15f, h * 0.28f, Color(0xFF14B8A6).copy(alpha = 0.65f), 0.25f)
                drawKelp(w * 0.86f, h * 0.34f, Color(0xFF0D7C66).copy(alpha = 0.75f), 0.5f)
                drawKelp(w * 0.91f, h * 0.26f, Color(0xFF2DD4BF).copy(alpha = 0.60f), 0.7f)

                val coralCols = listOf(Color(0xFFFF7A59), Color(0xFFF472B6), Color(0xFFFB923C))
                listOf(w * 0.26f to 0, w * 0.74f to 1, w * 0.42f to 2).forEach { (cx, cIdx) ->
                    val baseY = h * 0.89f
                    val cCol = coralCols[cIdx].copy(alpha = 0.72f)
                    for (b in -1..1) {
                        drawLine(
                            cCol,
                            Offset(cx, baseY),
                            Offset(cx + b * 14f * s, baseY - (28f - abs(b) * 6f) * s),
                            (5.5f * s).coerceAtLeast(1.8f),
                            StrokeCap.Round
                        )
                    }
                }

                fun drawFish(fx: Float, fy: Float, fSize: Float, col: Color, rightDir: Boolean) {
                    val dir = if (rightDir) 1f else -1f
                    scratch3.reset()
                    scratch3.moveTo(fx + dir * fSize, fy)
                    scratch3.quadraticBezierTo(fx, fy - fSize * 0.65f, fx - dir * fSize * 0.8f, fy)
                    scratch3.lineTo(fx - dir * fSize * 1.35f, fy - fSize * 0.45f)
                    scratch3.lineTo(fx - dir * fSize * 1.15f, fy)
                    scratch3.lineTo(fx - dir * fSize * 1.35f, fy + fSize * 0.45f)
                    scratch3.lineTo(fx - dir * fSize * 0.8f, fy)
                    scratch3.quadraticBezierTo(fx, fy + fSize * 0.65f, fx + dir * fSize, fy)
                    scratch3.close()
                    drawPath(scratch3, col)
                    drawCircle(Color.White.copy(alpha = 0.9f), (fSize * 0.14f).coerceAtLeast(0.8f), Offset(fx + dir * fSize * 0.55f, fy - fSize * 0.1f))
                }

                val f1t = if (animActive) phase else 0.35f
                drawFish(w * (-0.10f + f1t * 1.25f), h * 0.38f + wave * 12f * s, 14f * s, Color(0xFFFF8661), true)
                drawFish(w * (-0.16f + f1t * 1.25f), h * 0.44f + wave * 10f * s, 10f * s, Color(0xFFFBBF24), true)
                val f2t = if (animActive) (phase + 0.5f) % 1f else 0.65f
                drawFish(w * (1.12f - f2t * 1.25f), h * 0.56f + wave2 * 10f * s, 12f * s, Color(0xFF38BDF8), false)

                bubbles.forEachIndexed { idx, (posPair, radDp) ->
                    val prog = if (animActive) (posPair.second - phase + idx * 0.19f + 2f) % 1f else posPair.second
                    val bx = w * posPair.first + (if (animActive) sin((phase * 2f + idx) * twoPi) * 10f * s else 0f)
                    val by = h * prog
                    val br = (radDp * s).coerceAtLeast(2f)
                    val bAlpha = if (animActive) sin(prog * PI.toFloat()).coerceAtLeast(0.10f) else 0.78f
                    drawCircle(Color(0xFFA5F3FC).copy(alpha = 0.25f * bAlpha), br, Offset(bx, by))
                    drawCircle(Color.White.copy(alpha = 0.58f * bAlpha), br, Offset(bx, by), style = Stroke((1.1f * s).coerceAtLeast(0.5f)))
                }

                plankton.forEachIndexed { idx, (px, py) ->
                    val tw = if (animActive) 0.25f + 0.75f * ((sin((phase * 3f + idx * 0.5f) * twoPi) + 1f) * 0.5f) else 0.7f
                    drawCircle(Color(0xFF67E8F9).copy(alpha = tw), (2.2f * s).coerceAtLeast(0.8f), Offset(w * px, h * py))
                }
            }
        }

        "sunset_dunes" -> {
            val bgBrush = Brush.verticalGradient(
                listOf(Color(0xFF281326), Color(0xFF692736), Color(0xFFB8523B), Color(0xFFE08B55))
            )
            val sunCenter = Offset(w * 0.74f, h * 0.42f)
            val sunR = (36f * s).coerceAtLeast(8f)
            val dune1 = Path().apply {
                moveTo(0f, h * 0.68f)
                cubicTo(w * 0.28f, h * 0.56f, w * 0.56f, h * 0.74f, w, h * 0.62f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            val dune2 = Path().apply {
                moveTo(0f, h * 0.82f)
                cubicTo(w * 0.34f, h * 0.70f, w * 0.72f, h * 0.88f, w, h * 0.76f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            val dune3 = Path().apply {
                moveTo(0f, h * 0.90f)
                quadraticBezierTo(w * 0.45f, h * 0.82f, w, h * 0.91f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            val stars = listOf(0.14f to 0.14f, 0.36f to 0.10f, 0.56f to 0.18f, 0.24f to 0.26f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                val haloR = maxOf(w * (0.42f + 0.05f * wave), 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFD699).copy(alpha = 0.55f + 0.10f * fastWave), Color.Transparent),
                        center = sunCenter,
                        radius = haloR
                    ),
                    radius = haloR,
                    center = sunCenter
                )
                drawCircle(Color(0xFFFFE4B5).copy(alpha = 0.94f), sunR, sunCenter)
                stars.forEachIndexed { idx, (sx, sy) ->
                    val tw = if (animActive) 0.25f + 0.65f * ((sin((phase * 2f + idx * 0.5f) * twoPi) + 1f) * 0.5f) else 0.55f
                    drawCircle(Color(0xFFFFF1E0).copy(alpha = tw), (1.8f * s).coerceAtLeast(0.7f), Offset(w * sx, h * sy))
                }
                drawPath(dune1, Color(0xFF7B3135).copy(alpha = 0.78f))
                drawPath(dune2, Color(0xFF4F1D26).copy(alpha = 0.88f))
                drawPath(dune3, Color(0xFF2B1018).copy(alpha = 0.94f))
            }
        }

        "blueprint_grid" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFF0D2847), Color(0xFF0F3258), Color(0xFF0A203A)))
            val step = (24f * s).coerceAtLeast(8f)
            val majorStep = step * 4f
            val minorPts = ArrayList<Offset>().apply {
                var x = step
                while (x < w) { add(Offset(x, 0f)); add(Offset(x, h)); x += step }
                var y = step
                while (y < h) { add(Offset(0f, y)); add(Offset(w, y)); y += step }
            }
            val majorPts = ArrayList<Offset>().apply {
                var x = majorStep
                while (x < w) { add(Offset(x, 0f)); add(Offset(x, h)); x += majorStep }
                var y = majorStep
                while (y < h) { add(Offset(0f, y)); add(Offset(w, y)); y += majorStep }
            }
            val pad = (14f * s).coerceAtLeast(5f)
            val lineStroke = Stroke((1.2f * s).coerceAtLeast(0.5f))
            val centerCircle = Offset(w * 0.78f, h * 0.24f)
            val r1 = (38f * s).coerceAtLeast(10f)
            val r2 = (22f * s).coerceAtLeast(6f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f

                drawRect(bgBrush)
                if (minorPts.isNotEmpty()) {
                    drawPoints(minorPts, PointMode.Lines, Color(0xFF60B6FF).copy(alpha = 0.12f), strokeWidth = 0.8f)
                }
                if (majorPts.isNotEmpty()) {
                    drawPoints(majorPts, PointMode.Lines, Color(0xFF93C5FD).copy(alpha = 0.22f), strokeWidth = 1.2f)
                }
                drawRect(
                    Color(0xFF60B6FF).copy(alpha = 0.35f),
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2f, h - pad * 2f),
                    style = lineStroke
                )
                rotate(if (animActive) phase * 180f else 24f, centerCircle) {
                    drawCircle(Color(0xFF93C5FD).copy(alpha = 0.34f), r1, centerCircle, style = lineStroke)
                    drawCircle(Color(0xFF93C5FD).copy(alpha = 0.24f), r2, centerCircle, style = lineStroke)
                    drawLine(Color(0xFF93C5FD).copy(alpha = 0.30f), Offset(centerCircle.x - r1 * 1.2f, centerCircle.y), Offset(centerCircle.x + r1 * 1.2f, centerCircle.y), (1f * s).coerceAtLeast(0.5f))
                    drawLine(Color(0xFF93C5FD).copy(alpha = 0.30f), Offset(centerCircle.x, centerCircle.y - r1 * 1.2f), Offset(centerCircle.x, centerCircle.y + r1 * 1.2f), (1f * s).coerceAtLeast(0.5f))
                }
                drawCircle(
                    Color(0xFF38BDF8).copy(alpha = 0.20f + 0.08f * wave),
                    (6f * s).coerceAtLeast(2f),
                    centerCircle
                )
            }
        }

        "lavender_dusk" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFF1A1330), Color(0xFF2B1D47), Color(0xFF1F1634)))
            val moonPos = Offset(w * 0.20f, h * 0.18f)
            val moonR = (17f * s).coerceAtLeast(4.5f)
            val hill = Path().apply {
                moveTo(0f, h * 0.85f)
                quadraticBezierTo(w * 0.36f, h * 0.77f, w * 0.70f, h * 0.85f)
                quadraticBezierTo(w * 0.88f, h * 0.89f, w, h * 0.82f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            val stalks = listOf(0.76f to 0.70f, 0.82f to 0.65f, 0.88f to 0.72f, 0.93f to 0.68f)
            val stars = listOf(0.42f to 0.12f, 0.64f to 0.16f, 0.84f to 0.11f, 0.52f to 0.28f, 0.74f to 0.32f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                val glowR = maxOf(w * (0.40f + 0.05f * wave), 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFC4B5FD).copy(alpha = 0.24f + 0.06f * fastWave), Color.Transparent),
                        center = moonPos,
                        radius = glowR
                    ),
                    radius = glowR,
                    center = moonPos
                )
                drawCircle(Color(0xFFF3E8FF).copy(alpha = 0.92f), moonR, moonPos)
                drawCircle(Color(0xFF1E1636), moonR * 0.84f, Offset(moonPos.x + moonR * 0.42f, moonPos.y - moonR * 0.22f))

                stars.forEachIndexed { idx, (sx, sy) ->
                    val tw = if (animActive) 0.22f + 0.78f * ((sin((phase * 3f + idx * 0.4f) * twoPi) + 1f) * 0.5f) else 0.72f
                    drawCircle(Color(0xFFEDE9FE).copy(alpha = tw), (2.0f * s).coerceAtLeast(0.7f), Offset(w * sx, h * sy))
                }

                drawPath(hill, Color(0xFF130D24).copy(alpha = 0.90f))
                stalks.forEachIndexed { idx, (lx, topY) ->
                    val bx = w * lx
                    val sway = (if (animActive) wave * 10f * s else 0f) * (if (idx % 2 == 0) 1f else 0.8f)
                    drawLine(Color(0xFF6B8E70).copy(alpha = 0.6f), Offset(bx, h), Offset(bx + sway, h * topY), (1.8f * s).coerceAtLeast(0.7f), StrokeCap.Round)
                    for (j in 0..5) {
                        val fy = h * topY + j * 7f * s
                        val fx = bx + sway * (1f - j / 6f)
                        drawCircle(Color(0xFFD8B4FE).copy(alpha = 0.65f), (3.2f * s).coerceAtLeast(1f), Offset(fx - 2.2f * s, fy))
                        drawCircle(Color(0xFFC084FC).copy(alpha = 0.65f), (3.2f * s).coerceAtLeast(1f), Offset(fx + 2.2f * s, fy + 2f * s))
                    }
                }
            }
        }

        "golden_compass" -> {
            val bgBrush = Brush.verticalGradient(
                listOf(Color(0xFF060A17), Color(0xFF0D1730), Color(0xFF080E1F))
            )
            val compCenter = Offset(w * 0.78f, h * 0.22f)
            val outerR = (minOf(w, h) * 0.20f).coerceAtLeast(18f)
            val midR = outerR * 0.74f
            val innerR = outerR * 0.45f
            val goldRingStroke = Stroke((1.8f * s).coerceAtLeast(0.7f))
            val thinGoldStroke = Stroke((1.0f * s).coerceAtLeast(0.5f))
            val constPts = listOf(
                Offset(w * 0.12f, h * 0.18f),
                Offset(w * 0.22f, h * 0.12f),
                Offset(w * 0.34f, h * 0.20f),
                Offset(w * 0.28f, h * 0.32f),
                Offset(w * 0.16f, h * 0.38f)
            )
            val stars = listOf(
                0.08f to 0.52f, 0.24f to 0.64f, 0.44f to 0.14f, 0.56f to 0.36f,
                0.38f to 0.78f, 0.64f to 0.66f, 0.86f to 0.54f, 0.14f to 0.86f,
                0.52f to 0.88f, 0.90f to 0.80f
            )
            val hillHorizon = Path().apply {
                moveTo(0f, h * 0.87f)
                quadraticBezierTo(w * 0.30f, h * 0.80f, w * 0.60f, h * 0.86f)
                quadraticBezierTo(w * 0.82f, h * 0.90f, w, h * 0.83f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            val domeX = w * 0.18f
            val domeY = h * 0.84f
            val domeR = (26f * s).coerceAtLeast(6f)
            val starR = (2.1f * s).coerceAtLeast(0.7f)
            val meteorStroke = (2.2f * s).coerceAtLeast(0.8f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                val nebR = maxOf(w * 0.58f, 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF4F46E5).copy(alpha = 0.20f + 0.05f * wave), Color(0xFF0EA5E9).copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(w * 0.28f, h * 0.28f),
                        radius = nebR
                    ),
                    radius = nebR,
                    center = Offset(w * 0.28f, h * 0.28f)
                )
                val goldHaloR = maxOf(outerR * 2.1f, 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFEBB44C).copy(alpha = 0.18f + 0.06f * fastWave), Color.Transparent),
                        center = compCenter,
                        radius = goldHaloR
                    ),
                    radius = goldHaloR,
                    center = compCenter
                )

                for (i in 0 until constPts.lastIndex) {
                    drawLine(Color(0xFF93C5FD).copy(alpha = 0.24f), constPts[i], constPts[i + 1], (1.0f * s).coerceAtLeast(0.5f))
                }
                constPts.forEach { drawCircle(Color(0xFFE2E8F0).copy(alpha = 0.80f), (2.2f * s).coerceAtLeast(0.8f), it) }

                stars.forEachIndexed { idx, (sx, sy) ->
                    val tw = if (animActive) 0.22f + 0.78f * ((sin((phase * 3f + idx * 0.42f) * twoPi) + 1f) * 0.5f) else 0.7f
                    drawCircle(Color(0xFFF8FAFC).copy(alpha = tw), starR, Offset(w * sx, h * sy))
                }

                val goldMain = Color(0xFFEBB44C).copy(alpha = 0.68f)
                val goldSoft = Color(0xFFFDE68A).copy(alpha = 0.42f)
                val rotOuter = if (animActive) phase * 360f else 18f
                rotate(rotOuter, compCenter) {
                    drawCircle(goldMain, outerR, compCenter, style = goldRingStroke)
                    for (t in 0 until 24) {
                        val ang = (t * 15f) * (PI / 180.0).toFloat()
                        val r0 = outerR * (if (t % 3 == 0) 0.85f else 0.91f)
                        drawLine(
                            goldMain,
                            Offset(compCenter.x + cos(ang) * r0, compCenter.y + sin(ang) * r0),
                            Offset(compCenter.x + cos(ang) * outerR, compCenter.y + sin(ang) * outerR),
                            (if (t % 3 == 0) 1.5f else 0.9f) * s
                        )
                    }
                }
                rotate(-rotOuter * 1.5f, compCenter) {
                    drawCircle(goldSoft, midR, compCenter, style = thinGoldStroke)
                    drawCircle(goldSoft, innerR, compCenter, style = thinGoldStroke)
                    for (q in 0 until 4) {
                        val ang = (q * 90f) * (PI / 180.0).toFloat()
                        drawLine(
                            goldSoft,
                            Offset(compCenter.x + cos(ang) * innerR, compCenter.y + sin(ang) * innerR),
                            Offset(compCenter.x + cos(ang) * midR, compCenter.y + sin(ang) * midR),
                            (1.1f * s).coerceAtLeast(0.5f)
                        )
                    }
                }
                rotate(wave * 18f - 12f, compCenter) {
                    scratch1.reset()
                    scratch1.moveTo(compCenter.x, compCenter.y - midR * 0.92f)
                    scratch1.lineTo(compCenter.x + midR * 0.14f, compCenter.y)
                    scratch1.lineTo(compCenter.x, compCenter.y + midR * 0.92f)
                    scratch1.lineTo(compCenter.x - midR * 0.14f, compCenter.y)
                    scratch1.close()
                    drawPath(scratch1, Color(0xFFFDE68A).copy(alpha = 0.82f))
                }
                drawCircle(Color(0xFF38BDF8).copy(alpha = 0.9f), (4.2f * s).coerceAtLeast(1.3f), compCenter)

                val mT = if (animActive) ((phase * 2f) % 1f) else 0.35f
                val mx = w * (0.64f - mT * 0.50f)
                val my = h * (0.44f + mT * 0.22f)
                val mAlpha = if (animActive) sin(mT * PI.toFloat()).coerceAtLeast(0.05f) else 0.75f
                drawLine(
                    Brush.linearGradient(
                        listOf(Color(0xFFFDE68A).copy(alpha = mAlpha), Color.Transparent),
                        start = Offset(mx, my),
                        end = Offset(mx + w * 0.16f, my - h * 0.07f)
                    ),
                    Offset(mx, my),
                    Offset(mx + w * 0.16f, my - h * 0.07f),
                    meteorStroke,
                    StrokeCap.Round
                )
                drawFourPointStar(mx, my, (5.5f * s).coerceAtLeast(1.6f), Color(0xFFFEF3C7).copy(alpha = mAlpha), scratch1)

                drawPath(hillHorizon, Color(0xFF040711).copy(alpha = 0.92f))
                drawArc(
                    color = Color(0xFF070C1A),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(domeX - domeR, domeY - domeR),
                    size = Size(domeR * 2f, domeR * 2f)
                )
                drawLine(
                    Color(0xFFEBB44C).copy(alpha = 0.55f),
                    Offset(domeX + domeR * 0.2f, domeY - domeR * 0.55f),
                    Offset(domeX + domeR * 1.1f, domeY - domeR * 1.35f),
                    (3.0f * s).coerceAtLeast(1.0f),
                    StrokeCap.Round
                )
            }
        }
        "cozy_fireplace" -> {
            val bgBrush = Brush.verticalGradient(
                listOf(Color(0xFF190F0C), Color(0xFF130B08), Color(0xFF0B0604))
            )
            val winLeft = w * 0.07f
            val winTop = h * 0.09f
            val winW = w * 0.38f
            val winH = h * 0.34f
            val frameStroke = Stroke((2.6f * s).coerceAtLeast(1.0f))
            val rainDrops = listOf(
                0.12f to 0.14f, 0.20f to 0.28f, 0.28f to 0.18f,
                0.36f to 0.34f, 0.16f to 0.36f, 0.32f to 0.25f
            )
            val hearthX = w * 0.74f
            val hearthY = h * 0.89f
            val embers = listOf(
                0.66f to 0.84f, 0.72f to 0.78f, 0.79f to 0.82f,
                0.84f to 0.75f, 0.69f to 0.68f, 0.76f to 0.64f,
                0.62f to 0.58f, 0.82f to 0.56f
            )

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 3f) else 0f

                drawRect(bgBrush)

                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF132238), Color(0xFF1D324E))),
                    topLeft = Offset(winLeft, winTop),
                    size = Size(winW, winH),
                    cornerRadius = CornerRadius(12f * s)
                )
                drawCircle(Color(0xFFFCD34D).copy(alpha = 0.22f), (16f * s).coerceAtLeast(4f), Offset(winLeft + winW * 0.28f, winTop + winH * 0.72f))
                drawCircle(Color(0xFF93C5FD).copy(alpha = 0.20f), (14f * s).coerceAtLeast(3.5f), Offset(winLeft + winW * 0.72f, winTop + winH * 0.66f))
                rainDrops.forEachIndexed { idx, (rx, ry) ->
                    val t = if (animActive) (ry + phase * 3f + idx * 0.17f) % 1f else (idx * 0.16f)
                    val dx = winLeft + ((rx - 0.07f) / 0.38f).coerceIn(0.08f, 0.92f) * winW
                    val dy = winTop + t * (winH - 18f * s)
                    drawLine(
                        Color(0xFFBAE6FD).copy(alpha = 0.42f * sin(t * PI.toFloat()).coerceAtLeast(0.15f)),
                        Offset(dx, dy),
                        Offset(dx - 4f * s, dy + 14f * s),
                        (1.5f * s).coerceAtLeast(0.6f),
                        StrokeCap.Round
                    )
                }
                drawRoundRect(
                    color = Color(0xFF3E2419).copy(alpha = 0.9f),
                    topLeft = Offset(winLeft, winTop),
                    size = Size(winW, winH),
                    cornerRadius = CornerRadius(12f * s),
                    style = frameStroke
                )
                drawLine(Color(0xFF3E2419).copy(alpha = 0.85f), Offset(winLeft + winW * 0.5f, winTop), Offset(winLeft + winW * 0.5f, winTop + winH), (2f * s).coerceAtLeast(0.8f))
                drawLine(Color(0xFF3E2419).copy(alpha = 0.85f), Offset(winLeft, winTop + winH * 0.52f), Offset(winLeft + winW, winTop + winH * 0.52f), (2f * s).coerceAtLeast(0.8f))

                val hearthR = maxOf(w * (0.56f + 0.07f * fastWave), 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFFFF7B29).copy(alpha = 0.36f + 0.08f * fastWave),
                            Color(0xFFD9531E).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(hearthX, hearthY),
                        radius = hearthR
                    ),
                    radius = hearthR,
                    center = Offset(hearthX, hearthY)
                )

                val flameSway = wave * 8f * s + fastWave * 5f * s
                val flameH = (58f + 10f * fastWave) * s
                scratch1.reset()
                scratch1.moveTo(hearthX - 36f * s, hearthY)
                scratch1.cubicTo(hearthX - 42f * s, hearthY - flameH * 0.45f, hearthX - 10f * s + flameSway, hearthY - flameH * 0.8f, hearthX + flameSway * 0.7f, hearthY - flameH)
                scratch1.cubicTo(hearthX + 22f * s + flameSway, hearthY - flameH * 0.72f, hearthX + 42f * s, hearthY - flameH * 0.4f, hearthX + 36f * s, hearthY)
                scratch1.close()
                drawPath(scratch1, Color(0xFFEA580C).copy(alpha = 0.72f))

                val innerFlameH = flameH * 0.68f
                scratch2.reset()
                scratch2.moveTo(hearthX - 20f * s, hearthY)
                scratch2.cubicTo(hearthX - 24f * s, hearthY - innerFlameH * 0.4f, hearthX - 6f * s - flameSway * 0.6f, hearthY - innerFlameH * 0.85f, hearthX - flameSway * 0.4f, hearthY - innerFlameH)
                scratch2.cubicTo(hearthX + 12f * s, hearthY - innerFlameH * 0.75f, hearthX + 24f * s, hearthY - innerFlameH * 0.38f, hearthX + 20f * s, hearthY)
                scratch2.close()
                drawPath(scratch2, Color(0xFFFBBF24).copy(alpha = 0.85f))

                drawRoundRect(
                    color = Color(0xFF28160F),
                    topLeft = Offset(hearthX - 44f * s, hearthY - 4f * s),
                    size = Size(88f * s, 14f * s),
                    cornerRadius = CornerRadius(6f * s)
                )

                embers.forEachIndexed { idx, (ex, ey) ->
                    val prog = if (animActive) (ey - phase * 1.4f + idx * 0.19f + 4f) % 0.65f else (ey - 0.35f)
                    val drawY = h * (0.88f - prog * 0.85f)
                    val drawX = w * ex + (if (animActive) sin((phase * 3f + idx) * twoPi) * 18f * s else 0f)
                    val eAlpha = (1f - (prog / 0.65f)).coerceIn(0f, 1f)
                    drawCircle(
                        Color(0xFFFDBA74).copy(alpha = 0.85f * eAlpha),
                        (2.6f * s).coerceAtLeast(0.9f),
                        Offset(drawX, drawY)
                    )
                }
            }
        }
        "zen_koi" -> {
            val bgBrush = Brush.verticalGradient(
                listOf(Color(0xFF041719), Color(0xFF08282B), Color(0xFF041517))
            )
            val padCenter = Offset(w * 0.22f, h * 0.22f)
            val padR = (28f * s).coerceAtLeast(7f)
            val lotusR = (13f * s).coerceAtLeast(3.5f)
            val padCenter2 = Offset(w * 0.84f, h * 0.82f)
            val padR2 = (22f * s).coerceAtLeast(5.5f)
            val rippleStroke = Stroke((1.4f * s).coerceAtLeast(0.6f))

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)

                val causticR1 = maxOf(w * (0.42f + 0.06f * wave), 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF2DD4BF).copy(alpha = 0.16f + 0.05f * fastWave), Color.Transparent),
                        center = Offset(w * (0.48f + 0.08f * wave), h * 0.44f),
                        radius = causticR1
                    ),
                    radius = causticR1,
                    center = Offset(w * (0.48f + 0.08f * wave), h * 0.44f)
                )

                for (rIdx in 0..2) {
                    val prog = if (animActive) ((phase + rIdx * 0.33f) % 1f) else (0.25f + rIdx * 0.28f)
                    val rr = padR * (1.2f + prog * 1.9f)
                    drawCircle(
                        Color(0xFF99F6E4).copy(alpha = 0.28f * (1f - prog)),
                        rr,
                        padCenter,
                        style = rippleStroke
                    )
                }

                fun drawKoi(cx: Float, cy: Float, angleDeg: Float, bodyLen: Float, primaryCol: Color, spotCol: Color, tailOffset: Float) {
                    rotate(angleDeg, Offset(cx, cy)) {
                        drawOval(
                            Color.Black.copy(alpha = 0.24f),
                            topLeft = Offset(cx - bodyLen * 0.45f + 4f * s, cy - bodyLen * 0.20f + 5f * s),
                            size = Size(bodyLen * 0.90f, bodyLen * 0.40f)
                        )
                        scratch2.reset()
                        scratch2.moveTo(cx + bodyLen * 0.06f, cy)
                        scratch2.quadraticBezierTo(cx - bodyLen * 0.05f, cy - bodyLen * 0.36f, cx - bodyLen * 0.18f, cy - bodyLen * 0.22f)
                        scratch2.quadraticBezierTo(cx - bodyLen * 0.05f, cy, cx + bodyLen * 0.06f, cy)
                        scratch2.moveTo(cx + bodyLen * 0.06f, cy)
                        scratch2.quadraticBezierTo(cx - bodyLen * 0.05f, cy + bodyLen * 0.36f, cx - bodyLen * 0.18f, cy + bodyLen * 0.22f)
                        scratch2.quadraticBezierTo(cx - bodyLen * 0.05f, cy, cx + bodyLen * 0.06f, cy)
                        drawPath(scratch2, spotCol.copy(alpha = 0.65f))

                        scratch1.reset()
                        scratch1.moveTo(cx + bodyLen * 0.50f, cy)
                        scratch1.cubicTo(
                            cx + bodyLen * 0.30f, cy - bodyLen * 0.24f,
                            cx - bodyLen * 0.15f, cy - bodyLen * 0.16f,
                            cx - bodyLen * 0.42f, cy + tailOffset * 0.4f
                        )
                        scratch1.lineTo(cx - bodyLen * 0.64f, cy - bodyLen * 0.16f + tailOffset)
                        scratch1.quadraticBezierTo(cx - bodyLen * 0.50f, cy + tailOffset * 0.6f, cx - bodyLen * 0.64f, cy + bodyLen * 0.16f + tailOffset)
                        scratch1.lineTo(cx - bodyLen * 0.42f, cy + tailOffset * 0.4f)
                        scratch1.cubicTo(
                            cx - bodyLen * 0.15f, cy + bodyLen * 0.16f,
                            cx + bodyLen * 0.30f, cy + bodyLen * 0.24f,
                            cx + bodyLen * 0.50f, cy
                        )
                        scratch1.close()
                        drawPath(scratch1, primaryCol)

                        drawCircle(spotCol, (bodyLen * 0.13f).coerceAtLeast(1.5f), Offset(cx + bodyLen * 0.22f, cy - bodyLen * 0.03f))
                        drawCircle(spotCol, (bodyLen * 0.10f).coerceAtLeast(1.2f), Offset(cx - bodyLen * 0.08f, cy + bodyLen * 0.03f))
                    }
                }

                val t1 = phase * twoPi
                val kx1 = w * 0.56f + cos(t1) * w * 0.20f
                val ky1 = h * 0.52f + sin(t1 * 2f) * h * 0.16f
                val tail1 = (if (animActive) sin(phase * twoPi * 5f) else 0.4f) * 6f * s
                drawKoi(kx1, ky1, (phase * 360f) + 25f, 44f * s, Color(0xFFFF7A45), Color(0xFFFFF5EE), tail1)

                val t2 = (phase + 0.5f) * twoPi
                val kx2 = w * 0.44f - cos(t2) * w * 0.18f
                val ky2 = h * 0.62f + sin(t2 * 2f) * h * 0.14f
                val tail2 = (if (animActive) cos(phase * twoPi * 5f) else -0.4f) * 5f * s
                drawKoi(kx2, ky2, (-phase * 360f) + 165f, 34f * s, Color(0xFFFBBF24), Color(0xFFFFFBEB), tail2)

                drawArc(
                    color = Color(0xFF146C5B).copy(alpha = 0.85f),
                    startAngle = 25f,
                    sweepAngle = 315f,
                    useCenter = true,
                    topLeft = Offset(padCenter.x - padR, padCenter.y - padR),
                    size = Size(padR * 2f, padR * 2f)
                )
                drawArc(
                    color = Color(0xFF0F5649).copy(alpha = 0.78f),
                    startAngle = 210f,
                    sweepAngle = 315f,
                    useCenter = true,
                    topLeft = Offset(padCenter2.x - padR2, padCenter2.y - padR2),
                    size = Size(padR2 * 2f, padR2 * 2f)
                )
                drawSakuraBlossom(
                    padCenter.x - padR * 0.18f,
                    padCenter.y - padR * 0.10f,
                    lotusR,
                    Color(0xFFFBCFE8).copy(alpha = 0.94f),
                    Color(0xFFFDE047),
                    scratch1
                )
            }
        }
        "dot_bamboo" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFFF8F4E8), Color(0xFFF1EBDA)))
            val step = (24f * s).coerceAtLeast(8f)
            val dotR = (1.15f * s).coerceAtLeast(0.55f)
            val dotColor = Color(0xFF98A086).copy(alpha = if (isMiniPreview) 0.20f else 0.34f)
            val dotPoints = if (!isMiniPreview || w > 120f) {
                ArrayList<Offset>().apply {
                    var gx = step
                    while (gx < w - step * 0.4f) {
                        var gy = step
                        while (gy < h - step * 0.4f) {
                            add(Offset(gx, gy))
                            gy += step
                        }
                        gx += step
                    }
                }
            } else emptyList()
            val marginColor = Color(0xFFD59B8C).copy(alpha = 0.28f)
            val marginStroke = (1.3f * s).coerceAtLeast(0.6f)
            val sunCenter = Offset(w * 0.85f, h * 0.14f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                if (dotPoints.isNotEmpty()) {
                    drawPoints(
                        points = dotPoints,
                        pointMode = PointMode.Points,
                        color = dotColor,
                        strokeWidth = dotR * 2f,
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    color = marginColor,
                    start = Offset(w * 0.085f, 0f),
                    end = Offset(w * 0.085f, h),
                    strokeWidth = marginStroke
                )
                val sunR = maxOf(w * (0.44f + 0.08f * wave), 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFF3BA).copy(alpha = 0.72f + 0.14f * fastWave), Color.Transparent),
                        center = sunCenter,
                        radius = sunR
                    ),
                    radius = sunR,
                    center = sunCenter
                )
                if (animActive) {
                    val motes = listOf(
                        0.20f to 0.24f, 0.48f to 0.16f, 0.72f to 0.34f,
                        0.34f to 0.56f, 0.62f to 0.68f, 0.80f to 0.82f
                    )
                    val moteR = (3.4f * s).coerceAtLeast(1.1f)
                    motes.forEachIndexed { idx, (mx, my) ->
                        val t = (my - phase + idx * 0.17f + 2f) % 1f
                        val dx = sin((phase * 2f + idx * 0.35f) * twoPi) * 20f * s
                        val alpha = 0.58f * sin(t * PI.toFloat()).coerceAtLeast(0f)
                        drawCircle(Color(0xFFE7B650).copy(alpha = alpha), moteR, Offset(w * mx + dx, h * t))
                    }
                }
                fun drawBambooStalk(bx: Float, topY: Float, tilt: Float, alpha: Float) {
                    val swayX = wave * 13f * s
                    val sw = (5.5f * s).coerceAtLeast(1.8f)
                    val segCount = 5
                    val segH = (h - topY) / segCount
                    val stalkColor = Color(0xFF4B7D52).copy(alpha = alpha)
                    val jointColor = Color(0xFF2E5434).copy(alpha = alpha * 0.9f)
                    val leafColor = Color(0xFF5D9462).copy(alpha = alpha * 0.85f)
                    val jointSw = (1.8f * s).coerceAtLeast(0.7f)
                    val lLen = (26f * s).coerceAtLeast(7f)
                    for (seg in 0 until segCount) {
                        val y1 = h - seg * segH
                        val y0 = h - (seg + 1) * segH
                        val x1 = bx + tilt * seg * 4f * s + swayX * (seg / segCount.toFloat())
                        val x0 = bx + tilt * (seg + 1) * 4f * s + swayX * ((seg + 1) / segCount.toFloat())
                        drawLine(stalkColor, Offset(x1, y1), Offset(x0, y0), sw, StrokeCap.Round)
                        drawLine(jointColor, Offset(x0 - sw * 0.7f, y0), Offset(x0 + sw * 0.7f, y0), jointSw, StrokeCap.Round)
                        if (seg >= 2) {
                            for (dirIdx in 0..1) {
                                val dir = if (dirIdx == 0) -1f else 1f
                                rotate(dir * 38f + wave * 10f, Offset(x0, y0)) {
                                    scratch1.reset()
                                    scratch1.moveTo(x0, y0)
                                    scratch1.quadraticBezierTo(x0 + dir * lLen * 0.5f, y0 - lLen * 0.45f, x0 + dir * lLen, y0 - lLen * 0.1f)
                                    scratch1.quadraticBezierTo(x0 + dir * lLen * 0.5f, y0 + lLen * 0.15f, x0, y0)
                                    scratch1.close()
                                    drawPath(scratch1, leafColor)
                                }
                            }
                        }
                    }
                }
                drawBambooStalk(w * 0.89f, h * 0.46f, -1f, 0.42f)
                drawBambooStalk(w * 0.94f, h * 0.58f, -0.5f, 0.30f)
            }
        }
        "matcha_grid" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFFE9F0E3), Color(0xFFDCE7D4)))
            val cell = (26f * s).coerceAtLeast(9f)
            val gridC = Color(0xFF6F8B6A).copy(alpha = 0.14f)
            val gridPoints = ArrayList<Offset>().apply {
                var x = cell
                while (x < w) {
                    add(Offset(x, 0f)); add(Offset(x, h))
                    x += cell
                }
                var y = cell
                while (y < h) {
                    add(Offset(0f, y)); add(Offset(w, y))
                    y += cell
                }
            }
            val cupX = w * 0.82f
            val cupY = h * 0.84f
            val cupW = 54f * s
            val cupH = 34f * s
            val cupPath = Path().apply {
                moveTo(cupX - cupW * 0.5f, cupY)
                cubicTo(cupX - cupW * 0.45f, cupY + cupH, cupX + cupW * 0.45f, cupY + cupH, cupX + cupW * 0.5f, cupY)
                close()
            }
            val cupColor = Color(0xFF4F7550).copy(alpha = 0.30f)
            val ovalTopLeft = Offset(cupX - cupW * 0.48f, cupY - 5f * s)
            val ovalSize = Size(cupW * 0.96f, 10f * s)
            val steamStroke = Stroke((2.6f * s).coerceAtLeast(0.9f), cap = StrokeCap.Round)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                if (gridPoints.isNotEmpty()) {
                    drawPoints(gridPoints, PointMode.Lines, gridC, strokeWidth = 0.9f)
                }
                drawPath(cupPath, cupColor)
                drawOval(
                    color = Color(0xFF729E6B).copy(alpha = 0.38f + 0.08f * fastWave),
                    topLeft = ovalTopLeft,
                    size = ovalSize
                )
                for (i in 0..3) {
                    val sx = cupX + (i - 1.5f) * 12f * s
                    val prog = if (animActive) ((phase * 2f + i * 0.25f) % 1f) else 0.3f
                    val drift = if (animActive) sin((phase * 2f + i * 0.35f) * twoPi) * 11f * s else 0f
                    val lift = prog * 36f * s
                    val steamAlpha = if (animActive) (0.48f * sin(prog * PI.toFloat())).coerceAtLeast(0.06f) else 0.25f
                    scratch1.reset()
                    scratch1.moveTo(sx, cupY - 10f * s - lift * 0.4f)
                    scratch1.quadraticBezierTo(sx - 10f * s + drift, cupY - 30f * s - lift * 0.7f, sx + drift * 0.8f, cupY - 54f * s - lift)
                    drawPath(scratch1, Color(0xFF4D7B4E).copy(alpha = steamAlpha), style = steamStroke)
                }
                if (animActive) {
                    listOf(0.22f to 0.22f, 0.65f to 0.34f, 0.38f to 0.68f).forEachIndexed { idx, (lx, ly) ->
                        val driftT = (ly + phase + idx * 0.3f) % 1f
                        val sway = sin((phase * 2f + idx) * twoPi) * 16f * s
                        val cx = w * lx + sway
                        val cy = h * driftT
                        rotate(25f + wave * 28f + idx * 30f, Offset(cx, cy)) {
                            scratch1.reset()
                            scratch1.moveTo(cx - 8f * s, cy)
                            scratch1.cubicTo(cx - 2f * s, cy - 8f * s, cx + 8f * s, cy - 4f * s, cx + 7f * s, cy + 4f * s)
                            scratch1.cubicTo(cx, cy + 7f * s, cx - 7f * s, cy + 3f * s, cx - 8f * s, cy)
                            scratch1.close()
                            drawPath(scratch1, Color(0xFF4B8449).copy(alpha = 0.28f * sin(driftT * PI.toFloat()).coerceAtLeast(0.05f)))
                        }
                    }
                }
            }
        }
        "amber_evening" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFF281C14), Color(0xFF1E150F), Color(0xFF140D09)))
            val lampCenter = Offset(w * 0.80f, h * 0.18f)
            val shade = Path().apply {
                moveTo(w * 0.74f, h * 0.12f)
                lineTo(w * 0.86f, h * 0.12f)
                lineTo(w * 0.90f, h * 0.21f)
                lineTo(w * 0.70f, h * 0.21f)
                close()
            }
            val hill = Path().apply {
                moveTo(0f, h * 0.84f)
                cubicTo(w * 0.28f, h * 0.76f, w * 0.65f, h * 0.88f, w, h * 0.80f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            val shadeRimStroke = (2.2f * s).coerceAtLeast(0.8f)
            val fireflies = listOf(
                0.16f to 0.74f, 0.32f to 0.80f, 0.56f to 0.72f,
                0.76f to 0.79f, 0.44f to 0.54f, 0.22f to 0.38f,
                0.68f to 0.46f, 0.36f to 0.24f, 0.84f to 0.60f
            )
            val haloR = (18f * s).coerceAtLeast(3.5f)
            val coreR = (3.4f * s).coerceAtLeast(1.0f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                val glowRadius = maxOf(w * (0.64f + 0.12f * wave), 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFB86B).copy(alpha = 0.36f + 0.12f * fastWave), Color(0xFFE07A38).copy(alpha = 0.14f), Color.Transparent),
                        center = lampCenter,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = lampCenter
                )
                drawPath(shade, Color(0xFF3E291A).copy(alpha = 0.82f))
                drawLine(Color(0xFFF6C284).copy(alpha = 0.70f), Offset(w * 0.71f, h * 0.21f), Offset(w * 0.89f, h * 0.21f), shadeRimStroke, StrokeCap.Round)
                drawPath(hill, Color(0xFF120B07).copy(alpha = 0.75f))

                fireflies.forEachIndexed { idx, (fx, fy) ->
                    val dx = if (animActive) sin((phase + idx * 0.21f) * twoPi) * 26f * s else 0f
                    val dy = if (animActive) cos((phase * 2f + idx * 0.17f) * twoPi) * 18f * s else 0f
                    val pulse = if (animActive) 0.20f + 0.80f * ((sin((phase * 3f + idx * 0.4f) * twoPi) + 1f) * 0.5f) else 0.75f
                    val pt = Offset(w * fx + dx, h * fy + dy)
                    drawCircle(Color(0xFFFFC97A).copy(alpha = 0.38f * pulse), haloR, pt)
                    drawCircle(Color(0xFFFFE5AE).copy(alpha = 0.95f * pulse), coreR, pt)
                }
            }
        }
        "forest_lake" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFF0C2320), Color(0xFF123630), Color(0xFF0A1D1B)))
            val horizon = h * 0.68f
            val moonPos = Offset(w * 0.22f, h * 0.20f)
            val moonR = (18f * s).coerceAtLeast(4f)
            val starR = (2.2f * s).coerceAtLeast(0.7f)
            val stars = listOf(0.45f to 0.14f, 0.64f to 0.10f, 0.78f to 0.22f, 0.54f to 0.28f, 0.88f to 0.14f, 0.38f to 0.36f)
            val shore = Path().apply {
                moveTo(0f, horizon)
                quadraticBezierTo(w * 0.36f, horizon - h * 0.05f, w * 0.70f, horizon - h * 0.01f)
                lineTo(w, horizon - h * 0.03f)
                lineTo(w, horizon); close()
            }
            val sprucePaths = listOf(0.08f to 42f, 0.15f to 56f, 0.23f to 36f, 0.72f to 48f, 0.81f to 62f, 0.90f to 44f).map { (px, heightDp) ->
                val th = heightDp * s
                val tw = th * 0.42f
                Path().apply {
                    moveTo(w * px, horizon - th)
                    lineTo(w * px + tw, horizon)
                    lineTo(w * px - tw, horizon)
                    close()
                }
            }
            val waterBrush = Brush.verticalGradient(listOf(Color(0xFF0D2B27), Color(0xFF071816)))
            val rippleStroke = (2.6f * s).coerceAtLeast(0.9f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                val moonGlowR = maxOf(w * (0.36f + 0.07f * wave), 1f)
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xFFA7F3D0).copy(alpha = 0.30f + 0.08f * fastWave), Color.Transparent), center = moonPos, radius = moonGlowR),
                    radius = moonGlowR,
                    center = moonPos
                )
                drawCircle(Color(0xFFE6FFF6).copy(alpha = 0.92f), moonR, moonPos)

                stars.forEachIndexed { idx, (sx, sy) ->
                    val tw = if (animActive) 0.18f + 0.82f * ((sin((phase * 3f + idx * 0.4f) * twoPi) + 1f) * 0.5f) else 0.65f
                    drawCircle(Color(0xFFE6FFF6).copy(alpha = tw), starR, Offset(w * sx, h * sy))
                }

                drawPath(shore, Color(0xFF0A2420).copy(alpha = 0.85f))
                val treeColor = Color(0xFF061B18).copy(alpha = 0.90f)
                sprucePaths.forEach { drawPath(it, treeColor) }

                drawRect(waterBrush, topLeft = Offset(0f, horizon), size = Size(w, h - horizon))
                for (i in 0..6) {
                    val ry = horizon + (i + 1) * h * 0.038f
                    val sway = if (animActive) sin((phase * 2f + i * 0.22f) * twoPi) * 20f * s else 0f
                    val hw = w * (0.14f - i * 0.014f)
                    drawLine(
                        color = Color(0xFF99F6E4).copy(alpha = 0.38f - i * 0.03f),
                        start = Offset(w * 0.22f - hw + sway, ry),
                        end = Offset(w * 0.22f + hw + sway, ry),
                        strokeWidth = rippleStroke,
                        cap = StrokeCap.Round
                    )
                }
                val mistX = wave * 28f * s
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xFFA7F3D0).copy(alpha = 0.18f + 0.06f * fastWave), Color.Transparent),
                        startY = horizon - h * 0.06f,
                        endY = horizon + h * 0.09f
                    ),
                    topLeft = Offset(mistX, horizon - h * 0.06f),
                    size = Size(w, h * 0.15f)
                )
            }
        }
        "nordic_aurora" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFF071124), Color(0xFF0C1F3B), Color(0xFF071626)))
            val ridge = Path().apply {
                moveTo(0f, h * 0.84f)
                lineTo(w * 0.30f, h * 0.74f)
                lineTo(w * 0.60f, h * 0.82f)
                lineTo(w * 0.88f, h * 0.72f)
                lineTo(w, h * 0.78f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            val stars = listOf(0.14f to 0.10f, 0.32f to 0.08f, 0.52f to 0.14f, 0.76f to 0.10f, 0.88f to 0.20f, 0.22f to 0.40f, 0.64f to 0.44f, 0.42f to 0.26f)
            val starR = (2.3f * s).coerceAtLeast(0.8f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val wave2 = if (animActive) cos(phase * twoPi) else 1f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                val shift1 = wave * w * 0.14f
                val shift2 = wave2 * w * 0.12f
                val lift1 = fastWave * h * 0.05f
                scratch1.reset()
                scratch1.moveTo(-w * 0.15f, h * 0.28f + lift1)
                scratch1.cubicTo(w * 0.25f + shift1, h * 0.08f - lift1, w * 0.55f - shift1, h * 0.40f + lift1, w * 1.15f, h * 0.18f)
                scratch1.lineTo(w * 1.15f, h * 0.38f)
                scratch1.cubicTo(w * 0.55f - shift1, h * 0.58f + lift1, w * 0.25f + shift1, h * 0.24f - lift1, -w * 0.15f, h * 0.46f + lift1)
                scratch1.close()
                drawPath(
                    scratch1,
                    Brush.horizontalGradient(listOf(Color(0xFF2DD4BF).copy(alpha = 0.22f), Color(0xFF34D399).copy(alpha = 0.38f + 0.10f * fastWave), Color(0xFF818CF8).copy(alpha = 0.24f)))
                )
                scratch2.reset()
                scratch2.moveTo(-w * 0.15f, h * 0.16f - lift1)
                scratch2.cubicTo(w * 0.35f + shift2, h * 0.30f + lift1, w * 0.70f - shift2, h * 0.04f - lift1, w * 1.15f, h * 0.24f)
                scratch2.lineTo(w * 1.15f, h * 0.38f)
                scratch2.cubicTo(w * 0.70f - shift2, h * 0.18f - lift1, w * 0.35f + shift2, h * 0.42f + lift1, -w * 0.15f, h * 0.30f - lift1)
                scratch2.close()
                drawPath(
                    scratch2,
                    Brush.horizontalGradient(listOf(Color(0xFF38BDF8).copy(alpha = 0.20f), Color(0xFF6EE7B7).copy(alpha = 0.30f), Color(0xFFC084FC).copy(alpha = 0.22f)))
                )
                stars.forEachIndexed { idx, (sx, sy) ->
                    val tw = if (animActive) 0.18f + 0.82f * ((sin((phase * 3f + idx * 0.45f) * twoPi) + 1f) * 0.5f) else 0.75f
                    drawCircle(Color.White.copy(alpha = tw), starR, Offset(w * sx, h * sy))
                }
                drawPath(ridge, Color(0xFF06101E).copy(alpha = 0.90f))
            }
        }
        "rainy_window" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFF141E28), Color(0xFF1B2836), Color(0xFF101820)))
            val bokeh = listOf(
                Triple(0.18f, 0.72f, Color(0xFFFFC078)),
                Triple(0.32f, 0.78f, Color(0xFF93C5FD)),
                Triple(0.68f, 0.66f, Color(0xFFFDE68A)),
                Triple(0.82f, 0.75f, Color(0xFFFCA5A5)),
                Triple(0.52f, 0.84f, Color(0xFFBAE6FD))
            )
            val bokehR = (28f * s).coerceAtLeast(6f)
            val drops = listOf(
                0.08f to 0.10f, 0.20f to 0.38f, 0.32f to 0.18f, 0.44f to 0.54f,
                0.56f to 0.26f, 0.68f to 0.44f, 0.80f to 0.16f, 0.90f to 0.60f,
                0.15f to 0.72f, 0.40f to 0.82f, 0.64f to 0.78f, 0.86f to 0.88f
            )
            val dropStroke = (2.1f * s).coerceAtLeast(0.7f)

            onDrawBehind {
                val phase = phaseState.value
                drawRect(bgBrush)
                bokeh.forEachIndexed { idx, (bx, by, col) ->
                    val pulse = if (animActive) 0.65f + 0.35f * sin((phase * 2f + idx * 0.2f) * twoPi) else 1f
                    drawCircle(col.copy(alpha = 0.18f * pulse), bokehR, Offset(w * bx, h * by))
                }
                drops.forEachIndexed { idx, (dx, dy) ->
                    val t = if (animActive) (dy + phase * 3f + idx * 0.13f) % 1f else dy
                    val x = w * dx - t * 28f * s
                    val y = h * t
                    val len = (32f + (idx % 3) * 14f) * s
                    val alpha = if (animActive) (0.52f * sin(t * PI.toFloat())).coerceAtLeast(0.06f) else 0.28f
                    drawLine(
                        Color(0xFFC8E1FA).copy(alpha = alpha),
                        Offset(x, y),
                        Offset(x - 7f * s, y + len),
                        dropStroke,
                        StrokeCap.Round
                    )
                }
            }
        }
        "teal_monstera" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFF0A8596), Color(0xFF0B6F82), Color(0xFF074959)))
            val horizonY = h * 0.70f
            val island = Path().apply {
                moveTo(w * 0.35f, horizonY)
                quadraticBezierTo(w * 0.52f, horizonY - h * 0.06f, w * 0.72f, horizonY)
                close()
            }
            val monstera = Path().apply {
                moveTo(0f, h * 0.04f)
                cubicTo(w * 0.22f, 0f, w * 0.30f, h * 0.18f, w * 0.16f, h * 0.26f)
                lineTo(w * 0.07f, h * 0.20f)
                lineTo(w * 0.12f, h * 0.29f)
                cubicTo(w * 0.06f, h * 0.33f, 0f, h * 0.30f, 0f, h * 0.22f)
                close()
            }
            val veinStroke = (1.8f * s).coerceAtLeast(0.7f)
            val shimmerStroke = (2.6f * s).coerceAtLeast(0.8f)
            val bubbles = listOf(0.83f to 0.18f to 14f, 0.25f to 0.44f to 8f, 0.56f to 0.28f to 10f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val wave2 = if (animActive) cos(phase * twoPi) else 1f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                val glowRadius = maxOf(w * (0.46f + 0.08f * wave), 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFE6A8).copy(alpha = 0.30f + 0.08f * fastWave), Color(0xFF5EEAD4).copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(w * 0.72f, horizonY - h * 0.04f),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(w * 0.72f, horizonY - h * 0.04f)
                )
                drawRect(Color(0xFF053847).copy(alpha = 0.48f), topLeft = Offset(0f, horizonY), size = Size(w, h - horizonY))
                drawPath(island, Color(0xFF064855).copy(alpha = 0.65f))
                for (i in 0..4) {
                    val ry = horizonY + (i + 1) * h * 0.045f
                    val half = w * (0.14f - i * 0.02f)
                    val shimmerX = if (animActive) sin((phase * 2f + i * 0.25f) * twoPi) * 16f * s else 0f
                    drawLine(
                        color = Color(0xFFA7F7F0).copy(alpha = 0.34f - i * 0.03f),
                        start = Offset(w * 0.72f - half + shimmerX, ry),
                        end = Offset(w * 0.72f + half + shimmerX, ry),
                        strokeWidth = shimmerStroke,
                        cap = StrokeCap.Round
                    )
                }
                drawPath(monstera, Color(0xFF14B8A6).copy(alpha = 0.28f))
                drawLine(Color(0xFF99F6E4).copy(alpha = 0.22f), Offset(0f, h * 0.08f), Offset(w * 0.17f, h * 0.21f), veinStroke)
                drawPalmTree(
                    baseX = w * 0.90f, baseY = h,
                    topX = w * 0.73f + wave * 9f * s, topY = h * 0.53f,
                    ctrlX = w * 0.87f, ctrlY = h * 0.74f,
                    frondLen = minOf(w, h) * 0.28f,
                    trunkColor = Color(0xFF042D38).copy(alpha = 0.72f),
                    leafDark = Color(0xFF033742).copy(alpha = 0.68f),
                    leafLight = Color(0xFF0C5A66).copy(alpha = 0.65f),
                    scale = s, swayDeg = wave * 8.5f, scratch = scratch1
                )
                drawPalmTree(
                    baseX = w * 0.08f, baseY = h,
                    topX = w * 0.17f + wave2 * 6f * s, topY = h * 0.72f,
                    ctrlX = w * 0.10f, ctrlY = h * 0.86f,
                    frondLen = minOf(w, h) * 0.17f,
                    trunkColor = Color(0xFF042D38).copy(alpha = 0.55f),
                    leafDark = Color(0xFF033742).copy(alpha = 0.50f),
                    leafLight = Color(0xFF0E6370).copy(alpha = 0.48f),
                    scale = s * 0.72f, swayDeg = -wave * 6.5f, scratch = scratch1
                )
                bubbles.forEachIndexed { idx, (posPair, radDp) ->
                    val bxBase = posPair.first
                    val byBase = posPair.second
                    val progress = if (animActive) (byBase - phase + idx * 0.25f + 2f) % 1f else byBase
                    val bx = w * bxBase + (if (animActive) sin((phase * 2f + idx) * twoPi) * 14f * s else 0f)
                    val by = h * progress
                    val br = (radDp * s).coerceAtLeast(2.5f)
                    val bAlpha = if (animActive) sin(progress * PI.toFloat()).coerceAtLeast(0.10f) else 1f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.24f * bAlpha), Color(0xFF99F6E4).copy(alpha = 0.08f * bAlpha)),
                            center = Offset(bx - br * 0.3f, by - br * 0.3f),
                            radius = br
                        ),
                        radius = br, center = Offset(bx, by)
                    )
                    drawCircle(Color.White.copy(alpha = 0.42f * bAlpha), br, Offset(bx, by), style = Stroke((1.3f * s).coerceAtLeast(0.6f)))
                    drawCircle(Color.White.copy(alpha = 0.65f * bAlpha), (br * 0.24f).coerceAtLeast(0.9f), Offset(bx - br * 0.34f, by - br * 0.34f))
                }
            }
        }
        "paper_petals" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFFFDF7F4), Color(0xFFF5E6E1)))
            val lineStep = (26f * s).coerceAtLeast(6f)
            val linePoints = ArrayList<Offset>().apply {
                var ly = lineStep
                while (ly < h) {
                    add(Offset(w * 0.07f, ly)); add(Offset(w * 0.93f, ly))
                    ly += lineStep
                }
            }
            val lineColor = Color(0xFFCFA5A0).copy(alpha = 0.13f)
            val pad = if (isMiniPreview) w * 0.06f else w * 0.04f
            val frameStroke = Stroke(width = (1.8f * s).coerceAtLeast(0.8f))
            val branch1 = Path().apply {
                moveTo(w, h * 0.12f)
                cubicTo(w * 0.84f, h * 0.16f, w * 0.72f, h * 0.13f, w * 0.58f, h * 0.22f)
            }
            val twig1 = Path().apply {
                moveTo(w * 0.79f, h * 0.145f)
                quadraticBezierTo(w * 0.74f, h * 0.08f, w * 0.67f, h * 0.07f)
            }
            val branch2 = Path().apply {
                moveTo(0f, h * 0.86f)
                cubicTo(w * 0.15f, h * 0.82f, w * 0.26f, h * 0.87f, w * 0.38f, h * 0.78f)
            }
            val branch1Stroke = Stroke(width = (4.5f * s).coerceAtLeast(1.4f), cap = StrokeCap.Round)
            val twigStroke = Stroke(width = (2.5f * s).coerceAtLeast(0.9f), cap = StrokeCap.Round)
            val branch2Stroke = Stroke(width = (4f * s).coerceAtLeast(1.2f), cap = StrokeCap.Round)
            val drifting = listOf(
                Triple(0.16f, 0.10f, 35f), Triple(0.32f, 0.22f, -20f),
                Triple(0.48f, 0.45f, 55f), Triple(0.76f, 0.30f, -40f),
                Triple(0.62f, 0.72f, 18f), Triple(0.84f, 0.56f, -15f),
                Triple(0.24f, 0.64f, 44f), Triple(0.54f, 0.88f, -30f)
            )

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f

                drawRect(bgBrush)
                if (linePoints.isNotEmpty()) {
                    drawPoints(linePoints, PointMode.Lines, lineColor, strokeWidth = 0.9f)
                }
                drawRoundRect(
                    color = Color(0xFFD99B97).copy(alpha = 0.55f),
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2f, h - pad * 2f),
                    cornerRadius = CornerRadius(14f * s),
                    style = frameStroke
                )
                drawPath(branch1, Color(0xFF5E3F3B).copy(alpha = 0.78f), style = branch1Stroke)
                drawPath(twig1, Color(0xFF5E3F3B).copy(alpha = 0.72f), style = twigStroke)
                drawPath(branch2, Color(0xFF5E3F3B).copy(alpha = 0.72f), style = branch2Stroke)

                drawSakuraBlossom(w * 0.68f, h * 0.08f, 16f * s, Color(0xFFF6B9C0).copy(alpha = 0.90f), Color(0xFFD96473), scratch1)
                drawSakuraBlossom(w * 0.84f, h * 0.16f, 22f * s, Color(0xFFFAD0D5).copy(alpha = 0.92f), Color(0xFFD96473), scratch1)
                drawSakuraBlossom(w * 0.60f, h * 0.22f, 18f * s, Color(0xFFF3A7B1).copy(alpha = 0.88f), Color(0xFFC94B5C), scratch1)
                drawSakuraBlossom(w * 0.92f, h * 0.11f, 14f * s, Color(0xFFF7C3C9).copy(alpha = 0.85f), Color(0xFFD96473), scratch1)
                drawSakuraBlossom(w * 0.18f, h * 0.84f, 19f * s, Color(0xFFF7C3C9).copy(alpha = 0.88f), Color(0xFFD96473), scratch1)
                drawSakuraBlossom(w * 0.36f, h * 0.79f, 15f * s, Color(0xFFF3A7B1).copy(alpha = 0.85f), Color(0xFFC94B5C), scratch1)

                drifting.forEachIndexed { idx, (px, py, rot) ->
                    val driftT = if (animActive) (py + phase + idx * 0.12f) % 1f else py
                    val swayX = if (animActive) sin((phase * 2f + idx * 0.25f) * twoPi) * 24f * s else 0f
                    val drawX = w * px + swayX
                    val drawY = h * driftT
                    val pAlpha = if (animActive) (0.76f * sin(driftT * PI.toFloat())).coerceAtLeast(0.08f) else 0.58f
                    rotate(rot + wave * 40f, Offset(drawX, drawY)) {
                        scratch1.reset()
                        scratch1.moveTo(drawX, drawY - 8f * s)
                        scratch1.cubicTo(drawX + 7f * s, drawY - 2f * s, drawX + 6f * s, drawY + 7f * s, drawX, drawY + 8f * s)
                        scratch1.cubicTo(drawX - 6f * s, drawY + 7f * s, drawX - 7f * s, drawY - 2f * s, drawX, drawY - 8f * s)
                        drawPath(scratch1, Color(0xFFE67887).copy(alpha = pAlpha))
                    }
                }
            }
        }
        "clean_mist" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFFD8E7F5), Color(0xFFEAF1F7), Color(0xFFF6F9FC)))
            val sunCenter = Offset(w * 0.76f, h * 0.24f)
            val sunR = (22f * s).coerceAtLeast(4f)
            val m1 = Path().apply {
                moveTo(0f, h * 0.76f); lineTo(w * 0.22f, h * 0.58f); lineTo(w * 0.44f, h * 0.69f)
                lineTo(w * 0.72f, h * 0.52f); lineTo(w, h * 0.66f); lineTo(w, h); lineTo(0f, h); close()
            }
            val m2 = Path().apply {
                moveTo(0f, h * 0.82f); lineTo(w * 0.34f, h * 0.63f); lineTo(w * 0.56f, h * 0.74f)
                lineTo(w * 0.86f, h * 0.58f); lineTo(w, h * 0.70f); lineTo(w, h); lineTo(0f, h); close()
            }
            val snow = Path().apply {
                moveTo(w * 0.34f, h * 0.63f); lineTo(w * 0.27f, h * 0.675f); lineTo(w * 0.33f, h * 0.665f)
                lineTo(w * 0.37f, h * 0.685f); lineTo(w * 0.41f, h * 0.665f); close()
            }
            val m3 = Path().apply {
                moveTo(0f, h * 0.88f); quadraticBezierTo(w * 0.45f, h * 0.80f, w, h * 0.89f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            val pinePaths = listOf(0.08f to 0.86f, 0.15f to 0.85f, 0.23f to 0.84f, 0.82f to 0.86f, 0.90f to 0.87f).mapIndexed { idx, (px, py) ->
                val tw = (12f + (idx % 2) * 4f) * s
                val th = (28f + (idx % 3) * 8f) * s
                Path().apply {
                    moveTo(w * px, h * py - th); lineTo(w * px + tw, h * py); lineTo(w * px - tw, h * py); close()
                }
            }
            val birdStroke = Stroke((1.6f * s).coerceAtLeast(0.7f), cap = StrokeCap.Round)
            val birds = listOf(0.50f to 0.30f, 0.59f to 0.35f, 0.42f to 0.26f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val wave2 = if (animActive) cos(phase * twoPi) else 1f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                val sunHaloR = maxOf(w * (0.38f + 0.09f * wave), 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFF5D6).copy(alpha = 0.92f), Color(0xFFFFE7C2).copy(alpha = 0.40f), Color.Transparent),
                        center = sunCenter, radius = sunHaloR
                    ),
                    radius = sunHaloR, center = sunCenter
                )
                drawCircle(Color(0xFFFFF9E6), sunR, sunCenter)
                drawPath(m1, Color(0xFF9EB5CA).copy(alpha = 0.45f))
                drawPath(m2, Color(0xFF6B89A6).copy(alpha = 0.55f))
                drawPath(snow, Color.White.copy(alpha = 0.72f))

                val mistShift = wave * 24f * s
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.62f + 0.16f * fastWave), Color.Transparent),
                        startY = h * 0.66f, endY = h * 0.86f
                    ),
                    topLeft = Offset(mistShift, h * 0.66f), size = Size(w, h * 0.20f)
                )
                drawPath(m3, Color(0xFF3E5972).copy(alpha = 0.70f))
                val pineColor = Color(0xFF2D465C).copy(alpha = 0.78f)
                pinePaths.forEach { drawPath(it, pineColor) }

                val birdColor = Color(0xFF47637E).copy(alpha = 0.72f)
                birds.forEachIndexed { idx, (bx, by) ->
                    val flap = if (animActive) sin((phase * 5f + idx) * twoPi) * 4.5f * s else 0f
                    val gx = w * bx + wave * 20f * s
                    val gy = h * by + flap * 0.45f + wave2 * 4f * s
                    scratch1.reset()
                    scratch1.moveTo(gx - 8f * s, gy + flap)
                    scratch1.quadraticBezierTo(gx - 3f * s, gy - 5f * s, gx, gy)
                    scratch1.quadraticBezierTo(gx + 3f * s, gy - 5f * s, gx + 8f * s, gy + flap)
                    drawPath(scratch1, birdColor, style = birdStroke)
                }
            }
        }
        "deep_ocean" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFF071B4B), Color(0xFF0C2E78), Color(0xFF051336)))
            val constPts = listOf(
                Offset(w * 0.14f, h * 0.22f), Offset(w * 0.24f, h * 0.16f),
                Offset(w * 0.33f, h * 0.24f), Offset(w * 0.28f, h * 0.35f)
            )
            val constStroke = (1f * s).coerceAtLeast(0.5f)
            val constDotR = (2.2f * s).coerceAtLeast(0.8f)
            val pr = (30f * s).coerceAtLeast(7f)
            val ringStroke = Stroke(width = (4.5f * s).coerceAtLeast(1.2f))
            val innerRingStroke = Stroke(width = (1.6f * s).coerceAtLeast(0.6f))
            val meteorStroke = (2.6f * s).coerceAtLeast(0.9f)
            val stars = listOf(
                0.50f to 0.14f, 0.10f to 0.46f, 0.68f to 0.48f,
                0.35f to 0.86f, 0.88f to 0.56f, 0.58f to 0.90f, 0.44f to 0.38f
            )
            val starR = (2.2f * s).coerceAtLeast(0.7f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val wave2 = if (animActive) cos(phase * twoPi) else 1f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF9333EA).copy(alpha = 0.30f + 0.08f * wave), Color(0xFF3B82F6).copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.30f), radius = maxOf(w * 0.62f, 1f)
                    ),
                    radius = maxOf(w * 0.62f, 1f), center = Offset(w * 0.22f, h * 0.30f)
                )
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF06B6D4).copy(alpha = 0.22f + 0.08f * wave2), Color.Transparent),
                        center = Offset(w * 0.78f, h * 0.76f), radius = maxOf(w * 0.48f, 1f)
                    ),
                    radius = maxOf(w * 0.48f, 1f), center = Offset(w * 0.78f, h * 0.76f)
                )
                for (i in 0 until constPts.lastIndex) {
                    drawLine(Color(0xFF93C5FD).copy(alpha = 0.32f), constPts[i], constPts[i + 1], constStroke)
                }
                constPts.forEach { drawCircle(Color.White.copy(alpha = 0.82f), constDotR, it) }

                val px = w * 0.80f
                val py = h * 0.20f + wave * 9f * s
                rotate(-22f + wave * 4f, Offset(px, py)) {
                    drawArc(
                        color = Color(0xFFE2D4FF).copy(alpha = 0.48f),
                        startAngle = 180f, sweepAngle = 180f, useCenter = false,
                        topLeft = Offset(px - pr * 1.95f, py - pr * 0.48f),
                        size = Size(pr * 3.9f, pr * 0.96f), style = ringStroke
                    )
                }
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFF6C69E), Color(0xFFD9876C), Color(0xFF5D3A6A)),
                        start = Offset(px - pr, py - pr), end = Offset(px + pr, py + pr)
                    ),
                    radius = pr, center = Offset(px, py)
                )
                rotate(-22f + wave * 4f, Offset(px, py)) {
                    drawArc(
                        color = Color(0xFFF5E6CA).copy(alpha = 0.82f),
                        startAngle = 0f, sweepAngle = 180f, useCenter = false,
                        topLeft = Offset(px - pr * 1.95f, py - pr * 0.48f),
                        size = Size(pr * 3.9f, pr * 0.96f), style = ringStroke
                    )
                    drawArc(
                        color = Color(0xFF93C5FD).copy(alpha = 0.50f),
                        startAngle = 0f, sweepAngle = 180f, useCenter = false,
                        topLeft = Offset(px - pr * 1.65f, py - pr * 0.36f),
                        size = Size(pr * 3.3f, pr * 0.72f), style = innerRingStroke
                    )
                }
                val meteorShift = if (animActive) ((phase * 2f) % 1f) else 0.35f
                val mx = w * (0.76f - meteorShift * 0.60f)
                val my = h * (0.58f + meteorShift * 0.24f)
                val meteorAlpha = if (animActive) sin(meteorShift * PI.toFloat()).coerceAtLeast(0.05f) else 0.85f
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.92f * meteorAlpha), Color.Transparent),
                        start = Offset(mx, my), end = Offset(mx + w * 0.18f, my - h * 0.07f)
                    ),
                    start = Offset(mx, my), end = Offset(mx + w * 0.18f, my - h * 0.07f),
                    strokeWidth = meteorStroke, cap = StrokeCap.Round
                )
                drawFourPointStar(mx, my, (7.5f * s).coerceAtLeast(2.0f), Color.White.copy(alpha = meteorAlpha), scratch1)
                drawFourPointStar(w * 0.18f, h * 0.62f, ((6.5f + 3.5f * fastWave) * s).coerceAtLeast(2f), Color(0xFFDBEAFE), scratch1)
                drawFourPointStar(w * 0.84f, h * 0.82f, ((5.5f + 3.0f * wave2) * s).coerceAtLeast(1.8f), Color(0xFFBAE6FD), scratch1)
                stars.forEachIndexed { idx, (sx, sy) ->
                    val tw = if (animActive) 0.15f + 0.85f * ((sin((phase * 3f + idx * 0.5f) * twoPi) + 1f) * 0.5f) else 0.55f
                    drawCircle(Color.White.copy(alpha = tw), starR, Offset(w * sx, h * sy))
                }
            }
        }
        "dark_cube" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFF151922), Color(0xFF0E1117)))
            val step = (44f * s).coerceAtLeast(10f)
            val isoGridPoints = ArrayList<Offset>().apply {
                var gx = 0f
                while (gx < w + h) {
                    add(Offset(gx, 0f)); add(Offset(gx - h * 0.58f, h))
                    add(Offset(gx - h * 0.58f, 0f)); add(Offset(gx, h))
                    gx += step
                }
            }
            val edgeStroke = Stroke((1.5f * s).coerceAtLeast(0.7f))

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val wave2 = if (animActive) cos(phase * twoPi) else 1f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                if (isoGridPoints.isNotEmpty()) {
                    drawPoints(isoGridPoints, PointMode.Lines, Color(0xFF60A5FA).copy(alpha = 0.07f + 0.03f * wave), strokeWidth = 1f)
                }
                fun drawIsoCube(cx: Float, cy: Float, r: Float, top: Color, left: Color, right: Color, edge: Color) {
                    val dx = r * 0.866f
                    val dy = r * 0.5f
                    scratch1.reset()
                    scratch1.moveTo(cx, cy - r); scratch1.lineTo(cx + dx, cy - dy)
                    scratch1.lineTo(cx, cy); scratch1.lineTo(cx - dx, cy - dy); scratch1.close()

                    scratch2.reset()
                    scratch2.moveTo(cx - dx, cy - dy); scratch2.lineTo(cx, cy)
                    scratch2.lineTo(cx, cy + r); scratch2.lineTo(cx - dx, cy + dy); scratch2.close()

                    scratch3.reset()
                    scratch3.moveTo(cx + dx, cy - dy); scratch3.lineTo(cx + dx, cy + dy)
                    scratch3.lineTo(cx, cy + r); scratch3.lineTo(cx, cy); scratch3.close()

                    drawPath(scratch1, top)
                    drawPath(scratch2, left)
                    drawPath(scratch3, right)
                    drawPath(scratch1, edge, style = edgeStroke)
                    val dimEdge = edge.copy(alpha = 0.50f)
                    drawPath(scratch2, dimEdge, style = edgeStroke)
                    drawPath(scratch3, dimEdge, style = edgeStroke)
                }
                val floatY = wave * 14f * s
                val floatY2 = wave2 * 10f * s
                drawIsoCube(w * 0.82f, h * 0.19f + floatY, 44f * s, Color(0xFF2D394F), Color(0xFF1F2737), Color(0xFF171D29), Color(0xFF7FA8FF).copy(alpha = 0.62f + 0.25f * fastWave))
                drawIsoCube(w * 0.67f, h * 0.28f - floatY2 * 0.8f, 24f * s, Color(0xFF334463), Color(0xFF242F45), Color(0xFF192131), Color(0xFF93C5FD).copy(alpha = 0.55f))
                drawIsoCube(w * 0.16f, h * 0.84f + floatY * 0.7f, 34f * s, Color(0xFF2A3448), Color(0xFF1C2332), Color(0xFF141925), Color(0xFF7FA8FF).copy(alpha = 0.52f))
                drawFourPointStar(w * 0.82f, h * 0.19f + floatY - 44f * s, ((6.5f + 3.5f * fastWave) * s).coerceAtLeast(1.8f), Color(0xFFBFDBFE).copy(alpha = 0.88f), scratch1)
            }
        }
        "sage_garden" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFF163A28), Color(0xFF1D4B34), Color(0xFF0F261A)))
            val stemStroke = Stroke((2.2f * s).coerceAtLeast(0.8f), cap = StrokeCap.Round)
            val veinStroke = (1f * s).coerceAtLeast(0.5f)
            val motes = listOf(0.28f to 0.62f, 0.54f to 0.36f, 0.72f to 0.24f, 0.40f to 0.78f)
            val moteR = (3.0f * s).coerceAtLeast(1.0f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                val beamR = maxOf(w * (0.66f + 0.10f * wave), 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF86EFAC).copy(alpha = 0.22f + 0.08f * fastWave), Color.Transparent),
                        center = Offset(w * 0.15f, h * 0.12f), radius = beamR
                    ),
                    radius = beamR, center = Offset(w * 0.15f, h * 0.12f)
                )
                fun drawSageStem(sx: Float, sy: Float, ex: Float, ey: Float, cx: Float, cy: Float, flip: Float) {
                    val swayOffset = wave * 16f * s * flip
                    scratch1.reset()
                    scratch1.moveTo(sx, sy)
                    scratch1.quadraticBezierTo(cx, cy, ex + swayOffset, ey)
                    drawPath(scratch1, Color(0xFF8CE5B0).copy(alpha = 0.44f), style = stemStroke)
                    val leafFill = Color(0xFF6EE7B7).copy(alpha = 0.28f)
                    val veinColor = Color(0xFFA7F3D0).copy(alpha = 0.32f)
                    for (i in 1..6) {
                        val t = i / 7f
                        val omt = 1f - t
                        val px = omt * omt * sx + 2f * omt * t * cx + t * t * (ex + swayOffset)
                        val py = omt * omt * sy + 2f * omt * t * cy + t * t * ey
                        val leafSize = (22f - i * 1.8f) * s
                        for (sideIdx in 0..1) {
                            val sideAngle = if (sideIdx == 0) -42f else 42f
                            rotate(sideAngle * flip + 15f * flip + wave * 9f, Offset(px, py)) {
                                scratch2.reset()
                                scratch2.moveTo(px, py)
                                scratch2.cubicTo(px - leafSize * 0.45f, py - leafSize * 0.4f, px - leafSize * 0.35f, py - leafSize * 1.1f, px, py - leafSize * 1.3f)
                                scratch2.cubicTo(px + leafSize * 0.35f, py - leafSize * 1.1f, px + leafSize * 0.45f, py - leafSize * 0.4f, px, py)
                                scratch2.close()
                                drawPath(scratch2, leafFill)
                                drawLine(veinColor, Offset(px, py), Offset(px, py - leafSize * 1.15f), veinStroke)
                            }
                        }
                    }
                }
                drawSageStem(w * 0.92f, h * 0.98f, w * 0.66f, h * 0.56f, w * 0.88f, h * 0.72f, 1f)
                drawSageStem(w * 0.06f, h * 0.04f, w * 0.28f, h * 0.34f, w * 0.10f, h * 0.22f, -1f)
                if (animActive) {
                    motes.forEachIndexed { idx, (mx, my) ->
                        val prog = (my - phase + idx * 0.22f + 2f) % 1f
                        val dx = sin((phase * 2f + idx * 0.4f) * twoPi) * 18f * s
                        val alpha = 0.60f * sin(prog * PI.toFloat()).coerceAtLeast(0f)
                        drawCircle(Color(0xFFD1FAE5).copy(alpha = alpha), moteR, Offset(w * mx + dx, h * prog))
                    }
                }
            }
        }
        "warm_cream" -> {
            val bgBrush = Brush.verticalGradient(listOf(Color(0xFFFDF2E9), Color(0xFFF7DFCB), Color(0xFFF2CFAF)))
            val sun = Offset(w * 0.76f, h * 0.74f)
            val sunDiscR = (26f * s).coerceAtLeast(5f)
            val hill1 = Path().apply {
                moveTo(0f, h * 0.84f); cubicTo(w * 0.30f, h * 0.74f, w * 0.62f, h * 0.88f, w, h * 0.78f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            val hill2 = Path().apply {
                moveTo(0f, h * 0.90f); cubicTo(w * 0.36f, h * 0.85f, w * 0.70f, h * 0.93f, w, h * 0.86f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            val stalks = listOf(0.08f to 0.74f, 0.14f to 0.70f, 0.20f to 0.76f)
            val stalkStroke = (1.8f * s).coerceAtLeast(0.7f)
            val petalR = (3.4f * s).coerceAtLeast(1f)
            val motes = listOf(0.38f to 0.22f, 0.64f to 0.38f, 0.82f to 0.28f, 0.46f to 0.56f)
            val moteR = (3.0f * s).coerceAtLeast(1.0f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)
                val sunR = maxOf(w * (0.40f + 0.09f * wave), 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFFFB27D).copy(alpha = 0.56f + 0.12f * fastWave), Color.Transparent),
                        center = sun, radius = sunR
                    ),
                    radius = sunR, center = sun
                )
                drawCircle(Color(0xFFFFD6A5).copy(alpha = 0.88f), sunDiscR, sun)
                drawPath(hill1, Color(0xFFD49A7A).copy(alpha = 0.34f))
                drawPath(hill2, Color(0xFFB37459).copy(alpha = 0.38f))

                val stalkColor = Color(0xFF6B7D5C).copy(alpha = 0.55f)
                val lav1 = Color(0xFF9067B8).copy(alpha = 0.58f)
                val lav2 = Color(0xFFA77ED0).copy(alpha = 0.58f)
                stalks.forEachIndexed { idx, (lx, topY) ->
                    val bx = w * lx
                    val sway = wave * 12f * s * (if (idx % 2 == 0) 1f else 0.8f)
                    drawLine(stalkColor, Offset(bx - 4f * s, h), Offset(bx + 3f * s + sway, h * topY), stalkStroke, StrokeCap.Round)
                    for (j in 0..5) {
                        val fy = h * topY + j * 8f * s
                        val fx = bx + 3f * s + sway * (1f - j / 6f) - j * 1f * s
                        drawCircle(lav1, petalR, Offset(fx - 2.5f * s, fy))
                        drawCircle(lav2, petalR, Offset(fx + 2.5f * s, fy + 2f * s))
                    }
                }
                if (animActive) {
                    motes.forEachIndexed { idx, (mx, my) ->
                        val prog = (my - phase + idx * 0.25f + 2f) % 1f
                        val dx = sin((phase * 2f + idx * 0.3f) * twoPi) * 16f * s
                        val alpha = 0.55f * sin(prog * PI.toFloat()).coerceAtLeast(0f)
                        drawCircle(Color(0xFFE79557).copy(alpha = alpha), moteR, Offset(w * mx + dx, h * prog))
                    }
                }
            }
        }
        "silk_sand" -> {
            val bgBrush = Brush.verticalGradient(
                listOf(Color(0xFFFAF7F2), Color(0xFFF2ECE2), Color(0xFFE7DFD3))
            )
            val archCenterX = w * 0.50f
            val archTopY = h * 0.10f
            val archR = w * 0.34f
            val archBottomY = h * 0.84f
            val archStroke = Stroke((2.2f * s).coerceAtLeast(0.8f))
            val archInnerStroke = Stroke((1.1f * s).coerceAtLeast(0.5f))

            val terraceY = h * 0.86f
            val vaseX = w * 0.84f
            val vaseY = terraceY + 4f * s
            val vasePath = Path().apply {
                moveTo(vaseX - 10f * s, vaseY - 34f * s)
                lineTo(vaseX + 10f * s, vaseY - 34f * s)
                cubicTo(vaseX + 20f * s, vaseY - 18f * s, vaseX + 18f * s, vaseY - 4f * s, vaseX + 12f * s, vaseY)
                lineTo(vaseX - 12f * s, vaseY)
                cubicTo(vaseX - 18f * s, vaseY - 4f * s, vaseX - 20f * s, vaseY - 18f * s, vaseX - 10f * s, vaseY - 34f * s)
                close()
            }

            val ringCenter = Offset(w * 0.22f, terraceY - 14f * s)
            val ringStroke = Stroke((1.6f * s).coerceAtLeast(0.6f))
            val silkRimStroke = Stroke((1.4f * s).coerceAtLeast(0.6f), cap = StrokeCap.Round)
            val dustMotes = listOf(
                0.16f to 0.24f, 0.32f to 0.42f, 0.48f to 0.20f, 0.62f to 0.54f,
                0.76f to 0.36f, 0.26f to 0.68f, 0.54f to 0.76f, 0.88f to 0.60f,
                0.40f to 0.30f, 0.68f to 0.18f
            )
            val moteR = (2.6f * s).coerceAtLeast(0.9f)

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val wave2 = if (animActive) cos(phase * twoPi) else 1f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)

                // Мягкое окно-арка галереи на дальнем плане
                drawArc(
                    color = Color(0xFFFFFFFF).copy(alpha = 0.58f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(archCenterX - archR, archTopY),
                    size = Size(archR * 2f, archR * 2f)
                )
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFFFFF).copy(alpha = 0.54f), Color(0xFFF2EAE0).copy(alpha = 0.32f)),
                        startY = archTopY + archR,
                        endY = archBottomY
                    ),
                    topLeft = Offset(archCenterX - archR, archTopY + archR),
                    size = Size(archR * 2f, archBottomY - (archTopY + archR))
                )
                drawArc(
                    color = Color(0xFFCBB8A1).copy(alpha = 0.52f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(archCenterX - archR, archTopY),
                    size = Size(archR * 2f, archR * 2f),
                    style = archStroke
                )
                drawArc(
                    color = Color(0xFFCBB8A1).copy(alpha = 0.32f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(archCenterX - archR * 0.90f, archTopY + archR * 0.10f),
                    size = Size(archR * 1.80f, archR * 1.80f),
                    style = archInnerStroke
                )
                drawLine(Color(0xFFCBB8A1).copy(alpha = 0.45f), Offset(archCenterX - archR, archTopY + archR), Offset(archCenterX - archR, archBottomY), (1.8f * s).coerceAtLeast(0.7f))
                drawLine(Color(0xFFCBB8A1).copy(alpha = 0.45f), Offset(archCenterX + archR, archTopY + archR), Offset(archCenterX + archR, archBottomY), (1.8f * s).coerceAtLeast(0.7f))

                // Солнечные лучи из арки
                for (rayIdx in 0..2) {
                    val rx = w * (0.24f + rayIdx * 0.18f) + wave * 14f * s
                    scratch1.reset()
                    scratch1.moveTo(rx, 0f)
                    scratch1.lineTo(rx + 46f * s, 0f)
                    scratch1.lineTo(rx + 140f * s, h * 0.86f)
                    scratch1.lineTo(rx + 42f * s, h * 0.86f)
                    scratch1.close()
                    drawPath(
                        scratch1,
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFFFFFFF).copy(alpha = 0.34f + 0.08f * (if (rayIdx % 2 == 0) fastWave else -fastWave)),
                                Color(0xFFF7EAD7).copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
                }

                // Многослойные шёлковые драпировки сверху слева и снизу
                val lift1 = wave * 14f * s
                val lift2 = wave2 * 11f * s
                scratch1.reset()
                scratch1.moveTo(0f, 0f)
                scratch1.lineTo(w * 0.44f, 0f)
                scratch1.cubicTo(w * 0.34f, h * 0.18f + lift1, w * 0.18f, h * 0.24f - lift2, 0f, h * 0.34f + lift1)
                scratch1.close()
                drawPath(scratch1, Brush.linearGradient(listOf(Color(0xFFFFFFFF).copy(alpha = 0.78f), Color(0xFFE7DAC9).copy(alpha = 0.56f))))
                drawPath(scratch1, Color(0xFFC7B096).copy(alpha = 0.45f), style = silkRimStroke)

                scratch2.reset()
                scratch2.moveTo(0f, 0f)
                scratch2.lineTo(w * 0.28f, 0f)
                scratch2.cubicTo(w * 0.22f, h * 0.14f - lift2, w * 0.10f, h * 0.18f + lift1, 0f, h * 0.24f)
                scratch2.close()
                drawPath(scratch2, Color(0xFFFAF6F0).copy(alpha = 0.72f))

                // Нижние 2 объёмные складки шёлка
                scratch1.reset()
                scratch1.moveTo(0f, h * 0.64f + lift1)
                scratch1.cubicTo(w * 0.28f, h * 0.54f - lift2, w * 0.64f, h * 0.74f + lift1, w, h * 0.60f - lift1)
                scratch1.lineTo(w, h)
                scratch1.lineTo(0f, h)
                scratch1.close()
                drawPath(
                    scratch1,
                    Brush.verticalGradient(listOf(Color(0xFFFFFFFF).copy(alpha = 0.56f), Color(0xFFE5DACB).copy(alpha = 0.48f)), startY = h * 0.54f, endY = h)
                )

                scratch2.reset()
                scratch2.moveTo(0f, h * 0.75f - lift2)
                scratch2.cubicTo(w * 0.34f, h * 0.66f + lift1, w * 0.72f, h * 0.83f - lift2, w, h * 0.71f + lift2)
                scratch2.lineTo(w, h)
                scratch2.lineTo(0f, h)
                scratch2.close()
                drawPath(
                    scratch2,
                    Brush.verticalGradient(listOf(Color(0xFFEAE0D3).copy(alpha = 0.62f), Color(0xFFD8CBB9).copy(alpha = 0.70f)), startY = h * 0.66f, endY = h)
                )
                scratch3.reset()
                scratch3.moveTo(0f, h * 0.75f - lift2)
                scratch3.cubicTo(w * 0.34f, h * 0.66f + lift1, w * 0.72f, h * 0.83f - lift2, w, h * 0.71f + lift2)
                drawPath(scratch3, Color(0xFFC2A98E).copy(alpha = 0.52f), style = silkRimStroke)

                // Подвесной жемчужно-хрустальный ловец света справа сверху
                val mobX = w * 0.82f
                rotate(wave * 4.5f, Offset(mobX, 0f)) {
                    val strStroke = (1.3f * s).coerceAtLeast(0.5f)
                    val strCol = Color(0xFFB39879).copy(alpha = 0.72f)
                    val p1 = Offset(mobX, h * 0.14f)
                    val p2 = Offset(mobX - 16f * s, h * 0.21f)
                    val p3 = Offset(mobX + 14f * s, h * 0.24f)
                    val cryst = Offset(mobX, h * 0.31f)
                    drawLine(strCol, Offset(mobX, 0f), p1, strStroke)
                    drawLine(strCol, p1, p2, strStroke)
                    drawLine(strCol, p1, p3, strStroke)
                    drawLine(strCol, p1, cryst, strStroke)

                    val haloR = maxOf(42f * s, 1f)
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color(0xFFFFFFFF).copy(alpha = 0.72f + 0.14f * fastWave), Color(0xFFF3DFC1).copy(alpha = 0.30f), Color.Transparent),
                            center = cryst,
                            radius = haloR
                        ),
                        radius = haloR,
                        center = cryst
                    )

                    listOf(p1 to 6.5f * s, p2 to 5.2f * s, p3 to 4.8f * s).forEach { (pt, pr) ->
                        drawCircle(Color(0xFFC9B49B).copy(alpha = 0.35f), pr * 1.15f, Offset(pt.x + 1.5f * s, pt.y + 2f * s))
                        drawCircle(Color.White, pr, pt)
                        drawCircle(Color(0xFFFDE68A).copy(alpha = 0.65f), pr * 0.35f, Offset(pt.x - pr * 0.28f, pt.y - pr * 0.28f))
                    }

                    scratch1.reset()
                    scratch1.moveTo(cryst.x, cryst.y - 12f * s)
                    scratch1.lineTo(cryst.x + 8f * s, cryst.y)
                    scratch1.lineTo(cryst.x, cryst.y + 14f * s)
                    scratch1.lineTo(cryst.x - 8f * s, cryst.y)
                    scratch1.close()
                    drawPath(scratch1, Color.White.copy(alpha = 0.92f))
                    drawPath(scratch1, Color(0xFFB89E7E).copy(alpha = 0.75f), style = Stroke((1.1f * s).coerceAtLeast(0.45f)))
                }

                // Мраморная полка внизу + ваза с пампасной травой + стопка книг и кольца
                drawRect(
                    Brush.verticalGradient(listOf(Color(0xFFDCD0C1).copy(alpha = 0.85f), Color(0xFFC9BBA8).copy(alpha = 0.92f)), startY = terraceY, endY = h),
                    topLeft = Offset(0f, terraceY),
                    size = Size(w, h - terraceY)
                )
                drawLine(Color.White.copy(alpha = 0.75f), Offset(0f, terraceY), Offset(w, terraceY), (1.5f * s).coerceAtLeast(0.6f))

                // 2 светлые книги слева
                drawRoundRect(Color(0xFFD6C7B5), topLeft = Offset(w * 0.05f, terraceY - 10f * s), size = Size(64f * s, 11f * s), cornerRadius = CornerRadius(3f * s))
                drawRoundRect(Color(0xFFF6F2EC), topLeft = Offset(w * 0.08f, terraceY - 19f * s), size = Size(52f * s, 9f * s), cornerRadius = CornerRadius(3f * s))
                drawCircle(Color(0xFFB89E7E).copy(alpha = 0.65f), (16f * s).coerceAtLeast(4f), ringCenter, style = ringStroke)
                drawCircle(Color(0xFFB89E7E).copy(alpha = 0.45f), (11f * s).coerceAtLeast(3f), Offset(ringCenter.x + 12f * s, ringCenter.y + 3f * s), style = ringStroke)

                // Ваза и 3 пушистые ветви пампасной травы справа
                listOf(-18f to 98f, -4f to 114f, 12f to 92f).forEachIndexed { idx, (ang, lenDp) ->
                    val sway = wave * (7f + idx * 2f)
                    val rad = (-90f + ang + sway) * (PI / 180.0).toFloat()
                    val stemLen = lenDp * s
                    val topX = vaseX + cos(rad) * stemLen
                    val topY = (vaseY - 32f * s) + sin(rad) * stemLen
                    drawLine(
                        Color(0xFF9E876D).copy(alpha = 0.72f),
                        Offset(vaseX, vaseY - 32f * s),
                        Offset(topX, topY),
                        (1.8f * s).coerceAtLeast(0.6f),
                        StrokeCap.Round
                    )
                    for (p in 0..5) {
                        val t = 0.58f + p * 0.08f
                        val px = vaseX + cos(rad) * (stemLen * t)
                        val py = (vaseY - 32f * s) + sin(rad) * (stemLen * t)
                        val plumeR = ((7.5f - p * 0.7f) * s).coerceAtLeast(2f)
                        drawCircle(Color(0xFFFBF7F0).copy(alpha = 0.85f), plumeR, Offset(px - 2f * s, py))
                        drawCircle(Color(0xFFE7DAC9).copy(alpha = 0.72f), plumeR * 0.88f, Offset(px + 2f * s, py + 1.5f * s))
                    }
                }
                drawPath(vasePath, Brush.horizontalGradient(listOf(Color(0xFFE8DFD3), Color(0xFFFDFBF7), Color(0xFFD5C6B5)), startX = vaseX - 20f * s, endX = vaseX + 20f * s))
                drawPath(vasePath, Color(0xFFB5A18A).copy(alpha = 0.55f), style = Stroke((1.2f * s).coerceAtLeast(0.5f)))

                // Парящие жемчужно-золотые пылинки
                dustMotes.forEachIndexed { idx, (mx, my) ->
                    val prog = if (animActive) (my - phase * 0.55f + idx * 0.14f + 2f) % 1f else my
                    val dx = if (animActive) sin((phase * 2f + idx * 0.35f) * twoPi) * 16f * s else 0f
                    val mAlpha = if (animActive) 0.60f * sin(prog * PI.toFloat()).coerceAtLeast(0.08f) else 0.45f
                    drawCircle(Color(0xFFB59876).copy(alpha = mAlpha), moteR, Offset(w * mx + dx, h * prog))
                }
            }
        }
        "white_jasmine" -> {
            val bgBrush = Brush.verticalGradient(
                listOf(Color(0xFFF2F7F3), Color(0xFFE4EDE7), Color(0xFFD8E5DC))
            )
            val trellisPts = ArrayList<Offset>().apply {
                val step = (46f * s).coerceAtLeast(12f)
                var gx = 0f
                while (gx < w + h * 0.5f) {
                    add(Offset(gx, 0f)); add(Offset(gx - h * 0.38f, h * 0.55f))
                    add(Offset(gx - h * 0.38f, 0f)); add(Offset(gx, h * 0.55f))
                    gx += step
                }
            }

            val branchTopRight = Path().apply {
                moveTo(w, h * 0.08f)
                cubicTo(w * 0.82f, h * 0.15f, w * 0.68f, h * 0.12f, w * 0.48f, h * 0.24f)
            }
            val twigTopRight = Path().apply {
                moveTo(w * 0.79f, h * 0.14f)
                quadraticBezierTo(w * 0.74f, h * 0.06f, w * 0.62f, h * 0.05f)
            }
            val branchTopLeft = Path().apply {
                moveTo(0f, h * 0.16f)
                cubicTo(w * 0.10f, h * 0.20f, w * 0.18f, h * 0.18f, w * 0.26f, h * 0.27f)
            }
            val branchBotLeft = Path().apply {
                moveTo(0f, h * 0.88f)
                cubicTo(w * 0.16f, h * 0.81f, w * 0.30f, h * 0.87f, w * 0.46f, h * 0.74f)
            }
            val branchBotRight = Path().apply {
                moveTo(w, h * 0.90f)
                cubicTo(w * 0.88f, h * 0.85f, w * 0.78f, h * 0.89f, w * 0.68f, h * 0.80f)
            }

            val branchStroke = Stroke((4.2f * s).coerceAtLeast(1.4f), cap = StrokeCap.Round)
            val twigStroke = Stroke((2.4f * s).coerceAtLeast(0.8f), cap = StrokeCap.Round)
            val stemColor = Color(0xFF476952).copy(alpha = 0.78f)
            val bgLeafCol = Color(0xFF7FA88D).copy(alpha = 0.26f)
            val leafDark = Color(0xFF538262).copy(alpha = 0.70f)
            val leafMid = Color(0xFF6B9B7B).copy(alpha = 0.68f)
            val leafLight = Color(0xFF88B897).copy(alpha = 0.62f)

            val driftingPetals = listOf(
                Triple(0.16f, 0.18f, 20f), Triple(0.38f, 0.32f, -32f),
                Triple(0.54f, 0.48f, 45f), Triple(0.78f, 0.38f, -18f),
                Triple(0.64f, 0.68f, 28f), Triple(0.86f, 0.58f, -40f),
                Triple(0.26f, 0.56f, 52f), Triple(0.48f, 0.84f, -24f),
                Triple(0.70f, 0.28f, 12f), Triple(0.14f, 0.70f, -48f)
            )
            val pollenMotes = listOf(
                0.24f to 0.30f, 0.52f to 0.22f, 0.68f to 0.44f,
                0.36f to 0.64f, 0.76f to 0.72f, 0.44f to 0.46f
            )
            val pollenR = (2.4f * s).coerceAtLeast(0.8f)

            fun DrawScope.drawLeaf(lx: Float, ly: Float, len: Float, angDeg: Float, col: Color, hasDew: Boolean = false) {
                rotate(angDeg, Offset(lx, ly)) {
                    scratch1.reset()
                    scratch1.moveTo(lx, ly)
                    scratch1.cubicTo(lx - len * 0.36f, ly - len * 0.35f, lx - len * 0.30f, ly - len * 0.90f, lx, ly - len)
                    scratch1.cubicTo(lx + len * 0.30f, ly - len * 0.90f, lx + len * 0.36f, ly - len * 0.35f, lx, ly)
                    scratch1.close()
                    drawPath(scratch1, col)
                    drawLine(
                        Color.White.copy(alpha = 0.32f),
                        Offset(lx, ly),
                        Offset(lx, ly - len * 0.86f),
                        (0.95f * s).coerceAtLeast(0.4f),
                        StrokeCap.Round
                    )
                    if (hasDew) {
                        drawCircle(Color.White.copy(alpha = 0.82f), (2.2f * s).coerceAtLeast(0.8f), Offset(lx + len * 0.10f, ly - len * 0.55f))
                    }
                }
            }

            fun DrawScope.drawTendril(tx: Float, ty: Float, flip: Float) {
                scratch1.reset()
                scratch1.moveTo(tx, ty)
                scratch1.cubicTo(tx + flip * 10f * s, ty + 8f * s, tx - flip * 6f * s, ty + 18f * s, tx + flip * 8f * s, ty + 24f * s)
                drawPath(scratch1, Color(0xFF5D8768).copy(alpha = 0.55f), style = Stroke((1.3f * s).coerceAtLeast(0.5f), cap = StrokeCap.Round))
            }

            onDrawBehind {
                val phase = phaseState.value
                val wave = if (animActive) sin(phase * twoPi) else 0f
                val wave2 = if (animActive) cos(phase * twoPi) else 1f
                val fastWave = if (animActive) sin(phase * twoPi * 2f) else 0f

                drawRect(bgBrush)

                // Пергола на дальнем плане
                if (trellisPts.isNotEmpty()) {
                    drawPoints(trellisPts, PointMode.Lines, Color(0xFF8AA896).copy(alpha = 0.14f), strokeWidth = (1.1f * s).coerceAtLeast(0.5f))
                }

                // Утренние солнечные лучи сверху слева
                val sunR = maxOf(w * (0.58f + 0.07f * wave), 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFFFFFFFF).copy(alpha = 0.90f),
                            Color(0xFFFEF9E7).copy(alpha = 0.42f + 0.08f * fastWave),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.24f, h * 0.14f),
                        radius = sunR
                    ),
                    radius = sunR,
                    center = Offset(w * 0.24f, h * 0.14f)
                )
                for (rIdx in 0..2) {
                    val rx = w * (0.14f + rIdx * 0.16f) + wave * 12f * s
                    scratch1.reset()
                    scratch1.moveTo(rx, 0f)
                    scratch1.lineTo(rx + 36f * s, 0f)
                    scratch1.lineTo(rx + 120f * s, h * 0.75f)
                    scratch1.lineTo(rx + 32f * s, h * 0.75f)
                    scratch1.close()
                    drawPath(scratch1, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)))
                }

                // Дальний размытый слой листвы и цветов для глубины
                drawLeaf(w * 0.74f, h * 0.22f, 34f * s, -155f, bgLeafCol)
                drawLeaf(w * 0.54f, h * 0.16f, 30f * s, -75f, bgLeafCol)
                drawLeaf(w * 0.88f, h * 0.24f, 32f * s, 165f, bgLeafCol)
                drawLeaf(w * 0.22f, h * 0.86f, 34f * s, 28f, bgLeafCol)
                drawLeaf(w * 0.40f, h * 0.82f, 28f * s, -36f, bgLeafCol)
                drawWhiteBlossom(w * 0.74f, h * 0.20f, 18f * s, s, 22f, alphaMul = 0.42f, scratch = scratch1)
                drawWhiteBlossom(w * 0.26f, h * 0.82f, 17f * s, s, -14f, alphaMul = 0.40f, scratch = scratch1)

                // Основные ветви и усики
                drawPath(branchTopRight, stemColor, style = branchStroke)
                drawPath(twigTopRight, stemColor, style = twigStroke)
                drawPath(branchTopLeft, stemColor, style = twigStroke)
                drawPath(branchBotLeft, stemColor, style = branchStroke)
                drawPath(branchBotRight, stemColor, style = twigStroke)
                drawTendril(w * 0.56f, h * 0.20f, 1f)
                drawTendril(w * 0.34f, h * 0.82f, -1f)

                val leafSway = wave * 6.5f
                // Верхняя правая пышная листва
                drawLeaf(w * 0.72f, h * 0.16f, 28f * s, -132f + leafSway, leafDark, hasDew = true)
                drawLeaf(w * 0.86f, h * 0.14f, 30f * s, 145f - leafSway, leafMid)
                drawLeaf(w * 0.62f, h * 0.20f, 24f * s, -52f + leafSway, leafLight)
                drawLeaf(w * 0.92f, h * 0.12f, 25f * s, 165f + leafSway, leafDark)
                drawLeaf(w * 0.52f, h * 0.23f, 22f * s, -110f - leafSway, leafMid, hasDew = true)
                drawLeaf(w * 0.66f, h * 0.07f, 20f * s, -72f + leafSway, leafLight)

                // Верхний левый кустик
                drawLeaf(w * 0.08f, h * 0.18f, 24f * s, 68f + leafSway, leafDark)
                drawLeaf(w * 0.18f, h * 0.20f, 22f * s, 128f - leafSway, leafLight)

                // Нижние левый и правый кусты
                drawLeaf(w * 0.12f, h * 0.84f, 29f * s, -34f + leafSway, leafDark, hasDew = true)
                drawLeaf(w * 0.26f, h * 0.83f, 26f * s, 50f - leafSway, leafMid)
                drawLeaf(w * 0.35f, h * 0.78f, 22f * s, -18f + leafSway, leafLight)
                drawLeaf(w * 0.44f, h * 0.75f, 19f * s, 32f + leafSway, leafMid)
                drawLeaf(w * 0.84f, h * 0.85f, 24f * s, -38f - leafSway, leafDark)
                drawLeaf(w * 0.72f, h * 0.82f, 20f * s, -65f + leafSway, leafLight)

                // Бутоны белых цветов
                drawWhiteBud(w * 0.49f, h * 0.23f, 15f * s, -58f + leafSway, s, scratch1)
                drawWhiteBud(w * 0.61f, h * 0.05f, 13f * s, -78f - leafSway, s, scratch1)
                drawWhiteBud(w * 0.27f, h * 0.27f, 13f * s, 128f + leafSway, s, scratch1)
                drawWhiteBud(w * 0.46f, h * 0.74f, 15f * s, 45f - leafSway, s, scratch1)
                drawWhiteBud(w * 0.68f, h * 0.80f, 14f * s, -48f + leafSway, s, scratch1)

                // 9 многослойных белых цветков разного размера
                drawWhiteBlossom(w * 0.84f, h * 0.14f, 25f * s, s, 10f + wave * 4f, scratch = scratch1)
                drawWhiteBlossom(w * 0.66f, h * 0.09f, 18f * s, s, -22f - wave * 3f, scratch = scratch1)
                drawWhiteBlossom(w * 0.58f, h * 0.21f, 21f * s, s, 32f + wave * 4f, scratch = scratch1)
                drawWhiteBlossom(w * 0.93f, h * 0.10f, 15f * s, s, -8f, scratch = scratch1)
                drawWhiteBlossom(w * 0.14f, h * 0.18f, 17f * s, s, 26f + wave * 3f, scratch = scratch1)
                drawWhiteBlossom(w * 0.06f, h * 0.24f, 13f * s, s, -15f, scratch = scratch1)
                drawWhiteBlossom(w * 0.17f, h * 0.84f, 23f * s, s, 18f - wave * 4f, scratch = scratch1)
                drawWhiteBlossom(w * 0.36f, h * 0.79f, 17f * s, s, -15f + wave * 3f, scratch = scratch1)
                drawWhiteBlossom(w * 0.81f, h * 0.85f, 19f * s, s, 40f - wave * 3f, scratch = scratch1)

                // 2 порхающие бело-золотые бабочки
                val bf1X = w * 0.36f + wave * 24f * s
                val bf1Y = h * 0.36f + wave2 * 12f * s
                val bf1Flap = if (animActive) sin(phase * twoPi * 6f) else 0.7f
                drawGardenButterfly(bf1X, bf1Y, 12f * s, -18f + wave * 12f, bf1Flap, s, scratch1)

                val bf2X = w * 0.78f - wave2 * 18f * s
                val bf2Y = h * 0.64f + wave * 14f * s
                val bf2Flap = if (animActive) cos(phase * twoPi * 6f) else 0.8f
                drawGardenButterfly(bf2X, bf2Y, 10f * s, 22f - wave2 * 10f, bf2Flap, s, scratch1)

                // Кружащиеся белые лепестки
                driftingPetals.forEachIndexed { idx, (px, py, rot) ->
                    val driftT = if (animActive) (py + phase * 0.85f + idx * 0.13f) % 1f else py
                    val swayX = if (animActive) sin((phase * 2f + idx * 0.28f) * twoPi) * 24f * s else 0f
                    val drawX = w * px + swayX
                    val drawY = h * driftT
                    val pAlpha = if (animActive) (0.92f * sin(driftT * PI.toFloat())).coerceAtLeast(0.10f) else 0.80f
                    rotate(rot + wave * 38f, Offset(drawX, drawY)) {
                        scratch2.reset()
                        scratch2.moveTo(drawX, drawY - 8.5f * s)
                        scratch2.cubicTo(drawX + 6.5f * s, drawY - 2f * s, drawX + 5.5f * s, drawY + 6.5f * s, drawX, drawY + 8.5f * s)
                        scratch2.cubicTo(drawX - 5.5f * s, drawY + 6.5f * s, drawX - 6.5f * s, drawY - 2f * s, drawX, drawY - 8.5f * s)
                        drawPath(scratch2, Color(0xFF6B8F78).copy(alpha = 0.16f * pAlpha))
                        drawPath(scratch2, Color.White.copy(alpha = pAlpha))
                    }
                }

                // Золотистая цветочная пыльца
                pollenMotes.forEachIndexed { idx, (mx, my) ->
                    val prog = if (animActive) (my - phase * 0.5f + idx * 0.18f + 2f) % 1f else my
                    val dx = if (animActive) sin((phase * 2f + idx * 0.4f) * twoPi) * 14f * s else 0f
                    val mAlpha = if (animActive) 0.65f * sin(prog * PI.toFloat()).coerceAtLeast(0.08f) else 0.50f
                    drawCircle(Color(0xFFEAB308).copy(alpha = mAlpha), pollenR, Offset(w * mx + dx, h * prog))
                }
            }
        }
        else -> {
            val bgCol = if (isMiniPreview) defaultSurface else defaultBg
            val motes = listOf(0.18f to 0.26f, 0.48f to 0.42f, 0.74f to 0.64f, 0.30f to 0.78f)
            val moteR = (2.8f * s).coerceAtLeast(1.0f)
            onDrawBehind {
                drawRect(bgCol)
                if (animActive && !isMiniPreview) {
                    val phase = phaseState.value
                    val wave = sin(phase * twoPi)
                    val fastWave = sin(phase * twoPi * 2f)
                    val glowR = maxOf(w * (0.55f + 0.08f * wave), 1f)
                    val center = Offset(w * (0.78f + 0.06f * wave), h * 0.20f)
                    drawCircle(
                        Brush.radialGradient(
                            listOf(accentCol.copy(alpha = 0.10f + 0.04f * fastWave), Color.Transparent),
                            center = center, radius = glowR
                        ),
                        radius = glowR, center = center
                    )
                    motes.forEachIndexed { idx, (mx, my) ->
                        val prog = (my - phase + idx * 0.22f + 2f) % 1f
                        val dx = sin((phase * 2f + idx * 0.4f) * twoPi) * 16f * s
                        val alpha = 0.28f * sin(prog * PI.toFloat()).coerceAtLeast(0f)
                        drawCircle(accentCol.copy(alpha = alpha), moteR, Offset(w * mx + dx, h * prog))
                    }
                }
            }
        }
    }
}