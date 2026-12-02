package ru.momnotes.app

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val HubEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

internal enum class ThemeHubTarget(val title: String) {
    MAIN_SCREEN("Фон главного экрана"),
    NOTE("Фон заметки"),
    PLUGIN("Фон плагина")
}

private enum class HubTileKind(
    val title: String,
    val subtitle: String,
    val tint: Color
) {
    ALL("Все темы", "Полная коллекция", Color(0xFF3E8E5A)),
    PLUS("Заметки +", "Живые эксклюзивы", Color(0xFFE09F3E)),
    NATURE("Природа", "Лес, горы, океан", Color(0xFF1F9D88)),
    COZY("Уют и бумага", "Блокноты, лампа, камин", Color(0xFFC86D44)),
    SPACE("Космос и неон", "Токио, звёзды, сияние", Color(0xFF5672DF)),
    CUSTOM("Свой фон", "Фото, GIF и видео", Color(0xFFB4589C))
}

private enum class PreviewAppMode {
    MAIN,
    NOTE
}

private data class TikTokFeedLaunch(
    val themes: List<NoteThemeSpec>,
    val startIndex: Int
)

private class InteractivePreviewNoteState(initial: Note) {
    var category by mutableStateOf(initial.category.ifBlank { "Важное" })
    var title by mutableStateOf(initial.title.ifBlank { "План на неделю и покупки" })
    var body by mutableStateOf(
        initial.plainBody.ifBlank {
            "Попробуйте нажать сюда и ввести свой текст — всё работает как в настоящей заметке, но без сохранения."
        }
    )
    val checklist = mutableStateListOf<NoteChecklistItem>().apply {
        if (initial.checklist.isNotEmpty()) {
            addAll(initial.checklist)
        } else {
            add(NoteChecklistItem("Проверить, как читается текст", checked = true))
            add(NoteChecklistItem("Отметить пункт в списке", checked = false))
        }
    }
    val tables = mutableStateListOf<List<List<String>>>().apply {
        if (initial.tables.isNotEmpty()) {
            initial.tables.forEach { tbl ->
                add(tbl.cells.map { row -> row.map { RichTextDocument.plainText(it) } })
            }
        } else {
            add(
                listOf(
                    listOf("День", "Задача", "Статус"),
                    listOf("Пн", "Идея", "Готово"),
                    listOf("Ср", "Покупки", "В плане")
                )
            )
        }
    }

    fun resetFrom(source: Note) {
        category = source.category.ifBlank { "Важное" }
        title = source.title.ifBlank { "План на неделю и покупки" }
        body = source.plainBody.ifBlank {
            "Попробуйте нажать сюда и ввести свой текст — всё работает как в настоящей заметке, но без сохранения."
        }
        checklist.clear()
        if (source.checklist.isNotEmpty()) {
            checklist.addAll(source.checklist)
        } else {
            checklist.add(NoteChecklistItem("Проверить, как читается текст", checked = true))
            checklist.add(NoteChecklistItem("Отметить пункт в списке", checked = false))
        }
        tables.clear()
        if (source.tables.isNotEmpty()) {
            source.tables.forEach { tbl ->
                tables.add(tbl.cells.map { row -> row.map { RichTextDocument.plainText(it) } })
            }
        } else {
            tables.add(
                listOf(
                    listOf("День", "Задача", "Статус"),
                    listOf("Пн", "Идея", "Готово"),
                    listOf("Ср", "Покупки", "В плане")
                )
            )
        }
    }
}

@Composable
internal fun ThemeHubScreen(
    currentThemeId: String,
    target: ThemeHubTarget,
    settings: AppSettings,
    previewNote: Note? = null,
    notes: List<Note>? = null,
    categories: List<String>? = null,
    onSettingsChange: ((AppSettings) -> Unit)? = null,
    onSelectTheme: (String) -> Unit,
    onOpenPlus: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    CustomThemeStore.ensureLoaded(context)

    val isPlus = NotesPlusManager.isPlusActive(context)
    val effectiveAnimate = settings.animateNoteThemes && NotesPlusManager.canUseAnimatedThemes(context)
    val customList = remember(CustomThemeStore.revision) { CustomThemeStore.list(context) }

    val realNotes = remember(notes) {
        (notes ?: readLocalNotesWithMigration(context)).filter { !it.isDeleted }
    }
    val realCategories = remember(categories) {
        categories ?: readCategories(context)
    }
    val enabledPlugins = remember {
        PluginManager.installed(context).filter { it.enabled }
    }

    var selectedTile by remember { mutableStateOf<HubTileKind?>(null) }
    var tikTokFeed by remember { mutableStateOf<TikTokFeedLaunch?>(null) }
    var pendingUploadUri by remember { mutableStateOf<Uri?>(null) }
    var plusGateInfo by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun openTikTokPreview(list: List<NoteThemeSpec>, tapped: NoteThemeSpec) {
        val safeList = list.ifEmpty { NoteThemes.all }
        val idx = safeList.indexOfFirst { it.id == tapped.id }.coerceAtLeast(0)
        tikTokFeed = TikTokFeedLaunch(safeList, idx)
    }

    BackHandler {
        when {
            pendingUploadUri != null -> pendingUploadUri = null
            tikTokFeed != null -> tikTokFeed = null
            selectedTile != null -> selectedTile = null
            else -> onBack()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pendingUploadUri = uri
    }
    val gifPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingUploadUri = uri
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingUploadUri = uri
    }

    val appBgTheme = remember(settings.appBackgroundTheme, CustomThemeStore.revision) {
        NoteThemes.find(settings.appBackgroundTheme)
    }
    val accent = appBgTheme?.accentColor ?: accentColor(settings.accent)
    val headerColor = if (appBgTheme != null) {
        mixColors(appBgTheme.surfaceTint, accent, 0.14f)
    } else {
        roleColor(settings.headerColor, mixColors(MaterialTheme.colorScheme.surface, accent, 0.14f))
    }
    val headerBottom = mixColors(headerColor, Color.Black, 0.16f)
    val headerContent = if (appBgTheme != null) appBgTheme.textColor else contrastColor(headerColor)
    val headerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

    val headerAnim = rememberInfiniteTransition(label = "hub-header-glow")
    val headerGlowPhase by headerAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing), RepeatMode.Restart),
        label = "hub-glow-phase"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, headerShape, clip = false)
                .clip(headerShape)
                .background(Brush.verticalGradient(listOf(headerColor, headerBottom)))
        ) {
            Canvas(Modifier.matchParentSize()) {
                val gx = size.width * (0.76f + 0.16f * sin(headerGlowPhase * 2f * PI.toFloat()))
                val gy = size.height * 0.18f
                val rad = maxOf(size.width * 0.55f, 1f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(gx, gy),
                        radius = rad
                    ),
                    radius = rad,
                    center = Offset(gx, gy)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = headerContent.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable {
                        when {
                            pendingUploadUri != null -> pendingUploadUri = null
                            selectedTile != null -> selectedTile = null
                            else -> onBack()
                        }
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = headerContent, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    val topTitle = when {
                        pendingUploadUri != null -> "Настройка своего фона"
                        selectedTile != null -> selectedTile!!.title
                        else -> "Хаб фонов"
                    }
                    Text(
                        topTitle,
                        color = headerContent,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (selectedTile != null) "${target.title} · нажмите для полноэкранного вида"
                        else "${target.title} · свайп-лента предпросмотра",
                        color = headerContent.copy(alpha = 0.74f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (currentThemeId.isNotBlank() && pendingUploadUri == null) {
                    TextButton(onClick = {
                        onSelectTheme("")
                        Toast.makeText(context, "Установлен обычный фон", Toast.LENGTH_SHORT).show()
                        onBack()
                    }) {
                        Text("Сброс", color = headerContent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        val currentStage = when {
            pendingUploadUri != null -> "upload"
            selectedTile != null -> "cat:${selectedTile!!.name}"
            else -> "hub"
        }

        AnimatedContent(
            targetState = currentStage,
            modifier = Modifier.fillMaxWidth().weight(1f).navigationBarsPadding(),
            transitionSpec = {
                (fadeIn(tween(260, easing = HubEase)) + slideInHorizontally(tween(280, easing = HubEase)) { it / 10 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { -it / 14 })
            },
            label = "hub-nav"
        ) { stage ->
            when {
                stage == "upload" && pendingUploadUri != null -> {
                    CustomBgConfigureView(
                        uri = pendingUploadUri!!,
                        onCancel = { pendingUploadUri = null },
                        onSaveAndApply = { title, fitMode, isDark ->
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) {
                                    runCatching {
                                        CustomThemeStore.saveFromUri(context, pendingUploadUri!!, title, fitMode, isDark)
                                    }
                                }
                                saved.onSuccess { entry ->
                                    pendingUploadUri = null
                                    onSelectTheme(entry.id)
                                    Toast.makeText(context, "Фон «${entry.title}» сохранён и применён!", Toast.LENGTH_SHORT).show()
                                    onBack()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Ошибка: ${err.message ?: "не удалось сохранить"}", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    )
                }

                stage == "cat:${HubTileKind.CUSTOM.name}" -> {
                    val customSpecs = remember(customList) { customList.map { it.toNoteThemeSpec() } }
                    CustomBackgroundsHubView(
                        customEntries = customList,
                        currentThemeId = currentThemeId,
                        isPlusActive = isPlus,
                        animateThemes = effectiveAnimate,
                        onPickPhoto = {
                            if (!isPlus) {
                                plusGateInfo = "Свой фон из галереи" to
                                        "Загрузка своих фото, GIF-анимаций и видео на фон входит в «Заметки +»."
                            } else {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        },
                        onPickGif = {
                            if (!isPlus) {
                                plusGateInfo = "Анимированный фон (GIF/WebP)" to
                                        "Загрузка анимированных GIF и WebP на фон входит в «Заметки +»."
                            } else {
                                gifPicker.launch(arrayOf("image/gif", "image/webp", "image/*"))
                            }
                        },
                        onPickVideo = {
                            if (!isPlus) {
                                plusGateInfo = "Видеофон (MP4)" to
                                        "Загрузка зацикленных видео-фонов (MP4) входит в «Заметки +»."
                            } else {
                                videoPicker.launch(arrayOf("video/mp4", "video/*"))
                            }
                        },
                        onPreviewCustom = { entry ->
                            openTikTokPreview(customSpecs, entry.toNoteThemeSpec())
                        },
                        onDeleteCustom = { entry ->
                            CustomThemeStore.delete(context, entry.id)
                            if (currentThemeId == entry.id) onSelectTheme("")
                        }
                    )
                }

                stage.startsWith("cat:") && selectedTile != null -> {
                    val tile = selectedTile!!
                    val themesForTile = remember(tile, customList) {
                        when (tile) {
                            HubTileKind.ALL -> NoteThemes.all + customList.map { it.toNoteThemeSpec() }
                            HubTileKind.PLUS -> NoteThemes.all.filter { it.isPlus } + customList.map { it.toNoteThemeSpec() }
                            HubTileKind.NATURE -> NoteThemes.all.filter { it.category == NoteThemeCategory.NATURE }
                            HubTileKind.COZY -> NoteThemes.all.filter { it.category == NoteThemeCategory.COZY }
                            HubTileKind.SPACE -> NoteThemes.all.filter { it.category == NoteThemeCategory.SPACE }
                            HubTileKind.CUSTOM -> customList.map { it.toNoteThemeSpec() }
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(themesForTile, key = { _, item -> item.id.ifBlank { "default" } }) { idx, spec ->
                            ThemeCatalogGridCard(
                                spec = spec,
                                index = idx,
                                settings = settings,
                                isSelected = currentThemeId == spec.id,
                                isPlusActive = isPlus,
                                animated = effectiveAnimate,
                                onClick = { openTikTokPreview(themesForTile, spec) }
                            )
                        }
                    }
                }

                else -> {
                    val tiles = HubTileKind.entries
                    val currentSpec = remember(currentThemeId, CustomThemeStore.revision) {
                        NoteThemes.find(currentThemeId) ?: NoteThemes.all.first()
                    }
                    val allAvailableThemes = remember(customList) {
                        NoteThemes.all + customList.map { it.toNoteThemeSpec() }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ActiveThemeHeroBanner(
                            spec = currentSpec,
                            target = target,
                            settings = settings,
                            animated = effectiveAnimate,
                            accent = accent,
                            onPreviewClick = { openTikTokPreview(allAvailableThemes, currentSpec) }
                        )

                        for (rowIndex in 0 until (tiles.size + 1) / 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val leftIdx = rowIndex * 2
                                val rightIdx = leftIdx + 1
                                HubSquareTile(
                                    kind = tiles[leftIdx],
                                    index = leftIdx,
                                    countBadge = tileCountText(tiles[leftIdx], customList.size),
                                    animated = effectiveAnimate,
                                    onClick = { selectedTile = tiles[leftIdx] },
                                    modifier = Modifier.weight(1f)
                                )
                                if (rightIdx < tiles.size) {
                                    HubSquareTile(
                                        kind = tiles[rightIdx],
                                        index = rightIdx,
                                        countBadge = tileCountText(tiles[rightIdx], customList.size),
                                        animated = effectiveAnimate,
                                        onClick = { selectedTile = tiles[rightIdx] },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    tikTokFeed?.let { launch ->
        TikTokThemePreviewDialog(
            themes = launch.themes,
            initialIndex = launch.startIndex,
            currentThemeId = currentThemeId,
            target = target,
            settings = settings,
            previewNote = previewNote,
            realNotes = realNotes,
            realCategories = realCategories,
            enabledPlugins = enabledPlugins,
            isPlusActive = isPlus,
            onEnableAnimationsInSettings = if (onSettingsChange != null && isPlus && !settings.animateNoteThemes) {
                {
                    onSettingsChange(settings.copy(animateNoteThemes = true))
                    Toast.makeText(context, "Живые фоны включены в настройках", Toast.LENGTH_SHORT).show()
                }
            } else null,
            onApplyTheme = { chosenSpec ->
                if (chosenSpec.isPlus && !isPlus) {
                    plusGateInfo = "Тема «${chosenSpec.title}»" to
                            "Эксклюзивная тема «${chosenSpec.title}» входит в «Заметки +». В предпросмотре вы можете оценить её вживую, а с подпиской или ключом она откроется полностью."
                } else {
                    onSelectTheme(chosenSpec.id)
                    Toast.makeText(context, "Тема «${chosenSpec.title}» применена!", Toast.LENGTH_SHORT).show()
                    tikTokFeed = null
                    onBack()
                }
            },
            onDeleteCustom = { customId ->
                CustomThemeStore.delete(context, customId)
                if (currentThemeId == customId) onSelectTheme("")
                Toast.makeText(context, "Свой фон удалён", Toast.LENGTH_SHORT).show()
                val updated = launch.themes.filterNot { it.id == customId }
                if (updated.isEmpty()) {
                    tikTokFeed = null
                } else {
                    tikTokFeed = TikTokFeedLaunch(updated, 0)
                }
            },
            onDismiss = { tikTokFeed = null }
        )
    }

    plusGateInfo?.let { (featName, featDesc) ->
        NotesPlusGateDialog(
            featureName = featName,
            featureDescription = featDesc,
            themeId = tikTokFeed?.themes?.getOrNull(tikTokFeed!!.startIndex)?.id ?: currentThemeId,
            animateBackground = effectiveAnimate,
            onOpenPlusScreen = {
                plusGateInfo = null
                tikTokFeed = null
                onOpenPlus()
            },
            onDismiss = { plusGateInfo = null }
        )
    }
}

/**
 * Полноэкранный TikTok-предпросмотр тем и фонов:
 * - Вертикальный свайп (и колёсико мыши) — переключение между темами
 * - Горизонтальный свайп + 2 белые точки внизу — 1-я: Главный экран, 2-я: Интерактивная заметка (без сохранения и ИИ)
 */
@Composable
private fun TikTokThemePreviewDialog(
    themes: List<NoteThemeSpec>,
    initialIndex: Int,
    currentThemeId: String,
    target: ThemeHubTarget,
    settings: AppSettings,
    previewNote: Note?,
    realNotes: List<Note>,
    realCategories: List<String>,
    enabledPlugins: List<PluginMeta>,
    isPlusActive: Boolean,
    onEnableAnimationsInSettings: (() -> Unit)?,
    onApplyTheme: (NoteThemeSpec) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val swipeThresholdPx = remember(density) { with(density) { 42.dp.toPx() } }
    val safeInitial = initialIndex.coerceIn(0, (themes.size - 1).coerceAtLeast(0))
    val verticalState = rememberPagerState(initialPage = safeInitial, pageCount = { themes.size })
    val initialMode = if (target == ThemeHubTarget.NOTE) PreviewAppMode.NOTE else PreviewAppMode.MAIN
    var previewMode by remember { mutableStateOf(initialMode) }
    var previewAnimated by remember { mutableStateOf(true) }
    var lastWheelAt by remember { mutableLongStateOf(0L) }
    var showSwipeHint by remember { mutableStateOf(true) }

    val seedNote = remember(previewNote, realNotes) {
        val candidate = previewNote ?: realNotes.firstOrNull { !it.isLocked }
        if (candidate != null && !candidate.isLocked) candidate else Note(
            id = "sandbox-seed",
            category = realCategories.firstOrNull() ?: "Важное",
            title = "План на неделю и покупки",
            body = "Это интерактивный предпросмотр заметки — нажимайте на текст, таблицы и галочки, ничего не сохранится.",
            updatedAt = System.currentTimeMillis(),
            checklist = listOf(
                NoteChecklistItem(text = "Проверить читаемость текста", checked = true),
                NoteChecklistItem(text = "Потыкать список дел", checked = false)
            ),
            tables = listOf(
                NoteTable(
                    cells = listOf(
                        listOf("День", "Задача", "Статус"),
                        listOf("Пн", "Идея", "Готово"),
                        listOf("Ср", "Покупки", "В плане")
                    )
                )
            )
        )
    }
    val sandboxNoteState = remember(seedNote.id) { InteractivePreviewNoteState(seedNote) }

    LaunchedEffect(Unit) {
        delay(2700)
        showSwipeHint = false
    }
    LaunchedEffect(verticalState.currentPage, previewMode) {
        if (verticalState.currentPage != safeInitial || previewMode != initialMode) {
            showSwipeHint = false
        }
    }

    val liveDotPulse = rememberInfiniteTransition(label = "tiktok-live-dot")
    val liveDotAlpha by liveDotPulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(820), RepeatMode.Reverse),
        label = "tiktok-dot-alpha"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val currentSpec = themes.getOrNull(verticalState.currentPage) ?: NoteThemes.all.first()
        val isCustom = currentSpec.id.startsWith(CustomThemeStore.PREFIX)
        val isCurrent = currentSpec.id == currentThemeId

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(themes.size) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Scroll) {
                                val dy = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                                val now = System.currentTimeMillis()
                                if (abs(dy) > 0.05f && now - lastWheelAt > 250L) {
                                    lastWheelAt = now
                                    val next = if (dy > 0f) {
                                        (verticalState.currentPage + 1).coerceAtMost(themes.lastIndex)
                                    } else {
                                        (verticalState.currentPage - 1).coerceAtLeast(0)
                                    }
                                    if (next != verticalState.currentPage) {
                                        scope.launch { verticalState.animateScrollToPage(next) }
                                    }
                                }
                            }
                        }
                    }
                }
                .pointerInput(swipeThresholdPx) {
                    var dragAccum = 0f
                    var switched = false
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragAccum = 0f
                            switched = false
                        },
                        onDragEnd = {
                            dragAccum = 0f
                            switched = false
                        },
                        onDragCancel = {
                            dragAccum = 0f
                            switched = false
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            if (!switched) {
                                dragAccum += dragAmount
                                if (dragAccum <= -swipeThresholdPx && previewMode == PreviewAppMode.MAIN) {
                                    previewMode = PreviewAppMode.NOTE
                                    switched = true
                                } else if (dragAccum >= swipeThresholdPx && previewMode == PreviewAppMode.NOTE) {
                                    previewMode = PreviewAppMode.MAIN
                                    switched = true
                                }
                            }
                        }
                    )
                }
        ) {
            VerticalPager(
                state = verticalState,
                beyondViewportPageCount = 1,
                flingBehavior = PagerDefaults.flingBehavior(
                    state = verticalState,
                    pagerSnapDistance = PagerSnapDistance.atMost(1),
                    snapPositionalThreshold = 0.20f
                ),
                modifier = Modifier.fillMaxSize()
            ) { vPage ->
                val spec = themes[vPage]
                val isVisiblePage = vPage == verticalState.currentPage
                val isDefaultTheme = spec.id.isBlank()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isDefaultTheme) MaterialTheme.colorScheme.background else spec.surfaceTint)
                ) {
                    if (!isDefaultTheme) {
                        NoteThemeCanvas(
                            themeId = spec.id,
                            isMiniPreview = false,
                            animated = previewAnimated && isVisiblePage,
                            modifier = Modifier.matchParentSize()
                        )
                    }

                    AnimatedContent(
                        targetState = previewMode,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            val toNote = targetState == PreviewAppMode.NOTE
                            (fadeIn(tween(220)) + slideInHorizontally(tween(260, easing = HubEase)) {
                                if (toNote) it / 3 else -it / 3
                            }) togetherWith (fadeOut(tween(170)) + slideOutHorizontally(tween(220, easing = HubEase)) {
                                if (toNote) -it / 4 else it / 4
                            })
                        },
                        label = "preview-mode-switch"
                    ) { mode ->
                        RealAppThemePreviewContent(
                            spec = spec,
                            mode = mode,
                            settings = settings,
                            sandboxNote = sandboxNoteState,
                            seedNote = seedNote,
                            realNotes = realNotes,
                            realCategories = realCategories,
                            enabledPlugins = enabledPlugins,
                            animated = previewAnimated && isVisiblePage,
                            drawBackground = false
                        )
                    }
                }
            }

            // Компактная верхняя плашка
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xAA101512),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            "${verticalState.currentPage + 1}/${themes.size}",
                            color = NotesPlusGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            currentSpec.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (currentSpec.isPlus) {
                            PlusBadgeChip(label = if (isPlusActive) "PLUS" else "✦")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xAA101512),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable {
                            previewAnimated = !previewAnimated
                            if (previewAnimated && onEnableAnimationsInSettings != null) {
                                onEnableAnimationsInSettings()
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (previewAnimated) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF7CE8A5).copy(alpha = liveDotAlpha))
                                )
                            }
                            Text(
                                if (previewAnimated) "Живой" else "Статика",
                                color = if (previewAnimated) NotesPlusGoldSoft else Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xAA101512),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }

            // Плавная подсказка навигации при первом открытии
            AnimatedVisibility(
                visible = showSwipeHint,
                enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.92f),
                exit = fadeOut(tween(420)) + scaleOut(targetScale = 0.94f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 114.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xBD0D120F),
                    border = BorderStroke(0.8.dp, NotesPlusGold.copy(alpha = 0.48f))
                ) {
                    Text(
                        "⇅ Листай темы вверх/вниз · ⇄ Главный / Заметка",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = NotesPlusGoldSoft,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Нижняя зона: 2 белые точки (пипетки) + компактная кнопка «Применить»
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0x9E0D120F),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            PreviewAppMode.MAIN to "Главный экран",
                            PreviewAppMode.NOTE to "В заметке"
                        ).forEach { (modeItem, pageLabel) ->
                            val active = previewMode == modeItem
                            val dotWidth by animateDpAsState(
                                targetValue = if (active) 22.dp else 8.dp,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "dot-w-${modeItem.name}"
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { previewMode = modeItem }
                                    .padding(horizontal = 3.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(dotWidth)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(if (active) Color.White else Color.White.copy(alpha = 0.42f))
                                )
                                if (active) {
                                    Text(
                                        pageLabel,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xCC111613),
                    border = BorderStroke(
                        1.dp,
                        if (currentSpec.isPlus) NotesPlusGold.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.18f)
                    ),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isCustom) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFF8A80).copy(alpha = 0.18f),
                                modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onDeleteCustom(currentSpec.id) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Удалить", tint = Color(0xFFFF8A80), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Button(
                            onClick = { onApplyTheme(currentSpec) },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(13.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (currentSpec.isPlus && !isPlusActive) NotesPlusGold else MaterialTheme.colorScheme.primary,
                                contentColor = if (currentSpec.isPlus && !isPlusActive) Color(0xFF1A140B) else contrastColor(MaterialTheme.colorScheme.primary)
                            )
                        ) {
                            Text(
                                when {
                                    currentSpec.isPlus && !isPlusActive -> "✦ Открыть через «Заметки +»"
                                    isCurrent -> "✓ Применено (${target.title.lowercase()})"
                                    else -> "Применить «${currentSpec.title}»"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveThemeHeroBanner(
    spec: NoteThemeSpec,
    target: ThemeHubTarget,
    settings: AppSettings,
    animated: Boolean,
    accent: Color,
    onPreviewClick: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "hub-hero-pulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "hub-hero-glow"
    )
    val sweep by pulse.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(3800, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "hub-hero-sweep"
    )
    val thumbAccent = if (spec.id.isBlank()) accent else spec.accentColor

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, thumbAccent.copy(alpha = glowAlpha)),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onPreviewClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val x = size.width * sweep
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, thumbAccent.copy(alpha = 0.08f), Color.Transparent),
                        start = Offset(x - size.width * 0.22f, 0f),
                        end = Offset(x + size.width * 0.22f, size.height)
                    )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(thumbAccent.copy(alpha = 0.14f), Color.Transparent)
                        )
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 50.dp, height = 64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.2.dp, thumbAccent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                ) {
                    if (spec.id.isBlank()) {
                        DefaultThemeMiniSkeleton(settings)
                    } else {
                        NoteThemeCanvas(spec.id, isMiniPreview = true, animated = animated)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "СЕЙЧАС АКТИВНА",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = thumbAccent,
                            letterSpacing = 0.6.sp
                        )
                        if (animated && spec.id.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = thumbAccent.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    "LIVE",
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    color = thumbAccent,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    Text(
                        spec.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${target.title} · открыть TikTok-ленту тем",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = thumbAccent.copy(alpha = 0.16f)
                ) {
                    Text(
                        "Лента ›",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = thumbAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun tileCountText(kind: HubTileKind, customCount: Int): String = when (kind) {
    HubTileKind.ALL -> "${NoteThemes.all.size + customCount} тем"
    HubTileKind.PLUS -> "${NoteThemes.all.count { it.isPlus } + customCount} сцен"
    HubTileKind.NATURE -> "${NoteThemes.all.count { it.category == NoteThemeCategory.NATURE }} тем"
    HubTileKind.COZY -> "${NoteThemes.all.count { it.category == NoteThemeCategory.COZY }} тем"
    HubTileKind.SPACE -> "${NoteThemes.all.count { it.category == NoteThemeCategory.SPACE }} тем"
    HubTileKind.CUSTOM -> if (customCount > 0) "Своих: $customCount" else "Загрузить"
}

@Composable
private fun HubSquareTile(
    kind: HubTileKind,
    index: Int,
    countBadge: String,
    animated: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(kind) {
        delay(index * 55L)
        appear.animateTo(1f, spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow))
    }

    val floatPhase = if (animated) {
        rememberInfiniteTransition(label = "tile-bob-$index").animateFloat(
            initialValue = -2.5f,
            targetValue = 2.5f,
            animationSpec = infiniteRepeatable(
                tween(2400 + index * 240, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "tile-bob-y"
        ).value
    } else 0f

    val shape = RoundedCornerShape(24.dp)
    val cardBg = mixColors(MaterialTheme.colorScheme.surface, kind.tint, 0.14f)
    val borderCol = mixColors(MaterialTheme.colorScheme.outlineVariant, kind.tint, 0.42f)

    Surface(
        modifier = modifier
            .aspectRatio(0.95f)
            .graphicsLayer {
                val p = appear.value.coerceIn(0f, 1.1f)
                alpha = p.coerceIn(0f, 1f)
                val s = 0.90f + 0.10f * p
                scaleX = s
                scaleY = s
                translationY = (1f - p.coerceIn(0f, 1f)) * 20.dp.toPx()
            }
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = cardBg,
        border = BorderStroke(1.dp, borderCol.copy(alpha = 0.58f)),
        tonalElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(kind.tint.copy(alpha = 0.20f), Color.Transparent)
                    )
                )
        ) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxWidth(0.56f)
                    .aspectRatio(1f)
                    .graphicsLayer { translationY = floatPhase.dp.toPx() }
            ) {
                drawHubTileCornerArtwork(kind, kind.tint)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(15.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        kind.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        kind.subtitle,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = kind.tint.copy(alpha = 0.22f)
                    ) {
                        Text(
                            countBadge,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (kind == HubTileKind.PLUS || kind == HubTileKind.CUSTOM) {
                        PlusBadgeChip()
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawHubTileCornerArtwork(kind: HubTileKind, tint: Color) {
    val w = size.width
    val h = size.height
    when (kind) {
        HubTileKind.NATURE -> {
            val hill = Path().apply {
                moveTo(w * 0.15f, h)
                quadraticBezierTo(w * 0.55f, h * 0.62f, w, h * 0.72f)
                lineTo(w, h)
                close()
            }
            drawPath(hill, tint.copy(alpha = 0.26f))
            val blades = listOf(0.42f to 0.45f, 0.56f to 0.32f, 0.70f to 0.38f, 0.84f to 0.26f)
            blades.forEachIndexed { idx, (bx, topY) ->
                val p = Path().apply {
                    moveTo(w * bx, h)
                    quadraticBezierTo(
                        w * (bx - 0.08f + (idx % 2) * 0.12f),
                        h * ((1f + topY) * 0.52f),
                        w * (bx + (if (idx % 2 == 0) 0.08f else -0.06f)),
                        h * topY
                    )
                }
                drawPath(p, tint.copy(alpha = 0.68f), style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
            }
            drawCircle(Color(0xFFFDE68A).copy(alpha = 0.78f), 4.dp.toPx(), Offset(w * 0.64f, h * 0.46f))
        }

        HubTileKind.PLUS -> {
            drawCircle(tint.copy(alpha = 0.16f), w * 0.42f, Offset(w * 0.84f, h * 0.84f))
            val arc = Path().apply {
                moveTo(w * 0.22f, h * 0.84f)
                quadraticBezierTo(w * 0.52f, h * 0.50f, w * 0.76f, h * 0.40f)
            }
            drawPath(arc, tint.copy(alpha = 0.58f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
            fun star(cx: Float, cy: Float, r: Float, alpha: Float) {
                val p = Path().apply {
                    moveTo(cx, cy - r)
                    quadraticBezierTo(cx, cy, cx + r, cy)
                    quadraticBezierTo(cx, cy, cx, cy + r)
                    quadraticBezierTo(cx, cy, cx - r, cy)
                    quadraticBezierTo(cx, cy, cx, cy - r)
                    close()
                }
                drawPath(p, tint.copy(alpha = alpha))
            }
            star(w * 0.74f, h * 0.40f, w * 0.16f, 0.86f)
            star(w * 0.48f, h * 0.68f, w * 0.09f, 0.62f)
            star(w * 0.84f, h * 0.72f, w * 0.11f, 0.68f)
        }

        HubTileKind.COZY -> {
            val cup = Path().apply {
                moveTo(w * 0.36f, h * 0.58f)
                lineTo(w * 0.84f, h * 0.58f)
                cubicTo(w * 0.82f, h * 0.94f, w * 0.38f, h * 0.94f, w * 0.36f, h * 0.58f)
                close()
            }
            drawPath(cup, tint.copy(alpha = 0.40f))
            drawArc(
                color = tint.copy(alpha = 0.58f),
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.76f, h * 0.63f),
                size = Size(w * 0.18f, h * 0.20f),
                style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round)
            )
            listOf(0.48f, 0.62f, 0.74f).forEachIndexed { idx, sx ->
                val steam = Path().apply {
                    moveTo(w * sx, h * 0.52f)
                    quadraticBezierTo(w * (sx - 0.06f), h * 0.38f, w * (sx + 0.03f), h * (0.26f + idx * 0.03f))
                }
                drawPath(steam, tint.copy(alpha = 0.55f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            }
        }

        HubTileKind.SPACE -> {
            val cx = w * 0.68f
            val cy = h * 0.68f
            val r = w * 0.21f
            drawCircle(tint.copy(alpha = 0.36f), r, Offset(cx, cy))
            rotate(-22f, Offset(cx, cy)) {
                drawOval(
                    color = tint.copy(alpha = 0.72f),
                    topLeft = Offset(cx - r * 1.65f, cy - r * 0.42f),
                    size = Size(r * 3.3f, r * 0.84f),
                    style = Stroke(2.2.dp.toPx())
                )
            }
            drawCircle(Color.White.copy(alpha = 0.68f), 2.4.dp.toPx(), Offset(w * 0.34f, h * 0.50f))
            drawCircle(tint.copy(alpha = 0.72f), 2.8.dp.toPx(), Offset(w * 0.56f, h * 0.28f))
            drawCircle(Color.White.copy(alpha = 0.55f), 1.8.dp.toPx(), Offset(w * 0.86f, h * 0.36f))
        }

        HubTileKind.ALL -> {
            val pivot = Offset(w * 0.82f, h * 0.88f)
            listOf(-62f, -38f, -14f).forEachIndexed { idx, ang ->
                rotate(ang, pivot) {
                    drawRoundRect(
                        color = tint.copy(alpha = 0.26f + idx * 0.14f),
                        topLeft = Offset(w * 0.54f, h * 0.36f),
                        size = Size(w * 0.28f, h * 0.54f),
                        cornerRadius = CornerRadius(8.dp.toPx())
                    )
                }
            }
        }

        HubTileKind.CUSTOM -> {
            rotate(-10f, Offset(w * 0.66f, h * 0.66f)) {
                drawRoundRect(
                    color = tint.copy(alpha = 0.26f),
                    topLeft = Offset(w * 0.32f, h * 0.38f),
                    size = Size(w * 0.56f, h * 0.50f),
                    cornerRadius = CornerRadius(10.dp.toPx())
                )
                drawRoundRect(
                    color = tint.copy(alpha = 0.68f),
                    topLeft = Offset(w * 0.32f, h * 0.38f),
                    size = Size(w * 0.56f, h * 0.50f),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(2.dp.toPx())
                )
                val hills = Path().apply {
                    moveTo(w * 0.36f, h * 0.82f)
                    lineTo(w * 0.52f, h * 0.62f)
                    lineTo(w * 0.64f, h * 0.74f)
                    lineTo(w * 0.74f, h * 0.56f)
                    lineTo(w * 0.84f, h * 0.82f)
                }
                drawPath(hills, tint.copy(alpha = 0.78f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(tint.copy(alpha = 0.82f), 4.dp.toPx(), Offset(w * 0.46f, h * 0.50f))
            }
        }
    }
}

@Composable
private fun DefaultThemeMiniSkeleton(settings: AppSettings) {
    val accent = accentColor(settings.accent)
    val bg = MaterialTheme.colorScheme.background
    val header = roleColor(settings.headerColor, mixColors(MaterialTheme.colorScheme.surface, accent, 0.14f))
    val card = roleColor(settings.noteColor, MaterialTheme.colorScheme.surface)
    Column(
        modifier = Modifier.fillMaxSize().background(bg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(bottomStart = 7.dp, bottomEnd = 7.dp))
                .background(header)
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(card)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(card.copy(alpha = 0.78f))
            )
        }
    }
}

@Composable
private fun ThemeCatalogGridCard(
    spec: NoteThemeSpec,
    index: Int,
    settings: AppSettings,
    isSelected: Boolean,
    isPlusActive: Boolean,
    animated: Boolean,
    onClick: () -> Unit
) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(spec.id) {
        delay((index.coerceAtMost(10)) * 32L)
        appear.animateTo(1f, tween(280, easing = HubEase))
    }

    val accent = MaterialTheme.colorScheme.primary
    val borderCol = when {
        isSelected -> accent
        spec.isPlus -> NotesPlusGold.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.72f)
            .graphicsLayer {
                val p = appear.value
                alpha = p
                val s = 0.94f + 0.06f * p
                scaleX = s
                scaleY = s
                translationY = (1f - p) * 14.dp.toPx()
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(if (isSelected) 2.5.dp else 1.2.dp, borderCol),
        shadowElevation = if (isSelected) 6.dp else 2.dp
    ) {
        Box(Modifier.fillMaxSize()) {
            if (spec.id.isBlank()) {
                DefaultThemeMiniSkeleton(settings)
            } else {
                NoteThemeCanvas(
                    themeId = spec.id,
                    isMiniPreview = true,
                    animated = animated
                )
            }

            if (spec.id.isNotBlank()) {
                val miniCardBg = if (spec.isDark) Color.Black.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.78f)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = miniCardBg,
                    border = BorderStroke(0.8.dp, spec.accentColor.copy(alpha = 0.38f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 12.dp)
                        .fillMaxWidth()
                ) {
                    Column(Modifier.padding(horizontal = 9.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Идеи",
                            color = spec.textColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            "Короткая заметка",
                            color = spec.mutedColor,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (spec.isPlus) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xCC1B150B),
                        border = BorderStroke(0.8.dp, NotesPlusGold.copy(alpha = 0.85f))
                    ) {
                        Text(
                            if (isPlusActive) "✦ PLUS" else "✦ ПРЕВЬЮ",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            color = NotesPlusGold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x88101612)
                    ) {
                        Text(
                            if (spec.id.isBlank()) "База" else if (spec.isDark) "Тёмная" else "Светлая",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = contrastColor(accent), modifier = Modifier.size(14.dp))
                    }
                } else if (animated && spec.id.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color(0x88101612)
                    ) {
                        Text(
                            "LIVE",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            color = Color(0xFF7CE8A5),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(11.dp)
            ) {
                Text(
                    spec.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (spec.description.isNotBlank()) {
                    Text(
                        spec.description,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewShirtIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(15.dp)) {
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
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun RealAppThemePreviewContent(
    spec: NoteThemeSpec,
    mode: PreviewAppMode,
    settings: AppSettings,
    sandboxNote: InteractivePreviewNoteState,
    seedNote: Note,
    realNotes: List<Note>,
    realCategories: List<String>,
    enabledPlugins: List<PluginMeta>,
    animated: Boolean,
    drawBackground: Boolean = true
) {
    val isDefaultTheme = spec.id.isBlank()
    val defaultBg = MaterialTheme.colorScheme.background
    val defaultSurface = MaterialTheme.colorScheme.surface
    val defaultSurfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val defaultText = MaterialTheme.colorScheme.onBackground
    val defaultMuted = MaterialTheme.colorScheme.onSurfaceVariant
    val defaultAccent = accentColor(settings.accent)

    val activeAccent = if (isDefaultTheme) defaultAccent else spec.accentColor
    val bgColor = if (isDefaultTheme) defaultBg else spec.surfaceTint
    val textColor = if (isDefaultTheme) defaultText else spec.textColor
    val mutedColor = if (isDefaultTheme) defaultMuted else spec.mutedColor

    val sampleMainNotes = remember {
        listOf(
            Note(
                id = "sample-1",
                category = "Важное",
                title = "План на неделю и покупки",
                body = "Забрать посылку на почте, позвонить родителям и подготовить всё необходимое к выходным.",
                updatedAt = System.currentTimeMillis() - 1800_000L,
                isFavorite = true,
                checklist = listOf(
                    NoteChecklistItem(text = "Свежие фрукты и овощи", checked = true),
                    NoteChecklistItem(text = "Забрать документы", checked = false)
                )
            ),
            Note(
                id = "sample-2",
                category = "Важное",
                title = "Идеи подарков",
                body = "Тёплый плед, книга с рецептами или набор ароматного чая.",
                updatedAt = System.currentTimeMillis() - 86400_000L,
                isFavorite = false
            ),
            Note(
                id = "sample-3",
                category = "Важное",
                title = "Личные пароли",
                body = "",
                updatedAt = System.currentTimeMillis() - 172800_000L,
                isLocked = true
            )
        )
    }

    val categoriesToShow = remember(realCategories) {
        if (realCategories.isNotEmpty()) realCategories else listOf("Важное", "Идеи", "Покупки")
    }
    val activeCategory = sandboxNote.category.takeIf { it in categoriesToShow } ?: categoriesToShow.first()

    val notesForMain = remember(realNotes, activeCategory, sampleMainNotes) {
        val inCat = realNotes.filter { it.category == activeCategory }
        when {
            inCat.isNotEmpty() -> inCat.take(4)
            realNotes.isNotEmpty() -> realNotes.take(4)
            else -> sampleMainNotes
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (drawBackground) Modifier.background(bgColor) else Modifier)
    ) {
        if (drawBackground && !isDefaultTheme) {
            NoteThemeCanvas(
                themeId = spec.id,
                isMiniPreview = false,
                animated = animated,
                modifier = Modifier.matchParentSize()
            )
        }

        when (mode) {
            PreviewAppMode.MAIN -> {
                if (!isDefaultTheme) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(spec.surfaceTint.copy(alpha = if (spec.isDark) 0.18f else 0.14f))
                    )
                }
                val sectionBase = if (!isDefaultTheme) activeAccent else roleColor(settings.sectionColor, defaultAccent)
                val headerColor = if (!isDefaultTheme) {
                    mixColors(spec.surfaceTint, activeAccent, 0.14f)
                } else {
                    roleColor(settings.headerColor, mixColors(defaultSurface, defaultAccent, 0.14f))
                }
                val headerBottom = mixColors(headerColor, Color.Black, 0.16f)
                val headerContent = if (!isDefaultTheme) spec.textColor else contrastColor(headerColor)
                val headerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                val fabColor = if (!isDefaultTheme) activeAccent else roleColor(settings.addButtonColor, defaultAccent)
                val activeCount = if (realNotes.isNotEmpty()) realNotes.size else sampleMainNotes.size
                val favCount = if (realNotes.isNotEmpty()) realNotes.count { it.isFavorite } else 1

                Box(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isDefaultTheme) Modifier.shadow(12.dp, headerShape, clip = false)
                                    else Modifier
                                )
                                .clip(headerShape)
                                .background(
                                    Brush.verticalGradient(
                                        if (!isDefaultTheme) {
                                            val topA = if (spec.isDark) 0.40f else 0.56f
                                            val botA = if (spec.isDark) 0.18f else 0.30f
                                            listOf(
                                                spec.surfaceTint.copy(alpha = topA),
                                                spec.surfaceTint.copy(alpha = botA)
                                            )
                                        } else {
                                            listOf(headerColor, headerBottom)
                                        }
                                    )
                                )
                                .then(
                                    if (!isDefaultTheme) {
                                        Modifier.border(
                                            0.8.dp,
                                            headerContent.copy(alpha = 0.16f),
                                            headerShape
                                        )
                                    } else Modifier
                                )
                        ) {
                            Canvas(Modifier.matchParentSize()) {
                                drawCircle(
                                    Brush.radialGradient(
                                        listOf(activeAccent.copy(alpha = 0.22f), Color.Transparent),
                                        center = Offset(size.width * 0.90f, size.height * 0.15f),
                                        radius = maxOf(size.width * 0.55f, 1f)
                                    ),
                                    radius = maxOf(size.width * 0.55f, 1f),
                                    center = Offset(size.width * 0.90f, size.height * 0.15f)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(top = 54.dp, bottom = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "Мои заметки",
                                            color = headerContent,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        if (settings.showHeaderStats) {
                                            Spacer(Modifier.height(3.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Surface(shape = RoundedCornerShape(8.dp), color = headerContent.copy(alpha = 0.10f)) {
                                                    Text(
                                                        "Заметок: $activeCount",
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                        color = headerContent.copy(alpha = 0.85f),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                                if (favCount > 0) {
                                                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFFFFC857).copy(alpha = 0.18f)) {
                                                        Text(
                                                            "★ $favCount",
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                            color = if (headerContent == Color.White) Color(0xFFFFDF8E) else Color(0xFF8A5D00),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (settings.showPluginsButton) {
                                            Surface(
                                                shape = RoundedCornerShape(13.dp),
                                                color = headerContent.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, headerContent.copy(alpha = 0.20f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text("🧩", fontSize = 13.sp)
                                                    Text(
                                                        if (enabledPlugins.isNotEmpty()) "${enabledPlugins.size}" else "Плагины",
                                                        color = headerContent,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                        if (settings.showAboutButton) {
                                            Surface(shape = CircleShape, color = headerContent.copy(alpha = 0.12f), modifier = Modifier.size(36.dp)) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Filled.Info, contentDescription = null, tint = headerContent, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                        Surface(shape = CircleShape, color = headerContent.copy(alpha = 0.12f), modifier = Modifier.size(36.dp)) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Settings, contentDescription = null, tint = headerContent, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    categoriesToShow.forEach { cat ->
                                        val sel = cat == activeCategory
                                        val chipBg = if (sel) sectionBase else headerContent.copy(alpha = 0.12f)
                                        val chipFg = if (sel) contrastColor(sectionBase) else headerContent.copy(alpha = 0.90f)
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = chipBg,
                                            border = if (sel) BorderStroke(1.dp, headerContent.copy(alpha = 0.30f)) else null,
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    cat,
                                                    color = chipFg,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                    Surface(shape = CircleShape, color = headerContent.copy(alpha = 0.14f), modifier = Modifier.size(36.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Add, contentDescription = null, tint = headerContent, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    if (settings.showRemindersButton) {
                                        Surface(shape = RoundedCornerShape(14.dp), color = headerContent.copy(alpha = 0.11f), modifier = Modifier.height(36.dp)) {
                                            Box(Modifier.padding(horizontal = 11.dp), contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Notifications, contentDescription = null, tint = headerContent, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                    if (settings.showTrashButton) {
                                        Surface(shape = RoundedCornerShape(14.dp), color = headerContent.copy(alpha = 0.11f), modifier = Modifier.height(36.dp)) {
                                            Box(Modifier.padding(horizontal = 11.dp), contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Delete, contentDescription = null, tint = headerContent, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                }

                                if (settings.showPluginsBar && enabledPlugins.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(start = 18.dp, end = 18.dp, top = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        enabledPlugins.take(4).forEach { plug ->
                                            Surface(
                                                shape = RoundedCornerShape(13.dp),
                                                color = headerContent.copy(alpha = 0.13f),
                                                border = BorderStroke(1.dp, headerContent.copy(alpha = 0.18f)),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(plug.icon, fontSize = 14.sp)
                                                    Text(plug.name, color = headerContent, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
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
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.width(4.dp).height(20.dp).clip(RoundedCornerShape(2.dp)).background(sectionBase))
                                    Spacer(Modifier.width(9.dp))
                                    Text(activeCategory, color = textColor, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(8.dp))
                                    Surface(shape = RoundedCornerShape(10.dp), color = mutedColor.copy(alpha = 0.18f)) {
                                        Text("${notesForMain.size}", modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), color = mutedColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (!isDefaultTheme) {
                                        (if (spec.isDark) Color.Black.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.80f))
                                    } else defaultSurface.copy(alpha = 0.90f),
                                    border = BorderStroke(1.dp, mutedColor.copy(alpha = 0.28f))
                                ) {
                                    Text("Сортировка ▾", modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = activeAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = if (!isDefaultTheme) {
                                    (if (spec.isDark) Color.Black.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.78f))
                                } else defaultSurface.copy(alpha = 0.74f),
                                border = BorderStroke(1.dp, mutedColor.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.Search, contentDescription = null, tint = mutedColor, modifier = Modifier.size(20.dp))
                                    Text("Поиск по заметкам…", color = mutedColor.copy(alpha = 0.75f), fontSize = 14.sp)
                                }
                            }

                            notesForMain.forEach { n ->
                                PreviewReplicaNoteCard(
                                    note = n,
                                    appBgTheme = if (isDefaultTheme) null else spec,
                                    settings = settings,
                                    animated = animated,
                                    defaultSurface = defaultSurface,
                                    defaultSurfaceVariant = defaultSurfaceVariant,
                                    defaultText = defaultText,
                                    defaultMuted = defaultMuted,
                                    defaultAccent = defaultAccent
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = fabColor,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 18.dp, bottom = 112.dp)
                            .size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = contrastColor(fabColor), modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }

            PreviewAppMode.NOTE -> {
                if (!isDefaultTheme) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        spec.surfaceTint.copy(alpha = if (spec.isDark) 0.16f else 0.18f),
                                        spec.surfaceTint.copy(alpha = if (spec.isDark) 0.24f else 0.26f),
                                        spec.surfaceTint.copy(alpha = if (spec.isDark) 0.14f else 0.14f)
                                    )
                                )
                            )
                    )
                }

                val topBtnBg = when {
                    isDefaultTheme -> defaultSurfaceVariant.copy(alpha = 0.65f)
                    spec.isDark -> Color.Black.copy(alpha = 0.28f)
                    else -> Color.White.copy(alpha = 0.72f)
                }
                val topBtnBorder = when {
                    isDefaultTheme -> mutedColor.copy(alpha = 0.25f)
                    spec.isDark -> Color.White.copy(alpha = 0.16f)
                    else -> Color.Black.copy(alpha = 0.08f)
                }
                val subtleSurface = when {
                    isDefaultTheme -> defaultSurfaceVariant.copy(alpha = 0.58f)
                    spec.isDark -> Color.Black.copy(alpha = 0.30f)
                    else -> Color.White.copy(alpha = 0.72f)
                }
                val bodySizeSp = when (settings.noteTextSize) { "Маленький" -> 14; "Большой" -> 19; else -> 16 }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .statusBarsPadding()
                        .padding(top = 54.dp)
                ) {
                    // Верхняя панель интерактивной песочницы заметки (без сохранения и без ИИ)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = topBtnBg,
                                border = BorderStroke(1.dp, topBtnBorder)
                            ) {
                                Text(
                                    "Песочница · без сохранения",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    color = textColor.copy(alpha = 0.88f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (!isDefaultTheme) activeAccent.copy(alpha = 0.22f) else topBtnBg,
                                border = BorderStroke(1.dp, if (!isDefaultTheme) activeAccent else topBtnBorder),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    PreviewShirtIcon(color = if (!isDefaultTheme) activeAccent else textColor)
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = activeAccent.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { sandboxNote.resetFrom(seedNote) }
                        ) {
                            Text(
                                "↺ Сбросить",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = activeAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Настоящая интерактивная заметка поверх выбранной темы (без сохранения и без ИИ)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .navigationBarsPadding()
                            .padding(bottom = 108.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = activeAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.25f))
                            ) {
                                Text(
                                    sandboxNote.category,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    color = activeAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            val wordCount = sandboxNote.body.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                            Text(
                                "${formatDate(System.currentTimeMillis())} · $wordCount сл.",
                                color = mutedColor.copy(alpha = 0.88f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Интерактивный заголовок
                        BasicTextField(
                            value = sandboxNote.title,
                            onValueChange = { sandboxNote.title = it.take(120) },
                            textStyle = TextStyle(
                                color = textColor,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 31.sp
                            ),
                            cursorBrush = SolidColor(activeAccent),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                Box(Modifier.fillMaxWidth()) {
                                    if (sandboxNote.title.isEmpty()) {
                                        Text(
                                            "Заголовок заметки…",
                                            color = mutedColor.copy(alpha = 0.52f),
                                            fontSize = 25.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    inner()
                                }
                            }
                        )

                        // Интерактивный текст заметки
                        BasicTextField(
                            value = sandboxNote.body,
                            onValueChange = { sandboxNote.body = it.take(2000) },
                            textStyle = TextStyle(
                                color = textColor.copy(alpha = 0.94f),
                                fontSize = bodySizeSp.sp,
                                lineHeight = (bodySizeSp + 7).sp
                            ),
                            cursorBrush = SolidColor(activeAccent),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                Box(Modifier.fillMaxWidth()) {
                                    if (sandboxNote.body.isEmpty()) {
                                        Text(
                                            "Нажмите сюда, чтобы попробовать набрать текст…",
                                            color = mutedColor.copy(alpha = 0.55f),
                                            fontSize = bodySizeSp.sp,
                                            lineHeight = (bodySizeSp + 7).sp
                                        )
                                    }
                                    inner()
                                }
                            }
                        )

                        // Интерактивный список дел
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = subtleSurface,
                            border = BorderStroke(1.dp, topBtnBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("☑️ Список дел", color = textColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = activeAccent.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (sandboxNote.checklist.size < 10) {
                                                    sandboxNote.checklist.add(NoteChecklistItem("Новый пункт", false))
                                                }
                                            }
                                    ) {
                                        Text(
                                            "+ Пункт",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            color = activeAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                sandboxNote.checklist.forEachIndexed { idx, item ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (item.checked) activeAccent else Color.Transparent)
                                                .border(1.4.dp, if (item.checked) activeAccent else mutedColor, RoundedCornerShape(6.dp))
                                                .clickable {
                                                    sandboxNote.checklist[idx] = item.copy(checked = !item.checked)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (item.checked) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = contrastColor(activeAccent), modifier = Modifier.size(13.dp))
                                            }
                                        }
                                        BasicTextField(
                                            value = item.text,
                                            onValueChange = { newText ->
                                                sandboxNote.checklist[idx] = item.copy(text = newText.take(80))
                                            },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                color = if (item.checked) mutedColor else textColor,
                                                fontSize = 14.sp
                                            ),
                                            cursorBrush = SolidColor(activeAccent),
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (sandboxNote.checklist.size > 1) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Убрать",
                                                tint = mutedColor.copy(alpha = 0.65f),
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { sandboxNote.checklist.removeAt(idx) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Интерактивная таблица
                        sandboxNote.tables.forEachIndexed { tIdx, tbl ->
                            if (tbl.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = subtleSurface,
                                    border = BorderStroke(1.dp, topBtnBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("📊 Таблица ${tIdx + 1}", color = textColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        tbl.forEachIndexed { rIdx, row ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (rIdx == 0) activeAccent.copy(alpha = 0.16f)
                                                        else Color.Transparent
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                row.forEachIndexed { cIdx, cell ->
                                                    BasicTextField(
                                                        value = cell,
                                                        onValueChange = { newVal ->
                                                            val updatedTable = tbl.mapIndexed { ri, r ->
                                                                if (ri != rIdx) r else r.mapIndexed { ci, c ->
                                                                    if (ci == cIdx) newVal.take(40) else c
                                                                }
                                                            }
                                                            sandboxNote.tables[tIdx] = updatedTable
                                                        },
                                                        textStyle = TextStyle(
                                                            color = textColor,
                                                            fontSize = 12.sp,
                                                            fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal
                                                        ),
                                                        cursorBrush = SolidColor(activeAccent),
                                                        modifier = Modifier.weight(1f)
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
        }
    }
}

@Composable
private fun PreviewReplicaNoteCard(
    note: Note,
    appBgTheme: NoteThemeSpec?,
    settings: AppSettings,
    animated: Boolean,
    defaultSurface: Color,
    defaultSurfaceVariant: Color,
    defaultText: Color,
    defaultMuted: Color,
    defaultAccent: Color
) {
    val ownTheme = remember(note.themeId, CustomThemeStore.revision) { NoteThemes.find(note.themeId) }
    val useOwnTheme = (appBgTheme != null || settings.noteColor.isBlank()) && ownTheme != null
    val accent = appBgTheme?.accentColor ?: defaultAccent

    val cardColor = when {
        useOwnTheme -> ownTheme!!.surfaceTint
        appBgTheme != null -> if (appBgTheme.isDark) {
            mixColors(appBgTheme.surfaceTint, Color.Black, 0.22f).copy(alpha = 0.84f)
        } else {
            Color.White.copy(alpha = 0.84f)
        }
        settings.noteColor.isBlank() -> defaultSurface
        else -> {
            val baseCard = roleColor(settings.noteColor, defaultSurface)
            val chroma = maxOf(baseCard.red, baseCard.green, baseCard.blue) - minOf(baseCard.red, baseCard.green, baseCard.blue)
            mixColors(baseCard, defaultSurface, if (chroma > 0.22f) 0.42f else 0.14f)
        }
    }
    val textColor = when {
        useOwnTheme -> ownTheme!!.textColor
        appBgTheme != null -> appBgTheme.textColor
        settings.noteColor.isBlank() -> defaultText
        else -> contrastColor(cardColor)
    }
    val subColor = when {
        useOwnTheme -> ownTheme!!.mutedColor
        appBgTheme != null -> appBgTheme.mutedColor
        settings.noteColor.isBlank() -> defaultMuted
        else -> textColor.copy(alpha = 0.78f)
    }
    val borderColor = when {
        note.isLocked -> NotesPlusGold.copy(alpha = 0.55f)
        useOwnTheme -> ownTheme!!.accentColor.copy(alpha = 0.48f)
        appBgTheme != null -> appBgTheme.accentColor.copy(alpha = 0.30f)
        else -> defaultMuted.copy(alpha = 0.35f)
    }
    val corner = when (settings.corner) { "Маленькое" -> 14; "Большое" -> 26; else -> 20 }
    val bodySize = when (settings.noteTextSize) { "Маленький" -> 12; "Большой" -> 17; else -> 14 }
    val gap = if (settings.density == "Компактно") 6.dp else 11.dp
    val bodyPreview = if (note.isLocked) {
        "🔒 Заметка скрыта под ПИН-кодом"
    } else {
        note.plainBody.ifBlank { note.checklist.take(2).joinToString(" · ") { (if (it.checked) "☑ " else "☐ ") + it.text } }
    }
    val futureRem = remember(note.reminders, note.reminderAt) {
        val now = System.currentTimeMillis()
        (note.reminders + listOfNotNull(note.reminderAt.takeIf { it > 0L })).distinct().firstOrNull { it > now }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(corner.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(Modifier.fillMaxWidth()) {
            if (useOwnTheme) {
                Box(Modifier.matchParentSize()) {
                    NoteThemeCanvas(themeId = note.themeId, isMiniPreview = true, animated = animated)
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.horizontalGradient(
                                listOf(
                                    ownTheme!!.surfaceTint.copy(alpha = if (ownTheme.isDark) 0.86f else 0.90f),
                                    ownTheme.surfaceTint.copy(alpha = if (ownTheme.isDark) 0.60f else 0.68f),
                                    ownTheme.surfaceTint.copy(alpha = if (ownTheme.isDark) 0.44f else 0.56f)
                                )
                            )
                        )
                    )
                }
            } else {
                val stripCol = when {
                    note.isLocked -> NotesPlusGold
                    note.isFavorite -> Color(0xFFFFC857)
                    else -> accent.copy(alpha = 0.65f)
                }
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 1.dp)
                        .width(3.5.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(stripCol)
                )
            }

            if (settings.listStyle == "Строки") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 15.dp, end = 6.dp, top = gap, bottom = gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(note.title.ifBlank { "Без названия" }, color = textColor, fontSize = (bodySize + 2).sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(bodyPreview, color = if (note.isLocked) NotesPlusGold else subColor, fontSize = bodySize.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (note.isLocked) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = NotesPlusGold, modifier = Modifier.size(18.dp).padding(end = 2.dp))
                    }
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = if (note.isFavorite) Color(0xFFFFC857) else subColor.copy(alpha = 0.42f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                Column(Modifier.padding(start = 16.dp, end = 8.dp, top = gap + 4.dp, bottom = gap + 3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            note.title.ifBlank { "Без названия" },
                            modifier = Modifier.weight(1f),
                            color = textColor,
                            fontSize = (bodySize + 3).sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (note.isLocked) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = NotesPlusGold, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (note.isFavorite) Color(0xFFFFC857) else subColor.copy(alpha = 0.42f),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Filled.MoreVert, contentDescription = null, tint = subColor, modifier = Modifier.size(20.dp))
                    }
                    if (bodyPreview.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            bodyPreview,
                            color = if (note.isLocked) NotesPlusGold else subColor,
                            fontSize = bodySize.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = (bodySize + 6).sp
                        )
                    }
                    if (settings.showModifiedDate || futureRem != null || note.checklist.isNotEmpty() || note.aiAssistant != "Без ИИ") {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (futureRem != null && !note.isLocked) {
                                    Surface(shape = RoundedCornerShape(9.dp), color = defaultSurfaceVariant.copy(alpha = 0.55f)) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            NoteVectorIcon("bell", textColor.copy(alpha = 0.9f), size = 12.dp)
                                            Text(formatReminderDate(futureRem), color = textColor, fontSize = 10.sp)
                                        }
                                    }
                                }
                                if (note.checklist.isNotEmpty() && !note.isLocked) {
                                    Surface(shape = RoundedCornerShape(9.dp), color = defaultSurfaceVariant.copy(alpha = 0.55f)) {
                                        Text(
                                            "☑️ ${note.checklist.count { it.checked }}/${note.checklist.size}",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            color = textColor,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                if (note.aiAssistant != "Без ИИ" && !note.isLocked) {
                                    Surface(shape = RoundedCornerShape(9.dp), color = defaultSurfaceVariant.copy(alpha = 0.55f)) {
                                        Text(
                                            note.aiAssistant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            color = textColor,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                            if (settings.showModifiedDate) {
                                Text(formatDate(note.updatedAt), color = subColor.copy(alpha = 0.78f), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomBackgroundsHubView(
    customEntries: List<CustomThemeEntry>,
    currentThemeId: String,
    isPlusActive: Boolean,
    animateThemes: Boolean,
    onPickPhoto: () -> Unit,
    onPickGif: () -> Unit,
    onPickVideo: () -> Unit,
    onPreviewCustom: (CustomThemeEntry) -> Unit,
    onDeleteCustom: (CustomThemeEntry) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.2.dp, NotesPlusGold.copy(alpha = 0.55f))
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🖼️ Загрузить свой фон", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    PlusBadgeChip()
                }
                Text(
                    "Картинка, анимация (GIF/WebP) или видео (MP4) по умолчанию аккуратно вмещаются целиком, чтобы ни один край не обрезался.",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                @Composable
                fun UploadOptionBtn(icon: String, title: String, sub: String, onClick: () -> Unit) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(NotesPlusGold.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(icon, fontSize = 20.sp)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Filled.Add, contentDescription = null, tint = if (isPlusActive) MaterialTheme.colorScheme.primary else NotesPlusGold)
                        }
                    }
                }

                UploadOptionBtn("🖼️", "Выбрать фото или картинку", "JPG, PNG, WebP — всегда целиком влезает", onPickPhoto)
                UploadOptionBtn("🎞️", "Загрузить анимацию", "Живые GIF или анимированный WebP", onPickGif)
                UploadOptionBtn("🎬", "Загрузить видеофон", "Зацикленный MP4 без звука", onPickVideo)
            }
        }

        if (customEntries.isNotEmpty()) {
            Text(
                "Мои загруженные фоны (${customEntries.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            customEntries.forEach { entry ->
                val selected = currentThemeId == entry.id
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable { onPreviewCustom(entry) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                        ) {
                            NoteThemeCanvas(entry.id, isMiniPreview = true, animated = animateThemes)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${entry.mediaKind.label} · ${entry.fitMode.label}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteCustom(entry) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomBgConfigureView(
    uri: Uri,
    onCancel: () -> Unit,
    onSaveAndApply: (title: String, fitMode: CustomBgFitMode, isDark: Boolean) -> Unit
) {
    val context = LocalContext.current
    val mediaKind = remember(uri) { CustomThemeStore.detectMediaKind(context, uri) }
    var title by remember(uri) {
        mutableStateOf(
            when (mediaKind) {
                CustomBgMediaKind.VIDEO -> "Мой видеофон"
                CustomBgMediaKind.ANIMATED_IMAGE -> "Моя анимация"
                CustomBgMediaKind.IMAGE -> "Мой фото-фон"
            }
        )
    }
    var fitMode by remember { mutableStateOf(CustomBgFitMode.FIT_WHOLE) }
    var isDark by remember { mutableStateOf(true) }
    var userPickedContrast by remember(uri) { mutableStateOf(false) }

    val previewBmpState = remember(uri, mediaKind) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri, mediaKind) {
        val decoded = withContext(Dispatchers.IO) {
            CustomThemeStore.decodePreviewBitmapFromUri(context, uri, mediaKind)
        }
        previewBmpState.value = decoded
        if (decoded != null && !userPickedContrast) {
            val detectedDark = withContext(Dispatchers.Default) {
                var sumLum = 0.0
                var samples = 0
                val stepX = maxOf(1, decoded.width / 8)
                val stepY = maxOf(1, decoded.height / 8)
                var y = stepY / 2
                while (y < decoded.height) {
                    var x = stepX / 2
                    while (x < decoded.width) {
                        val px = decoded.getPixel(x, y)
                        val r = ((px shr 16) and 0xFF) / 255.0
                        val g = ((px shr 8) and 0xFF) / 255.0
                        val b = (px and 0xFF) / 255.0
                        sumLum += 0.2126 * r + 0.7152 * g + 0.0722 * b
                        samples++
                        x += stepX
                    }
                    y += stepY
                }
                if (samples == 0) true else (sumLum / samples) < 0.54
            }
            isDark = detectedDark
        }
    }
    val bmp = previewBmpState.value
    val previewBg = if (isDark) Color(0xFF0E1217) else Color(0xFFF3F4F0)
    val previewText = if (isDark) Color(0xFFF6F8FA) else Color(0xFF1A201C)
    val previewMuted = if (isDark) Color(0xFFD0D8E2) else Color(0xFF4D5952)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(230.dp),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Box(Modifier.fillMaxSize().background(previewBg)) {
                if (bmp != null) {
                    if (fitMode == CustomBgFitMode.FIT_WHOLE) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(20.dp) else Modifier)
                                .graphicsLayer { alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.45f else 0.28f }
                        )
                        Box(Modifier.matchParentSize().background(previewBg.copy(alpha = 0.48f)))
                    }
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = if (fitMode == CustomBgFitMode.FIT_WHOLE) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
                Box(Modifier.matchParentSize().background(previewBg.copy(alpha = 0.18f)))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) Color.Black.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(title.ifBlank { "Мой фон" }, color = previewText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Вот так будут читаться ваши заметки поверх фона", color = previewMuted, fontSize = 12.sp)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Формат: ${mediaKind.label}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                PlusBadgeChip(label = "ГОТОВО К ЗАГРУЗКЕ")
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(36) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Название фона") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        Text("Как расположить на экране", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CustomBgFitMode.entries.forEach { mode ->
                val chosen = fitMode == mode
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(13.dp)).clickable { fitMode = mode }
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            mode.label,
                            color = if (chosen) contrastColor(MaterialTheme.colorScheme.primary) else MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Text("Цвет текста поверх фона (автоподбор)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(true to "Белый текст", false to "Тёмный текст").forEach { (darkOpt, label) ->
                val chosen = isDark == darkOpt
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(13.dp)).clickable {
                        userPickedContrast = true
                        isDark = darkOpt
                    }
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            label,
                            color = if (chosen) contrastColor(MaterialTheme.colorScheme.primary) else MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(0.8f).height(48.dp)) {
                Text("Отмена")
            }
            Button(
                onClick = { onSaveAndApply(title, fitMode, isDark) },
                modifier = Modifier.weight(1.4f).height(48.dp),
                shape = RoundedCornerShape(15.dp)
            ) {
                Text("Сохранить и применить", fontWeight = FontWeight.Bold)
            }
        }
    }
}