package ru.momnotes.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.TextureView
import android.view.ViewGroup
import android.webkit.MimeTypeMap
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

internal enum class CustomBgMediaKind(val label: String) {
    IMAGE("Фото"),
    ANIMATED_IMAGE("Анимация (GIF/WebP)"),
    VIDEO("Видеофон (MP4)")
}

internal enum class CustomBgFitMode(val label: String) {
    FIT_WHOLE("Вместить целиком"),
    FILL_SCREEN("Заполнить экран")
}

internal data class CustomThemeEntry(
    val id: String,
    val title: String,
    val filePath: String,
    val mediaKind: CustomBgMediaKind,
    val fitMode: CustomBgFitMode,
    val isDark: Boolean,
    val accentHex: String,
    val createdAt: Long
) {
    fun toNoteThemeSpec(): NoteThemeSpec {
        val accent = parseHexColor(accentHex) ?: if (isDark) Color(0xFF7BE0A3) else Color(0xFF2B7048)
        return NoteThemeSpec(
            id = id,
            title = title,
            isDark = isDark,
            textColor = if (isDark) Color(0xFFF6F8FA) else Color(0xFF1A201C),
            mutedColor = if (isDark) Color(0xFFD0D8E2) else Color(0xFF4D5952),
            accentColor = accent,
            surfaceTint = if (isDark) Color(0xFF11151B) else Color(0xFFF2F4F0),
            isPlus = true,
            category = NoteThemeCategory.PLUS,
            description = "${mediaKind.label} · ${fitMode.label}"
        )
    }
}

internal object CustomThemeStore {
    const val PREFIX = "custom:"
    private const val META_FILE = "custom_themes.json"
    private val cacheLock = Any()
    @Volatile
    private var loaded = false
    private val entries = mutableListOf<CustomThemeEntry>()
    var revision by mutableIntStateOf(0)
        private set

    private fun folder(context: Context): File =
        File(context.filesDir, "custom_themes").apply { mkdirs() }

    private fun metaFile(context: Context): File = File(folder(context), META_FILE)

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(cacheLock) {
            if (loaded) return
            val file = metaFile(context.applicationContext)
            entries.clear()
            if (file.isFile) {
                runCatching {
                    val arr = JSONArray(file.readText(Charsets.UTF_8))
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val path = o.optString("filePath")
                        if (path.isBlank() || !File(path).isFile) continue
                        val kind = runCatching { CustomBgMediaKind.valueOf(o.optString("mediaKind")) }
                            .getOrDefault(CustomBgMediaKind.IMAGE)
                        val fit = runCatching { CustomBgFitMode.valueOf(o.optString("fitMode")) }
                            .getOrDefault(CustomBgFitMode.FIT_WHOLE)
                        entries.add(
                            CustomThemeEntry(
                                id = o.optString("id"),
                                title = o.optString("title", "Свой фон"),
                                filePath = path,
                                mediaKind = kind,
                                fitMode = fit,
                                isDark = o.optBoolean("isDark", true),
                                accentHex = o.optString("accentHex", "#7BE0A3"),
                                createdAt = o.optLong("createdAt", 0L)
                            )
                        )
                    }
                }
            }
            loaded = true
        }
    }

    private fun persist(context: Context) {
        val snapshot = synchronized(cacheLock) { entries.toList() }
        val arr = JSONArray().apply {
            snapshot.forEach { e ->
                put(
                    JSONObject()
                        .put("id", e.id)
                        .put("title", e.title)
                        .put("filePath", e.filePath)
                        .put("mediaKind", e.mediaKind.name)
                        .put("fitMode", e.fitMode.name)
                        .put("isDark", e.isDark)
                        .put("accentHex", e.accentHex)
                        .put("createdAt", e.createdAt)
                )
            }
        }
        metaFile(context.applicationContext).writeText(arr.toString(), Charsets.UTF_8)
        revision++
    }

    fun list(context: Context): List<CustomThemeEntry> {
        ensureLoaded(context)
        return synchronized(cacheLock) { entries.sortedByDescending { it.createdAt } }
    }

    fun find(id: String): CustomThemeEntry? = synchronized(cacheLock) {
        entries.firstOrNull { it.id == id }
    }

    fun detectMediaKind(context: Context, uri: Uri): CustomBgMediaKind {
        val mime = context.contentResolver.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
        val lastSeg = uri.lastPathSegment?.lowercase(Locale.ROOT).orEmpty()
        return when {
            mime.startsWith("video/") || lastSeg.endsWith(".mp4") || lastSeg.endsWith(".webm") || lastSeg.endsWith(".mov") ->
                CustomBgMediaKind.VIDEO
            mime == "image/gif" || lastSeg.endsWith(".gif") -> CustomBgMediaKind.ANIMATED_IMAGE
            mime == "image/webp" || lastSeg.endsWith(".webp") -> {
                if (isAnimatedWebp(context, uri)) CustomBgMediaKind.ANIMATED_IMAGE else CustomBgMediaKind.IMAGE
            }
            else -> CustomBgMediaKind.IMAGE
        }
    }

    private fun isAnimatedWebp(context: Context, uri: Uri): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                val dr = ImageDecoder.decodeDrawable(src)
                dr is AnimatedImageDrawable
            } else false
        }.getOrDefault(false)
    }

    fun decodePreviewBitmapFromUri(context: Context, uri: Uri, kind: CustomBgMediaKind, maxSize: Int = 960): Bitmap? {
        return when (kind) {
            CustomBgMediaKind.VIDEO -> runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()
            else -> runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) sample *= 2
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                }
            }.getOrNull()
        }
    }

    fun saveFromUri(
        context: Context,
        uri: Uri,
        title: String,
        fitMode: CustomBgFitMode,
        isDark: Boolean,
        accentHex: String = if (isDark) "#7BE0A3" else "#2B7048"
    ): CustomThemeEntry {
        ensureLoaded(context)
        val kind = detectMediaKind(context, uri)
        val mime = context.contentResolver.getType(uri)
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.takeIf { it.isNotBlank() }
            ?: when (kind) {
                CustomBgMediaKind.VIDEO -> "mp4"
                CustomBgMediaKind.ANIMATED_IMAGE -> "gif"
                CustomBgMediaKind.IMAGE -> "jpg"
            }
        val uuid = UUID.randomUUID().toString()
        val dest = File(folder(context), "$uuid.$ext")
        val input = context.contentResolver.openInputStream(uri)
            ?: throw java.io.IOException("Не удалось прочитать выбранный файл")
        input.use { src ->
            FileOutputStream(dest).use { out ->
                src.copyTo(out)
                out.fd.sync()
            }
        }
        check(dest.isFile && dest.length() > 0L) { "Файл оказался пустым" }

        val entry = CustomThemeEntry(
            id = "$PREFIX$uuid",
            title = title.trim().ifBlank { "Мой фон" },
            filePath = dest.absolutePath,
            mediaKind = kind,
            fitMode = fitMode,
            isDark = isDark,
            accentHex = accentHex,
            createdAt = System.currentTimeMillis()
        )
        synchronized(cacheLock) {
            entries.add(entry)
        }
        persist(context)
        return entry
    }

    fun updateSettings(context: Context, id: String, fitMode: CustomBgFitMode, isDark: Boolean, title: String? = null) {
        ensureLoaded(context)
        synchronized(cacheLock) {
            val idx = entries.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val cur = entries[idx]
                entries[idx] = cur.copy(
                    fitMode = fitMode,
                    isDark = isDark,
                    title = title?.trim()?.ifBlank { cur.title } ?: cur.title
                )
            }
        }
        persist(context)
    }

    fun delete(context: Context, id: String) {
        ensureLoaded(context)
        synchronized(cacheLock) {
            val target = entries.firstOrNull { it.id == id }
            if (target != null) {
                runCatching { File(target.filePath).delete() }
                entries.remove(target)
            }
        }
        persist(context)
    }
}

private fun decodeStaticFrame(entry: CustomThemeEntry, maxSize: Int): Bitmap? {
    val file = File(entry.filePath)
    if (!file.isFile) return null
    return when (entry.mediaKind) {
        CustomBgMediaKind.VIDEO -> runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()
        else -> runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) sample *= 2
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }
}

@Composable
internal fun CustomThemeCanvasLayer(
    entry: CustomThemeEntry,
    isMiniPreview: Boolean,
    animated: Boolean,
    modifier: Modifier = Modifier
) {
    val maxDim = if (isMiniPreview) 480 else 1600
    val staticBmpState = remember(entry.id, entry.filePath, maxDim) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(entry.id, entry.filePath, maxDim) {
        staticBmpState.value = withContext(Dispatchers.IO) { decodeStaticFrame(entry, maxDim) }
    }
    val bmp = staticBmpState.value
    val baseBg = if (entry.isDark) Color(0xFF0E1217) else Color(0xFFF3F4F0)
    val backdropOverlay = if (entry.isDark) Color.Black.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.52f)

    Box(modifier = modifier.fillMaxSize().background(baseBg)) {
        if (entry.fitMode == CustomBgFitMode.FIT_WHOLE && bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(22.dp) else Modifier)
                    .graphicsLayer { alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.55f else 0.30f }
            )
            Box(Modifier.matchParentSize().background(backdropOverlay))
        }

        val scaleMode = if (entry.fitMode == CustomBgFitMode.FIT_WHOLE) ContentScale.Fit else ContentScale.Crop

        when {
            entry.mediaKind == CustomBgMediaKind.VIDEO && animated && !isMiniPreview -> {
                CustomVideoBackgroundLayer(
                    filePath = entry.filePath,
                    fitWhole = entry.fitMode == CustomBgFitMode.FIT_WHOLE,
                    fallbackBitmap = bmp,
                    modifier = Modifier.matchParentSize()
                )
            }
            entry.mediaKind == CustomBgMediaKind.ANIMATED_IMAGE && animated -> {
                CustomAnimatedImageLayer(
                    filePath = entry.filePath,
                    fitWhole = entry.fitMode == CustomBgFitMode.FIT_WHOLE,
                    fallbackBitmap = bmp,
                    modifier = Modifier.matchParentSize()
                )
            }
            bmp != null -> {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = entry.title,
                    contentScale = scaleMode,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
    }
}

@Composable
private fun CustomAnimatedImageLayer(
    filePath: String,
    fitWhole: Boolean,
    fallbackBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val drawableState = remember(filePath) { mutableStateOf<Drawable?>(null) }
        LaunchedEffect(filePath) {
            drawableState.value = withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(filePath)
                    if (!file.isFile) return@runCatching null
                    val source = ImageDecoder.createSource(file)
                    ImageDecoder.decodeDrawable(source)
                }.getOrNull()
            }
        }
        val drawable = drawableState.value
        if (drawable != null) {
            DisposableEffect(drawable) {
                (drawable as? AnimatedImageDrawable)?.start()
                onDispose {
                    (drawable as? AnimatedImageDrawable)?.stop()
                }
            }
            AndroidView(
                modifier = modifier,
                factory = { ctx ->
                    ImageView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    view.scaleType = if (fitWhole) ImageView.ScaleType.FIT_CENTER else ImageView.ScaleType.CENTER_CROP
                    if (view.drawable !== drawable) {
                        view.setImageDrawable(drawable)
                        (drawable as? AnimatedImageDrawable)?.start()
                    }
                }
            )
            return
        }
    }

    if (fallbackBitmap != null) {
        Image(
            bitmap = fallbackBitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = if (fitWhole) ContentScale.Fit else ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
private fun CustomVideoBackgroundLayer(
    filePath: String,
    fitWhole: Boolean,
    fallbackBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    var ready by remember(filePath) { mutableStateOf(false) }

    Box(modifier = modifier) {
        if (!ready && fallbackBitmap != null) {
            Image(
                bitmap = fallbackBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = if (fitWhole) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        AndroidView(
            modifier = Modifier.matchParentSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    var player: MediaPlayer? = null
                    var videoW = 0
                    var videoH = 0
                    fun updateTransform(viewW: Int, viewH: Int) {
                        if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return
                        val sx: Float
                        val sy: Float
                        val viewRatio = viewW.toFloat() / viewH.toFloat()
                        val videoRatio = videoW.toFloat() / videoH.toFloat()
                        if (fitWhole) {
                            if (videoRatio > viewRatio) {
                                sx = 1f
                                sy = viewRatio / videoRatio
                            } else {
                                sx = videoRatio / viewRatio
                                sy = 1f
                            }
                        } else {
                            if (videoRatio > viewRatio) {
                                sx = videoRatio / viewRatio
                                sy = 1f
                            } else {
                                sx = 1f
                                sy = viewRatio / videoRatio
                            }
                        }
                        val matrix = Matrix()
                        matrix.setScale(sx, sy, viewW * 0.5f, viewH * 0.5f)
                        setTransform(matrix)
                    }

                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                            runCatching {
                                val mp = MediaPlayer().apply {
                                    setDataSource(filePath)
                                    setSurface(Surface(st))
                                    isLooping = true
                                    setVolume(0f, 0f)
                                    setOnVideoSizeChangedListener { _, vw, vh ->
                                        videoW = vw
                                        videoH = vh
                                        post { updateTransform(width, height) }
                                    }
                                    setOnPreparedListener {
                                        videoW = it.videoWidth
                                        videoH = it.videoHeight
                                        post { updateTransform(width, height) }
                                        it.start()
                                        ready = true
                                    }
                                    prepareAsync()
                                }
                                player = mp
                                tag = mp
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                            updateTransform(w, h)
                        }

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            runCatching {
                                player?.stop()
                                player?.release()
                            }
                            player = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
            },
            update = { view ->
                view.requestLayout()
            },
            onRelease = { view ->
                runCatching {
                    val mp = view.tag as? MediaPlayer
                    mp?.stop()
                    mp?.release()
                }
            }
        )
    }
}