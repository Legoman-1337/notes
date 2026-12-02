package ru.momnotes.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val availableAiAssistants = listOf("Без ИИ", "Алиса", "DeepSeek")

internal fun normalizeAiAssistant(name: String): String =
    if (name in availableAiAssistants) name else "Без ИИ"

internal data class NoteThemePalette(
    val bg: Color,
    val cardBg: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val border: Color,
    val isDark: Boolean
)

@Composable
internal fun rememberNoteThemePalette(themeId: String): NoteThemePalette {
    val context = LocalContext.current
    CustomThemeStore.ensureLoaded(context)
    val noteTheme = remember(themeId, CustomThemeStore.revision) { NoteThemes.find(themeId) }
    val defaultSurface = MaterialTheme.colorScheme.surface
    val defaultVariant = MaterialTheme.colorScheme.surfaceVariant
    val defaultText = MaterialTheme.colorScheme.onSurface
    val defaultMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val defaultAccent = MaterialTheme.colorScheme.primary
    val defaultBorder = MaterialTheme.colorScheme.outlineVariant
    val defaultDark = contrastColor(defaultSurface) == Color.White

    return remember(
        noteTheme,
        defaultSurface,
        defaultVariant,
        defaultText,
        defaultMuted,
        defaultAccent,
        defaultBorder,
        defaultDark
    ) {
        if (noteTheme != null) {
            val card = if (noteTheme.isDark) Color.Black.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.74f)
            val border = noteTheme.accentColor.copy(alpha = 0.38f)
            NoteThemePalette(
                bg = noteTheme.surfaceTint,
                cardBg = card,
                text = noteTheme.textColor,
                muted = noteTheme.mutedColor,
                accent = noteTheme.accentColor,
                border = border,
                isDark = noteTheme.isDark
            )
        } else {
            NoteThemePalette(
                bg = defaultSurface,
                cardBg = defaultVariant.copy(alpha = 0.55f),
                text = defaultText,
                muted = defaultMuted,
                accent = defaultAccent,
                border = defaultBorder.copy(alpha = 0.65f),
                isDark = defaultDark
            )
        }
    }
}

@Composable
internal fun AiAssistantIcon(
    assistant: String,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    mutedTint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val normalized = normalizeAiAssistant(assistant)
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) / 2f
        when (normalized) {
            "Алиса" -> {
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF8E2DE2), Color(0xFF5D2CE0), Color(0xFFB845FF)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                val swirl = Path().apply {
                    moveTo(w * 0.50f, h * 0.22f)
                    cubicTo(w * 0.66f, h * 0.28f, w * 0.77f, h * 0.52f, w * 0.72f, h * 0.72f)
                    cubicTo(w * 0.62f, h * 0.77f, w * 0.38f, h * 0.77f, w * 0.28f, h * 0.72f)
                    cubicTo(w * 0.23f, h * 0.52f, w * 0.34f, h * 0.28f, w * 0.50f, h * 0.22f)
                    close()
                }
                drawPath(swirl, Color.White.copy(alpha = 0.94f))
                drawCircle(
                    color = Color(0xFF6A32E2),
                    radius = (r * 0.21f).coerceAtLeast(1f),
                    center = Offset(cx, cy + h * 0.04f)
                )
            }
            "DeepSeek" -> {
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF4D8CFF), Color(0xFF1F54E6)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
                val whale = Path().apply {
                    moveTo(w * 0.24f, h * 0.58f)
                    cubicTo(w * 0.22f, h * 0.36f, w * 0.48f, h * 0.27f, w * 0.68f, h * 0.42f)
                    cubicTo(w * 0.74f, h * 0.34f, w * 0.80f, h * 0.31f, w * 0.83f, h * 0.34f)
                    cubicTo(w * 0.80f, h * 0.43f, w * 0.76f, h * 0.50f, w * 0.74f, h * 0.54f)
                    cubicTo(w * 0.78f, h * 0.66f, w * 0.64f, h * 0.76f, w * 0.44f, h * 0.74f)
                    cubicTo(w * 0.32f, h * 0.72f, w * 0.25f, h * 0.66f, w * 0.24f, h * 0.58f)
                    close()
                }
                drawPath(whale, Color.White)
                drawCircle(
                    color = Color(0xFF1F54E6),
                    radius = (r * 0.08f).coerceAtLeast(0.8f),
                    center = Offset(w * 0.38f, h * 0.51f)
                )
            }
            else -> {
                val strokeW = (minOf(w, h) * 0.11f).coerceAtLeast(1.2f)
                drawCircle(
                    color = mutedTint.copy(alpha = 0.65f),
                    radius = (r * 0.76f).coerceAtLeast(1f),
                    center = Offset(cx, cy),
                    style = Stroke(width = strokeW)
                )
                drawLine(
                    color = mutedTint.copy(alpha = 0.65f),
                    start = Offset(w * 0.27f, h * 0.73f),
                    end = Offset(w * 0.73f, h * 0.27f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
internal fun NoteVectorIcon(
    kind: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (minOf(w, h) * 0.105f).coerceAtLeast(1.5f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            "bell" -> {
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.68f)
                    lineTo(w * 0.28f, h * 0.42f)
                    cubicTo(w * 0.28f, h * 0.22f, w * 0.72f, h * 0.22f, w * 0.72f, h * 0.42f)
                    lineTo(w * 0.76f, h * 0.68f)
                    close()
                }
                drawPath(p, color, style = stroke)
                drawLine(color, Offset(w * 0.17f, h * 0.68f), Offset(w * 0.83f, h * 0.68f), sw, StrokeCap.Round)
                drawArc(
                    color = color,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.40f, h * 0.66f),
                    size = Size(w * 0.20f, h * 0.16f),
                    style = stroke
                )
                drawCircle(color, (sw * 0.6f).coerceAtLeast(1f), Offset(w * 0.50f, h * 0.18f))
            }
            "photo" -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.12f, h * 0.18f),
                    size = Size(w * 0.76f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.14f),
                    style = stroke
                )
                drawCircle(color, (w * 0.075f).coerceAtLeast(1f), Offset(w * 0.34f, h * 0.38f))
                val hills = Path().apply {
                    moveTo(w * 0.18f, h * 0.74f)
                    lineTo(w * 0.40f, h * 0.52f)
                    lineTo(w * 0.54f, h * 0.65f)
                    lineTo(w * 0.68f, h * 0.46f)
                    lineTo(w * 0.84f, h * 0.74f)
                }
                drawPath(hills, color, style = stroke)
            }
            "clip" -> {
                val clip = Path().apply {
                    moveTo(w * 0.66f, h * 0.30f)
                    lineTo(w * 0.34f, h * 0.62f)
                    cubicTo(w * 0.24f, h * 0.72f, w * 0.38f, h * 0.86f, w * 0.48f, h * 0.76f)
                    lineTo(w * 0.80f, h * 0.44f)
                    cubicTo(w * 0.92f, h * 0.32f, w * 0.72f, h * 0.12f, w * 0.60f, h * 0.24f)
                    lineTo(w * 0.24f, h * 0.60f)
                    cubicTo(w * 0.14f, h * 0.70f, w * 0.24f, h * 0.88f, w * 0.40f, h * 0.86f)
                }
                drawPath(clip, color, style = stroke)
            }
            "table" -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.14f, h * 0.16f),
                    size = Size(w * 0.72f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.12f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.14f, h * 0.40f), Offset(w * 0.86f, h * 0.40f), sw)
                drawLine(color, Offset(w * 0.14f, h * 0.62f), Offset(w * 0.86f, h * 0.62f), sw)
                drawLine(color, Offset(w * 0.48f, h * 0.16f), Offset(w * 0.48f, h * 0.84f), sw)
            }
            "mic" -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.36f, h * 0.14f),
                    size = Size(w * 0.28f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.14f),
                    style = stroke
                )
                drawArc(
                    color = color,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.24f, h * 0.32f),
                    size = Size(w * 0.52f, h * 0.40f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.50f, h * 0.72f), Offset(w * 0.50f, h * 0.86f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.34f, h * 0.86f), Offset(w * 0.66f, h * 0.86f), sw, StrokeCap.Round)
            }
            "share" -> {
                drawLine(color, Offset(w * 0.50f, h * 0.62f), Offset(w * 0.50f, h * 0.16f), sw, StrokeCap.Round)
                val arrow = Path().apply {
                    moveTo(w * 0.32f, h * 0.32f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.68f, h * 0.32f)
                }
                drawPath(arrow, color, style = stroke)
                val tray = Path().apply {
                    moveTo(w * 0.22f, h * 0.54f)
                    lineTo(w * 0.22f, h * 0.82f)
                    lineTo(w * 0.78f, h * 0.82f)
                    lineTo(w * 0.78f, h * 0.54f)
                }
                drawPath(tray, color, style = stroke)
            }
            "download" -> {
                drawLine(color, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.64f), sw, StrokeCap.Round)
                val arrow = Path().apply {
                    moveTo(w * 0.32f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.66f)
                    lineTo(w * 0.68f, h * 0.48f)
                }
                drawPath(arrow, color, style = stroke)
                val tray = Path().apply {
                    moveTo(w * 0.20f, h * 0.68f)
                    lineTo(w * 0.20f, h * 0.84f)
                    lineTo(w * 0.80f, h * 0.84f)
                    lineTo(w * 0.80f, h * 0.68f)
                }
                drawPath(tray, color, style = stroke)
            }
            "copy" -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.32f, h * 0.16f),
                    size = Size(w * 0.50f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.10f),
                    style = stroke
                )
                val back = Path().apply {
                    moveTo(w * 0.24f, h * 0.34f)
                    lineTo(w * 0.18f, h * 0.34f)
                    lineTo(w * 0.18f, h * 0.84f)
                    lineTo(w * 0.66f, h * 0.84f)
                    lineTo(w * 0.66f, h * 0.78f)
                }
                drawPath(back, color, style = stroke)
            }
            "folder" -> {
                val folder = Path().apply {
                    moveTo(w * 0.14f, h * 0.26f)
                    lineTo(w * 0.42f, h * 0.26f)
                    lineTo(w * 0.50f, h * 0.36f)
                    lineTo(w * 0.86f, h * 0.36f)
                    lineTo(w * 0.86f, h * 0.78f)
                    lineTo(w * 0.14f, h * 0.78f)
                    close()
                }
                drawPath(folder, color, style = stroke)
            }
            "file" -> {
                val doc = Path().apply {
                    moveTo(w * 0.24f, h * 0.16f)
                    lineTo(w * 0.60f, h * 0.16f)
                    lineTo(w * 0.76f, h * 0.32f)
                    lineTo(w * 0.76f, h * 0.84f)
                    lineTo(w * 0.24f, h * 0.84f)
                    close()
                }
                drawPath(doc, color, style = stroke)
                drawLine(color, Offset(w * 0.36f, h * 0.48f), Offset(w * 0.64f, h * 0.48f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.36f, h * 0.64f), Offset(w * 0.58f, h * 0.64f), sw, StrokeCap.Round)
            }
            "arrow_up" -> {
                drawLine(color, Offset(w * 0.50f, h * 0.80f), Offset(w * 0.50f, h * 0.22f), sw, StrokeCap.Round)
                val arrow = Path().apply {
                    moveTo(w * 0.28f, h * 0.44f)
                    lineTo(w * 0.50f, h * 0.20f)
                    lineTo(w * 0.72f, h * 0.44f)
                }
                drawPath(arrow, color, style = stroke)
            }
            "undo" -> {
                val arrow = Path().apply {
                    moveTo(w * 0.38f, h * 0.20f)
                    lineTo(w * 0.20f, h * 0.37f)
                    lineTo(w * 0.38f, h * 0.54f)
                }
                drawPath(arrow, color, style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.22f, h * 0.37f)
                    lineTo(w * 0.58f, h * 0.37f)
                    arcTo(
                        rect = Rect(w * 0.38f, h * 0.37f, w * 0.79f, h * 0.76f),
                        startAngleDegrees = -90f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = false
                    )
                    lineTo(w * 0.36f, h * 0.76f)
                }
                drawPath(body, color, style = stroke)
            }
            "redo" -> {
                val arrow = Path().apply {
                    moveTo(w * 0.62f, h * 0.20f)
                    lineTo(w * 0.80f, h * 0.37f)
                    lineTo(w * 0.62f, h * 0.54f)
                }
                drawPath(arrow, color, style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.78f, h * 0.37f)
                    lineTo(w * 0.42f, h * 0.37f)
                    arcTo(
                        rect = Rect(w * 0.21f, h * 0.37f, w * 0.62f, h * 0.76f),
                        startAngleDegrees = -90f,
                        sweepAngleDegrees = -180f,
                        forceMoveTo = false
                    )
                    lineTo(w * 0.64f, h * 0.76f)
                }
                drawPath(body, color, style = stroke)
            }
            "plus" -> {
                drawLine(color, Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.78f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.22f, h * 0.50f), Offset(w * 0.78f, h * 0.50f), sw, StrokeCap.Round)
            }
        }
    }
}

internal enum class NoteThemeCategory(val label: String, val icon: String) {
    ALL("Все темы", "🎨"),
    PLUS("Заметки +", "✦"),
    NATURE("Природа", "🌿"),
    COZY("Уют и бумага", "📖"),
    SPACE("Космос и неон", "🌌")
}

internal data class NoteThemeSpec(
    val id: String,
    val title: String,
    val isDark: Boolean,
    val textColor: Color,
    val mutedColor: Color,
    val accentColor: Color,
    val surfaceTint: Color,
    val isPlus: Boolean = false,
    val category: NoteThemeCategory = NoteThemeCategory.COZY,
    val description: String = ""
)

internal object NoteThemes {
    val animatedShowcaseIds: List<String> = listOf(
        "tokyo_rain",
        "cozy_fireplace",
        "coral_reef",
        "golden_compass",
        "secret_library",
        "zen_koi",
        "silk_sand",
        "white_jasmine",
        "nordic_aurora"
    )

    val all = listOf(
        NoteThemeSpec(
            id = "",
            title = "Обычная",
            isDark = true,
            textColor = Color.Unspecified,
            mutedColor = Color.Unspecified,
            accentColor = Color.Unspecified,
            surfaceTint = Color.Unspecified,
            category = NoteThemeCategory.COZY,
            description = "Классический чистый фон из выбранной палитры оформления."
        ),
        NoteThemeSpec(
            id = "tokyo_rain",
            title = "Ночной Токио",
            isDark = true,
            textColor = Color(0xFFF2F6FF),
            mutedColor = Color(0xFF9FB5DB),
            accentColor = Color(0xFF38BDF8),
            surfaceTint = Color(0xFF0A0F1F),
            isPlus = true,
            category = NoteThemeCategory.SPACE,
            description = "Неоновые вывески, светящиеся окна небоскрёбов, отражения на мокром асфальте и струи дождя."
        ),
        NoteThemeSpec(
            id = "secret_library",
            title = "Библиотека",
            isDark = true,
            textColor = Color(0xFFFAF0DF),
            mutedColor = Color(0xFFCFA882),
            accentColor = Color(0xFFF5B851),
            surfaceTint = Color(0xFF1A100B),
            isPlus = true,
            category = NoteThemeCategory.COZY,
            description = "Высокие книжные шкафы, покачивающийся латунный фонарь, свечи и золотые пылинки в луче света."
        ),
        NoteThemeSpec(
            id = "coral_reef",
            title = "Коралловый риф",
            isDark = true,
            textColor = Color(0xFFEDFDFF),
            mutedColor = Color(0xFF91D5DF),
            accentColor = Color(0xFFFF8661),
            surfaceTint = Color(0xFF052432),
            isPlus = true,
            category = NoteThemeCategory.NATURE,
            description = "Солнечные лучи в толще океана, колышущиеся водоросли, яркие рыбки и жемчужные пузырьки."
        ),
        NoteThemeSpec(
            id = "golden_compass",
            title = "Обсерватория",
            isDark = true,
            textColor = Color(0xFFF5EFE2),
            mutedColor = Color(0xFFB3BED6),
            accentColor = Color(0xFFEBB44C),
            surfaceTint = Color(0xFF0C1324),
            isPlus = true,
            category = NoteThemeCategory.SPACE,
            description = "Вращающаяся золотая астролябия, созвездия, падающая звезда и купол обсерватории на горизонте."
        ),
        NoteThemeSpec(
            id = "cozy_fireplace",
            title = "Камин",
            isDark = true,
            textColor = Color(0xFFFAEEE2),
            mutedColor = Color(0xFFCFA992),
            accentColor = Color(0xFFFF9248),
            surfaceTint = Color(0xFF180E0A),
            isPlus = true,
            category = NoteThemeCategory.COZY,
            description = "Живое пламя очага с летящими искрами и дождливое ночное окно рядом."
        ),
        NoteThemeSpec(
            id = "zen_koi",
            title = "Пруд Кои",
            isDark = true,
            textColor = Color(0xFFEDF9F6),
            mutedColor = Color(0xFF9AC9C2),
            accentColor = Color(0xFFFF8F63),
            surfaceTint = Color(0xFF072225),
            isPlus = true,
            category = NoteThemeCategory.NATURE,
            description = "Плавные круги на воде, кувшинка с цветком лотоса и два танцующих карпа Кои."
        ),
        NoteThemeSpec(
            id = "silk_sand",
            title = "Жемчужный шёлк",
            isDark = false,
            textColor = Color(0xFF212124),
            mutedColor = Color(0xFF6B6A70),
            accentColor = Color(0xFF8C735B),
            surfaceTint = Color(0xFFF3EFEA),
            isPlus = true,
            category = NoteThemeCategory.COZY,
            description = "Нейтральный светлый шёлк с мягкими переливами, тонкими нитями и золотистыми бликами."
        ),
        NoteThemeSpec(
            id = "white_jasmine",
            title = "Белые цветы",
            isDark = false,
            textColor = Color(0xFF1A251E),
            mutedColor = Color(0xFF5A6D61),
            accentColor = Color(0xFF4F8765),
            surfaceTint = Color(0xFFEAF0EC),
            isPlus = true,
            category = NoteThemeCategory.NATURE,
            description = "Объёмные белые цветы жасмина, нежные бутоны, листочки и парящие лепестки."
        ),
        NoteThemeSpec(
            id = "sunset_dunes",
            title = "Дюны",
            isDark = true,
            textColor = Color(0xFFFFF3E6),
            mutedColor = Color(0xFFE2B49A),
            accentColor = Color(0xFFFF9F5A),
            surfaceTint = Color(0xFF2B151D),
            isPlus = false,
            category = NoteThemeCategory.NATURE,
            description = "Тёплый закат над барханами пустыни в мягких терракотовых тонах."
        ),
        NoteThemeSpec(
            id = "blueprint_grid",
            title = "Чертёж",
            isDark = true,
            textColor = Color(0xFFEAF4FF),
            mutedColor = Color(0xFF93BCE5),
            accentColor = Color(0xFF60B6FF),
            surfaceTint = Color(0xFF0E2A47),
            isPlus = false,
            category = NoteThemeCategory.COZY,
            description = "Архитектурный синий лист с сеткой, разметкой циркуля и чётким контрастом."
        ),
        NoteThemeSpec(
            id = "lavender_dusk",
            title = "Лаванда",
            isDark = true,
            textColor = Color(0xFFF6F1FF),
            mutedColor = Color(0xFFC2B2E0),
            accentColor = Color(0xFFC59BFF),
            surfaceTint = Color(0xFF1F1736),
            isPlus = false,
            category = NoteThemeCategory.NATURE,
            description = "Сумеречное сиреневое небо, тонкий месяц и тихие стебли лаванды."
        ),
        NoteThemeSpec(
            id = "dot_bamboo",
            title = "Блокнот",
            isDark = false,
            textColor = Color(0xFF23281E),
            mutedColor = Color(0xFF66705B),
            accentColor = Color(0xFF3E7A47),
            surfaceTint = Color(0xFFF3EFE0),
            category = NoteThemeCategory.COZY,
            description = "Кремовая бумага в точку, красное поле и побеги бамбука."
        ),
        NoteThemeSpec(
            id = "matcha_grid",
            title = "Матча",
            isDark = false,
            textColor = Color(0xFF1E2A20),
            mutedColor = Color(0xFF566B58),
            accentColor = Color(0xFF3D7D50),
            surfaceTint = Color(0xFFE5EDE0),
            category = NoteThemeCategory.COZY,
            description = "Спокойная зелёная клетка с тёплой чашкой матча в углу."
        ),
        NoteThemeSpec(
            id = "amber_evening",
            title = "Тёплая лампа",
            isDark = true,
            textColor = Color(0xFFF6E9D8),
            mutedColor = Color(0xFFCBB194),
            accentColor = Color(0xFFF4B266),
            surfaceTint = Color(0xFF241A13),
            category = NoteThemeCategory.COZY,
            description = "Уютный свет настольного абажура и мягкие светлячки в темноте."
        ),
        NoteThemeSpec(
            id = "forest_lake",
            title = "Лесное озеро",
            isDark = true,
            textColor = Color(0xFFECF7F4),
            mutedColor = Color(0xFFA7CFC8),
            accentColor = Color(0xFF7BE0CE),
            surfaceTint = Color(0xFF102E2A),
            category = NoteThemeCategory.NATURE,
            description = "Лунная дорожка на глади таёжного озера и силуэты елей."
        ),
        NoteThemeSpec(
            id = "nordic_aurora",
            title = "Сияние",
            isDark = true,
            textColor = Color(0xFFF1F8FA),
            mutedColor = Color(0xFFA9C8D9),
            accentColor = Color(0xFF64DFB9),
            surfaceTint = Color(0xFF0C1D36),
            category = NoteThemeCategory.SPACE,
            description = "Северное сияние над заснеженным горным хребтом."
        ),
        NoteThemeSpec(
            id = "rainy_window",
            title = "Дождь",
            isDark = true,
            textColor = Color(0xFFEEF3F8),
            mutedColor = Color(0xFFA9B9CA),
            accentColor = Color(0xFF8ABCF0),
            surfaceTint = Color(0xFF182430),
            category = NoteThemeCategory.COZY,
            description = "Огни вечернего города и капли дождя на прохладном стекле."
        ),
        NoteThemeSpec(
            id = "teal_monstera",
            title = "Тропики",
            isDark = true,
            textColor = Color(0xFFFFFFFF),
            mutedColor = Color(0xFFD2F4F7),
            accentColor = Color(0xFFA7F7F0),
            surfaceTint = Color(0xFF0A6673),
            category = NoteThemeCategory.NATURE,
            description = "Бирюзовый залив, пальмы на закате и листья монстеры."
        ),
        NoteThemeSpec(
            id = "paper_petals",
            title = "Сакура",
            isDark = false,
            textColor = Color(0xFF2D2021),
            mutedColor = Color(0xFF7E6163),
            accentColor = Color(0xFFC8545F),
            surfaceTint = Color(0xFFF5E7E3),
            category = NoteThemeCategory.NATURE,
            description = "Цветущая ветка сакуры и лёгкие падающие лепестки на светлой бумаге."
        ),
        NoteThemeSpec(
            id = "clean_mist",
            title = "Горы",
            isDark = false,
            textColor = Color(0xFF1A2530),
            mutedColor = Color(0xFF5D6F80),
            accentColor = Color(0xFF2E6CB5),
            surfaceTint = Color(0xFFE3ECF4),
            category = NoteThemeCategory.NATURE,
            description = "Утренний туман в горах, парящие птицы и чистое светлое небо."
        ),
        NoteThemeSpec(
            id = "deep_ocean",
            title = "Космос",
            isDark = true,
            textColor = Color(0xFFF5F8FF),
            mutedColor = Color(0xFFBBD2FF),
            accentColor = Color(0xFF8AB8FF),
            surfaceTint = Color(0xFF0C2A68),
            category = NoteThemeCategory.SPACE,
            description = "Планета с кольцами, созвездия и мерцающие туманности."
        ),
        NoteThemeSpec(
            id = "dark_cube",
            title = "Кристаллы",
            isDark = true,
            textColor = Color(0xFFF3F5FA),
            mutedColor = Color(0xFFA1ACBD),
            accentColor = Color(0xFF7AA7FF),
            surfaceTint = Color(0xFF1A202B),
            category = NoteThemeCategory.SPACE,
            description = "Изометрические грани и парящие тёмные кристаллы с подсветкой."
        ),
        NoteThemeSpec(
            id = "sage_garden",
            title = "Шалфей",
            isDark = true,
            textColor = Color(0xFFF2F8F3),
            mutedColor = Color(0xFFB4D5BF),
            accentColor = Color(0xFF8CE5B0),
            surfaceTint = Color(0xFF19422D),
            category = NoteThemeCategory.NATURE,
            description = "Тёплый лесной свет сквозь веточки шалфея."
        ),
        NoteThemeSpec(
            id = "warm_cream",
            title = "Прованс",
            isDark = false,
            textColor = Color(0xFF2D211B),
            mutedColor = Color(0xFF83685A),
            accentColor = Color(0xFFC26438),
            surfaceTint = Color(0xFFF3DFCE),
            category = NoteThemeCategory.NATURE,
            description = "Тёплые холмы на закате и веточки лаванды на кремовом фоне."
        )
    )

    fun find(id: String): NoteThemeSpec? {
        if (id.isBlank()) return null
        if (id.startsWith(CustomThemeStore.PREFIX)) {
            return CustomThemeStore.find(id)?.toNoteThemeSpec()
        }
        return all.firstOrNull { it.id == id }
    }
}

@Composable
internal fun rememberAnimationsActive(): Boolean = true

@Composable
internal fun NoteThemeCanvas(
    themeId: String,
    modifier: Modifier = Modifier,
    isMiniPreview: Boolean = false,
    animated: Boolean = false
) {
    val context = LocalContext.current
    CustomThemeStore.ensureLoaded(context)
    val customEntry = remember(themeId, CustomThemeStore.revision) {
        if (themeId.startsWith(CustomThemeStore.PREFIX)) CustomThemeStore.find(themeId) else null
    }
    if (customEntry != null) {
        CustomThemeCanvasLayer(
            entry = customEntry,
            isMiniPreview = isMiniPreview,
            animated = animated,
            modifier = modifier
        )
        return
    }

    val defaultBg = MaterialTheme.colorScheme.background
    val defaultSurface = MaterialTheme.colorScheme.surface
    val accentCol = MaterialTheme.colorScheme.primary
    val animActive = animated && rememberAnimationsActive()
    val phaseState: State<Float> = if (animActive) {
        val transition = rememberInfiniteTransition(label = "theme-anim-$themeId")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "theme-phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    key(themeId, isMiniPreview, animActive, defaultBg, defaultSurface, accentCol) {
        Spacer(
            modifier = modifier
                .fillMaxSize()
                .drawWithCache {
                    buildBuiltInThemeDrawResult(
                        themeId = themeId,
                        isMiniPreview = isMiniPreview,
                        animActive = animActive,
                        phaseState = phaseState,
                        defaultBg = defaultBg,
                        defaultSurface = defaultSurface,
                        accentCol = accentCol
                    )
                }
        )
    }
}

@Composable
internal fun NoteThemePickerBar(
    selectedId: String,
    animated: Boolean = false,
    isPlusActive: Boolean = true,
    onPlusRequired: ((NoteThemeSpec) -> Unit)? = null,
    onSelect: (String) -> Unit
) {
    val activeAccent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 8.dp
    ) {
        Column(Modifier.padding(vertical = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NoteThemes.all.forEach { theme ->
                    val selected = theme.id == selectedId
                    val locked = theme.isPlus && !isPlusActive
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.05f else 0.96f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "theme-tile-scale"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = when {
                            selected -> activeAccent
                            theme.isPlus -> NotesPlusGold.copy(alpha = 0.65f)
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        },
                        animationSpec = tween(220),
                        label = "theme-tile-border"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .clickable {
                                if (locked) onPlusRequired?.invoke(theme) else onSelect(theme.id)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 66.dp, height = 86.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (selected) 2.5.dp else if (theme.isPlus) 1.4.dp else 1.dp,
                                    color = borderColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            NoteThemeCanvas(
                                themeId = theme.id,
                                isMiniPreview = true,
                                animated = animated && (!theme.isPlus || isPlusActive)
                            )
                            if (theme.id.isBlank()) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(10.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    repeat(3) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth(0.75f)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
                                        )
                                        Spacer(Modifier.height(5.dp))
                                    }
                                }
                            }
                            if (theme.isPlus) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xCC1B150B),
                                    border = BorderStroke(0.8.dp, NotesPlusGold.copy(alpha = 0.8f)),
                                    modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                                ) {
                                    Text(
                                        if (locked) "✦🔒" else "✦",
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                        color = NotesPlusGold,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            if (selected) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(5.dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(activeAccent)
                                        .border(1.5.dp, Color.White, CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            theme.title,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                selected -> MaterialTheme.colorScheme.onSurface
                                theme.isPlus -> NotesPlusGold
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}