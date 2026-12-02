package ru.momnotes.app

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal enum class IconGradientMode(val label: String) {
    SWEEP("Круговой"),
    LINEAR("Линейный"),
    RADIAL("Радиальный")
}

internal data class IconPaintStroke(
    val points: List<Pair<Float, Float>>,
    val colorHex: String,
    val widthRatio: Float = 0.045f,
    val symmetry: Int = 1,
    val isEraser: Boolean = false
)

internal data class CustomIconConfig(
    val enabled: Boolean = false,
    val gradientMode: IconGradientMode = IconGradientMode.SWEEP,
    val colorHexes: List<String> = listOf("#31824B", "#168A83", "#258BC4", "#8055B7"),
    val angleDeg: Float = -35f,
    val strokes: List<IconPaintStroke> = emptyList()
)

internal object CustomIconStore {
    private const val PREFS = "mom_notes"
    private const val KEY_JSON = "custom_app_icon_v1"
    var revision by mutableIntStateOf(0)
        private set

    private var cached: CustomIconConfig? = null

    val sweepPresets: List<Pair<String, List<String>>> = listOf(
        "Спектр" to listOf("#3B82F6", "#8B5CF6", "#EC4899", "#F59E0B"),
        "Сияние" to listOf("#10B981", "#06B6D4", "#3B82F6", "#6366F1"),
        "Закат" to listOf("#F97316", "#EF4444", "#D946EF", "#7C3AED"),
        "Сакура" to listOf("#F472B6", "#FB7185", "#FBBF24", "#C084FC"),
        "Изумруд" to listOf("#1E5F3E", "#16918A", "#4ADE80", "#258BC4"),
        "Золото" to listOf("#78350F", "#D97706", "#FBBF24", "#B45309")
    )

    fun read(context: Context): CustomIconConfig {
        cached?.let { return it }
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null)
        val parsed = if (raw.isNullOrBlank()) {
            CustomIconConfig()
        } else {
            runCatching {
                val obj = JSONObject(raw)
                val mode = runCatching {
                    IconGradientMode.valueOf(obj.optString("mode", IconGradientMode.SWEEP.name))
                }.getOrDefault(IconGradientMode.SWEEP)
                val colorsArr = obj.optJSONArray("colors") ?: JSONArray()
                val colors = (0 until colorsArr.length())
                    .mapNotNull { colorsArr.optString(it).takeIf { hex -> parseHexColor(hex) != null } }
                    .ifEmpty { listOf("#31824B", "#168A83", "#258BC4", "#8055B7") }
                val strokesArr = obj.optJSONArray("strokes") ?: JSONArray()
                val strokes = (0 until strokesArr.length()).mapNotNull { idx ->
                    val sObj = strokesArr.optJSONObject(idx) ?: return@mapNotNull null
                    val ptsArr = sObj.optJSONArray("pts") ?: return@mapNotNull null
                    val pts = (0 until ptsArr.length()).mapNotNull { pIdx ->
                        val pair = ptsArr.optJSONArray(pIdx) ?: return@mapNotNull null
                        if (pair.length() < 2) null
                        else pair.optDouble(0).toFloat() to pair.optDouble(1).toFloat()
                    }
                    if (pts.isEmpty()) return@mapNotNull null
                    IconPaintStroke(
                        points = pts,
                        colorHex = sObj.optString("color", "#FFFFFF"),
                        widthRatio = sObj.optDouble("w", 0.045).toFloat().coerceIn(0.015f, 0.16f),
                        symmetry = sObj.optInt("sym", 1).coerceIn(1, 6),
                        isEraser = sObj.optBoolean("eraser", false)
                    )
                }
                CustomIconConfig(
                    enabled = obj.optBoolean("enabled", false),
                    gradientMode = mode,
                    colorHexes = colors,
                    angleDeg = obj.optDouble("angle", -35.0).toFloat(),
                    strokes = strokes
                )
            }.getOrDefault(CustomIconConfig())
        }
        cached = parsed
        return parsed
    }

    fun save(context: Context, config: CustomIconConfig) {
        val obj = JSONObject().apply {
            put("enabled", config.enabled)
            put("mode", config.gradientMode.name)
            put("colors", JSONArray(config.colorHexes))
            put("angle", config.angleDeg.toDouble())
            put("strokes", JSONArray().apply {
                config.strokes.forEach { st ->
                    put(
                        JSONObject()
                            .put("color", st.colorHex)
                            .put("w", st.widthRatio.toDouble())
                            .put("sym", st.symmetry)
                            .put("eraser", st.isEraser)
                            .put("pts", JSONArray().apply {
                                st.points.forEach { (x, y) ->
                                    put(JSONArray().put(x.toDouble()).put(y.toDouble()))
                                }
                            })
                    )
                }
            })
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_JSON, obj.toString())
            .apply()
        cached = config
        revision++
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val current = read(context)
        if (current.enabled != enabled) {
            save(context, current.copy(enabled = enabled))
        }
    }

    fun pinCustomShortcutToHomeScreen(context: Context, config: CustomIconConfig, fallbackAccent: Color) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            Toast.makeText(context, "Ярлыки поддерживаются на Android 8+", Toast.LENGTH_SHORT).show()
            return
        }
        val sm = context.getSystemService(ShortcutManager::class.java)
        if (sm == null || !sm.isRequestPinShortcutSupported) {
            Toast.makeText(context, "Лаунчер не поддерживает создание ярлыков", Toast.LENGTH_SHORT).show()
            return
        }
        val bmp = renderShortcutBitmap(context, config, fallbackAccent, 256)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val info = ShortcutInfo.Builder(context, "mom_notes_custom_icon_${System.currentTimeMillis() % 100000}")
            .setShortLabel("Удобные заметки")
            .setLongLabel("Удобные заметки")
            .setIcon(Icon.createWithBitmap(bmp))
            .setIntent(launchIntent)
            .build()
        runCatching {
            sm.requestPinShortcut(info, null)
            Toast.makeText(context, "Запрос на добавление иконки на экран отправлен", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(context, "Не удалось создать ярлык на рабочем столе", Toast.LENGTH_SHORT).show()
        }
    }

    private fun renderShortcutBitmap(
        context: Context,
        config: CustomIconConfig,
        fallbackAccent: Color,
        sizePx: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val r = sizePx * 0.28f
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val clipPath = android.graphics.Path().apply {
            addRoundRect(rect, r, r, android.graphics.Path.Direction.CW)
        }
        c.save()
        c.clipPath(clipPath)

        val cols = config.colorHexes.mapNotNull(::parseHexColor).ifEmpty { listOf(fallbackAccent) }
        val intCols = cols.map { it.toArgb() }.toIntArray()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (!config.enabled || intCols.size == 1) {
            val base = if (config.enabled) cols.first() else fallbackAccent
            bgPaint.shader = LinearGradient(
                0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                intArrayOf(
                    mixColors(base, Color.White, 0.16f).toArgb(),
                    base.toArgb(),
                    mixColors(base, Color.Black, 0.26f).toArgb()
                ),
                null,
                Shader.TileMode.CLAMP
            )
        } else {
            when (config.gradientMode) {
                IconGradientMode.SWEEP -> {
                    val loopCols = (cols + cols.first()).map { it.toArgb() }.toIntArray()
                    val shader = SweepGradient(sizePx / 2f, sizePx / 2f, loopCols, null)
                    val mat = Matrix().apply { postRotate(config.angleDeg, sizePx / 2f, sizePx / 2f) }
                    shader.setLocalMatrix(mat)
                    bgPaint.shader = shader
                }
                IconGradientMode.RADIAL -> {
                    bgPaint.shader = RadialGradient(
                        sizePx * 0.35f, sizePx * 0.32f, sizePx * 0.85f,
                        intCols, null, Shader.TileMode.CLAMP
                    )
                }
                IconGradientMode.LINEAR -> {
                    val rad = config.angleDeg * PI / 180.0
                    val dx = (cos(rad) * sizePx * 0.5f).toFloat()
                    val dy = (sin(rad) * sizePx * 0.5f).toFloat()
                    bgPaint.shader = LinearGradient(
                        sizePx / 2f - dx, sizePx / 2f - dy,
                        sizePx / 2f + dx, sizePx / 2f + dy,
                        intCols, null, Shader.TileMode.CLAMP
                    )
                }
            }
        }
        c.drawRect(rect, bgPaint)

        if (config.enabled && config.strokes.isNotEmpty()) {
            val layerSave = c.saveLayer(rect, null)
            config.strokes.forEach { st ->
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = st.widthRatio * sizePx
                    if (st.isEraser) {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                    } else {
                        color = (parseHexColor(st.colorHex) ?: Color.White).toArgb()
                    }
                }
                val symCount = st.symmetry.coerceIn(1, 6)
                for (sIdx in 0 until symCount) {
                    val rot = sIdx * (360f / symCount)
                    c.save()
                    c.rotate(rot, sizePx / 2f, sizePx / 2f)
                    val path = android.graphics.Path()
                    st.points.forEachIndexed { i, (nx, ny) ->
                        val px = nx * sizePx
                        val py = ny * sizePx
                        if (i == 0) path.moveTo(px, py)
                        else {
                            val prevX = st.points[i - 1].first * sizePx
                            val prevY = st.points[i - 1].second * sizePx
                            path.quadTo(prevX, prevY, (prevX + px) / 2f, (prevY + py) / 2f)
                        }
                    }
                    if (st.points.size == 1) {
                        p.style = Paint.Style.FILL
                        c.drawCircle(st.points[0].first * sizePx, st.points[0].second * sizePx, p.strokeWidth / 2f, p)
                    } else {
                        c.drawPath(path, p)
                    }
                    c.restore()
                }
            }
            c.restoreToCount(layerSave)
        }

        ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground)?.let { dr ->
            val scale = 1.42f
            val target = (sizePx * scale).toInt()
            val off = (sizePx - target) / 2
            dr.setBounds(off, off, off + target, off + target)
            dr.draw(c)
        }
        c.restore()
        return bmp
    }
}

@Composable
internal fun AppLauncherIconArtwork(
    accent: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(23.dp),
    showShimmer: Boolean = false,
    shimmerSweep: Float = -1f,
    overrideConfig: CustomIconConfig? = null,
    showForegroundLogo: Boolean = true
) {
    val context = LocalContext.current
    val rev = CustomIconStore.revision
    val config = remember(rev, overrideConfig) {
        overrideConfig ?: CustomIconStore.read(context)
    }

    val useCustom = overrideConfig != null || config.enabled
    val resolvedColors = remember(config, accent, useCustom) {
        if (!useCustom) {
            listOf(
                mixColors(accent, Color.White, 0.16f),
                accent,
                mixColors(accent, Color.Black, 0.26f)
            )
        } else {
            config.colorHexes.mapNotNull(::parseHexColor).ifEmpty { listOf(accent) }
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = 1.3.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.56f),
                        Color.White.copy(alpha = 0.12f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val cachedPaths = if (useCustom && config.strokes.isNotEmpty()) {
                        config.strokes.mapNotNull { st ->
                            if (st.isEraser || st.points.isEmpty()) null
                            else {
                                val col = parseHexColor(st.colorHex) ?: Color.White
                                val strokePx = (st.widthRatio * minOf(w, h)).coerceAtLeast(1.5f)
                                val builtPath = if (st.points.size > 1) {
                                    Path().apply {
                                        st.points.forEachIndexed { idx, (nx, ny) ->
                                            val px = nx * w
                                            val py = ny * h
                                            if (idx == 0) moveTo(px, py)
                                            else {
                                                val prevX = st.points[idx - 1].first * w
                                                val prevY = st.points[idx - 1].second * h
                                                quadraticBezierTo(prevX, prevY, (prevX + px) / 2f, (prevY + py) / 2f)
                                            }
                                        }
                                    }
                                } else null
                                Triple(st, col, strokePx to builtPath)
                            }
                        }
                    } else emptyList()

                    onDrawBehind {
                        drawIconBackgroundFast(
                            useCustom = useCustom,
                            config = config,
                            colors = resolvedColors,
                            fallbackAccent = accent,
                            cachedPaths = cachedPaths
                        )
                    }
                }
        )

        if (showForegroundLogo) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.44f
                        scaleY = 1.44f
                    }
            )
        }

        if (showShimmer && shimmerSweep > -0.45f && shimmerSweep < 1.45f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                rotate(degrees = 26f) {
                    val stripeW = size.width * 0.42f
                    val leftX = size.width * shimmerSweep - stripeW / 2f
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.36f),
                                Color.Transparent
                            ),
                            startX = leftX,
                            endX = leftX + stripeW
                        ),
                        topLeft = Offset(leftX, -size.height),
                        size = Size(stripeW, size.height * 3f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawIconBackgroundFast(
    useCustom: Boolean,
    config: CustomIconConfig,
    colors: List<Color>,
    fallbackAccent: Color,
    cachedPaths: List<Triple<IconPaintStroke, Color, Pair<Float, Path?>>>
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f

    if (!useCustom || colors.size == 1) {
        val base = if (useCustom) colors.first() else fallbackAccent
        drawRect(
            brush = Brush.linearGradient(
                listOf(
                    mixColors(base, Color.White, 0.16f),
                    base,
                    mixColors(base, Color.Black, 0.26f)
                )
            )
        )
    } else {
        when (config.gradientMode) {
            IconGradientMode.SWEEP -> {
                val loop = colors + colors.first()
                rotate(degrees = config.angleDeg, pivot = Offset(cx, cy)) {
                    val diag = kotlin.math.hypot(w, h)
                    drawCircle(
                        brush = Brush.sweepGradient(loop, center = Offset(cx, cy)),
                        radius = diag,
                        center = Offset(cx, cy)
                    )
                }
            }
            IconGradientMode.RADIAL -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = colors,
                        center = Offset(w * 0.34f, h * 0.30f),
                        radius = maxOf(w, h) * 0.92f
                    )
                )
            }
            IconGradientMode.LINEAR -> {
                val rad = config.angleDeg * PI / 180.0
                val dx = (cos(rad) * w * 0.55f).toFloat()
                val dy = (sin(rad) * h * 0.55f).toFloat()
                drawRect(
                    brush = Brush.linearGradient(
                        colors = colors,
                        start = Offset(cx - dx, cy - dy),
                        end = Offset(cx + dx, cy + dy)
                    )
                )
            }
        }
    }

    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.Black.copy(alpha = 0.14f))
        )
    )

    if (cachedPaths.isNotEmpty()) {
        cachedPaths.forEach { (st, strokeCol, pair) ->
            val (strokePx, path) = pair
            val sym = st.symmetry.coerceIn(1, 6)
            for (s in 0 until sym) {
                rotate(degrees = s * (360f / sym), pivot = Offset(cx, cy)) {
                    if (path == null) {
                        drawCircle(
                            color = strokeCol,
                            radius = strokePx / 2f,
                            center = Offset(st.points[0].first * w, st.points[0].second * h)
                        )
                    } else {
                        drawPath(
                            path = path,
                            color = strokeCol,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CustomIconMiniPaintDialog(
    fallbackAccent: Color,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val initial = remember { CustomIconStore.read(context) }

    var gradientMode by remember { mutableStateOf(initial.gradientMode) }
    val selectedColors = remember {
        mutableStateListOf<String>().apply {
            addAll(initial.colorHexes.ifEmpty { CustomIconStore.sweepPresets.first().second })
        }
    }
    var angleDeg by remember { mutableFloatStateOf(initial.angleDeg) }
    val strokes = remember {
        mutableStateListOf<IconPaintStroke>().apply { addAll(initial.strokes) }
    }
    var activeTab by remember { mutableIntStateOf(0) }
    var brushColorHex by remember { mutableStateOf("#FFFFFF") }
    var brushSizeRatio by remember { mutableFloatStateOf(0.048f) }
    var symmetryCount by remember { mutableIntStateOf(4) }
    var showLogoOverlay by remember { mutableStateOf(true) }
    var activePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }

    val previewConfig = remember(
        gradientMode,
        selectedColors.toList(),
        angleDeg,
        strokes.toList(),
        activePoints,
        brushColorHex,
        brushSizeRatio,
        symmetryCount
    ) {
        val withLive = if (activePoints.isNotEmpty()) {
            strokes.toList() + IconPaintStroke(
                points = activePoints,
                colorHex = brushColorHex,
                widthRatio = brushSizeRatio,
                symmetry = symmetryCount
            )
        } else strokes.toList()

        CustomIconConfig(
            enabled = true,
            gradientMode = gradientMode,
            colorHexes = selectedColors.toList(),
            angleDeg = angleDeg,
            strokes = withLive
        )
    }

    val brushChoices = remember {
        listOf("#FFFFFF", "#FFE066", "#38BDF8", "#F472B6", "#34D399", "#FB923C", "#A78BFA", "#18181B")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Студия иконки", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (activeTab == 0) "Круговой переход цветов и палитра"
                            else "Рисуйте пальцем прямо по сквирклу",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "Закрыть", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val canvasShape = RoundedCornerShape(42.dp)
                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .shadow(16.dp, canvasShape)
                            .clip(canvasShape)
                            .pointerInput(activeTab, brushColorHex, brushSizeRatio, symmetryCount) {
                                if (activeTab != 1) return@pointerInput
                                detectTapGestures { offset ->
                                    val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height).coerceIn(0f, 1f)
                                    strokes.add(
                                        IconPaintStroke(
                                            points = listOf(nx to ny),
                                            colorHex = brushColorHex,
                                            widthRatio = brushSizeRatio,
                                            symmetry = symmetryCount
                                        )
                                    )
                                }
                            }
                            .pointerInput(activeTab, brushColorHex, brushSizeRatio, symmetryCount) {
                                if (activeTab != 1) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                        val ny = (offset.y / size.height).coerceIn(0f, 1f)
                                        activePoints = listOf(nx to ny)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                                        val ny = (change.position.y / size.height).coerceIn(0f, 1f)
                                        activePoints = activePoints + (nx to ny)
                                    },
                                    onDragEnd = {
                                        if (activePoints.isNotEmpty()) {
                                            strokes.add(
                                                IconPaintStroke(
                                                    points = activePoints,
                                                    colorHex = brushColorHex,
                                                    widthRatio = brushSizeRatio,
                                                    symmetry = symmetryCount
                                                )
                                            )
                                            activePoints = emptyList()
                                        }
                                    },
                                    onDragCancel = { activePoints = emptyList() }
                                )
                            }
                    ) {
                        AppLauncherIconArtwork(
                            accent = fallbackAccent,
                            modifier = Modifier.fillMaxSize(),
                            shape = canvasShape,
                            overrideConfig = previewConfig,
                            showForegroundLogo = showLogoOverlay
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf(0 to "Градиент", 1 to "Мини-пейнт").forEach { (idx, title) ->
                            val selected = activeTab == idx
                            val tabBg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                animationSpec = tween(180),
                                label = "studio-tab-$idx"
                            )
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = tabBg,
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).clickable { activeTab = idx }
                            ) {
                                Text(
                                    title,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) contrastColor(MaterialTheme.colorScheme.primary)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (activeTab == 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        IconGradientMode.entries.forEach { mode ->
                            val selected = gradientMode == mode
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                ),
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).clickable { gradientMode = mode }
                            ) {
                                Text(
                                    mode.label,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Text("Готовые многоцветные переходы", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomIconStore.sweepPresets.forEach { (label, cols) ->
                            val active = selectedColors.toList() == cols
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                                    selectedColors.clear()
                                    selectedColors.addAll(cols)
                                }.padding(4.dp)
                            ) {
                                val sweepCols = cols.mapNotNull(::parseHexColor)
                                val loop = sweepCols + sweepCols.first()
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.sweepGradient(loop))
                                        .border(
                                            if (active) 2.5.dp else 1.dp,
                                            if (active) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.35f),
                                            CircleShape
                                        )
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(label, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }

                    Text("Цвета перехода (${selectedColors.size})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        selectedColors.forEachIndexed { idx, hex ->
                            val c = parseHexColor(hex) ?: Color.Gray
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                    .clickable {
                                        if (selectedColors.size > 2) selectedColors.removeAt(idx)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedColors.size > 2) {
                                    Icon(Icons.Filled.Close, contentDescription = "Убрать цвет", tint = contrastColor(c), modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                        if (selectedColors.size < 5) {
                            themeColorChoices.forEach { (_, hex) ->
                                if (hex !in selectedColors) {
                                    val c = parseHexColor(hex) ?: Color.Gray
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(c.copy(alpha = 0.85f))
                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), CircleShape)
                                            .clickable {
                                                if (selectedColors.size < 5) selectedColors.add(hex)
                                            }
                                    )
                                }
                            }
                        }
                    }

                    if (gradientMode != IconGradientMode.RADIAL) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Поворот", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${angleDeg.toInt()}°", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = angleDeg,
                            onValueChange = { angleDeg = it },
                            valueRange = -180f..180f
                        )
                    }
                } else {
                    Text("Цвет кисти", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        brushChoices.forEach { hex ->
                            val c = parseHexColor(hex) ?: Color.White
                            val sel = brushColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        if (sel) 2.5.dp else 1.dp,
                                        if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        CircleShape
                                    )
                                    .clickable { brushColorHex = hex }
                            )
                        }
                    }

                    Text("Симметрия мазка (для красивого узора)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(1 to "Обычная", 2 to "×2", 4 to "×4", 6 to "×6").forEach { (sym, lbl) ->
                            val sel = symmetryCount == sym
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, if (sel) MaterialTheme.colorScheme.primary else Color.Transparent),
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { symmetryCount = sym }
                            ) {
                                Text(
                                    lbl,
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = 12.sp,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Толщина кисти", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${(brushSizeRatio * 100).toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = brushSizeRatio,
                        onValueChange = { brushSizeRatio = it },
                        valueRange = 0.02f..0.12f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                            enabled = strokes.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Отменить мазок", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { strokes.clear() },
                            enabled = strokes.isNotEmpty(),
                            modifier = Modifier.weight(0.9f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Очистить", fontSize = 12.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            CustomIconStore.save(context, previewConfig)
                            CustomIconStore.pinCustomShortcutToHomeScreen(context, previewConfig, fallbackAccent)
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("На рабочий стол", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            CustomIconStore.save(context, previewConfig)
                            Toast.makeText(context, "Своя иконка применена!", Toast.LENGTH_SHORT).show()
                            onSaved()
                        },
                        modifier = Modifier.weight(1.2f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = contrastColor(MaterialTheme.colorScheme.primary)
                        )
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Применить", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}