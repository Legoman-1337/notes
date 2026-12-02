package ru.momnotes.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

private sealed class PluginWebDialog {
    data class Alert(val title: String, val message: String, val result: JsResult) : PluginWebDialog()
    data class Confirm(val title: String, val message: String, val result: JsResult) : PluginWebDialog()
    data class Prompt(val title: String, val message: String, val defaultVal: String, val result: JsPromptResult) : PluginWebDialog()
}

private data class PluginSelectOption(
    val value: String,
    val label: String,
    val disabled: Boolean = false,
    val group: String = ""
)

private sealed class PluginPickerRequest {
    abstract val pickerId: String
    abstract val title: String

    data class Date(
        override val pickerId: String,
        override val title: String,
        val currentValue: String,
        val minValue: String,
        val maxValue: String
    ) : PluginPickerRequest()

    data class Time(
        override val pickerId: String,
        override val title: String,
        val currentValue: String
    ) : PluginPickerRequest()

    data class DateTime(
        override val pickerId: String,
        override val title: String,
        val currentValue: String
    ) : PluginPickerRequest()

    data class Month(
        override val pickerId: String,
        override val title: String,
        val currentValue: String
    ) : PluginPickerRequest()

    data class Select(
        override val pickerId: String,
        override val title: String,
        val options: List<PluginSelectOption>,
        val currentValue: String
    ) : PluginPickerRequest()

    data class ColorPick(
        override val pickerId: String,
        override val title: String,
        val currentValue: String
    ) : PluginPickerRequest()
}

private fun cancelWebDialogResult(dialog: PluginWebDialog?) {
    if (dialog == null) return
    runCatching {
        when (dialog) {
            is PluginWebDialog.Alert -> dialog.result.cancel()
            is PluginWebDialog.Confirm -> dialog.result.cancel()
            is PluginWebDialog.Prompt -> dialog.result.cancel()
        }
    }
}

private fun dispatchPickerResultToWebView(webView: WebView?, pickerId: String, value: String?) {
    if (webView == null) return
    val js = if (value == null) {
        "window.__momCancelPicker && window.__momCancelPicker(${JSONObject.quote(pickerId)});"
    } else {
        "window.__momResolvePicker && window.__momResolvePicker(${JSONObject.quote(pickerId)}, ${JSONObject.quote(value)});"
    }
    webView.post {
        runCatching { webView.evaluateJavascript(js, null) }
    }
}

@Composable
private fun PluginThemedDialogFrame(
    themeId: String,
    animateThemes: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(NoteThemePalette) -> Unit
) {
    val palette = rememberNoteThemePalette(themeId)
    val noteTheme = remember(themeId, CustomThemeStore.revision) { NoteThemes.find(themeId) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 450.dp)
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(26.dp),
            color = palette.bg,
            border = BorderStroke(1.2.dp, palette.border),
            shadowElevation = 18.dp
        ) {
            Box(Modifier.fillMaxWidth()) {
                if (noteTheme != null) {
                    Box(Modifier.matchParentSize()) {
                        NoteThemeCanvas(themeId = themeId, isMiniPreview = true, animated = animateThemes)
                        Box(
                            Modifier
                                .matchParentSize()
                                .background(
                                    noteTheme.surfaceTint.copy(
                                        alpha = if (noteTheme.isDark) 0.64f else 0.66f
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
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    content(palette)
                }
            }
        }
    }
}

@Composable
private fun PluginNativeWebDialog(
    dialog: PluginWebDialog,
    themeId: String,
    animateThemes: Boolean,
    onDone: () -> Unit
) {
    var promptText by remember(dialog) {
        mutableStateOf((dialog as? PluginWebDialog.Prompt)?.defaultVal.orEmpty())
    }

    DisposableEffect(dialog) {
        onDispose {
            cancelWebDialogResult(dialog)
        }
    }

    PluginThemedDialogFrame(
        themeId = themeId,
        animateThemes = animateThemes,
        onDismiss = {
            runCatching {
                when (dialog) {
                    is PluginWebDialog.Alert -> dialog.result.confirm()
                    is PluginWebDialog.Confirm -> dialog.result.cancel()
                    is PluginWebDialog.Prompt -> dialog.result.cancel()
                }
            }
            onDone()
        }
    ) { palette ->
        val title = when (dialog) {
            is PluginWebDialog.Alert -> dialog.title
            is PluginWebDialog.Confirm -> dialog.title
            is PluginWebDialog.Prompt -> dialog.title
        }
        val message = when (dialog) {
            is PluginWebDialog.Alert -> dialog.message
            is PluginWebDialog.Confirm -> dialog.message
            is PluginWebDialog.Prompt -> dialog.message
        }
        Text(title, color = palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (message.isNotBlank()) {
            Text(message, color = palette.muted, fontSize = 14.sp, lineHeight = 20.sp)
        }
        if (dialog is PluginWebDialog.Prompt) {
            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.text,
                    unfocusedTextColor = palette.text,
                    focusedContainerColor = palette.cardBg,
                    unfocusedContainerColor = palette.cardBg,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border
                )
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (dialog !is PluginWebDialog.Alert) {
                Surface(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            runCatching {
                                when (dialog) {
                                    is PluginWebDialog.Confirm -> dialog.result.cancel()
                                    is PluginWebDialog.Prompt -> dialog.result.cancel()
                                    else -> Unit
                                }
                            }
                            onDone()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardBg
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Отмена", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Button(
                onClick = {
                    runCatching {
                        when (dialog) {
                            is PluginWebDialog.Alert -> dialog.result.confirm()
                            is PluginWebDialog.Confirm -> dialog.result.confirm()
                            is PluginWebDialog.Prompt -> dialog.result.confirm(promptText)
                        }
                    }
                    onDone()
                },
                modifier = Modifier.weight(1.2f).height(44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = contrastColor(palette.accent)
                )
            ) {
                Text("ОК", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private val monthNamesRu = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
)

private val monthShortRu = listOf(
    "Янв", "Фев", "Мар", "Апр", "Май", "Июн",
    "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек"
)

private fun parseIsoDateTriple(raw: String): Triple<Int, Int, Int> {
    val m = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").find(raw.trim())
    if (m != null) {
        val y = m.groupValues[1].toIntOrNull()?.coerceIn(1900, 2199)
        val mo = m.groupValues[2].toIntOrNull()?.coerceIn(1, 12)
        val d = m.groupValues[3].toIntOrNull()?.coerceIn(1, 31)
        if (y != null && mo != null && d != null) {
            val cal = Calendar.getInstance().apply { set(y, mo - 1, 1) }
            val maxD = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            return Triple(y, mo, d.coerceIn(1, maxD))
        }
    }
    val now = Calendar.getInstance()
    return Triple(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
}

private fun parseTimePair(raw: String): Pair<Int, Int> {
    val m = Regex("^(\\d{1,2}):(\\d{2})").find(raw.trim())
    if (m != null) {
        val h = m.groupValues[1].toIntOrNull()?.coerceIn(0, 23)
        val min = m.groupValues[2].toIntOrNull()?.coerceIn(0, 59)
        if (h != null && min != null) return h to min
    }
    val now = Calendar.getInstance()
    return now.get(Calendar.HOUR_OF_DAY) to now.get(Calendar.MINUTE)
}

@Composable
private fun PluginPickerHeader(
    emoji: String,
    title: String,
    subtitle: String,
    palette: NoteThemePalette,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.accent.copy(alpha = 0.20f))
                .border(1.dp, palette.accent.copy(alpha = 0.40f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(emoji, fontSize = 20.sp)
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = palette.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                color = palette.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = CircleShape,
            color = palette.cardBg,
            modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onClose)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = palette.muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PluginDateCalendarBlock(
    year: Int,
    month: Int,
    day: Int,
    palette: NoteThemePalette,
    onChange: (Int, Int, Int) -> Unit
) {
    var yearInput by remember(year) { mutableStateOf(year.toString()) }
    val cal = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val leadingEmpty = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
    val todayCal = remember { Calendar.getInstance() }
    val isCurrentMonthToday = todayCal.get(Calendar.YEAR) == year && (todayCal.get(Calendar.MONTH) + 1) == month
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

    fun setDateSafe(nextYear: Int, nextMonth: Int, nextDay: Int) {
        val y = nextYear.coerceIn(1900, 2199)
        var m = nextMonth
        var adjY = y
        while (m < 1) { m += 12; adjY = (adjY - 1).coerceAtLeast(1900) }
        while (m > 12) { m -= 12; adjY = (adjY + 1).coerceAtMost(2199) }
        val maxD = Calendar.getInstance().apply { set(adjY, m - 1, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)
        onChange(adjY, m, nextDay.coerceIn(1, maxD))
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1.15f),
                shape = RoundedCornerShape(14.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "‹",
                        color = palette.accent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(CircleShape).clickable { setDateSafe(year, month - 1, day) }.padding(horizontal = 10.dp)
                    )
                    Text(
                        monthNamesRu[month - 1],
                        color = palette.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "›",
                        color = palette.accent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(CircleShape).clickable { setDateSafe(year, month + 1, day) }.padding(horizontal = 10.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(0.95f),
                shape = RoundedCornerShape(14.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "‹",
                        color = palette.accent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(CircleShape).clickable { setDateSafe(year - 1, month, day) }.padding(horizontal = 8.dp)
                    )
                    BasicTextField(
                        value = yearInput,
                        onValueChange = { raw ->
                            val clean = raw.filter(Char::isDigit).take(4)
                            yearInput = clean
                            if (clean.length == 4) {
                                clean.toIntOrNull()?.takeIf { it in 1900..2199 }?.let { y ->
                                    setDateSafe(y, month, day)
                                }
                            }
                        },
                        modifier = Modifier.width(56.dp),
                        singleLine = true,
                        textStyle = TextStyle(
                            color = palette.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Text(
                        "›",
                        color = palette.accent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(CircleShape).clickable { setDateSafe(year + 1, month, day) }.padding(horizontal = 8.dp)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.cardBg,
            border = BorderStroke(1.dp, palette.border.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { wd ->
                        Text(
                            wd,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = palette.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                val totalCells = leadingEmpty + daysInMonth
                val rows = (totalCells + 6) / 7
                repeat(rows) { r ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(7) { c ->
                            val idx = r * 7 + c
                            val d = idx - leadingEmpty + 1
                            if (d !in 1..daysInMonth) {
                                Spacer(Modifier.weight(1f).height(34.dp))
                            } else {
                                val selected = d == day
                                val isToday = isCurrentMonthToday && d == todayDay
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { setDateSafe(year, month, d) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        selected -> palette.accent
                                        isToday -> palette.accent.copy(alpha = 0.18f)
                                        else -> Color.Transparent
                                    },
                                    border = if (isToday && !selected) BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)) else null
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            d.toString(),
                                            color = if (selected) contrastColor(palette.accent) else palette.text,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PluginCustomPickerDialog(
    request: PluginPickerRequest,
    themeId: String,
    animateThemes: Boolean,
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit
) {
    when (request) {
        is PluginPickerRequest.Date -> {
            val initial = remember(request) { parseIsoDateTriple(request.currentValue) }
            var year by remember(request) { mutableIntStateOf(initial.first) }
            var month by remember(request) { mutableIntStateOf(initial.second) }
            var day by remember(request) { mutableIntStateOf(initial.third) }
            val formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
            val humanLabel = "$day ${monthShortRu[month - 1]} $year"

            PluginThemedDialogFrame(themeId, animateThemes, onDismiss = onCancel) { p ->
                PluginPickerHeader("📅", request.title.ifBlank { "Выбор даты" }, humanLabel, p, onCancel)

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf(
                        "Сегодня" to 0,
                        "−1 год" to -1,
                        "−10 лет" to -10,
                        "−20 лет" to -20,
                        "−30 лет" to -30,
                        "−50 лет" to -50
                    ).forEach { (label, yearOffset) ->
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = p.cardBg,
                            border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f)),
                            modifier = Modifier.clip(RoundedCornerShape(11.dp)).clickable {
                                val c = Calendar.getInstance()
                                if (yearOffset == 0) {
                                    year = c.get(Calendar.YEAR)
                                    month = c.get(Calendar.MONTH) + 1
                                    day = c.get(Calendar.DAY_OF_MONTH)
                                } else {
                                    year = (c.get(Calendar.YEAR) + yearOffset).coerceIn(1900, 2199)
                                    val maxD = Calendar.getInstance().apply { set(year, month - 1, 1) }
                                        .getActualMaximum(Calendar.DAY_OF_MONTH)
                                    day = day.coerceIn(1, maxD)
                                }
                            }
                        ) {
                            Text(label, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = p.text, fontSize = 12.sp)
                        }
                    }
                }

                PluginDateCalendarBlock(year, month, day, p) { ny, nm, nd ->
                    year = ny; month = nm; day = nd
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier.weight(0.8f).height(44.dp).clip(RoundedCornerShape(14.dp)).clickable { onConfirm("") },
                        shape = RoundedCornerShape(14.dp),
                        color = p.cardBg,
                        border = BorderStroke(1.dp, p.border.copy(alpha = 0.4f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Сброс", color = p.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Button(
                        onClick = { onConfirm(formatted) },
                        modifier = Modifier.weight(1.4f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = contrastColor(p.accent))
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Выбрать", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        is PluginPickerRequest.Time -> {
            val initial = remember(request) { parseTimePair(request.currentValue) }
            var hourText by remember(request) { mutableStateOf(initial.first.toString().padStart(2, '0')) }
            var minuteText by remember(request) { mutableStateOf(initial.second.toString().padStart(2, '0')) }
            val h = (hourText.toIntOrNull() ?: initial.first).coerceIn(0, 23)
            val m = (minuteText.toIntOrNull() ?: initial.second).coerceIn(0, 59)
            val formatted = String.format(Locale.US, "%02d:%02d", h, m)

            PluginThemedDialogFrame(themeId, animateThemes, onDismiss = onCancel) { p ->
                PluginPickerHeader("🕒", request.title.ifBlank { "Выбор времени" }, formatted, p, onCancel)

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf("Сейчас", "08:00", "12:00", "15:00", "18:00", "21:00").forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = p.cardBg,
                            border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f)),
                            modifier = Modifier.clip(RoundedCornerShape(11.dp)).clickable {
                                if (preset == "Сейчас") {
                                    val c = Calendar.getInstance()
                                    hourText = c.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
                                    minuteText = c.get(Calendar.MINUTE).toString().padStart(2, '0')
                                } else {
                                    val parts = preset.split(":")
                                    hourText = parts[0]
                                    minuteText = parts[1]
                                }
                            }
                        ) {
                            Text(preset, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = p.text, fontSize = 12.sp)
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = p.cardBg,
                    border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.bg.copy(alpha = if (p.isDark) 0.45f else 0.78f),
                                border = BorderStroke(1.dp, p.accent.copy(alpha = 0.45f)),
                                modifier = Modifier.size(width = 86.dp, height = 58.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BasicTextField(
                                        value = hourText,
                                        onValueChange = { raw ->
                                            val d = raw.filter(Char::isDigit).take(2)
                                            hourText = if (d.length == 2 && (d.toIntOrNull() ?: 0) > 23) "23" else d
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center),
                                        cursorBrush = SolidColor(p.accent),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Часы", color = p.muted, fontSize = 11.sp)
                        }
                        Text(":", color = p.accent, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp).padding(bottom = 16.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.bg.copy(alpha = if (p.isDark) 0.45f else 0.78f),
                                border = BorderStroke(1.dp, p.accent.copy(alpha = 0.45f)),
                                modifier = Modifier.size(width = 86.dp, height = 58.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BasicTextField(
                                        value = minuteText,
                                        onValueChange = { raw ->
                                            val d = raw.filter(Char::isDigit).take(2)
                                            minuteText = if (d.length == 2 && (d.toIntOrNull() ?: 0) > 59) "59" else d
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center),
                                        cursorBrush = SolidColor(p.accent),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Минуты", color = p.muted, fontSize = 11.sp)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier.weight(0.8f).height(44.dp).clip(RoundedCornerShape(14.dp)).clickable { onConfirm("") },
                        shape = RoundedCornerShape(14.dp),
                        color = p.cardBg,
                        border = BorderStroke(1.dp, p.border.copy(alpha = 0.4f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Сброс", color = p.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Button(
                        onClick = { onConfirm(formatted) },
                        modifier = Modifier.weight(1.4f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = contrastColor(p.accent))
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Выбрать", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        is PluginPickerRequest.DateTime -> {
            val parts = request.currentValue.split('T', ' ')
            val initDate = remember(request) { parseIsoDateTriple(parts.getOrNull(0).orEmpty()) }
            val initTime = remember(request) { parseTimePair(parts.getOrNull(1).orEmpty()) }
            var year by remember(request) { mutableIntStateOf(initDate.first) }
            var month by remember(request) { mutableIntStateOf(initDate.second) }
            var day by remember(request) { mutableIntStateOf(initDate.third) }
            var hourText by remember(request) { mutableStateOf(initTime.first.toString().padStart(2, '0')) }
            var minuteText by remember(request) { mutableStateOf(initTime.second.toString().padStart(2, '0')) }
            var tab by remember(request) { mutableIntStateOf(0) }
            val h = (hourText.toIntOrNull() ?: initTime.first).coerceIn(0, 23)
            val m = (minuteText.toIntOrNull() ?: initTime.second).coerceIn(0, 59)
            val formatted = String.format(Locale.US, "%04d-%02d-%02dT%02d:%02d", year, month, day, h, m)

            PluginThemedDialogFrame(themeId, animateThemes, onDismiss = onCancel) { p ->
                PluginPickerHeader(
                    "🗓️",
                    request.title.ifBlank { "Дата и время" },
                    "$day ${monthShortRu[month - 1]} $year · ${String.format(Locale.US, "%02d:%02d", h, m)}",
                    p,
                    onCancel
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("📅 Дата" to 0, "🕒 Время" to 1).forEach { (lbl, idx) ->
                        val active = tab == idx
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { tab = idx },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) p.accent else p.cardBg,
                            border = BorderStroke(1.dp, if (active) p.accent else p.border.copy(alpha = 0.45f))
                        ) {
                            Text(
                                lbl,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                color = if (active) contrastColor(p.accent) else p.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (tab == 0) {
                    PluginDateCalendarBlock(year, month, day, p) { ny, nm, nd ->
                        year = ny; month = nm; day = nd
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = p.cardBg,
                        border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.bg.copy(alpha = if (p.isDark) 0.45f else 0.78f),
                                border = BorderStroke(1.dp, p.accent.copy(alpha = 0.45f)),
                                modifier = Modifier.size(width = 86.dp, height = 58.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BasicTextField(
                                        value = hourText,
                                        onValueChange = { raw ->
                                            val d = raw.filter(Char::isDigit).take(2)
                                            hourText = if (d.length == 2 && (d.toIntOrNull() ?: 0) > 23) "23" else d
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center),
                                        cursorBrush = SolidColor(p.accent),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                    )
                                }
                            }
                            Text(":", color = p.accent, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 14.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.bg.copy(alpha = if (p.isDark) 0.45f else 0.78f),
                                border = BorderStroke(1.dp, p.accent.copy(alpha = 0.45f)),
                                modifier = Modifier.size(width = 86.dp, height = 58.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BasicTextField(
                                        value = minuteText,
                                        onValueChange = { raw ->
                                            val d = raw.filter(Char::isDigit).take(2)
                                            minuteText = if (d.length == 2 && (d.toIntOrNull() ?: 0) > 59) "59" else d
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(color = p.text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center),
                                        cursorBrush = SolidColor(p.accent),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier.weight(0.8f).height(44.dp).clip(RoundedCornerShape(14.dp)).clickable { onConfirm("") },
                        shape = RoundedCornerShape(14.dp),
                        color = p.cardBg,
                        border = BorderStroke(1.dp, p.border.copy(alpha = 0.4f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Сброс", color = p.muted, fontSize = 13.sp)
                        }
                    }
                    Button(
                        onClick = { onConfirm(formatted) },
                        modifier = Modifier.weight(1.4f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = contrastColor(p.accent))
                    ) {
                        Text("Выбрать", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        is PluginPickerRequest.Month -> {
            val mMatch = Regex("^(\\d{4})-(\\d{2})$").find(request.currentValue.trim())
            val now = remember { Calendar.getInstance() }
            var year by remember(request) { mutableIntStateOf(mMatch?.groupValues?.get(1)?.toIntOrNull() ?: now.get(Calendar.YEAR)) }
            var month by remember(request) { mutableIntStateOf(mMatch?.groupValues?.get(2)?.toIntOrNull()?.coerceIn(1, 12) ?: (now.get(Calendar.MONTH) + 1)) }
            val formatted = String.format(Locale.US, "%04d-%02d", year, month)

            PluginThemedDialogFrame(themeId, animateThemes, onDismiss = onCancel) { p ->
                PluginPickerHeader("📆", request.title.ifBlank { "Выбор месяца" }, "${monthNamesRu[month - 1]} $year", p, onCancel)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = p.cardBg,
                    border = BorderStroke(1.dp, p.border.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("‹", color = p.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(CircleShape).clickable { year = (year - 1).coerceAtLeast(1900) }.padding(horizontal = 12.dp))
                        Text("$year", color = p.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("›", color = p.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(CircleShape).clickable { year = (year + 1).coerceAtMost(2199) }.padding(horizontal = 12.dp))
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    repeat(4) { rowIdx ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            repeat(3) { colIdx ->
                                val mo = rowIdx * 3 + colIdx + 1
                                val selected = mo == month
                                Surface(
                                    modifier = Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).clickable { month = mo },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) p.accent else p.cardBg,
                                    border = BorderStroke(1.dp, if (selected) p.accent else p.border.copy(alpha = 0.4f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            monthShortRu[mo - 1],
                                            color = if (selected) contrastColor(p.accent) else p.text,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier.weight(0.9f).height(44.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onCancel),
                        shape = RoundedCornerShape(14.dp),
                        color = p.cardBg
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("Отмена", color = p.text, fontSize = 13.sp) }
                    }
                    Button(
                        onClick = { onConfirm(formatted) },
                        modifier = Modifier.weight(1.3f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = contrastColor(p.accent))
                    ) {
                        Text("Выбрать", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        is PluginPickerRequest.Select -> {
            var filter by remember(request) { mutableStateOf("") }
            val filtered = remember(request, filter) {
                val q = filter.trim().lowercase(Locale.getDefault())
                if (q.isEmpty()) request.options
                else request.options.filter { it.label.lowercase(Locale.getDefault()).contains(q) }
            }

            PluginThemedDialogFrame(themeId, animateThemes, onDismiss = onCancel) { p ->
                PluginPickerHeader(
                    "▾",
                    request.title.ifBlank { "Выберите вариант" },
                    request.options.firstOrNull { it.value == request.currentValue }?.label ?: "${request.options.size} вариантов",
                    p,
                    onCancel
                )

                if (request.options.size > 6) {
                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Поиск…", color = p.muted.copy(alpha = 0.7f), fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = p.muted, modifier = Modifier.size(18.dp)) },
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

                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    var lastGroup = ""
                    filtered.forEach { opt ->
                        if (opt.group.isNotBlank() && opt.group != lastGroup) {
                            lastGroup = opt.group
                            Text(opt.group, color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp, start = 4.dp))
                        }
                        val selected = opt.value == request.currentValue
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !opt.disabled) { onConfirm(opt.value) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) p.accent.copy(alpha = 0.20f) else p.cardBg,
                            border = BorderStroke(1.dp, if (selected) p.accent else p.border.copy(alpha = 0.42f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    opt.label,
                                    modifier = Modifier.weight(1f),
                                    color = if (opt.disabled) p.muted.copy(alpha = 0.45f) else p.text,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (selected) {
                                    Box(
                                        modifier = Modifier.size(22.dp).clip(CircleShape).background(p.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = contrastColor(p.accent), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                    if (filtered.isEmpty()) {
                        Text("Ничего не найдено", color = p.muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(14.dp), textAlign = TextAlign.Center)
                    }
                }
            }
        }

        is PluginPickerRequest.ColorPick -> {
            var hexInput by remember(request) { mutableStateOf(request.currentValue.ifBlank { "#31824B" }) }
            val parsedColor = parseHexColor(hexInput) ?: Color(0xFF31824B)

            PluginThemedDialogFrame(themeId, animateThemes, onDismiss = onCancel) { p ->
                PluginPickerHeader("🎨", request.title.ifBlank { "Выбор цвета" }, hexInput.uppercase(Locale.US), p, onCancel)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    themeColorChoices.chunked(4).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { (name, hex) ->
                                val c = parseHexColor(hex) ?: p.accent
                                val selected = hexInput.equals(hex, ignoreCase = true)
                                Surface(
                                    modifier = Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(13.dp)).clickable { hexInput = hex },
                                    shape = RoundedCornerShape(13.dp),
                                    color = c,
                                    border = BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) p.text else Color.White.copy(alpha = 0.25f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (selected) {
                                            Icon(Icons.Filled.Check, contentDescription = name, tint = contrastColor(c), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(parsedColor)
                            .border(1.5.dp, p.border, RoundedCornerShape(12.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { hexInput = it.take(7) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("HEX-код", color = p.muted) },
                        shape = RoundedCornerShape(13.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = p.text,
                            unfocusedTextColor = p.text,
                            focusedContainerColor = p.cardBg,
                            unfocusedContainerColor = p.cardBg,
                            focusedBorderColor = p.accent,
                            unfocusedBorderColor = p.border
                        )
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier.weight(0.9f).height(44.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onCancel),
                        shape = RoundedCornerShape(14.dp),
                        color = p.cardBg
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("Отмена", color = p.text, fontSize = 13.sp) }
                    }
                    Button(
                        onClick = { onConfirm(colorHex(parsedColor)) },
                        modifier = Modifier.weight(1.3f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = contrastColor(p.accent))
                    ) {
                        Text("Выбрать", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PluginShirtIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.30f, h * 0.14f)
            lineTo(w * 0.12f, h * 0.28f)
            lineTo(w * 0.22f, h * 0.44f)
            lineTo(w * 0.30f, h * 0.38f)
            lineTo(w * 0.30f, h * 0.86f)
            lineTo(w * 0.70f, h * 0.86f)
            lineTo(w * 0.70f, h * 0.38f)
            lineTo(w * 0.78f, h * 0.44f)
            lineTo(w * 0.88f, h * 0.28f)
            lineTo(w * 0.70f, h * 0.14f)
            cubicTo(w * 0.62f, h * 0.24f, w * 0.38f, h * 0.24f, w * 0.30f, h * 0.14f)
            close()
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Компактная и удобная панель плагинов внутри заметки.
 * Все плагины бесплатные; единый UI подстраивается под тему и настройки пользователя.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
internal fun EmbeddedNotePluginsPanel(
    noteId: String,
    pluginMetas: List<PluginMeta>,
    themeId: String,
    settings: AppSettings,
    onAddMore: () -> Unit,
    onRemovePlugin: (String) -> Unit,
    onOpenFullscreen: (PluginMeta) -> Unit
) {
    if (pluginMetas.isEmpty()) return

    val context = LocalContext.current
    val effectiveAnimate = settings.animateNoteThemes && NotesPlusManager.canUseAnimatedThemes(context)
    val effectiveThemeId = themeId.ifBlank { settings.appBackgroundTheme }
    val palette = rememberNoteThemePalette(effectiveThemeId)
    val themeColors = pluginThemeColors(settings, effectiveThemeId)
    val styleSignature = remember(themeColors, settings.corner, settings.noteTextSize, settings.density) {
        "${effectiveThemeId}|${settings.theme}|${settings.accent}|${settings.noteColor}|${settings.sectionColor}|${settings.corner}|${settings.noteTextSize}|${settings.density}"
    }
    var activePluginId by remember(noteId, pluginMetas.map { it.id }) {
        mutableStateOf(pluginMetas.firstOrNull()?.id.orEmpty())
    }
    var expanded by remember(noteId) { mutableStateOf(true) }
    var tallMode by remember(noteId) { mutableStateOf(false) }
    var activeJsDialog by remember { mutableStateOf<PluginWebDialog?>(null) }
    var activePickerRequest by remember { mutableStateOf<PluginPickerRequest?>(null) }
    var activeWebView by remember { mutableStateOf<WebView?>(null) }

    val activeMeta = pluginMetas.firstOrNull { it.id == activePluginId } ?: pluginMetas.first()
    val storageKey = remember(activeMeta.id, noteId) { notePluginStorageKey(activeMeta.id, noteId) }

    DisposableEffect(activeMeta.id, noteId) {
        onDispose {
            cancelWebDialogResult(activeJsDialog)
            activeJsDialog = null
            activePickerRequest = null
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.cardBg,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.38f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (pluginMetas.size == 1) activeMeta.icon else "🧩", fontSize = 15.sp)
                    Text(
                        text = if (pluginMetas.size == 1) activeMeta.name else "Плагины (${pluginMetas.size})",
                        color = palette.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accent.copy(alpha = 0.14f),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onAddMore)
                    ) {
                        Text(
                            "+ Плагин",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            color = palette.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.text.copy(alpha = 0.08f),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { expanded = !expanded }
                    ) {
                        Text(
                            if (expanded) "Свернуть ▴" else "Открыть ▾",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            color = palette.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (pluginMetas.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pluginMetas.forEach { meta ->
                        val isSelected = meta.id == activeMeta.id && expanded
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) palette.accent else palette.bg.copy(alpha = 0.48f),
                            animationSpec = tween(180),
                            label = "emb-plug-chip"
                        )
                        val chipFg = if (isSelected) contrastColor(palette.accent) else palette.text
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = chipBg,
                            border = BorderStroke(1.dp, if (isSelected) palette.accent else palette.border.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (activePluginId == meta.id && expanded) {
                                        expanded = false
                                    } else {
                                        activePluginId = meta.id
                                        expanded = true
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(meta.icon, fontSize = 13.sp)
                                Text(
                                    meta.name,
                                    color = chipFg,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(130))
            ) {
                Column(Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = palette.border.copy(alpha = 0.45f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.bg.copy(alpha = 0.24f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (pluginMetas.size > 1) Arrangement.SpaceBetween else Arrangement.End
                    ) {
                        if (pluginMetas.size > 1) {
                            Text(
                                activeMeta.name,
                                color = palette.muted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.text.copy(alpha = 0.08f),
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { tallMode = !tallMode }
                            ) {
                                Text(
                                    if (tallMode) "Ниже" else "Выше",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = palette.text,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.accent.copy(alpha = 0.14f),
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                    onOpenFullscreen(activeMeta)
                                }
                            ) {
                                Text(
                                    "Во весь экран ⤢",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = palette.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                    onRemovePlugin(activeMeta.id)
                                }
                            ) {
                                Text(
                                    "Убрать",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    key(activeMeta.id, noteId) {
                        AndroidView(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (tallMode) 450.dp else 310.dp),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                    setOnTouchListener { v, event ->
                                        when (event.actionMasked) {
                                            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                                v.parent?.requestDisallowInterceptTouchEvent(true)
                                            }
                                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                                v.parent?.requestDisallowInterceptTouchEvent(false)
                                            }
                                        }
                                        false
                                    }
                                    val ws = this.settings
                                    ws.javaScriptEnabled = true
                                    ws.domStorageEnabled = true
                                    ws.allowFileAccess = true
                                    webViewClient = pluginSafeWebViewClient(ctx)
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                            if (result == null) return false
                                            cancelWebDialogResult(activeJsDialog)
                                            activeJsDialog = PluginWebDialog.Alert(activeMeta.name, message.orEmpty(), result)
                                            return true
                                        }

                                        override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                            if (result == null) return false
                                            cancelWebDialogResult(activeJsDialog)
                                            activeJsDialog = PluginWebDialog.Confirm(activeMeta.name, message.orEmpty(), result)
                                            return true
                                        }

                                        override fun onJsPrompt(view: WebView?, url: String?, message: String?, defaultValue: String?, result: JsPromptResult?): Boolean {
                                            if (result == null) return false
                                            cancelWebDialogResult(activeJsDialog)
                                            activeJsDialog = PluginWebDialog.Prompt(activeMeta.name, message.orEmpty(), defaultValue.orEmpty(), result)
                                            return true
                                        }
                                    }
                                    tag = styleSignature
                                    activeWebView = this
                                    addJavascriptInterface(
                                        PluginBridge(
                                            context = ctx,
                                            storageKey = storageKey,
                                            onClose = { expanded = false },
                                            onPickerRequest = { req -> activePickerRequest = req }
                                        ),
                                        "MomHost"
                                    )
                                    loadDataWithBaseURL(
                                        "file://" + activeMeta.directory.absolutePath.trimEnd('/') + "/",
                                        pluginShellHtml(activeMeta, themeColors, compactPadding = true),
                                        "text/html",
                                        "utf-8",
                                        null
                                    )
                                }
                            },
                            update = { webView ->
                                activeWebView = webView
                                if (webView.tag != styleSignature) {
                                    webView.tag = styleSignature
                                    webView.evaluateJavascript(pluginThemeCssUpdateScript(themeColors), null)
                                }
                            },
                            onRelease = { webView ->
                                if (activeWebView === webView) activeWebView = null
                                webView.stopLoading()
                                webView.destroy()
                            }
                        )
                    }
                }
            }
        }
    }

    activeJsDialog?.let { dlg ->
        PluginNativeWebDialog(
            dialog = dlg,
            themeId = effectiveThemeId,
            animateThemes = effectiveAnimate,
            onDone = { activeJsDialog = null }
        )
    }

    activePickerRequest?.let { req ->
        PluginCustomPickerDialog(
            request = req,
            themeId = effectiveThemeId,
            animateThemes = effectiveAnimate,
            onConfirm = { value ->
                dispatchPickerResultToWebView(activeWebView, req.pickerId, value)
                activePickerRequest = null
            },
            onCancel = {
                dispatchPickerResultToWebView(activeWebView, req.pickerId, null)
                activePickerRequest = null
            }
        )
    }
}

/**
 * Экран плагина: прозрачный стилизованный WebView поверх фона NoteThemeCanvas.
 * Кнопка футболки открывает Хаб фонов (с предпросмотром и загрузкой своих фото/GIF/видео).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun PluginHostScreen(
    meta: PluginMeta,
    settings: AppSettings,
    storageKey: String = meta.id,
    onOpenPlus: () -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val effectiveAnimateThemes = settings.animateNoteThemes && NotesPlusManager.canUseAnimatedThemes(context)

    LaunchedEffect(Unit) {
        CustomThemeStore.ensureLoaded(context)
    }

    var pluginThemeId by remember(storageKey) { mutableStateOf(PluginManager.pluginTheme(context, storageKey)) }
    val effectiveThemeId = pluginThemeId.ifBlank { settings.appBackgroundTheme }
    var showThemeHub by remember { mutableStateOf(false) }
    var activeJsDialog by remember { mutableStateOf<PluginWebDialog?>(null) }
    var activePickerRequest by remember { mutableStateOf<PluginPickerRequest?>(null) }
    var activeWebView by remember { mutableStateOf<WebView?>(null) }

    val themeColors = pluginThemeColors(settings, effectiveThemeId)
    val styleSignature = remember(themeColors, settings.corner, settings.noteTextSize, settings.density) {
        "${effectiveThemeId}|${settings.theme}|${settings.accent}|${settings.noteColor}|${settings.sectionColor}|${settings.corner}|${settings.noteTextSize}|${settings.density}"
    }
    val noteTheme = remember(effectiveThemeId, CustomThemeStore.revision) { NoteThemes.find(effectiveThemeId) }

    val headerColor = noteTheme?.surfaceTint ?: roleColor(settings.headerColor, MaterialTheme.colorScheme.surface)
    val headerContentColor = noteTheme?.textColor ?: contrastColor(headerColor)
    val headerAccentColor = noteTheme?.accentColor ?: themeColors.accent
    val topBtnBg = if (noteTheme == null) {
        headerContentColor.copy(alpha = 0.12f)
    } else if (noteTheme.isDark) {
        Color.Black.copy(alpha = 0.28f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }

    DisposableEffect(meta.id, storageKey) {
        onDispose {
            cancelWebDialogResult(activeJsDialog)
            activeJsDialog = null
            activePickerRequest = null
        }
    }

    BackHandler(enabled = showThemeHub) {
        showThemeHub = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NoteThemeCanvas(
            themeId = effectiveThemeId,
            modifier = Modifier.matchParentSize(),
            animated = effectiveAnimateThemes
        )
        if (noteTheme != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                noteTheme.surfaceTint.copy(alpha = 0.18f),
                                noteTheme.surfaceTint.copy(alpha = 0.28f)
                            )
                        )
                    )
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = headerColor.copy(alpha = if (noteTheme != null) 0.74f else 0.96f),
                shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                border = BorderStroke(1.dp, headerContentColor.copy(alpha = 0.12f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = topBtnBg,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onClose)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = headerContentColor, modifier = Modifier.size(19.dp))
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(headerAccentColor.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(meta.icon, fontSize = 19.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            meta.name,
                            color = headerContentColor,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (storageKey == meta.id) "Плагин · v${meta.version}" else "Внутри заметки · v${meta.version}",
                            color = headerContentColor.copy(alpha = 0.70f),
                            fontSize = 11.sp
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (pluginThemeId.isNotBlank()) headerAccentColor.copy(alpha = 0.28f) else topBtnBg,
                        border = BorderStroke(1.dp, if (pluginThemeId.isNotBlank()) headerAccentColor else headerContentColor.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { showThemeHub = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            PluginShirtIcon(color = if (pluginThemeId.isNotBlank()) headerAccentColor else headerContentColor)
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f).navigationBarsPadding()) {
                key(meta.id, storageKey) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                val ws = this.settings
                                ws.javaScriptEnabled = true
                                ws.domStorageEnabled = true
                                ws.allowFileAccess = true
                                webViewClient = pluginSafeWebViewClient(ctx)
                                webChromeClient = object : WebChromeClient() {
                                    override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                        if (result == null) return false
                                        cancelWebDialogResult(activeJsDialog)
                                        activeJsDialog = PluginWebDialog.Alert(meta.name, message.orEmpty(), result)
                                        return true
                                    }

                                    override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                        if (result == null) return false
                                        cancelWebDialogResult(activeJsDialog)
                                        activeJsDialog = PluginWebDialog.Confirm(meta.name, message.orEmpty(), result)
                                        return true
                                    }

                                    override fun onJsPrompt(view: WebView?, url: String?, message: String?, defaultValue: String?, result: JsPromptResult?): Boolean {
                                        if (result == null) return false
                                        cancelWebDialogResult(activeJsDialog)
                                        activeJsDialog = PluginWebDialog.Prompt(meta.name, message.orEmpty(), defaultValue.orEmpty(), result)
                                        return true
                                    }
                                }
                                tag = styleSignature
                                activeWebView = this
                                addJavascriptInterface(
                                    PluginBridge(
                                        context = ctx,
                                        storageKey = storageKey,
                                        onClose = onClose,
                                        onPickerRequest = { req -> activePickerRequest = req }
                                    ),
                                    "MomHost"
                                )
                                loadDataWithBaseURL(
                                    "file://" + meta.directory.absolutePath.trimEnd('/') + "/",
                                    pluginShellHtml(meta, themeColors),
                                    "text/html",
                                    "utf-8",
                                    null
                                )
                            }
                        },
                        update = { webView ->
                            activeWebView = webView
                            if (webView.tag != styleSignature) {
                                webView.tag = styleSignature
                                webView.evaluateJavascript(pluginThemeCssUpdateScript(themeColors), null)
                            }
                        },
                        onRelease = { webView ->
                            if (activeWebView === webView) activeWebView = null
                            webView.stopLoading()
                            webView.destroy()
                        }
                    )
                }
            }
        }

        if (showThemeHub) {
            ThemeHubScreen(
                currentThemeId = pluginThemeId,
                target = ThemeHubTarget.PLUGIN,
                settings = settings,
                onSelectTheme = { chosen ->
                    pluginThemeId = chosen
                    PluginManager.setPluginTheme(context, storageKey, chosen)
                },
                onOpenPlus = {
                    showThemeHub = false
                    onOpenPlus()
                },
                onBack = { showThemeHub = false }
            )
        }
    }

    activeJsDialog?.let { dlg ->
        PluginNativeWebDialog(
            dialog = dlg,
            themeId = effectiveThemeId,
            animateThemes = effectiveAnimateThemes,
            onDone = { activeJsDialog = null }
        )
    }

    activePickerRequest?.let { req ->
        PluginCustomPickerDialog(
            request = req,
            themeId = effectiveThemeId,
            animateThemes = effectiveAnimateThemes,
            onConfirm = { value ->
                dispatchPickerResultToWebView(activeWebView, req.pickerId, value)
                activePickerRequest = null
            },
            onCancel = {
                dispatchPickerResultToWebView(activeWebView, req.pickerId, null)
                activePickerRequest = null
            }
        )
    }
}

private fun pluginSafeWebViewClient(context: Context): WebViewClient = object : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val uri = request?.url ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        if (scheme == "http" || scheme == "https") {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
            return true
        }
        return false
    }
}

private data class PluginThemeColors(
    val bg: Color,
    val cardBg: String,
    val surface2: String,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val border: String,
    val danger: Color,
    val isDark: Boolean,
    val cardRadiusPx: Int,
    val ctrlRadiusPx: Int,
    val fontSizePx: Int,
    val cardPadPx: Int
)

@Composable
private fun pluginThemeColors(settings: AppSettings, pluginThemeId: String): PluginThemeColors {
    val noteTheme = remember(pluginThemeId, CustomThemeStore.revision) { NoteThemes.find(pluginThemeId) }
    val appAccent = roleColor(settings.sectionColor, accentColor(settings.accent))
    val cardRadius = when (settings.corner) {
        "Острое" -> 11
        "Округлое" -> 24
        else -> 20
    }
    val ctrlRadius = when (settings.corner) {
        "Острое" -> 8
        "Округлое" -> 16
        else -> 13
    }
    val fontSize = when (settings.noteTextSize) {
        "Маленький" -> 13
        "Большой" -> 17
        else -> 15
    }
    val cardPad = if (settings.density == "Компактно") 12 else 15

    if (noteTheme != null) {
        val card = if (noteTheme.isDark) "rgba(14, 18, 22, 0.64)" else "rgba(255, 255, 255, 0.84)"
        val surf2 = if (noteTheme.isDark) "rgba(255, 255, 255, 0.11)" else "rgba(0, 0, 0, 0.06)"
        val border = if (noteTheme.isDark) "rgba(255, 255, 255, 0.17)" else "rgba(0, 0, 0, 0.11)"
        return PluginThemeColors(
            bg = noteTheme.surfaceTint,
            cardBg = card,
            surface2 = surf2,
            text = noteTheme.textColor,
            muted = noteTheme.mutedColor,
            accent = noteTheme.accentColor,
            onAccent = contrastColor(noteTheme.accentColor),
            border = border,
            danger = MaterialTheme.colorScheme.error,
            isDark = noteTheme.isDark,
            cardRadiusPx = cardRadius,
            ctrlRadiusPx = ctrlRadius,
            fontSizePx = fontSize,
            cardPadPx = cardPad
        )
    }

    val dark = contrastColor(MaterialTheme.colorScheme.background) == Color.White
    val customNoteBase = parseHexColor(settings.noteColor)
    val surf = customNoteBase?.let { mixColors(it, MaterialTheme.colorScheme.surface, 0.18f) }
        ?: MaterialTheme.colorScheme.surface
    val card = if (dark) {
        "rgba(${(surf.red * 255).toInt()}, ${(surf.green * 255).toInt()}, ${(surf.blue * 255).toInt()}, 0.92)"
    } else {
        "rgba(${(surf.red * 255).toInt()}, ${(surf.green * 255).toInt()}, ${(surf.blue * 255).toInt()}, 0.96)"
    }
    val s2 = MaterialTheme.colorScheme.surfaceVariant
    val surf2 = "rgba(${(s2.red * 255).toInt()}, ${(s2.green * 255).toInt()}, ${(s2.blue * 255).toInt()}, 0.86)"
    val border = if (dark) "rgba(255, 255, 255, 0.13)" else "rgba(0, 0, 0, 0.10)"
    return PluginThemeColors(
        bg = MaterialTheme.colorScheme.background,
        cardBg = card,
        surface2 = surf2,
        text = if (customNoteBase != null) contrastColor(surf) else MaterialTheme.colorScheme.onBackground,
        muted = MaterialTheme.colorScheme.onSurfaceVariant,
        accent = appAccent,
        onAccent = contrastColor(appAccent),
        border = border,
        danger = MaterialTheme.colorScheme.error,
        isDark = dark,
        cardRadiusPx = cardRadius,
        ctrlRadiusPx = ctrlRadius,
        fontSizePx = fontSize,
        cardPadPx = cardPad
    )
}

private fun colorToCssHex(color: Color): String =
    String.format(Locale.US, "#%06X", color.toArgb() and 0xFFFFFF)

private fun pluginThemeCssUpdateScript(colors: PluginThemeColors): String {
    val scheme = if (colors.isDark) "dark" else "light"
    return """
        (function(){
          var s = document.documentElement.style;
          s.setProperty('color-scheme', '$scheme');
          s.setProperty('--bg', '${colorToCssHex(colors.bg)}');
          s.setProperty('--surface', '${colors.cardBg}');
          s.setProperty('--surface2', '${colors.surface2}');
          s.setProperty('--text', '${colorToCssHex(colors.text)}');
          s.setProperty('--muted', '${colorToCssHex(colors.muted)}');
          s.setProperty('--accent', '${colorToCssHex(colors.accent)}');
          s.setProperty('--on-accent', '${colorToCssHex(colors.onAccent)}');
          s.setProperty('--border', '${colors.border}');
          s.setProperty('--danger', '${colorToCssHex(colors.danger)}');
          s.setProperty('--radius-card', '${colors.cardRadiusPx}px');
          s.setProperty('--radius-ctrl', '${colors.ctrlRadiusPx}px');
          s.setProperty('--font-size', '${colors.fontSizePx}px');
          s.setProperty('--pad-card', '${colors.cardPadPx}px');
        })();
    """.trimIndent()
}

private fun pluginShellHtml(meta: PluginMeta, colors: PluginThemeColors, compactPadding: Boolean = false): String {
    val bodyPadding = if (compactPadding) "10px 10px 22px" else "14px 14px 40px"
    val colorScheme = if (colors.isDark) "dark" else "light"
    return """
<!doctype html>
<html lang="ru">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
<style>
:root {
  color-scheme: $colorScheme;
  --bg: ${colorToCssHex(colors.bg)};
  --surface: ${colors.cardBg};
  --surface2: ${colors.surface2};
  --text: ${colorToCssHex(colors.text)};
  --muted: ${colorToCssHex(colors.muted)};
  --accent: ${colorToCssHex(colors.accent)};
  --on-accent: ${colorToCssHex(colors.onAccent)};
  --border: ${colors.border};
  --danger: ${colorToCssHex(colors.danger)};
  --radius-card: ${colors.cardRadiusPx}px;
  --radius-ctrl: ${colors.ctrlRadiusPx}px;
  --font-size: ${colors.fontSizePx}px;
  --pad-card: ${colors.cardPadPx}px;
}
* { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
html, body { margin: 0; padding: 0; background: transparent; min-height: 100%; overflow-x: hidden; }
body {
  background: transparent;
  color: var(--text);
  padding: $bodyPadding;
  font-family: -apple-system, 'Segoe UI', Roboto, sans-serif;
  font-size: var(--font-size);
  line-height: 1.48;
  accent-color: var(--accent);
}
@keyframes cardIn {
  from { opacity: 0; transform: translateY(6px); }
  to { opacity: 1; transform: translateY(0); }
}
h1, h2, h3 { margin: 4px 0 10px; letter-spacing: -0.2px; color: var(--text); }
h2 { font-size: 18px; font-weight: 700; }
h3 { font-size: 15px; font-weight: 600; }
a { color: var(--accent); }
hr { border: none; border-top: 1px solid var(--border); margin: 10px 0; }
.card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-card);
  padding: var(--pad-card);
  margin-bottom: 12px;
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.10);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  animation: cardIn 0.20s ease-out;
}
.hero { text-align: center; padding: 20px 14px; }
.hero-icon { font-size: 42px; line-height: 1.1; margin-bottom: 8px; }
.hero-num { font-size: 34px; font-weight: 800; letter-spacing: -0.5px; color: var(--accent); }
.muted { color: var(--muted); }
.row { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
.row.nowrap { flex-wrap: nowrap; }
.grow { flex: 1 1 120px; min-width: 0; }
button, .btn {
  font-family: inherit;
  cursor: pointer;
  touch-action: manipulation;
  transition: transform 0.12s ease, opacity 0.15s ease;
}
button:not(.day):not(.chip):not(.btn), .btn {
  background: var(--accent);
  color: var(--on-accent);
  border: none;
  border-radius: var(--radius-ctrl);
  min-height: 40px;
  padding: 9px 15px;
  font-size: 14px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.12);
}
.btn:active, button:active { transform: scale(0.96); }
.btn:disabled, button:disabled { opacity: 0.45; }
.btn.secondary {
  background: var(--surface2);
  color: var(--text);
  border: 1px solid var(--border);
  font-weight: 500;
  box-shadow: none;
}
.btn.danger {
  background: rgba(255, 90, 90, 0.12);
  color: var(--danger);
  border: 1px solid rgba(255, 90, 90, 0.25);
  font-weight: 600;
  box-shadow: none;
}
.btn.small { min-height: 34px; padding: 6px 11px; font-size: 13px; border-radius: calc(var(--radius-ctrl) - 2px); }
input:not([type="checkbox"]):not([type="radio"]):not([type="range"]),
select, textarea {
  min-width: 0;
  min-height: 42px;
  background: var(--surface2);
  color: var(--text);
  border: 1px solid var(--border);
  border-radius: var(--radius-ctrl);
  padding: 9px 12px;
  font-size: var(--font-size);
  font-family: inherit;
  outline: none;
  appearance: none;
  -webkit-appearance: none;
  transition: border-color 0.15s ease, box-shadow 0.15s ease, background-color 0.15s ease;
}
input[type="date"], input[type="time"], input[type="datetime-local"], input[type="month"], select {
  cursor: pointer;
  padding-right: 34px;
  background-repeat: no-repeat;
  background-position: right 11px center;
  background-size: 16px 16px;
}
input[type="date"]::-webkit-calendar-picker-indicator,
input[type="time"]::-webkit-calendar-picker-indicator,
input[type="datetime-local"]::-webkit-calendar-picker-indicator,
input[type="month"]::-webkit-calendar-picker-indicator,
input[type="date"]::-webkit-inner-spin-button,
input[type="time"]::-webkit-inner-spin-button {
  display: none !important;
  -webkit-appearance: none !important;
  opacity: 0 !important;
  pointer-events: none !important;
}
input[type="date"], input[type="datetime-local"], input[type="month"] {
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%2388968b' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Crect x='3' y='4' width='18' height='18' rx='4'/%3E%3Cline x1='16' y1='2' x2='16' y2='6'/%3E%3Cline x1='8' y1='2' x2='8' y2='6'/%3E%3Cline x1='3' y1='10' x2='21' y2='10'/%3E%3C/svg%3E");
}
input[type="time"] {
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%2388968b' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Ccircle cx='12' cy='12' r='9'/%3E%3Cpolyline points='12 7 12 12 15 14'/%3E%3C/svg%3E");
}
select {
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%2388968b' stroke-width='2.2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpolyline points='6 9 12 15 18 9'/%3E%3C/svg%3E");
}
input[type="color"] {
  width: 52px;
  min-width: 52px;
  height: 42px;
  padding: 4px;
  cursor: pointer;
}
input[type="color"]::-webkit-color-swatch-wrapper { padding: 0; }
input[type="color"]::-webkit-color-swatch { border: none; border-radius: calc(var(--radius-ctrl) - 4px); }
textarea { min-height: 82px; resize: vertical; }
input:focus, select:focus, textarea:focus {
  border-color: var(--accent);
  box-shadow: 0 0 0 2px color-mix(in srgb, var(--accent) 26%, transparent);
}
input[type="checkbox"], input[type="radio"] {
  width: 20px;
  height: 20px;
  flex-shrink: 0;
  cursor: pointer;
}
input[type="range"] { width: 100%; height: 28px; }
.chip {
  background: var(--surface2);
  color: var(--text);
  border: 1px solid var(--border);
  border-radius: calc(var(--radius-ctrl) - 1px);
  min-height: 36px;
  padding: 6px 12px;
  font-size: 13px;
  font-weight: 500;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.chip.active {
  background: var(--accent);
  color: var(--on-accent);
  border-color: var(--accent);
  font-weight: 600;
}
.prog-track {
  height: 11px;
  background: var(--surface2);
  border-radius: 99px;
  overflow: hidden;
  border: 1px solid var(--border);
}
.prog-fill {
  height: 100%;
  background: var(--accent);
  border-radius: 99px;
  transition: width 0.25s ease;
}
.tbl-scroll {
  width: 100%;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
  border-radius: var(--radius-ctrl);
}
table { border-collapse: collapse; width: 100%; border-radius: calc(var(--radius-ctrl) - 1px); overflow: hidden; }
th, td { border: 1px solid var(--border); padding: 7px 8px; font-size: 12px; text-align: center; }
th { color: var(--muted); font-weight: 600; background: var(--surface2); }
.atttable th, .atttable td { padding: 4px; font-size: 11px; }
.atttable .namecol {
  min-width: 96px; max-width: 130px; text-align: left; padding-left: 8px;
  position: sticky; left: 0; background: var(--surface); font-size: 12px; z-index: 1;
}
.atttable th.namecol { background: var(--surface2); }
.atttable .day { width: 32px; height: 34px; }
.day {
  width: 28px; height: 32px; border-radius: 9px; border: 1px solid var(--border);
  background: var(--surface2); color: var(--muted); font-size: 12px; padding: 0; cursor: pointer;
}
.day.on { background: var(--accent); color: var(--on-accent); border-color: var(--accent); font-weight: 700; }
.money { font-variant-numeric: tabular-nums; }
.error { color: var(--danger); white-space: pre-wrap; }
</style>
</head>
<body>
<div id="root"><p class="muted">Загрузка плагина…</p></div>
<script>
window.MomApp = {
  load: function () { return MomHost.load(); },
  save: function (json) { MomHost.save(String(json)); },
  toast: function (text) { MomHost.toast(String(text)); },
  close: function () { MomHost.close(); }
};
(function(){
  window.__momPickers = {};
  var pickerSeq = 1;
  var PICKER_TYPES = { 'date': 1, 'time': 1, 'datetime-local': 1, 'month': 1, 'color': 1 };

  function isInterceptedControl(el) {
    if (!el || el.disabled || el.readOnly) return false;
    if (el.tagName === 'SELECT') return true;
    if (el.tagName === 'INPUT') {
      var t = (el.getAttribute('type') || el.type || 'text').toLowerCase();
      return !!PICKER_TYPES[t];
    }
    return false;
  }

  function findControlTitle(el) {
    try {
      if (el.getAttribute('aria-label')) return el.getAttribute('aria-label');
      if (el.id) {
        var lbl = document.querySelector('label[for="' + el.id.replace(/"/g, '\\"') + '"]');
        if (lbl && lbl.textContent) return lbl.textContent.trim();
      }
      var row = el.closest('.row, label, .card');
      if (row) {
        var chip = row.querySelector('.chip, label, strong, b, h3');
        if (chip && chip !== el && !chip.contains(el) && chip.textContent) {
          var txt = chip.textContent.trim();
          if (txt && txt.length <= 48) return txt;
        }
      }
      var prev = el.previousElementSibling;
      if (prev && prev.textContent) {
        var ptxt = prev.textContent.trim();
        if (ptxt && ptxt.length <= 48) return ptxt;
      }
    } catch (_) {}
    return '';
  }

  function openNativeThemedPicker(el) {
    if (!isInterceptedControl(el) || typeof MomHost === 'undefined') return;
    var pid = 'p_' + (pickerSeq++);
    window.__momPickers[pid] = el;
    var title = findControlTitle(el);
    if (el.tagName === 'SELECT') {
      var opts = [];
      for (var i = 0; i < el.options.length; i++) {
        var o = el.options[i];
        var grp = (o.parentElement && o.parentElement.tagName === 'OPTGROUP') ? (o.parentElement.label || '') : '';
        opts.push({
          value: o.value,
          label: o.text || o.label || o.value,
          disabled: !!o.disabled,
          group: grp
        });
      }
      MomHost.openSelectPicker(pid, title || 'Выбор значения', JSON.stringify(opts), el.value || '');
      return;
    }
    var t = (el.getAttribute('type') || el.type || '').toLowerCase();
    if (t === 'date') {
      MomHost.openDatePicker(pid, el.value || '', el.min || '', el.max || '', title || 'Выбор даты');
    } else if (t === 'time') {
      MomHost.openTimePicker(pid, el.value || '', title || 'Выбор времени');
    } else if (t === 'datetime-local') {
      MomHost.openDateTimePicker(pid, el.value || '', title || 'Дата и время');
    } else if (t === 'month') {
      MomHost.openMonthPicker(pid, el.value || '', title || 'Выбор месяца');
    } else if (t === 'color') {
      MomHost.openColorPicker(pid, el.value || '#31824B', title || 'Выбор цвета');
    }
  }

  window.__momResolvePicker = function(id, value) {
    var el = window.__momPickers && window.__momPickers[id];
    if (!el) return;
    delete window.__momPickers[id];
    try {
      var proto = el.tagName === 'SELECT' ? window.HTMLSelectElement.prototype : window.HTMLInputElement.prototype;
      var desc = Object.getOwnPropertyDescriptor(proto, 'value');
      if (desc && desc.set) desc.set.call(el, value);
      else el.value = value;
    } catch (_) {
      el.value = value;
    }
    el.dispatchEvent(new Event('input', { bubbles: true }));
    el.dispatchEvent(new Event('change', { bubbles: true }));
  };

  window.__momCancelPicker = function(id) {
    if (window.__momPickers) delete window.__momPickers[id];
  };

  document.addEventListener('mousedown', function(e) {
    var target = e.target && e.target.closest ? e.target.closest('select') : null;
    if (target && isInterceptedControl(target)) {
      e.preventDefault();
    }
  }, true);

  document.addEventListener('click', function(e) {
    var target = e.target && e.target.closest ? e.target.closest('input, select') : null;
    if (target && isInterceptedControl(target)) {
      e.preventDefault();
      e.stopPropagation();
      try { target.blur(); } catch (_) {}
      openNativeThemedPicker(target);
    }
  }, true);

  document.addEventListener('keydown', function(e) {
    if (e.key !== 'Enter' && e.key !== ' ') return;
    var target = e.target && e.target.closest ? e.target.closest('input, select') : null;
    if (target && isInterceptedControl(target)) {
      e.preventDefault();
      e.stopPropagation();
      openNativeThemedPicker(target);
    }
  }, true);

  try {
    if (window.HTMLInputElement && HTMLInputElement.prototype) {
      HTMLInputElement.prototype.showPicker = function() { openNativeThemedPicker(this); };
    }
    if (window.HTMLSelectElement && HTMLSelectElement.prototype) {
      HTMLSelectElement.prototype.showPicker = function() { openNativeThemedPicker(this); };
    }
  } catch (_) {}

  function wrapTables() {
    var tables = document.querySelectorAll('table');
    for (var i = 0; i < tables.length; i++) {
      var t = tables[i];
      if (!t.parentElement || !t.parentElement.classList.contains('tbl-scroll')) {
        var wrap = document.createElement('div');
        wrap.className = 'tbl-scroll';
        t.parentNode.insertBefore(wrap, t);
        wrap.appendChild(t);
      }
    }
  }
  var obs = new MutationObserver(wrapTables);
  obs.observe(document.getElementById('root'), { childList: true, subtree: true });
})();
</script>
<script src="${meta.main}"></script>
<script>
(function () {
  var root = document.getElementById('root');
  try {
    var api = window.MomApp;
    if (typeof activate === 'function') { activate(api); }
    else if (window.plugin && typeof window.plugin.activate === 'function') { window.plugin.activate(api); }
    else { root.innerHTML = '<p class="muted">Плагин не определил activate(app)</p>'; }
  } catch (e) {
    root.innerHTML = '<p class="error">Ошибка плагина: ' + ((e && e.stack) || e) + '</p>';
  }
  window.addEventListener('pagehide', function () {
    try { if (typeof deactivate === 'function') deactivate(); } catch (_) {}
  });
})();
</script>
</body>
</html>
""".trimIndent()
}

private fun parseSelectOptionsJson(optionsJson: String): List<PluginSelectOption> {
    return runCatching {
        val arr = JSONArray(optionsJson)
        (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            PluginSelectOption(
                value = obj.optString("value"),
                label = obj.optString("label").ifBlank { obj.optString("value") },
                disabled = obj.optBoolean("disabled", false),
                group = obj.optString("group", "")
            )
        }
    }.getOrDefault(emptyList())
}

private class PluginBridge(
    private val context: Context,
    private val storageKey: String,
    private val onClose: () -> Unit,
    private val onPickerRequest: (PluginPickerRequest) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun load(): String {
        val file = PluginManager.dataFile(context, storageKey)
        return if (file.isFile) {
            try { file.readText(Charsets.UTF_8) } catch (_: Exception) { "{}" }
        } else "{}"
    }

    @JavascriptInterface
    fun save(json: String) {
        try {
            PluginManager.dataFile(context, storageKey).writeText(json, Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    @JavascriptInterface
    fun toast(text: String) {
        mainHandler.post { Toast.makeText(context, text, Toast.LENGTH_SHORT).show() }
    }

    @JavascriptInterface
    fun close() {
        mainHandler.post { onClose() }
    }

    @JavascriptInterface
    fun openDatePicker(pickerId: String, currentValue: String, min: String, max: String, title: String) {
        mainHandler.post {
            onPickerRequest(PluginPickerRequest.Date(pickerId, title, currentValue, min, max))
        }
    }

    @JavascriptInterface
    fun openTimePicker(pickerId: String, currentValue: String, title: String) {
        mainHandler.post {
            onPickerRequest(PluginPickerRequest.Time(pickerId, title, currentValue))
        }
    }

    @JavascriptInterface
    fun openDateTimePicker(pickerId: String, currentValue: String, title: String) {
        mainHandler.post {
            onPickerRequest(PluginPickerRequest.DateTime(pickerId, title, currentValue))
        }
    }

    @JavascriptInterface
    fun openMonthPicker(pickerId: String, currentValue: String, title: String) {
        mainHandler.post {
            onPickerRequest(PluginPickerRequest.Month(pickerId, title, currentValue))
        }
    }

    @JavascriptInterface
    fun openSelectPicker(pickerId: String, title: String, optionsJson: String, currentValue: String) {
        val options = parseSelectOptionsJson(optionsJson)
        mainHandler.post {
            onPickerRequest(PluginPickerRequest.Select(pickerId, title, options, currentValue))
        }
    }

    @JavascriptInterface
    fun openColorPicker(pickerId: String, currentValue: String, title: String) {
        mainHandler.post {
            onPickerRequest(PluginPickerRequest.ColorPick(pickerId, title, currentValue))
        }
    }
}

private enum class PluginStoreSection(
    val title: String,
    val subtitle: String,
    val icon: String,
    val tint: Color
) {
    RECOMMENDED("Рекомендуемые", "Главные плагины из каталога", "⭐", Color(0xFF3E8E5A)),
    EXTRA("Полезное офлайн", "Инструменты для дома, дел и здоровья", "🧰", Color(0xFF5D6CE6)),
    PACKAGES("Пакеты", "Наборы плагинов одной кнопкой", "📦", Color(0xFFD97B38)),
    MINE("Мои плагины", "Установленные и активные сейчас", "🧩", Color(0xFF2889B8))
}

@Composable
private fun StoreHintCard(text: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PluginHubTile(
    section: PluginStoreSection,
    badgeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardSurface = mixColors(MaterialTheme.colorScheme.surface, section.tint, 0.14f)
    val borderColor = mixColors(MaterialTheme.colorScheme.outlineVariant, section.tint, 0.35f)
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = modifier
            .height(206.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = cardSurface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.55f))
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            section.tint.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(section.tint.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(section.icon, fontSize = 26.sp)
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = section.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = section.subtitle,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = section.tint.copy(alpha = 0.20f)
                ) {
                    Text(
                        text = badgeText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendedTab(
    entries: List<RegistryEntry>?,
    loading: Boolean,
    errorText: String?,
    query: String,
    accent: Color,
    busyId: String?,
    onRefresh: () -> Unit,
    onInstall: (RegistryEntry) -> Unit
) {
    val context = LocalContext.current
    val normalized = query.trim().trimStart('@').lowercase()
    when {
        loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        errorText != null -> Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Каталог недоступен", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(errorText, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onRefresh, shape = RoundedCornerShape(12.dp)) { Text("Повторить") }
        }
        else -> {
            val list = entries.orEmpty().filter { entry ->
                normalized.isBlank() ||
                        entry.id.lowercase().contains(normalized) ||
                        entry.name.lowercase().contains(normalized) ||
                        entry.description.lowercase().contains(normalized)
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(list, key = { it.id }) { entry ->
                    val installed = PluginManager.isInstalled(context, entry.id)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().animateItem(
                            fadeInSpec = tween(200),
                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(44.dp).clip(RoundedCornerShape(13.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) { Text(entry.icon, fontSize = 22.sp) }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(entry.name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "@${entry.id}" + if (entry.version.isNotBlank()) " · v${entry.version}" else "",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (installed) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = accent.copy(alpha = 0.14f)) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                                            Text("Установлено", color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = accent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.40f)),
                                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = busyId == null) { onInstall(entry) }
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                            if (busyId == entry.id) {
                                                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = accent)
                                            } else {
                                                Text("Скачать", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                            if (entry.description.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(entry.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (entry.author.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Автор: ${entry.author}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (list.isEmpty()) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Ничего не найдено", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Попробуйте @id плагина", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtraPluginsTab(
    extras: List<PluginMeta>,
    query: String,
    accent: Color,
    busyId: String?,
    onInstall: (PluginMeta) -> Unit
) {
    val context = LocalContext.current
    val normalized = query.trim().trimStart('@').lowercase()
    val list = extras
        .filter {
            normalized.isBlank() || it.id.lowercase().contains(normalized) ||
                    it.name.lowercase().contains(normalized) || it.description.lowercase().contains(normalized)
        }
        .sortedWith(compareBy({ it.id != "fairy" }, { it.name.lowercase() }))
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            StoreHintCard("Все инструменты полностью бесплатные, работают без интернета и поддерживают фоны из Хаба.")
        }
        items(list, key = { it.id }) { meta ->
            val installed = PluginManager.isInstalled(context, meta.id)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().animateItem(fadeInSpec = tween(180))
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(13.dp))
                                .background(if (installed) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) { Text(meta.icon, fontSize = 22.sp) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(meta.name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("@${meta.id}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (installed) {
                            Surface(shape = RoundedCornerShape(10.dp), color = accent.copy(alpha = 0.14f)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                                    Text("Установлено", color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.40f)),
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = busyId == null) { onInstall(meta) }
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    if (busyId == meta.id) {
                                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = accent)
                                    } else {
                                        Text("Установить", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    if (meta.description.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(meta.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (list.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ничего не найдено", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Попробуйте @id плагина", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun PackageListTab(
    packages: List<ExtraPackage>,
    extras: List<PluginMeta>,
    query: String,
    accent: Color,
    installingPkg: String?,
    onInstall: (ExtraPackage) -> Unit
) {
    val context = LocalContext.current
    val normalized = query.trim().trimStart('@').lowercase()
    val list = packages.filter {
        normalized.isBlank() || it.name.lowercase().contains(normalized) || it.description.lowercase().contains(normalized)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            StoreHintCard("Пакет устанавливает сразу набор совместимых плагинов одной кнопкой.")
        }
        items(list, key = { it.id }) { pkg ->
            val names = pkg.pluginIds.mapNotNull { id -> extras.firstOrNull { it.id == id }?.name }
            val installedCount = pkg.pluginIds.count { PluginManager.isInstalled(context, it) }
            val allInstalled = installedCount == pkg.pluginIds.size
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().animateItem(fadeInSpec = tween(180))
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (allInstalled) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) { Text(pkg.icon, fontSize = 23.sp) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(pkg.name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${pkg.pluginIds.size} плагинов · установлено $installedCount",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (pkg.description.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(pkg.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        names.joinToString(" · "),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onInstall(pkg) },
                        enabled = !allInstalled && installingPkg == null,
                        shape = RoundedCornerShape(13.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        if (installingPkg == pkg.id) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(if (allInstalled) "Установлено ✓" else "Установить пакет", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        if (list.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ничего не найдено", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MyPluginsTab(
    plugins: List<PluginMeta>,
    query: String,
    accent: Color,
    onPluginsChanged: () -> Unit,
    onOpenPlugin: (PluginMeta) -> Unit
) {
    val context = LocalContext.current
    val normalized = query.trim().trimStart('@').lowercase()
    val filtered = plugins.filter {
        normalized.isBlank() || it.id.lowercase().contains(normalized) ||
                it.name.lowercase().contains(normalized) || it.description.lowercase().contains(normalized)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(filtered, key = { it.id }) { meta ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().animateItem(fadeInSpec = tween(200), fadeOutSpec = tween(160))
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(13.dp))
                                .background(if (meta.enabled) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) { Text(meta.icon, fontSize = 22.sp) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(meta.name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("@${meta.id} · v${meta.version}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = meta.enabled, onCheckedChange = { on ->
                            PluginManager.setEnabled(context, meta.id, on)
                            onPluginsChanged()
                        })
                    }
                    if (meta.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(meta.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onOpenPlugin(meta) },
                            enabled = meta.enabled,
                            shape = RoundedCornerShape(13.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp)
                        ) { Text("Открыть", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                        TextButton(
                            onClick = {
                                PluginManager.uninstall(context, meta.id)
                                onPluginsChanged()
                                Toast.makeText(context, "Плагин удалён", Toast.LENGTH_SHORT).show()
                            }
                        ) { Text("Удалить", color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Пока нет установленных плагинов", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Откройте «Рекомендуемые» или «Полезное офлайн»", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun HubSearchResults(
    query: String,
    plugins: List<PluginMeta>,
    entries: List<RegistryEntry>,
    extras: List<PluginMeta>,
    accent: Color,
    busyId: String?,
    onInstallRegistry: (RegistryEntry) -> Unit,
    onInstallExtra: (PluginMeta) -> Unit,
    onOpenPlugin: (PluginMeta) -> Unit
) {
    val context = LocalContext.current
    val q = query.trim().trimStart('@').lowercase()
    val installedMatches = plugins.filter {
        it.id.lowercase().contains(q) || it.name.lowercase().contains(q) || it.description.lowercase().contains(q)
    }
    val installedIds = plugins.mapTo(mutableSetOf()) { it.id }
    val registryMatches = entries.filter {
        it.id !in installedIds && (it.id.lowercase().contains(q) || it.name.lowercase().contains(q) || it.description.lowercase().contains(q))
    }
    val extraMatches = extras.filter {
        it.id !in installedIds && (it.id.lowercase().contains(q) || it.name.lowercase().contains(q) || it.description.lowercase().contains(q))
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (installedMatches.isNotEmpty()) {
            item { Text("Мои плагины", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(installedMatches, key = { "my_${it.id}" }) { meta ->
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().animateItem()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                            Text(meta.icon, fontSize = 20.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(meta.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("@${meta.id}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(onClick = { onOpenPlugin(meta) }, enabled = meta.enabled, shape = RoundedCornerShape(12.dp)) {
                            Text("Открыть", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        if (registryMatches.isNotEmpty()) {
            item { Text("Рекомендуемые", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(registryMatches, key = { "reg_${it.id}" }) { entry ->
                val installed = PluginManager.isInstalled(context, entry.id)
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().animateItem()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                            Text(entry.icon, fontSize = 20.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("@${entry.id}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (installed) {
                            Text("Установлено ✓", color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        } else {
                            Button(onClick = { onInstallRegistry(entry) }, enabled = busyId == null, shape = RoundedCornerShape(12.dp)) {
                                Text(if (busyId == entry.id) "…" else "Скачать", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        if (extraMatches.isNotEmpty()) {
            item { Text("Полезное офлайн", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(extraMatches, key = { "ext_${it.id}" }) { meta ->
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().animateItem()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                            Text(meta.icon, fontSize = 20.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(meta.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("@${meta.id}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(onClick = { onInstallExtra(meta) }, enabled = busyId == null, shape = RoundedCornerShape(12.dp)) {
                            Text(if (busyId == meta.id) "…" else "Установить", fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        if (installedMatches.isEmpty() && registryMatches.isEmpty() && extraMatches.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ничего не найдено", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Попробуйте другой запрос", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun PluginStoreScreen(
    settings: AppSettings,
    plugins: List<PluginMeta>,
    onPluginsChanged: () -> Unit,
    onOpenPlugin: (PluginMeta) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeSection by remember { mutableStateOf<PluginStoreSection?>(null) }
    var query by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<RegistryEntry>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var urlDraft by remember { mutableStateOf(PluginManager.registryUrl(context)) }
    var showUrlEditor by remember { mutableStateOf(false) }
    var installingPkg by remember { mutableStateOf<String?>(null) }
    val extraList = remember(plugins) {
        ExtraCatalog.PLUGIN_IDS.mapNotNull { PluginManager.readBundledExtra(context, it) }
    }

    BackHandler(enabled = activeSection != null || query.isNotBlank()) {
        if (activeSection != null) {
            activeSection = null
            query = ""
        } else {
            query = ""
        }
    }

    fun refresh() {
        scope.launch {
            loading = true
            errorText = null
            try {
                val fetched = withContext(Dispatchers.IO) { PluginManager.fetchRegistry(urlDraft.trim()) }
                entries = fetched
            } catch (e: Exception) {
                entries = emptyList()
                errorText = e.message ?: "Не удалось загрузить каталог"
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    fun install(entry: RegistryEntry) {
        if (busyId != null) return
        scope.launch {
            busyId = entry.id
            try {
                withContext(Dispatchers.IO) {
                    val bytes = PluginManager.download(entry.downloadUrl)
                    PluginManager.install(context, entry.id, bytes, entry)
                }
                onPluginsChanged()
                Toast.makeText(context, "Плагин «${entry.name}» установлен", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Ошибка установки: ${e.message}", Toast.LENGTH_LONG).show()
            }
            busyId = null
        }
    }

    fun installExtra(meta: PluginMeta) {
        if (busyId != null) return
        scope.launch {
            busyId = meta.id
            try {
                withContext(Dispatchers.IO) { PluginManager.installBundledExtra(context, meta.id) }
                onPluginsChanged()
                Toast.makeText(context, "Плагин «${meta.name}» установлен", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Ошибка установки: ${e.message}", Toast.LENGTH_LONG).show()
            }
            busyId = null
        }
    }

    fun installPackage(pkg: ExtraPackage) {
        if (busyId != null || installingPkg != null) return
        scope.launch {
            installingPkg = pkg.id
            try {
                val n = withContext(Dispatchers.IO) { PluginManager.installExtraPackage(context, pkg) }
                onPluginsChanged()
                val msg = if (n > 0) "Пакет «${pkg.name}»: установлено плагинов — $n"
                else "Все плагины пакета уже установлены"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Ошибка установки: ${e.message}", Toast.LENGTH_LONG).show()
            }
            installingPkg = null
        }
    }

    val accent = roleColor(settings.sectionColor, accentColor(settings.accent))
    val headerColor = roleColor(settings.headerColor, mixColors(MaterialTheme.colorScheme.surface, accent, 0.14f))
    val headerBottom = mixColors(headerColor, Color.Black, 0.16f)
    val headerContentColor = contrastColor(headerColor)
    val headerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, headerShape, clip = false)
                .clip(headerShape)
                .background(Brush.verticalGradient(listOf(headerColor, headerBottom)))
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.15f),
                        radius = maxOf(size.width * 0.55f, 1f)
                    ),
                    radius = maxOf(size.width * 0.55f, 1f),
                    center = Offset(size.width * 0.90f, size.height * 0.15f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 10.dp, end = 12.dp, top = 12.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = headerContentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable {
                        if (activeSection != null) {
                            activeSection = null
                            query = ""
                        } else {
                            onClose()
                        }
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = headerContentColor, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = activeSection?.title ?: "Плагины",
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "store-header-title"
                    ) { title ->
                        Text(
                            text = title,
                            color = headerContentColor,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = activeSection?.subtitle ?: "Бесплатные дополнения и фоны для них",
                        color = headerContentColor.copy(alpha = 0.75f),
                        fontSize = 12.sp
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = headerContentColor.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable { showUrlEditor = !showUrlEditor }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Create, contentDescription = "Адрес каталога", tint = headerContentColor, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("@id или название плагина") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                trailingIcon = {
                    AnimatedVisibility(
                        visible = query.isNotEmpty(),
                        enter = scaleIn() + fadeIn(),
                        exit = scaleOut() + fadeOut()
                    ) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, contentDescription = "Очистить") }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent
                )
            )
            AnimatedVisibility(
                visible = showUrlEditor,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(Modifier.padding(top = 8.dp)) {
                    Text("Адрес каталога (index.json на GitHub)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = urlDraft,
                            onValueChange = { urlDraft = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                PluginManager.setRegistryUrl(context, urlDraft)
                                refresh()
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("ОК") }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = activeSection,
            modifier = Modifier.fillMaxWidth().weight(1f).navigationBarsPadding(),
            transitionSpec = {
                if (targetState != null) {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 6 }) togetherWith
                            fadeOut(tween(140))
                } else {
                    fadeIn(tween(200)) togetherWith
                            (fadeOut(tween(150)) + slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 6 })
                }
            },
            label = "plugin-store-nav"
        ) { section ->
            when (section) {
                null -> {
                    if (query.isNotBlank()) {
                        HubSearchResults(
                            query = query,
                            plugins = plugins,
                            entries = entries.orEmpty(),
                            extras = extraList,
                            accent = accent,
                            busyId = busyId,
                            onInstallRegistry = { install(it) },
                            onInstallExtra = { installExtra(it) },
                            onOpenPlugin = onOpenPlugin
                        )
                    } else {
                        val recCount = entries?.size
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PluginHubTile(
                                    section = PluginStoreSection.RECOMMENDED,
                                    badgeText = when {
                                        loading -> "Загрузка…"
                                        recCount != null && recCount > 0 -> "$recCount в каталоге"
                                        else -> "Онлайн-каталог"
                                    },
                                    onClick = { activeSection = PluginStoreSection.RECOMMENDED },
                                    modifier = Modifier.weight(1f)
                                )
                                PluginHubTile(
                                    section = PluginStoreSection.EXTRA,
                                    badgeText = "${extraList.size} без сети",
                                    onClick = { activeSection = PluginStoreSection.EXTRA },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PluginHubTile(
                                    section = PluginStoreSection.PACKAGES,
                                    badgeText = "${ExtraCatalog.PACKAGES.size} наборов",
                                    onClick = { activeSection = PluginStoreSection.PACKAGES },
                                    modifier = Modifier.weight(1f)
                                )
                                PluginHubTile(
                                    section = PluginStoreSection.MINE,
                                    badgeText = "Установлено: ${plugins.size}",
                                    onClick = { activeSection = PluginStoreSection.MINE },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                PluginStoreSection.RECOMMENDED -> RecommendedTab(
                    entries = entries,
                    loading = loading,
                    errorText = errorText,
                    query = query,
                    accent = accent,
                    busyId = busyId,
                    onRefresh = { refresh() },
                    onInstall = { install(it) }
                )
                PluginStoreSection.EXTRA -> ExtraPluginsTab(
                    extras = extraList,
                    query = query,
                    accent = accent,
                    busyId = busyId,
                    onInstall = { installExtra(it) }
                )
                PluginStoreSection.PACKAGES -> PackageListTab(
                    packages = ExtraCatalog.PACKAGES,
                    extras = extraList,
                    query = query,
                    accent = accent,
                    installingPkg = installingPkg,
                    onInstall = { installPackage(it) }
                )
                PluginStoreSection.MINE -> MyPluginsTab(
                    plugins = plugins,
                    query = query,
                    accent = accent,
                    onPluginsChanged = onPluginsChanged,
                    onOpenPlugin = onOpenPlugin
                )
            }
        }
    }
}