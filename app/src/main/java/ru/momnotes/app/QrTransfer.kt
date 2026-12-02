package ru.momnotes.app

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.util.JsonWriter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

internal sealed class QrDeepLinkTarget {
    data class NotesSync(
        val ip: String,
        val port: Int,
        val token: String,
        val isPushToPc: Boolean = false
    ) : QrDeepLinkTarget()

    data class PlusJoin(
        val ip: String,
        val port: Int,
        val token: String,
        val isCreatorFamily: Boolean = false
    ) : QrDeepLinkTarget()
}

internal object QrTransferBus {
    var pendingTarget by mutableStateOf<QrDeepLinkTarget?>(null)

    fun handleUri(uri: Uri?): Boolean {
        if (uri == null || uri.scheme != "momnotes") return false
        val ip = uri.getQueryParameter("ip").orEmpty().trim()
        val port = uri.getQueryParameter("port")?.toIntOrNull() ?: 0
        val token = uri.getQueryParameter("t").orEmpty().trim()
        if (ip.isBlank() || port !in 1..65535 || token.isBlank()) return false
        return when (uri.host) {
            "notes-sync" -> {
                pendingTarget = QrDeepLinkTarget.NotesSync(ip, port, token, isPushToPc = false)
                true
            }
            "pc-pair" -> {
                pendingTarget = QrDeepLinkTarget.NotesSync(ip, port, token, isPushToPc = true)
                true
            }
            "plus-join" -> {
                pendingTarget = QrDeepLinkTarget.PlusJoin(ip, port, token, isCreatorFamily = false)
                true
            }
            "family-owner" -> {
                pendingTarget = QrDeepLinkTarget.PlusJoin(ip, port, token, isCreatorFamily = true)
                true
            }
            else -> false
        }
    }

    fun parseManualCode(raw: String): QrDeepLinkTarget? {
        val text = raw.trim()
        if (text.startsWith("momnotes://")) {
            val uri = runCatching { Uri.parse(text) }.getOrNull() ?: return null
            val ip = uri.getQueryParameter("ip").orEmpty().trim()
            val port = uri.getQueryParameter("port")?.toIntOrNull() ?: 0
            val token = uri.getQueryParameter("t").orEmpty().trim()
            if (ip.isBlank() || port !in 1..65535 || token.isBlank()) return null
            return when (uri.host) {
                "notes-sync" -> QrDeepLinkTarget.NotesSync(ip, port, token, isPushToPc = false)
                "pc-pair" -> QrDeepLinkTarget.NotesSync(ip, port, token, isPushToPc = true)
                "plus-join" -> QrDeepLinkTarget.PlusJoin(ip, port, token, isCreatorFamily = false)
                "family-owner" -> QrDeepLinkTarget.PlusJoin(ip, port, token, isCreatorFamily = true)
                else -> null
            }
        }
        val parts = text.split(':')
        if (parts.size == 4) {
            val kind = parts[0].uppercase(Locale.ROOT)
            val ip = parts[1].trim()
            val port = parts[2].toIntOrNull() ?: return null
            val token = parts[3].trim()
            if (ip.isBlank() || token.isBlank()) return null
            return when (kind) {
                "N" -> QrDeepLinkTarget.NotesSync(ip, port, token, isPushToPc = false)
                "PC" -> QrDeepLinkTarget.NotesSync(ip, port, token, isPushToPc = true)
                "P" -> QrDeepLinkTarget.PlusJoin(ip, port, token, isCreatorFamily = false)
                "DF" -> QrDeepLinkTarget.PlusJoin(ip, port, token, isCreatorFamily = true)
                else -> null
            }
        }
        return null
    }
}

/**
 * Хранилище единственного привязанного ПК для бесплатных и промо-пользователей (отвязка в любой момент).
 */
internal object FreePcSlotStore {
    private const val PREFS = "mom_notes_plus"
    private const val KEY_PC_ID = "free_bound_pc_id"
    private const val KEY_PC_NAME = "free_bound_pc_name"
    private const val KEY_PC_AT = "free_bound_pc_at"

    data class BoundPc(val pcId: String, val pcName: String, val boundAt: Long)

    fun getBoundPc(context: Context): BoundPc? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = prefs.getString(KEY_PC_ID, "").orEmpty()
        if (id.isBlank()) return null
        return BoundPc(
            pcId = id,
            pcName = prefs.getString(KEY_PC_NAME, "Мой ПК").orEmpty().ifBlank { "Мой ПК" },
            boundAt = prefs.getLong(KEY_PC_AT, 0L)
        )
    }

    fun tryBindPc(context: Context, pcId: String, pcName: String): Pair<Boolean, String> {
        val cleanId = pcId.trim().ifBlank { "default_pc" }
        val cleanName = pcName.trim().ifBlank { "ПК" }.take(40)
        val current = getBoundPc(context)
        if (current != null && current.pcId != cleanId) {
            return false to "Уже подключён «${current.pcName}». В бесплатном/промо режиме можно подключить только 1 ПК — отвяжите старый ПК, чтобы привязать новый."
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PC_ID, cleanId)
            .putString(KEY_PC_NAME, cleanName)
            .putLong(KEY_PC_AT, NotesPlusManager.monotonicNow(context))
            .commit()
        return true to "ПК «$cleanName» подключён!"
    }

    fun unbindPc(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_PC_ID)
            .remove(KEY_PC_NAME)
            .remove(KEY_PC_AT)
            .commit()
    }
}

/**
 * Чистый Kotlin-генератор QR-кодов (ISO/IEC 18004, Byte mode, EC Level L, Versions 1..10).
 */
internal object QrMatrixEncoder {
    private val EXP = IntArray(512)
    private val LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            EXP[i] = x
            EXP[i + 255] = x
            LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
    }

    private data class VersionSpec(
        val version: Int,
        val totalDataBytes: Int,
        val ecPerBlock: Int,
        val blocksGroup1: Int,
        val dataBytesGroup1: Int,
        val blocksGroup2: Int,
        val dataBytesGroup2: Int,
        val alignments: IntArray
    )

    private val specs = listOf(
        VersionSpec(1, 19, 7, 1, 19, 0, 0, intArrayOf()),
        VersionSpec(2, 34, 10, 1, 34, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 55, 15, 1, 55, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 80, 20, 1, 80, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 108, 26, 1, 108, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 136, 18, 2, 68, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 156, 20, 2, 78, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 194, 24, 2, 97, 0, 0, intArrayOf(6, 24, 42)),
        VersionSpec(9, 232, 30, 2, 116, 0, 0, intArrayOf(6, 26, 46)),
        VersionSpec(10, 274, 18, 2, 68, 2, 69, intArrayOf(6, 28, 50))
    )

    private fun gfMul(a: Int, b: Int): Int =
        if (a == 0 || b == 0) 0 else EXP[LOG[a] + LOG[b]]

    private fun rsGeneratorPoly(ecLen: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until ecLen) {
            val next = IntArray(poly.size + 1)
            val factor = EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], factor)
            }
            poly = next
        }
        return poly
    }

    private fun rsEncode(data: ByteArray, ecLen: Int): ByteArray {
        val gen = rsGeneratorPoly(ecLen)
        val res = IntArray(data.size + ecLen)
        for (i in data.indices) res[i] = data[i].toInt() and 0xFF
        for (i in data.indices) {
            val factor = res[i]
            if (factor != 0) {
                for (j in gen.indices) {
                    res[i + j] = res[i + j] xor gfMul(gen[j], factor)
                }
            }
        }
        return ByteArray(ecLen) { idx -> res[data.size + idx].toByte() }
    }

    fun encode(text: String): Array<BooleanArray>? {
        val payload = text.toByteArray(Charsets.UTF_8)
        val spec = specs.firstOrNull { sp ->
            val lenBits = if (sp.version < 10) 8 else 16
            val neededBits = 4 + lenBits + payload.size * 8
            neededBits <= sp.totalDataBytes * 8
        } ?: return null

        val bitBuf = ArrayList<Int>(spec.totalDataBytes * 8)
        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bitBuf.add((value ushr i) and 1)
        }

        pushBits(0b0100, 4)
        pushBits(payload.size, if (spec.version < 10) 8 else 16)
        for (b in payload) pushBits(b.toInt() and 0xFF, 8)

        val capacityBits = spec.totalDataBytes * 8
        val termBits = minOf(4, capacityBits - bitBuf.size)
        repeat(termBits) { bitBuf.add(0) }
        while (bitBuf.size % 8 != 0) bitBuf.add(0)

        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (bitBuf.size < capacityBits) {
            pushBits(padBytes[padIdx % 2], 8)
            padIdx++
        }

        val dataBytes = ByteArray(spec.totalDataBytes) { idx ->
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bitBuf[idx * 8 + b]
            v.toByte()
        }

        val dataBlocks = mutableListOf<ByteArray>()
        val ecBlocks = mutableListOf<ByteArray>()
        var offset = 0
        repeat(spec.blocksGroup1) {
            val block = dataBytes.copyOfRange(offset, offset + spec.dataBytesGroup1)
            offset += spec.dataBytesGroup1
            dataBlocks.add(block)
            ecBlocks.add(rsEncode(block, spec.ecPerBlock))
        }
        repeat(spec.blocksGroup2) {
            val block = dataBytes.copyOfRange(offset, offset + spec.dataBytesGroup2)
            offset += spec.dataBytesGroup2
            dataBlocks.add(block)
            ecBlocks.add(rsEncode(block, spec.ecPerBlock))
        }

        val interleaved = ArrayList<Int>()
        val maxDataLen = maxOf(spec.dataBytesGroup1, spec.dataBytesGroup2)
        for (i in 0 until maxDataLen) {
            for (blk in dataBlocks) {
                if (i < blk.size) interleaved.add(blk[i].toInt() and 0xFF)
            }
        }
        for (i in 0 until spec.ecPerBlock) {
            for (ec in ecBlocks) interleaved.add(ec[i].toInt() and 0xFF)
        }

        val size = 17 + spec.version * 4
        val modules = Array(size) { BooleanArray(size) }
        val reserved = Array(size) { BooleanArray(size) }

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                modules[r][c] = dark
                reserved[r][c] = true
            }
        }

        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r !in 0 until size || c !in 0 until size) continue
                    val dark = dr in 0..6 && dc in 0..6 && (
                            dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4)
                            )
                    setFunc(r, c, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            if (!reserved[6][i]) setFunc(6, i, dark)
            if (!reserved[i][6]) setFunc(i, 6, dark)
        }

        for (ar in spec.alignments) {
            for (ac in spec.alignments) {
                if (reserved[ar][ac]) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = abs(dr) == 2 || abs(dc) == 2 || (dr == 0 && dc == 0)
                        setFunc(ar + dr, ac + dc, dark)
                    }
                }
            }
        }

        setFunc(size - 8, 8, true)

        for (i in 0..8) {
            if (i != 6) {
                reserved[8][i] = true
                reserved[i][8] = true
            }
        }
        for (i in size - 8 until size) reserved[8][i] = true
        for (i in size - 7 until size) reserved[i][8] = true

        if (spec.version >= 7) {
            var verBits = spec.version shl 12
            val gen = 0x1F25
            for (i in 17 downTo 12) {
                if ((verBits and (1 shl i)) != 0) verBits = verBits xor (gen shl (i - 12))
            }
            val fullVer = (spec.version shl 12) or verBits
            for (i in 0 until 18) {
                val dark = ((fullVer ushr i) and 1) == 1
                val r = i / 3
                val c = size - 11 + (i % 3)
                setFunc(r, c, dark)
                setFunc(c, r, dark)
            }
        }

        val dataBits = ArrayList<Boolean>(interleaved.size * 8)
        for (b in interleaved) {
            for (bit in 7 downTo 0) dataBits.add(((b ushr bit) and 1) == 1)
        }

        var bitIndex = 0
        var upward = true
        var col = size - 1
        while (col > 0) {
            if (col == 6) col--
            var step = 0
            while (step < size) {
                val r = if (upward) size - 1 - step else step
                for (cOffset in 0..1) {
                    val c = col - cOffset
                    if (!reserved[r][c]) {
                        val bit = if (bitIndex < dataBits.size) dataBits[bitIndex++] else false
                        modules[r][c] = bit
                    }
                }
                step++
            }
            upward = !upward
            col -= 2
        }

        fun applyMask(mask: Int): Array<BooleanArray> {
            val out = Array(size) { r -> modules[r].clone() }
            for (r in 0 until size) {
                for (c in 0 until size) {
                    if (reserved[r][c]) continue
                    val invert = when (mask) {
                        0 -> (r + c) % 2 == 0
                        1 -> r % 2 == 0
                        2 -> c % 3 == 0
                        3 -> (r + c) % 3 == 0
                        4 -> ((r / 2) + (c / 3)) % 2 == 0
                        5 -> ((r * c) % 2) + ((r * c) % 3) == 0
                        6 -> (((r * c) % 2) + ((r * c) % 3)) % 2 == 0
                        else -> (((r + c) % 2) + ((r * c) % 3)) % 2 == 0
                    }
                    if (invert) out[r][c] = !out[r][c]
                }
            }
            return out
        }

        fun penalty(m: Array<BooleanArray>): Int {
            var score = 0
            for (r in 0 until size) {
                var run = 1
                for (c in 1 until size) {
                    if (m[r][c] == m[r][c - 1]) run++ else {
                        if (run >= 5) score += 3 + (run - 5)
                        run = 1
                    }
                }
                if (run >= 5) score += 3 + (run - 5)
            }
            for (c in 0 until size) {
                var run = 1
                for (r in 1 until size) {
                    if (m[r][c] == m[r - 1][c]) run++ else {
                        if (run >= 5) score += 3 + (run - 5)
                        run = 1
                    }
                }
                if (run >= 5) score += 3 + (run - 5)
            }
            return score
        }

        var bestMask = 0
        var bestGrid = applyMask(0)
        var bestScore = penalty(bestGrid)
        for (m in 1..7) {
            val cand = applyMask(m)
            val sc = penalty(cand)
            if (sc < bestScore) {
                bestScore = sc
                bestGrid = cand
                bestMask = m
            }
        }

        val formatData = (0b01 shl 3) or bestMask
        var rem = formatData shl 10
        val fmtGen = 0x537
        for (i in 14 downTo 10) {
            if ((rem and (1 shl i)) != 0) rem = rem xor (fmtGen shl (i - 10))
        }
        val fmtBits = ((formatData shl 10) or rem) xor 0x5412

        val c1 = listOf(8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8, 7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8)
        val c2 = listOf(
            size - 1 to 8, size - 2 to 8, size - 3 to 8, size - 4 to 8, size - 5 to 8, size - 6 to 8, size - 7 to 8,
            8 to size - 8, 8 to size - 7, 8 to size - 6, 8 to size - 5, 8 to size - 4, 8 to size - 3, 8 to size - 2, 8 to size - 1
        )
        for (idx in 0 until 15) {
            val dark = ((fmtBits ushr (14 - idx)) and 1) == 1
            bestGrid[c1[idx].first][c1[idx].second] = dark
            bestGrid[c2[idx].first][c2[idx].second] = dark
        }
        return bestGrid
    }

    private fun abs(v: Int): Int = if (v < 0) -v else v
}

internal fun renderQrBitmap(data: String, sizePx: Int = 900): Bitmap? {
    val matrix = QrMatrixEncoder.encode(data) ?: return null
    val n = matrix.size
    val quietModules = 4
    val totalModules = n + quietModules * 2
    val cellPx = maxOf(8, sizePx / totalModules)
    val imgSize = totalModules * cellPx
    val bmp = Bitmap.createBitmap(imgSize, imgSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(android.graphics.Color.WHITE)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(16, 22, 18)
        style = Paint.Style.FILL
    }
    for (r in 0 until n) {
        for (c in 0 until n) {
            if (matrix[r][c]) {
                val left = (c + quietModules) * cellPx.toFloat()
                val top = (r + quietModules) * cellPx.toFloat()
                canvas.drawRect(left, top, left + cellPx, top + cellPx, paint)
            }
        }
    }
    return bmp
}

internal suspend fun saveQrBitmapToGallery(context: Context, data: String): String = withContext(Dispatchers.IO) {
    val bmp = renderQrBitmap(data) ?: throw java.io.IOException("Не удалось сформировать QR-код")
    val fileName = "NotesPlus-QR-${System.currentTimeMillis()}.png"
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Удобные заметки")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw java.io.IOException("Не удалось сохранить QR в галерею")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: throw java.io.IOException("Не удалось записать QR-файл")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
            "Картинки/Удобные заметки/$fileName"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Удобные заметки"
            ).apply { mkdirs() }
            val dest = File(dir, fileName)
            FileOutputStream(dest).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
            dest.name
        }
    } finally {
        bmp.recycle()
    }
}

internal suspend fun shareQrBitmapToApp(context: Context, data: String, title: String) {
    val uri = withContext(Dispatchers.IO) {
        val bmp = renderQrBitmap(data) ?: return@withContext null
        try {
            val folder = File(context.cacheDir, "shared_notes").apply { mkdirs() }
            val file = File(folder, "qr-plus-${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } finally {
            bmp.recycle()
        }
    }
    if (uri == null) {
        Toast.makeText(context, "Не удалось подготовить картинку QR", Toast.LENGTH_SHORT).show()
        return
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(send, title).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
        .onFailure { Toast.makeText(context, "Не удалось открыть меню отправки", Toast.LENGTH_SHORT).show() }
}

@Composable
internal fun QrCodeView(
    data: String,
    modifier: Modifier = Modifier
) {
    val matrix = remember(data) { QrMatrixEncoder.encode(data) }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        if (matrix == null) {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Text("QR переполнен", color = Color.Black, fontSize = 12.sp)
            }
        } else {
            Canvas(Modifier.fillMaxSize().padding(14.dp)) {
                val n = matrix.size
                val cell = minOf(size.width, size.height) / n.toFloat()
                val offsetX = (size.width - cell * n) * 0.5f
                val offsetY = (size.height - cell * n) * 0.5f
                for (r in 0 until n) {
                    for (c in 0 until n) {
                        if (matrix[r][c]) {
                            drawRect(
                                color = Color(0xFF101612),
                                topLeft = Offset(offsetX + c * cell, offsetY + r * cell),
                                size = Size(cell + 0.5f, cell + 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun findLocalWifiIpv4(): String? {
    return runCatching {
        val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
        val candidates = mutableListOf<String>()
        while (ifaces.hasMoreElements()) {
            val nif = ifaces.nextElement()
            if (!nif.isUp || nif.isLoopback) continue
            val addrs = nif.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    val host = addr.hostAddress ?: continue
                    if (nif.name.startsWith("wlan") || nif.name.startsWith("ap")) return host
                    candidates.add(host)
                }
            }
        }
        candidates.firstOrNull()
    }.getOrNull()
}

private fun encodeFileToBase64QrChunked(file: File): String? {
    return try {
        val out = StringBuilder(((file.length() * 4L) / 3L + 16L).toInt().coerceAtLeast(64))
        val buf = ByteArray(12 * 1024)
        var pending = 0
        file.inputStream().buffered().use { input ->
            while (true) {
                val read = input.read(buf, pending, buf.size - pending)
                if (read <= 0) break
                val total = pending + read
                val fullTriples = (total / 3) * 3
                if (fullTriples > 0) {
                    out.append(Base64.encodeToString(buf, 0, fullTriples, Base64.NO_WRAP))
                }
                pending = total - fullTriples
                if (pending > 0) {
                    System.arraycopy(buf, fullTriples, buf, 0, pending)
                }
            }
            if (pending > 0) {
                out.append(Base64.encodeToString(buf, 0, pending, Base64.NO_WRAP))
            }
        }
        out.toString()
    } catch (_: Throwable) {
        null
    }
}

private fun writeBackupPayloadToFile(
    context: Context,
    notes: List<Note>,
    categories: List<String>,
    destFile: File
) {
    val mediaEntries = linkedMapOf<String, Pair<String, File>>()
    val pluginDataEntries = linkedMapOf<String, String>()
    val maxSingleBytes = 16L * 1024L * 1024L

    notes.forEach { n ->
        n.photoPaths.forEach { p ->
            val f = File(p)
            if (f.isFile && f.length() <= maxSingleBytes) mediaEntries[p] = "photo" to f
        }
        n.attachmentPaths.forEach { p ->
            val f = File(p)
            if (f.isFile && f.length() <= maxSingleBytes) mediaEntries[p] = "file" to f
        }
        n.pluginIds.forEach { pid ->
            val key = notePluginStorageKey(pid, n.id)
            val df = PluginManager.dataFile(context, key)
            if (df.isFile) runCatching { df.readText(Charsets.UTF_8) }.getOrNull()?.let { pluginDataEntries[key] = it }
        }
    }

    val accountSnapshot = NotesPlusManager.exportAccountSnapshotJson(context)
    val settingsSnapshot = appSettingsToBackupJson(readAppSettings(context))

    FileOutputStream(destFile).use { stream ->
        JsonWriter(BufferedWriter(OutputStreamWriter(stream, Charsets.UTF_8))).use { writer ->
            writer.beginObject()
            writer.name("format").value("mom_notes_backup")
            writer.name("backupVersion").value(3)

            writer.name("account")
            writeJsonObjectToWriter(writer, accountSnapshot)

            writer.name("settings")
            writeJsonObjectToWriter(writer, settingsSnapshot)

            writer.name("categories").beginArray()
            categories.forEach { writer.value(it) }
            writer.endArray()

            writer.name("notes").beginArray()
            notes.forEach { n ->
                writer.beginObject()
                writer.name("id").value(n.id)
                writer.name("category").value(n.category)
                writer.name("title").value(n.title)
                writer.name("body").value(n.body)
                writer.name("updatedAt").value(n.updatedAt)
                writer.name("createdAt").value(n.createdAt)
                writer.name("isFavorite").value(n.isFavorite)
                writer.name("isDeleted").value(n.isDeleted)
                writer.name("isLocked").value(n.isLocked)

                writer.name("photoPaths").beginArray()
                n.photoPaths.forEach { writer.value(it) }
                writer.endArray()

                writer.name("attachmentPaths").beginArray()
                n.attachmentPaths.forEach { writer.value(it) }
                writer.endArray()

                writer.name("photoIds").beginArray()
                n.photoIds.forEach { writer.value(it) }
                writer.endArray()

                writer.name("attachmentIds").beginArray()
                n.attachmentIds.forEach { writer.value(it) }
                writer.endArray()

                writer.name("tables").beginArray()
                n.tables.forEach { t ->
                    writer.beginObject()
                    writer.name("id").value(t.id)
                    writer.name("cells").beginArray()
                    t.cells.forEach { row ->
                        writer.beginArray()
                        row.forEach { writer.value(it) }
                        writer.endArray()
                    }
                    writer.endArray()
                    writer.endObject()
                }
                writer.endArray()

                writer.name("checklist").beginArray()
                n.checklist.forEach { item ->
                    writer.beginObject()
                    writer.name("id").value(item.id)
                    writer.name("text").value(item.text)
                    writer.name("checked").value(item.checked)
                    writer.endObject()
                }
                writer.endArray()

                writer.name("pluginIds").beginArray()
                n.pluginIds.forEach { writer.value(it) }
                writer.endArray()

                writer.name("aiAssistant").value(normalizeAiAssistant(n.aiAssistant))
                writer.name("aiInstruction").value(n.aiInstruction)
                writer.name("reminderAt").value(n.reminderAt)

                writer.name("reminders").beginArray()
                n.reminders.forEach { writer.value(it) }
                writer.endArray()

                writer.name("reminderTypes").beginObject()
                n.reminderTypes.forEach { (time, type) -> writer.name(time.toString()).value(type) }
                writer.endObject()

                writer.name("themeId").value(n.themeId)
                writer.endObject()
            }
            writer.endArray()

            writer.name("media").beginObject()
            mediaEntries.forEach { (path, pair) ->
                val (kind, file) = pair
                val encoded = encodeFileToBase64QrChunked(file) ?: return@forEach
                writer.name(path).beginObject()
                writer.name("name").value(file.name)
                writer.name("kind").value(kind)
                writer.name("data").value(encoded)
                writer.endObject()
            }
            writer.endObject()

            writer.name("notePluginData").beginObject()
            pluginDataEntries.forEach { (k, v) -> writer.name(k).value(v) }
            writer.endObject()

            writer.endObject()
            writer.flush()
        }
    }
}

private fun drainHttpHeaders(reader: BufferedReader) {
    var count = 0
    while (count < 40) {
        val line = reader.readLine() ?: break
        if (line.isEmpty()) break
        count++
    }
}

internal class LocalQrNotesServer(
    private val context: Context,
    private val notes: List<Note>,
    private val categories: List<String>,
    private val onTransferred: (Int) -> Unit
) {
    val token: String = UUID.randomUUID().toString().replace("-", "").take(10).uppercase(Locale.ROOT)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val payloadFile = File(context.cacheDir, "qr_notes_payload_$token.json")
    private val payloadLock = Any()
    private var payloadReady = false
    private var serverSocket: ServerSocket? = null
    private val running = AtomicBoolean(false)
    var port: Int = 0
        private set

    fun start(): Int {
        val ss = ServerSocket(0)
        serverSocket = ss
        port = ss.localPort
        running.set(true)
        Thread {
            while (running.get()) {
                val client = runCatching { ss.accept() }.getOrNull() ?: break
                Thread { handleClient(client) }.start()
            }
        }.start()
        return port
    }

    private fun ensurePayloadFile(): File {
        synchronized(payloadLock) {
            if (!payloadReady || !payloadFile.isFile) {
                writeBackupPayloadToFile(context, notes, categories, payloadFile)
                payloadReady = true
            }
            return payloadFile
        }
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            runCatching {
                s.soTimeout = 12_000
                val reader = BufferedInputStream(s.getInputStream()).bufferedReader(Charsets.UTF_8)
                val firstLine = reader.readLine() ?: return
                drainHttpHeaders(reader)
                val reqPath = firstLine.split(' ').getOrNull(1).orEmpty()
                val reqUri = Uri.parse("http://localhost$reqPath")
                val out = BufferedOutputStream(s.getOutputStream())

                if (reqUri.path == "/notes" && reqUri.getQueryParameter("t") == token) {
                    val file = ensurePayloadFile()
                    val header = "HTTP/1.1 200 OK\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${file.length()}\r\nConnection: close\r\n\r\n"
                    out.write(header.toByteArray(Charsets.US_ASCII))
                    FileInputStream(file).use { input ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            out.write(buf, 0, read)
                        }
                    }
                    out.flush()
                    mainHandler.post { onTransferred(notes.size) }
                } else {
                    val err = """{"ok":false,"message":"Неверный или устаревший токен"}""".toByteArray(Charsets.UTF_8)
                    val header = "HTTP/1.1 403 Forbidden\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${err.size}\r\nConnection: close\r\n\r\n"
                    out.write(header.toByteArray(Charsets.US_ASCII))
                    out.write(err)
                    out.flush()
                }
            }
        }
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { payloadFile.delete() }
    }
}

/**
 * Локальный одноразовый сервер подключения дополнительного устройства к подписке владельца.
 */
internal class LocalQrPlusShareServer(
    private val context: Context,
    private val onDeviceBound: (String) -> Unit
) {
    val token: String = UUID.randomUUID().toString().replace("-", "").take(12).uppercase(Locale.ROOT)
    val expiresAt: Long = NotesPlusManager.monotonicNow(context) + NotesPlusConfig.QR_TICKET_TTL_MS
    private val mainHandler = Handler(Looper.getMainLooper())
    private val consumed = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private val running = AtomicBoolean(false)
    var port: Int = 0
        private set

    fun start(): Int {
        val ss = ServerSocket(0)
        serverSocket = ss
        port = ss.localPort
        running.set(true)
        Thread {
            while (running.get()) {
                val client = runCatching { ss.accept() }.getOrNull() ?: break
                Thread { handleClient(client) }.start()
            }
        }.start()
        return port
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            runCatching {
                s.soTimeout = 10_000
                val reader = BufferedInputStream(s.getInputStream()).bufferedReader(Charsets.UTF_8)
                val firstLine = reader.readLine() ?: return
                drainHttpHeaders(reader)
                val reqPath = firstLine.split(' ').getOrNull(1).orEmpty()
                val reqUri = Uri.parse("http://localhost$reqPath")
                val out = BufferedOutputStream(s.getOutputStream())

                fun sendJson(status: String, obj: JSONObject) {
                    val bytes = obj.toString().toByteArray(Charsets.UTF_8)
                    val hdr = "HTTP/1.1 $status\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                    out.write(hdr.toByteArray(Charsets.US_ASCII))
                    out.write(bytes)
                    out.flush()
                }

                if (reqUri.path != "/plus-join" || reqUri.getQueryParameter("t") != token) {
                    sendJson("403 Forbidden", JSONObject().put("ok", false).put("message", "Неверный ключ подключения"))
                    return
                }
                if (NotesPlusManager.monotonicNow(context) > expiresAt) {
                    sendJson("410 Gone", JSONObject().put("ok", false).put("message", "Время действия приглашения (3 мин) истекло"))
                    return
                }
                if (!consumed.compareAndSet(false, true)) {
                    sendJson("410 Gone", JSONObject().put("ok", false).put("message", "Это приглашение уже использовано"))
                    return
                }

                val guestHash = reqUri.getQueryParameter("d").orEmpty().trim()
                val guestName = reqUri.getQueryParameter("n").orEmpty().trim().ifBlank { "Устройство" }
                val (bound, msg) = NotesPlusManager.bindGuestDevice(context, guestHash, guestName)
                if (!bound) {
                    consumed.set(false)
                    sendJson("409 Conflict", JSONObject().put("ok", false).put("message", msg))
                    return
                }

                val ownerHash = NotesPlusManager.getDeviceIdHash(context)
                val issuedAt = NotesPlusManager.monotonicNow(context)
                val nonce = UUID.randomUUID().toString().replace("-", "").take(16)
                val sig = NotesPlusManager.signExternalPayload("$ownerHash|$issuedAt|$nonce")

                sendJson(
                    "200 OK",
                    JSONObject()
                        .put("ok", true)
                        .put("ownerHash", ownerHash)
                        .put("issuedAt", issuedAt)
                        .put("nonce", nonce)
                        .put("signature", sig)
                )
                mainHandler.post { onDeviceBound(guestName) }
            }
        }
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
    }
}

/**
 * Потоковая отправка заметок, accountId и статуса подписки с телефона на ПК, который показывает QR (momnotes://pc-pair).
 */
internal suspend fun pushNotesToPcQrTarget(
    context: Context,
    target: QrDeepLinkTarget.NotesSync,
    notes: List<Note>,
    categories: List<String>
): PromoActivationResult = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    val cleanIp = target.ip.trim()
    val infoUrl = URL("http://$cleanIp:${target.port}/pc-info?t=${Uri.encode(target.token)}")
    val pcInfo = runCatching {
        val c = (infoUrl.openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
        }
        try {
            if (c.responseCode in 200..299) {
                val raw = c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                JSONObject(raw)
            } else null
        } finally {
            c.disconnect()
        }
    }.getOrNull()

    val pcId = pcInfo?.optString("pcId").orEmpty().ifBlank { cleanIp }
    val pcName = pcInfo?.optString("pcName").orEmpty().ifBlank { "ПК ($cleanIp)" }

    val isCreator = DevFamilyOwner.isCreatorOwner(appCtx)
    val role = NotesPlusManager.licenseRole(appCtx)
    when {
        isCreator -> {
            val (ok, msg) = DevFamilyOwner.bindOrRefreshDevice(appCtx, "pc:$pcId", pcName)
            if (!ok) return@withContext PromoActivationResult(false, msg)
        }
        role == PlusLicenseRole.OWNER -> {
            val (ok, msg) = NotesPlusManager.bindGuestDevice(appCtx, "pc:$pcId", pcName)
            if (!ok) return@withContext PromoActivationResult(false, msg)
        }
        else -> {
            val (ok, msg) = FreePcSlotStore.tryBindPc(appCtx, pcId, pcName)
            if (!ok) return@withContext PromoActivationResult(false, msg)
        }
    }

    val tmpFile = File(appCtx.cacheDir, "pc_push_${System.currentTimeMillis()}.json")
    try {
        writeBackupPayloadToFile(appCtx, notes, categories, tmpFile)
        val deviceHash = NotesPlusManager.getDeviceIdHash(appCtx)
        val deviceName = NotesPlusManager.currentDeviceDisplayName()
        val pushUrl = URL(
            "http://$cleanIp:${target.port}/pc-sync?t=${Uri.encode(target.token)}&d=${Uri.encode(deviceHash)}&n=${Uri.encode(deviceName)}"
        )
        val conn = (pushUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 6000
            readTimeout = 25000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setFixedLengthStreamingMode(tmpFile.length())
        }
        try {
            conn.outputStream.use { out ->
                FileInputStream(tmpFile).use { input -> input.copyTo(out) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(raw) }.getOrNull()
            if (code in 200..299) {
                PromoActivationResult(
                    true,
                    json?.optString("message").orEmpty().ifBlank { "ПК «$pcName» подключён! Подписка и заметки переданы." }
                )
            } else {
                PromoActivationResult(
                    false,
                    json?.optString("message").orEmpty().ifBlank { "ПК отклонил передачу (HTTP $code)" }
                )
            }
        } finally {
            conn.disconnect()
        }
    } catch (_: Exception) {
        PromoActivationResult(false, "Не удалось связаться с ПК. Проверьте, что телефон и ПК в одной сети Wi-Fi.")
    } finally {
        runCatching { tmpFile.delete() }
    }
}

internal suspend fun fetchNotesFromQrTarget(
    context: Context,
    target: QrDeepLinkTarget.NotesSync
): BackupImportResult = withContext(Dispatchers.IO) {
    val cleanIp = target.ip.trim()
    val url = URL("http://$cleanIp:${target.port}/notes?t=${Uri.encode(target.token)}")
    val conn = (url.openConnection() as HttpURLConnection).apply {
        connectTimeout = 6000
        readTimeout = 20000
    }
    try {
        val code = conn.responseCode
        check(code in 200..299) { "Отправитель отклонил запрос (HTTP $code)" }
        val tmp = File(context.cacheDir, "qr_import_${System.currentTimeMillis()}.json")
        try {
            conn.inputStream.use { input ->
                FileOutputStream(tmp).use { output -> input.copyTo(output) }
            }
            importBackupFromUri(context, Uri.fromFile(tmp))
        } finally {
            runCatching { tmp.delete() }
        }
    } finally {
        conn.disconnect()
    }
}

internal suspend fun joinFamilyPlusFromQrTarget(
    context: Context,
    target: QrDeepLinkTarget.PlusJoin
): PromoActivationResult = withContext(Dispatchers.IO) {
    if (target.isCreatorFamily) {
        return@withContext NotesPlusManager.joinFamilyOwnerFromQr(context, target.ip, target.port, target.token)
    }

    val deviceHash = NotesPlusManager.getDeviceIdHash(context)
    val deviceName = NotesPlusManager.currentDeviceDisplayName()
    val cleanIp = target.ip.trim()
    val url = URL(
        "http://$cleanIp:${target.port}/plus-join?t=${Uri.encode(target.token)}&d=${Uri.encode(deviceHash)}&n=${Uri.encode(deviceName)}"
    )
    val conn = (url.openConnection() as HttpURLConnection).apply {
        connectTimeout = 6000
        readTimeout = 8000
    }
    try {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val json = JSONObject(raw)
        if (!json.optBoolean("ok", false)) {
            return@withContext PromoActivationResult(false, json.optString("message", "Не удалось подключиться"))
        }
        NotesPlusManager.activateGuestFromOwnerGrant(
            context = context,
            ownerHash = json.optString("ownerHash"),
            promoCode = json.optString("promoCode"),
            issuedAt = json.optLong("issuedAt"),
            nonce = json.optString("nonce"),
            signature = json.optString("signature")
        )
    } catch (_: Exception) {
        PromoActivationResult(false, "Не удалось связаться с основным устройством. Проверьте, что оба в одной сети Wi-Fi.")
    } finally {
        conn.disconnect()
    }
}

// ==================== ВСТРОЕННЫЙ ОФЛАЙН QR-СКАНЕР КАМЕРЫ ====================

private fun extractYPlaneBytes(image: ImageProxy): ByteArray {
    val width = image.width
    val height = image.height
    val plane = image.planes[0]
    val buffer = plane.buffer
    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    val out = ByteArray(width * height)
    val rowData = ByteArray(rowStride)
    val limit = buffer.limit()
    for (row in 0 until height) {
        val rowStart = row * rowStride
        if (rowStart >= limit) break
        val toRead = minOf(rowStride, limit - rowStart)
        buffer.position(rowStart)
        buffer.get(rowData, 0, toRead)
        if (pixelStride == 1) {
            System.arraycopy(rowData, 0, out, row * width, minOf(width, toRead))
        } else {
            val dstOffset = row * width
            for (col in 0 until width) {
                val srcIdx = col * pixelStride
                if (srcIdx < toRead) out[dstOffset + col] = rowData[srcIdx]
            }
        }
    }
    return out
}

@Composable
private fun QrCameraScannerDialog(
    onScanned: (String) -> Unit,
    onManualInputClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner: LifecycleOwner? = LocalLifecycleOwner.current
    val handled = remember { AtomicBoolean(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            val previewView = remember { PreviewView(context) }
            val executor = remember { Executors.newSingleThreadExecutor() }

            DisposableEffect(lifecycleOwner) {
                var boundProvider: ProcessCameraProvider? = null
                val providerFuture = ProcessCameraProvider.getInstance(context)
                providerFuture.addListener({
                    val owner = lifecycleOwner ?: return@addListener
                    runCatching {
                        val provider = providerFuture.get()
                        boundProvider = provider
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }

                        val reader = MultiFormatReader().apply {
                            setHints(
                                mapOf(
                                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                                    DecodeHintType.TRY_HARDER to true
                                )
                            )
                        }

                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(executor) { imageProxy ->
                            try {
                                if (handled.get()) return@setAnalyzer
                                val yBytes = extractYPlaneBytes(imageProxy)
                                val source = PlanarYUVLuminanceSource(
                                    yBytes,
                                    imageProxy.width,
                                    imageProxy.height,
                                    0,
                                    0,
                                    imageProxy.width,
                                    imageProxy.height,
                                    false
                                )
                                val bitmap = BinaryBitmap(HybridBinarizer(source))
                                val decoded = runCatching { reader.decodeWithState(bitmap) }.getOrNull()
                                    ?: runCatching { reader.decodeWithState(BinaryBitmap(HybridBinarizer(source.invert()))) }.getOrNull()
                                reader.reset()
                                val text = decoded?.text?.trim().orEmpty()
                                if (text.isNotBlank() && handled.compareAndSet(false, true)) {
                                    mainHandler.post { onScanned(text) }
                                }
                            } finally {
                                imageProxy.close()
                            }
                        }

                        provider.unbindAll()
                        provider.bindToLifecycle(
                            owner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                    }.onFailure {
                        cameraError = "Не удалось запустить камеру. Попробуйте ввод кода вручную."
                    }
                }, ContextCompat.getMainExecutor(context))

                onDispose {
                    runCatching { boundProvider?.unbindAll() }
                    runCatching { executor.shutdown() }
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Затемнение вокруг рамки прицела
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            ) {
                drawRect(Color.Black.copy(alpha = 0.58f))
                val boxSize = minOf(size.width, size.height) * 0.66f
                val left = (size.width - boxSize) / 2f
                val top = (size.height - boxSize) / 2f
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(left, top),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    blendMode = BlendMode.Clear
                )
                val stroke = 4.dp.toPx()
                val corner = 28.dp.toPx()
                val c = NotesPlusGold
                // Левый верхний угол
                drawLine(c, Offset(left, top + corner), Offset(left, top), stroke, StrokeCap.Round)
                drawLine(c, Offset(left, top), Offset(left + corner, top), stroke, StrokeCap.Round)
                // Правый верхний угол
                drawLine(c, Offset(left + boxSize - corner, top), Offset(left + boxSize, top), stroke, StrokeCap.Round)
                drawLine(c, Offset(left + boxSize, top), Offset(left + boxSize, top + corner), stroke, StrokeCap.Round)
                // Левый нижний угол
                drawLine(c, Offset(left, top + boxSize - corner), Offset(left, top + boxSize), stroke, StrokeCap.Round)
                drawLine(c, Offset(left, top + boxSize), Offset(left + corner, top + boxSize), stroke, StrokeCap.Round)
                // Правый нижний угол
                drawLine(c, Offset(left + boxSize - corner, top + boxSize), Offset(left + boxSize, top + boxSize), stroke, StrokeCap.Round)
                drawLine(c, Offset(left + boxSize, top + boxSize - corner), Offset(left + boxSize, top + boxSize), stroke, StrokeCap.Round)
            }

            // Верхняя панель
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Наведите на QR-код",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Компьютер (ПК) или другой телефон",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onDismiss)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = Color.White)
                    }
                }
            }

            // Нижняя подсказка и запасной ручной ввод
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                cameraError?.let {
                    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFB3261E)) {
                        Text(it, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = Color.White, fontSize = 12.sp)
                    }
                }
                Text(
                    "Оба устройства должны быть подключены к одному Wi-Fi",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                OutlinedButton(
                    onClick = onManualInputClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text("Ввести код вручную", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ==================== ЕДИНЫЙ ПОНЯТНЫЙ РАЗДЕЛ «ПЕРЕНОС И УСТРОЙСТВА (QR)» ====================

@Composable
internal fun QrNotesTransferScreen(
    settings: AppSettings,
    notes: List<Note>,
    categories: List<String>,
    initialReceiveTarget: QrDeepLinkTarget.NotesSync? = null,
    onNotesImported: (BackupImportResult, mergeMode: Boolean) -> Unit,
    onBack: () -> Unit
) {
    UnifiedQrHubScreen(
        settings = settings,
        notes = notes,
        categories = categories,
        initialNotesTarget = initialReceiveTarget,
        initialPlusTarget = null,
        onNotesImported = onNotesImported,
        onBack = onBack
    )
}

@Composable
internal fun FamilyQrPlusScreen(
    settings: AppSettings,
    initialJoinTarget: QrDeepLinkTarget.PlusJoin? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val localNotes = remember { readLocalNotesWithMigration(context) }
    val localCategories = remember { readCategories(context) }

    UnifiedQrHubScreen(
        settings = settings,
        notes = localNotes,
        categories = localCategories,
        initialNotesTarget = null,
        initialPlusTarget = initialJoinTarget,
        onNotesImported = { result, mergeMode ->
            val currentNotes = readLocalNotesWithMigration(context).toMutableList()
            val currentCats = readCategories(context).toMutableList()
            if (mergeMode) {
                val mergedCats = (currentCats + result.categories).distinctBy { it.lowercase(Locale.ROOT) }
                val existingIds = currentNotes.map { it.id }.toMutableSet()
                result.notes.forEach { incoming ->
                    if (incoming.id !in existingIds) {
                        currentNotes.add(incoming)
                        existingIds.add(incoming.id)
                    }
                }
                persistImported(context, currentNotes, mergedCats, "notes")
                currentNotes.forEach { updateReminder(context, it) }
            } else {
                currentNotes.forEach { cancelNoteReminders(context, it) }
                persistImported(context, result.notes, result.categories, "notes")
                result.notes.forEach { updateReminder(context, it) }
            }
            Toast.makeText(
                context,
                "Заметки сохранены (${result.notes.size} шт.). Переоткройте главный экран.",
                Toast.LENGTH_LONG
            ).show()
            onBack()
        },
        onBack = onBack
    )
}

@Composable
private fun UnifiedQrHubScreen(
    settings: AppSettings,
    notes: List<Note>,
    categories: List<String>,
    initialNotesTarget: QrDeepLinkTarget.NotesSync? = null,
    initialPlusTarget: QrDeepLinkTarget.PlusJoin? = null,
    onNotesImported: (BackupImportResult, mergeMode: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var refreshTick by remember { mutableIntStateOf(0) }
    val isCreatorOwner = remember(refreshTick) { DevFamilyOwner.isCreatorOwner(context) }
    val isOwner = NotesPlusManager.isOwner(context)
    val isPlus = NotesPlusManager.isPlusActive(context)
    val isFamilyLifetime = remember(refreshTick) { DevFamilyOwner.isFamilyLifetimeActive(context) }
    val boundFreePc = remember(refreshTick) { FreePcSlotStore.getBoundPc(context) }

    // Режим показа QR на этом телефоне: "notes" (Заметки) или "plus" (Подписка)
    var shareTab by remember { mutableStateOf("notes") }
    var wifiIp by remember { mutableStateOf(findLocalWifiIpv4()) }

    // Сервер передачи заметок
    var notesServer by remember { mutableStateOf<LocalQrNotesServer?>(null) }
    var sentNotesCount by remember { mutableIntStateOf(0) }

    // Сервер передачи подписки обычного владельца (не DevFamilyOwner)
    var plusServer by remember { mutableStateOf<LocalQrPlusShareServer?>(null) }
    var plusSecondsLeft by remember { mutableIntStateOf(0) }
    var slots by remember { mutableStateOf(NotesPlusManager.readFamilySlots(context)) }
    var slotToUnbind by remember { mutableStateOf<FamilyDeviceSlot?>(null) }

    // Сканер и обработка входящего QR
    var scannerOpen by remember { mutableStateOf(false) }
    var showManualInput by remember { mutableStateOf(false) }
    var manualCode by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var actionFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var importPreview by remember { mutableStateOf<BackupImportResult?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scannerOpen = true
        } else {
            Toast.makeText(context, "Разрешите доступ к камере или введите код вручную", Toast.LENGTH_LONG).show()
            showManualInput = true
        }
    }

    fun openScanner() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) {
            scannerOpen = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun refreshState() {
        slots = NotesPlusManager.readFamilySlots(context)
        refreshTick++
    }

    // Запуск и остановка сервера передачи заметок (когда открыта вкладка "notes")
    DisposableEffect(shareTab, wifiIp) {
        var created: LocalQrNotesServer? = null
        if (shareTab == "notes") {
            val ip = wifiIp ?: findLocalWifiIpv4().also { wifiIp = it }
            if (ip != null) {
                val srv = LocalQrNotesServer(context, notes, categories) { count ->
                    sentNotesCount = count
                }
                runCatching { srv.start() }.onSuccess {
                    created = srv
                    notesServer = srv
                }
            }
        }
        onDispose {
            created?.stop()
            if (notesServer === created) notesServer = null
        }
    }

    // Таймер приглашения доп. устройства
    LaunchedEffect(plusServer) {
        val srv = plusServer ?: return@LaunchedEffect
        while (true) {
            val rem = ((srv.expiresAt - NotesPlusManager.monotonicNow(context)) / 1000L).toInt().coerceAtLeast(0)
            plusSecondsLeft = rem
            if (rem == 0) {
                srv.stop()
                plusServer = null
                break
            }
            delay(1000L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            plusServer?.stop()
            plusServer = null
        }
    }

    fun processScannedTarget(target: QrDeepLinkTarget) {
        if (busy) return
        scope.launch {
            busy = true
            actionFeedback = null
            importPreview = null
            when (target) {
                is QrDeepLinkTarget.NotesSync -> {
                    if (target.isPushToPc) {
                        val res = pushNotesToPcQrTarget(context, target, notes, categories)
                        actionFeedback = res.success to res.message
                        if (res.success) refreshState()
                    } else {
                        runCatching { fetchNotesFromQrTarget(context, target) }
                            .onSuccess { res -> importPreview = res }
                            .onFailure {
                                actionFeedback = false to "Не удалось получить заметки. Проверьте, что оба телефона в одном Wi-Fi."
                            }
                    }
                }
                is QrDeepLinkTarget.PlusJoin -> {
                    val res = joinFamilyPlusFromQrTarget(context, target)
                    actionFeedback = res.success to res.message
                    if (res.success) refreshState()
                }
            }
            busy = false
        }
    }

    fun handleRawQrInput(rawText: String) {
        val parsed = QrTransferBus.parseManualCode(rawText)
        if (parsed == null) {
            actionFeedback = false to "Этот QR-код не относится к приложению «Удобные заметки»."
            return
        }
        processScannedTarget(parsed)
    }

    LaunchedEffect(initialNotesTarget, initialPlusTarget) {
        when {
            initialNotesTarget != null -> processScannedTarget(initialNotesTarget)
            initialPlusTarget != null -> processScannedTarget(initialPlusTarget)
        }
    }

    val accent = accentColor(settings.accent)
    val headerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, headerShape, clip = false)
                .clip(headerShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF282014), Color(0xFF17120B))))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Перенос и устройства (QR)", color = NotesPlusGoldSoft, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Компьютер (ПК), другой телефон и заметки", color = Color(0xFFD5C7AD), fontSize = 12.sp)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. ГЛАВНАЯ КАРТОЧКА: ВСТРОЕННЫЙ СКАНЕР КАМЕРЫ
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.3.dp, NotesPlusGold.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("📷 Сканировать QR-код", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "• Для ПК: откройте программу на компьютере и наведите камеру на QR с монитора — туда сразу передадутся подписка и заметки.\n" +
                                "• Для телефона: наведите камеру на QR-код с другого телефона, чтобы получить подписку или заметки.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = { openScanner() },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NotesPlusGold, contentColor = Color(0xFF1A140B))
                    ) {
                        if (busy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF1A140B))
                            Spacer(Modifier.width(8.dp))
                            Text("Подключение…", fontWeight = FontWeight.Bold)
                        } else {
                            Text("📷 Открыть камеру и сканировать QR", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    actionFeedback?.let { (ok, msg) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (ok) Color(0xFF1D3B28) else MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (ok) "✓ $msg" else msg,
                                modifier = Modifier.padding(11.dp),
                                color = if (ok) Color(0xFF7CE8A5) else MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Text(
                        if (showManualInput) "Скрыть ручной ввод ▲" else "Не работает камера? Ввести код вручную ▾",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showManualInput = !showManualInput }
                            .padding(vertical = 2.dp)
                    )

                    AnimatedVisibility(visible = showManualInput) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = manualCode,
                                onValueChange = { manualCode = it; actionFeedback = null },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Код (PC:…, DF:…, P:…, N:…)") },
                                shape = RoundedCornerShape(14.dp)
                            )
                            Button(
                                onClick = { handleRawQrInput(manualCode) },
                                enabled = !busy && manualCode.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                Text("Подключить по коду", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Результат импорта заметок (если отсканировали QR с заметками)
            importPreview?.let { res ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.3.dp, accent)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("📥 Загружено заметок: ${res.notes.size}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Разделов: ${res.categories.size} · Фото и файлов: ${res.restoredMediaCount}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onNotesImported(res, true); importPreview = null },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                Text("Добавить к моим", fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onNotesImported(res, false); importPreview = null },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(13.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Text("Заменить мои", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // 2. БЛОК ВЛАДЕЛЬЦА @IAVSETII (только в Dev-сборке и только для @iavsetii)
            if (isCreatorOwner) {
                DevFamilyOwner.CreatorOwnerSettingsCard()
            }

            // 3. ПОКАЗАТЬ QR НА ЭТОМ ТЕЛЕФОНЕ (ОТДАТЬ НА ДРУГОЙ ТЕЛЕФОН)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("📤 Показать QR с этого телефона", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())

                    // Если обычная полная подписка (не Dev-владелец, у которого своя карточка выше) — можно отдавать и заметки, и подписку
                    if (isOwner && !isCreatorOwner) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("notes" to "📝 Заметки", "plus" to "✦ Подписка").forEach { (tab, label) ->
                                val active = shareTab == tab
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { shareTab = tab }
                                ) {
                                    Text(
                                        label,
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        color = if (active) contrastColor(accent) else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    if (shareTab == "notes" || !isOwner || isCreatorOwner) {
                        val ip = wifiIp
                        val srv = notesServer
                        if (ip != null && srv != null) {
                            val deepLink = "momnotes://notes-sync?ip=$ip&port=${srv.port}&t=${srv.token}"
                            val shortCode = "N:$ip:${srv.port}:${srv.token}"
                            Text(
                                "Отсканируйте этот QR на втором телефоне (кнопкой камеры в приложении), чтобы перенести все заметки и фото.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            QrCodeView(data = deepLink, modifier = Modifier.size(210.dp))
                            if (sentNotesCount > 0) {
                                Surface(shape = RoundedCornerShape(10.dp), color = accent.copy(alpha = 0.16f)) {
                                    Text(
                                        "✓ Заметки переданы ($sentNotesCount шт.)",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        color = accent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                Text("Готово к передаче: ${notes.count { !it.isDeleted }} заметок", fontSize = 12.sp, color = accent)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                    copyToClipboard(context, "Код переноса заметок", shortCode)
                                    Toast.makeText(context, "Код скопирован", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text(
                                    shortCode,
                                    modifier = Modifier.padding(9.dp),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Text(
                                "Подключите телефоны к одному Wi-Fi или точке доступа.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = { wifiIp = findLocalWifiIpv4() }) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Проверить Wi-Fi")
                            }
                        }
                    } else if (isOwner && !isCreatorOwner) {
                        val srv = plusServer
                        val ip = wifiIp
                        val (canGen, blockReason) = NotesPlusManager.canBindNewFamilyDevice(context)
                        if (srv != null && ip != null) {
                            val deepLink = "momnotes://plus-join?ip=$ip&port=${srv.port}&t=${srv.token}"
                            QrCodeView(data = deepLink, modifier = Modifier.size(210.dp))
                            Text(
                                "Действует ещё ${plusSecondsLeft / 60}:${(plusSecondsLeft % 60).toString().padStart(2, '0')}",
                                color = NotesPlusGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            runCatching { saveQrBitmapToGallery(context, deepLink) }
                                                .onSuccess { Toast.makeText(context, "QR сохранён: $it", Toast.LENGTH_LONG).show() }
                                                .onFailure { Toast.makeText(context, "Не удалось сохранить QR", Toast.LENGTH_SHORT).show() }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                ) {
                                    Text("💾 В галерею", fontSize = 12.sp)
                                }
                                Button(
                                    onClick = {
                                        scope.launch { shareQrBitmapToApp(context, deepLink, "Подключение к Заметки +") }
                                    },
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NotesPlusGold.copy(alpha = 0.22f),
                                        contentColor = NotesPlusGoldSoft
                                    )
                                ) {
                                    Text("📤 Отправить", fontSize = 12.sp)
                                }
                            }
                            TextButton(onClick = { srv.stop(); plusServer = null }) {
                                Text("Закрыть QR")
                            }
                        } else if (!canGen) {
                            Text(
                                blockReason.orEmpty(),
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                "Отсканируйте на втором телефоне, чтобы подключить его к вашей подписке «Заметки +» (${NotesPlusManager.activeSlotsCount(context)}/${NotesPlusConfig.MAX_FAMILY_DEVICES}).",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    val localIp = findLocalWifiIpv4()
                                    wifiIp = localIp
                                    if (localIp == null) {
                                        Toast.makeText(context, "Подключитесь к Wi-Fi или точке доступа", Toast.LENGTH_LONG).show()
                                    } else {
                                        plusServer?.stop()
                                        val nextSrv = LocalQrPlusShareServer(context) { devName ->
                                            refreshState()
                                            plusServer?.stop()
                                            plusServer = null
                                            Toast.makeText(context, "Подключено: $devName", Toast.LENGTH_LONG).show()
                                        }
                                        runCatching { nextSrv.start() }.onSuccess { plusServer = nextSrv }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NotesPlusGold, contentColor = Color(0xFF1A140B))
                            ) {
                                Text("Создать QR для 2-го телефона", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 4. ПОДКЛЮЧЁННЫЕ УСТРОЙСТВА / ПК (для обычных пользователей и владельцев подписки)
            if (!isCreatorOwner) {
                if (isOwner) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.4f))
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Подключённые устройства", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                PlusBadgeChip(label = "${NotesPlusManager.activeSlotsCount(context)} / ${NotesPlusConfig.MAX_FAMILY_DEVICES}")
                            }
                            slots.forEach { slot ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                when {
                                                    slot.isOwner -> "👑 ${slot.deviceName}"
                                                    slot.isActive -> "💻 ${slot.deviceName}"
                                                    else -> "Свободный слот"
                                                },
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                if (slot.isOwner) "Это устройство" else "Подключено: ${formatDate(slot.boundAt)}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!slot.isOwner && slot.isActive) {
                                            TextButton(onClick = { slotToUnbind = slot }) {
                                                Text("Отвязать", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("💻 Подключённый ПК", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)) {
                                    Text(
                                        if (boundFreePc != null) "1 / 1 ПК" else "0 / 1 ПК",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                if (isPlus) "Доступен 1 ПК с «Заметки +». Нажмите «Открыть камеру» выше и наведите на QR компьютера."
                                else "Бесплатно можно подключить 1 ПК (отвязать можно в любой момент).",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (boundFreePc != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("💻 ${boundFreePc.pcName}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            Text("Подключён: ${formatDate(boundFreePc.boundAt)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        TextButton(onClick = {
                                            FreePcSlotStore.unbindPc(context)
                                            refreshState()
                                            Toast.makeText(context, "ПК отвязан", Toast.LENGTH_SHORT).show()
                                        }) {
                                            Text("Отвязать", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (DevFamilyOwner.ENABLED && isFamilyLifetime && !isCreatorOwner) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, NotesPlusGold.copy(alpha = 0.55f))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlusBadgeChip(label = "СЕМЬЯ • НАВСЕГДА")
                        Text("Это устройство подключено к семейному доступу.", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        OutlinedButton(
                            onClick = {
                                DevFamilyOwner.leaveFamilyLifetime(context)
                                refreshState()
                                Toast.makeText(context, "Семейный доступ отключён", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(13.dp)
                        ) {
                            Text("Отключиться от семейного доступа", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (scannerOpen) {
        QrCameraScannerDialog(
            onScanned = { text ->
                scannerOpen = false
                handleRawQrInput(text)
            },
            onManualInputClick = {
                scannerOpen = false
                showManualInput = true
            },
            onDismiss = { scannerOpen = false }
        )
    }

    slotToUnbind?.let { slot ->
        UnbindWarningCooldownDialog(
            slot = slot,
            onDismiss = { slotToUnbind = null },
            onConfirmUnbind = {
                val res = NotesPlusManager.unbindFamilySlot(context, slot.slotId)
                slotToUnbind = null
                refreshState()
                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
            }
        )
    }
}

@Composable
private fun UnbindWarningCooldownDialog(
    slot: FamilyDeviceSlot,
    onDismiss: () -> Unit,
    onConfirmUnbind: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 430.dp)
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Отвязать устройство?", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(slot.deviceName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Text(
                    "После отвязки устройство «${slot.deviceName}» потеряет доступ к «Заметки +», а место сразу освободится для другого устройства.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(0.9f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text("Отмена")
                    }
                    Button(
                        onClick = onConfirmUnbind,
                        modifier = Modifier.weight(1.3f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Отвязать", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}