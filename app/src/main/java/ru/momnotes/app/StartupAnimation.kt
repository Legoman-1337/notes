package ru.momnotes.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

internal val StartupAnimationBackground = Color(0xFF0C100E)

private val KineticEase = CubicBezierEasing(0.18f, 0.95f, 0.30f, 1f)
private val WarpEase = CubicBezierEasing(0.45f, 0f, 0.15f, 1f)

@Composable
internal fun StartupAnimation(
    accent: Color,
    appTheme: NoteThemeSpec? = null,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val resolvedAppTheme = remember(appTheme) {
        appTheme ?: run {
            CustomThemeStore.ensureLoaded(context)
            NoteThemes.find(readAppSettings(context).appBackgroundTheme)
        }
    }

    val isDarkBg = resolvedAppTheme?.isDark ?: true
    val screenBg = resolvedAppTheme?.surfaceTint ?: StartupAnimationBackground
    val themePrimary = resolvedAppTheme?.accentColor ?: accent
    val isDarkAccent = remember(themePrimary, isDarkBg) {
        (0.2126f * themePrimary.red + 0.7152f * themePrimary.green + 0.0722f * themePrimary.blue) < 0.14f
    }
    val glowPrimary = remember(themePrimary, isDarkAccent, isDarkBg) {
        when {
            isDarkBg && isDarkAccent -> mixColors(themePrimary, Color.White, 0.56f)
            !isDarkBg && !isDarkAccent -> mixColors(themePrimary, Color.Black, 0.18f)
            else -> themePrimary
        }
    }
    val neonSecondary = remember(glowPrimary, isDarkBg) {
        if (isDarkBg) mixColors(glowPrimary, Color(0xFFD946EF), 0.55f)
        else mixColors(glowPrimary, Color(0xFF6366F1), 0.45f)
    }
    val warmGold = remember(glowPrimary, isDarkBg) {
        if (isDarkBg) Color(0xFFFFC15E) else mixColors(glowPrimary, Color(0xFFD97706), 0.65f)
    }
    val titleMainColor = resolvedAppTheme?.textColor ?: Color(0xFFF3F5FA)

    val starPalette = remember(warmGold, glowPrimary, neonSecondary) {
        listOf(
            warmGold,
            mixColors(warmGold, glowPrimary, 0.45f),
            glowPrimary,
            mixColors(glowPrimary, neonSecondary, 0.5f),
            neonSecondary
        )
    }
    val reusablePath = remember { Path() }
    val secondaryPath = remember { Path() }

    val starsPhase = remember { Animatable(0f) }
    val flyThrough = remember { Animatable(0f) }
    val rewindBurst = remember { Animatable(0f) }
    val logoReveal = remember { Animatable(0f) }
    val shimmerProgress = remember { Animatable(-0.5f) }
    val underlineProgress = remember { Animatable(0f) }
    val contentExit = remember { Animatable(0f) }
    val bgExit = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        starsPhase.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        flyThrough.animateTo(1f, tween(1650, easing = LinearEasing))
        rewindBurst.animateTo(1f, tween(360, easing = WarpEase))

        launch {
            logoReveal.animateTo(1f, spring(dampingRatio = 0.64f, stiffness = 250f))
        }
        launch {
            delay(110)
            shimmerProgress.animateTo(1.5f, tween(680, easing = FastOutSlowInEasing))
        }
        launch {
            delay(150)
            underlineProgress.animateTo(1f, tween(480, easing = KineticEase))
        }

        delay(1020)
        contentExit.animateTo(1f, tween(190, easing = FastOutSlowInEasing))
        bgExit.animateTo(1f, tween(190, easing = FastOutSlowInEasing))
        onFinished()
    }

    val contentAlpha = 1f - contentExit.value
    val contentScale = 1f - 0.05f * contentExit.value
    val bgAlpha = 1f - bgExit.value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = bgAlpha }
            .background(screenBg),
        contentAlignment = Alignment.Center
    ) {
        // Тему самого приложения проявляем плавно; анимацию темы включаем только после приземления логотипа
        if (resolvedAppTheme != null) {
            val lr = logoReveal.value
            val fly = flyThrough.value
            val themeBackdropAlpha = when {
                fly > 0f && lr <= 0f -> (sin(fly * PI).toFloat() * 0.22f).coerceIn(0f, 0.22f)
                lr > 0f -> (0.28f * lr).coerceIn(0f, 0.28f)
                else -> 0f
            } * contentAlpha
            if (themeBackdropAlpha > 0.01f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = themeBackdropAlpha }
                ) {
                    NoteThemeCanvas(
                        themeId = resolvedAppTheme.id,
                        animated = lr > 0.25f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = contentAlpha
                    scaleX = contentScale
                    scaleY = contentScale
                }
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val minDim = size.minDimension

            val sp = starsPhase.value
            val fly = flyThrough.value
            val rew = rewindBurst.value
            val lr = logoReveal.value

            // 1. 5 огней -> горизонтальная вспышка
            if (fly <= 0.04f) {
                val collapse = ((sp - 0.56f) / 0.44f).coerceIn(0f, 1f)
                val spread = minDim * 0.125f * (1f - collapse * 0.94f)
                val baseR = 10.dp.toPx() * (0.35f + 0.65f * (sp * 2.1f).coerceIn(0f, 1f)) * (1f - collapse * 0.45f)
                val starAlpha = (1f - fly * 22f).coerceIn(0f, 1f)

                for (idx in starPalette.indices) {
                    val col = starPalette[idx]
                    val sx = cx + (idx - 2) * spread
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(col.copy(alpha = 0.50f * starAlpha), Color.Transparent),
                            center = Offset(sx, cy),
                            radius = (baseR * 2.8f).coerceAtLeast(1f)
                        ),
                        radius = (baseR * 2.8f).coerceAtLeast(1f),
                        center = Offset(sx, cy)
                    )
                    drawStarShape(reusablePath, Offset(sx, cy), baseR, col.copy(alpha = starAlpha))
                }

                if (collapse > 0.32f) {
                    val streakP = ((collapse - 0.32f) / 0.68f).coerceIn(0f, 1f)
                    val halfW = minDim * (0.22f * (1f - streakP * 0.55f))
                    val flashCol = if (isDarkBg) Color.White else glowPrimary
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, flashCol.copy(alpha = 0.94f * starAlpha), Color.Transparent),
                            startX = cx - halfW,
                            endX = cx + halfW
                        ),
                        start = Offset(cx - halfW, cy),
                        end = Offset(cx + halfW, cy),
                        strokeWidth = (5.dp.toPx() * (1f - streakP * 0.4f)).coerceAtLeast(1.5f),
                        cap = StrokeCap.Round
                    )
                }
            }

            // 2. Детальный 6-слойный пролёт сквозь мир приложения
            if (fly > 0f && rew < 0.99f) {
                val warpFade = (1f - rew).coerceIn(0f, 1f)
                val pullBack = if (rew > 0f) (1f - rew).pow(2.1f) else 1f

                // Скоростные линии (warp streaks)
                val streakCount = 20
                for (i in 0 until streakCount) {
                    val angle = (i * (2.0 * PI / streakCount)) + fly * 0.45
                    val phase = (fly * 3.1f + i * 0.17f) % 1f
                    val r0 = minDim * (0.07f + phase * 0.44f) * pullBack
                    val r1 = minDim * (0.19f + phase * 0.78f) * pullBack
                    val lineAlpha = (sin(phase * PI).toFloat() * 0.38f * warpFade).coerceIn(0f, 1f)
                    val col = when (i % 3) {
                        0 -> glowPrimary
                        1 -> neonSecondary
                        else -> warmGold
                    }
                    drawLine(
                        color = col.copy(alpha = lineAlpha),
                        start = Offset(cx + (cos(angle) * r0).toFloat(), cy + (sin(angle) * r0).toFloat()),
                        end = Offset(cx + (cos(angle) * r1).toFloat(), cy + (sin(angle) * r1).toFloat()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // СЛОЙ 1: Ночной город, горы и луна
                drawScenePortal(
                    progress = (fly - 0.00f) / 0.34f,
                    pullBack = pullBack,
                    masterAlpha = warpFade,
                    rotationDeg = -4.5f * fly
                ) { a ->
                    val frameW = minDim * 0.68f
                    val frameH = minDim * 0.54f
                    drawRoundRect(
                        color = glowPrimary.copy(alpha = 0.28f * a),
                        topLeft = Offset(cx - frameW / 2f, cy - frameH / 2f),
                        size = Size(frameW, frameH),
                        cornerRadius = CornerRadius(24.dp.toPx()),
                        style = Stroke(width = 2.6.dp.toPx())
                    )
                    drawCircle(warmGold.copy(alpha = 0.85f * a), 14.dp.toPx(), Offset(cx + frameW * 0.24f, cy - frameH * 0.22f))
                    drawCircle(screenBg, 11.5.dp.toPx(), Offset(cx + frameW * 0.265f, cy - frameH * 0.235f))

                    reusablePath.rewind()
                    reusablePath.moveTo(cx - frameW * 0.46f, cy + frameH * 0.34f)
                    reusablePath.lineTo(cx - frameW * 0.24f, cy + frameH * 0.06f)
                    reusablePath.lineTo(cx - frameW * 0.04f, cy + frameH * 0.22f)
                    reusablePath.lineTo(cx + frameW * 0.16f, cy - frameH * 0.02f)
                    reusablePath.lineTo(cx + frameW * 0.46f, cy + frameH * 0.34f)
                    reusablePath.close()
                    drawPath(reusablePath, glowPrimary.copy(alpha = 0.24f * a))
                    drawPath(reusablePath, glowPrimary.copy(alpha = 0.72f * a), style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round))

                    val bLeft = cx - frameW * 0.36f
                    val bTop = cy - frameH * 0.06f
                    drawRect(neonSecondary.copy(alpha = 0.20f * a), Offset(bLeft, bTop), Size(28.dp.toPx(), frameH * 0.40f))
                    for (wy in 0..4) {
                        for (wx in 0..1) {
                            drawRect(
                                warmGold.copy(alpha = 0.80f * a),
                                Offset(bLeft + 6.dp.toPx() + wx * 11.dp.toPx(), bTop + 8.dp.toPx() + wy * 12.dp.toPx()),
                                Size(5.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                }

                // СЛОЙ 2: Галерейная арка и ботанические ветки с цветками
                drawScenePortal(
                    progress = (fly - 0.12f) / 0.36f,
                    pullBack = pullBack,
                    masterAlpha = warpFade,
                    rotationDeg = 4f * fly
                ) { a ->
                    val archW = minDim * 0.52f
                    val archH = minDim * 0.66f
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(warmGold.copy(alpha = 0.85f * a), glowPrimary.copy(alpha = 0.85f * a))),
                        topLeft = Offset(cx - archW / 2f, cy - archH / 2f),
                        size = Size(archW, archH),
                        cornerRadius = CornerRadius(archW / 2f),
                        style = Stroke(width = 4.dp.toPx())
                    )
                    for (dirIdx in 0..1) {
                        val dir = if (dirIdx == 0) -1f else 1f
                        reusablePath.rewind()
                        reusablePath.moveTo(cx + dir * archW * 0.54f, cy + archH * 0.22f)
                        reusablePath.quadraticBezierTo(cx + dir * archW * 0.34f, cy - archH * 0.04f, cx + dir * archW * 0.18f, cy - archH * 0.22f)
                        drawPath(reusablePath, glowPrimary.copy(alpha = 0.82f * a), style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
                        for (leafIdx in 0..2) {
                            val ox = if (leafIdx == 0) 0.38f else if (leafIdx == 1) 0.28f else 0.20f
                            val oy = if (leafIdx == 0) 0.06f else if (leafIdx == 1) -0.08f else -0.20f
                            val lx = cx + dir * archW * ox
                            val ly = cy + archH * oy
                            drawOval(
                                color = (if (leafIdx % 2 == 0) glowPrimary else neonSecondary).copy(alpha = 0.45f * a),
                                topLeft = Offset(lx - 11.dp.toPx(), ly - 6.dp.toPx()),
                                size = Size(22.dp.toPx(), 12.dp.toPx())
                            )
                            drawCircle(warmGold.copy(alpha = 0.85f * a), 4.dp.toPx(), Offset(lx, ly))
                        }
                    }
                }

                // СЛОЙ 3: Ночной пруд, водные круги, лотос и силуэты двух Кои
                drawScenePortal(
                    progress = (fly - 0.26f) / 0.36f,
                    pullBack = pullBack,
                    masterAlpha = warpFade,
                    rotationDeg = -3.5f * fly
                ) { a ->
                    val ringR = minDim * 0.24f
                    drawCircle(glowPrimary.copy(alpha = 0.24f * a), ringR, Offset(cx, cy), style = Stroke(2.dp.toPx()))
                    drawCircle(glowPrimary.copy(alpha = 0.46f * a), ringR * 0.68f, Offset(cx, cy), style = Stroke(2.4.dp.toPx()))
                    // Цветок лотоса в центре-снизу
                    for (pIdx in -2..2) {
                        rotate(degrees = pIdx * 24f, pivot = Offset(cx, cy + ringR * 0.25f)) {
                            drawOval(
                                color = neonSecondary.copy(alpha = 0.55f * a),
                                topLeft = Offset(cx - 7.dp.toPx(), cy + ringR * 0.25f - 22.dp.toPx()),
                                size = Size(14.dp.toPx(), 24.dp.toPx())
                            )
                        }
                    }
                    // Пара изогнутых рыбок Кои по кругу
                    for (kIdx in 0..1) {
                        val kAng = kIdx * 180f + fly * 120f
                        rotate(degrees = kAng, pivot = Offset(cx, cy)) {
                            reusablePath.rewind()
                            val fx = cx + ringR * 0.48f
                            val fy = cy
                            reusablePath.moveTo(fx, fy - 14.dp.toPx())
                            reusablePath.cubicTo(fx + 10.dp.toPx(), fy - 4.dp.toPx(), fx + 6.dp.toPx(), fy + 10.dp.toPx(), fx - 4.dp.toPx(), fy + 16.dp.toPx())
                            reusablePath.cubicTo(fx - 8.dp.toPx(), fy + 4.dp.toPx(), fx - 6.dp.toPx(), fy - 8.dp.toPx(), fx, fy - 14.dp.toPx())
                            reusablePath.close()
                            drawPath(reusablePath, (if (kIdx == 0) warmGold else glowPrimary).copy(alpha = 0.85f * a))
                        }
                    }
                }

                // СЛОЙ 4: Разворот блокнота со строками и чек-листом
                drawScenePortal(
                    progress = (fly - 0.42f) / 0.36f,
                    pullBack = pullBack,
                    masterAlpha = warpFade,
                    rotationDeg = 3.5f * fly
                ) { a ->
                    val pageW = minDim * 0.48f
                    val pageH = minDim * 0.34f
                    drawRoundRect(
                        color = glowPrimary.copy(alpha = 0.16f * a),
                        topLeft = Offset(cx - pageW / 2f, cy - pageH / 2f),
                        size = Size(pageW, pageH),
                        cornerRadius = CornerRadius(14.dp.toPx())
                    )
                    drawRoundRect(
                        color = glowPrimary.copy(alpha = 0.82f * a),
                        topLeft = Offset(cx - pageW / 2f, cy - pageH / 2f),
                        size = Size(pageW, pageH),
                        cornerRadius = CornerRadius(14.dp.toPx()),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawLine(glowPrimary.copy(alpha = 0.55f * a), Offset(cx, cy - pageH * 0.46f), Offset(cx, cy + pageH * 0.46f), 2.dp.toPx())
                    for (r in 0..3) {
                        val ry = cy - pageH * 0.24f + r * pageH * 0.16f
                        drawRoundRect(
                            color = warmGold.copy(alpha = 0.85f * a),
                            topLeft = Offset(cx - pageW * 0.38f, ry - 4.dp.toPx()),
                            size = Size(8.dp.toPx(), 8.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                        drawLine(glowPrimary.copy(alpha = 0.72f * a), Offset(cx - pageW * 0.26f, ry), Offset(cx - pageW * 0.08f, ry), 2.2.dp.toPx(), StrokeCap.Round)
                        drawLine(neonSecondary.copy(alpha = 0.70f * a), Offset(cx + pageW * 0.08f, ry), Offset(cx + pageW * 0.38f, ry), 2.2.dp.toPx(), StrokeCap.Round)
                    }
                }

                // СЛОЙ 5: Золотая астролябия и созвездия
                drawScenePortal(
                    progress = (fly - 0.58f) / 0.34f,
                    pullBack = pullBack,
                    masterAlpha = warpFade,
                    rotationDeg = 22f * fly
                ) { a ->
                    val rOuter = minDim * 0.26f
                    drawCircle(
                        brush = Brush.sweepGradient(listOf(warmGold, glowPrimary, neonSecondary, warmGold), Offset(cx, cy)),
                        radius = rOuter,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.8.dp.toPx())
                    )
                    drawCircle(warmGold.copy(alpha = 0.65f * a), rOuter * 0.70f, Offset(cx, cy), style = Stroke(width = 1.6.dp.toPx()))
                    for (t in 0 until 12) {
                        val ang = t * (PI / 6.0)
                        val p0 = Offset(cx + (cos(ang) * rOuter * 0.82f).toFloat(), cy + (sin(ang) * rOuter * 0.82f).toFloat())
                        val p1 = Offset(cx + (cos(ang) * rOuter * 0.98f).toFloat(), cy + (sin(ang) * rOuter * 0.98f).toFloat())
                        drawLine(warmGold.copy(alpha = 0.85f * a), p0, p1, 2.dp.toPx(), StrokeCap.Round)
                    }
                }

                // СЛОЙ 6: Перьевой росчерк + финальный сквиркл-портал
                drawScenePortal(
                    progress = (fly - 0.74f) / 0.28f,
                    pullBack = pullBack,
                    masterAlpha = warpFade,
                    rotationDeg = -2f * fly
                ) { a ->
                    val s = minDim * 0.38f
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(glowPrimary.copy(alpha = 0.9f * a), neonSecondary.copy(alpha = 0.9f * a))),
                        topLeft = Offset(cx - s / 2f, cy - s / 2f),
                        size = Size(s, s),
                        cornerRadius = CornerRadius(32.dp.toPx()),
                        style = Stroke(width = 3.5.dp.toPx())
                    )
                    secondaryPath.rewind()
                    secondaryPath.moveTo(cx - s * 0.34f, cy + s * 0.16f)
                    secondaryPath.cubicTo(cx - s * 0.10f, cy - s * 0.26f, cx + s * 0.12f, cy + s * 0.26f, cx + s * 0.36f, cy - s * 0.14f)
                    drawPath(secondaryPath, warmGold.copy(alpha = 0.88f * a), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                }
            }

            // 3. Центральная вспышка-искра
            if (rew > 0.35f && lr < 0.75f) {
                val sparkP = if (lr <= 0f) ((rew - 0.35f) / 0.65f).coerceIn(0f, 1f)
                else (1f - lr / 0.75f).coerceIn(0f, 1f)
                val sparkR = 14.dp.toPx() * sparkP + 4.dp.toPx()
                val sparkCore = if (isDarkBg) Color.White else glowPrimary
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(sparkCore, glowPrimary.copy(alpha = 0.72f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = (sparkR * 3.6f).coerceAtLeast(1f)
                    ),
                    radius = (sparkR * 3.6f).coerceAtLeast(1f),
                    center = Offset(cx, cy)
                )
                drawStarShape(reusablePath, Offset(cx, cy), sparkR * 1.25f, sparkCore.copy(alpha = sparkP))
            }

            // 4. Неоновый ореол за финальной иконкой
            if (lr > 0.01f) {
                val gAlpha = lr.coerceIn(0f, 1f)
                val gRad = minDim * 0.54f * (0.5f + 0.5f * gAlpha)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            glowPrimary.copy(alpha = 0.28f * gAlpha),
                            neonSecondary.copy(alpha = 0.14f * gAlpha),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy - 22.dp.toPx()),
                        radius = gRad.coerceAtLeast(1f)
                    ),
                    radius = gRad.coerceAtLeast(1f),
                    center = Offset(cx, cy - 22.dp.toPx())
                )
            }
        }

        val lr = logoReveal.value
        if (lr > 0.01f) {
            val iconScale = (0.35f + 0.65f * lr).coerceAtLeast(0.01f)
            val iconAlpha = lr.coerceIn(0f, 1f) * contentAlpha
            val iconShape = RoundedCornerShape(24.dp)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = iconAlpha
                    scaleX = contentScale
                    scaleY = contentScale
                }
            ) {
                AppLauncherIconArtwork(
                    accent = accent,
                    shape = iconShape,
                    showShimmer = true,
                    shimmerSweep = shimmerProgress.value,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                        .size(84.dp)
                        .shadow(
                            elevation = 22.dp,
                            shape = iconShape,
                            ambientColor = glowPrimary,
                            spotColor = neonSecondary
                        )
                )

                Spacer(Modifier.height(20.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        val tp = ((lr - 0.14f) / 0.86f).coerceIn(0f, 1f)
                        alpha = tp
                        translationY = (1f - tp) * 14.dp.toPx()
                    }
                ) {
                    Text(
                        text = "Удобные",
                        color = titleMainColor,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "заметки",
                        color = glowPrimary,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val lineW = size.width * underlineProgress.value
                            if (lineW > 1f) {
                                val startX = (size.width - lineW) / 2f
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color.Transparent, glowPrimary, neonSecondary, Color.Transparent),
                                        startX = startX,
                                        endX = startX + lineW
                                    ),
                                    start = Offset(startX, size.height / 2f),
                                    end = Offset(startX + lineW, size.height / 2f),
                                    strokeWidth = size.height,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private inline fun DrawScope.drawScenePortal(
    progress: Float,
    pullBack: Float,
    masterAlpha: Float,
    rotationDeg: Float,
    crossinline content: DrawScope.(alpha: Float) -> Unit
) {
    if (progress <= 0f || progress >= 1.05f) return
    val p = progress.coerceIn(0f, 1f)
    val layerScale = (0.15f + p.pow(1.9f) * 3.25f) * pullBack
    val layerAlpha = (sin(p * PI).toFloat() * 1.15f).coerceIn(0f, 1f) * masterAlpha
    if (layerScale <= 0.02f || layerAlpha <= 0.01f) return
    val pivot = Offset(size.width / 2f, size.height / 2f)
    rotate(degrees = rotationDeg, pivot = pivot) {
        scale(scale = layerScale, pivot = pivot) {
            content(layerAlpha)
        }
    }
}

private fun DrawScope.drawStarShape(path: Path, center: Offset, radius: Float, color: Color) {
    path.rewind()
    val inner = radius * 0.36f
    for (i in 0 until 8) {
        val r = if (i % 2 == 0) radius else inner
        val a = i * (PI / 4.0) - PI / 2.0
        val x = center.x + (cos(a) * r).toFloat()
        val y = center.y + (sin(a) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}