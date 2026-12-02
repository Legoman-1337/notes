package ru.momnotes.app

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
private val DialogEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

internal enum class NoteExportFormat(
    val label: String,
    val ext: String,
    val subtitle: String,
    val mimeType: String
) {
    PDF("PDF документ", "pdf", "Аккуратная вёрстка с таблицами и фото", "application/pdf"),
    MARKDOWN("Markdown", "md", "Универсальный формат с разметкой", "text/markdown"),
    TEXT("Текст", "txt", "Простой читаемый текст", "text/plain"),
    HTML("Веб-страница", "html", "Со стилями и картинками для браузера", "text/html"),
    XML("XML файл", "xml", "Структурированный формат данных", "application/xml")
}

internal data class ShareTargetApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val iconBitmap: ImageBitmap?
)

@Composable
private fun NoteThemedDialogCard(
    themeId: String,
    animateBackground: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(NoteThemePalette) -> Unit
) {
    val palette = rememberNoteThemePalette(themeId)
    val noteTheme = remember(themeId) { NoteThemes.find(themeId) }
    val shape = RoundedCornerShape(28.dp)
    val appear = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(durationMillis = 200, easing = DialogEase))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 18.dp)
                .graphicsLayer {
                    val p = appear.value
                    alpha = (p * 1.8f).coerceIn(0f, 1f)
                    val s = 0.95f + 0.05f * p
                    scaleX = s
                    scaleY = s
                    translationY = (1f - p) * 12.dp.toPx()
                },
            shape = shape,
            color = palette.bg,
            border = BorderStroke(1.2.dp, palette.border),
            shadowElevation = 22.dp
        ) {
            Box(Modifier.fillMaxWidth()) {
                if (noteTheme != null) {
                    Box(Modifier.matchParentSize()) {
                        NoteThemeCanvas(
                            themeId = themeId,
                            isMiniPreview = true,
                            animated = animateBackground
                        )
                        Box(
                            Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            noteTheme.surfaceTint.copy(alpha = if (noteTheme.isDark) 0.72f else 0.78f),
                                            noteTheme.surfaceTint.copy(alpha = if (noteTheme.isDark) 0.84f else 0.86f)
                                        )
                                    )
                                )
                        )
                    }
                } else {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        mixColors(palette.bg, palette.accent, 0.08f),
                                        palette.bg
                                    )
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    content(palette)
                }
            }
        }
    }
}

private fun formatRelativeTime(targetMillis: Long): String {
    val diffMs = targetMillis - System.currentTimeMillis()
    if (diffMs <= 0L) return "время уже прошло"
    val totalMin = (diffMs / 60_000L).toInt().coerceAtLeast(1)
    val days = totalMin / (24 * 60)
    val hours = (totalMin % (24 * 60)) / 60
    val mins = totalMin % 60
    return when {
        days > 0 -> "через $days дн. $hours ч"
        hours > 0 && mins > 0 -> "через $hours ч $mins мин"
        hours > 0 -> "через $hours ч"
        else -> "через $mins мин"
    }
}

@Composable
internal fun CustomPinDialog(
    themeId: String,
    animateBackground: Boolean,
    isCreateMode: Boolean,
    expectedPin: String = "",
    title: String = if (isCreateMode) "Задать ПИН-код" else "Введите ПИН-код",
    subtitle: String? = null,
    onDismiss: () -> Unit,
    onSuccess: (enteredPin: String) -> Unit
) {
    var firstPin by remember { mutableStateOf("") }
    var digits by remember { mutableStateOf("") }
    var isConfirmStep by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }
    val pinScope = rememberCoroutineScope()
    fun triggerShake() {
        pinScope.launch {
            shakeOffset.snapTo(0f)
            listOf(-14f, 14f, -10f, 10f, -5f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(42))
            }
        }
    }

    fun pushDigit(d: String) {
        if (digits.length >= 4) return
        errorText = null

        val next = digits + d
        digits = next
        if (next.length == 4) {
            if (isCreateMode) {
                if (!isConfirmStep) {
                    firstPin = next
                    digits = ""
                    isConfirmStep = true
                } else if (next == firstPin) {
                    onSuccess(next)
                } else {
                    errorText = "ПИН-коды не совпадают, попробуйте снова"
                    digits = ""
                    triggerShake()
                }
            } else {
                if (next == expectedPin) {
                    onSuccess(next)
                } else {
                    errorText = "Неверный ПИН-код"
                    digits = ""
                    triggerShake()
                }
            }
        }
    }

    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.accent.copy(alpha = 0.22f))
                    .border(1.dp, p.accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = p.accent, modifier = Modifier.size(21.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (isCreateMode && isConfirmStep) "Повторите ПИН-код" else title,
                    color = p.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle ?: if (isCreateMode) "4 цифры для защиты личных заметок" else "Введите 4-значный код",
                    color = p.muted,
                    fontSize = 12.sp
                )
            }
            Surface(
                shape = CircleShape,
                color = p.cardBg,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .graphicsLayer { translationX = shakeOffset.value },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { idx ->
                val filled = idx < digits.length
                val dotScale by animateFloatAsState(
                    targetValue = if (filled) 1.15f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "pin-dot-scale-$idx"
                )
                val dotColor by animateColorAsState(
                    targetValue = when {
                        errorText != null -> MaterialTheme.colorScheme.error
                        filled -> p.accent
                        else -> p.muted.copy(alpha = 0.28f)
                    },
                    animationSpec = tween(150),
                    label = "pin-dot-$idx"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 9.dp)
                        .size(if (filled) 18.dp else 16.dp)
                        .graphicsLayer { scaleX = dotScale; scaleY = dotScale }
                        .clip(CircleShape)
                        .background(if (filled) dotColor else Color.Transparent)
                        .border(2.dp, dotColor, CircleShape)
                )
            }
        }

        AnimatedVisibility(visible = errorText != null) {
            Text(
                errorText.orEmpty(),
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium
            )
        }

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("Сброс", "0", "⌫")
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { key ->
                        val isAction = key == "Сброс" || key == "⌫"
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .clickable {
                                    when (key) {
                                        "Сброс" -> {
                                            digits = ""
                                            if (isCreateMode && isConfirmStep) {
                                                firstPin = ""
                                                isConfirmStep = false
                                            }
                                            errorText = null
                                        }
                                        "⌫" -> {
                                            if (digits.isNotEmpty()) digits = digits.dropLast(1)
                                            errorText = null
                                        }
                                        else -> pushDigit(key)
                                    }
                                },
                            shape = RoundedCornerShape(15.dp),
                            color = if (isAction) p.bg.copy(alpha = 0.35f) else p.cardBg,
                            border = BorderStroke(1.dp, p.border.copy(alpha = 0.42f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    color = if (isAction) p.muted else p.text,
                                    fontSize = if (key == "Сброс") 12.sp else 20.sp,
                                    fontWeight = if (isAction) FontWeight.Medium else FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CustomPhotoSourceDialog(
    themeId: String,
    animateBackground: Boolean,
    recentNotePhotos: List<String>,
    onDismiss: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onPickFromGallery: () -> Unit,
    onPickFromFiles: () -> Unit,
    onSelectExistingPhoto: (String) -> Unit
) {
    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(p.accent.copy(alpha = 0.22f))
                    .border(1.dp, p.accent.copy(alpha = 0.42f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                NoteVectorIcon("photo", p.accent, size = 22.dp)
            }
            Column(Modifier.weight(1f)) {
                Text("Добавить фото", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Снимок с камеры, галерея или фото из заметок", color = p.muted, fontSize = 12.sp)
            }
            Surface(
                shape = CircleShape,
                color = p.cardBg,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            @Composable
            fun PhotoOptionRow(iconKind: String, title: String, subtitle: String, highlighted: Boolean = false, onClick: () -> Unit) {
                Surface(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
                    shape = RoundedCornerShape(16.dp),
                    color = if (highlighted) p.accent.copy(alpha = 0.16f) else p.cardBg,
                    border = BorderStroke(1.dp, if (highlighted) p.accent.copy(alpha = 0.55f) else p.border.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            NoteVectorIcon(iconKind, p.accent, size = 20.dp)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(title, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(subtitle, color = p.muted, fontSize = 11.sp)
                        }
                        Text("›", color = p.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            PhotoOptionRow(
                iconKind = "photo",
                title = "Сделать фото камерой",
                subtitle = "Снять новый кадр и сразу вложить",
                highlighted = true,
                onClick = onTakeCameraPhoto
            )
            PhotoOptionRow(
                iconKind = "photo",
                title = "Выбрать из галереи",
                subtitle = "Фото и картинки с устройства",
                onClick = onPickFromGallery
            )
            PhotoOptionRow(
                iconKind = "folder",
                title = "Выбрать файл изображения",
                subtitle = "Из папок и загрузок (PNG, JPG, WebP)",
                onClick = onPickFromFiles
            )
        }

        if (recentNotePhotos.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Из ваших заметок", color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recentNotePhotos.take(12).forEach { path ->
                        val thumbState = remember(path) { mutableStateOf<Bitmap?>(null) }
                        LaunchedEffect(path) {
                            thumbState.value = withContext(Dispatchers.IO) { decodeThumbnail(path) }
                        }
                        val bmp = thumbState.value
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Фото из заметки",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, p.border.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                    .clickable { onSelectExistingPhoto(path) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CustomPhotoViewerDialog(
    themeId: String,
    photoPaths: List<String>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onSaveToGallery: (String) -> Unit,
    onSharePhoto: (String) -> Unit,
    onDeletePhoto: (Int) -> Unit
) {
    if (photoPaths.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val palette = rememberNoteThemePalette(themeId)
    var currentIndex by remember(photoPaths.size) {
        mutableIntStateOf(initialIndex.coerceIn(0, photoPaths.lastIndex))
    }
    val currentPath = photoPaths.getOrElse(currentIndex) { photoPaths.first() }
    var showChrome by remember { mutableStateOf(true) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var confirmDelete by remember { mutableStateOf(false) }

    val fullBitmapState = remember(currentPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(currentPath) {
        scale = 1f
        offset = Offset.Zero
        fullBitmapState.value = null
        fullBitmapState.value = withContext(Dispatchers.IO) { decodeFullPreview(currentPath) }
    }

    val fileInfo = remember(currentPath) {
        val f = File(currentPath)
        val kb = (f.length() / 1024L).coerceAtLeast(1L)
        if (kb >= 1024L) String.format(Locale.US, "%.1f МБ", kb / 1024f) else "$kb КБ"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            mixColors(Color(0xFF0A0D0B), palette.accent, 0.08f),
                            Color(0xFF070908),
                            mixColors(Color(0xFF0A0D0B), palette.accent, 0.06f)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(currentPath) {
                        detectTapGestures(
                            onTap = { showChrome = !showChrome },
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.4f
                                }
                            }
                        )
                    }
                    .pointerInput(currentPath) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4.5f)
                            scale = nextScale
                            if (nextScale > 1.02f) {
                                offset += pan
                            } else {
                                offset = Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentPath to fullBitmapState.value,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                    label = "photo-viewer-switch",
                    modifier = Modifier.fillMaxSize()
                ) { (_, bmp) ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Фотография",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offset.x
                                        translationY = offset.y
                                    }
                            )
                        } else {
                            CircularProgressIndicator(color = palette.accent)
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xCC131916),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onDismiss)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Фото ${currentIndex + 1} из ${photoPaths.size}",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Размер: $fileInfo · Двойной тап для зума",
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 11.sp
                            )
                        }
                        if (scale > 1.05f) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.accent.copy(alpha = 0.25f),
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                                    scale = 1f
                                    offset = Offset.Zero
                                }
                            ) {
                                Text(
                                    "${(scale * 100).toInt()}%",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = palette.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xCC131916),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.32f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (photoPaths.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = if (currentIndex > 0) 0.16f else 0.06f),
                                    modifier = Modifier.size(34.dp).clip(CircleShape).clickable(enabled = currentIndex > 0) {
                                        currentIndex--
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("‹", color = Color.White.copy(alpha = if (currentIndex > 0) 1f else 0.35f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Row(
                                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    photoPaths.forEachIndexed { idx, path ->
                                        val selected = idx == currentIndex
                                        val thumbState = remember(path) { mutableStateOf<Bitmap?>(null) }
                                        LaunchedEffect(path) {
                                            thumbState.value = withContext(Dispatchers.IO) { decodeThumbnail(path) }
                                        }
                                        val thumb = thumbState.value
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) palette.accent else Color.White.copy(alpha = 0.25f),
                                                    shape = RoundedCornerShape(11.dp)
                                                )
                                                .clickable { currentIndex = idx }
                                        ) {
                                            if (thumb != null) {
                                                Image(
                                                    bitmap = thumb.asImageBitmap(),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = if (currentIndex < photoPaths.lastIndex) 0.16f else 0.06f),
                                    modifier = Modifier.size(34.dp).clip(CircleShape).clickable(enabled = currentIndex < photoPaths.lastIndex) {
                                        currentIndex++
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("›", color = Color.White.copy(alpha = if (currentIndex < photoPaths.lastIndex) 1f else 0.35f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSaveToGallery(currentPath) },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.12f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    NoteVectorIcon("download", palette.accent, size = 17.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text("В галерею", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSharePhoto(currentPath) },
                                shape = RoundedCornerShape(14.dp),
                                color = palette.accent
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    NoteVectorIcon("share", contrastColor(palette.accent), size = 17.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Поделиться", color = contrastColor(palette.accent), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { confirmDelete = true },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.22f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Удалить фото", tint = Color(0xFFFF8A80), modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (confirmDelete) {
            CustomConfirmDialog(
                title = "Удалить фото?",
                message = "Эта фотография будет убрана из заметки.",
                confirmText = "Удалить",
                isDanger = true,
                themeId = themeId,
                animateBackground = false,
                onDismiss = { confirmDelete = false },
                onConfirm = {
                    val removeAt = currentIndex
                    confirmDelete = false
                    onDeletePhoto(removeAt)
                    if (photoPaths.size <= 1) {
                        onDismiss()
                    } else if (currentIndex >= photoPaths.size - 1) {
                        currentIndex = (photoPaths.size - 2).coerceAtLeast(0)
                    }
                }
            )
        }
    }
}

@Composable
internal fun CustomSelectNotePluginsDialog(
    themeId: String,
    animateBackground: Boolean,
    availablePlugins: List<PluginMeta>,
    initialSelectedIds: List<String>,
    initialRememberChoice: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (selectedIds: List<String>, rememberChoice: Boolean) -> Unit
) {
    val availableIdSet = remember(availablePlugins) { availablePlugins.map { it.id }.toSet() }
    val selectedIds = remember(availablePlugins, initialSelectedIds) {
        mutableStateListOf<String>().apply {
            addAll(initialSelectedIds.filter { it in availableIdSet }.distinct())
        }
    }
    var rememberChoice by remember(initialRememberChoice) { mutableStateOf(initialRememberChoice) }

    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(p.accent.copy(alpha = 0.22f))
                    .border(1.dp, p.accent.copy(alpha = 0.42f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("🧩", fontSize = 22.sp)
            }
            Column(Modifier.weight(1f)) {
                Text("Плагины в заметке", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Отметьте инструменты, которые хотите добавить", color = p.muted, fontSize = 12.sp)
            }
            Surface(
                shape = CircleShape,
                color = p.cardBg,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 265.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            availablePlugins.forEach { plugin ->
                val isChecked = plugin.id in selectedIds
                val rowBg by animateColorAsState(
                    targetValue = if (isChecked) p.accent.copy(alpha = 0.16f) else p.cardBg,
                    animationSpec = tween(180, easing = DialogEase),
                    label = "np-row-bg"
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .clickable {
                            if (isChecked) selectedIds.remove(plugin.id) else selectedIds.add(plugin.id)
                        },
                    shape = RoundedCornerShape(15.dp),
                    color = rowBg,
                    border = BorderStroke(1.dp, if (isChecked) p.accent else p.border.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(p.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(plugin.icon, fontSize = 18.sp)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                plugin.name,
                                color = p.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (plugin.description.isNotBlank()) {
                                Text(
                                    plugin.description,
                                    color = p.muted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        val cbScale by animateFloatAsState(
                            targetValue = if (isChecked) 1.08f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "np-cb-${plugin.id}"
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer { scaleX = cbScale; scaleY = cbScale }
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isChecked) p.accent else Color.Transparent)
                                .border(
                                    width = 1.5.dp,
                                    color = if (isChecked) p.accent else p.muted.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChecked) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = contrastColor(p.accent),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(15.dp))
                .clickable { rememberChoice = !rememberChoice },
            shape = RoundedCornerShape(15.dp),
            color = p.cardBg,
            border = BorderStroke(1.dp, p.border.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        "Запомнить выбор",
                        color = p.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (rememberChoice) "Эти галочки сохранятся для следующей заметки"
                        else "Одноразово — при следующем «+» список будет чистым",
                        color = p.muted,
                        fontSize = 11.sp
                    )
                }
                Switch(checked = rememberChoice, onCheckedChange = { rememberChoice = it })
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(0.95f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onConfirm(emptyList(), rememberChoice) },
                shape = RoundedCornerShape(14.dp),
                color = p.cardBg,
                border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Пустая", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
            Button(
                onClick = { onConfirm(selectedIds.toList(), rememberChoice) },
                modifier = Modifier.weight(1.45f).height(46.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.accent,
                    contentColor = contrastColor(p.accent)
                )
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (selectedIds.isEmpty()) "Создать заметку" else "Создать (${selectedIds.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun CustomShareExportDialog(
    themeId: String,
    animateBackground: Boolean,
    noteTitle: String,
    onDismiss: () -> Unit,
    onSendToApp: (NoteExportFormat) -> Unit,
    onSaveToDownloads: (NoteExportFormat) -> Unit,
    onCopyContent: (NoteExportFormat) -> Unit
) {
    var selectedFormat by remember { mutableStateOf(NoteExportFormat.PDF) }

    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(p.accent.copy(alpha = 0.22f))
                    .border(1.dp, p.accent.copy(alpha = 0.42f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                NoteVectorIcon("share", p.accent, size = 22.dp)
            }
            Column(Modifier.weight(1f)) {
                Text("Поделиться и экспорт", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(
                    noteTitle.ifBlank { "Без названия" },
                    color = p.muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = p.cardBg,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("Формат файла", color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                NoteExportFormat.entries.forEach { format ->
                    val selected = selectedFormat == format
                    val chipBg by animateColorAsState(
                        targetValue = if (selected) p.accent else p.cardBg,
                        animationSpec = tween(200, easing = DialogEase),
                        label = "exp-fmt-bg"
                    )
                    val chipScale by animateFloatAsState(
                        targetValue = if (selected) 1.04f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "exp-fmt-scale"
                    )
                    Surface(
                        modifier = Modifier
                            .graphicsLayer { scaleX = chipScale; scaleY = chipScale }
                            .clip(RoundedCornerShape(13.dp))
                            .clickable { selectedFormat = format },
                        shape = RoundedCornerShape(13.dp),
                        color = chipBg,
                        border = BorderStroke(1.dp, if (selected) p.accent else p.border.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                ".${format.ext.uppercase()}",
                                color = if (selected) contrastColor(p.accent) else p.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                format.label,
                                color = if (selected) contrastColor(p.accent).copy(alpha = 0.85f) else p.muted,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = p.cardBg,
                border = BorderStroke(1.dp, p.border.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    selectedFormat.subtitle,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = p.muted,
                    fontSize = 12.sp
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onSendToApp(selectedFormat) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.accent,
                    contentColor = contrastColor(p.accent)
                )
            ) {
                NoteVectorIcon("share", contrastColor(p.accent), size = 18.dp)
                Spacer(Modifier.width(8.dp))
                Text("Отправить в приложение (.${selectedFormat.ext})", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSaveToDownloads(selectedFormat) },
                    shape = RoundedCornerShape(14.dp),
                    color = p.cardBg,
                    border = BorderStroke(1.dp, p.border.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        NoteVectorIcon("download", p.accent, size = 17.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("В Загрузки", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onCopyContent(selectedFormat) },
                    shape = RoundedCornerShape(14.dp),
                    color = p.cardBg,
                    border = BorderStroke(1.dp, p.border.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        NoteVectorIcon("copy", p.accent, size = 17.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Скопировать", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CustomAndroidAppPickerDialog(
    themeId: String,
    animateBackground: Boolean,
    title: String,
    subtitle: String,
    apps: List<ShareTargetApp>,
    onCopyInstead: () -> Unit,
    onSelectApp: (ShareTargetApp) -> Unit,
    onDismiss: () -> Unit,
    onOpenSystemChooser: (() -> Unit)? = null
) {
    var filter by remember { mutableStateOf("") }
    val filtered = remember(apps, filter) {
        val q = filter.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) apps else apps.filter { it.label.lowercase(Locale.getDefault()).contains(q) }
    }

    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(p.accent.copy(alpha = 0.20f))
                    .border(1.dp, p.accent.copy(alpha = 0.40f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                NoteVectorIcon("share", p.accent, size = 20.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = p.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(
                shape = CircleShape,
                color = p.cardBg,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (apps.size > 6) {
            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Найти приложение…", color = p.muted.copy(alpha = 0.7f), fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = p.muted, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (filter.isNotEmpty()) {
                        IconButton(onClick = { filter = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Очистить", tint = p.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = p.text,
                    unfocusedTextColor = p.text,
                    focusedContainerColor = p.cardBg,
                    unfocusedContainerColor = p.cardBg,
                    focusedBorderColor = p.accent,
                    unfocusedBorderColor = p.border.copy(alpha = 0.45f)
                )
            )
        }

        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = p.cardBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (apps.isEmpty()) "Приложения не найдены — нажмите «Системное меню» ниже." else "По запросу «$filter» ничего не найдено.",
                    modifier = Modifier.padding(16.dp),
                    color = p.muted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                filtered.forEach { app ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(15.dp))
                            .clickable { onSelectApp(app) },
                        shape = RoundedCornerShape(15.dp),
                        color = p.cardBg,
                        border = BorderStroke(1.dp, p.border.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (app.iconBitmap != null) {
                                Image(
                                    bitmap = app.iconBitmap,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(p.accent.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        app.label.take(1).uppercase(Locale.getDefault()),
                                        color = p.accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                            Text(
                                app.label,
                                modifier = Modifier.weight(1f),
                                color = p.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("›", color = p.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onCopyInstead),
                    shape = RoundedCornerShape(14.dp),
                    color = p.accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, p.accent.copy(alpha = 0.4f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        NoteVectorIcon("copy", p.accent, size = 16.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("Скопировать", color = p.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(0.8f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onDismiss),
                    shape = RoundedCornerShape(14.dp),
                    color = p.cardBg
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Закрыть", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            if (onOpenSystemChooser != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .clickable(onClick = onOpenSystemChooser),
                    shape = RoundedCornerShape(13.dp),
                    color = p.cardBg,
                    border = BorderStroke(1.dp, p.border.copy(alpha = 0.35f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Все приложения (системное меню)", color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CustomAiShareDialog(
    themeId: String,
    animateBackground: Boolean,
    assistant: String,
    isAppInstalled: Boolean,
    onOpenApp: () -> Unit,
    onOpenWeb: () -> Unit,
    onChooseOtherApp: () -> Unit,
    onCopyPrompt: () -> Unit,
    onDismiss: () -> Unit
) {
    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(p.accent.copy(alpha = 0.18f))
                    .border(1.dp, p.accent.copy(alpha = 0.40f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                AiAssistantIcon(assistant, size = 26.dp, mutedTint = p.accent)
            }
            Column(Modifier.weight(1f)) {
                Text("Отправка в $assistant", color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (isAppInstalled) "Запрос уже скопирован в буфер"
                    else "Приложение $assistant не установлено",
                    color = p.muted,
                    fontSize = 12.sp
                )
            }
            Surface(
                shape = CircleShape,
                color = p.cardBg,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isAppInstalled) {
                Button(
                    onClick = onOpenApp,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = contrastColor(p.accent))
                ) {
                    Text("Открыть приложение $assistant", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onOpenWeb,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = contrastColor(p.accent))
                ) {
                    Text("Открыть $assistant в браузере", fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onChooseOtherApp),
                shape = RoundedCornerShape(14.dp),
                color = p.cardBg,
                border = BorderStroke(1.dp, p.border.copy(alpha = 0.50f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Выбрать другое приложение…", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onCopyPrompt),
                shape = RoundedCornerShape(14.dp),
                color = p.cardBg,
                border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    NoteVectorIcon("copy", p.accent, size = 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("Только скопировать запрос", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
internal fun CustomReminderDialog(
    themeId: String,
    animateBackground: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val minuteFocusRequester = remember { FocusRequester() }

    var selectedMillis by remember {
        val cal = Calendar.getInstance().apply {
            add(Calendar.MINUTE, 15)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        mutableLongStateOf(cal.timeInMillis)
    }
    var hourText by remember {
        val h = Calendar.getInstance().apply { timeInMillis = selectedMillis }.get(Calendar.HOUR_OF_DAY)
        mutableStateOf(h.toString().padStart(2, '0'))
    }
    var minuteText by remember {
        val m = Calendar.getInstance().apply { timeInMillis = selectedMillis }.get(Calendar.MINUTE)
        mutableStateOf(m.toString().padStart(2, '0'))
    }
    var reminderType by remember { mutableStateOf("Уведомление и будильник") }

    val cal = remember(selectedMillis) {
        Calendar.getInstance().apply { timeInMillis = selectedMillis }
    }
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val monthName = remember(selectedMillis) {
        SimpleDateFormat("MMM", Locale("ru")).format(Date(selectedMillis)).replace(".", "")
    }
    val year = cal.get(Calendar.YEAR)

    val parsedHour = hourText.toIntOrNull()?.takeIf { it in 0..23 }
    val parsedMinute = minuteText.toIntOrNull()?.takeIf { it in 0..59 }
    val isTimeValid = parsedHour != null && parsedMinute != null
    val isFuture = selectedMillis > System.currentTimeMillis()
    val canConfirm = isTimeValid && isFuture

    fun updateHourMinuteInMillis(h: Int, m: Int) {
        val updated = Calendar.getInstance().apply {
            timeInMillis = selectedMillis
            set(Calendar.HOUR_OF_DAY, h.coerceIn(0, 23))
            set(Calendar.MINUTE, m.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        selectedMillis = updated.timeInMillis
    }

    fun syncFromMillis(millis: Long) {
        selectedMillis = millis
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        hourText = c.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        minuteText = c.get(Calendar.MINUTE).toString().padStart(2, '0')
    }

    fun shiftField(field: Int, amount: Int) {
        val updated = Calendar.getInstance().apply {
            timeInMillis = selectedMillis
            add(field, amount)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        syncFromMillis(updated.timeInMillis)
    }

    fun applyQuickMinutes(minutes: Int) {
        val updated = Calendar.getInstance().apply {
            add(Calendar.MINUTE, minutes)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        syncFromMillis(updated.timeInMillis)
    }

    fun applyDayHour(addDays: Int, targetHour: Int, targetMinute: Int = 0) {
        val updated = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, addDays)
            set(Calendar.HOUR_OF_DAY, targetHour)
            set(Calendar.MINUTE, targetMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        syncFromMillis(updated.timeInMillis)
    }

    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(p.accent.copy(alpha = 0.22f))
                    .border(1.dp, p.accent.copy(alpha = 0.42f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                NoteVectorIcon("bell", p.accent, size = 23.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "Напоминание",
                    color = p.text,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (!isTimeValid) "Введите часы и минуты"
                    else "${formatReminderDate(selectedMillis)} · ${formatRelativeTime(selectedMillis)}",
                    color = if (canConfirm) p.accent else MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = p.cardBg,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            listOf(
                "+ 10 мин" to { applyQuickMinutes(10) },
                "+ 30 мин" to { applyQuickMinutes(30) },
                "+ 1 час" to { applyQuickMinutes(60) },
                "Сегодня 18:00" to { applyDayHour(0, 18, 0) },
                "Завтра 09:00" to { applyDayHour(1, 9, 0) },
                "Завтра 20:00" to { applyDayHour(1, 20, 0) }
            ).forEach { (label, action) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = p.cardBg,
                    border = BorderStroke(1.dp, p.border.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            focusManager.clearFocus()
                            action()
                        }
                ) {
                    Text(
                        label,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        color = p.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = p.cardBg,
            border = BorderStroke(1.dp, p.border.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeNumberInputBox(
                        value = hourText,
                        label = "Часы (0–23)",
                        palette = p,
                        imeAction = ImeAction.Next,
                        onImeAction = { minuteFocusRequester.requestFocus() },
                        onValueChange = { raw ->
                            val digits = raw.filter(Char::isDigit).take(2)
                            val normalized = if (digits.length == 2 && (digits.toIntOrNull() ?: 0) > 23) "23" else digits
                            hourText = normalized
                            val h = normalized.toIntOrNull()
                            val m = minuteText.toIntOrNull()
                            if (h != null && h in 0..23 && m != null && m in 0..59) {
                                updateHourMinuteInMillis(h, m)
                            }
                        },
                        onFocusLost = {
                            val h = (hourText.toIntOrNull() ?: 0).coerceIn(0, 23)
                            hourText = h.toString().padStart(2, '0')
                            val m = (minuteText.toIntOrNull() ?: cal.get(Calendar.MINUTE)).coerceIn(0, 59)
                            updateHourMinuteInMillis(h, m)
                        }
                    )
                    Text(
                        ":",
                        color = p.accent,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).padding(bottom = 16.dp)
                    )
                    TimeNumberInputBox(
                        value = minuteText,
                        label = "Минуты (0–59)",
                        palette = p,
                        imeAction = ImeAction.Done,
                        onImeAction = { focusManager.clearFocus() },
                        modifier = Modifier.focusRequester(minuteFocusRequester),
                        onValueChange = { raw ->
                            val digits = raw.filter(Char::isDigit).take(2)
                            val normalized = if (digits.length == 2 && (digits.toIntOrNull() ?: 0) > 59) "59" else digits
                            minuteText = normalized
                            val h = hourText.toIntOrNull()
                            val m = normalized.toIntOrNull()
                            if (h != null && h in 0..23 && m != null && m in 0..59) {
                                updateHourMinuteInMillis(h, m)
                            }
                        },
                        onFocusLost = {
                            val m = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
                            minuteText = m.toString().padStart(2, '0')
                            val h = (hourText.toIntOrNull() ?: cal.get(Calendar.HOUR_OF_DAY)).coerceIn(0, 23)
                            updateHourMinuteInMillis(h, m)
                        }
                    )
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(p.muted.copy(alpha = 0.16f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DateChipStepper(
                        text = "$day",
                        sub = "День",
                        palette = p,
                        onMinus = { shiftField(Calendar.DAY_OF_MONTH, -1) },
                        onPlus = { shiftField(Calendar.DAY_OF_MONTH, 1) },
                        modifier = Modifier.weight(1f)
                    )
                    DateChipStepper(
                        text = monthName,
                        sub = "Месяц",
                        palette = p,
                        onMinus = { shiftField(Calendar.MONTH, -1) },
                        onPlus = { shiftField(Calendar.MONTH, 1) },
                        modifier = Modifier.weight(1.1f)
                    )
                    DateChipStepper(
                        text = "$year",
                        sub = "Год",
                        palette = p,
                        onMinus = { shiftField(Calendar.YEAR, -1) },
                        onPlus = { shiftField(Calendar.YEAR, 1) },
                        modifier = Modifier.weight(1.15f)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Как напомнить",
                color = p.muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf(
                    "Уведомление" to "Тихо",
                    "Будильник" to "Будильник",
                    "Уведомление и будильник" to "Оба"
                ).forEach { (typeValue, shortLabel) ->
                    val selected = reminderType == typeValue
                    val chipBg by animateColorAsState(
                        targetValue = if (selected) p.accent else p.cardBg,
                        animationSpec = tween(200),
                        label = "rem-type-bg"
                    )
                    val chipScale by animateFloatAsState(
                        targetValue = if (selected) 1.03f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "rem-type-scale"
                    )
                    val fg = if (selected) contrastColor(p.accent) else p.text
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer { scaleX = chipScale; scaleY = chipScale }
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { reminderType = typeValue },
                        shape = RoundedCornerShape(14.dp),
                        color = chipBg,
                        border = BorderStroke(1.dp, if (selected) p.accent else p.border.copy(alpha = 0.5f))
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 11.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                shortLabel,
                                color = fg,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = !canConfirm) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (!isTimeValid) "Введите часы (0–23) и минуты (0–59)"
                    else "Выберите дату и время в будущем",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(0.9f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .clickable(onClick = onDismiss),
                shape = RoundedCornerShape(15.dp),
                color = p.cardBg,
                border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Отмена", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
            Button(
                onClick = {
                    val h = parsedHour ?: return@Button
                    val m = parsedMinute ?: return@Button
                    updateHourMinuteInMillis(h, m)
                    if (selectedMillis > System.currentTimeMillis()) {
                        onConfirm(selectedMillis, reminderType)
                    }
                },
                enabled = canConfirm,
                modifier = Modifier
                    .weight(1.4f)
                    .height(46.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.accent,
                    contentColor = contrastColor(p.accent)
                )
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Поставить", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TimeNumberInputBox(
    value: String,
    label: String,
    palette: NoteThemePalette,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    onValueChange: (String) -> Unit,
    onFocusLost: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val boxBorder by animateColorAsState(
        targetValue = if (focused) palette.accent else palette.border.copy(alpha = 0.55f),
        animationSpec = tween(180),
        label = "time-input-border"
    )
    val boxBg by animateColorAsState(
        targetValue = if (focused) {
            palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.12f)
        } else {
            palette.bg.copy(alpha = if (palette.isDark) 0.46f else 0.78f)
        },
        animationSpec = tween(180),
        label = "time-input-bg"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            modifier = modifier
                .size(width = 88.dp, height = 60.dp)
                .onFocusChanged { state ->
                    if (focused && !state.isFocused) {
                        onFocusLost()
                    }
                    focused = state.isFocused
                },
            shape = RoundedCornerShape(16.dp),
            color = boxBg,
            border = BorderStroke(if (focused) 2.dp else 1.dp, boxBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.text,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onImeAction() },
                        onDone = { onImeAction() }
                    ),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.Center) {
                            if (value.isEmpty()) {
                                Text(
                                    "00",
                                    color = palette.muted.copy(alpha = 0.4f),
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                            inner()
                        }
                    }
                )
            }
        }
        Text(label, color = if (focused) palette.accent else palette.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DateChipStepper(
    text: String,
    sub: String,
    palette: NoteThemePalette,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.bg.copy(alpha = if (palette.isDark) 0.42f else 0.72f),
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(sub, color = palette.muted, fontSize = 10.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "‹",
                    color = palette.accent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onMinus)
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                )
                Text(
                    text,
                    color = palette.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    "›",
                    color = palette.accent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onPlus)
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
internal fun CustomNewSectionDialog(
    existingCategories: List<String>,
    themeId: String = "",
    animateBackground: Boolean = false,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    val trimmed = name.trim()
    val isDuplicate = trimmed.isNotEmpty() && existingCategories.any { it.equals(trimmed, ignoreCase = true) }
    val canCreate = trimmed.isNotEmpty() && !isDuplicate
    val suggestions = remember(existingCategories) {
        listOf("Идеи", "Покупки", "Работа", "Семья", "Учёба", "Здоровье", "Финансы", "Планы")
            .filter { s -> existingCategories.none { it.equals(s, ignoreCase = true) } }
    }

    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(p.accent.copy(alpha = 0.18f))
                    .border(1.dp, p.accent.copy(alpha = 0.40f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = p.accent, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Новый раздел", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Появится вверху на панели вкладок", color = p.muted, fontSize = 12.sp)
            }
            Surface(
                shape = CircleShape,
                color = p.cardBg,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Например: Покупки или Идеи", color = p.muted.copy(alpha = 0.65f)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            trailingIcon = {
                if (name.isNotEmpty()) {
                    IconButton(onClick = { name = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Очистить", modifier = Modifier.size(18.dp))
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.text,
                unfocusedTextColor = p.text,
                focusedContainerColor = p.cardBg,
                unfocusedContainerColor = p.cardBg,
                focusedBorderColor = p.accent,
                unfocusedBorderColor = p.border.copy(alpha = 0.55f)
            )
        )

        if (suggestions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Быстрые варианты", color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    suggestions.forEach { preset ->
                        val active = trimmed.equals(preset, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) p.accent.copy(alpha = 0.22f) else p.cardBg,
                            border = BorderStroke(1.dp, if (active) p.accent else p.border.copy(alpha = 0.5f)),
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { name = preset }
                        ) {
                            Text(
                                preset,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                color = if (active) p.accent else p.text,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = isDuplicate) {
            Text(
                "Раздел с таким названием уже существует",
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(0.9f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .clickable(onClick = onDismiss),
                shape = RoundedCornerShape(15.dp),
                color = p.cardBg,
                border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Отмена", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
            Button(
                onClick = { if (canCreate) onCreate(trimmed) },
                enabled = canCreate,
                modifier = Modifier.weight(1.4f).height(46.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.accent,
                    contentColor = contrastColor(p.accent)
                )
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Создать", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun CustomConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    isDanger: Boolean = true,
    themeId: String = "",
    animateBackground: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        val actionColor = if (isDanger) MaterialTheme.colorScheme.error else p.accent
        Text(title, color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(message, color = p.muted, fontSize = 14.sp, lineHeight = 20.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onDismiss),
                shape = RoundedCornerShape(14.dp),
                color = p.cardBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Отмена", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = actionColor,
                    contentColor = contrastColor(actionColor)
                )
            ) {
                Text(confirmText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun CustomExitSaveDialog(
    themeId: String,
    animateBackground: Boolean,
    canSave: Boolean,
    onStay: () -> Unit,
    onDiscard: () -> Unit,
    onSave: () -> Unit
) {
    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onStay
    ) { p ->
        Text("Сохранить заметку?", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(
            "В заметке есть несохранённые изменения. Можно сохранить их или выйти без сохранения.",
            color = p.muted,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canSave) {
                Button(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.accent,
                        contentColor = contrastColor(p.accent)
                    )
                ) {
                    Text("Сохранить и выйти", fontWeight = FontWeight.Bold)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onStay),
                    shape = RoundedCornerShape(14.dp),
                    color = p.cardBg,
                    border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Остаться", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onDiscard),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Не сохранять", color = MaterialTheme.colorScheme.error, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CustomInsertMenuDialog(
    themeId: String,
    animateBackground: Boolean,
    onDismiss: () -> Unit,
    onTable: () -> Unit,
    onLink: () -> Unit,
    onFile: () -> Unit,
    onAttachNote: () -> Unit,
    onChecklist: (() -> Unit)? = null,
    onPlugins: (() -> Unit)? = null
) {
    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Добавить в заметку", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Surface(
                shape = CircleShape,
                color = p.cardBg,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            @Composable
            fun InsertRow(title: String, subtitle: String, iconKind: String?, emoji: String? = null, onClick: () -> Unit) {
                Surface(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
                    shape = RoundedCornerShape(16.dp),
                    color = p.cardBg,
                    border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(p.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                emoji != null -> Text(emoji, fontSize = 18.sp)
                                iconKind != null -> NoteVectorIcon(iconKind, p.accent, size = 19.dp)
                                else -> Icon(Icons.Filled.Create, contentDescription = null, tint = p.accent, modifier = Modifier.size(19.dp))
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(title, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(subtitle, color = p.muted, fontSize = 11.sp)
                        }
                    }
                }
            }

            if (onChecklist != null) {
                InsertRow("Чек-лист (список дел)", "Галочки для покупок, дел и задач", null, emoji = "☑️", onClick = onChecklist)
            }
            if (onPlugins != null) {
                InsertRow("Плагин внутрь заметки", "Таймер, бюджет, трекеры и другие", null, emoji = "🧩", onClick = onPlugins)
            }
            InsertRow("Таблицу", "Строки и столбцы прямо внутри заметки", "table", onClick = onTable)
            InsertRow("Гиперссылку", "Кликабельная ссылка на сайт", "share", onClick = onLink)
            InsertRow("Файл или документ", "Прикрепить PDF, документ или архив", "clip", onClick = onFile)
            InsertRow("Другую заметку", "Вставить текст из сохранённой заметки", null, onClick = onAttachNote)
        }
    }
}

@Composable
internal fun CustomTableSizeDialog(
    themeId: String,
    animateBackground: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (rows: Int, cols: Int) -> Unit
) {
    var rows by remember { mutableIntStateOf(3) }
    var cols by remember { mutableIntStateOf(3) }

    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Text("Новая таблица", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = p.cardBg,
            border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(rows.coerceAtMost(6)) { r ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        repeat(cols) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (r == 0) p.accent.copy(alpha = 0.35f)
                                        else p.text.copy(alpha = 0.14f)
                                    )
                            )
                        }
                    }
                }
                if (rows > 6) {
                    Text("+ ещё ${rows - 6} стр.", color = p.muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DateChipStepper(
                text = "$rows",
                sub = "Строк (1–12)",
                palette = p,
                onMinus = { rows = (rows - 1).coerceAtLeast(1) },
                onPlus = { rows = (rows + 1).coerceAtMost(12) },
                modifier = Modifier.weight(1f)
            )
            DateChipStepper(
                text = "$cols",
                sub = "Столбцов (1–8)",
                palette = p,
                onMinus = { cols = (cols - 1).coerceAtLeast(1) },
                onPlus = { cols = (cols + 1).coerceAtMost(8) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(0.9f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onDismiss),
                shape = RoundedCornerShape(14.dp),
                color = p.cardBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Отмена", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
            Button(
                onClick = { onConfirm(rows, cols) },
                modifier = Modifier.weight(1.4f).height(44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.accent,
                    contentColor = contrastColor(p.accent)
                )
            ) {
                Text("Создать $rows×$cols", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun CustomLinkDialog(
    themeId: String,
    animateBackground: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (label: String, url: String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    val valid = url.startsWith("https://") || url.startsWith("http://")

    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Text("Вставить ссылку", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Текст ссылки", color = p.muted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.text,
                unfocusedTextColor = p.text,
                focusedContainerColor = p.cardBg,
                unfocusedContainerColor = p.cardBg,
                focusedBorderColor = p.accent,
                unfocusedBorderColor = p.border.copy(alpha = 0.5f)
            )
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Адрес (https://…)", color = p.muted) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.text,
                unfocusedTextColor = p.text,
                focusedContainerColor = p.cardBg,
                unfocusedContainerColor = p.cardBg,
                focusedBorderColor = p.accent,
                unfocusedBorderColor = p.border.copy(alpha = 0.5f)
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(0.9f).height(44.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onDismiss),
                shape = RoundedCornerShape(14.dp),
                color = p.cardBg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Отмена", color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
            Button(
                onClick = { onConfirm(label.ifBlank { url }, url) },
                enabled = valid,
                modifier = Modifier.weight(1.3f).height(44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.accent,
                    contentColor = contrastColor(p.accent)
                )
            ) {
                Text("Вставить", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun CustomAttachNoteDialog(
    themeId: String,
    animateBackground: Boolean,
    otherNotes: List<Note>,
    onDismiss: () -> Unit,
    onSelect: (Note) -> Unit
) {
    NoteThemedDialogCard(
        themeId = themeId,
        animateBackground = animateBackground,
        onDismiss = onDismiss
    ) { p ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Вложить заметку", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Surface(
                shape = CircleShape,
                color = p.cardBg,
                modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = p.muted, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (otherNotes.isEmpty()) {
            Text("Пока нет других сохранённых заметок.", color = p.muted, fontSize = 14.sp)
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                otherNotes.take(12).forEach { saved ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSelect(saved) },
                        shape = RoundedCornerShape(14.dp),
                        color = p.cardBg,
                        border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f))
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                saved.title.ifBlank { "Без названия" },
                                color = p.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${saved.category} · ${RichTextDocument.plainText(saved.body).take(60)}".trimEnd(),
                                color = p.muted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
            Text("Закрыть", color = p.accent, fontWeight = FontWeight.SemiBold)
        }
    }
}