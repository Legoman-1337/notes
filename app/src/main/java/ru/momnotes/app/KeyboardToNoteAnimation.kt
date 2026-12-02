package ru.momnotes.app

import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Контроллер и слой анимации «клавиатура → заметки» (KeyboardToNoteAnimation).
 *
 * Сам перелёт буквы остаётся быстрым (~460 мс), чтобы не мешать набору,
 * а визуальные эффекты (вспышка клавиши, шлейф, ореол, кольца и искорки приземления)
 * длятся дольше (~1.15 с) и выглядят мягко и выразительно.
 */
internal data class FlyingKeyParticle(
    val id: Long,
    val glyph: String,
    val start: Offset,
    val control: Offset,
    val end: Offset,
    val createdAtNanos: Long,
    val flightDurationNanos: Long,
    val totalLifeNanos: Long,
    val initialRotationDeg: Float,
    val accentColor: Color,
    val textColor: Color,
    val showKeycap: Boolean,
    val sparkAnglesRad: List<Float>
)

internal class KeyboardToNoteController {
    internal val particles = mutableStateListOf<FlyingKeyParticle>()
    private var nextId = 1L

    private var overlayOriginInWindow: Offset = Offset.Zero
    private var overlaySize: IntSize = IntSize.Zero
    var isSoftKeyboardVisible: Boolean = false

    fun updateOverlayCoordinates(coordinates: LayoutCoordinates) {
        if (!coordinates.isAttached) return
        overlayOriginInWindow = coordinates.positionInWindow()
        overlaySize = coordinates.size
    }

    fun emitText(
        inserted: String,
        targetInWindow: Offset,
        accentColor: Color,
        textColor: Color,
        forceRandomOrigin: Boolean = false
    ) {
        if (overlaySize.width <= 0 || overlaySize.height <= 0) return
        val visible = inserted.filter { !it.isWhitespace() }
        if (visible.isEmpty()) return

        val charsToEmit = when {
            visible.length <= 3 -> visible.toList()
            else -> listOf(visible.first(), visible.last())
        }

        val baseLocalTarget = Offset(
            x = (targetInWindow.x - overlayOriginInWindow.x).coerceIn(16f, overlaySize.width - 16f),
            y = (targetInWindow.y - overlayOriginInWindow.y).coerceIn(16f, overlaySize.height - 16f)
        )

        val now = System.nanoTime()
        charsToEmit.forEachIndexed { index, ch ->
            val target = Offset(
                x = (baseLocalTarget.x + index * 10f).coerceIn(16f, overlaySize.width - 16f),
                y = baseLocalTarget.y
            )
            val useRandom = forceRandomOrigin || !isSoftKeyboardVisible
            val start = resolveStartPosition(ch, useRandom)
            val midX = (start.x + target.x) * 0.5f
            val arcLift = (overlaySize.height * 0.16f).coerceIn(56f, 168f)
            val horizontalSway = (target.x - start.x) * 0.18f
            val control = Offset(
                x = (midX - horizontalSway).coerceIn(12f, overlaySize.width - 12f),
                y = (minOf(start.y, target.y) - arcLift).coerceAtLeast(16f)
            )

            if (particles.size >= 36) {
                particles.removeAt(0)
            }
            val baseAngle = Random.nextFloat() * 2f * PI.toFloat()
            val sparks = List(5) { s -> baseAngle + s * (2f * PI.toFloat() / 5f) + (Random.nextFloat() - 0.5f) * 0.35f }
            particles.add(
                FlyingKeyParticle(
                    id = nextId++,
                    glyph = ch.toString(),
                    start = start,
                    control = control,
                    end = target,
                    createdAtNanos = now + index * 38_000_000L,
                    flightDurationNanos = 460_000_000L,
                    totalLifeNanos = 1_150_000_000L,
                    initialRotationDeg = Random.nextFloat() * 22f - 11f,
                    accentColor = accentColor,
                    textColor = textColor,
                    showKeycap = !useRandom,
                    sparkAnglesRad = sparks
                )
            )
        }
    }

    private fun resolveStartPosition(ch: Char, useRandomOrigin: Boolean): Offset {
        val w = overlaySize.width.toFloat()
        val h = overlaySize.height.toFloat()

        if (useRandomOrigin) {
            val rx = w * (0.12f + Random.nextFloat() * 0.76f)
            val ry = h * (0.80f + Random.nextFloat() * 0.15f)
            return Offset(rx, ry)
        }

        val mapped = KeyboardKeyMap.locate(ch)
        return if (mapped != null) {
            val (colFrac, rowIndex) = mapped
            val jitterX = (Random.nextFloat() - 0.5f) * (w * 0.014f)
            val x = (w * colFrac + jitterX).coerceIn(22f, w - 22f)
            val rowLift = when (rowIndex) {
                0 -> 28f
                1 -> 20f
                2 -> 13f
                else -> 7f
            }
            Offset(x, (h - rowLift).coerceAtLeast(24f))
        } else {
            Offset(
                x = w * (0.16f + Random.nextFloat() * 0.68f),
                y = (h - 14f).coerceAtLeast(24f)
            )
        }
    }
}

private object KeyboardKeyMap {
    private data class KeySpot(val col: Float, val row: Int)

    private val map: Map<Char, KeySpot> = buildMap {
        val ruRow0 = listOf('й', 'ц', 'у', 'к', 'е', 'н', 'г', 'ш', 'щ', 'з', 'х', 'ъ')
        ruRow0.forEachIndexed { i, c -> put(c, KeySpot(0.045f + i * 0.0825f, 0)) }
        put('ё', KeySpot(0.375f, 0))

        val ruRow1 = listOf('ф', 'ы', 'в', 'а', 'п', 'р', 'о', 'л', 'д', 'ж', 'э')
        ruRow1.forEachIndexed { i, c -> put(c, KeySpot(0.055f + i * 0.089f, 1)) }

        val ruRow2 = listOf('я', 'ч', 'с', 'м', 'и', 'т', 'ь', 'б', 'ю')
        ruRow2.forEachIndexed { i, c -> put(c, KeySpot(0.16f + i * 0.085f, 2)) }

        val enRow0 = listOf('q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p')
        enRow0.forEachIndexed { i, c -> put(c, KeySpot(0.05f + i * 0.10f, 0)) }

        val enRow1 = listOf('a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l')
        enRow1.forEachIndexed { i, c -> put(c, KeySpot(0.10f + i * 0.10f, 1)) }

        val enRow2 = listOf('z', 'x', 'c', 'v', 'b', 'n', 'm')
        enRow2.forEachIndexed { i, c -> put(c, KeySpot(0.20f + i * 0.10f, 2)) }

        val digits = listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '0')
        digits.forEachIndexed { i, c -> put(c, KeySpot(0.05f + i * 0.10f, 0)) }

        put(',', KeySpot(0.20f, 3))
        put('.', KeySpot(0.80f, 3))
        put('!', KeySpot(0.16f, 2))
        put('?', KeySpot(0.84f, 2))
        put('-', KeySpot(0.88f, 1))
        put(':', KeySpot(0.75f, 2))
        put(';', KeySpot(0.68f, 2))
        put('(', KeySpot(0.32f, 1))
        put(')', KeySpot(0.41f, 1))
        put('"', KeySpot(0.25f, 1))
        put('/', KeySpot(0.82f, 2))
        put('+', KeySpot(0.78f, 0))
        put('=', KeySpot(0.86f, 0))
        put('%', KeySpot(0.45f, 0))
    }

    fun locate(ch: Char): Pair<Float, Int>? {
        val spot = map[ch.lowercaseChar()] ?: return null
        return spot.col to spot.row
    }
}

@Composable
internal fun KeyboardToNoteOverlay(
    controller: KeyboardToNoteController,
    modifier: Modifier = Modifier
) {
    var frameNanos by remember { mutableLongStateOf(0L) }
    val hasParticles = controller.particles.isNotEmpty()

    LaunchedEffect(controller) {
        snapshotFlow { controller.particles.isNotEmpty() }
            .collectLatest { active ->
                if (!active) return@collectLatest
                while (controller.particles.isNotEmpty()) {
                    withFrameNanos { nanos ->
                        frameNanos = nanos
                        controller.particles.removeAll { p ->
                            nanos - p.createdAtNanos >= p.totalLifeNanos
                        }
                    }
                }
            }
    }

    if (!hasParticles) return

    val glyphPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val now = if (frameNanos == 0L) System.nanoTime() else frameNanos
        val keycapW = 30.dp.toPx()
        val keycapH = 36.dp.toPx()
        val keycapCorner = 10.dp.toPx()
        val baseTextPx = 23.dp.toPx()

        controller.particles.forEach { p ->
            val elapsed = now - p.createdAtNanos
            if (elapsed < 0L || elapsed > p.totalLifeNanos) return@forEach

            val flightRaw = (elapsed.toFloat() / p.flightDurationNanos.toFloat()).coerceIn(0f, 1f)
            val lifeRaw = (elapsed.toFloat() / p.totalLifeNanos.toFloat()).coerceIn(0f, 1f)
            val t = FastOutSlowInEasing.transform(flightRaw)
            val pos = quadBezier(p.start, p.control, p.end, t)

            // 1. Вспышка и мягкое затухание клавиши на старте (~520 мс)
            val startEffectRaw = (elapsed.toFloat() / 520_000_000f).coerceIn(0f, 1f)
            if (startEffectRaw < 1f) {
                val capAlpha = (1f - startEffectRaw) * (1f - startEffectRaw * 0.4f)
                val popY = p.start.y - startEffectRaw * 24.dp.toPx()
                if (p.showKeycap) {
                    drawRoundRect(
                        color = p.accentColor.copy(alpha = 0.28f * capAlpha),
                        topLeft = Offset(p.start.x - keycapW * 0.5f, popY - keycapH * 0.5f),
                        size = Size(keycapW, keycapH),
                        cornerRadius = CornerRadius(keycapCorner, keycapCorner)
                    )
                    drawRoundRect(
                        color = p.accentColor.copy(alpha = 0.65f * capAlpha),
                        topLeft = Offset(p.start.x - keycapW * 0.5f, popY - keycapH * 0.5f),
                        size = Size(keycapW, keycapH),
                        cornerRadius = CornerRadius(keycapCorner, keycapCorner),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = p.accentColor.copy(alpha = 0.34f * capAlpha),
                        radius = (10f + startEffectRaw * 44f).dp.toPx(),
                        center = p.start
                    )
                }
            }

            // 1.5. Мягкая светящаяся нить траектории
            val arcAlpha = (1f - ((lifeRaw - 0.15f) / 0.55f).coerceIn(0f, 1f)) * 0.16f
            if (arcAlpha > 0.01f) {
                val ribbon = Path().apply {
                    moveTo(p.start.x, p.start.y)
                    quadraticBezierTo(p.control.x, p.control.y, pos.x, pos.y)
                }
                drawPath(
                    path = ribbon,
                    color = p.accentColor.copy(alpha = arcAlpha),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 2. Удлинённый шлейф кометы
            val trailFade = (1f - ((lifeRaw - 0.25f) / 0.55f).coerceIn(0f, 1f))
            if (trailFade > 0.01f) {
                listOf(
                    0.06f to 0.34f,
                    0.13f to 0.24f,
                    0.21f to 0.16f,
                    0.30f to 0.09f
                ).forEachIndexed { idx, (lag, baseAlpha) ->
                    val lagElapsed = (elapsed.toFloat() - lag * p.flightDurationNanos).coerceAtLeast(0f)
                    val et = FastOutSlowInEasing.transform((lagElapsed / p.flightDurationNanos).coerceIn(0f, 1f))
                    if (elapsed > lag * p.flightDurationNanos && et < 0.995f) {
                        val echoPos = quadBezier(p.start, p.control, p.end, et)
                        drawCircle(
                            color = p.accentColor.copy(alpha = baseAlpha * trailFade),
                            radius = (5.5f - idx * 0.9f).dp.toPx(),
                            center = echoPos
                        )
                    }
                }
            }

            // 3. Летящий символ + светящееся гало
            val glyphFadeOut = if (flightRaw < 1f) {
                if (flightRaw < 0.10f) flightRaw / 0.10f else 1f
            } else {
                val postRaw = ((elapsed - p.flightDurationNanos).toFloat() / 280_000_000f).coerceIn(0f, 1f)
                (1f - postRaw) * (1f - postRaw)
            }

            if (glyphFadeOut > 0.01f) {
                val arcBoost = sin(flightRaw * PI.toFloat()) * 0.40f
                val settleScale = if (flightRaw < 1f) (1.16f + arcBoost - flightRaw * 0.18f) else (0.98f + (1f - glyphFadeOut) * 0.18f)

                drawCircle(
                    color = p.accentColor.copy(alpha = 0.24f * glyphFadeOut),
                    radius = 18.dp.toPx() * settleScale,
                    center = pos
                )

                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    native.save()
                    val rot = p.initialRotationDeg * (1f - t)
                    native.translate(pos.x, pos.y)
                    native.rotate(rot)
                    native.scale(settleScale, settleScale)

                    glyphPaint.textSize = baseTextPx
                    glyphPaint.color = p.textColor.copy(alpha = glyphFadeOut).toArgb()
                    val yOffset = -(glyphPaint.descent() + glyphPaint.ascent()) * 0.5f
                    native.drawText(p.glyph, 0f, yOffset, glyphPaint)
                    native.restore()
                }
            }

            // 4. Эффекты приземления в точке вставки
            val landStartNanos = (p.flightDurationNanos * 0.72f).toLong()
            if (elapsed > landStartNanos) {
                val landRaw = ((elapsed - landStartNanos).toFloat() / (p.totalLifeNanos - landStartNanos).toFloat()).coerceIn(0f, 1f)
                val landEase = FastOutSlowInEasing.transform(landRaw)
                val fade = (1f - landRaw) * (1f - landRaw * 0.25f)

                if (landRaw < 0.65f) {
                    val glowFade = 1f - (landRaw / 0.65f)
                    drawCircle(
                        color = p.accentColor.copy(alpha = 0.26f * glowFade),
                        radius = (8f + landEase * 18f).dp.toPx(),
                        center = p.end
                    )
                }

                drawCircle(
                    color = p.accentColor.copy(alpha = 0.65f * fade),
                    radius = (4f + landEase * 24f).dp.toPx(),
                    center = p.end,
                    style = Stroke(width = (2.0f - landRaw * 1.1f).coerceAtLeast(0.7f).dp.toPx())
                )

                if (landRaw > 0.14f) {
                    val secondRaw = ((landRaw - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    val secondEase = FastOutSlowInEasing.transform(secondRaw)
                    drawCircle(
                        color = p.accentColor.copy(alpha = 0.36f * (1f - secondRaw)),
                        radius = (5f + secondEase * 32f).dp.toPx(),
                        center = p.end,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }

                p.sparkAnglesRad.forEachIndexed { idx, angle ->
                    val dist = (5f + landEase * (22f + (idx % 2) * 8f)).dp.toPx()
                    val sx = p.end.x + cos(angle) * dist
                    val sy = p.end.y + sin(angle) * dist
                    val sparkSize = (3.4f - landRaw * 2.1f).coerceAtLeast(0.8f).dp.toPx()
                    val sparkColor = if (idx % 2 == 0) p.accentColor else p.textColor
                    drawSparkle(
                        center = Offset(sx, sy),
                        radius = sparkSize,
                        color = sparkColor.copy(alpha = 0.72f * fade)
                    )
                }
            }
        }
    }
}

private data class MiniKeyCap(
    val keyId: String,
    val label: String,
    val charValue: Char,
    val rect: Rect,
    val isAccentKey: Boolean = false
)

/**
 * Зацикленный живой мини-видео предпросмотр анимации «Клавиатура → заметки».
 * Работает как автономное 60fps-видео без видеофайлов, а также реагирует на нажатия по клавишам.
 */
@Composable
internal fun KeyboardToNoteMiniPreview(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val demoPhrases = remember {
        listOf("Заметки +", "Идея дня ✨", "Список дел!")
    }

    var typedText by remember { mutableStateOf("") }
    var phraseIdx by remember { mutableIntStateOf(0) }
    var manualPauseUntilMs by remember { mutableLongStateOf(0L) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    var rootPosInWindow by remember { mutableStateOf(Offset.Zero) }
    var textPosInWindow by remember { mutableStateOf(Offset.Zero) }
    var kbPosInWindow by remember { mutableStateOf(Offset.Zero) }
    var kbSize by remember { mutableStateOf(IntSize.Zero) }

    val particles = remember { mutableStateListOf<FlyingKeyParticle>() }
    val keyFlashUntil = remember { mutableStateMapOf<String, Long>() }
    var nextParticleId by remember { mutableLongStateOf(1L) }
    var frameNanos by remember { mutableLongStateOf(0L) }

    val keyCaps = remember(kbSize) {
        if (kbSize.width <= 0 || kbSize.height <= 0) emptyList()
        else buildMiniKeyCaps(kbSize.width.toFloat(), kbSize.height.toFloat())
    }

    fun currentCursorTargetLocal(): Offset {
        val layout = textLayoutResult
        val base = textPosInWindow - rootPosInWindow
        if (layout == null) {
            return Offset(base.x + 12f, base.y + 18f)
        }
        val safeIdx = typedText.length.coerceIn(0, layout.layoutInput.text.length)
        val rect = layout.getCursorRect(safeIdx)
        return Offset(
            x = base.x + rect.left + 3f,
            y = base.y + (rect.top + rect.bottom) * 0.5f
        )
    }

    fun launchCharFromKey(cap: MiniKeyCap, appendChar: Char) {
        val now = System.nanoTime()
        keyFlashUntil[cap.keyId] = now + 420_000_000L

        if (appendChar != ' ') {
            val kbOffset = kbPosInWindow - rootPosInWindow
            val start = Offset(
                x = kbOffset.x + cap.rect.center.x,
                y = kbOffset.y + cap.rect.center.y
            )
            val end = currentCursorTargetLocal()
            val midX = (start.x + end.x) * 0.5f
            val control = Offset(
                x = midX - (end.x - start.x) * 0.16f,
                y = (minOf(start.y, end.y) - 110f).coerceAtLeast(18f)
            )
            if (particles.size >= 20) particles.removeAt(0)
            val baseAngle = Random.nextFloat() * 2f * PI.toFloat()
            val sparks = List(5) { s -> baseAngle + s * (2f * PI.toFloat() / 5f) }
            particles.add(
                FlyingKeyParticle(
                    id = nextParticleId++,
                    glyph = appendChar.toString(),
                    start = start,
                    control = control,
                    end = end,
                    createdAtNanos = now,
                    flightDurationNanos = 420_000_000L,
                    totalLifeNanos = 980_000_000L,
                    initialRotationDeg = Random.nextFloat() * 18f - 9f,
                    accentColor = accentColor,
                    textColor = Color(0xFFFFF6E4),
                    showKeycap = true,
                    sparkAnglesRad = sparks
                )
            )
        }
    }

    // Непрерывное обновление кадров для частиц и вспышек клавиш
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { nanos ->
                frameNanos = nanos
                if (particles.isNotEmpty()) {
                    particles.removeAll { p -> nanos - p.createdAtNanos >= p.totalLifeNanos }
                }
                if (keyFlashUntil.isNotEmpty()) {
                    val expired = keyFlashUntil.filterValues { it <= nanos }.keys.toList()
                    expired.forEach { keyFlashUntil.remove(it) }
                }
            }
        }
    }

    // Автоматический цикл «печати» как мини-видео
    LaunchedEffect(Unit) {
        delay(350)
        while (true) {
            val phrase = demoPhrases[phraseIdx % demoPhrases.size]
            typedText = ""
            delay(280)
            for (ch in phrase) {
                while (SystemClock.uptimeMillis() < manualPauseUntilMs) {
                    delay(200)
                }
                val match = keyCaps.firstOrNull {
                    it.charValue.equals(ch, ignoreCase = true)
                } ?: keyCaps.firstOrNull()
                if (match != null) {
                    launchCharFromKey(match, ch)
                }
                delay(290)
                if (SystemClock.uptimeMillis() >= manualPauseUntilMs) {
                    typedText += ch
                }
                delay(120)
            }
            delay(1350)
            phraseIdx = (phraseIdx + 1) % demoPhrases.size
        }
    }

    val pulse = rememberInfiniteTransition(label = "mini-kb-cursor")
    val cursorAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "cursor-blink"
    )
    val recDotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "rec-dot"
    )

    val keyPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val flyPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(228.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF141210),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1E1913), Color(0xFF12100E))
                    )
                )
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) rootPosInWindow = coords.positionInWindow()
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Мини-окно заметки
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF211C16),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accentColor.copy(alpha = recDotAlpha))
                                )
                                Text(
                                    "Моя заметка",
                                    color = Color(0xFFAFA28E),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = accentColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    "Нажми клавишу",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    color = accentColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Text(
                                text = typedText.ifEmpty { " " },
                                color = Color(0xFFFFF7E8),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                onTextLayout = { textLayoutResult = it },
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    if (coords.isAttached) textPosInWindow = coords.positionInWindow()
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .size(width = 2.dp, height = 20.dp)
                                    .background(accentColor.copy(alpha = cursorAlpha), RoundedCornerShape(1.dp))
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Мини-клавиатура
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1A1714))
                        .onSizeChanged { kbSize = it }
                        .onGloballyPositioned { coords ->
                            if (coords.isAttached) kbPosInWindow = coords.positionInWindow()
                        }
                        .pointerInput(keyCaps) {
                            detectTapGestures { tap ->
                                val hit = keyCaps.firstOrNull { it.rect.contains(tap) } ?: return@detectTapGestures
                                manualPauseUntilMs = SystemClock.uptimeMillis() + 3600L
                                if (typedText.length >= 16) typedText = ""
                                launchCharFromKey(hit, hit.charValue)
                                typedText += hit.charValue
                            }
                        }
                ) {
                    val now = if (frameNanos == 0L) System.nanoTime() else frameNanos
                    val corner = 5.dp.toPx()
                    keyCaps.forEach { cap ->
                        val flashEnd = keyFlashUntil[cap.keyId] ?: 0L
                        val flashFrac = if (flashEnd > now) {
                            ((flashEnd - now).toFloat() / 420_000_000f).coerceIn(0f, 1f)
                        } else 0f

                        val liftY = -flashFrac * 3.dp.toPx()
                        val r = cap.rect.translate(0f, liftY)
                        val baseBg = when {
                            flashFrac > 0f -> accentColor.copy(alpha = 0.25f + 0.40f * flashFrac)
                            cap.isAccentKey -> accentColor.copy(alpha = 0.14f)
                            else -> Color(0xFF2B2620)
                        }
                        drawRoundRect(
                            color = baseBg,
                            topLeft = r.topLeft,
                            size = r.size,
                            cornerRadius = CornerRadius(corner, corner)
                        )
                        drawRoundRect(
                            color = if (flashFrac > 0f) accentColor else Color.White.copy(alpha = 0.09f),
                            topLeft = r.topLeft,
                            size = r.size,
                            cornerRadius = CornerRadius(corner, corner),
                            style = Stroke(width = if (flashFrac > 0f) 1.3.dp.toPx() else 0.7.dp.toPx())
                        )

                        drawIntoCanvas { canvas ->
                            keyPaint.textSize = if (cap.label.length > 2) 8.5.dp.toPx() else 10.dp.toPx()
                            keyPaint.color = when {
                                flashFrac > 0f -> Color.White
                                cap.isAccentKey -> accentColor
                                else -> Color(0xFFE7DEC9)
                            }.toArgb()
                            val yOff = -(keyPaint.descent() + keyPaint.ascent()) * 0.5f
                            canvas.nativeCanvas.drawText(cap.label, r.center.x, r.center.y + yOff, keyPaint)
                        }
                    }
                }
            }

            // Поверх мини-редактора и клавиатуры: слой летящих букв, кометных шлейфов и искорок
            Canvas(modifier = Modifier.fillMaxSize()) {
                val now = if (frameNanos == 0L) System.nanoTime() else frameNanos
                val glyphPx = 16.dp.toPx()
                particles.forEach { p ->
                    val elapsed = now - p.createdAtNanos
                    if (elapsed < 0L || elapsed > p.totalLifeNanos) return@forEach

                    val flightRaw = (elapsed.toFloat() / p.flightDurationNanos.toFloat()).coerceIn(0f, 1f)
                    val lifeRaw = (elapsed.toFloat() / p.totalLifeNanos.toFloat()).coerceIn(0f, 1f)
                    val t = FastOutSlowInEasing.transform(flightRaw)
                    val pos = quadBezier(p.start, p.control, p.end, t)

                    // Светящаяся траектория
                    val arcAlpha = (1f - ((lifeRaw - 0.15f) / 0.55f).coerceIn(0f, 1f)) * 0.25f
                    if (arcAlpha > 0.01f) {
                        val ribbon = Path().apply {
                            moveTo(p.start.x, p.start.y)
                            quadraticBezierTo(p.control.x, p.control.y, pos.x, pos.y)
                        }
                        drawPath(ribbon, p.accentColor.copy(alpha = arcAlpha), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
                    }

                    // Шлейф
                    val trailFade = (1f - ((lifeRaw - 0.25f) / 0.55f).coerceIn(0f, 1f))
                    if (trailFade > 0.01f) {
                        listOf(0.07f to 0.36f, 0.16f to 0.24f, 0.26f to 0.12f).forEachIndexed { idx, (lag, a) ->
                            val lagElapsed = (elapsed.toFloat() - lag * p.flightDurationNanos).coerceAtLeast(0f)
                            val et = FastOutSlowInEasing.transform((lagElapsed / p.flightDurationNanos).coerceIn(0f, 1f))
                            if (elapsed > lag * p.flightDurationNanos && et < 0.995f) {
                                drawCircle(
                                    color = p.accentColor.copy(alpha = a * trailFade),
                                    radius = (3.8f - idx * 0.8f).dp.toPx(),
                                    center = quadBezier(p.start, p.control, p.end, et)
                                )
                            }
                        }
                    }

                    // Буква + ореол
                    val glyphFadeOut = if (flightRaw < 1f) {
                        if (flightRaw < 0.12f) flightRaw / 0.12f else 1f
                    } else {
                        val post = ((elapsed - p.flightDurationNanos).toFloat() / 240_000_000f).coerceIn(0f, 1f)
                        (1f - post) * (1f - post)
                    }
                    if (glyphFadeOut > 0.01f) {
                        val scale = 1.05f + sin(flightRaw * PI.toFloat()) * 0.35f
                        drawCircle(
                            color = p.accentColor.copy(alpha = 0.28f * glyphFadeOut),
                            radius = 12.dp.toPx() * scale,
                            center = pos
                        )
                        drawIntoCanvas { canvas ->
                            val native = canvas.nativeCanvas
                            native.save()
                            native.translate(pos.x, pos.y)
                            native.rotate(p.initialRotationDeg * (1f - t))
                            native.scale(scale, scale)
                            flyPaint.textSize = glyphPx
                            flyPaint.color = p.textColor.copy(alpha = glyphFadeOut).toArgb()
                            val yOff = -(flyPaint.descent() + flyPaint.ascent()) * 0.5f
                            native.drawText(p.glyph, 0f, yOff, flyPaint)
                            native.restore()
                        }
                    }

                    // Кольца и искорки приземления
                    val landStart = (p.flightDurationNanos * 0.72f).toLong()
                    if (elapsed > landStart) {
                        val landRaw = ((elapsed - landStart).toFloat() / (p.totalLifeNanos - landStart).toFloat()).coerceIn(0f, 1f)
                        val landEase = FastOutSlowInEasing.transform(landRaw)
                        val fade = 1f - landRaw
                        drawCircle(
                            color = p.accentColor.copy(alpha = 0.65f * fade),
                            radius = (3f + landEase * 16f).dp.toPx(),
                            center = p.end,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        p.sparkAnglesRad.forEachIndexed { idx, angle ->
                            val dist = (4f + landEase * (14f + (idx % 2) * 5f)).dp.toPx()
                            drawSparkle(
                                center = Offset(p.end.x + cos(angle) * dist, p.end.y + sin(angle) * dist),
                                radius = (2.6f - landRaw * 1.6f).coerceAtLeast(0.6f).dp.toPx(),
                                color = (if (idx % 2 == 0) p.accentColor else Color.White).copy(alpha = 0.78f * fade)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildMiniKeyCaps(w: Float, h: Float): List<MiniKeyCap> {
    val out = mutableListOf<MiniKeyCap>()
    val padX = w * 0.025f
    val padY = h * 0.055f
    val gapX = w * 0.012f
    val gapY = h * 0.045f
    val usableW = w - padX * 2f
    val rowH = (h - padY * 2f - gapY * 3f) / 4f

    fun addRow(rowIdx: Int, keys: List<Pair<String, Char>>, insetFrac: Float = 0f) {
        val rowLeft = padX + usableW * insetFrac
        val rowW = usableW * (1f - insetFrac * 2f)
        val keyW = (rowW - gapX * (keys.size - 1)) / keys.size
        val top = padY + rowIdx * (rowH + gapY)
        keys.forEachIndexed { i, (lbl, ch) ->
            val left = rowLeft + i * (keyW + gapX)
            out.add(
                MiniKeyCap(
                    keyId = "r${rowIdx}_$i",
                    label = lbl,
                    charValue = ch,
                    rect = Rect(left, top, left + keyW, top + rowH)
                )
            )
        }
    }

    addRow(0, listOf("Й" to 'Й', "Ц" to 'Ц', "У" to 'У', "К" to 'К', "Е" to 'Е', "Н" to 'Н', "Г" to 'Г', "Ш" to 'Ш', "Щ" to 'Щ', "З" to 'З'))
    addRow(1, listOf("Ф" to 'Ф', "Ы" to 'Ы', "В" to 'В', "А" to 'А', "П" to 'П', "Р" to 'Р', "О" to 'О', "Л" to 'Л', "Д" to 'Д', "Ж" to 'Ж'))
    addRow(2, listOf("Я" to 'Я', "Ч" to 'Ч', "С" to 'С', "М" to 'М', "И" to 'И', "Т" to 'Т', "Ь" to 'Ь', "Б" to 'Б', "Ю" to 'Ю'), insetFrac = 0.045f)

    // Нижний ряд: +, пробел, !, ✨
    val top3 = padY + 3 * (rowH + gapY)
    val weights = listOf(1.2f, 4.6f, 1.2f, 1.4f)
    val totalWeight = weights.sum()
    val avail3 = usableW - gapX * 3f
    var curX = padX
    val bottomDefs = listOf(
        Triple("+", '+', true),
        Triple("пробел", ' ', false),
        Triple("!", '!', true),
        Triple("✨", '✨', true)
    )
    bottomDefs.forEachIndexed { idx, (lbl, ch, isAcc) ->
        val kw = avail3 * (weights[idx] / totalWeight)
        out.add(
            MiniKeyCap(
                keyId = "r3_$idx",
                label = lbl,
                charValue = ch,
                rect = Rect(curX, top3, curX + kw, top3 + rowH),
                isAccentKey = isAcc
            )
        )
        curX += kw + gapX
    }
    return out
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticBezierTo(center.x, center.y, center.x + radius, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y + radius)
        quadraticBezierTo(center.x, center.y, center.x - radius, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color)
}

private fun quadBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val omt = 1f - t
    return Offset(
        x = omt * omt * p0.x + 2f * omt * t * p1.x + t * t * p2.x,
        y = omt * omt * p0.y + 2f * omt * t * p1.y + t * t * p2.y
    )
}