package ru.momnotes.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

private val SmoothEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private data class DraftSnapshot(val title: String, val body: String)

private sealed class AppPickerRequest {
    data class ExportFile(val format: NoteExportFormat) : AppPickerRequest()
    data class AiPrompt(val assistant: String, val prompt: String, val attachments: List<File>) : AppPickerRequest()
    data class PhotoFile(val path: String) : AppPickerRequest()
}

private fun detectInsertedRun(old: String, new: String): Pair<Int, String>? {
    val diff = new.length - old.length
    if (diff !in 1..12) return null
    var prefix = 0
    val minLen = minOf(old.length, new.length)
    while (prefix < minLen && old[prefix] == new[prefix]) prefix++
    var suffix = 0
    while (suffix < minLen - prefix &&
        old[old.length - 1 - suffix] == new[new.length - 1 - suffix]
    ) {
        suffix++
    }
    val insertedEnd = new.length - suffix
    if (insertedEnd <= prefix) return null
    val inserted = new.substring(prefix, insertedEnd)
    return if (inserted.contains('\n')) null else prefix to inserted
}

@Composable
private fun ThemeShirtIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(19.dp)) {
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
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun EditorChecklistIcon(color: Color, modifier: Modifier = Modifier, size: Dp = 15.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.10f, h * 0.10f),
            size = Size(w * 0.80f, h * 0.80f),
            cornerRadius = CornerRadius(w * 0.22f),
            style = stroke
        )
        val check = Path().apply {
            moveTo(w * 0.28f, h * 0.52f)
            lineTo(w * 0.45f, h * 0.68f)
            lineTo(w * 0.74f, h * 0.34f)
        }
        drawPath(check, color = color, style = stroke)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditorScreen(
    note: Note?,
    category: String,
    allNotes: List<Note>,
    settings: AppSettings,
    initialPluginIds: List<String> = emptyList(),
    installedPlugins: List<PluginMeta> = emptyList(),
    onSettingsChange: (AppSettings) -> Unit = {},
    onOpenPlus: () -> Unit = {},
    onStatusBarStyle: (Color, Boolean) -> Unit,
    onAutoSave: (Note) -> Unit,
    onClose: () -> Unit,
    onSave: (Note) -> Unit
) {
    val context = LocalContext.current
    val mediaScope = rememberCoroutineScope()
    val isPlus = NotesPlusManager.isPlusActive(context)

    LaunchedEffect(Unit) {
        CustomThemeStore.ensureLoaded(context)
    }

    var title by remember(note?.id) { mutableStateOf(note?.title.orEmpty()) }
    var body by remember(note?.id) { mutableStateOf(note?.body.orEmpty()) }
    var themeId by remember(note?.id) { mutableStateOf(note?.themeId.orEmpty()) }
    var isLocked by remember(note?.id) { mutableStateOf(note?.isLocked ?: false) }

    val effectiveAnimateThemes = settings.animateNoteThemes && NotesPlusManager.canUseAnimatedThemes(context)
    val effectiveKeyboardAnim = settings.keyboardToNoteAnimation && NotesPlusManager.canUseKeyboardAnimation(context)

    val reminderTimes = remember(note?.id) {
        mutableStateListOf<Long>().apply {
            addAll((note?.reminders.orEmpty() + listOfNotNull(note?.reminderAt?.takeIf { it > 0L })).distinct().sorted())
        }
    }
    val reminderTypes = remember(note?.id) {
        mutableStateMapOf<Long, String>().apply {
            putAll(note?.reminderTypes.orEmpty())
            (note?.reminders.orEmpty() + listOfNotNull(note?.reminderAt?.takeIf { it > 0L })).forEach {
                if (get(it).isNullOrBlank()) put(it, "Уведомление и будильник")
            }
        }
    }
    val checklistList = remember(note?.id) {
        mutableStateListOf<NoteChecklistItem>().apply { addAll(note?.checklist.orEmpty()) }
    }
    val attachedPluginIds = remember(note?.id, initialPluginIds) {
        mutableStateListOf<String>().apply {
            val base = if (note != null) note.pluginIds else initialPluginIds
            addAll(base.distinct())
        }
    }
    val enabledInstalledPlugins = remember(installedPlugins) {
        installedPlugins.filter { it.enabled }
    }
    val attachedPluginMetas = remember(attachedPluginIds.toList(), installedPlugins) {
        attachedPluginIds.mapNotNull { id -> installedPlugins.firstOrNull { it.id == id } }
    }

    val plainTextBody = remember(body) { RichTextDocument.plainText(body) }
    val bodyHasContent = remember(plainTextBody) { plainTextBody.isNotBlank() }
    val wordCount = remember(plainTextBody) {
        plainTextBody.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    var selectedAi by remember(note?.id) { mutableStateOf(normalizeAiAssistant(note?.aiAssistant ?: "Без ИИ")) }
    var aiInstruction by remember(note?.id) { mutableStateOf(note?.aiInstruction.orEmpty()) }
    val richState = remember(note?.id) { RichEditorState() }
    var showThemeHub by remember { mutableStateOf(false) }
    var showFormatBar by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }
    var previewPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var showPhotoSourceDialog by remember { mutableStateOf(false) }
    var showPluginPickerDialog by remember { mutableStateOf(false) }
    var fullscreenPluginMeta by remember { mutableStateOf<PluginMeta?>(null) }
    var showPinCreateDialog by remember { mutableStateOf(false) }
    var plusGateInfo by remember { mutableStateOf<Pair<String, String>?>(null) }

    val keyboardAnimController = remember(note?.id) { KeyboardToNoteController() }
    var titleCoords by remember(note?.id) { mutableStateOf<LayoutCoordinates?>(null) }
    var pendingTitleInsert by remember(note?.id) { mutableStateOf<Pair<Int, String>?>(null) }
    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    val hostView = LocalView.current
    SideEffect {
        val visibleRect = android.graphics.Rect()
        hostView.getWindowVisibleDisplayFrame(visibleRect)
        val rootHeight = hostView.rootView.height
        val viewImeHeight = (rootHeight - visibleRect.bottom).coerceAtLeast(0)
        keyboardAnimController.isSoftKeyboardVisible =
            imeBottomPx > 80 || (rootHeight > 0 && viewImeHeight > rootHeight * 0.15f)
    }

    val activeTheme = remember(themeId, CustomThemeStore.revision) { NoteThemes.find(themeId) }
    val defaultBg = MaterialTheme.colorScheme.background
    val defaultSurface = MaterialTheme.colorScheme.surface
    val editorTextColor = activeTheme?.textColor ?: MaterialTheme.colorScheme.onBackground
    val editorMutedColor = activeTheme?.mutedColor ?: MaterialTheme.colorScheme.onSurfaceVariant
    val editorAccentColor = activeTheme?.accentColor ?: MaterialTheme.colorScheme.primary
    val subtleSurfaceColor = when {
        activeTheme == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
        activeTheme.isDark -> Color.Black.copy(alpha = 0.36f)
        else -> Color.White.copy(alpha = 0.80f)
    }
    val subtleCardBorder = when {
        activeTheme == null -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        activeTheme.isDark -> Color.White.copy(alpha = 0.15f)
        else -> Color.Black.copy(alpha = 0.09f)
    }

    LaunchedEffect(
        activeTheme, defaultBg, defaultSurface, showThemeHub,
        settings.appBackgroundTheme, settings.headerColor, settings.accent
    ) {
        if (showThemeHub) {
            val appBg = NoteThemes.find(settings.appBackgroundTheme)
            val hubAccent = appBg?.accentColor ?: accentColor(settings.accent)
            val hubHeader = if (appBg != null) {
                mixColors(appBg.surfaceTint, hubAccent, 0.14f)
            } else {
                roleColor(settings.headerColor, mixColors(defaultSurface, hubAccent, 0.14f))
            }
            onStatusBarStyle(hubHeader, contrastColor(hubHeader) == Color.White)
        } else {
            val barColor = activeTheme?.surfaceTint ?: defaultBg
            val darkBar = activeTheme?.isDark ?: (contrastColor(defaultBg) == Color.White)
            onStatusBarStyle(barColor, darkBar)
        }
    }

    val exactAlarmSettingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        NoteReminderScheduler.rescheduleSaved(context)
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !NoteReminderScheduler.canScheduleExactly(context)) {
            runCatching { exactAlarmSettingsLauncher.launch(NoteReminderScheduler.exactAlarmSettingsIntent(context)) }
        }
    }
    fun requestReminderPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !NoteReminderScheduler.canScheduleExactly(context)) {
            runCatching { exactAlarmSettingsLauncher.launch(NoteReminderScheduler.exactAlarmSettingsIntent(context)) }
        }
    }
    val photoPaths = remember(note?.id) { mutableStateListOf<String>().apply { addAll(note?.photoPaths.orEmpty()) } }
    val attachmentPaths = remember(note?.id) { mutableStateListOf<String>().apply { addAll(note?.attachmentPaths.orEmpty()) } }
    val photoIds = remember(note?.id) {
        mutableStateListOf<String>().apply {
            val existing = note?.photoIds.orEmpty()
            val count = note?.photoPaths?.size ?: 0
            for (i in 0 until count) add(existing.getOrNull(i).orEmpty())
        }
    }
    val attachmentIds = remember(note?.id) {
        mutableStateListOf<String>().apply {
            val existing = note?.attachmentIds.orEmpty()
            val count = note?.attachmentPaths?.size ?: 0
            for (i in 0 until count) add(existing.getOrNull(i).orEmpty())
        }
    }
    val tableList = remember(note?.id) { mutableStateListOf<NoteTable>().apply { addAll(note?.tables.orEmpty()) } }
    var showTableSizeDialog by remember { mutableStateOf(false) }
    val history = remember(note?.id) { mutableStateListOf(DraftSnapshot(title, body)) }
    var historyIndex by remember(note?.id) { mutableStateOf(0) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showInsertMenu by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var appPickerRequest by remember { mutableStateOf<AppPickerRequest?>(null) }
    var shareTargetApps by remember { mutableStateOf<List<ShareTargetApp>>(emptyList()) }
    var pendingAiShare by remember { mutableStateOf<Triple<String, String, List<File>>?>(null) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var showAttachNoteDialog by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var showReminderPicker by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    var historyJob by remember(note?.id) { mutableStateOf<Job?>(null) }
    fun record(nextTitle: String = title, nextBody: String = body) {
        historyJob?.cancel()
        historyJob = mediaScope.launch {
            delay(450)
            val snapshot = DraftSnapshot(nextTitle, nextBody)
            if (history.getOrNull(historyIndex) == snapshot) return@launch
            while (history.lastIndex > historyIndex) history.removeAt(history.lastIndex)
            history.add(snapshot)
            if (history.size > 50) history.removeAt(0) else historyIndex++
            if (historyIndex >= history.size) historyIndex = history.lastIndex
        }
    }

    val draftId = remember(note?.id) { note?.id ?: UUID.randomUUID().toString() }
    var lastSavedSnapshot by remember(note?.id) { mutableStateOf(note) }
    val otherLockedCount = remember(allNotes, draftId) {
        allNotes.count { !it.isDeleted && it.id != draftId && it.isLocked }
    }

    fun currentDraft(): Note {
        val now = System.currentTimeMillis()
        return Note(
            id = draftId,
            category = category,
            title = title.trim(),
            body = body,
            reminderAt = reminderTimes.firstOrNull() ?: 0L,
            reminders = reminderTimes.toList(),
            reminderTypes = reminderTypes.toMap(),
            updatedAt = now,
            createdAt = lastSavedSnapshot?.createdAt ?: note?.createdAt ?: now,
            isFavorite = lastSavedSnapshot?.isFavorite ?: note?.isFavorite ?: false,
            isDeleted = lastSavedSnapshot?.isDeleted ?: note?.isDeleted ?: false,
            isLocked = isLocked,
            photoPaths = photoPaths.toList(),
            attachmentPaths = attachmentPaths.toList(),
            photoIds = photoIds.toList(),
            attachmentIds = attachmentIds.toList(),
            tables = tableList.toList(),
            checklist = checklistList.toList(),
            pluginIds = attachedPluginIds.toList(),
            aiAssistant = selectedAi,
            aiInstruction = aiInstruction.trim(),
            themeId = themeId
        )
    }

    fun commitAutoSave() {
        val saved = currentDraft()
        lastSavedSnapshot = saved
        onAutoSave(saved)
    }

    fun toggleNoteLock() {
        if (isLocked) {
            isLocked = false
            Toast.makeText(context, "Защита ПИН-кодом снята", Toast.LENGTH_SHORT).show()
            if (settings.autoSave) commitAutoSave()
            return
        }
        if (!NotesPlusManager.canLockMoreNotes(context, otherLockedCount)) {
            plusGateInfo = "Безлимит ПИН-заметок" to
                    "В бесплатной версии можно защитить ПИН-кодом до ${NotesPlusConfig.FREE_LOCKED_NOTES_LIMIT} заметок. В «Заметки +» можно закрывать под замок сколько угодно заметок."
            return
        }
        if (settings.notesPinCode.length != 4) {
            showPinCreateDialog = true
        } else {
            isLocked = true
            val left = NotesPlusManager.remainingFreeLockedSlots(context, otherLockedCount + 1)
            val msg = if (isPlus) {
                "Заметка защищена ПИН-кодом"
            } else {
                "Заметка защищена (осталось бесплатных замков: $left)"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            if (settings.autoSave) commitAutoSave()
        }
    }

    fun setTitle(value: String) {
        title = value
        record(nextTitle = value)
    }

    fun setBody(value: String) {
        body = value
        record(nextBody = value)
    }

    fun insertIntoBody(value: String) {
        val plain = RichTextDocument.plainText(body)
        val prefix = if (plain.isBlank()) "" else if (plain.endsWith("\n")) "" else "\n"
        setBody(RichTextDocument.appendText(body, prefix + value))
    }

    val canSave = title.isNotBlank() || bodyHasContent || reminderTimes.isNotEmpty() ||
            photoPaths.isNotEmpty() || attachmentPaths.isNotEmpty() ||
            tableList.isNotEmpty() || checklistList.isNotEmpty() ||
            attachedPluginIds.isNotEmpty() || aiInstruction.isNotBlank() || isLocked

    LaunchedEffect(
        title, body, themeId, isLocked, selectedAi, aiInstruction,
        reminderTimes.size, tableList.size, checklistList.toList(),
        attachedPluginIds.toList(), photoPaths.size, attachmentPaths.size,
        settings.autoSave
    ) {
        if (settings.autoSave && (canSave || lastSavedSnapshot != null)) {
            delay(550)
            commitAutoSave()
        }
    }

    fun saveDraft() {
        historyJob?.cancel()
        val saved = currentDraft()
        lastSavedSnapshot = saved
        onSave(saved)
    }

    fun sendToAi(assistant: String) {
        if (assistant == "Без ИИ") return
        mediaScope.launch {
            runCatching {
                val photoFiles = photoPaths.map(::File).filter { it.isFile }
                val prompt = buildAiPrompt(
                    title = title.trim(),
                    body = plainTextBody,
                    tables = tableList.toList(),
                    instruction = aiInstruction,
                    checklist = checklistList.toList(),
                    tablesAttachedAsFile = false
                )
                // Всегда дублируем в буфер обмена — при передаче с фото многие приложения отбрасывают EXTRA_TEXT
                copyToClipboard(context, "Запрос для $assistant", prompt)
                if (settings.aiTransfer == "Копировать запрос") {
                    Toast.makeText(context, "Запрос для $assistant скопирован", Toast.LENGTH_SHORT).show()
                } else {
                    val launched = openAiAppDirectly(
                        context = context,
                        assistant = assistant,
                        prompt = prompt,
                        title = title.trim(),
                        attachments = photoFiles
                    )
                    if (!launched) {
                        pendingAiShare = Triple(assistant, prompt, photoFiles)
                    } else if (photoFiles.isNotEmpty()) {
                        Toast.makeText(context, "Текст также скопирован в буфер", Toast.LENGTH_SHORT).show()
                    }
                }
            }.onFailure {
                Toast.makeText(context, "Не удалось открыть $assistant — текст скопирован", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openAppPickerForExport(format: NoteExportFormat) {
        mediaScope.launch {
            shareTargetApps = queryShareTargetApps(context, format.mimeType)
            appPickerRequest = AppPickerRequest.ExportFile(format)
        }
    }

    fun openAppPickerForAi(assistant: String, prompt: String, attachments: List<File>) {
        mediaScope.launch {
            val mime = if (attachments.isEmpty()) "text/plain" else "image/*"
            shareTargetApps = queryShareTargetApps(context, mime, multipleAttachments = attachments.size > 1)
            appPickerRequest = AppPickerRequest.AiPrompt(assistant, prompt, attachments)
        }
    }

    fun openAppPickerForPhoto(path: String) {
        mediaScope.launch {
            shareTargetApps = queryShareTargetApps(context, "image/*")
            appPickerRequest = AppPickerRequest.PhotoFile(path)
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val recognized = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!recognized.isNullOrBlank()) insertIntoBody(recognized.trim())
        }
    }
    fun launchSpeech() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (settings.voiceLanguage == "Системный") Locale.getDefault().toLanguageTag() else "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Продиктуйте текст заметки")
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            message = "На телефоне не найдено приложение для распознавания речи. Можно использовать микрофон клавиатуры."
        }
    }
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) mediaScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { copyUriToPrivateFile(context, uri, "note_photos") } }
            val copied = result.getOrNull()
            if (copied != null) {
                photoPaths.add(copied.absolutePath)
                photoIds.add("")
                commitAutoSave()
                flushNotesWrites()
            } else {
                val detail = result.exceptionOrNull()?.localizedMessage?.takeIf { it.isNotBlank() }?.take(140)
                message = if (detail == null) "Не удалось добавить фотографию." else "Не удалось прочитать фотографию: $detail"
            }
        }
    }
    val imageDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) mediaScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { copyUriToPrivateFile(context, uri, "note_photos") } }
            val copied = result.getOrNull()
            if (copied != null) {
                photoPaths.add(copied.absolutePath)
                photoIds.add("")
                commitAutoSave()
                flushNotesWrites()
            } else {
                message = "Не удалось добавить выбранное изображение."
            }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val temp = pendingCameraFile
        pendingCameraFile = null
        if (success && temp != null && temp.isFile) {
            mediaScope.launch {
                val saved = withContext(Dispatchers.IO) { runCatching { persistCameraTempFile(context, temp) }.getOrNull() }
                if (saved != null) {
                    photoPaths.add(saved.absolutePath)
                    photoIds.add("")
                    commitAutoSave()
                    flushNotesWrites()
                } else {
                    message = "Не удалось сохранить снимок с камеры."
                }
            }
        } else {
            runCatching { temp?.delete() }
        }
    }
    fun startCameraCapture() {
        runCatching {
            val (tempFile, uri) = createTempCameraFile(context)
            pendingCameraFile = tempFile
            cameraLauncher.launch(uri)
        }.onFailure {
            pendingCameraFile = null
            message = "Камера недоступна или нет разрешения на камеру."
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCameraCapture() else message = "Для снимка нужно разрешение на камеру."
    }
    fun launchCameraWithSafeCheck() {
        val declaresCameraPermission = runCatching {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            }
            pkgInfo.requestedPermissions?.contains(Manifest.permission.CAMERA) == true
        }.getOrDefault(false)

        if (declaresCameraPermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
        ) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        } else {
            startCameraCapture()
        }
    }

    val documentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) mediaScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { copyUriToPrivateFile(context, uri, "note_files") } }
            val copied = result.getOrNull()
            if (copied != null) {
                attachmentPaths.add(copied.absolutePath)
                attachmentIds.add("")
                commitAutoSave()
                flushNotesWrites()
            } else {
                val detail = result.exceptionOrNull()?.localizedMessage?.takeIf { it.isNotBlank() }?.take(140)
                message = if (detail == null) "Не удалось добавить вложение." else "Не удалось прочитать файл: $detail"
            }
        }
    }

    fun hasUnsavedChanges(): Boolean {
        val baseline = lastSavedSnapshot
        if (title.trim() != baseline?.title.orEmpty() || RichTextDocument.canonical(body) != RichTextDocument.canonical(baseline?.body.orEmpty())) return true
        if (themeId != baseline?.themeId.orEmpty()) return true
        if (isLocked != (baseline?.isLocked ?: false)) return true
        val baseReminders = (baseline?.reminders.orEmpty() + listOfNotNull(baseline?.reminderAt?.takeIf { it > 0L })).distinct().sorted()
        if (reminderTimes.toList() != baseReminders || reminderTypes.toMap() != baseline?.reminderTypes.orEmpty()) return true
        val baseAi = normalizeAiAssistant(baseline?.aiAssistant ?: "Без ИИ")
        if (selectedAi != baseAi || aiInstruction.trim() != baseline?.aiInstruction.orEmpty()) return true
        if (photoPaths.toList() != baseline?.photoPaths.orEmpty() || attachmentPaths.toList() != baseline?.attachmentPaths.orEmpty()) return true
        if (tableList.toList() != baseline?.tables.orEmpty()) return true
        if (checklistList.toList() != baseline?.checklist.orEmpty()) return true
        if (attachedPluginIds.toList() != baseline?.pluginIds.orEmpty()) return true
        return false
    }

    fun requestExit() {
        if (showThemeHub) {
            showThemeHub = false
            return
        }
        if (fullscreenPluginMeta != null) {
            fullscreenPluginMeta = null
            return
        }
        if (showAiSheet) {
            showAiSheet = false
            return
        }
        if (settings.autoSave) {
            historyJob?.cancel()
            if (canSave || lastSavedSnapshot != null) saveDraft() else onClose()
            return
        }
        if (!hasUnsavedChanges()) onClose() else showExitDialog = true
    }
    BackHandler { requestExit() }

    val topActionBg = when {
        activeTheme == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        activeTheme.isDark -> Color.Black.copy(alpha = 0.34f)
        else -> Color.White.copy(alpha = 0.80f)
    }
    val topActionBorder = when {
        activeTheme == null -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        activeTheme.isDark -> Color.White.copy(alpha = 0.16f)
        else -> Color.Black.copy(alpha = 0.09f)
    }
    val saveBtnColor by animateColorAsState(
        targetValue = if (canSave) editorAccentColor else topActionBg,
        animationSpec = tween(240, easing = SmoothEaseOut),
        label = "editor-save-bg"
    )
    val saveBtnScale by animateFloatAsState(
        targetValue = if (canSave) 1.02f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "editor-save-scale"
    )

    val customTableHex = if (settings.appBackgroundTheme.isBlank()) settings.tableColor else ""
    val hasUndoOrRedo = historyIndex > 0 || historyIndex < history.lastIndex

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                keyboardAnimController.updateOverlayCoordinates(coords)
            }
    ) {
        NoteThemeCanvas(
            themeId = themeId,
            modifier = Modifier.matchParentSize(),
            animated = effectiveAnimateThemes
        )
        if (activeTheme != null) {
            val isCustomTheme = activeTheme.id.startsWith("custom:")
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                activeTheme.surfaceTint.copy(
                                    alpha = when {
                                        isCustomTheme && activeTheme.isDark -> 0.50f
                                        isCustomTheme -> 0.56f
                                        activeTheme.isDark -> 0.34f
                                        else -> 0.36f
                                    }
                                ),
                                activeTheme.surfaceTint.copy(
                                    alpha = when {
                                        isCustomTheme -> 0.42f
                                        activeTheme.isDark -> 0.26f
                                        else -> 0.30f
                                    }
                                ),
                                activeTheme.surfaceTint.copy(
                                    alpha = when {
                                        isCustomTheme -> 0.36f
                                        activeTheme.isDark -> 0.18f
                                        else -> 0.20f
                                    }
                                )
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = topActionBg,
                    border = BorderStroke(1.dp, topActionBorder),
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable { requestExit() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = editorTextColor, modifier = Modifier.size(19.dp))
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnimatedVisibility(
                        visible = hasUndoOrRedo,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f),
                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.9f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = topActionBg,
                            border = BorderStroke(1.dp, topActionBorder)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        historyJob?.cancel()
                                        val current = DraftSnapshot(title, body)
                                        if (history.getOrNull(historyIndex) != current) {
                                            while (history.lastIndex > historyIndex) history.removeAt(history.lastIndex)
                                            history.add(current)
                                            historyIndex = history.lastIndex
                                        }
                                        if (historyIndex > 0) {
                                            historyIndex--
                                            val snapshot = history[historyIndex]
                                            title = snapshot.title
                                            body = snapshot.body
                                        }
                                    },
                                    enabled = historyIndex > 0,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    NoteVectorIcon(
                                        "undo",
                                        color = if (historyIndex > 0) editorTextColor else editorMutedColor.copy(alpha = 0.35f),
                                        size = 16.dp
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (historyIndex < history.lastIndex) {
                                            historyIndex++
                                            val snapshot = history[historyIndex]
                                            title = snapshot.title
                                            body = snapshot.body
                                        }
                                    },
                                    enabled = historyIndex < history.lastIndex,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    NoteVectorIcon(
                                        "redo",
                                        color = if (historyIndex < history.lastIndex) editorTextColor else editorMutedColor.copy(alpha = 0.35f),
                                        size = 16.dp
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (isLocked) NotesPlusGold.copy(alpha = 0.25f) else topActionBg,
                        border = BorderStroke(1.dp, if (isLocked) NotesPlusGold else topActionBorder),
                        modifier = Modifier.size(36.dp).clip(CircleShape).clickable { toggleNoteLock() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = if (isLocked) "Снять ПИН-замок" else "Защитить ПИН-кодом",
                                tint = if (isLocked) NotesPlusGold else editorTextColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (themeId.isNotBlank()) editorAccentColor.copy(alpha = 0.22f) else topActionBg,
                        border = BorderStroke(1.dp, if (themeId.isNotBlank()) editorAccentColor else topActionBorder),
                        modifier = Modifier.size(36.dp).clip(CircleShape).clickable { showThemeHub = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ThemeShirtIcon(color = if (themeId.isNotBlank()) editorAccentColor else editorTextColor)
                        }
                    }

                    val shareEnabled = title.isNotBlank() || bodyHasContent || checklistList.isNotEmpty() || tableList.isNotEmpty() || photoPaths.isNotEmpty() || attachmentPaths.isNotEmpty()
                    Surface(
                        shape = CircleShape,
                        color = topActionBg,
                        border = BorderStroke(1.dp, topActionBorder),
                        modifier = Modifier.size(36.dp).clip(CircleShape).clickable(enabled = shareEnabled) { showShareDialog = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            NoteVectorIcon(
                                "share",
                                color = if (shareEnabled) editorTextColor else editorMutedColor.copy(alpha = 0.35f),
                                size = 17.dp
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = saveBtnColor,
                        border = BorderStroke(1.dp, if (canSave) editorAccentColor else topActionBorder),
                        modifier = Modifier
                            .height(36.dp)
                            .graphicsLayer { scaleX = saveBtnScale; scaleY = saveBtnScale }
                            .clip(RoundedCornerShape(13.dp))
                            .clickable(enabled = canSave) { saveDraft() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = "Сохранить",
                                tint = if (canSave) contrastColor(editorAccentColor) else editorMutedColor.copy(alpha = 0.35f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "Готово",
                                color = if (canSave) contrastColor(editorAccentColor) else editorMutedColor.copy(alpha = 0.35f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = editorAccentColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, editorAccentColor.copy(alpha = 0.25f))
                    ) {
                        Text(
                            category,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            color = editorAccentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    AnimatedVisibility(
                        visible = isLocked,
                        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(180)),
                        exit = scaleOut(tween(150)) + fadeOut(tween(150))
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NotesPlusGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = NotesPlusGold, modifier = Modifier.size(11.dp))
                                Text(
                                    "ПИН",
                                    color = NotesPlusGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = "${formatDate(note?.updatedAt ?: System.currentTimeMillis())} · $wordCount сл. · ${plainTextBody.length} симв.",
                        color = editorMutedColor.copy(alpha = 0.90f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                BasicTextField(
                    value = title,
                    onValueChange = { next ->
                        if (effectiveKeyboardAnim) {
                            detectInsertedRun(title, next)?.let { pendingTitleInsert = it }
                        }
                        setTitle(next)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { titleCoords = it },
                    textStyle = TextStyle(
                        color = editorTextColor,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 32.sp
                    ),
                    singleLine = false,
                    maxLines = 3,
                    cursorBrush = SolidColor(editorAccentColor),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    onTextLayout = { result ->
                        val pending = pendingTitleInsert
                        if (pending != null && effectiveKeyboardAnim) {
                            pendingTitleInsert = null
                            val (insIdx, added) = pending
                            val coords = titleCoords
                            if (coords != null && coords.isAttached && result.layoutInput.text.isNotEmpty()) {
                                val targetIdx = (insIdx + added.length - 1)
                                    .coerceIn(0, result.layoutInput.text.length - 1)
                                val box = result.getBoundingBox(targetIdx)
                                val posInWindow = coords.localToWindow(Offset(box.center.x, box.center.y))
                                keyboardAnimController.emitText(
                                    inserted = added,
                                    targetInWindow = posInWindow,
                                    accentColor = editorAccentColor,
                                    textColor = editorTextColor
                                )
                            }
                        }
                    },
                    decorationBox = { innerTextField ->
                        Box {
                            if (title.isEmpty()) {
                                Text(
                                    "Заголовок",
                                    color = editorMutedColor.copy(alpha = 0.50f),
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                RichTextField(
                    value = body,
                    onValueChange = { setBody(it) },
                    label = "",
                    editorHeight = if (attachedPluginMetas.isNotEmpty() || checklistList.isNotEmpty()) 170.dp else 290.dp,
                    seamless = true,
                    state = richState,
                    textColor = editorTextColor,
                    hintColor = editorMutedColor.copy(alpha = 0.52f),
                    onCharacterTyped = if (effectiveKeyboardAnim) {
                        { inserted, targetInWindow ->
                            keyboardAnimController.emitText(
                                inserted = inserted,
                                targetInWindow = targetInWindow,
                                accentColor = editorAccentColor,
                                textColor = editorTextColor
                            )
                        }
                    } else null
                )

                AnimatedVisibility(
                    visible = attachedPluginMetas.isNotEmpty(),
                    enter = expandVertically(tween(240, easing = SmoothEaseOut)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                ) {
                    EmbeddedNotePluginsPanel(
                        noteId = draftId,
                        pluginMetas = attachedPluginMetas,
                        themeId = themeId,
                        settings = settings,
                        onAddMore = { showPluginPickerDialog = true },
                        onRemovePlugin = { pid ->
                            attachedPluginIds.remove(pid)
                            if (settings.autoSave) commitAutoSave()
                        },
                        onOpenFullscreen = { meta ->
                            fullscreenPluginMeta = meta
                        }
                    )
                }

                AnimatedVisibility(
                    visible = checklistList.isNotEmpty(),
                    enter = expandVertically(tween(240, easing = SmoothEaseOut)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                ) {
                    NoteChecklistSection(
                        items = checklistList,
                        textColor = editorTextColor,
                        mutedColor = editorMutedColor,
                        accentColor = editorAccentColor,
                        cardBg = subtleSurfaceColor,
                        borderColor = subtleCardBorder
                    )
                }

                tableList.toList().forEachIndexed { tableIndex, table ->
                    NoteTableEditor(
                        table = table,
                        index = tableIndex + 1,
                        activeTheme = activeTheme,
                        customTableColorHex = customTableHex,
                        onUpdateTable = { updated ->
                            val index = tableList.indexOfFirst { it.id == table.id }
                            if (index >= 0) {
                                tableList[index] = updated
                                if (settings.autoSave) commitAutoSave()
                            }
                        },
                        onDelete = { tableList.removeAll { it.id == table.id } }
                    )
                }

                AnimatedVisibility(
                    visible = photoPaths.isNotEmpty(),
                    enter = expandVertically(tween(260, easing = SmoothEaseOut)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(190)) + fadeOut(tween(150))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Фотографии (${photoPaths.size})",
                            color = editorMutedColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            photoPaths.toList().forEachIndexed { index, path ->
                                PhotoAttachment(
                                    path = path,
                                    accentColor = editorAccentColor,
                                    onOpen = { previewPhotoIndex = index },
                                    onRemove = {
                                        if (index in photoPaths.indices) {
                                            photoPaths.removeAt(index)
                                            if (index < photoIds.size) photoIds.removeAt(index)
                                            if (settings.autoSave) commitAutoSave()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = attachmentPaths.isNotEmpty(),
                    enter = expandVertically(tween(260, easing = SmoothEaseOut)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(190)) + fadeOut(tween(150))
                ) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        attachmentPaths.toList().forEachIndexed { index, path ->
                            val file = File(path)
                            val ext = file.extension.uppercase(Locale.ROOT).ifBlank { "FILE" }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = subtleSurfaceColor,
                                border = BorderStroke(1.dp, subtleCardBorder),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = editorAccentColor.copy(alpha = 0.18f)) {
                                        Text(
                                            ext.take(5),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            color = editorAccentColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(file.name, modifier = Modifier.weight(1f), color = editorTextColor, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    TextButton(onClick = {
                                        if (index in attachmentPaths.indices) {
                                            attachmentPaths.removeAt(index)
                                            if (index < attachmentIds.size) attachmentIds.removeAt(index)
                                            if (settings.autoSave) commitAutoSave()
                                        }
                                    }) { Text("Убрать", color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = message != null) {
                    Text(message.orEmpty(), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }

                HorizontalDivider(color = editorMutedColor.copy(alpha = 0.18f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (reminderTimes.isNotEmpty()) editorAccentColor.copy(alpha = 0.16f) else subtleSurfaceColor,
                        border = BorderStroke(
                            1.dp,
                            if (reminderTimes.isNotEmpty()) editorAccentColor.copy(alpha = 0.45f) else subtleCardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showReminderPicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NoteVectorIcon("bell", editorAccentColor, size = 16.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (reminderTimes.isEmpty()) "Напоминание" else "Напоминаний: ${reminderTimes.size}",
                                    color = editorTextColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (reminderTimes.isEmpty()) "Добавить будильник"
                                    else formatReminderDate(reminderTimes.first()),
                                    color = editorMutedColor,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val aiChosen = selectedAi != "Без ИИ"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (aiChosen) editorAccentColor.copy(alpha = 0.16f) else subtleSurfaceColor,
                        border = BorderStroke(
                            1.dp,
                            if (aiChosen) editorAccentColor.copy(alpha = 0.45f) else subtleCardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showAiSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AiAssistantIcon(selectedAi, size = 18.dp, mutedTint = editorMutedColor)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (aiChosen) selectedAi else "Помощник ИИ",
                                    color = editorTextColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (aiChosen) "Открыть и отправить" else "Выбрать нейросеть",
                                    color = editorMutedColor,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = reminderTimes.isNotEmpty(),
                    enter = expandVertically(tween(200)) + fadeIn(),
                    exit = shrinkVertically(tween(160)) + fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        reminderTimes.toList().forEach { time ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = subtleSurfaceColor,
                                border = BorderStroke(1.dp, subtleCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(formatReminderDate(time), color = editorTextColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text(reminderTypes[time] ?: "Уведомление и будильник", color = editorMutedColor, fontSize = 10.sp)
                                    }
                                    IconButton(
                                        onClick = {
                                            NoteReminderScheduler.cancel(context, draftId, time)
                                            reminderTimes.remove(time)
                                            reminderTypes.remove(time)
                                            if (settings.autoSave) commitAutoSave()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Убрать", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
            }

            AnimatedVisibility(
                visible = showFormatBar,
                enter = slideInVertically(tween(280, easing = SmoothEaseOut)) { it / 2 } + expandVertically(tween(280, easing = SmoothEaseOut)) + fadeIn(tween(220)),
                exit = slideOutVertically(tween(200, easing = SmoothEaseOut)) { it / 2 } + shrinkVertically(tween(200)) + fadeOut(tween(150))
            ) {
                Surface(
                    color = if (activeTheme?.isDark == false) Color.White.copy(alpha = 0.94f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    tonalElevation = 6.dp
                ) {
                    RichFormatBar(
                        state = richState,
                        textColor = editorTextColor,
                        accentColor = editorAccentColor
                    )
                }
            }

            val bottomShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            Surface(
                shape = bottomShape,
                color = if (activeTheme == null) MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                else if (activeTheme.isDark) Color.Black.copy(alpha = 0.44f)
                else Color.White.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, editorMutedColor.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (imeBottomPx <= 80) Modifier.navigationBarsPadding() else Modifier)
                        .height(58.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val hasFormatting = showFormatBar || richState.activeFlags.isNotEmpty() ||
                            richState.activeColor != null || richState.activeSize != null ||
                            (richState.activeFont != null && richState.activeFont != "sans-serif")
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showFormatBar = !showFormatBar }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            if (hasFormatting && !showFormatBar) "Aa•" else "Aa",
                            color = if (hasFormatting) editorAccentColor else editorTextColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Текст", color = if (hasFormatting) editorAccentColor else editorMutedColor, fontSize = 10.sp)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showPhotoSourceDialog = true }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        NoteVectorIcon("photo", editorTextColor, size = 18.dp)
                        Spacer(Modifier.height(2.dp))
                        Text("Фото", color = editorMutedColor, fontSize = 10.sp)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showInsertMenu = true }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        NoteVectorIcon("plus", editorTextColor, size = 18.dp)
                        Spacer(Modifier.height(2.dp))
                        Text("Вставить", color = editorMutedColor, fontSize = 10.sp)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { launchSpeech() }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        NoteVectorIcon("mic", editorTextColor, size = 18.dp)
                        Spacer(Modifier.height(2.dp))
                        Text("Голос", color = editorMutedColor, fontSize = 10.sp)
                    }
                }
            }
        }

        if (effectiveKeyboardAnim) {
            KeyboardToNoteOverlay(
                controller = keyboardAnimController,
                modifier = Modifier.matchParentSize().zIndex(10f)
            )
        }

        fullscreenPluginMeta?.let { meta ->
            Box(Modifier.fillMaxSize().zIndex(20f)) {
                PluginHostScreen(
                    meta = meta,
                    settings = settings,
                    storageKey = notePluginStorageKey(meta.id, draftId),
                    onOpenPlus = onOpenPlus,
                    onClose = { fullscreenPluginMeta = null }
                )
            }
        }

        if (showThemeHub) {
            Box(Modifier.fillMaxSize().zIndex(25f)) {
                ThemeHubScreen(
                    currentThemeId = themeId,
                    target = ThemeHubTarget.NOTE,
                    settings = settings,
                    previewNote = currentDraft(),
                    notes = allNotes,
                    onSettingsChange = onSettingsChange,
                    onSelectTheme = { chosen ->
                        themeId = chosen
                        if (settings.autoSave) commitAutoSave()
                    },
                    onOpenPlus = {
                        showThemeHub = false
                        onOpenPlus()
                    },
                    onBack = { showThemeHub = false }
                )
            }
        }
    }

    if (showAiSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAiSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AiAssistantIcon(selectedAi, size = 22.dp, mutedTint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Помощник ИИ", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(
                                buildString {
                                    append("Передаётся: текст")
                                    if (checklistList.isNotEmpty()) append(", списки (${checklistList.size})")
                                    if (tableList.isNotEmpty()) append(", таблицы (${tableList.size})")
                                    if (photoPaths.isNotEmpty()) append(", фото (${photoPaths.size})")
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { showAiSheet = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Закрыть")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableAiAssistants.forEach { option ->
                        val isSelected = selectedAi == option
                        val chipColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            animationSpec = tween(180),
                            label = "sheet-ai-chip"
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = chipColor,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { selectedAi = option }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AiAssistantIcon(option, size = 16.dp, mutedTint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    option,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                if (selectedAi == "Без ИИ") {
                    Text(
                        "Выберите помощника выше, чтобы задать инструкцию и передать содержимое заметки.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Исправь ошибки", "Сделай короче", "Составь список", "Улучши стиль").forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                                    aiInstruction = if (aiInstruction.isBlank()) preset else "${aiInstruction.trim()}. $preset"
                                }
                            ) {
                                Text(
                                    preset,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = aiInstruction,
                        onValueChange = { aiInstruction = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Инструкция для $selectedAi") },
                        placeholder = { Text("Например: исправь ошибки и сохрани стиль") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp)
                    )

                    Button(
                        onClick = {
                            val target = selectedAi
                            showAiSheet = false
                            sendToAi(target)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = contrastColor(MaterialTheme.colorScheme.primary)
                        )
                    ) {
                        AiAssistantIcon(selectedAi, size = 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (settings.aiTransfer == "Копировать запрос") "Скопировать запрос для $selectedAi"
                            else "Отправить в $selectedAi",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showPinCreateDialog) {
        val slotsAfter = NotesPlusManager.remainingFreeLockedSlots(context, otherLockedCount + 1)
        CustomPinDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            isCreateMode = true,
            title = "Создать ПИН-код",
            subtitle = if (isPlus) "Один ПИН-код для всех защищённых заметок"
            else "Бесплатно доступно до ${NotesPlusConfig.FREE_LOCKED_NOTES_LIMIT} заметок под ПИН-кодом",
            onDismiss = { showPinCreateDialog = false },
            onSuccess = { enteredPin ->
                onSettingsChange(settings.copy(notesPinCode = enteredPin))
                isLocked = true
                showPinCreateDialog = false
                val msg = if (isPlus) {
                    "ПИН-код задан и заметка защищена"
                } else {
                    "ПИН-код задан (осталось бесплатных замков: $slotsAfter)"
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                if (settings.autoSave) commitAutoSave()
            }
        )
    }

    plusGateInfo?.let { (featName, featDesc) ->
        NotesPlusGateDialog(
            featureName = featName,
            featureDescription = featDesc,
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            onOpenPlusScreen = {
                plusGateInfo = null
                onOpenPlus()
            },
            onDismiss = { plusGateInfo = null }
        )
    }

    if (showPhotoSourceDialog) {
        val recentNotePhotos = remember(allNotes, photoPaths.toList()) {
            val currentSet = photoPaths.toSet()
            allNotes.asSequence()
                .filter { !it.isDeleted }
                .flatMap { it.photoPaths.asSequence() }
                .filter { it !in currentSet && File(it).isFile }
                .distinct()
                .take(12)
                .toList()
        }
        CustomPhotoSourceDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            recentNotePhotos = recentNotePhotos,
            onDismiss = { showPhotoSourceDialog = false },
            onTakeCameraPhoto = {
                showPhotoSourceDialog = false
                launchCameraWithSafeCheck()
            },
            onPickFromGallery = {
                showPhotoSourceDialog = false
                photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onPickFromFiles = {
                showPhotoSourceDialog = false
                imageDocumentLauncher.launch(arrayOf("image/*"))
            },
            onSelectExistingPhoto = { existingPath ->
                showPhotoSourceDialog = false
                mediaScope.launch {
                    val copied = withContext(Dispatchers.IO) {
                        runCatching {
                            val src = File(existingPath)
                            val folder = File(context.filesDir, "note_photos").apply { mkdirs() }
                            val ext = src.extension.ifBlank { "jpg" }
                            val dest = File(folder, "${UUID.randomUUID()}.$ext")
                            FileInputStream(src).use { input -> FileOutputStream(dest).use { output -> input.copyTo(output) } }
                            dest
                        }.getOrNull()
                    }
                    if (copied != null) {
                        photoPaths.add(copied.absolutePath)
                        photoIds.add("")
                        commitAutoSave()
                        flushNotesWrites()
                    }
                }
            }
        )
    }

    previewPhotoIndex?.let { startIndex ->
        CustomPhotoViewerDialog(
            themeId = themeId,
            photoPaths = photoPaths.toList(),
            initialIndex = startIndex,
            onDismiss = { previewPhotoIndex = null },
            onSaveToGallery = { path ->
                mediaScope.launch {
                    runCatching { savePhotoFileToDownloads(context, path) }
                        .onSuccess { savedLabel ->
                            Toast.makeText(context, "Сохранено в $savedLabel", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "Не удалось сохранить: ${err.message ?: "ошибка"}", Toast.LENGTH_LONG).show()
                        }
                }
            },
            onSharePhoto = { path ->
                openAppPickerForPhoto(path)
            },
            onDeletePhoto = { idx ->
                if (idx in photoPaths.indices) {
                    photoPaths.removeAt(idx)
                    if (idx < photoIds.size) photoIds.removeAt(idx)
                    if (settings.autoSave) commitAutoSave()
                }
            }
        )
    }

    if (showPluginPickerDialog) {
        CustomSelectNotePluginsDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            availablePlugins = enabledInstalledPlugins,
            initialSelectedIds = attachedPluginIds.toList(),
            initialRememberChoice = settings.rememberNotePlugins,
            onDismiss = { showPluginPickerDialog = false },
            onConfirm = { chosenIds, rememberChoice ->
                attachedPluginIds.clear()
                attachedPluginIds.addAll(chosenIds)
                onSettingsChange(
                    settings.copy(
                        rememberNotePlugins = rememberChoice,
                        defaultNotePlugins = if (rememberChoice) chosenIds else emptyList()
                    )
                )
                if (settings.autoSave) commitAutoSave()
                showPluginPickerDialog = false
            }
        )
    }

    if (showShareDialog) {
        val draft = currentDraft()
        CustomShareExportDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            noteTitle = draft.title,
            onDismiss = { showShareDialog = false },
            onSendToApp = { format ->
                showShareDialog = false
                openAppPickerForExport(format)
            },
            onSaveToDownloads = { format ->
                showShareDialog = false
                mediaScope.launch {
                    runCatching { saveNoteExportToDownloads(context, draft, format) }
                        .onSuccess { savedLabel ->
                            Toast.makeText(context, "Сохранено: $savedLabel", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "Не удалось сохранить: ${err.message ?: "ошибка"}", Toast.LENGTH_LONG).show()
                        }
                }
            },
            onCopyContent = { format ->
                showShareDialog = false
                val text = when (format) {
                    NoteExportFormat.MARKDOWN -> buildNoteMarkdownContent(draft)
                    NoteExportFormat.XML -> buildNoteXmlContent(draft)
                    else -> buildNoteTextContent(draft)
                }
                copyToClipboard(context, draft.title.ifBlank { "Заметка" }, text)
                Toast.makeText(context, "Содержимое скопировано", Toast.LENGTH_SHORT).show()
            }
        )
    }

    appPickerRequest?.let { req ->
        val draft = currentDraft()
        val dialogTitle = when (req) {
            is AppPickerRequest.ExportFile -> "Отправить как .${req.format.ext.uppercase()}"
            is AppPickerRequest.AiPrompt -> "Отправить в ИИ (${req.assistant})"
            is AppPickerRequest.PhotoFile -> "Отправить фото"
        }
        val dialogSubtitle = when (req) {
            is AppPickerRequest.ExportFile -> draft.title.ifBlank { "Без названия" }
            is AppPickerRequest.AiPrompt -> {
                if (req.attachments.isNotEmpty()) "Текст + фото: ${req.attachments.size}"
                else "Выберите приложение для отправки"
            }
            is AppPickerRequest.PhotoFile -> File(req.path).name
        }
        CustomAndroidAppPickerDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            title = dialogTitle,
            subtitle = dialogSubtitle,
            apps = shareTargetApps,
            onCopyInstead = {
                val copied = when (req) {
                    is AppPickerRequest.ExportFile -> buildNoteTextContent(draft)
                    is AppPickerRequest.AiPrompt -> buildAiPrompt(
                        title = title.trim(),
                        body = plainTextBody,
                        tables = tableList.toList(),
                        instruction = aiInstruction,
                        checklist = checklistList.toList(),
                        tablesAttachedAsFile = false
                    )
                    is AppPickerRequest.PhotoFile -> File(req.path).name
                }
                copyToClipboard(context, dialogTitle, copied)
                Toast.makeText(context, "Скопировано в буфер", Toast.LENGTH_SHORT).show()
                appPickerRequest = null
            },
            onSelectApp = { targetApp ->
                appPickerRequest = null
                when (req) {
                    is AppPickerRequest.ExportFile -> {
                        mediaScope.launch {
                            runCatching { prepareNoteExportFile(context, draft, req.format) }
                                .onSuccess { file ->
                                    launchFileShareToApp(context, file, draft.title, req.format.mimeType, targetApp)
                                }
                                .onFailure {
                                    Toast.makeText(context, "Не удалось подготовить файл", Toast.LENGTH_LONG).show()
                                }
                        }
                    }
                    is AppPickerRequest.AiPrompt -> {
                        launchAiShareToApp(context, req.prompt, draft.title, req.attachments, targetApp)
                    }
                    is AppPickerRequest.PhotoFile -> {
                        launchFileShareToApp(context, File(req.path), draft.title, "image/*", targetApp)
                    }
                }
            },
            onOpenSystemChooser = {
                val currentReq = req
                appPickerRequest = null
                when (currentReq) {
                    is AppPickerRequest.ExportFile -> {
                        mediaScope.launch {
                            runCatching { prepareNoteExportFile(context, draft, currentReq.format) }
                                .onSuccess { file ->
                                    launchSystemFileShareChooser(context, file, draft.title, currentReq.format.mimeType)
                                }
                        }
                    }
                    is AppPickerRequest.AiPrompt -> {
                        launchSystemAiShareChooser(context, currentReq.prompt, draft.title, currentReq.attachments)
                    }
                    is AppPickerRequest.PhotoFile -> {
                        launchSystemFileShareChooser(context, File(currentReq.path), draft.title, "image/*")
                    }
                }
            },
            onDismiss = { appPickerRequest = null }
        )
    }

    pendingAiShare?.let { (assistant, prompt, attachments) ->
        CustomAiShareDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            assistant = assistant,
            isAppInstalled = isAiAppInstalled(context, assistant),
            onOpenApp = {
                pendingAiShare = null
                openAiAppDirectly(context, assistant, prompt, title.trim(), attachments)
            },
            onOpenWeb = {
                pendingAiShare = null
                aiWebUrl(assistant)?.let { url ->
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }
                }
            },
            onChooseOtherApp = {
                pendingAiShare = null
                openAppPickerForAi(assistant, prompt, attachments)
            },
            onCopyPrompt = {
                pendingAiShare = null
                val fullText = buildAiPrompt(
                    title = title.trim(),
                    body = plainTextBody,
                    tables = tableList.toList(),
                    instruction = aiInstruction,
                    checklist = checklistList.toList(),
                    tablesAttachedAsFile = false
                )
                copyToClipboard(context, "Запрос для $assistant", fullText)
                Toast.makeText(context, "Запрос для $assistant скопирован", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { pendingAiShare = null }
        )
    }

    if (showReminderPicker) {
        CustomReminderDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            onDismiss = { showReminderPicker = false },
            onConfirm = { timestamp, type ->
                if (reminderTimes.none { kotlin.math.abs(it - timestamp) < 60_000L }) {
                    reminderTimes.add(timestamp)
                    reminderTimes.sort()
                    reminderTypes[timestamp] = type
                    requestReminderPermissions()
                    if (settings.autoSave && (canSave || lastSavedSnapshot != null)) commitAutoSave()
                }
                showReminderPicker = false
            }
        )
    }

    if (showExitDialog && !settings.autoSave) {
        CustomExitSaveDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            canSave = canSave,
            onStay = { showExitDialog = false },
            onDiscard = {
                showExitDialog = false
                onClose()
            },
            onSave = {
                showExitDialog = false
                if (canSave) saveDraft() else onClose()
            }
        )
    }

    if (showInsertMenu) {
        CustomInsertMenuDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            onDismiss = { showInsertMenu = false },
            onChecklist = {
                showInsertMenu = false
                checklistList.add(NoteChecklistItem(text = "", checked = false))
            },
            onPlugins = if (enabledInstalledPlugins.isNotEmpty()) {
                {
                    showInsertMenu = false
                    showPluginPickerDialog = true
                }
            } else null,
            onTable = { showInsertMenu = false; showTableSizeDialog = true },
            onLink = { showInsertMenu = false; showLinkDialog = true },
            onFile = {
                showInsertMenu = false
                documentLauncher.launch(arrayOf("*/*"))
            },
            onAttachNote = { showInsertMenu = false; showAttachNoteDialog = true }
        )
    }

    if (showTableSizeDialog) {
        CustomTableSizeDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            onDismiss = { showTableSizeDialog = false },
            onConfirm = { rows, cols ->
                tableList.add(NoteTable(cells = List(rows) { List(cols) { "" } }))
                if (settings.autoSave) commitAutoSave()
                showTableSizeDialog = false
            }
        )
    }

    if (showLinkDialog) {
        CustomLinkDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            onDismiss = { showLinkDialog = false },
            onConfirm = { label, url ->
                insertIntoBody("[$label]($url)")
                showLinkDialog = false
            }
        )
    }

    if (showAttachNoteDialog) {
        val otherNotes = allNotes.filter { it.id != note?.id && !it.isDeleted }
        CustomAttachNoteDialog(
            themeId = themeId,
            animateBackground = effectiveAnimateThemes,
            otherNotes = otherNotes,
            onDismiss = { showAttachNoteDialog = false },
            onSelect = { saved ->
                val excerpt = saved.plainBody.take(500)
                insertIntoBody("Заметка «${saved.title.ifBlank { "Без названия" }}» (${saved.category}):\n$excerpt")
                showAttachNoteDialog = false
            }
        )
    }
}

@Composable
private fun NoteChecklistSection(
    items: androidx.compose.runtime.snapshots.SnapshotStateList<NoteChecklistItem>,
    textColor: Color,
    mutedColor: Color,
    accentColor: Color,
    cardBg: Color,
    borderColor: Color
) {
    val doneCount = items.count { it.checked }
    val progress by animateFloatAsState(
        targetValue = if (items.isEmpty()) 0f else doneCount.toFloat() / items.size.toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "checklist-progress"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    EditorChecklistIcon(color = accentColor, size = 15.dp)
                    Text("Список дел", color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Surface(shape = RoundedCornerShape(9.dp), color = accentColor.copy(alpha = 0.16f)) {
                    Text(
                        "$doneCount / ${items.size}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(mutedColor.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }

            items.toList().forEachIndexed { idx, item ->
                val checkScale by animateFloatAsState(
                    targetValue = if (item.checked) 1.08f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "chk-scale-$idx"
                )
                val boxColor by animateColorAsState(
                    targetValue = if (item.checked) accentColor else Color.Transparent,
                    animationSpec = tween(180),
                    label = "chk-bg-$idx"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { scaleX = checkScale; scaleY = checkScale }
                            .clip(RoundedCornerShape(7.dp))
                            .background(boxColor)
                            .border(
                                width = 1.6.dp,
                                color = if (item.checked) accentColor else mutedColor.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(7.dp)
                            )
                            .clickable {
                                if (idx in items.indices) {
                                    items[idx] = item.copy(checked = !item.checked)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.checked) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = contrastColor(accentColor), modifier = Modifier.size(14.dp))
                        }
                    }

                    BasicTextField(
                        value = item.text,
                        onValueChange = { next ->
                            if (idx in items.indices) {
                                items[idx] = item.copy(text = next)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(
                            color = if (item.checked) mutedColor else textColor,
                            fontSize = 14.sp,
                            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        cursorBrush = SolidColor(accentColor),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = {
                                items.add(idx + 1, NoteChecklistItem())
                            }
                        ),
                        decorationBox = { inner ->
                            Box {
                                if (item.text.isEmpty()) {
                                    Text("Пункт списка…", color = mutedColor.copy(alpha = 0.5f), fontSize = 14.sp)
                                }
                                inner()
                            }
                        }
                    )

                    IconButton(
                        onClick = { if (idx in items.indices) items.removeAt(idx) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Удалить пункт", tint = mutedColor.copy(alpha = 0.6f), modifier = Modifier.size(15.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                        items.add(NoteChecklistItem())
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                        Text("Добавить пункт", color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (doneCount > 0) {
                    TextButton(onClick = { items.removeAll { it.checked } }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text("Убрать выполненные", color = mutedColor, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoAttachment(
    path: String,
    accentColor: Color,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    val bitmapState = remember(path) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(path) {
        bitmapState.value = withContext(Dispatchers.IO) { decodeThumbnail(path) }
    }
    val decodedBitmap: Bitmap? = bitmapState.value

    Box(modifier = Modifier.size(96.dp)) {
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = "Фото во вложении",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.2.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpen)
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxSize().clickable(onClick = onOpen),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF26342B),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    NoteVectorIcon("photo", Color.White.copy(alpha = 0.72f), size = 24.dp)
                }
            }
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(24.dp)
                .background(Color(0xCC101612), CircleShape)
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Убрать фото", tint = Color.White, modifier = Modifier.size(13.dp))
        }
    }
}