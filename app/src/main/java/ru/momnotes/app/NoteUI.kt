package ru.momnotes.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val ScreenEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private data class NoteListItem(val note: Note, val plainBody: String, val searchBlob: String)

private class NoteDragState {
    var origin: Offset = Offset.Zero
    var pointer: Offset = Offset.Zero
    var offset: Offset = Offset.Zero
    val pointerState = mutableStateOf(Offset.Zero)
    val offsetState = mutableStateOf(Offset.Zero)
}

@Composable
private fun PluginPuzzleIcon(color: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cell = w * 0.34f
        val gap = w * 0.10f
        val left = w * 0.11f
        val top = h * 0.11f
        drawRoundRect(color, Offset(left, top), Size(cell, cell), CornerRadius(cell * 0.28f), style = stroke)
        drawRoundRect(color, Offset(left + cell + gap, top), Size(cell, cell), CornerRadius(cell * 0.28f), style = stroke)
        drawRoundRect(color, Offset(left, top + cell + gap), Size(cell, cell), CornerRadius(cell * 0.28f), style = stroke)
        drawCircle(color, radius = cell * 0.42f, center = Offset(left + cell * 1.5f + gap, top + cell * 1.5f + gap))
    }
}

@Composable
private fun ChecklistVectorIcon(color: Color, modifier: Modifier = Modifier, size: Dp = 12.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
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

@Composable
private fun UnlockVectorIcon(color: Color, modifier: Modifier = Modifier, size: Dp = 17.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.46f),
            size = Size(w * 0.64f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.14f),
            style = stroke
        )
        val shackle = Path().apply {
            moveTo(w * 0.34f, h * 0.46f)
            lineTo(w * 0.34f, h * 0.30f)
            cubicTo(w * 0.34f, h * 0.12f, w * 0.68f, h * 0.12f, w * 0.68f, h * 0.30f)
        }
        drawPath(shackle, color = color, style = stroke)
    }
}

@Composable
private fun SortLinesIcon(color: Color, modifier: Modifier = Modifier, size: Dp = 15.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = 1.7.dp.toPx()
        drawLine(color, Offset(w * 0.14f, h * 0.26f), Offset(w * 0.86f, h * 0.26f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.24f, h * 0.50f), Offset(w * 0.76f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.36f, h * 0.74f), Offset(w * 0.64f, h * 0.74f), sw, StrokeCap.Round)
    }
}

@Composable
private fun MoveArrowIcon(color: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p = Path().apply {
            moveTo(w * 0.22f, h * 0.78f)
            lineTo(w * 0.78f, h * 0.22f)
            moveTo(w * 0.40f, h * 0.22f)
            lineTo(w * 0.78f, h * 0.22f)
            lineTo(w * 0.78f, h * 0.60f)
        }
        drawPath(p, color = color, style = stroke)
    }
}

@Composable
private fun ChevronRightIcon(color: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.34f, h * 0.20f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.34f, h * 0.80f)
        }
        drawPath(p, color = color, style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
internal fun NotesRoot() {
    val context = LocalContext.current
    CustomThemeStore.ensureLoaded(context)

    val prefs = remember { context.getSharedPreferences("mom_notes", Context.MODE_PRIVATE) }
    var settings by remember { mutableStateOf(readAppSettings(context)) }
    var showStartupAnimation by remember { mutableStateOf(settings.showStartupAnimation) }
    var systemBarOverride by remember { mutableStateOf<Pair<Color, Boolean>?>(null) }

    LaunchedEffect(Unit) {
        NotesPlusManager.ensureLoaded(context)
    }

    val startupColor = remember(settings.iconBackground, settings.accent) {
        themeColorChoices.firstOrNull { it.first == settings.iconBackground }?.second?.let(::parseHexColor)
            ?: accentColor(settings.accent)
    }
    var showWelcome by remember {
        val alreadyDone = prefs.getBoolean("welcome_done", false) ||
                prefs.all.any { (k, v) -> k.startsWith("welcome_done_") && v == true }
        mutableStateOf(!alreadyDone)
    }
    var showFeatureTour by remember { mutableStateOf(!isFeatureTourDone(context)) }
    val bgTheme = remember(settings.appBackgroundTheme, CustomThemeStore.revision) {
        NoteThemes.find(settings.appBackgroundTheme)
    }
    val isDark = bgTheme?.isDark ?: when (settings.theme) {
        "Светлая" -> false
        "Системная" -> isSystemInDarkTheme()
        else -> true
    }

    Box(Modifier.fillMaxSize()) {
        NotesTheme(settings) {
            val accent = bgTheme?.accentColor ?: accentColor(settings.accent)
            val defaultHeader = if (bgTheme != null) {
                mixColors(bgTheme.surfaceTint, accent, 0.14f)
            } else {
                roleColor(
                    settings.headerColor,
                    mixColors(MaterialTheme.colorScheme.surface, accent, 0.14f)
                )
            }
            val effectiveStatusColor = when {
                showStartupAnimation -> StartupAnimationBackground
                systemBarOverride != null -> systemBarOverride!!.first
                else -> defaultHeader
            }
            val lightStatusIcons = when {
                showStartupAnimation -> false
                systemBarOverride != null -> !systemBarOverride!!.second
                else -> contrastColor(effectiveStatusColor) != Color.White
            }
            SideEffect {
                (context as? Activity)?.window?.let { window ->
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT
                    var flags = window.decorView.systemUiVisibility
                    flags = if (lightStatusIcons) flags or android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                    else flags and android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
                    flags = if (!isDark) flags or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                    else flags and android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
                    window.decorView.systemUiVisibility = flags
                }
            }

            val effectiveTourAnim = settings.animateNoteThemes && NotesPlusManager.canUseAnimatedThemes(context)
            when {
                showStartupAnimation && (showWelcome || showFeatureTour) ->
                    Box(Modifier.fillMaxSize().background(StartupAnimationBackground))
                showWelcome -> WelcomeSetupFlow(
                    settings = settings,
                    onSettingsChange = { changed ->
                        settings = changed
                        writeAppSettings(context, changed)
                    },
                    onFinish = {
                        prefs.edit().putBoolean("welcome_done", true).apply()
                        showWelcome = false
                    }
                )
                showFeatureTour -> FeatureTourScreen(
                    animateEffects = effectiveTourAnim,
                    onFinish = {
                        setFeatureTourDone(context, true)
                        showFeatureTour = false
                    }
                )
                else -> NotesApp(
                    settings = settings,
                    onSettingsChange = { changed ->
                        settings = changed
                        writeAppSettings(context, changed)
                    },
                    onStartTour = { showFeatureTour = true },
                    onStatusBarOverride = { systemBarOverride = it }
                )
            }
        }
        if (!showStartupAnimation) {
            NotesPlusCelebrationHost()
        }
        if (showStartupAnimation) {
            StartupAnimation(
                accent = startupColor,
                appTheme = bgTheme,
                onFinished = { showStartupAnimation = false }
            )
        }
    }
}

@Composable
private fun NotesTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val bgTheme = remember(settings.appBackgroundTheme, CustomThemeStore.revision) {
        NoteThemes.find(settings.appBackgroundTheme)
    }
    val dark = bgTheme?.isDark ?: when (settings.theme) {
        "Светлая" -> false
        "Системная" -> isSystemInDarkTheme()
        else -> true
    }
    val accent = bgTheme?.accentColor ?: accentColor(settings.accent)
    val colors = if (bgTheme != null) {
        if (bgTheme.isDark) {
            val surface = mixColors(bgTheme.surfaceTint, Color.White, 0.08f)
            val surfaceVariant = mixColors(bgTheme.surfaceTint, Color.White, 0.14f)
            darkColorScheme(
                primary = accent,
                onPrimary = contrastColor(accent),
                secondary = mixColors(accent, Color.White, 0.25f),
                background = bgTheme.surfaceTint,
                onBackground = bgTheme.textColor,
                surface = surface,
                onSurface = bgTheme.textColor,
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = bgTheme.mutedColor,
                outline = accent.copy(alpha = 0.45f),
                outlineVariant = bgTheme.mutedColor.copy(alpha = 0.28f),
                error = Color(0xFFFF8A80)
            )
        } else {
            val surface = mixColors(bgTheme.surfaceTint, Color.White, 0.58f)
            val surfaceVariant = mixColors(bgTheme.surfaceTint, Color.Black, 0.06f)
            lightColorScheme(
                primary = accent,
                onPrimary = contrastColor(accent),
                secondary = mixColors(accent, Color.Black, 0.18f),
                background = bgTheme.surfaceTint,
                onBackground = bgTheme.textColor,
                surface = surface,
                onSurface = bgTheme.textColor,
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = bgTheme.mutedColor,
                outline = accent.copy(alpha = 0.45f),
                outlineVariant = bgTheme.mutedColor.copy(alpha = 0.28f),
                error = Color(0xFFB3261E)
            )
        }
    } else if (dark) {
        val background = mixColors(Color(0xFF0C100E), accent, 0.04f)
        val surface = mixColors(Color(0xFF141A17), accent, 0.055f)
        val surfaceVariant = mixColors(Color(0xFF1F2723), accent, 0.08f)
        darkColorScheme(
            primary = accent,
            onPrimary = contrastColor(accent),
            secondary = mixColors(accent, Color(0xFFB7D4C1), 0.28f),
            background = background,
            onBackground = Color(0xFFF2F5F2),
            surface = surface,
            onSurface = Color(0xFFE9EEEA),
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = Color(0xFFAAB7AF),
            outline = mixColors(Color(0xFF435048), accent, 0.12f),
            outlineVariant = Color(0xFF2B342F),
            error = Color(0xFFFF8A80)
        )
    } else {
        val background = mixColors(Color(0xFFF3F4F0), accent, 0.02f)
        val surfaceVariant = mixColors(Color(0xFFE8EAE5), accent, 0.04f)
        lightColorScheme(
            primary = accent,
            onPrimary = contrastColor(accent),
            secondary = mixColors(accent, Color(0xFF52675B), 0.25f),
            background = background,
            onBackground = Color(0xFF1B211D),
            surface = Color(0xFFFFFEFC),
            onSurface = Color(0xFF1B211D),
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = Color(0xFF56625A),
            outline = Color(0xFF879189),
            outlineVariant = Color(0xFFD5DBD5),
            error = Color(0xFFB3261E)
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
private fun NotesApp(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onStartTour: () -> Unit,
    onStatusBarOverride: (Pair<Color, Boolean>?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val effectiveAnimateThemes = settings.animateNoteThemes && NotesPlusManager.canUseAnimatedThemes(context)
    val isPlusActive = NotesPlusManager.isPlusActive(context)

    val notes = remember { mutableStateListOf<Note>().apply { addAll(readLocalNotesWithMigration(context)) } }
    val categoryList = remember { mutableStateListOf<String>().apply { addAll(readCategories(context)) } }
    var selectedCategory by remember { mutableStateOf<String?>(categoryList.firstOrNull()) }
    var activeDragNoteId by remember { mutableStateOf<String?>(null) }
    val noteDragState = remember { NoteDragState() }
    val activeDragPointerState = remember { mutableStateOf(Offset.Zero) }
    var noteMoveToConfirm by remember { mutableStateOf<Pair<String, String>?>(null) }
    val noteCardBounds = remember { mutableMapOf<String, Rect>() }
    val categoryDropBounds = remember { mutableMapOf<String, Rect>() }
    val manualOrderByCategory = remember {
        mutableStateMapOf<String, List<String>>().apply {
            categoryList.forEach { category ->
                val raw = context.getSharedPreferences("mom_notes", Context.MODE_PRIVATE)
                    .getString("manual_order_$category", null)
                if (!raw.isNullOrBlank()) {
                    runCatching {
                        val array = JSONArray(raw)
                        put(category, (0 until array.length()).map { array.optString(it) }.filter(String::isNotBlank))
                    }
                }
            }
        }
    }
    var manualOrderRevision by remember { mutableIntStateOf(0) }
    var searchText by remember { mutableStateOf("") }
    var appliedSearchText by remember { mutableStateOf("") }
    var searchAllSections by remember { mutableStateOf(false) }
    LaunchedEffect(searchText) {
        delay(120)
        appliedSearchText = searchText
    }
    var sortMode by remember { mutableIntStateOf(0) }
    var showSortMenu by remember { mutableStateOf(false) }
    var editorOpen by remember { mutableStateOf(false) }
    var noteBeingEdited by remember { mutableStateOf<Note?>(null) }
    var newNoteInitialPlugins by remember { mutableStateOf<List<String>>(emptyList()) }
    var showNewNotePluginsDialog by remember { mutableStateOf(false) }
    var noteToDelete by remember { mutableStateOf<Note?>(null) }
    var pendingPinAction by remember { mutableStateOf<Pair<Note, String>?>(null) }
    var pendingOpenLocksPin by remember { mutableStateOf(false) }
    var pendingAccountRecovery by remember { mutableStateOf<AccountRestoreOutcome?>(null) }
    var aboutOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var accountOpen by remember { mutableStateOf(false) }
    var notesPlusOpen by remember { mutableStateOf(false) }
    var themeHubOpen by remember { mutableStateOf(false) }
    var qrNotesOpen by remember { mutableStateOf(false) }
    var pendingQrNotesTarget by remember { mutableStateOf<QrDeepLinkTarget.NotesSync?>(null) }
    var familyQrOpen by remember { mutableStateOf(false) }
    var pendingQrPlusTarget by remember { mutableStateOf<QrDeepLinkTarget.PlusJoin?>(null) }
    var trashOpen by remember { mutableStateOf(false) }
    var remindersOpen by remember { mutableStateOf(false) }
    var noteLocksOpen by remember { mutableStateOf(false) }
    var pluginStoreOpen by remember { mutableStateOf(false) }
    var openPluginId by remember { mutableStateOf<String?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<String?>(null) }
    val plugins = remember { mutableStateListOf<PluginMeta>() }

    val incomingQrTarget = QrTransferBus.pendingTarget
    LaunchedEffect(incomingQrTarget) {
        if (incomingQrTarget != null) {
            QrTransferBus.pendingTarget = null
            when (incomingQrTarget) {
                is QrDeepLinkTarget.NotesSync -> {
                    pendingQrNotesTarget = incomingQrTarget
                    qrNotesOpen = true
                }
                is QrDeepLinkTarget.PlusJoin -> {
                    pendingQrPlusTarget = incomingQrTarget
                    familyQrOpen = true
                }
            }
        }
    }

    fun reloadPlugins() {
        plugins.clear()
        plugins.addAll(PluginManager.installed(context))
    }
    LaunchedEffect(Unit) {
        PluginManager.preinstallBundled(context)
        reloadPlugins()
    }
    LaunchedEffect(categoryList.toList()) {
        categoryDropBounds.keys.retainAll(categoryList.toSet())
    }
    val appBackgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val appBgThemeForBar = remember(settings.appBackgroundTheme, CustomThemeStore.revision) {
        NoteThemes.find(settings.appBackgroundTheme)
    }
    val hubAccentForBar = appBgThemeForBar?.accentColor ?: accentColor(settings.accent)
    val themeHubHeaderColor = if (appBgThemeForBar != null) {
        mixColors(appBgThemeForBar.surfaceTint, hubAccentForBar, 0.14f)
    } else {
        roleColor(settings.headerColor, mixColors(surfaceColor, hubAccentForBar, 0.14f))
    }
    val standardHeaderColor = roleColor(
        settings.headerColor,
        mixColors(surfaceColor, accentColor(settings.accent), 0.14f)
    )
    val pluginStoreHeaderColor = roleColor(
        settings.headerColor,
        mixColors(surfaceColor, roleColor(settings.sectionColor, accentColor(settings.accent)), 0.14f)
    )
    val pluginDefaultHeaderColor = roleColor(settings.headerColor, surfaceColor)

    LaunchedEffect(
        aboutOpen, settingsOpen, accountOpen, notesPlusOpen, themeHubOpen, qrNotesOpen, familyQrOpen,
        trashOpen, remindersOpen, noteLocksOpen, pluginStoreOpen, openPluginId, editorOpen,
        appBackgroundColor, themeHubHeaderColor, standardHeaderColor, pluginStoreHeaderColor, pluginDefaultHeaderColor
    ) {
        if (!editorOpen) {
            when {
                notesPlusOpen || familyQrOpen -> onStatusBarOverride(Color(0xFF282014) to true)
                aboutOpen -> onStatusBarOverride(appBackgroundColor to (contrastColor(appBackgroundColor) == Color.White))
                themeHubOpen -> onStatusBarOverride(themeHubHeaderColor to (contrastColor(themeHubHeaderColor) == Color.White))
                qrNotesOpen || accountOpen || trashOpen || remindersOpen || noteLocksOpen ->
                    onStatusBarOverride(standardHeaderColor to (contrastColor(standardHeaderColor) == Color.White))
                pluginStoreOpen ->
                    onStatusBarOverride(pluginStoreHeaderColor to (contrastColor(pluginStoreHeaderColor) == Color.White))
                openPluginId != null -> {
                    val effectiveId = PluginManager.pluginTheme(context, openPluginId!!).ifBlank { settings.appBackgroundTheme }
                    val pluginTheme = NoteThemes.find(effectiveId)
                    val barCol = pluginTheme?.surfaceTint ?: pluginDefaultHeaderColor
                    val dark = pluginTheme?.isDark ?: (contrastColor(barCol) == Color.White)
                    onStatusBarOverride(barCol to dark)
                }
                else -> onStatusBarOverride(null)
            }
        }
    }
    BackHandler(
        enabled = aboutOpen || settingsOpen || accountOpen || notesPlusOpen || themeHubOpen ||
                qrNotesOpen || familyQrOpen || trashOpen || remindersOpen || noteLocksOpen || pluginStoreOpen || openPluginId != null
    ) {
        when {
            familyQrOpen -> { familyQrOpen = false; pendingQrPlusTarget = null }
            qrNotesOpen -> { qrNotesOpen = false; pendingQrNotesTarget = null }
            themeHubOpen -> themeHubOpen = false
            notesPlusOpen -> notesPlusOpen = false
            accountOpen -> accountOpen = false
            noteLocksOpen -> noteLocksOpen = false
            settingsOpen -> settingsOpen = false
            trashOpen -> trashOpen = false
            remindersOpen -> remindersOpen = false
            aboutOpen -> aboutOpen = false
            pluginStoreOpen -> pluginStoreOpen = false
            else -> openPluginId = null
        }
    }

    fun applyImportedAccountAndSettings(result: BackupImportResult) {
        result.restoredSettings?.let { restored ->
            onSettingsChange(restored)
        }
        val outcome = result.accountRestore ?: return
        when (outcome.status) {
            AccountRestoreStatus.NEEDS_RECOVERY_KEY -> {
                pendingAccountRecovery = outcome
            }
            AccountRestoreStatus.RESTORED_WITH_PLUS, AccountRestoreStatus.INVALID_SIGNATURE -> {
                Toast.makeText(context, outcome.message, Toast.LENGTH_LONG).show()
            }
            else -> Unit
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { exportBackupToUri(context, uri, notes.toList(), categoryList.toList()) }
                    .onSuccess {
                        val accId = NotesPlusManager.getOrCreateAccountId(context)
                        Toast.makeText(context, "Резервная копия и профиль $accId сохранены", Toast.LENGTH_LONG).show()
                    }
                    .onFailure {
                        Toast.makeText(context, "Не удалось создать резервную копию", Toast.LENGTH_LONG).show()
                    }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { importBackupFromUri(context, uri) }
                    .onSuccess { result ->
                        notes.forEach { cancelNoteReminders(context, it) }
                        notes.clear(); notes.addAll(result.notes)
                        categoryList.clear(); categoryList.addAll(result.categories)
                        persistImported(context, notes.toList(), categoryList.toList(), "notes")
                        notes.forEach { updateReminder(context, it) }
                        selectedCategory = categoryList.firstOrNull()
                        val msg = buildString {
                            append("Импортировано заметок: ${result.notes.size}")
                            if (result.restoredMediaCount > 0) append(", фото/файлов: ${result.restoredMediaCount}")
                            if (result.missingMediaCount > 0) append(" (старая копия без ${result.missingMediaCount} влож.)")
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        applyImportedAccountAndSettings(result)
                    }
                    .onFailure { error ->
                        val detail = error.localizedMessage?.takeIf { it.isNotBlank() }?.take(160)
                        Toast.makeText(
                            context,
                            detail ?: "Не удалось импортировать файл резервной копии",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
        }
    }

    fun persist() {
        writeNotes(context, notes.toList(), "notes")
    }

    fun performUnlockedNoteAction(note: Note, action: String) {
        when (action) {
            "open" -> {
                noteBeingEdited = note
                newNoteInitialPlugins = emptyList()
                editorOpen = true
            }
            "copy" -> {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Заметка", buildNoteTextContent(note)))
                Toast.makeText(context, "Заметка скопирована", Toast.LENGTH_SHORT).show()
            }
            "delete" -> {
                if (settings.confirmDelete) noteToDelete = note else {
                    val index = notes.indexOfFirst { it.id == note.id }
                    if (index >= 0) {
                        cancelNoteReminders(context, notes[index])
                        notes[index] = notes[index].copy(isDeleted = true, updatedAt = System.currentTimeMillis(), reminderAt = 0L, reminders = emptyList())
                    }
                    persist()
                }
            }
        }
    }

    fun requestNoteAction(note: Note, action: String) {
        if (note.isLocked && settings.notesPinCode.length == 4) {
            pendingPinAction = note to action
        } else {
            performUnlockedNoteAction(note, action)
        }
    }

    fun startNewNoteFlow() {
        val enabled = plugins.filter { it.enabled }
        if (enabled.isNotEmpty()) {
            showNewNotePluginsDialog = true
        } else {
            newNoteInitialPlugins = emptyList()
            noteBeingEdited = null
            editorOpen = true
        }
    }

    fun finishNoteDrag(note: Note) {
        val point = activeDragPointerState.value
        val originBounds = noteCardBounds[note.id]
        val dragOffset = noteDragState.offset
        val draggedBounds = originBounds?.let {
            Rect(it.left + dragOffset.x, it.top + dragOffset.y, it.right + dragOffset.x, it.bottom + dragOffset.y)
        }
        val destination = categoryDropBounds.entries.firstOrNull { (cat, tabBounds) ->
            cat != note.category && (tabBounds.contains(point) || (draggedBounds?.overlaps(tabBounds) == true))
        }?.key
        if (destination != null && destination != note.category) {
            noteMoveToConfirm = note.id to destination
        } else {
            val targetId = notes.asSequence()
                .filter { it.category == note.category && !it.isDeleted && it.id != note.id }
                .map { it.id }
                .firstOrNull { noteCardBounds[it]?.contains(point) == true }
            if (targetId != null) {
                val currentIds = notes.asSequence()
                    .filter { it.category == note.category && !it.isDeleted }
                    .map { it.id }
                    .toList()
                val savedOrder = manualOrderByCategory[note.category].orEmpty()
                val rank = savedOrder.withIndex().associate { it.value to it.index }
                val reorderedIds = currentIds.sortedBy { rank[it] ?: Int.MAX_VALUE }.toMutableList()
                val from = reorderedIds.indexOf(note.id)
                val to = reorderedIds.indexOf(targetId)
                if (from >= 0 && to >= 0) {
                    reorderedIds.removeAt(from)
                    reorderedIds.add(to, note.id)
                    manualOrderByCategory[note.category] = reorderedIds
                    context.getSharedPreferences("mom_notes", Context.MODE_PRIVATE).edit()
                        .putString("manual_order_${note.category}", JSONArray(reorderedIds).toString())
                        .apply()
                    manualOrderRevision++
                }
            }
        }
        activeDragNoteId = null
        noteDragState.offset = Offset.Zero
        noteDragState.offsetState.value = Offset.Zero
    }

    val notesSnapshot by remember { derivedStateOf { notes.toList() } }
    val activeNotesCount by remember { derivedStateOf { notes.count { !it.isDeleted } } }
    val deletedNotesCount by remember { derivedStateOf { notes.count { it.isDeleted } } }
    val lockedNotesCount by remember { derivedStateOf { notes.count { !it.isDeleted && it.isLocked } } }
    val favoriteCount by remember { derivedStateOf { notes.count { !it.isDeleted && it.isFavorite } } }
    val upcomingRemindersCount by remember {
        derivedStateOf {
            val now = System.currentTimeMillis()
            notes.sumOf { n ->
                if (n.isDeleted) 0
                else (n.reminders + listOfNotNull(n.reminderAt.takeIf { it > 0L })).distinct().count { it > now }
            }
        }
    }
    val categoryNoteCounts by remember {
        derivedStateOf {
            val map = HashMap<String, Int>()
            notes.forEach { n ->
                if (!n.isDeleted) map[n.category] = (map[n.category] ?: 0) + 1
            }
            map
        }
    }

    var indexedNotes by remember { mutableStateOf(emptyList<NoteListItem>()) }
    LaunchedEffect(notesSnapshot) {
        val snapshot = notesSnapshot
        indexedNotes = withContext(Dispatchers.Default) {
            snapshot.map { note ->
                val searchTextContent = if (note.isLocked) {
                    note.title
                } else {
                    val checklistBlob = note.checklist.joinToString("\n") { it.text }
                    "${note.title}\n${note.plainBody}\n$checklistBlob"
                }
                NoteListItem(
                    note = note,
                    plainBody = note.plainBody,
                    searchBlob = searchTextContent.lowercase(Locale.getDefault())
                )
            }
        }
    }
    var visibleNotes by remember { mutableStateOf(emptyList<NoteListItem>()) }
    LaunchedEffect(
        indexedNotes, selectedCategory, appliedSearchText, searchAllSections,
        settings.enableGlobalSearch, settings.favoriteBehavior, settings.sortBy, sortMode, manualOrderRevision
    ) {
        val locale = Locale.getDefault()
        val query = appliedSearchText.trim().lowercase(locale)
        val globalActive = query.isNotEmpty() && settings.enableGlobalSearch && searchAllSections
        val category = selectedCategory
        val favoriteBehavior = settings.favoriteBehavior
        val sortBy = settings.sortBy
        val activeSortMode = sortMode
        val customOrderRanks = manualOrderByCategory[category.orEmpty()].orEmpty().withIndex().associate { it.value to it.index }
        val filteredAndSorted = withContext(Dispatchers.Default) {
            val found = ArrayList<NoteListItem>(indexedNotes.size)
            indexedNotes.forEach { row ->
                val note = row.note
                if (note.isDeleted) return@forEach
                if (!globalActive && note.category != category) return@forEach
                if (favoriteBehavior == "Только избранное" && !note.isFavorite) return@forEach
                if (activeSortMode == 2 && !note.isFavorite) return@forEach
                if (query.isNotEmpty() && !row.searchBlob.contains(query)) return@forEach
                found.add(row)
            }
            val ordered = when (sortBy) {
                "Пользовательский" -> found.sortedBy { customOrderRanks[it.note.id] ?: Int.MAX_VALUE }
                "По дате создания" -> found.sortedByDescending { it.note.createdAt }
                "По названию" -> found.sortedBy { it.note.title.lowercase(locale) }
                else -> found.sortedByDescending { it.note.updatedAt }
            }
            when (activeSortMode) {
                1 -> ordered.asReversed()
                2 -> ordered
                else -> if (sortBy != "Пользовательский" && favoriteBehavior == "Поднимать наверх") {
                    ordered.sortedWith(compareByDescending<NoteListItem> { it.note.isFavorite }.thenByDescending { it.note.updatedAt })
                } else ordered
            }
        }
        visibleNotes = filteredAndSorted
    }

    val noteListState = rememberLazyListState()
    val fabScrollScale by animateFloatAsState(
        targetValue = if (noteListState.isScrollInProgress) 0.88f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "fab-scroll-scale"
    )
    val addButtonScale by animateFloatAsState(
        targetValue = if (selectedCategory != null) fabScrollScale else 0.82f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "add-button-scale"
    )
    val sectionMotion = remember { Animatable(1f) }
    LaunchedEffect(selectedCategory) {
        noteCardBounds.clear()
        activeDragNoteId = null
        sectionMotion.snapTo(0.985f)
        sectionMotion.animateTo(1f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
        noteListState.scrollToItem(0)
    }

    val headerGlowPhase = if (effectiveAnimateThemes) {
        rememberInfiniteTransition(label = "main-header-glow").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
            label = "main-glow-phase"
        ).value
    } else 0.25f

    val appBgTheme = remember(settings.appBackgroundTheme, CustomThemeStore.revision) {
        NoteThemes.find(settings.appBackgroundTheme)
    }
    val subScreenEnter = fadeIn(tween(240, easing = ScreenEase)) +
            slideInHorizontally(tween(320, easing = ScreenEase)) { it / 8 } +
            scaleIn(tween(320, easing = ScreenEase), initialScale = 0.982f)
    val subScreenExit = fadeOut(tween(190, easing = ScreenEase)) +
            slideOutHorizontally(tween(260, easing = ScreenEase)) { it / 10 } +
            scaleOut(tween(260, easing = ScreenEase), targetScale = 0.985f)

    val mainVisible = !aboutOpen && !settingsOpen && !accountOpen && !notesPlusOpen && !themeHubOpen &&
            !qrNotesOpen && !familyQrOpen && !trashOpen && !remindersOpen && !noteLocksOpen &&
            !editorOpen && !pluginStoreOpen && openPluginId == null

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = mainVisible,
            enter = fadeIn(tween(260, easing = ScreenEase)) + scaleIn(tween(300, easing = ScreenEase), initialScale = 0.97f),
            exit = fadeOut(tween(200, easing = ScreenEase)) + scaleOut(tween(280, easing = ScreenEase), targetScale = 0.97f)
        ) {
            val categoryItems = remember(categoryList.toList()) { categoryList.toList() }
            val enabledPlugins = remember(plugins.toList()) { plugins.filter { it.enabled } }
            val enabledCount = enabledPlugins.size

            val accent = appBgTheme?.accentColor ?: accentColor(settings.accent)
            val sectionBase = if (appBgTheme != null) accent else roleColor(settings.sectionColor, accent)
            val headerColor = if (appBgTheme != null) {
                mixColors(appBgTheme.surfaceTint, accent, 0.14f)
            } else {
                roleColor(settings.headerColor, mixColors(MaterialTheme.colorScheme.surface, accent, 0.14f))
            }
            val headerBottom = mixColors(headerColor, Color.Black, 0.14f)
            val headerContentColor = if (appBgTheme != null) appBgTheme.textColor else contrastColor(headerColor)
            val headerShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

            val searchBorderColor by animateColorAsState(
                targetValue = if (searchText.isNotBlank()) accent.copy(alpha = 0.78f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
                animationSpec = tween(220),
                label = "search-border-color"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (appBgTheme != null) {
                    NoteThemeCanvas(
                        themeId = appBgTheme.id,
                        modifier = Modifier.matchParentSize(),
                        animated = effectiveAnimateThemes
                    )
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(
                                appBgTheme.surfaceTint.copy(alpha = if (appBgTheme.isDark) 0.16f else 0.12f)
                            )
                    )
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (appBgTheme == null) Modifier.shadow(10.dp, headerShape, clip = false)
                                else Modifier
                            )
                            .clip(headerShape)
                            .background(
                                Brush.verticalGradient(
                                    if (appBgTheme != null) {
                                        val topA = if (appBgTheme.isDark) 0.44f else 0.60f
                                        val botA = if (appBgTheme.isDark) 0.14f else 0.24f
                                        listOf(
                                            appBgTheme.surfaceTint.copy(alpha = topA),
                                            appBgTheme.surfaceTint.copy(alpha = botA)
                                        )
                                    } else {
                                        listOf(headerColor, headerBottom)
                                    }
                                )
                            )
                            .then(
                                if (appBgTheme != null) {
                                    Modifier.border(
                                        0.7.dp,
                                        headerContentColor.copy(alpha = 0.12f),
                                        headerShape
                                    )
                                } else Modifier
                            )
                    ) {
                        Canvas(Modifier.matchParentSize()) {
                            val gx = size.width * (0.76f + 0.16f * sin(headerGlowPhase * 2f * PI.toFloat()))
                            val gy = size.height * 0.18f
                            val rad = maxOf(size.width * 0.52f, 1f)
                            drawCircle(
                                Brush.radialGradient(
                                    listOf(accent.copy(alpha = 0.20f), Color.Transparent),
                                    center = Offset(gx, gy),
                                    radius = rad
                                ),
                                radius = rad,
                                center = Offset(gx, gy)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(top = 6.dp, bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "Мои заметки",
                                        color = headerContentColor,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.3).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (settings.showHeaderStats) {
                                        Spacer(Modifier.height(3.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = headerContentColor.copy(alpha = 0.10f)
                                            ) {
                                                AnimatedContent(
                                                    targetState = activeNotesCount,
                                                    transitionSpec = {
                                                        (fadeIn(tween(180)) + slideInVertically { -it / 2 }) togetherWith
                                                                (fadeOut(tween(120)) + slideOutVertically { it / 2 })
                                                    },
                                                    label = "active-count"
                                                ) { count ->
                                                    Text(
                                                        text = "Заметок: $count",
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                        color = headerContentColor.copy(alpha = 0.85f),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                            AnimatedVisibility(
                                                visible = favoriteCount > 0,
                                                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                                                exit = scaleOut() + fadeOut()
                                            ) {
                                                val favTextColor = if (headerContentColor == Color.White) Color(0xFFFFDF8E) else Color(0xFF8A5D00)
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = Color(0xFFFFC857).copy(alpha = 0.18f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.Star,
                                                            contentDescription = null,
                                                            tint = favTextColor,
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                        Text(
                                                            text = "$favoriteCount",
                                                            color = favTextColor,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (settings.showPluginsButton) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = headerContentColor.copy(alpha = 0.12f),
                                            border = BorderStroke(0.8.dp, headerContentColor.copy(alpha = 0.18f)),
                                            modifier = Modifier
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { pluginStoreOpen = true }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                PluginPuzzleIcon(color = headerContentColor, size = 13.dp)
                                                Text(
                                                    if (enabledCount > 0) "$enabledCount" else "Плагины",
                                                    color = headerContentColor,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isPlusActive) NotesPlusGold.copy(alpha = 0.16f) else headerContentColor.copy(alpha = 0.11f),
                                        border = BorderStroke(
                                            if (isPlusActive) 1.2.dp else 0.8.dp,
                                            if (isPlusActive) NotesPlusGold.copy(alpha = 0.72f) else headerContentColor.copy(alpha = 0.14f)
                                        ),
                                        modifier = Modifier.size(34.dp).clip(CircleShape).clickable { accountOpen = true }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Filled.Person,
                                                contentDescription = "Аккаунт",
                                                tint = if (isPlusActive) NotesPlusGold else headerContentColor,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    if (settings.showAboutButton) {
                                        Surface(
                                            shape = CircleShape,
                                            color = headerContentColor.copy(alpha = 0.11f),
                                            border = BorderStroke(0.8.dp, headerContentColor.copy(alpha = 0.14f)),
                                            modifier = Modifier.size(34.dp).clip(CircleShape).clickable { aboutOpen = true }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Info, contentDescription = "О приложении", tint = headerContentColor, modifier = Modifier.size(17.dp))
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = headerContentColor.copy(alpha = 0.11f),
                                        border = BorderStroke(0.8.dp, headerContentColor.copy(alpha = 0.14f)),
                                        modifier = Modifier.size(34.dp).clip(CircleShape).clickable { settingsOpen = true }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Settings, contentDescription = "Настройки", tint = headerContentColor, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                categoryItems.forEach { category ->
                                    val selected = selectedCategory == category
                                    val sectionNoteCount = categoryNoteCounts[category] ?: 0
                                    val chipBg by animateColorAsState(
                                        targetValue = if (selected) sectionBase else headerContentColor.copy(alpha = 0.11f),
                                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                        label = "section-chip"
                                    )
                                    val chipScale by animateFloatAsState(
                                        targetValue = if (selected) 1.02f else 1f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                        label = "section-chip-scale"
                                    )
                                    val chipFg = if (selected) contrastColor(sectionBase) else headerContentColor.copy(alpha = 0.90f)
                                    Surface(
                                        modifier = Modifier
                                            .height(36.dp)
                                            .graphicsLayer { scaleX = chipScale; scaleY = chipScale }
                                            .onGloballyPositioned { categoryDropBounds[category] = it.boundsInRoot() }
                                            .clip(RoundedCornerShape(13.dp))
                                            .clickable {
                                                selectedCategory = category
                                                searchText = ""
                                                appliedSearchText = ""
                                                sortMode = 0
                                            },
                                        shape = RoundedCornerShape(13.dp),
                                        color = chipBg,
                                        border = if (selected) BorderStroke(0.8.dp, headerContentColor.copy(alpha = 0.28f)) else null
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 13.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                category,
                                                color = chipFg,
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                            if (sectionNoteCount > 0) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = chipFg.copy(alpha = if (selected) 0.22f else 0.14f)
                                                ) {
                                                    Text(
                                                        "$sectionNoteCount",
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                        color = chipFg,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = headerContentColor.copy(alpha = 0.13f),
                                    modifier = Modifier.size(34.dp).clip(CircleShape).clickable { showCategoryDialog = true }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Add, contentDescription = "Новый раздел", tint = headerContentColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                                AnimatedVisibility(
                                    visible = selectedCategory != null && categoryItems.size > 1,
                                    enter = scaleIn() + fadeIn(),
                                    exit = scaleOut() + fadeOut()
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = headerContentColor.copy(alpha = 0.09f),
                                        modifier = Modifier.size(34.dp).clip(CircleShape).clickable { categoryToDelete = selectedCategory }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Clear, contentDescription = "Удалить раздел", tint = headerContentColor.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }

                                if (settings.showRemindersButton) {
                                    Surface(
                                        shape = RoundedCornerShape(13.dp),
                                        color = headerContentColor.copy(alpha = 0.10f),
                                        border = BorderStroke(0.8.dp, headerContentColor.copy(alpha = 0.15f)),
                                        modifier = Modifier.height(34.dp).clip(RoundedCornerShape(13.dp)).clickable { remindersOpen = true }
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(Icons.Filled.Notifications, contentDescription = "Напоминания", tint = headerContentColor, modifier = Modifier.size(15.dp))
                                            if (upcomingRemindersCount > 0) {
                                                Text("$upcomingRemindersCount", color = headerContentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                if (settings.showTrashButton) {
                                    Surface(
                                        shape = RoundedCornerShape(13.dp),
                                        color = headerContentColor.copy(alpha = 0.10f),
                                        border = BorderStroke(0.8.dp, headerContentColor.copy(alpha = 0.15f)),
                                        modifier = Modifier.height(34.dp).clip(RoundedCornerShape(13.dp)).clickable { trashOpen = true }
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Корзина", tint = headerContentColor, modifier = Modifier.size(15.dp))
                                            if (deletedNotesCount > 0) {
                                                Text("$deletedNotesCount", color = headerContentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = settings.showPluginsBar && enabledPlugins.isNotEmpty(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    enabledPlugins.forEach { plugin ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = headerContentColor.copy(alpha = 0.12f),
                                            border = BorderStroke(0.8.dp, headerContentColor.copy(alpha = 0.16f)),
                                            modifier = Modifier
                                                .height(32.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { openPluginId = plugin.id }
                                        ) {
                                            Row(
                                                Modifier.padding(horizontal = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(plugin.icon, fontSize = 13.sp)
                                                Text(plugin.name, color = headerContentColor, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        Column(
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                scaleX = sectionMotion.value
                                scaleY = sectionMotion.value
                            }
                        ) {
                            if (selectedCategory == null) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text("Выберите раздел", color = MaterialTheme.colorScheme.onBackground, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Все разделы находятся на верхней панели", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = searchText,
                                            onValueChange = { searchText = it },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            placeholder = {
                                                Text(
                                                    "Поиск в «${selectedCategory.orEmpty()}»…",
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Filled.Search,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            },
                                            trailingIcon = {
                                                AnimatedVisibility(
                                                    visible = searchText.isNotEmpty(),
                                                    enter = scaleIn() + fadeIn(),
                                                    exit = scaleOut() + fadeOut()
                                                ) {
                                                    IconButton(onClick = { searchText = ""; appliedSearchText = "" }) {
                                                        Icon(Icons.Filled.Close, contentDescription = "Очистить", modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (appBgTheme != null) 0.90f else 1f),
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = if (appBgTheme != null) 0.78f else 0.80f),
                                                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                                                unfocusedBorderColor = searchBorderColor
                                            )
                                        )
                                        Box {
                                            val sortActive = sortMode != 0 || settings.sortBy == "Пользовательский"
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (sortActive) accent.copy(alpha = 0.16f)
                                                else MaterialTheme.colorScheme.surface.copy(alpha = if (appBgTheme != null) 0.78f else 0.88f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (sortActive) accent.copy(alpha = 0.55f) else searchBorderColor
                                                ),
                                                modifier = Modifier
                                                    .height(52.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable { showSortMenu = true }
                                            ) {
                                                val sortLabel = when {
                                                    sortMode == 2 -> "Избранное"
                                                    sortMode == 1 -> "Обратно"
                                                    settings.sortBy == "Пользовательский" -> "Свой"
                                                    else -> "Вид"
                                                }
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    SortLinesIcon(
                                                        color = if (sortActive) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        size = 15.dp
                                                    )
                                                    Text(
                                                        sortLabel,
                                                        color = if (sortActive) accent else MaterialTheme.colorScheme.onSurface,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = showSortMenu,
                                                onDismissRequest = { showSortMenu = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Пользовательский порядок") },
                                                    onClick = {
                                                        onSettingsChange(settings.copy(sortBy = "Пользовательский"))
                                                        sortMode = 0
                                                        showSortMenu = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("По настройке: ${settings.sortBy}") },
                                                    onClick = { sortMode = 0; showSortMenu = false }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Обратный порядок") },
                                                    onClick = { sortMode = 1; showSortMenu = false }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Только избранное") },
                                                    onClick = { sortMode = 2; showSortMenu = false }
                                                )
                                            }
                                        }
                                    }
                                    AnimatedVisibility(
                                        visible = searchText.isNotBlank() && settings.enableGlobalSearch,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                false to "В этом разделе",
                                                true to "Во всех разделах"
                                            ).forEach { (isAll, label) ->
                                                val chosen = searchAllSections == isAll
                                                val pillBg by animateColorAsState(
                                                    targetValue = if (chosen) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                    animationSpec = tween(180),
                                                    label = "global-search-pill"
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(11.dp),
                                                    color = pillBg,
                                                    border = if (chosen) BorderStroke(1.dp, accent.copy(alpha = 0.55f)) else null,
                                                    modifier = Modifier.clip(RoundedCornerShape(11.dp)).clickable { searchAllSections = isAll }
                                                ) {
                                                    Text(
                                                        label,
                                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                                        color = if (chosen) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Box(Modifier.fillMaxWidth().weight(1f)) {
                                        val isGlobalMode = appliedSearchText.isNotBlank() && settings.enableGlobalSearch && searchAllSections
                                        val canDragNotes = settings.sortBy == "Пользовательский" && appliedSearchText.isBlank() && sortMode == 0
                                        LazyColumn(
                                            state = noteListState,
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            contentPadding = PaddingValues(top = 2.dp, bottom = 108.dp + navBottomInset)
                                        ) {
                                            items(visibleNotes, key = { it.note.id }, contentType = { "note" }) { row ->
                                                val note = row.note
                                                Box(
                                                    Modifier.fillMaxWidth().animateItem(
                                                        fadeInSpec = tween(220, easing = ScreenEase),
                                                        fadeOutSpec = tween(180),
                                                        placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                                    ).then(
                                                        if (canDragNotes) Modifier.onGloballyPositioned {
                                                            noteCardBounds[note.id] = it.boundsInRoot()
                                                        } else Modifier
                                                    )
                                                ) {
                                                    NoteCard(
                                                        note = note,
                                                        settings = settings,
                                                        animateThemes = effectiveAnimateThemes,
                                                        appBgTheme = appBgTheme,
                                                        previewText = row.plainBody,
                                                        showCategoryBadge = isGlobalMode,
                                                        dragEnabled = canDragNotes,
                                                        isDragging = activeDragNoteId == note.id,
                                                        dragOffset = Offset.Zero,
                                                        onDragStart = { localPoint ->
                                                            val point = noteCardBounds[note.id]?.topLeft?.plus(localPoint) ?: localPoint
                                                            noteDragState.origin = point
                                                            noteDragState.pointer = point
                                                            noteDragState.offset = Offset.Zero
                                                            noteDragState.pointerState.value = point
                                                            noteDragState.offsetState.value = Offset.Zero
                                                            activeDragPointerState.value = point
                                                            activeDragNoteId = note.id
                                                        },
                                                        onDragMove = { delta ->
                                                            noteDragState.offset += delta
                                                            noteDragState.pointer = noteDragState.origin + noteDragState.offset
                                                            noteDragState.offsetState.value = noteDragState.offset
                                                            noteDragState.pointerState.value = noteDragState.pointer
                                                            activeDragPointerState.value = noteDragState.pointer
                                                        },
                                                        onDragEnd = { finishNoteDrag(note) },
                                                        onDragCancel = {
                                                            activeDragNoteId = null
                                                            noteDragState.offset = Offset.Zero
                                                            noteDragState.offsetState.value = Offset.Zero
                                                        },
                                                        onEdit = { requestNoteAction(note, "open") },
                                                        onCopy = { requestNoteAction(note, "copy") },
                                                        onDelete = { requestNoteAction(note, "delete") },
                                                        onToggleFavorite = {
                                                            val index = notes.indexOfFirst { it.id == note.id }
                                                            if (index >= 0) {
                                                                notes[index] = notes[index].copy(isFavorite = !notes[index].isFavorite)
                                                                persist()
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = visibleNotes.isEmpty(),
                                            enter = fadeIn(tween(260, easing = ScreenEase)) + scaleIn(tween(260, easing = ScreenEase), initialScale = 0.94f),
                                            exit = fadeOut(tween(150)),
                                            modifier = Modifier.align(Alignment.Center).navigationBarsPadding()
                                        ) {
                                            val floatTransition = rememberInfiniteTransition(label = "empty-float")
                                            val bobOffset by floatTransition.animateFloat(
                                                initialValue = -4f,
                                                targetValue = 4f,
                                                animationSpec = infiniteRepeatable(
                                                    animation = tween(2600, easing = FastOutSlowInEasing),
                                                    repeatMode = RepeatMode.Reverse
                                                ),
                                                label = "empty-bob"
                                            )
                                            val haloScale by floatTransition.animateFloat(
                                                initialValue = 0.92f,
                                                targetValue = 1.12f,
                                                animationSpec = infiniteRepeatable(
                                                    animation = tween(2200, easing = FastOutSlowInEasing),
                                                    repeatMode = RepeatMode.Reverse
                                                ),
                                                label = "empty-halo"
                                            )
                                            val fabCreateColor = if (appBgTheme != null) accent else roleColor(settings.addButtonColor, accent)
                                            Column(
                                                modifier = Modifier.padding(28.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(100.dp)
                                                            .graphicsLayer { scaleX = haloScale; scaleY = haloScale }
                                                            .clip(CircleShape)
                                                            .background(
                                                                Brush.radialGradient(
                                                                    listOf(accent.copy(alpha = 0.16f), Color.Transparent)
                                                                )
                                                            )
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(76.dp)
                                                            .graphicsLayer { translationY = bobOffset.dp.toPx() }
                                                            .clip(RoundedCornerShape(24.dp))
                                                            .background(
                                                                Brush.radialGradient(
                                                                    listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.08f))
                                                                )
                                                            )
                                                            .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(24.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            if (searchText.isBlank()) Icons.Filled.Create else Icons.Filled.Search,
                                                            contentDescription = null,
                                                            tint = accent,
                                                            modifier = Modifier.size(32.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(14.dp))
                                                Text(
                                                    if (searchText.isBlank()) "Здесь пока пусто" else "Ничего не найдено",
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    if (searchText.isBlank()) "Запишите идею, список дел или важную мысль" else "Попробуйте изменить запрос",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 13.sp,
                                                    textAlign = TextAlign.Center
                                                )
                                                if (searchText.isBlank()) {
                                                    Spacer(Modifier.height(16.dp))
                                                    Button(
                                                        onClick = { startNewNoteFlow() },
                                                        shape = RoundedCornerShape(14.dp),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = fabCreateColor,
                                                            contentColor = contrastColor(fabCreateColor)
                                                        )
                                                    ) {
                                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Создать заметку", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (selectedCategory != null) {
                            val fabColor = if (appBgTheme != null) accent else roleColor(settings.addButtonColor, accentColor(settings.accent))
                            FloatingActionButton(
                                onClick = { startNewNoteFlow() },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 18.dp, bottom = 20.dp)
                                    .size(58.dp)
                                    .graphicsLayer { scaleX = addButtonScale; scaleY = addButtonScale },
                                containerColor = fabColor,
                                contentColor = contrastColor(fabColor),
                                shape = CircleShape,
                                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Новая заметка", modifier = Modifier.size(27.dp))
                            }
                        }
                    }
                }
            }

            if (showNewNotePluginsDialog) {
                val enabledPlugins = plugins.filter { it.enabled }
                CustomSelectNotePluginsDialog(
                    themeId = settings.appBackgroundTheme,
                    animateBackground = effectiveAnimateThemes,
                    availablePlugins = enabledPlugins,
                    initialSelectedIds = if (settings.rememberNotePlugins) settings.defaultNotePlugins else emptyList(),
                    initialRememberChoice = settings.rememberNotePlugins,
                    onDismiss = { showNewNotePluginsDialog = false },
                    onConfirm = { chosenIds, rememberChoice ->
                        onSettingsChange(
                            settings.copy(
                                rememberNotePlugins = rememberChoice,
                                defaultNotePlugins = if (rememberChoice) chosenIds else emptyList()
                            )
                        )
                        newNoteInitialPlugins = chosenIds
                        noteBeingEdited = null
                        showNewNotePluginsDialog = false
                        editorOpen = true
                    }
                )
            }

            if (showCategoryDialog) {
                CustomNewSectionDialog(
                    existingCategories = categoryList.toList(),
                    themeId = settings.appBackgroundTheme,
                    animateBackground = effectiveAnimateThemes,
                    onDismiss = { showCategoryDialog = false },
                    onCreate = { createdName ->
                        categoryList.add(createdName)
                        writeCategories(context, categoryList.toList())
                        selectedCategory = createdName
                        searchText = ""
                        appliedSearchText = ""
                        sortMode = 0
                        showCategoryDialog = false
                    }
                )
            }

            categoryToDelete?.let { target ->
                val count = categoryNoteCounts[target] ?: 0
                CustomConfirmDialog(
                    title = "Удалить раздел?",
                    message = if (count == 0) "Раздел «$target» будет удалён." else "Раздел «$target» и его заметки ($count) отправятся в корзину.",
                    confirmText = "Удалить",
                    isDanger = true,
                    themeId = settings.appBackgroundTheme,
                    animateBackground = effectiveAnimateThemes,
                    onDismiss = { categoryToDelete = null },
                    onConfirm = {
                        categoryList.remove(target)
                        categoryDropBounds.remove(target)
                        manualOrderByCategory.remove(target)
                        context.getSharedPreferences("mom_notes", Context.MODE_PRIVATE).edit()
                            .remove("manual_order_$target")
                            .apply()
                        writeCategories(context, categoryList.toList())
                        val now = System.currentTimeMillis()
                        notes.indices.filter { notes[it].category == target && !notes[it].isDeleted }.forEach { index ->
                            cancelNoteReminders(context, notes[index])
                            notes[index] = notes[index].copy(isDeleted = true, updatedAt = now, reminderAt = 0L, reminders = emptyList())
                        }
                        persist()
                        selectedCategory = categoryList.firstOrNull()
                        categoryToDelete = null
                    }
                )
            }

            noteMoveToConfirm?.let { (noteId, destination) ->
                val target = notes.firstOrNull { it.id == noteId }
                if (target != null) {
                    Dialog(onDismissRequest = { noteMoveToConfirm = null }) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 10.dp
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    Modifier.size(44.dp).clip(CircleShape).background(sectionBase),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MoveArrowIcon(color = contrastColor(sectionBase), size = 20.dp)
                                }
                                Text("Перенести заметку?", color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "«${target.title.ifBlank { "Без названия" }}» будет перемещена в раздел «$destination».",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp
                                )
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = { noteMoveToConfirm = null }) { Text("Отмена") }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            val index = notes.indexOfFirst { it.id == noteId }
                                            if (index >= 0) {
                                                notes[index] = notes[index].copy(category = destination)
                                                onSettingsChange(settings.copy(sortBy = "Пользовательский"))
                                                val existingDestinationOrder = manualOrderByCategory[destination].orEmpty()
                                                val destinationRanks = existingDestinationOrder.withIndex().associate { it.value to it.index }
                                                val destinationOrder = notes.asSequence()
                                                    .filter { it.category == destination && !it.isDeleted && it.id != noteId }
                                                    .map { it.id }
                                                    .sortedBy { destinationRanks[it] ?: Int.MAX_VALUE }
                                                    .toList() + noteId
                                                manualOrderByCategory[destination] = destinationOrder
                                                context.getSharedPreferences("mom_notes", Context.MODE_PRIVATE).edit()
                                                    .putString("manual_order_$destination", JSONArray(destinationOrder).toString())
                                                    .apply()
                                                manualOrderRevision++
                                                selectedCategory = destination
                                                sortMode = 0
                                                persist()
                                            }
                                            noteMoveToConfirm = null
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    ) { Text("Перенести") }
                                }
                            }
                        }
                    }
                }
            }

            noteToDelete?.let { target ->
                CustomConfirmDialog(
                    title = "В корзину?",
                    message = "«${target.title.ifBlank { "Без названия" }}» переместится в корзину — её можно будет восстановить.",
                    confirmText = "Удалить",
                    isDanger = true,
                    themeId = settings.appBackgroundTheme,
                    animateBackground = effectiveAnimateThemes,
                    onDismiss = { noteToDelete = null },
                    onConfirm = {
                        val index = notes.indexOfFirst { it.id == target.id }
                        if (index >= 0) {
                            cancelNoteReminders(context, notes[index])
                            notes[index] = notes[index].copy(isDeleted = true, updatedAt = System.currentTimeMillis(), reminderAt = 0L, reminders = emptyList())
                        }
                        persist()
                        noteToDelete = null
                    }
                )
            }
        }

        pendingPinAction?.let { (targetNote, action) ->
            CustomPinDialog(
                themeId = targetNote.themeId.ifBlank { settings.appBackgroundTheme },
                animateBackground = effectiveAnimateThemes,
                isCreateMode = false,
                expectedPin = settings.notesPinCode,
                title = "Заметка под защитой",
                subtitle = targetNote.title.ifBlank { "Введите ПИН-код для доступа" },
                onDismiss = { pendingPinAction = null },
                onSuccess = {
                    pendingPinAction = null
                    performUnlockedNoteAction(targetNote, action)
                }
            )
        }

        if (pendingOpenLocksPin) {
            val needCreate = settings.notesPinCode.length != 4
            CustomPinDialog(
                themeId = settings.appBackgroundTheme,
                animateBackground = effectiveAnimateThemes,
                isCreateMode = needCreate,
                expectedPin = settings.notesPinCode,
                title = if (needCreate) "Создайте постоянный ПИН-код" else "Замки заметок",
                subtitle = if (needCreate) "Этот 4-значный ПИН защитит вход в раздел и ваши заметки"
                else "Введите постоянный ПИН-код для управления замками",
                onDismiss = { pendingOpenLocksPin = false },
                onSuccess = { enteredPin ->
                    if (needCreate) {
                        onSettingsChange(settings.copy(notesPinCode = enteredPin))
                    }
                    pendingOpenLocksPin = false
                    noteLocksOpen = true
                }
            )
        }

        pendingAccountRecovery?.let { outcome ->
            AccountRecoveryKeyDialog(
                outcome = outcome,
                themeId = settings.appBackgroundTheme,
                animateBackground = effectiveAnimateThemes,
                onDismiss = { pendingAccountRecovery = null },
                onRecovered = { res ->
                    pendingAccountRecovery = null
                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                }
            )
        }

        NoteDragDimOverlay(visible = activeDragNoteId != null)
        activeDragNoteId?.let { draggingId ->
            val draggedNote = notes.firstOrNull { it.id == draggingId }
            val bounds = noteCardBounds[draggingId]
            if (draggedNote != null && bounds != null) {
                NoteDragOverlay(
                    note = draggedNote,
                    bounds = bounds,
                    dragState = noteDragState,
                    categoryBounds = categoryDropBounds.toMap(),
                    settings = settings,
                    appBgTheme = appBgTheme
                )
            }
        }
        AnimatedVisibility(
            visible = editorOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            EditorScreen(
                note = noteBeingEdited,
                category = noteBeingEdited?.category ?: selectedCategory.orEmpty(),
                allNotes = notes.toList(),
                settings = settings,
                initialPluginIds = if (noteBeingEdited == null) newNoteInitialPlugins else emptyList(),
                installedPlugins = plugins.toList(),
                onSettingsChange = onSettingsChange,
                onOpenPlus = { notesPlusOpen = true },
                onStatusBarStyle = { color, darkBg -> onStatusBarOverride(color to darkBg) },
                onAutoSave = { draft ->
                    val index = notes.indexOfFirst { it.id == draft.id }
                    if (index >= 0) notes[index] = draft else notes.add(draft)
                    updateReminder(context, draft)
                    persist()
                },
                onClose = {
                    onStatusBarOverride(null)
                    editorOpen = false
                },
                onSave = { edited ->
                    val index = notes.indexOfFirst { it.id == edited.id }
                    if (index >= 0) notes[index] = edited else notes.add(edited)
                    updateReminder(context, edited)
                    persist()
                    flushNotesWrites()
                    onStatusBarOverride(null)
                    editorOpen = false
                }
            )
        }
        AnimatedVisibility(
            visible = settingsOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            SettingsScreen(
                settings = settings,
                onSettingsChange = onSettingsChange,
                noteCount = activeNotesCount,
                categoryCount = categoryList.size,
                lockedNotesCount = lockedNotesCount,
                onExport = { exportLauncher.launch("Заметки-резервная-копия.json") },
                onImport = { importLauncher.launch(arrayOf("application/json", "text/json", "*/*")) },
                onOpenPlus = { settingsOpen = false; notesPlusOpen = true },
                onOpenThemeHub = { settingsOpen = false; themeHubOpen = true },
                onOpenQrNotes = { settingsOpen = false; pendingQrNotesTarget = null; qrNotesOpen = true },
                onOpenFamilyQr = { settingsOpen = false; pendingQrPlusTarget = null; familyQrOpen = true },
                onOpenNoteLocks = { settingsOpen = false; pendingOpenLocksPin = true },
                onAbout = { settingsOpen = false; aboutOpen = true },
                onStartTour = { settingsOpen = false; onStartTour() },
                onBack = { settingsOpen = false },
                onReset = { onSettingsChange(AppSettings()) }
            )
        }
        AnimatedVisibility(
            visible = accountOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            AccountScreen(
                settings = settings,
                onOpenPlus = { notesPlusOpen = true },
                onOpenQrHub = { pendingQrNotesTarget = null; qrNotesOpen = true },
                onBack = { accountOpen = false }
            )
        }
        AnimatedVisibility(
            visible = noteLocksOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            NoteLocksScreen(
                settings = settings,
                animateThemes = effectiveAnimateThemes,
                activeNotes = notes.filter { !it.isDeleted }.sortedByDescending { it.updatedAt },
                lockedNotesCount = lockedNotesCount,
                onToggleLock = { targetNote, wantLocked ->
                    val idx = notes.indexOfFirst { it.id == targetNote.id }
                    if (idx >= 0) {
                        notes[idx] = notes[idx].copy(isLocked = wantLocked)
                        persist()
                    }
                },
                onChangePin = { newPin ->
                    onSettingsChange(settings.copy(notesPinCode = newPin))
                    Toast.makeText(context, "Постоянный ПИН-код обновлён", Toast.LENGTH_SHORT).show()
                },
                onOpenPlus = {
                    noteLocksOpen = false
                    notesPlusOpen = true
                },
                onBack = { noteLocksOpen = false }
            )
        }
        AnimatedVisibility(
            visible = themeHubOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            ThemeHubScreen(
                currentThemeId = settings.appBackgroundTheme,
                target = ThemeHubTarget.MAIN_SCREEN,
                settings = settings,
                notes = notes.toList(),
                categories = categoryList.toList(),
                onSettingsChange = onSettingsChange,
                onSelectTheme = { chosen ->
                    onSettingsChange(settings.copy(appBackgroundTheme = chosen))
                },
                onOpenPlus = {
                    themeHubOpen = false
                    notesPlusOpen = true
                },
                onBack = { themeHubOpen = false }
            )
        }
        AnimatedVisibility(
            visible = qrNotesOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            QrNotesTransferScreen(
                settings = settings,
                notes = notes.toList(),
                categories = categoryList.toList(),
                initialReceiveTarget = pendingQrNotesTarget,
                onNotesImported = { result, mergeMode ->
                    if (mergeMode) {
                        val mergedCategories = (categoryList.toList() + result.categories)
                            .distinctBy { it.lowercase(Locale.ROOT) }
                        categoryList.clear()
                        categoryList.addAll(mergedCategories)
                        val existingIds = notes.map { it.id }.toMutableSet()
                        result.notes.forEach { incoming ->
                            if (incoming.id !in existingIds) {
                                notes.add(incoming)
                                existingIds.add(incoming.id)
                            }
                        }
                    } else {
                        notes.forEach { cancelNoteReminders(context, it) }
                        notes.clear(); notes.addAll(result.notes)
                        categoryList.clear(); categoryList.addAll(result.categories)
                    }
                    persistImported(context, notes.toList(), categoryList.toList(), "notes")
                    notes.forEach { updateReminder(context, it) }
                    if (selectedCategory !in categoryList) selectedCategory = categoryList.firstOrNull()
                    Toast.makeText(
                        context,
                        "Перенесено заметок: ${result.notes.size} (вложений: ${result.restoredMediaCount})",
                        Toast.LENGTH_LONG
                    ).show()
                    qrNotesOpen = false
                    pendingQrNotesTarget = null
                    applyImportedAccountAndSettings(result)
                },
                onBack = {
                    qrNotesOpen = false
                    pendingQrNotesTarget = null
                }
            )
        }
        AnimatedVisibility(
            visible = familyQrOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            FamilyQrPlusScreen(
                settings = settings,
                initialJoinTarget = pendingQrPlusTarget,
                onBack = {
                    familyQrOpen = false
                    pendingQrPlusTarget = null
                }
            )
        }
        AnimatedVisibility(
            visible = notesPlusOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            NotesPlusScreen(
                settings = settings,
                onOpenFamilyQr = {
                    notesPlusOpen = false
                    pendingQrPlusTarget = null
                    familyQrOpen = true
                },
                onOpenAccount = {
                    notesPlusOpen = false
                    accountOpen = true
                },
                onBack = { notesPlusOpen = false }
            )
        }
        AnimatedVisibility(
            visible = trashOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            TrashScreen(
                settings = settings,
                animateThemes = effectiveAnimateThemes,
                deletedNotes = notes.filter { it.isDeleted }.sortedByDescending { it.updatedAt },
                onRestore = { note ->
                    val restoreCat = if (note.category in categoryList) note.category else categoryList.firstOrNull() ?: "Важное"
                    if (restoreCat !in categoryList) {
                        categoryList.add(restoreCat)
                        writeCategories(context, categoryList.toList())
                    }
                    val idx = notes.indexOfFirst { it.id == note.id }
                    if (idx >= 0) {
                        val canKeepLock = !note.isLocked || NotesPlusManager.canLockMoreNotes(context, lockedNotesCount)
                        notes[idx] = notes[idx].copy(
                            isDeleted = false,
                            isLocked = if (canKeepLock) note.isLocked else false,
                            category = restoreCat,
                            updatedAt = System.currentTimeMillis()
                        )
                        persist()
                        if (!canKeepLock) {
                            Toast.makeText(context, "Заметка восстановлена (ПИН снят из-за лимита)", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Заметка восстановлена", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onDeleteForever = { note ->
                    val remaining = notes.filter { it.id != note.id }
                    notes.removeAll { it.id == note.id }
                    persist()
                    scope.launch(Dispatchers.IO) {
                        deleteNoteAssets(context, note, remaining)
                    }
                },
                onEmptyTrash = {
                    val deadList = notes.filter { it.isDeleted }
                    val remaining = notes.filter { !it.isDeleted }
                    notes.removeAll { it.isDeleted }
                    persist()
                    scope.launch(Dispatchers.IO) {
                        deadList.forEach { dead -> deleteNoteAssets(context, dead, remaining) }
                    }
                    Toast.makeText(context, "Корзина очищена", Toast.LENGTH_SHORT).show()
                },
                onBack = { trashOpen = false }
            )
        }
        AnimatedVisibility(
            visible = remindersOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            RemindersOverviewScreen(
                settings = settings,
                notes = notes.filter { !it.isDeleted },
                onOpenNote = { note ->
                    remindersOpen = false
                    requestNoteAction(note, "open")
                },
                onBack = { remindersOpen = false }
            )
        }
        AnimatedVisibility(
            visible = aboutOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            AboutScreen(
                onStartTour = { aboutOpen = false; onStartTour() },
                onBack = { aboutOpen = false }
            )
        }
        AnimatedVisibility(
            visible = pluginStoreOpen,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            PluginStoreScreen(
                settings = settings,
                plugins = plugins.toList(),
                onPluginsChanged = { reloadPlugins() },
                onOpenPlugin = { meta ->
                    pluginStoreOpen = false
                    openPluginId = meta.id
                },
                onClose = { pluginStoreOpen = false }
            )
        }
        AnimatedVisibility(
            visible = openPluginId != null,
            enter = subScreenEnter,
            exit = subScreenExit
        ) {
            openPluginId?.let { pluginId ->
                plugins.firstOrNull { it.id == pluginId }?.let { meta ->
                    PluginHostScreen(
                        meta = meta,
                        settings = settings,
                        onOpenPlus = {
                            openPluginId = null
                            notesPlusOpen = true
                        },
                        onClose = { openPluginId = null }
                    )
                }
            }
        }
    }
}

/**
 * Экран «Замки заметок» — вход только по постоянному ПИН-коду.
 * Внутри показываются ТОЛЬКО заголовок, раздел и тема самой заметки (без содержимого).
 */
@Composable
private fun NoteLocksScreen(
    settings: AppSettings,
    animateThemes: Boolean,
    activeNotes: List<Note>,
    lockedNotesCount: Int,
    onToggleLock: (Note, Boolean) -> Unit,
    onChangePin: (String) -> Unit,
    onOpenPlus: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isPlus = NotesPlusManager.isPlusActive(context)
    val accent = accentColor(settings.accent)
    val headerColor = roleColor(settings.headerColor, mixColors(MaterialTheme.colorScheme.surface, accent, 0.14f))
    val headerContent = contrastColor(headerColor)
    val headerShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0 = все, 1 = под ПИН, 2 = открытые
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showPlusGate by remember { mutableStateOf(false) }

    val filteredNotes = remember(activeNotes, query, filterMode) {
        val q = query.trim().lowercase(Locale.getDefault())
        activeNotes.filter { note ->
            val matchFilter = when (filterMode) {
                1 -> note.isLocked
                2 -> !note.isLocked
                else -> true
            }
            val matchTitle = q.isEmpty() || note.title.lowercase(Locale.getDefault()).contains(q)
            matchFilter && matchTitle
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, headerShape, clip = false)
                .clip(headerShape)
                .background(Brush.verticalGradient(listOf(headerColor, mixColors(headerColor, Color.Black, 0.14f))))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = headerContent.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = headerContent, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Замки заметок", color = headerContent, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (isPlus) "Под ПИН-кодом: $lockedNotesCount (безлимит)"
                        else "Под ПИН-кодом: $lockedNotesCount из ${NotesPlusConfig.FREE_LOCKED_NOTES_LIMIT}",
                        color = headerContent.copy(alpha = 0.78f),
                        fontSize = 12.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = headerContent.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, headerContent.copy(alpha = 0.22f)),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { showChangePinDialog = true }
                ) {
                    Text(
                        "Сменить ПИН",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = headerContent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isPlus) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NotesPlusGold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpenPlus)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Бесплатный лимит: $lockedNotesCount / ${NotesPlusConfig.FREE_LOCKED_NOTES_LIMIT}",
                                color = NotesPlusGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Здесь видны только заголовки и темы. В «Заметки +» — безлимит замков.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        PlusBadgeChip(label = "PLUS")
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Поиск по заголовку…", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(19.dp)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Очистить", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    0 to "Все (${activeNotes.size})",
                    1 to "Под ПИН ($lockedNotesCount)",
                    2 to "Открытые (${(activeNotes.size - lockedNotesCount).coerceAtLeast(0)})"
                ).forEach { (idx, lbl) ->
                    val chosen = filterMode == idx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (chosen) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = if (chosen) BorderStroke(1.dp, accent.copy(alpha = 0.55f)) else null,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { filterMode = idx }
                    ) {
                        Text(
                            lbl,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            color = if (chosen) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            if (filteredNotes.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f).navigationBarsPadding(), contentAlignment = Alignment.Center) {
                    Text(
                        if (activeNotes.isEmpty()) "Заметок пока нет" else "Ничего не найдено",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 15.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredNotes, key = { it.id }) { note ->
                        val noteTheme = remember(note.themeId, CustomThemeStore.revision) { NoteThemes.find(note.themeId) }
                        val cardBg = noteTheme?.surfaceTint ?: MaterialTheme.colorScheme.surface
                        val cardText = noteTheme?.textColor ?: MaterialTheme.colorScheme.onSurface
                        val cardMuted = noteTheme?.mutedColor ?: MaterialTheme.colorScheme.onSurfaceVariant
                        val cardBorder = when {
                            note.isLocked -> NotesPlusGold.copy(alpha = 0.70f)
                            noteTheme != null -> noteTheme.accentColor.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        }

                        fun handleToggle() {
                            if (note.isLocked) {
                                onToggleLock(note, false)
                            } else {
                                if (NotesPlusManager.canLockMoreNotes(context, lockedNotesCount)) {
                                    onToggleLock(note, true)
                                } else {
                                    showPlusGate = true
                                }
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    fadeInSpec = tween(200, easing = ScreenEase),
                                    fadeOutSpec = tween(160),
                                    placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { handleToggle() },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(if (note.isLocked) 1.5.dp else 1.dp, cardBorder)
                        ) {
                            Box(Modifier.fillMaxWidth()) {
                                if (noteTheme != null) {
                                    Box(Modifier.matchParentSize()) {
                                        NoteThemeCanvas(
                                            themeId = note.themeId,
                                            isMiniPreview = true,
                                            animated = animateThemes
                                        )
                                        Box(
                                            Modifier.matchParentSize().background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        noteTheme.surfaceTint.copy(alpha = if (noteTheme.isDark) 0.86f else 0.90f),
                                                        noteTheme.surfaceTint.copy(alpha = if (noteTheme.isDark) 0.62f else 0.68f),
                                                        noteTheme.surfaceTint.copy(alpha = if (noteTheme.isDark) 0.44f else 0.52f)
                                                    )
                                                )
                                            )
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(
                                                if (note.isLocked) NotesPlusGold.copy(alpha = 0.22f)
                                                else cardText.copy(alpha = 0.09f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (note.isLocked) {
                                            Icon(
                                                Icons.Filled.Lock,
                                                contentDescription = null,
                                                tint = NotesPlusGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            UnlockVectorIcon(color = cardMuted, size = 18.dp)
                                        }
                                    }

                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            note.title.ifBlank { "Без названия" },
                                            color = cardText,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val tagAccent = noteTheme?.accentColor ?: accent
                                            Surface(
                                                shape = RoundedCornerShape(7.dp),
                                                color = if (noteTheme != null && !noteTheme.isDark) {
                                                    Color.White.copy(alpha = 0.78f)
                                                } else {
                                                    tagAccent.copy(alpha = 0.20f)
                                                }
                                            ) {
                                                Text(
                                                    note.category,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    color = tagAccent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            if (noteTheme != null) {
                                                Text(
                                                    "· ${noteTheme.title}",
                                                    color = cardMuted,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Switch(
                                        checked = note.isLocked,
                                        onCheckedChange = { handleToggle() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChangePinDialog) {
        CustomPinDialog(
            themeId = settings.appBackgroundTheme,
            animateBackground = animateThemes,
            isCreateMode = true,
            title = "Новый постоянный ПИН-код",
            subtitle = "Обновится сразу для раздела «Замки заметок» и всех защищённых заметок",
            onDismiss = { showChangePinDialog = false },
            onSuccess = { newPin ->
                showChangePinDialog = false
                onChangePin(newPin)
            }
        )
    }

    if (showPlusGate) {
        NotesPlusGateDialog(
            featureName = "Безлимит заметок под ПИН-кодом",
            featureDescription = "В бесплатной версии можно защитить до ${NotesPlusConfig.FREE_LOCKED_NOTES_LIMIT} заметок. В «Заметки +» ограничений нет.",
            themeId = settings.appBackgroundTheme,
            animateBackground = animateThemes,
            onOpenPlusScreen = {
                showPlusGate = false
                onOpenPlus()
            },
            onDismiss = { showPlusGate = false }
        )
    }
}

@Composable
private fun TrashScreen(
    settings: AppSettings,
    animateThemes: Boolean,
    deletedNotes: List<Note>,
    onRestore: (Note) -> Unit,
    onDeleteForever: (Note) -> Unit,
    onEmptyTrash: () -> Unit,
    onBack: () -> Unit
) {
    var confirmEmpty by remember { mutableStateOf(false) }
    val accent = accentColor(settings.accent)
    val headerColor = roleColor(settings.headerColor, mixColors(MaterialTheme.colorScheme.surface, accent, 0.14f))
    val headerContent = contrastColor(headerColor)
    val headerShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, headerShape, clip = false)
                .clip(headerShape)
                .background(Brush.verticalGradient(listOf(headerColor, mixColors(headerColor, Color.Black, 0.14f))))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = headerContent.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = headerContent, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Корзина", color = headerContent, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Удалённых заметок: ${deletedNotes.size}", color = headerContent.copy(alpha = 0.74f), fontSize = 12.sp)
                }
                if (deletedNotes.isNotEmpty()) {
                    TextButton(onClick = { confirmEmpty = true }) {
                        Text("Очистить", color = Color(0xFFFF8A80), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (deletedNotes.isEmpty()) {
            Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(34.dp))
                    }
                    Text("Корзина пуста", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Удалённые заметки можно восстановить здесь", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 14.dp,
                    bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(deletedNotes, key = { it.id }) { note ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = tween(220, easing = ScreenEase),
                                fadeOutSpec = tween(180),
                                placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            ),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    note.title.ifBlank { "Без названия" },
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(shape = RoundedCornerShape(8.dp), color = accent.copy(alpha = 0.14f)) {
                                    Text(note.category, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), color = accent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (note.isLocked) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = NotesPlusGold, modifier = Modifier.size(13.dp))
                                    Text("Содержимое скрыто под ПИН-кодом", fontSize = 12.sp, color = NotesPlusGold)
                                }
                            } else if (note.plainBody.isNotBlank()) {
                                Text(note.plainBody.take(120), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onRestore(note) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Восстановить", fontSize = 12.sp)
                                }
                                TextButton(onClick = { onDeleteForever(note) }) {
                                    Text("Навсегда", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        CustomConfirmDialog(
            title = "Очистить корзину?",
            message = "Все заметки в корзине (${deletedNotes.size}) и их вложения будут удалены навсегда.",
            confirmText = "Удалить всё",
            isDanger = true,
            themeId = settings.appBackgroundTheme,
            animateBackground = animateThemes,
            onDismiss = { confirmEmpty = false },
            onConfirm = {
                confirmEmpty = false
                onEmptyTrash()
            }
        )
    }
}

@Composable
private fun RemindersOverviewScreen(
    settings: AppSettings,
    notes: List<Note>,
    onOpenNote: (Note) -> Unit,
    onBack: () -> Unit
) {
    val now = System.currentTimeMillis()
    val entries = remember(notes) {
        notes.flatMap { note ->
            (note.reminders + listOfNotNull(note.reminderAt.takeIf { it > 0L }))
                .distinct()
                .map { time -> Triple(time, note, note.reminderTypes[time] ?: "Уведомление и будильник") }
        }.sortedBy { it.first }
    }
    val upcoming = entries.filter { it.first > now }
    val past = entries.filter { it.first <= now }.reversed()

    val accent = accentColor(settings.accent)
    val headerColor = roleColor(settings.headerColor, mixColors(MaterialTheme.colorScheme.surface, accent, 0.14f))
    val headerContent = contrastColor(headerColor)
    val headerShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, headerShape, clip = false)
                .clip(headerShape)
                .background(Brush.verticalGradient(listOf(headerColor, mixColors(headerColor, Color.Black, 0.14f))))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = headerContent.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = headerContent, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Напоминания", color = headerContent, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Предстоящих: ${upcoming.size}", color = headerContent.copy(alpha = 0.74f), fontSize = 12.sp)
                }
            }
        }

        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(24.dp)) {
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
                    }
                    Text("Напоминаний пока нет", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Добавьте будильник или уведомление внутри любой заметки", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 14.dp,
                    bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (upcoming.isNotEmpty()) {
                    item { Text("Предстоящие", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accent) }
                    items(upcoming, key = { "up_${it.second.id}_${it.first}" }) { (time, note, type) ->
                        ReminderOverviewCard(time, note, type, isPast = false, accent = accent) { onOpenNote(note) }
                    }
                }
                if (past.isNotEmpty()) {
                    item { Text("Прошедшие", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp)) }
                    items(past, key = { "past_${it.second.id}_${it.first}" }) { (time, note, type) ->
                        ReminderOverviewCard(time, note, type, isPast = true, accent = accent) { onOpenNote(note) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderOverviewCard(
    time: Long,
    note: Note,
    type: String,
    isPast: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isPast) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f) else accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (isPast) MaterialTheme.colorScheme.surfaceVariant else accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                NoteVectorIcon("bell", if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else accent, size = 20.dp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    note.title.ifBlank { "Без названия" },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${formatReminderDate(time)} · $type",
                    fontSize = 12.sp,
                    color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else accent,
                    fontWeight = FontWeight.Medium
                )
                Text(note.category, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ChevronRightIcon(color = accent, size = 16.dp)
        }
    }
}

@Composable
private fun NoteDragDimOverlay(visible: Boolean) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 0.14f else 0f,
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "note-drag-dim"
    )
    if (alpha > 0f) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = alpha)))
    }
}

@Composable
private fun NoteDragOverlay(
    note: Note,
    bounds: Rect,
    dragState: NoteDragState,
    categoryBounds: Map<String, Rect>,
    settings: AppSettings,
    appBgTheme: NoteThemeSpec?
) {
    val hoveredCategory by remember(categoryBounds, bounds, note.category, dragState) {
        derivedStateOf {
            val dragOffset = dragState.offsetState.value
            val draggedBounds = Rect(
                bounds.left + dragOffset.x,
                bounds.top + dragOffset.y,
                bounds.right + dragOffset.x,
                bounds.bottom + dragOffset.y
            )
            categoryBounds.entries.firstOrNull { (category, tabBounds) ->
                category != note.category && draggedBounds.overlaps(tabBounds)
            }?.key
        }
    }
    val overAnotherSection = hoveredCategory != null && hoveredCategory != note.category
    val scale by animateFloatAsState(
        targetValue = if (overAnotherSection) 0.56f else 1.02f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "note-drag-scale"
    )
    val density = LocalDensity.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .offset {
                IntOffset(
                    bounds.left.roundToInt() + dragState.offsetState.value.x.roundToInt(),
                    bounds.top.roundToInt() + dragState.offsetState.value.y.roundToInt()
                )
            }
            .width(with(density) { bounds.width.toDp() })
            .zIndex(5f)
    ) {
        AnimatedVisibility(
            visible = overAnotherSection,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 6.dp,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    MoveArrowIcon(color = contrastColor(MaterialTheme.colorScheme.primary), size = 13.dp)
                    Text(
                        "В раздел «${hoveredCategory.orEmpty()}»",
                        color = contrastColor(MaterialTheme.colorScheme.primary),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Box(
            Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            }
        ) {
            NoteCard(
                note = note,
                settings = settings,
                animateThemes = false,
                appBgTheme = appBgTheme,
                previewText = note.plainBody,
                showCategoryBadge = false,
                dragEnabled = false,
                isDragging = true,
                dragOffset = Offset.Zero,
                isDragPreview = true,
                onDragStart = {},
                onDragMove = {},
                onDragEnd = {},
                onDragCancel = {},
                onEdit = {},
                onCopy = {},
                onDelete = {},
                onToggleFavorite = {}
            )
        }
    }
}

@Composable
private fun NoteCard(
    note: Note,
    settings: AppSettings,
    animateThemes: Boolean,
    appBgTheme: NoteThemeSpec?,
    previewText: String,
    showCategoryBadge: Boolean,
    dragEnabled: Boolean,
    isDragging: Boolean,
    dragOffset: Offset,
    isDragPreview: Boolean = false,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val bodyPreview = remember(previewText, note.checklist, note.isLocked) {
        if (note.isLocked) {
            "Содержимое скрыто под ПИН-кодом"
        } else {
            val textPart = previewText.lineSequence().take(3).joinToString("\n").take(220)
            if (textPart.isNotBlank()) textPart
            else note.checklist.take(2).joinToString(" · ") { (if (it.checked) "✓ " else "○ ") + it.text }
        }
    }
    val formattedDate = remember(note.updatedAt) { formatDate(note.updatedAt) }
    val futureReminders = remember(note.reminders, note.reminderAt) {
        if (note.reminders.isEmpty() && note.reminderAt <= 0L) emptyList()
        else {
            val now = System.currentTimeMillis()
            (note.reminders + listOfNotNull(note.reminderAt.takeIf { it > 0L }))
                .distinct()
                .filter { it > now }
                .sorted()
        }
    }
    val normalizedAi = remember(note.aiAssistant) { normalizeAiAssistant(note.aiAssistant) }
    var actionsExpanded by remember(note.id) { mutableStateOf(false) }
    val noteTheme = remember(note.themeId, CustomThemeStore.revision) { NoteThemes.find(note.themeId) }
    val useThemeBackground = (appBgTheme != null || settings.noteColor.isBlank()) && noteTheme != null

    val accent = appBgTheme?.accentColor ?: accentColor(settings.accent)
    val cardColor = when {
        useThemeBackground -> noteTheme!!.surfaceTint
        appBgTheme != null -> if (appBgTheme.isDark) {
            mixColors(appBgTheme.surfaceTint, Color.Black, 0.24f).copy(alpha = 0.86f)
        } else {
            Color.White.copy(alpha = 0.88f)
        }
        settings.noteColor.isBlank() -> MaterialTheme.colorScheme.surface
        else -> {
            val baseCardColor = roleColor(settings.noteColor, MaterialTheme.colorScheme.surface)
            val colorChroma = maxOf(baseCardColor.red, baseCardColor.green, baseCardColor.blue) -
                    minOf(baseCardColor.red, baseCardColor.green, baseCardColor.blue)
            val colorSoftening = if (colorChroma > 0.22f) 0.42f else 0.14f
            mixColors(baseCardColor, MaterialTheme.colorScheme.surface, colorSoftening)
        }
    }
    val textColor = when {
        useThemeBackground -> noteTheme!!.textColor
        appBgTheme != null -> appBgTheme.textColor
        settings.noteColor.isBlank() -> MaterialTheme.colorScheme.onSurface
        else -> contrastColor(cardColor)
    }
    val focusColor = Color(1f - cardColor.red, 1f - cardColor.green, 1f - cardColor.blue)
    val defaultBorder = when {
        note.isLocked -> NotesPlusGold.copy(alpha = 0.58f)
        useThemeBackground -> noteTheme!!.accentColor.copy(alpha = 0.44f)
        appBgTheme != null -> appBgTheme.accentColor.copy(alpha = 0.28f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
    }
    val cardBorderColor by animateColorAsState(
        targetValue = if (isDragging) focusColor else defaultBorder,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "note-focus-border"
    )
    val stripColor by animateColorAsState(
        targetValue = when {
            note.isLocked -> NotesPlusGold
            note.isFavorite -> Color(0xFFFFC857)
            else -> accent.copy(alpha = 0.65f)
        },
        animationSpec = tween(220),
        label = "note-strip-color"
    )
    val stripHeight by animateDpAsState(
        targetValue = if (note.isFavorite || note.isLocked) 40.dp else 32.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "note-strip-h"
    )
    val dragScale by animateFloatAsState(
        targetValue = if (isDragging) 1.025f else 1f,
        animationSpec = tween(190, easing = FastOutSlowInEasing),
        label = "note-drag-scale"
    )
    val starScale by animateFloatAsState(
        targetValue = if (note.isFavorite) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "fav-star-scale"
    )
    val starTint by animateColorAsState(
        targetValue = if (note.isFavorite) Color(0xFFFFC857) else (
                when {
                    useThemeBackground -> noteTheme!!.mutedColor
                    appBgTheme != null -> appBgTheme.mutedColor
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                ).copy(alpha = 0.45f),
        animationSpec = tween(220),
        label = "fav-star-tint"
    )
    val cardSubtextColor = when {
        useThemeBackground -> if (noteTheme!!.isDark) noteTheme.textColor.copy(alpha = 0.78f) else noteTheme.textColor.copy(alpha = 0.72f)
        appBgTheme != null -> appBgTheme.mutedColor
        settings.noteColor.isBlank() -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> textColor.copy(alpha = 0.78f)
    }
    val badgeBg = when {
        useThemeBackground && noteTheme!!.isDark -> Color.Black.copy(alpha = 0.46f)
        useThemeBackground -> Color.White.copy(alpha = 0.84f)
        appBgTheme != null && appBgTheme.isDark -> Color.Black.copy(alpha = 0.34f)
        appBgTheme != null -> appBgTheme.accentColor.copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val badgeBorder = if (useThemeBackground && !noteTheme!!.isDark) {
        BorderStroke(0.6.dp, Color.Black.copy(alpha = 0.08f))
    } else null
    val bodySize = when (settings.noteTextSize) { "Маленький" -> 12; "Большой" -> 17; else -> 14 }
    val corner = when (settings.corner) { "Маленькое" -> 14; "Большое" -> 26; else -> 20 }
    val gap = if (settings.density == "Компактно") 6.dp else 11.dp

    val dragGestureModifier = if (dragEnabled) {
        Modifier.pointerInput(note.id, true) {
            detectDragGesturesAfterLongPress(
                onDragStart = onDragStart,
                onDragEnd = onDragEnd,
                onDragCancel = onDragCancel,
                onDrag = { change, dragAmount ->
                    onDragMove(dragAmount)
                    change.consume()
                }
            )
        }
    } else Modifier

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(dragGestureModifier)
            .graphicsLayer {
                scaleX = dragScale
                scaleY = dragScale
                translationX = if (isDragging) dragOffset.x else 0f
                translationY = if (isDragging) dragOffset.y else 0f
                shadowElevation = if (isDragging) 18.dp.toPx() else 4.dp.toPx()
                alpha = if (isDragging && !isDragPreview) 0f else 1f
            }
            .zIndex(if (isDragging) 2f else 0f)
            .clip(RoundedCornerShape(corner.dp))
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(corner.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDragging) 8.dp else if (appBgTheme != null) 0.dp else 2.dp),
        border = BorderStroke(if (isDragging) 3.dp else 1.dp, cardBorderColor)
    ) {
        Box(Modifier.fillMaxWidth()) {
            if (useThemeBackground) {
                Box(Modifier.matchParentSize()) {
                    NoteThemeCanvas(
                        themeId = note.themeId,
                        isMiniPreview = true,
                        animated = animateThemes && !isDragPreview
                    )
                    // Плотный адаптивный градиент, чтобы текст и метаданные всегда читались на светлых и фото-темах
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        noteTheme!!.surfaceTint.copy(alpha = if (noteTheme.isDark) 0.86f else 0.90f),
                                        noteTheme.surfaceTint.copy(alpha = if (noteTheme.isDark) 0.60f else 0.68f),
                                        noteTheme.surfaceTint.copy(alpha = if (noteTheme.isDark) 0.44f else 0.56f)
                                    )
                                )
                            )
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 1.dp, top = 12.dp, bottom = 12.dp)
                        .width(3.5.dp)
                        .height(stripHeight)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(stripColor)
                )
            }

            if (settings.listStyle == "Строки") {
                val firstLine = bodyPreview.lineSequence().firstOrNull().orEmpty().trim()
                Row(
                    Modifier.fillMaxWidth().padding(start = 15.dp, end = 6.dp, top = gap, bottom = gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            note.title.ifBlank { "Без названия" },
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = (bodySize + 2).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (firstLine.isNotBlank()) {
                            Text(
                                text = firstLine.take(140),
                                color = if (note.isLocked) NotesPlusGold else cardSubtextColor,
                                fontSize = bodySize.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (settings.showModifiedDate || showCategoryBadge) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (showCategoryBadge) {
                                    Text(
                                        note.category,
                                        color = accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (settings.showModifiedDate) {
                                    Text(formattedDate, color = cardSubtextColor.copy(alpha = 0.85f), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    if (note.isLocked) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = "Защищено ПИН-кодом",
                            tint = NotesPlusGold,
                            modifier = Modifier.size(18.dp).padding(end = 2.dp)
                        )
                    }
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = "В избранное",
                            tint = starTint,
                            modifier = Modifier.size(21.dp).graphicsLayer { scaleX = starScale; scaleY = starScale }
                        )
                    }
                    NoteCardActions(
                        expanded = actionsExpanded,
                        iconTint = cardSubtextColor,
                        onExpand = { actionsExpanded = true },
                        onDismiss = { actionsExpanded = false },
                        onOpen = onEdit,
                        onCopy = onCopy,
                        onDelete = onDelete
                    )
                }
            } else {
                Column(Modifier.padding(start = 16.dp, end = 8.dp, top = gap + 4.dp, bottom = gap + 3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = note.title.ifBlank { "Без названия" },
                            modifier = Modifier.weight(1f),
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = (bodySize + 3).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (note.isLocked) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = "Защищено ПИН-кодом",
                                tint = NotesPlusGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = "В избранное",
                                tint = starTint,
                                modifier = Modifier.size(21.dp).graphicsLayer { scaleX = starScale; scaleY = starScale }
                            )
                        }
                        NoteCardActions(
                            expanded = actionsExpanded,
                            iconTint = cardSubtextColor,
                            onExpand = { actionsExpanded = true },
                            onDismiss = { actionsExpanded = false },
                            onOpen = onEdit,
                            onCopy = onCopy,
                            onDelete = onDelete
                        )
                    }
                    if (bodyPreview.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = bodyPreview,
                            color = if (note.isLocked) NotesPlusGold else cardSubtextColor,
                            fontSize = bodySize.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = (bodySize + 6).sp
                        )
                    }
                    val attachCount = note.photoPaths.size + note.attachmentPaths.size
                    val hasMeta = note.isLocked || showCategoryBadge || futureReminders.isNotEmpty() || attachCount > 0 ||
                            note.tables.isNotEmpty() || note.checklist.isNotEmpty() ||
                            note.pluginIds.isNotEmpty() || normalizedAi != "Без ИИ"
                    if (hasMeta || settings.showModifiedDate) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (hasMeta) {
                                Row(
                                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (note.isLocked) {
                                        Surface(shape = RoundedCornerShape(9.dp), color = NotesPlusGold.copy(alpha = 0.22f)) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Filled.Lock, contentDescription = null, tint = NotesPlusGold, modifier = Modifier.size(11.dp))
                                                Text(
                                                    "ПИН",
                                                    color = NotesPlusGold,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    if (showCategoryBadge) {
                                        Surface(shape = RoundedCornerShape(9.dp), color = accent.copy(alpha = 0.20f)) {
                                            Text(
                                                note.category,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                color = textColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    if (!note.isLocked) {
                                        if (futureReminders.isNotEmpty()) {
                                            Surface(shape = RoundedCornerShape(9.dp), color = badgeBg, border = badgeBorder) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    NoteVectorIcon("bell", textColor.copy(alpha = 0.9f), size = 12.dp)
                                                    Text(
                                                        formatReminderDate(futureReminders.first()),
                                                        color = textColor.copy(alpha = 0.92f),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                        if (note.checklist.isNotEmpty()) {
                                            val done = note.checklist.count { it.checked }
                                            Surface(shape = RoundedCornerShape(9.dp), color = badgeBg, border = badgeBorder) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    ChecklistVectorIcon(color = textColor.copy(alpha = 0.9f), size = 11.dp)
                                                    Text(
                                                        "$done/${note.checklist.size}",
                                                        color = textColor.copy(alpha = 0.92f),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                        if (note.pluginIds.isNotEmpty()) {
                                            Surface(shape = RoundedCornerShape(9.dp), color = badgeBg, border = badgeBorder) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    PluginPuzzleIcon(color = textColor.copy(alpha = 0.9f), size = 11.dp)
                                                    Text(
                                                        "${note.pluginIds.size}",
                                                        color = textColor.copy(alpha = 0.92f),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                        if (attachCount > 0) {
                                            Surface(shape = RoundedCornerShape(9.dp), color = badgeBg, border = badgeBorder) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    NoteVectorIcon("clip", textColor.copy(alpha = 0.9f), size = 12.dp)
                                                    Text("$attachCount", color = textColor.copy(alpha = 0.92f), fontSize = 10.sp)
                                                }
                                            }
                                        }
                                        if (note.tables.isNotEmpty()) {
                                            Surface(shape = RoundedCornerShape(9.dp), color = badgeBg, border = badgeBorder) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    NoteVectorIcon("table", textColor.copy(alpha = 0.9f), size = 12.dp)
                                                    Text("${note.tables.size}", color = textColor.copy(alpha = 0.92f), fontSize = 10.sp)
                                                }
                                            }
                                        }
                                        if (normalizedAi != "Без ИИ") {
                                            Surface(shape = RoundedCornerShape(9.dp), color = badgeBg, border = badgeBorder) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    AiAssistantIcon(normalizedAi, size = 13.dp)
                                                    Text(
                                                        normalizedAi,
                                                        color = textColor.copy(alpha = 0.92f),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                            if (settings.showModifiedDate) {
                                Text(
                                    formattedDate,
                                    modifier = Modifier.padding(start = 8.dp, end = 6.dp),
                                    color = cardSubtextColor.copy(alpha = 0.88f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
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
private fun NoteCardActions(
    expanded: Boolean,
    iconTint: Color,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    Box {
        IconButton(onClick = onExpand, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Ещё", tint = iconTint, modifier = Modifier.size(19.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            DropdownMenuItem(
                text = { Text("Открыть заметку") },
                onClick = { onDismiss(); onOpen() }
            )
            DropdownMenuItem(
                text = { Text("Скопировать текст") },
                onClick = { onDismiss(); onCopy() }
            )
            DropdownMenuItem(
                text = { Text("Удалить", color = MaterialTheme.colorScheme.error) },
                onClick = { onDismiss(); onDelete() }
            )
        }
    }
}