package ru.momnotes.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Base64OutputStream
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import android.util.LruCache
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import androidx.core.view.WindowCompat

private val defaultCategories = listOf("Важное")
private val retiredDefaultCategories = setOf(
    "Работа", "Бассейн", "Подготовка к занятию", "Подготовка к индивидуальному занятию"
)

internal fun normalizeSectionName(name: String): String =
    if (name.trim() in retiredDefaultCategories) "Важное" else name.trim()

internal data class AppSettings(
    val theme: String = "Тёмная",
    val accent: String = "Зелёный",
    val headerColor: String = "",
    val sectionColor: String = "",
    val noteColor: String = "",
    val addButtonColor: String = "",
    val tableColor: String = "",
    val iconBackground: String = "Зелёный",
    val noteTextSize: String = "Средний",
    val density: String = "Просторно",
    val corner: String = "Среднее",
    val sortBy: String = "По дате изменения",
    val listStyle: String = "Карточки",
    val autoSave: Boolean = false,
    val confirmDelete: Boolean = true,
    val showModifiedDate: Boolean = true,
    val favoriteBehavior: String = "Поднимать наверх",
    val aiTransfer: String = "Открыть приложение ИИ",
    val language: String = "Русский",
    val vibration: Boolean = true,
    val voiceLanguage: String = "Русский",
    val animateNoteThemes: Boolean = true,
    val keyboardToNoteAnimation: Boolean = true,
    val appBackgroundTheme: String = "",
    val showPluginsButton: Boolean = true,
    val showPluginsBar: Boolean = true,
    val showAboutButton: Boolean = true,
    val showHeaderStats: Boolean = true,
    val showTrashButton: Boolean = true,
    val showRemindersButton: Boolean = true,
    val enableGlobalSearch: Boolean = true,
    val rememberNotePlugins: Boolean = false,
    val defaultNotePlugins: List<String> = emptyList(),
    val notesPinCode: String = "",
    val showStartupAnimation: Boolean = true
) {
    val animateBackgroundThemes: Boolean
        get() = animateNoteThemes
}

internal data class NoteTable(
    val id: String = UUID.randomUUID().toString(),
    val cells: List<List<String>>
)

internal data class NoteChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val checked: Boolean = false
) {
    constructor(id: String, text2: Boolean) : this()
}

internal data class Note(
    val id: String,
    val category: String,
    val title: String,
    val body: String,
    val updatedAt: Long,
    val createdAt: Long = updatedAt,
    val isFavorite: Boolean = false,
    val isDeleted: Boolean = false,
    val isLocked: Boolean = false,
    val photoPaths: List<String> = emptyList(),
    val attachmentPaths: List<String> = emptyList(),
    val photoIds: List<String> = emptyList(),
    val attachmentIds: List<String> = emptyList(),
    val tables: List<NoteTable> = emptyList(),
    val checklist: List<NoteChecklistItem> = emptyList(),
    val pluginIds: List<String> = emptyList(),
    val aiAssistant: String = "Без ИИ",
    val aiInstruction: String = "",
    val reminderAt: Long = 0L,
    val reminders: List<Long> = emptyList(),
    val reminderTypes: Map<Long, String> = emptyMap(),
    val themeId: String = ""
) {
    val plainBody: String by lazy(LazyThreadSafetyMode.NONE) { RichTextDocument.plainText(body) }
}

internal data class BackupImportResult(
    val notes: List<Note>,
    val categories: List<String>,
    val restoredMediaCount: Int,
    val missingMediaCount: Int,
    val accountRestore: AccountRestoreOutcome? = null,
    val restoredSettings: AppSettings? = null
)

internal fun notePluginStorageKey(pluginId: String, noteId: String): String =
    "${pluginId}__note_${noteId}"

internal fun deleteNoteAssets(context: Context, target: Note, remainingNotes: List<Note>) {
    val stillUsedPaths = HashSet<String>()
    remainingNotes.forEach { other ->
        if (other.id != target.id) {
            stillUsedPaths.addAll(other.photoPaths)
            stillUsedPaths.addAll(other.attachmentPaths)
        }
    }
    (target.photoPaths + target.attachmentPaths).forEach { path ->
        if (path !in stillUsedPaths) {
            runCatching { File(path).delete() }
        }
    }
    target.pluginIds.forEach { pluginId ->
        runCatching { PluginManager.dataFile(context, notePluginStorageKey(pluginId, target.id)).delete() }
    }
}

private val launcherIconAliases = listOf(
    "Красный" to "Red", "Оранжевый" to "Orange", "Жёлтый" to "Yellow",
    "Зелёный" to "Green", "Бирюзовый" to "Teal", "Голубой" to "Sky",
    "Синий" to "Blue", "Фиолетовый" to "Purple", "Розовый" to "Pink",
    "Терракотовый" to "Terra", "Серый" to "Gray", "Чёрный" to "Black"
)

internal val themeColorChoices = listOf(
    "Красный" to "#D64545", "Оранжевый" to "#E67828", "Жёлтый" to "#E8C52E",
    "Зелёный" to "#31824B", "Бирюзовый" to "#168A83", "Голубой" to "#258BC4",
    "Синий" to "#3676C8", "Фиолетовый" to "#8055B7", "Розовый" to "#C14F7A",
    "Терракотовый" to "#C26343", "Серый" to "#69747E", "Чёрный" to "#25282C"
)

internal fun setLauncherIconColor(context: Context, colorName: String) {
    val selected = launcherIconAliases.firstOrNull { it.first == colorName }?.second ?: "Green"
    val manager = context.packageManager
    val classPackage = MainActivity::class.java.name.substringBeforeLast('.')
    launcherIconAliases.forEach { (_, suffix) ->
        try {
            val component = ComponentName(context, "$classPackage.MainActivityIcon$suffix")
            val targetState = if (suffix == selected) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            if (manager.getComponentEnabledSetting(component) != targetState) {
                manager.setComponentEnabledSetting(
                    component,
                    targetState,
                    PackageManager.DONT_KILL_APP
                )
            }
        } catch (_: Exception) {
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        NotesPlusManager.ensureLoaded(applicationContext)
        setLauncherIconColor(applicationContext, readAppSettings(applicationContext).iconBackground)
        QrTransferBus.handleUri(intent?.data)
        setContent { NotesRoot() }
    }

    override fun onStop() {
        flushNotesWrites()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        QrTransferBus.handleUri(intent.data)
    }
}

internal fun accentColor(name: String): Color = when (name) {
    "Синий" -> Color(0xFF3B7DD8)
    "Фиолетовый" -> Color(0xFF8358C2)
    "Бирюзовый" -> Color(0xFF16918A)
    "Терракотовый" -> Color(0xFFC96846)
    "Розовый" -> Color(0xFFC95480)
    else -> Color(0xFF2B7048)
}

internal fun mixColors(base: Color, tint: Color, amount: Float): Color {
    val fraction = amount.coerceIn(0f, 1f)
    return Color(
        red = base.red * (1f - fraction) + tint.red * fraction,
        green = base.green * (1f - fraction) + tint.green * fraction,
        blue = base.blue * (1f - fraction) + tint.blue * fraction,
        alpha = base.alpha * (1f - fraction) + tint.alpha * fraction
    )
}

internal fun parseHexColor(value: String): Color? {
    return try {
        val digits = value.trim().removePrefix("#")
        val expanded = when {
            digits.matches(Regex("[0-9a-fA-F]{3}")) -> digits.map { "$it$it" }.joinToString("")
            digits.matches(Regex("[0-9a-fA-F]{6}")) -> digits
            else -> null
        }
        expanded?.let { Color(android.graphics.Color.parseColor("#$it")) }
    } catch (_: Exception) {
        null
    }
}

internal fun colorHex(color: Color): String = String.format(Locale.US, "#%06X", color.toArgb() and 0xFFFFFF)

internal fun roleColor(value: String, fallback: Color): Color =
    parseHexColor(value)?.let { mixColors(it, fallback, 0.10f) } ?: fallback

internal fun contrastColor(color: Color): Color {
    fun linear(channel: Float): Float =
        if (channel <= 0.04045f) channel / 12.92f
        else Math.pow(((channel + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    val luminance = 0.2126f * linear(color.red) + 0.7152f * linear(color.green) + 0.0722f * linear(color.blue)
    return if (luminance > 0.42f) Color(0xFF161A17) else Color.White
}

internal fun readAppSettings(context: Context): AppSettings {
    val prefs = context.getSharedPreferences("mom_notes", Context.MODE_PRIVATE)
    val defaultPlugins = (prefs.getString("pref_default_note_plugins", "[]") ?: "[]").let { raw ->
        runCatching { JSONArray(raw).toStringList() }.getOrDefault(emptyList())
    }
    return AppSettings(
        theme = prefs.getString("pref_theme", "Тёмная") ?: "Тёмная",
        accent = prefs.getString("pref_accent", "Зелёный") ?: "Зелёный",
        headerColor = prefs.getString("pref_header_color", "") ?: "",
        sectionColor = prefs.getString("pref_section_color", "") ?: "",
        noteColor = prefs.getString("pref_note_color", "") ?: "",
        addButtonColor = prefs.getString("pref_add_button_color", "") ?: "",
        tableColor = prefs.getString("pref_table_color", "") ?: "",
        iconBackground = prefs.getString("pref_icon_background", "Зелёный") ?: "Зелёный",
        noteTextSize = prefs.getString("pref_text_size", "Средний") ?: "Средний",
        density = prefs.getString("pref_density", "Просторно") ?: "Просторно",
        corner = prefs.getString("pref_corner", "Среднее") ?: "Среднее",
        sortBy = prefs.getString("pref_sort", "По дате изменения") ?: "По дате изменения",
        listStyle = prefs.getString("pref_list_style", "Карточки") ?: "Карточки",
        autoSave = prefs.getBoolean("pref_auto_save", false),
        confirmDelete = prefs.getBoolean("pref_confirm_delete", true),
        showModifiedDate = prefs.getBoolean("pref_show_date", true),
        favoriteBehavior = prefs.getString("pref_favorite", "Поднимать наверх") ?: "Поднимать наверх",
        aiTransfer = prefs.getString("pref_ai_transfer", "Открыть приложение ИИ") ?: "Открыть приложение ИИ",
        language = prefs.getString("pref_language", "Русский") ?: "Русский",
        vibration = prefs.getBoolean("pref_vibration", true),
        voiceLanguage = prefs.getString("pref_voice_language", "Русский") ?: "Русский",
        animateNoteThemes = prefs.getBoolean("pref_animate_note_themes", true),
        keyboardToNoteAnimation = prefs.getBoolean("pref_keyboard_to_note_anim", true),
        appBackgroundTheme = prefs.getString("pref_app_background_theme", "") ?: "",
        showPluginsButton = prefs.getBoolean("pref_show_plugins_btn", true),
        showPluginsBar = prefs.getBoolean("pref_show_plugins_bar", true),
        showAboutButton = prefs.getBoolean("pref_show_about_btn", true),
        showHeaderStats = prefs.getBoolean("pref_show_header_stats", true),
        showTrashButton = prefs.getBoolean("pref_show_trash_btn", true),
        showRemindersButton = prefs.getBoolean("pref_show_reminders_btn", true),
        enableGlobalSearch = prefs.getBoolean("pref_enable_global_search", true),
        rememberNotePlugins = prefs.getBoolean("pref_remember_note_plugins", false),
        defaultNotePlugins = defaultPlugins,
        notesPinCode = prefs.getString("pref_notes_pin_code", "") ?: "",
        showStartupAnimation = prefs.getBoolean("pref_show_startup_anim", true)
    )
}

internal fun writeAppSettings(context: Context, s: AppSettings) {
    context.getSharedPreferences("mom_notes", Context.MODE_PRIVATE).edit()
        .putString("pref_theme", s.theme).putString("pref_accent", s.accent)
        .putString("pref_header_color", s.headerColor).putString("pref_section_color", s.sectionColor)
        .putString("pref_note_color", s.noteColor).putString("pref_add_button_color", s.addButtonColor)
        .putString("pref_table_color", s.tableColor).putString("pref_icon_background", s.iconBackground)
        .putString("pref_text_size", s.noteTextSize).putString("pref_density", s.density)
        .putString("pref_corner", s.corner).putString("pref_sort", s.sortBy)
        .putString("pref_list_style", s.listStyle).putBoolean("pref_auto_save", s.autoSave)
        .putBoolean("pref_confirm_delete", s.confirmDelete).putBoolean("pref_show_date", s.showModifiedDate)
        .putString("pref_favorite", s.favoriteBehavior)
        .putString("pref_ai_transfer", s.aiTransfer).putString("pref_language", s.language)
        .putBoolean("pref_vibration", s.vibration).putString("pref_voice_language", s.voiceLanguage)
        .putBoolean("pref_animate_note_themes", s.animateNoteThemes)
        .putBoolean("pref_keyboard_to_note_anim", s.keyboardToNoteAnimation)
        .putString("pref_app_background_theme", s.appBackgroundTheme)
        .putBoolean("pref_show_plugins_btn", s.showPluginsButton)
        .putBoolean("pref_show_plugins_bar", s.showPluginsBar)
        .putBoolean("pref_show_about_btn", s.showAboutButton)
        .putBoolean("pref_show_header_stats", s.showHeaderStats)
        .putBoolean("pref_show_trash_btn", s.showTrashButton)
        .putBoolean("pref_show_reminders_btn", s.showRemindersButton)
        .putBoolean("pref_enable_global_search", s.enableGlobalSearch)
        .putBoolean("pref_remember_note_plugins", s.rememberNotePlugins)
        .putString("pref_default_note_plugins", JSONArray(s.defaultNotePlugins).toString())
        .putString("pref_notes_pin_code", s.notesPinCode)
        .putBoolean("pref_show_startup_anim", s.showStartupAnimation)
        .apply()
}

internal fun appSettingsToBackupJson(s: AppSettings): JSONObject = JSONObject()
    .put("theme", s.theme)
    .put("accent", s.accent)
    .put("headerColor", s.headerColor)
    .put("sectionColor", s.sectionColor)
    .put("noteColor", s.noteColor)
    .put("addButtonColor", s.addButtonColor)
    .put("tableColor", s.tableColor)
    .put("iconBackground", s.iconBackground)
    .put("noteTextSize", s.noteTextSize)
    .put("density", s.density)
    .put("corner", s.corner)
    .put("sortBy", s.sortBy)
    .put("listStyle", s.listStyle)
    .put("autoSave", s.autoSave)
    .put("confirmDelete", s.confirmDelete)
    .put("showModifiedDate", s.showModifiedDate)
    .put("favoriteBehavior", s.favoriteBehavior)
    .put("aiTransfer", s.aiTransfer)
    .put("language", s.language)
    .put("vibration", s.vibration)
    .put("voiceLanguage", s.voiceLanguage)
    .put("animateNoteThemes", s.animateNoteThemes)
    .put("keyboardToNoteAnimation", s.keyboardToNoteAnimation)
    .put("appBackgroundTheme", s.appBackgroundTheme)
    .put("showPluginsButton", s.showPluginsButton)
    .put("showPluginsBar", s.showPluginsBar)
    .put("showAboutButton", s.showAboutButton)
    .put("showHeaderStats", s.showHeaderStats)
    .put("showTrashButton", s.showTrashButton)
    .put("showRemindersButton", s.showRemindersButton)
    .put("enableGlobalSearch", s.enableGlobalSearch)
    .put("rememberNotePlugins", s.rememberNotePlugins)
    .put("defaultNotePlugins", JSONArray(s.defaultNotePlugins))
    .put("notesPinCode", s.notesPinCode)
    .put("showStartupAnimation", s.showStartupAnimation)

private fun parseAppSettingsFromBackup(obj: JSONObject, fallback: AppSettings): AppSettings =
    fallback.copy(
        theme = obj.optString("theme", fallback.theme).ifBlank { fallback.theme },
        accent = obj.optString("accent", fallback.accent).ifBlank { fallback.accent },
        headerColor = obj.optString("headerColor", fallback.headerColor),
        sectionColor = obj.optString("sectionColor", fallback.sectionColor),
        noteColor = obj.optString("noteColor", fallback.noteColor),
        addButtonColor = obj.optString("addButtonColor", fallback.addButtonColor),
        tableColor = obj.optString("tableColor", fallback.tableColor),
        iconBackground = obj.optString("iconBackground", fallback.iconBackground).ifBlank { fallback.iconBackground },
        noteTextSize = obj.optString("noteTextSize", fallback.noteTextSize).ifBlank { fallback.noteTextSize },
        density = obj.optString("density", fallback.density).ifBlank { fallback.density },
        corner = obj.optString("corner", fallback.corner).ifBlank { fallback.corner },
        sortBy = obj.optString("sortBy", fallback.sortBy).ifBlank { fallback.sortBy },
        listStyle = obj.optString("listStyle", fallback.listStyle).ifBlank { fallback.listStyle },
        autoSave = obj.optBoolean("autoSave", fallback.autoSave),
        confirmDelete = obj.optBoolean("confirmDelete", fallback.confirmDelete),
        showModifiedDate = obj.optBoolean("showModifiedDate", fallback.showModifiedDate),
        favoriteBehavior = obj.optString("favoriteBehavior", fallback.favoriteBehavior).ifBlank { fallback.favoriteBehavior },
        aiTransfer = obj.optString("aiTransfer", fallback.aiTransfer).ifBlank { fallback.aiTransfer },
        language = obj.optString("language", fallback.language).ifBlank { fallback.language },
        vibration = obj.optBoolean("vibration", fallback.vibration),
        voiceLanguage = obj.optString("voiceLanguage", fallback.voiceLanguage).ifBlank { fallback.voiceLanguage },
        animateNoteThemes = obj.optBoolean("animateNoteThemes", fallback.animateNoteThemes),
        keyboardToNoteAnimation = obj.optBoolean("keyboardToNoteAnimation", fallback.keyboardToNoteAnimation),
        appBackgroundTheme = obj.optString("appBackgroundTheme", fallback.appBackgroundTheme),
        showPluginsButton = obj.optBoolean("showPluginsButton", fallback.showPluginsButton),
        showPluginsBar = obj.optBoolean("showPluginsBar", fallback.showPluginsBar),
        showAboutButton = obj.optBoolean("showAboutButton", fallback.showAboutButton),
        showHeaderStats = obj.optBoolean("showHeaderStats", fallback.showHeaderStats),
        showTrashButton = obj.optBoolean("showTrashButton", fallback.showTrashButton),
        showRemindersButton = obj.optBoolean("showRemindersButton", fallback.showRemindersButton),
        enableGlobalSearch = obj.optBoolean("enableGlobalSearch", fallback.enableGlobalSearch),
        rememberNotePlugins = obj.optBoolean("rememberNotePlugins", fallback.rememberNotePlugins),
        defaultNotePlugins = obj.optJSONArray("defaultNotePlugins")?.toStringList() ?: fallback.defaultNotePlugins
        ,
        notesPinCode = obj.optString("notesPinCode", "")
            .takeIf { it.length == 4 && it.all(Char::isDigit) }
            ?: fallback.notesPinCode,
        showStartupAnimation = obj.optBoolean("showStartupAnimation", fallback.showStartupAnimation)
    )

internal fun cancelNoteReminders(context: Context, note: Note) {
    (note.reminders + listOfNotNull(note.reminderAt.takeIf { it > 0L })).distinct().forEach { time ->
        NoteReminderScheduler.cancel(context, note.id, time)
    }
}

internal fun updateReminder(context: Context, note: Note) {
    cancelNoteReminders(context, note)
    if (!note.isDeleted) {
        (note.reminders + listOfNotNull(note.reminderAt.takeIf { it > 0L })).distinct().forEach { time ->
            NoteReminderScheduler.schedule(
                context,
                note.id,
                note.title.ifBlank { "Напоминание из заметок" },
                time,
                note.reminderTypes[time] ?: "Уведомление и будильник"
            )
        }
    }
}

private val thumbnailCache = object : LruCache<String, Bitmap>(48) {}

internal fun decodeThumbnail(path: String): Bitmap? {
    val file = File(path)
    if (!file.isFile) return null
    val cacheKey = "$path|${file.lastModified()}"
    synchronized(thumbnailCache) {
        thumbnailCache.get(cacheKey)?.let { return it }
    }
    val decoded = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > 320 || bounds.outHeight / sample > 320) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    } catch (_: Exception) {
        null
    }
    if (decoded != null) {
        synchronized(thumbnailCache) {
            thumbnailCache.put(cacheKey, decoded)
        }
    }
    return decoded
}

internal fun decodeFullPreview(path: String): Bitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) null
    else {
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
} catch (_: Exception) {
    null
}

internal fun copyUriToPrivateFile(context: Context, uri: Uri, folderName: String): File {
    val folder = File(context.filesDir, folderName)
    check(folder.exists() || folder.mkdirs()) { "Не удалось создать папку для вложения" }
    val mime = context.contentResolver.getType(uri)
    val rawExt = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime).orEmpty()
        .replace(Regex("[^A-Za-z0-9]"), "")
        .take(8)
    val extension = if (rawExt.isNotBlank()) ".$rawExt"
    else if (folderName == "note_photos") ".jpg" else ".bin"
    val destination = File(folder, "${UUID.randomUUID()}$extension")
    val input = context.contentResolver.openInputStream(uri)
        ?: throw java.io.IOException("Хранилище не предоставило доступ к выбранному файлу")
    input.use { source ->
        FileOutputStream(destination).use { output ->
            source.copyTo(output)
            output.fd.sync()
        }
    }
    check(destination.isFile && destination.length() > 0L) { "Файл оказался пустым" }
    return destination
}

internal fun createTempCameraFile(context: Context): Pair<File, Uri> {
    val folder = File(context.cacheDir, "shared_notes").apply { mkdirs() }
    val tempFile = File(folder, "cam-${System.currentTimeMillis()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
    return tempFile to uri
}

internal fun persistCameraTempFile(context: Context, tempFile: File): File {
    val folder = File(context.filesDir, "note_photos")
    check(folder.exists() || folder.mkdirs()) { "Не удалось создать папку для фото" }
    val destination = File(folder, "${UUID.randomUUID()}.jpg")
    FileInputStream(tempFile).use { input ->
        FileOutputStream(destination).use { output ->
            input.copyTo(output)
            output.fd.sync()
        }
    }
    runCatching { tempFile.delete() }
    check(destination.isFile && destination.length() > 0L) { "Снимок оказался пустым" }
    return destination
}

internal suspend fun savePhotoFileToDownloads(context: Context, path: String): String = withContext(Dispatchers.IO) {
    val sourceFile = File(path)
    check(sourceFile.isFile) { "Файл фотографии не найден" }
    val ext = sourceFile.extension.lowercase(Locale.ROOT).ifBlank { "jpg" }
    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "image/jpeg"
    val fileName = "Заметка-${System.currentTimeMillis()}.$ext"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Удобные заметки")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw java.io.IOException("Не удалось сохранить в галерею")
        try {
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            } ?: throw java.io.IOException("Не удалось записать фото")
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
        FileInputStream(sourceFile).use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        dest.name
    }
}

internal fun formatDate(timestamp: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale("ru")).format(Date(timestamp))

private fun escapeHtml(value: String): String = value
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&#39;")

private fun appendDataUri(writer: BufferedWriter, file: File, mimeType: String) {
    writer.write("data:$mimeType;base64,")
    val bridge = object : OutputStream() {
        override fun write(value: Int) { writer.write(value) }
        override fun write(buffer: ByteArray, offset: Int, length: Int) {
            writer.write(String(buffer, offset, length, Charsets.US_ASCII))
        }
        override fun close() { flush() }
        override fun flush() { writer.flush() }
    }
    Base64OutputStream(bridge, Base64.NO_WRAP).use { encoded ->
        file.inputStream().buffered().use { input -> input.copyTo(encoded) }
    }
}

private fun safeExportBaseName(note: Note): String =
    note.title.ifBlank { "Заметка" }.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(80)

internal fun buildNoteTextContent(note: Note): String = buildString {
    if (note.title.isNotBlank()) append(note.title.trim()).append("\n\n")
    if (note.body.isNotBlank()) append(RichTextDocument.plainText(note.body).trim()).append('\n')
    if (note.checklist.isNotEmpty()) {
        if (isNotEmpty()) append('\n')
        note.checklist.forEach { item ->
            append(if (item.checked) "[✓] " else "[ ] ").append(item.text).append('\n')
        }
    }
    note.tables.forEachIndexed { index, table ->
        append("\nТаблица ${index + 1}:\n")
        table.cells.forEach { row -> append(row.joinToString("\t") { RichTextDocument.plainText(it) }).append('\n') }
    }
    note.photoPaths.filter { File(it).isFile }.forEach { append("\nФото: ").append(File(it).name) }
    note.attachmentPaths.filter { File(it).isFile }.forEach { append("\nВложение: ").append(File(it).name) }
}.trim()

internal fun buildNoteMarkdownContent(note: Note): String = buildString {
    if (note.title.isNotBlank()) append("# ${note.title.trim()}\n\n")
    if (note.body.isNotBlank()) append(RichTextDocument.plainText(note.body).trim()).append("\n\n")
    if (note.checklist.isNotEmpty()) {
        note.checklist.forEach { item ->
            append(if (item.checked) "- [x] " else "- [ ] ").append(item.text).append('\n')
        }
        append('\n')
    }
    note.tables.forEachIndexed { index, table -> append("## Таблица ${index + 1}\n\n").append(table.toMarkdownTable()).append("\n\n") }
    note.photoPaths.filter { File(it).isFile }.forEach { append("Фото: ${File(it).name}\n") }
    note.attachmentPaths.filter { File(it).isFile }.forEach { append("Вложение: ${File(it).name}\n") }
}.trim()

internal fun buildNoteXmlContent(note: Note): String {
    fun xml(value: String): String = value.replace("&", "&amp;").replace("<", "&lt;")
        .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")
    return buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<note>\n")
        append("  <title>").append(xml(note.title)).append("</title>\n")
        append("  <body>").append(xml(RichTextDocument.plainText(note.body))).append("</body>\n")
        append("  <checklist>\n")
        note.checklist.forEach { item ->
            append("    <item checked=\"").append(item.checked).append("\">").append(xml(item.text)).append("</item>\n")
        }
        append("  </checklist>\n  <tables>\n")
        note.tables.forEach { table ->
            append("    <table>\n")
            table.cells.forEach { row ->
                append("      <row>")
                row.forEach { cell -> append("<cell>").append(xml(RichTextDocument.plainText(cell))).append("</cell>") }
                append("</row>\n")
            }
            append("    </table>\n")
        }
        append("  </tables>\n  <photos>\n")
        note.photoPaths.filter { File(it).isFile }.forEach { append("    <file name=\"").append(xml(File(it).name)).append("\"/>\n") }
        append("  </photos>\n  <attachments>\n")
        note.attachmentPaths.filter { File(it).isFile }.forEach { append("    <file name=\"").append(xml(File(it).name)).append("\"/>\n") }
        append("  </attachments>\n</note>")
    }
}

internal suspend fun prepareNoteExportFile(
    context: Context,
    note: Note,
    format: NoteExportFormat
): File = withContext(Dispatchers.IO) {
    val folder = File(context.cacheDir, "shared_notes").apply { mkdirs() }
    val safeName = safeExportBaseName(note)
    when (format) {
        NoteExportFormat.PDF -> createShareableNotePdf(context, note)
        NoteExportFormat.HTML -> createShareableNoteHtml(context, note)
        NoteExportFormat.MARKDOWN -> File(folder, "$safeName-${System.currentTimeMillis()}.md").apply {
            writeText(buildNoteMarkdownContent(note), Charsets.UTF_8)
        }
        NoteExportFormat.TEXT -> File(folder, "$safeName-${System.currentTimeMillis()}.txt").apply {
            writeText(buildNoteTextContent(note), Charsets.UTF_8)
        }
        NoteExportFormat.XML -> File(folder, "$safeName-${System.currentTimeMillis()}.xml").apply {
            writeText(buildNoteXmlContent(note), Charsets.UTF_8)
        }
    }
}

internal suspend fun saveNoteExportToDownloads(
    context: Context,
    note: Note,
    format: NoteExportFormat
): String = withContext(Dispatchers.IO) {
    val sourceFile = prepareNoteExportFile(context, note, format)
    val fileName = "${safeExportBaseName(note)}.${format.ext}"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, format.mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Удобные заметки")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw java.io.IOException("Не удалось создать файл в Загрузках")
        try {
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            } ?: throw java.io.IOException("Не удалось записать файл")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
        "Загрузки/Удобные заметки/$fileName"
    } else {
        @Suppress("DEPRECATION")
        val publicDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Удобные заметки"
        )
        val targetDir = if (publicDir.mkdirs() || publicDir.isDirectory) {
            publicDir
        } else {
            File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir, "exports").apply { mkdirs() }
        }
        var dest = File(targetDir, fileName)
        if (dest.exists()) {
            dest = File(targetDir, "${safeExportBaseName(note)}-${System.currentTimeMillis()}.${format.ext}")
        }
        FileInputStream(sourceFile).use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        dest.name
    }
}

private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap? = runCatching {
    val size = 96
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    drawable.setBounds(0, 0, size, size)
    drawable.draw(canvas)
    bmp.asImageBitmap()
}.getOrNull()

private fun queryActivitiesForIntent(pm: PackageManager, intent: Intent): List<ResolveInfo> = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(
            intent,
            PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
        )
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
    }
}.getOrDefault(emptyList())

internal suspend fun queryShareTargetApps(
    context: Context,
    mimeType: String,
    multipleAttachments: Boolean = false
): List<ShareTargetApp> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val mimeTypesToQuery = buildList {
        add(mimeType)
        if (mimeType.startsWith("text/") && mimeType != "text/plain") add("text/plain")
        if (mimeType.startsWith("image/") && mimeType != "image/*") add("image/*")
        if (mimeType != "application/octet-stream") add("application/octet-stream")
        if (mimeType != "*/*") add("*/*")
    }
    val actions = if (multipleAttachments) listOf(Intent.ACTION_SEND_MULTIPLE, Intent.ACTION_SEND) else listOf(Intent.ACTION_SEND)
    val seen = HashSet<String>()
    val results = mutableListOf<ShareTargetApp>()
    for (action in actions) {
        for (queryType in mimeTypesToQuery) {
            val queryIntent = Intent(action).apply { type = queryType }
            val resolved = queryActivitiesForIntent(pm, queryIntent)
            for (info in resolved) {
                val activityInfo = info.activityInfo ?: continue
                if (!activityInfo.exported) continue
                if (activityInfo.packageName == context.packageName) continue
                if (activityInfo.packageName == "android" || activityInfo.packageName == "com.android.intentresolver") continue
                val key = "${activityInfo.packageName}/${activityInfo.name}"
                if (!seen.add(key)) continue
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(activityInfo.packageName)
                val icon = runCatching { drawableToImageBitmap(info.loadIcon(pm)) }.getOrNull()
                results.add(
                    ShareTargetApp(
                        packageName = activityInfo.packageName,
                        activityName = activityInfo.name,
                        label = label,
                        iconBitmap = icon
                    )
                )
            }
        }
    }
    results.sortedBy { it.label.lowercase(Locale.getDefault()) }
}

private fun stageShareFile(context: Context, source: File): File? {
    if (!source.isFile) return null
    val sharedDir = File(context.cacheDir, "shared_notes").apply { mkdirs() }
    return runCatching {
        val canonicalShared = sharedDir.canonicalPath
        val canonicalSource = source.canonicalPath
        if (canonicalSource.startsWith(canonicalShared + File.separator)) {
            source
        } else {
            val ext = source.extension.takeIf { it.isNotBlank() && it.length <= 8 } ?: "jpg"
            val dest = File(sharedDir, "share-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6)}.$ext")
            FileInputStream(source).use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            dest
        }
    }.getOrNull()
}

private fun safeShareUri(context: Context, file: File): Uri? = runCatching {
    val staged = stageShareFile(context, file) ?: return null
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", staged)
}.getOrNull()

internal fun launchFileShareToApp(
    context: Context,
    file: File,
    title: String,
    mimeType: String,
    app: ShareTargetApp
) {
    val uri = safeShareUri(context, file)
    if (uri == null) {
        Toast.makeText(context, "Не удалось подготовить файл для отправки", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        context.grantUriPermission(app.packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Заметка" })
        clipData = ClipData.newUri(context.contentResolver, title.ifBlank { "Заметка" }, uri)
        component = ComponentName(app.packageName, app.activityName)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(send) }
        .onFailure { Toast.makeText(context, "Не удалось открыть «${app.label}»", Toast.LENGTH_SHORT).show() }
}

internal fun launchTextShareToApp(
    context: Context,
    text: String,
    subject: String,
    app: ShareTargetApp
) {
    val safeText = if (text.length > 60_000) text.take(60_000) + "\n…" else text
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, safeText)
        putExtra(Intent.EXTRA_SUBJECT, subject.ifBlank { "Заметка" })
        component = ComponentName(app.packageName, app.activityName)
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(send) }
        .onFailure { Toast.makeText(context, "Не удалось открыть «${app.label}»", Toast.LENGTH_SHORT).show() }
}

private fun buildMultiStreamShareIntent(
    context: Context,
    prompt: String,
    subject: String,
    attachments: List<File>,
    packageName: String?,
    component: ComponentName?
): Intent {
    val safePrompt = if (prompt.length > 60_000) prompt.take(60_000) + "\n…" else prompt
    val imageFiles = attachments.filter { it.isFile && !it.extension.equals("txt", ignoreCase = true) }
    val uris = imageFiles.mapNotNull { safeShareUri(context, it) }
    val targetPkg = component?.packageName ?: packageName
    if (targetPkg != null) {
        uris.forEach { uri ->
            runCatching {
                context.grantUriPermission(targetPkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }
    val cleanSubject = subject.ifBlank { "Заметка" }

    return when {
        uris.isEmpty() -> Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, safePrompt)
            putExtra(Intent.EXTRA_SUBJECT, cleanSubject)
            runCatching { clipData = ClipData.newPlainText(cleanSubject, safePrompt) }
        }
        uris.size == 1 -> Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uris.first())
            putExtra(Intent.EXTRA_TEXT, safePrompt)
            putExtra(Intent.EXTRA_SUBJECT, cleanSubject)
            clipData = ClipData.newUri(context.contentResolver, cleanSubject, uris.first())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        else -> Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            putExtra(Intent.EXTRA_TEXT, safePrompt)
            putExtra(Intent.EXTRA_SUBJECT, cleanSubject)
            val clip = ClipData.newUri(context.contentResolver, cleanSubject, uris.first())
            uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }.apply {
        if (component != null) setComponent(component)
        else if (packageName != null) setPackage(packageName)
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

internal fun launchAiShareToApp(
    context: Context,
    prompt: String,
    subject: String,
    attachments: List<File>,
    app: ShareTargetApp
) {
    copyToClipboard(context, subject.ifBlank { "Запрос для ИИ" }, prompt)
    val intent = buildMultiStreamShareIntent(
        context = context,
        prompt = prompt,
        subject = subject,
        attachments = attachments,
        packageName = app.packageName,
        component = ComponentName(app.packageName, app.activityName)
    )
    runCatching { context.startActivity(intent) }
        .onFailure {
            val textOnly = buildMultiStreamShareIntent(
                context = context,
                prompt = prompt,
                subject = subject,
                attachments = emptyList(),
                packageName = app.packageName,
                component = ComponentName(app.packageName, app.activityName)
            )
            runCatching { context.startActivity(textOnly) }
                .onFailure { Toast.makeText(context, "Не удалось открыть «${app.label}»", Toast.LENGTH_SHORT).show() }
        }
}

internal fun launchSystemFileShareChooser(
    context: Context,
    file: File,
    title: String,
    mimeType: String
) {
    val uri = safeShareUri(context, file)
    if (uri == null) {
        Toast.makeText(context, "Не удалось подготовить файл для отправки", Toast.LENGTH_SHORT).show()
        return
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Заметка" })
        clipData = ClipData.newUri(context.contentResolver, title.ifBlank { "Заметка" }, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(send, title.ifBlank { "Поделиться" }).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
        .onFailure { Toast.makeText(context, "Не удалось открыть меню отправки", Toast.LENGTH_SHORT).show() }
}

internal fun launchSystemTextShareChooser(
    context: Context,
    text: String,
    subject: String
) {
    val safeText = if (text.length > 60_000) text.take(60_000) + "\n…" else text
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, safeText)
        putExtra(Intent.EXTRA_SUBJECT, subject.ifBlank { "Поделиться" })
    }
    val chooser = Intent.createChooser(send, subject.ifBlank { "Поделиться" }).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
        .onFailure { Toast.makeText(context, "Не удалось открыть меню отправки", Toast.LENGTH_SHORT).show() }
}

internal fun launchSystemAiShareChooser(
    context: Context,
    prompt: String,
    subject: String,
    attachments: List<File>
) {
    copyToClipboard(context, subject.ifBlank { "Запрос для ИИ" }, prompt)
    val send = buildMultiStreamShareIntent(
        context = context,
        prompt = prompt,
        subject = subject,
        attachments = attachments,
        packageName = null,
        component = null
    )
    val chooser = Intent.createChooser(send, "Отправить в ИИ").apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
        .onFailure {
            launchSystemTextShareChooser(context, prompt, subject)
        }
}

private fun createShareableNotePdf(context: Context, note: Note): File {
    val folder = File(context.cacheDir, "shared_notes").apply { mkdirs() }
    val output = File(folder, "Заметка-${System.currentTimeMillis()}.pdf")
    val document = android.graphics.pdf.PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 44f
    val bodyPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(34, 42, 36)
        textSize = 12f
    }
    val titlePaint = android.graphics.Paint(bodyPaint).apply { textSize = 20f; typeface = android.graphics.Typeface.DEFAULT_BOLD }
    val headingPaint = android.graphics.Paint(bodyPaint).apply { textSize = 14f; typeface = android.graphics.Typeface.DEFAULT_BOLD }
    val linePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(180, 190, 181); strokeWidth = 0.7f }
    val imagePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
    var pageNumber = 0
    var page: android.graphics.pdf.PdfDocument.Page? = null
    var canvas: android.graphics.Canvas? = null
    var y = margin
    fun newPage() {
        page?.let(document::finishPage)
        pageNumber++
        page = document.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        canvas = page!!.canvas
        y = margin
    }
    fun ensureRoom(height: Float) {
        if (page == null || y + height > pageHeight - margin) newPage()
    }
    fun drawWrapped(text: String, paint: android.graphics.Paint, indent: Float = 0f, gap: Float = 6f) {
        val maxWidth = pageWidth - margin * 2 - indent
        text.split('\n').forEach { paragraph ->
            if (paragraph.isEmpty()) { y += paint.textSize * 0.55f; return@forEach }
            val words = paragraph.split(Regex("\\s+"))
            var line = StringBuilder()
            words.forEach { word ->
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                    ensureRoom(paint.textSize * 1.5f)
                    canvas!!.drawText(line.toString(), margin + indent, y + paint.textSize, paint)
                    y += paint.textSize * 1.5f
                    line = StringBuilder(word)
                } else line = StringBuilder(candidate)
            }
            ensureRoom(paint.textSize * 1.5f)
            canvas!!.drawText(line.toString(), margin + indent, y + paint.textSize, paint)
            y += paint.textSize * 1.5f
            y += gap
        }
    }
    fun drawTable(table: NoteTable) {
        val columns = table.cells.maxOfOrNull { it.size } ?: return
        if (columns == 0) return
        val width = pageWidth - margin * 2
        val colWidth = width / columns
        table.cells.forEachIndexed { rowIndex, row ->
            val prepared = List(columns) { col -> row.getOrNull(col).orEmpty() }
            val wrapped = prepared.map { cell ->
                val words = RichTextDocument.plainText(cell).replace('\n', ' ').split(Regex("\\s+"))
                val maxText = colWidth - 14f
                val result = mutableListOf<String>()
                var line = StringBuilder()
                words.forEach { word ->
                    val candidate = if (line.isEmpty()) word else "$line $word"
                    if (bodyPaint.measureText(candidate) > maxText && line.isNotEmpty()) {
                        result += line.toString(); line = StringBuilder(word)
                    } else line = StringBuilder(candidate)
                }
                if (line.isNotEmpty()) result += line.toString()
                result.ifEmpty { listOf("") }
            }
            val rowHeight = maxOf(32f, (wrapped.maxOfOrNull { it.size } ?: 1) * 16f + 16f)
            ensureRoom(rowHeight + 2f)
            val top = y
            val fill = if (rowIndex == 0) android.graphics.Color.rgb(231, 239, 232) else android.graphics.Color.WHITE
            val bg = android.graphics.Paint().apply { color = fill; style = android.graphics.Paint.Style.FILL }
            canvas!!.drawRect(margin, top, pageWidth - margin, top + rowHeight, bg)
            for (col in 0..columns) canvas!!.drawLine(margin + col * colWidth, top, margin + col * colWidth, top + rowHeight, linePaint)
            canvas!!.drawLine(margin, top, pageWidth - margin, top, linePaint)
            canvas!!.drawLine(margin, top + rowHeight, pageWidth - margin, top + rowHeight, linePaint)
            wrapped.forEachIndexed { col, cellLines ->
                val paint = if (rowIndex == 0) headingPaint else bodyPaint
                cellLines.forEachIndexed { lineIndex, text ->
                    canvas!!.drawText(text, margin + col * colWidth + 7f, top + 15f + lineIndex * 16f, paint)
                }
            }
            y += rowHeight
        }
        y += 16f
    }
    try {
        if (note.title.isNotBlank()) drawWrapped(note.title, titlePaint, gap = 12f)
        if (RichTextDocument.plainText(note.body).isNotBlank()) drawWrapped(RichTextDocument.plainText(note.body), bodyPaint)
        if (note.checklist.isNotEmpty()) {
            drawWrapped("Список", headingPaint, gap = 4f)
            note.checklist.forEach { item ->
                drawWrapped("${if (item.checked) "[✓]" else "[ ]"} ${item.text}", bodyPaint, 8f, gap = 3f)
            }
        }
        note.tables.forEachIndexed { index, table ->
            drawWrapped("Таблица ${index + 1}", headingPaint, gap = 5f)
            drawTable(table)
        }
        note.photoPaths.forEach { path ->
            val bitmap = runCatching { BitmapFactory.decodeFile(path) }.getOrNull() ?: return@forEach
            val ratio = minOf((pageWidth - margin * 2) / bitmap.width.toFloat(), 240f / bitmap.height.toFloat(), 1f)
            val h = bitmap.height * ratio
            ensureRoom(h + 18f)
            val dest = android.graphics.RectF(margin, y, margin + bitmap.width * ratio, y + h)
            canvas!!.drawBitmap(bitmap, null, dest, imagePaint)
            y += h + 18f
            bitmap.recycle()
        }
        if (note.attachmentPaths.isNotEmpty()) {
            drawWrapped("Вложения", headingPaint)
            note.attachmentPaths.filter { File(it).isFile }.forEach { drawWrapped("• ${File(it).name}", bodyPaint, 8f) }
        }
        if (page == null) newPage()
        page?.let(document::finishPage)
        FileOutputStream(output).use { document.writeTo(it) }
    } finally {
        document.close()
    }
    return output
}

private fun createShareableNoteHtml(context: Context, note: Note): File {
    val folder = File(context.cacheDir, "shared_notes").apply { mkdirs() }
    val output = File(folder, "Заметка-${System.currentTimeMillis()}.html")
    val mimeMap = MimeTypeMap.getSingleton()
    BufferedWriter(OutputStreamWriter(FileOutputStream(output), Charsets.UTF_8)).use { writer ->
        writer.write("""<!doctype html><html lang="ru"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>${escapeHtml(note.title.ifBlank { "Заметка" })}</title><style>body{font:16px/1.6 system-ui,sans-serif;max-width:900px;margin:32px auto;padding:0 18px;color:#202720}h1{line-height:1.25}p{white-space:pre-wrap}ul{padding-left:20px}li.done{text-decoration:line-through;opacity:.65}table{border-collapse:collapse;width:100%;margin:18px 0}th,td{border:1px solid #aeb8af;padding:9px;text-align:left;vertical-align:top;white-space:pre-wrap}th{background:#e9f0ea}img{display:block;max-width:100%;height:auto;margin:14px 0;border-radius:8px}.attachment{display:block;margin:8px 0;overflow-wrap:anywhere}</style></head><body>""")
        if (note.title.isNotBlank()) writer.write("<h1>${escapeHtml(note.title)}</h1>")
        if (RichTextDocument.plainText(note.body).isNotBlank()) writer.write("<p>${escapeHtml(RichTextDocument.plainText(note.body))}</p>")
        if (note.checklist.isNotEmpty()) {
            writer.write("<ul>")
            note.checklist.forEach { item ->
                val cls = if (item.checked) " class=\"done\"" else ""
                val box = if (item.checked) "☑" else "☐"
                writer.write("<li$cls>$box ${escapeHtml(item.text)}</li>")
            }
            writer.write("</ul>")
        }
        note.tables.forEachIndexed { tableIndex, table ->
            if (table.cells.isNotEmpty()) {
                writer.write("<h2>Таблица ${tableIndex + 1}</h2><table><tbody>")
                table.cells.forEachIndexed { rowIndex, row ->
                    writer.write("<tr>")
                    row.forEach { cell ->
                        val tag = if (rowIndex == 0) "th" else "td"
                        writer.write("<$tag>${escapeHtml(RichTextDocument.plainText(cell))}</$tag>")
                    }
                    writer.write("</tr>")
                }
                writer.write("</tbody></table>")
            }
        }
        note.photoPaths.forEach { path ->
            val file = File(path)
            if (file.isFile) {
                val extension = file.extension.lowercase(Locale.ROOT)
                val mime = mimeMap.getMimeTypeFromExtension(extension) ?: "image/jpeg"
                writer.write("<img alt=\"Фото заметки\" src=\"")
                appendDataUri(writer, file, mime)
                writer.write("\">")
            }
        }
        note.attachmentPaths.forEach { path ->
            val file = File(path)
            if (file.isFile) {
                val extension = file.extension.lowercase(Locale.ROOT)
                val mime = mimeMap.getMimeTypeFromExtension(extension) ?: "application/octet-stream"
                writer.write("<a class=\"attachment\" download=\"${escapeHtml(file.name)}\" href=\"")
                appendDataUri(writer, file, mime)
                writer.write("\">${escapeHtml(file.name)}</a>")
            }
        }
        writer.write("</body></html>")
    }
    return output
}

private fun encodeFileToBase64Chunked(file: File): String? {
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

internal fun writeJsonObjectToWriter(writer: JsonWriter, obj: JSONObject) {
    writer.beginObject()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        writer.name(k)
        writeJsonAnyToWriter(writer, obj.opt(k))
    }
    writer.endObject()
}

internal fun writeJsonArrayToWriter(writer: JsonWriter, arr: JSONArray) {
    writer.beginArray()
    for (i in 0 until arr.length()) {
        writeJsonAnyToWriter(writer, arr.opt(i))
    }
    writer.endArray()
}

private fun writeJsonAnyToWriter(writer: JsonWriter, value: Any?) {
    when (value) {
        null, JSONObject.NULL -> writer.nullValue()
        is JSONObject -> writeJsonObjectToWriter(writer, value)
        is JSONArray -> writeJsonArrayToWriter(writer, value)
        is Boolean -> writer.value(value)
        is Int -> writer.value(value.toLong())
        is Long -> writer.value(value)
        is Double -> writer.value(value)
        is Float -> writer.value(value.toDouble())
        is Number -> writer.value(value.toDouble())
        else -> writer.value(value.toString())
    }
}

internal suspend fun exportBackupToUri(
    context: Context,
    uri: Uri,
    notes: List<Note>,
    categories: List<String>
) = withContext(Dispatchers.IO) {
    val mediaEntries = linkedMapOf<String, Pair<String, File>>()
    val pluginDataEntries = linkedMapOf<String, String>()
    val maxSingleFileBytes = 25L * 1024L * 1024L
    notes.forEach { note ->
        note.photoPaths.forEach { path ->
            val file = File(path)
            if (file.isFile && file.length() <= maxSingleFileBytes) {
                mediaEntries[path] = "photo" to file
            }
        }
        note.attachmentPaths.forEach { path ->
            val file = File(path)
            if (file.isFile && file.length() <= maxSingleFileBytes) {
                mediaEntries[path] = "file" to file
            }
        }
        note.pluginIds.forEach { pluginId ->
            val key = notePluginStorageKey(pluginId, note.id)
            val dataFile = PluginManager.dataFile(context, key)
            if (dataFile.isFile) {
                runCatching { dataFile.readText(Charsets.UTF_8) }.getOrNull()?.let { json ->
                    pluginDataEntries[key] = json
                }
            }
        }
    }

    val accountSnapshot = NotesPlusManager.exportAccountSnapshotJson(context)
    val settingsSnapshot = appSettingsToBackupJson(readAppSettings(context))

    val output = context.contentResolver.openOutputStream(uri)
        ?: throw java.io.IOException("Не удалось открыть файл для записи")

    output.use { stream ->
        JsonWriter(BufferedWriter(OutputStreamWriter(stream, Charsets.UTF_8))).use { writer ->
            writer.setIndent("  ")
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
            notes.forEach { note -> writeNoteToJsonWriter(writer, note) }
            writer.endArray()

            writer.name("media").beginObject()
            mediaEntries.forEach { (path, pair) ->
                val (kind, file) = pair
                val encoded = encodeFileToBase64Chunked(file) ?: return@forEach
                writer.name(path).beginObject()
                writer.name("name").value(file.name)
                writer.name("kind").value(kind)
                writer.name("data").value(encoded)
                writer.endObject()
            }
            writer.endObject()

            writer.name("notePluginData").beginObject()
            pluginDataEntries.forEach { (key, rawJson) ->
                writer.name(key).value(rawJson)
            }
            writer.endObject()

            writer.endObject()
            writer.flush()
        }
    }
}

private fun writeNoteToJsonWriter(writer: JsonWriter, note: Note) {
    writer.beginObject()
    writer.name("id").value(note.id)
    writer.name("category").value(note.category)
    writer.name("title").value(note.title)
    writer.name("body").value(note.body)
    writer.name("updatedAt").value(note.updatedAt)
    writer.name("createdAt").value(note.createdAt)
    writer.name("isFavorite").value(note.isFavorite)
    writer.name("isDeleted").value(note.isDeleted)
    writer.name("isLocked").value(note.isLocked)

    writer.name("photoPaths").beginArray()
    note.photoPaths.forEach { writer.value(it) }
    writer.endArray()

    writer.name("attachmentPaths").beginArray()
    note.attachmentPaths.forEach { writer.value(it) }
    writer.endArray()

    writer.name("photoIds").beginArray()
    note.photoIds.forEach { writer.value(it) }
    writer.endArray()

    writer.name("attachmentIds").beginArray()
    note.attachmentIds.forEach { writer.value(it) }
    writer.endArray()

    writer.name("tables").beginArray()
    note.tables.forEach { table ->
        writer.beginObject()
        writer.name("id").value(table.id)
        writer.name("cells").beginArray()
        table.cells.forEach { row ->
            writer.beginArray()
            row.forEach { writer.value(it) }
            writer.endArray()
        }
        writer.endArray()
        writer.endObject()
    }
    writer.endArray()

    writer.name("checklist").beginArray()
    note.checklist.forEach { item ->
        writer.beginObject()
        writer.name("id").value(item.id)
        writer.name("text").value(item.text)
        writer.name("checked").value(item.checked)
        writer.endObject()
    }
    writer.endArray()

    writer.name("pluginIds").beginArray()
    note.pluginIds.forEach { writer.value(it) }
    writer.endArray()

    writer.name("aiAssistant").value(normalizeAiAssistant(note.aiAssistant))
    writer.name("aiInstruction").value(note.aiInstruction)
    writer.name("reminderAt").value(note.reminderAt)

    writer.name("reminders").beginArray()
    note.reminders.forEach { writer.value(it) }
    writer.endArray()

    writer.name("reminderTypes").beginObject()
    note.reminderTypes.forEach { (time, type) -> writer.name(time.toString()).value(type) }
    writer.endObject()

    writer.name("themeId").value(note.themeId)
    writer.endObject()
}

internal suspend fun importBackupFromUri(
    context: Context,
    uri: Uri
): BackupImportResult = withContext(Dispatchers.IO) {
    val input = context.contentResolver.openInputStream(uri)
        ?: throw java.io.IOException("Файл не удалось прочитать")

    var format = ""
    val importedCategories = mutableListOf<String>()
    var rawNotes = emptyList<Note>()
    val restoredPaths = HashMap<String, String>()
    var accountObj: JSONObject? = null
    var settingsObj: JSONObject? = null

    input.use { stream ->
        JsonReader(InputStreamReader(BufferedInputStream(stream), Charsets.UTF_8)).use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "format" -> format = if (reader.peek() == JsonToken.NULL) { reader.nextNull(); "" } else reader.nextString()
                    "account" -> {
                        if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                            accountObj = readJsonObject(reader)
                        } else {
                            reader.skipValue()
                        }
                    }
                    "settings" -> {
                        if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                            settingsObj = readJsonObject(reader)
                        } else {
                            reader.skipValue()
                        }
                    }
                    "categories" -> {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            if (reader.peek() == JsonToken.NULL) reader.nextNull()
                            else importedCategories.add(reader.nextString())
                        }
                        reader.endArray()
                    }
                    "notes" -> {
                        rawNotes = readJsonArray(reader).toNotes()
                    }
                    "media" -> {
                        if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                            reader.beginObject()
                            while (reader.hasNext()) {
                                val oldPath = reader.nextName()
                                var fileName = ""
                                var kind = "photo"
                                var dataBase64 = ""
                                reader.beginObject()
                                while (reader.hasNext()) {
                                    when (reader.nextName()) {
                                        "name" -> fileName = if (reader.peek() == JsonToken.NULL) { reader.nextNull(); "" } else reader.nextString()
                                        "kind" -> kind = if (reader.peek() == JsonToken.NULL) { reader.nextNull(); "photo" } else reader.nextString()
                                        "data" -> dataBase64 = if (reader.peek() == JsonToken.NULL) { reader.nextNull(); "" } else reader.nextString()
                                        else -> reader.skipValue()
                                    }
                                }
                                reader.endObject()

                                if (dataBase64.isNotBlank()) {
                                    runCatching {
                                        val bytes = Base64.decode(dataBase64, Base64.DEFAULT)
                                        val folderName = if (kind == "file") "note_files" else "note_photos"
                                        val folder = File(context.filesDir, folderName).apply { mkdirs() }
                                        val rawExt = fileName.substringAfterLast('.', "")
                                            .ifBlank { File(oldPath).extension }
                                            .replace(Regex("[^A-Za-z0-9]"), "")
                                        val ext = if (rawExt.isNotBlank() && rawExt.length <= 8) ".$rawExt"
                                        else if (kind == "file") ".bin" else ".jpg"
                                        val destination = File(folder, "${UUID.randomUUID()}$ext")
                                        FileOutputStream(destination).use { it.write(bytes) }
                                        restoredPaths[oldPath] = destination.absolutePath
                                    }
                                }
                            }
                            reader.endObject()
                        } else {
                            reader.skipValue()
                        }
                    }
                    "notePluginData" -> {
                        if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                            reader.beginObject()
                            while (reader.hasNext()) {
                                val key = reader.nextName()
                                val rawJson = if (reader.peek() == JsonToken.NULL) { reader.nextNull(); "" } else reader.nextString()
                                if (key.isNotBlank() && rawJson.isNotBlank()) {
                                    runCatching {
                                        PluginManager.dataFile(context, key).writeText(rawJson, Charsets.UTF_8)
                                    }
                                }
                            }
                            reader.endObject()
                        } else {
                            reader.skipValue()
                        }
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
        }
    }

    require(format == "mom_notes_backup") { "Неверный формат файла резервной копии" }
    val normalizedCategories = (defaultCategories + importedCategories.map(::normalizeSectionName))
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase(Locale.ROOT) }
    require(normalizedCategories.isNotEmpty()) { "В резервной копии отсутствуют разделы" }

    var restoredCount = 0
    var missingCount = 0
    val remappedNotes = rawNotes.map { note ->
        val nextPhotos = mutableListOf<String>()
        val nextPhotoIds = mutableListOf<String>()
        note.photoPaths.forEachIndexed { idx, oldPath ->
            val restored = restoredPaths[oldPath]
            when {
                restored != null -> {
                    nextPhotos.add(restored)
                    nextPhotoIds.add(note.photoIds.getOrNull(idx).orEmpty())
                    restoredCount++
                }
                File(oldPath).isFile -> {
                    nextPhotos.add(oldPath)
                    nextPhotoIds.add(note.photoIds.getOrNull(idx).orEmpty())
                }
                else -> missingCount++
            }
        }

        val nextFiles = mutableListOf<String>()
        val nextFileIds = mutableListOf<String>()
        note.attachmentPaths.forEachIndexed { idx, oldPath ->
            val restored = restoredPaths[oldPath]
            when {
                restored != null -> {
                    nextFiles.add(restored)
                    nextFileIds.add(note.attachmentIds.getOrNull(idx).orEmpty())
                    restoredCount++
                }
                File(oldPath).isFile -> {
                    nextFiles.add(oldPath)
                    nextFileIds.add(note.attachmentIds.getOrNull(idx).orEmpty())
                }
                else -> missingCount++
            }
        }

        note.copy(
            photoPaths = nextPhotos,
            photoIds = nextPhotoIds,
            attachmentPaths = nextFiles,
            attachmentIds = nextFileIds
        )
    }

    val accountOutcome = accountObj?.let { obj ->
        NotesPlusManager.restoreAccountFromSnapshot(context, obj)
    }

    val restoredSettings = settingsObj?.let { obj ->
        val current = readAppSettings(context)
        parseAppSettingsFromBackup(obj, current)
    }

    BackupImportResult(
        notes = remappedNotes,
        categories = normalizedCategories,
        restoredMediaCount = restoredCount,
        missingMediaCount = missingCount,
        accountRestore = accountOutcome,
        restoredSettings = restoredSettings
    )
}

private fun readJsonObject(reader: JsonReader): JSONObject {
    val obj = JSONObject()
    reader.beginObject()
    while (reader.hasNext()) {
        val key = reader.nextName()
        obj.put(key, readJsonValue(reader))
    }
    reader.endObject()
    return obj
}

private fun readJsonArray(reader: JsonReader): JSONArray {
    val arr = JSONArray()
    reader.beginArray()
    while (reader.hasNext()) {
        arr.put(readJsonValue(reader))
    }
    reader.endArray()
    return arr
}

private fun readJsonValue(reader: JsonReader): Any? = when (reader.peek()) {
    JsonToken.BEGIN_OBJECT -> readJsonObject(reader)
    JsonToken.BEGIN_ARRAY -> readJsonArray(reader)
    JsonToken.STRING -> reader.nextString()
    JsonToken.NUMBER -> {
        val raw = reader.nextString()
        raw.toLongOrNull() ?: raw.toDoubleOrNull() ?: 0
    }
    JsonToken.BOOLEAN -> reader.nextBoolean()
    JsonToken.NULL -> {
        reader.nextNull()
        JSONObject.NULL
    }
    else -> {
        reader.skipValue()
        JSONObject.NULL
    }
}

internal fun readNotes(context: Context, storageKey: String = "notes"): List<Note> {
    flushNotesWrites()
    val raw = context.getSharedPreferences("mom_notes", Context.MODE_PRIVATE)
        .getString(storageKey, "[]") ?: "[]"
    return try {
        JSONArray(raw).toNotes()
    } catch (_: Exception) {
        emptyList()
    }
}

internal fun readLocalNotesWithMigration(context: Context): List<Note> {
    val current = readNotes(context, "notes")
    if (current.isNotEmpty()) return current
    val prefs = context.getSharedPreferences("mom_notes", Context.MODE_PRIVATE)
    val oldKey = prefs.all.keys
        .filter { it.startsWith("notes_user_") }
        .firstOrNull { notesJsonNonEmpty(prefs.getString(it, null)) }
    if (oldKey != null) {
        val migrated = readNotes(context, oldKey)
        if (migrated.isNotEmpty()) {
            writeNotes(context, migrated, "notes")
            flushNotesWrites()
            return migrated
        }
    }
    return emptyList()
}

private fun notesJsonNonEmpty(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    return try {
        JSONArray(raw).length() > 0
    } catch (_: Exception) {
        false
    }
}

internal fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }
}

private fun JSONArray?.toLongList(): List<Long> {
    if (this == null) return emptyList()
    return (0 until length()).map { optLong(it) }.filter { it > 0L }.distinct().sorted()
}

private fun JSONObject?.toReminderTypes(): Map<Long, String> {
    if (this == null) return emptyMap()
    return keys().asSequence().mapNotNull { key ->
        val time = key.toLongOrNull() ?: return@mapNotNull null
        val type = optString(key, "Уведомление и будильник")
        if (time > 0L && type in setOf("Уведомление", "Будильник", "Уведомление и будильник")) time to type else null
    }.toMap()
}

private fun JSONArray?.toChecklistItems(): List<NoteChecklistItem> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { idx ->
        val item = optJSONObject(idx) ?: return@mapNotNull null
        NoteChecklistItem(
            id = item.optString("id", UUID.randomUUID().toString()).ifBlank { UUID.randomUUID().toString() },
            text = item.optString("text", ""),
            checked = item.optBoolean("checked", false)
        )
    }
}

internal fun notesToJson(notes: List<Note>): JSONArray {
    return JSONArray().apply {
        notes.forEach { note ->
            val photos = JSONArray().apply { note.photoPaths.forEach(::put) }
            val files = JSONArray().apply { note.attachmentPaths.forEach(::put) }
            val tables = JSONArray().apply {
                note.tables.forEach { table ->
                    val rows = JSONArray().apply {
                        table.cells.forEach { cells -> put(JSONArray().apply { cells.forEach(::put) }) }
                    }
                    put(JSONObject().put("id", table.id).put("cells", rows))
                }
            }
            val checklistArr = JSONArray().apply {
                note.checklist.forEach { item ->
                    put(JSONObject().put("id", item.id).put("text", item.text).put("checked", item.checked))
                }
            }
            put(JSONObject()
                .put("id", note.id)
                .put("category", note.category)
                .put("title", note.title)
                .put("body", note.body)
                .put("updatedAt", note.updatedAt)
                .put("createdAt", note.createdAt)
                .put("isFavorite", note.isFavorite)
                .put("isDeleted", note.isDeleted)
                .put("isLocked", note.isLocked)
                .put("photoPaths", photos)
                .put("attachmentPaths", files)
                .put("photoIds", JSONArray(note.photoIds))
                .put("attachmentIds", JSONArray(note.attachmentIds))
                .put("tables", tables)
                .put("checklist", checklistArr)
                .put("pluginIds", JSONArray(note.pluginIds))
                .put("aiAssistant", normalizeAiAssistant(note.aiAssistant))
                .put("aiInstruction", note.aiInstruction)
                .put("reminderAt", note.reminderAt)
                .put("reminders", JSONArray(note.reminders))
                .put("reminderTypes", JSONObject().apply { note.reminderTypes.forEach { (time, type) -> put(time.toString(), type) } })
                .put("themeId", note.themeId))
        }
    }
}

private val noteStorageExecutor = Executors.newSingleThreadExecutor()

internal fun writeNotes(context: Context, notes: List<Note>, storageKey: String = "notes") {
    val appCtx = context.applicationContext
    val snapshot = notes.toList()
    noteStorageExecutor.execute {
        val serialized = notesToJson(snapshot).toString()
        appCtx.getSharedPreferences("mom_notes", Context.MODE_PRIVATE).edit()
            .putString(storageKey, serialized)
            .commit()
    }
}

internal fun flushNotesWrites() {
    runCatching {
        noteStorageExecutor.submit { }.get(1500, TimeUnit.MILLISECONDS)
    }
}

internal fun persistImported(context: Context, notes: List<Note>, categories: List<String>, notesKey: String = "notes") {
    writeNotes(context, notes, notesKey)
    writeCategories(context, categories)
    flushNotesWrites()
}

internal fun JSONArray?.toNotes(): List<Note> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { index ->
        val item = optJSONObject(index) ?: return@mapNotNull null
        val updatedAt = item.optLong("updatedAt")
        Note(
            id = item.optString("id"),
            category = normalizeSectionName(item.optString("category")),
            title = item.optString("title"),
            body = item.optString("body"),
            updatedAt = updatedAt,
            createdAt = item.optLong("createdAt", updatedAt),
            isFavorite = item.optBoolean("isFavorite", false),
            isDeleted = item.optBoolean("isDeleted", false),
            isLocked = item.optBoolean("isLocked", false),
            photoPaths = item.optJSONArray("photoPaths").toStringList(),
            attachmentPaths = item.optJSONArray("attachmentPaths").toStringList(),
            photoIds = item.optJSONArray("photoIds").toStringList(),
            attachmentIds = item.optJSONArray("attachmentIds").toStringList(),
            tables = item.optJSONArray("tables").toNoteTables(),
            checklist = item.optJSONArray("checklist").toChecklistItems(),
            pluginIds = item.optJSONArray("pluginIds").toStringList(),
            aiAssistant = normalizeAiAssistant(item.optString("aiAssistant", "Без ИИ")),
            aiInstruction = item.optString("aiInstruction", ""),
            reminderAt = item.optLong("reminderAt", 0L),
            reminders = item.optJSONArray("reminders").toLongList(),
            reminderTypes = item.optJSONObject("reminderTypes").toReminderTypes(),
            themeId = item.optString("themeId", "")
        )
    }
}

private fun JSONArray?.toNoteTables(): List<NoteTable> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { index ->
        val table = optJSONObject(index) ?: return@mapNotNull null
        val rows = table.optJSONArray("cells") ?: return@mapNotNull null
        val cells = (0 until rows.length()).map { rowIndex ->
            val row = rows.optJSONArray(rowIndex) ?: JSONArray()
            (0 until row.length()).map { colIndex -> row.optString(colIndex) }
        }
        NoteTable(id = table.optString("id", UUID.randomUUID().toString()), cells = cells)
    }
}

internal fun readCategories(context: Context): List<String> {
    val raw = context.getSharedPreferences("mom_notes", Context.MODE_PRIVATE).getString("categories", null)
        ?: return defaultCategories
    val values = try {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
    } catch (_: Exception) {
        emptyList()
    }
    return (defaultCategories + values.map(::normalizeSectionName))
        .distinctBy { it.lowercase(Locale.ROOT) }
}

internal fun writeCategories(context: Context, categories: List<String>) {
    val array = JSONArray().apply { categories.forEach(::put) }
    context.getSharedPreferences("mom_notes", Context.MODE_PRIVATE).edit()
        .putString("categories", array.toString())
        .commit()
}

private fun escapeMarkdownTableCell(value: String): String =
    value
        .replace("\\", "\\\\")
        .replace("|", "\\|")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .replace("\n", "<br>")

internal fun NoteTable.toMarkdownTable(): String {
    val columnCount = cells.maxOfOrNull { it.size } ?: return ""
    if (columnCount == 0) return ""

    val rows = cells.map { row ->
        List(columnCount) { column -> escapeMarkdownTableCell(RichTextDocument.plainText(row.getOrNull(column).orEmpty())) }
    }
    val header = rows.firstOrNull() ?: return ""
    val markdownRows = buildList {
        add(header)
        add(List(columnCount) { "---" })
        addAll(rows.drop(1))
    }
    return markdownRows.joinToString("\n") { row -> "| " + row.joinToString(" | ") + " |" }
}

internal suspend fun prepareAiTablesFile(
    context: Context,
    title: String,
    tables: List<NoteTable>
): File? = withContext(Dispatchers.IO) {
    null
}

internal fun buildAiPrompt(
    title: String,
    body: String,
    tables: List<NoteTable>,
    instruction: String,
    checklist: List<NoteChecklistItem> = emptyList(),
    tablesAttachedAsFile: Boolean = false
): String = buildString {
    val task = instruction.trim().ifBlank { "Помоги с этой заметкой" }
    append("Задача:\n").append(task)

    val cleanTitle = title.trim()
    if (cleanTitle.isNotBlank() && !cleanTitle.equals("Без названия", ignoreCase = true)) {
        append("\n\n# ").append(cleanTitle)
    }

    val cleanBody = body.trim()
    if (cleanBody.isNotBlank()) {
        append("\n\n").append(cleanBody)
    }

    if (checklist.isNotEmpty()) {
        append("\n\nСписок дел:\n")
        checklist.forEach { item ->
            append(if (item.checked) "- [x] " else "- [ ] ").append(item.text).append('\n')
        }
    }

    if (tables.isNotEmpty()) {
        tables.forEachIndexed { index, table ->
            val md = table.toMarkdownTable()
            if (md.isNotBlank()) {
                append("\n\nТаблица ${index + 1}:\n").append(md)
            }
        }
    }
}.trim()

internal fun aiPackageCandidates(assistant: String): List<String> = when (normalizeAiAssistant(assistant)) {
    "Алиса" -> listOf("com.yandex.aliceapp", "com.yandex.searchapp", "ru.yandex.searchplugin")
    "DeepSeek" -> listOf("com.deepseek.chat")
    else -> emptyList()
}

internal fun aiPackageName(assistant: String): String? = aiPackageCandidates(assistant).firstOrNull()

internal fun aiWebUrl(assistant: String): String? = when (normalizeAiAssistant(assistant)) {
    "Алиса" -> "https://alice.yandex.ru/"
    "DeepSeek" -> "https://chat.deepseek.com/"
    else -> null
}

private val multiFunctionSearchHosts = setOf(
    "com.yandex.searchapp",
    "ru.yandex.searchplugin"
)

private val blockedAiShareKeywords = listOf(
    "camera", "smartcamera", "lens", "visual", "imagesearch", "cbir",
    "qr", "scan", "scanner", "ocr", "translate", "translator",
    "gallery", "crop", "wallpaper", "maps", "navigator",
    "камера", "умная камера", "объектив", "сканер",
    "поиск по фото", "поиск по картинке", "переводчик", "галерея", "обои"
)

private fun isBlockedVisualOrCameraActivity(activityName: String, label: String): Boolean {
    val combined = "${activityName.lowercase(Locale.ROOT)} ${label.lowercase(Locale.ROOT)}"
    return blockedAiShareKeywords.any { combined.contains(it) }
}

private fun isExplicitAiChatActivity(assistant: String, activityName: String, label: String): Boolean {
    val combined = "${activityName.lowercase(Locale.ROOT)} ${label.lowercase(Locale.ROOT)}"
    val markers = when (normalizeAiAssistant(assistant)) {
        "Алиса" -> listOf("alice", "алиса", "chat", "assistant", "dialog", "ai")
        "DeepSeek" -> listOf("deepseek", "chat", "assistant", "ai")
        else -> emptyList()
    }
    return markers.any { combined.contains(it) }
}

private fun findSafeAiShareComponent(
    pm: PackageManager,
    assistant: String,
    probeIntent: Intent,
    packageName: String
): ComponentName? {
    val scopedIntent = Intent(probeIntent).apply { setPackage(packageName) }
    val resolved = queryActivitiesForIntent(pm, scopedIntent)
    if (resolved.isEmpty()) return null

    val isHostApp = packageName in multiFunctionSearchHosts
    val valid = resolved.mapNotNull { info ->
        val act = info.activityInfo ?: return@mapNotNull null
        if (!act.exported) return@mapNotNull null
        if (act.packageName == "android" || act.packageName == "com.android.intentresolver") return@mapNotNull null
        if (act.name.contains("ResolverActivity", ignoreCase = true)) return@mapNotNull null
        val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault("")
        if (isBlockedVisualOrCameraActivity(act.name, label)) return@mapNotNull null
        val explicit = isExplicitAiChatActivity(assistant, act.name, label)
        if (isHostApp && !explicit) return@mapNotNull null
        Triple(act, explicit, label)
    }
    val best = valid.sortedByDescending { it.second }.firstOrNull()?.first ?: return null
    return ComponentName(best.packageName, best.name)
}

private fun resolveInstalledAiPackage(context: Context, assistant: String): String? {
    val pm = context.packageManager
    return aiPackageCandidates(assistant).firstOrNull { pkg ->
        runCatching { pm.getLaunchIntentForPackage(pkg) != null }.getOrDefault(false)
    }
}

internal fun isAiAppInstalled(context: Context, assistant: String): Boolean =
    resolveInstalledAiPackage(context, assistant) != null

internal fun copyToClipboard(context: Context, label: String, text: String) {
    runCatching {
        val safe = if (text.length > 120_000) text.take(120_000) + "\n…" else text
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, safe))
    }
}

internal fun openAiAppDirectly(
    context: Context,
    assistant: String,
    prompt: String,
    title: String,
    attachments: List<File> = emptyList()
): Boolean {
    val chosen = normalizeAiAssistant(assistant)
    if (chosen == "Без ИИ") return false
    copyToClipboard(context, "Запрос для $chosen", prompt)

    val pm = context.packageManager
    val installedCandidates = aiPackageCandidates(chosen).filter { pkg ->
        runCatching { pm.getLaunchIntentForPackage(pkg) != null }.getOrDefault(false)
    }
    if (installedCandidates.isEmpty()) return false

    val imageAttachments = attachments.filter { it.isFile && !it.extension.equals("txt", ignoreCase = true) }

    if (imageAttachments.isNotEmpty()) {
        val attachmentSets = buildList {
            if (imageAttachments.size > 1) add(imageAttachments)
            add(listOf(imageAttachments.first()))
        }
        for (pkg in installedCandidates) {
            if (pkg in multiFunctionSearchHosts) continue
            for (files in attachmentSets) {
                val probe = buildMultiStreamShareIntent(context, prompt, title, files, pkg, null)
                val comp = findSafeAiShareComponent(pm, chosen, probe, pkg)
                if (comp != null) {
                    val targeted = buildMultiStreamShareIntent(context, prompt, title, files, pkg, comp)
                    val started = runCatching {
                        context.startActivity(targeted)
                        true
                    }.getOrDefault(false)
                    if (started) {
                        Toast.makeText(
                            context,
                            "Открываю $chosen (текст и таблицы в буфере — вставьте, если не подставились)",
                            Toast.LENGTH_LONG
                        ).show()
                        return true
                    }
                }
            }
        }
    }

    for (pkg in installedCandidates) {
        val textProbe = buildMultiStreamShareIntent(context, prompt, title, emptyList(), pkg, null)
        val comp = findSafeAiShareComponent(pm, chosen, textProbe, pkg)
        if (comp != null) {
            val targeted = buildMultiStreamShareIntent(context, prompt, title, emptyList(), pkg, comp)
            val started = runCatching {
                context.startActivity(targeted)
                true
            }.getOrDefault(false)
            if (started) {
                val msg = if (imageAttachments.isNotEmpty()) {
                    "Открываю $chosen с текстом (фото добавьте в чате, чтобы не открылась камера)"
                } else {
                    "Открываю $chosen (текст также скопирован в буфер)"
                }
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                return true
            }
        }
    }

    for (pkg in installedCandidates) {
        val launchIntent = runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull() ?: continue
        if (context !is Activity) launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
        if (launched) {
            val msg = if (imageAttachments.isNotEmpty()) {
                "$chosen открыт — запрос в буфере, фото прикрепите в чате"
            } else {
                "$chosen открыт — запрос скопирован в буфер, просто вставьте"
            }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            return true
        }
    }

    return false
}