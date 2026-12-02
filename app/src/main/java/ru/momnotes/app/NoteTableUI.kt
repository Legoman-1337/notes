// --- START OF FILE NoteTableUI.kt ---

package ru.momnotes.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale

private val TableEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private data class TableCellAddress(val row: Int, val column: Int)

private fun parseNumericCell(raw: String): Double? {
    val plain = RichTextDocument.plainText(raw).trim()
    if (plain.isEmpty()) return null
    val cleaned = plain.replace(" ", "").replace("₽", "").replace("$", "").replace("€", "").replace("%", "").replace(',', '.')
    return cleaned.toDoubleOrNull()
}

private fun formatTableSum(sum: Double): String {
    val rounded = kotlin.math.round(sum * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString()
    else String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
}

@Composable
internal fun NoteTableEditor(
    table: NoteTable,
    index: Int,
    activeTheme: NoteThemeSpec?,
    customTableColorHex: String,
    onUpdateTable: (NoteTable) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var editingCell by remember(table.id) { mutableStateOf<TableCellAddress?>(null) }
    var cellDraft by remember(table.id) { mutableStateOf("") }
    var tableMenuExpanded by remember(table.id) { mutableStateOf(false) }
    var showColumnTotals by remember(table.id) { mutableStateOf(false) }

    val customTint = parseHexColor(customTableColorHex)
    val accentColor = activeTheme?.accentColor ?: MaterialTheme.colorScheme.primary
    val containerColor = when {
        customTint != null -> mixColors(MaterialTheme.colorScheme.surface, customTint, 0.34f)
        activeTheme == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
        activeTheme.isDark -> mixColors(activeTheme.surfaceTint, Color.Black, 0.24f).copy(alpha = 0.88f)
        else -> Color.White.copy(alpha = 0.88f)
    }
    val borderColor = when {
        customTint != null -> customTint.copy(alpha = 0.52f)
        activeTheme != null -> activeTheme.accentColor.copy(alpha = 0.38f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.36f)
    }
    val gridDividerColor = borderColor.copy(alpha = 0.36f)
    val headerCellBg = when {
        customTint != null -> mixColors(customTint, accentColor, 0.24f)
        activeTheme != null -> activeTheme.accentColor.copy(alpha = if (activeTheme.isDark) 0.24f else 0.16f)
        else -> mixColors(MaterialTheme.colorScheme.surfaceVariant, accentColor, 0.18f)
    }
    val evenCellBg = when {
        customTint != null -> mixColors(customTint, MaterialTheme.colorScheme.background, 0.22f)
        activeTheme == null -> MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        activeTheme.isDark -> activeTheme.surfaceTint.copy(alpha = 0.64f)
        else -> Color.White.copy(alpha = 0.84f)
    }
    val oddCellBg = when {
        customTint != null -> mixColors(evenCellBg, accentColor, 0.06f)
        activeTheme == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.44f)
        activeTheme.isDark -> mixColors(activeTheme.surfaceTint, Color.White, 0.05f).copy(alpha = 0.72f)
        else -> activeTheme.surfaceTint.copy(alpha = 0.56f)
    }
    val gutterBg = when {
        customTint != null -> mixColors(headerCellBg, evenCellBg, 0.55f)
        activeTheme?.isDark == true -> Color.Black.copy(alpha = 0.24f)
        activeTheme != null -> Color.Black.copy(alpha = 0.035f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
    }
    val titleColor = when {
        customTint != null -> contrastColor(containerColor)
        activeTheme != null -> activeTheme.textColor
        else -> MaterialTheme.colorScheme.onSurface
    }
    val mutedColor = when {
        customTint != null -> titleColor.copy(alpha = 0.65f)
        activeTheme != null -> activeTheme.mutedColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val rowCount = table.cells.size
    val colCount = (table.cells.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
    val columnSums = remember(table.cells, showColumnTotals) {
        if (!showColumnTotals || rowCount <= 1) emptyList()
        else (0 until colCount).map { col ->
            val values = table.cells.drop(1).mapNotNull { row -> parseNumericCell(row.getOrNull(col).orEmpty()) }
            if (values.isNotEmpty()) formatTableSum(values.sum()) else ""
        }
    }

    val sigmaChipBg by animateColorAsState(
        targetValue = if (showColumnTotals) accentColor else accentColor.copy(alpha = 0.14f),
        animationSpec = tween(200, easing = TableEase),
        label = "table-sigma-bg"
    )
    val sigmaChipFg = if (showColumnTotals) contrastColor(accentColor) else accentColor

    val gutterWidth = 30.dp
    val colWidth = when {
        colCount <= 2 -> 144.dp
        colCount == 3 -> 100.dp
        else -> 116.dp
    }
    val totalGridWidth = gutterWidth + (colWidth + 1.dp) * colCount
    val hScroll = rememberScrollState()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    NoteVectorIcon("table", accentColor, size = 15.dp)
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Таблица $index",
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = titleColor.copy(alpha = 0.08f)
                        ) {
                            Text(
                                "$rowCount×$colCount",
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                color = mutedColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable {
                        onUpdateTable(table.copy(cells = table.cells + listOf(List(colCount) { "" })))
                    }
                ) {
                    Text(
                        "+ Стр",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable {
                        if (colCount < 8) {
                            onUpdateTable(table.copy(cells = table.cells.map { row ->
                                val padded = row + List((colCount - row.size).coerceAtLeast(0)) { "" }
                                padded + ""
                            }))
                        } else {
                            Toast.makeText(context, "Максимум 8 столбцов", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text(
                        "+ Стлб",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = sigmaChipBg,
                    modifier = Modifier.clip(RoundedCornerShape(9.dp)).clickable {
                        showColumnTotals = !showColumnTotals
                    }
                ) {
                    Text(
                        "Σ",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        color = sigmaChipFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box {
                    IconButton(onClick = { tableMenuExpanded = true }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Действия с таблицей", tint = mutedColor, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = tableMenuExpanded, onDismissRequest = { tableMenuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(if (showColumnTotals) "Скрыть итоги Σ" else "Показать итоги Σ") },
                            onClick = { showColumnTotals = !showColumnTotals; tableMenuExpanded = false }
                        )
                        if (rowCount > 2) {
                            DropdownMenuItem(
                                text = { Text("Сортировать по 1-му столбцу") },
                                onClick = {
                                    val header = table.cells.first()
                                    val sortedBody = table.cells.drop(1).sortedBy {
                                        RichTextDocument.plainText(it.firstOrNull().orEmpty()).lowercase(Locale.getDefault())
                                    }
                                    onUpdateTable(table.copy(cells = listOf(header) + sortedBody))
                                    tableMenuExpanded = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Скопировать таблицу (Markdown)") },
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Таблица $index", table.toMarkdownTable()))
                                Toast.makeText(context, "Таблица скопирована", Toast.LENGTH_SHORT).show()
                                tableMenuExpanded = false
                            }
                        )
                        if (rowCount > 1) {
                            DropdownMenuItem(
                                text = { Text("Удалить последнюю строку") },
                                onClick = {
                                    onUpdateTable(table.copy(cells = table.cells.dropLast(1)))
                                    tableMenuExpanded = false
                                }
                            )
                        }
                        if (colCount > 1) {
                            DropdownMenuItem(
                                text = { Text("Удалить последний столбец") },
                                onClick = {
                                    onUpdateTable(table.copy(cells = table.cells.map { it.dropLast(1) }))
                                    tableMenuExpanded = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Удалить таблицу", color = MaterialTheme.colorScheme.error) },
                            onClick = { tableMenuExpanded = false; onDelete() }
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            Box(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().horizontalScroll(hScroll)) {
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.68f))
                    ) {
                        Column(Modifier.width(totalGridWidth)) {
                            table.cells.forEachIndexed { rowIndex, rawRow ->
                                val isHeader = rowIndex == 0
                                val rowBg = when {
                                    isHeader -> headerCellBg
                                    rowIndex % 2 == 1 -> evenCellBg
                                    else -> oddCellBg
                                }
                                val cellText = when {
                                    customTint != null -> contrastColor(rowBg)
                                    activeTheme != null -> activeTheme.textColor
                                    else -> contrastColor(rowBg)
                                }
                                val gutterTextColor = if (isHeader) accentColor else cellText.copy(alpha = 0.42f)

                                Row(
                                    modifier = Modifier
                                        .width(totalGridWidth)
                                        .height(IntrinsicSize.Max)
                                        .background(rowBg),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(gutterWidth)
                                            .fillMaxHeight()
                                            .background(if (isHeader) headerCellBg else gutterBg)
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isHeader) "#" else rowIndex.toString(),
                                            color = gutterTextColor,
                                            fontSize = 10.sp,
                                            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Medium,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    for (columnIndex in 0 until colCount) {
                                        val cell = rawRow.getOrNull(columnIndex).orEmpty()
                                        val isBlankCell = RichTextDocument.plainText(cell).isBlank()

                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .fillMaxHeight()
                                                .background(gridDividerColor)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(colWidth)
                                                .fillMaxHeight()
                                                .clickable {
                                                    editingCell = TableCellAddress(rowIndex, columnIndex)
                                                    cellDraft = cell
                                                }
                                                .padding(horizontal = 10.dp, vertical = if (isHeader) 10.dp else 11.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            if (isBlankCell) {
                                                if (isHeader) {
                                                    Text(
                                                        text = "Столб. ${columnIndex + 1}",
                                                        color = cellText.copy(alpha = 0.46f),
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 12.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = RichTextDocument.annotatedString(cell),
                                                    color = cellText,
                                                    fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                                                    fontSize = 13.sp,
                                                    lineHeight = 18.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                if (rowIndex < table.cells.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(if (isHeader) 1.5.dp else 0.8.dp)
                                            .background(if (isHeader) accentColor.copy(alpha = 0.55f) else gridDividerColor)
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = showColumnTotals && columnSums.isNotEmpty(),
                                enter = expandVertically(tween(220, easing = TableEase)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
                            ) {
                                Column(Modifier.width(totalGridWidth)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.5.dp)
                                            .background(accentColor.copy(alpha = 0.65f))
                                    )
                                    Row(
                                        modifier = Modifier
                                            .width(totalGridWidth)
                                            .height(IntrinsicSize.Max)
                                            .background(accentColor.copy(alpha = 0.14f)),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(gutterWidth)
                                                .fillMaxHeight()
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "Σ",
                                                color = accentColor,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        columnSums.forEachIndexed { columnIndex, sumText ->
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .fillMaxHeight()
                                                    .background(gridDividerColor)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(colWidth)
                                                    .fillMaxHeight()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = if (sumText.isNotEmpty()) sumText else if (columnIndex == 0) "Итого" else "—",
                                                    color = if (sumText.isNotEmpty()) accentColor else mutedColor.copy(alpha = 0.55f),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Мягкий индикатор скролла по краям для широких таблиц
                if (hScroll.value < hScroll.maxValue) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(16.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, containerColor.copy(alpha = 0.86f))
                                )
                            )
                    )
                }
            }
        }
    }

    editingCell?.let { address ->
        val dialogBg = activeTheme?.surfaceTint ?: MaterialTheme.colorScheme.surface
        val dialogText = activeTheme?.textColor ?: MaterialTheme.colorScheme.onSurface
        val dialogMuted = activeTheme?.mutedColor ?: MaterialTheme.colorScheme.onSurfaceVariant

        fun committedCells(): List<List<String>> = table.cells.mapIndexed { r, row ->
            val uniform = List(colCount) { c -> row.getOrNull(c).orEmpty() }
            if (r == address.row) uniform.mapIndexed { c, cell -> if (c == address.column) cellDraft else cell } else uniform
        }

        fun updateCurrentCellAndClose(nextCells: List<List<String>>) {
            onUpdateTable(table.copy(cells = nextCells))
            editingCell = null
        }

        fun moveSelection(delta: Int) {
            val saved = committedCells()
            onUpdateTable(table.copy(cells = saved))
            val linear = (address.row * colCount + address.column + delta).coerceIn(0, rowCount * colCount - 1)
            val nextRow = linear / colCount
            val nextCol = linear % colCount
            editingCell = TableCellAddress(nextRow, nextCol)
            cellDraft = saved.getOrNull(nextRow)?.getOrNull(nextCol).orEmpty()
        }

        val linearPos = address.row * colCount + address.column
        val totalCells = rowCount * colCount

        Dialog(
            onDismissRequest = { editingCell = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 18.dp),
                shape = RoundedCornerShape(26.dp),
                color = dialogBg,
                border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.44f)),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (address.row == 0) "Заголовок столбца ${address.column + 1}"
                                else "Строка ${address.row} · Столбец ${address.column + 1}",
                                color = dialogText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Поддерживает цвет, жирный, размер и шрифт", color = dialogMuted, fontSize = 11.sp)
                        }
                        Surface(
                            shape = CircleShape,
                            color = dialogText.copy(alpha = 0.08f),
                            modifier = Modifier.size(32.dp).clip(CircleShape).clickable { editingCell = null }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = dialogMuted, modifier = Modifier.size(17.dp))
                            }
                        }
                    }

                    RichTextField(
                        value = cellDraft,
                        onValueChange = { cellDraft = it },
                        label = "",
                        editorHeight = 165.dp,
                        textColor = dialogText,
                        hintColor = dialogMuted.copy(alpha = 0.55f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accentColor.copy(alpha = 0.14f),
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { cellDraft = "" }
                        ) {
                            Text("Очистить", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accentColor.copy(alpha = 0.14f),
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                                val updated = committedCells().toMutableList()
                                updated.add(address.row + 1, List(colCount) { "" })
                                updateCurrentCellAndClose(updated)
                            }
                        ) {
                            Text("+ Строка ниже", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (colCount < 8) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accentColor.copy(alpha = 0.14f),
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                                    val updated = committedCells().map { row ->
                                        row.toMutableList().apply { add(address.column + 1, "") }
                                    }
                                    updateCurrentCellAndClose(updated)
                                }
                            ) {
                                Text("+ Столбец правее", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (rowCount > 1) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                                    val updated = committedCells().filterIndexed { idx, _ -> idx != address.row }
                                    updateCurrentCellAndClose(updated)
                                }
                            ) {
                                Text("Удалить строку", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.error, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (colCount > 1) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                                    val updated = committedCells().map { row ->
                                        row.filterIndexed { idx, _ -> idx != address.column }
                                    }
                                    updateCurrentCellAndClose(updated)
                                }
                            ) {
                                Text("Удалить столбец", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.error, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = dialogText.copy(alpha = if (linearPos > 0) 0.10f else 0.04f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable(enabled = linearPos > 0) { moveSelection(-1) }
                            ) {
                                Text(
                                    "‹ Пред.",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    color = if (linearPos > 0) dialogText else dialogMuted.copy(alpha = 0.35f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = dialogText.copy(alpha = if (linearPos < totalCells - 1) 0.10f else 0.04f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable(enabled = linearPos < totalCells - 1) { moveSelection(1) }
                            ) {
                                Text(
                                    "След. ›",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    color = if (linearPos < totalCells - 1) dialogText else dialogMuted.copy(alpha = 0.35f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        Button(
                            onClick = { updateCurrentCellAndClose(committedCells()) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = contrastColor(accentColor)
                            )
                        ) {
                            Text("Готово", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}