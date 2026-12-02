package ru.momnotes.app

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

internal const val APP_VERSION_DISPLAY = "4.0"
internal const val TG_NEWS_CHANNEL_URL = "https://t.me/udobnizametki"
internal const val PRIVACY_POLICY_URL = "https://udobnizamenkiibot.artem-pshenitsa-11.workers.dev/privacy"

private val SettingsEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private enum class PinManageStep {
    CREATE,
    VERIFY_FOR_CHANGE,
    CREATE_AFTER_VERIFY,
    VERIFY_FOR_REMOVE
}

@Composable
internal fun SettingsScreen(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    noteCount: Int,
    categoryCount: Int,
    lockedNotesCount: Int = 0,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenPlus: () -> Unit = {},
    onOpenThemeHub: () -> Unit = {},
    onOpenQrNotes: () -> Unit = {},
    onOpenFamilyQr: () -> Unit = {},
    onOpenNoteLocks: () -> Unit = {},
    onAbout: () -> Unit,
    onStartTour: () -> Unit = {},
    onBack: () -> Unit,
    onReset: () -> Unit
) {
    val context = LocalContext.current
    val isPlus = NotesPlusManager.isPlusActive(context)
    val isCreatorOwner = DevFamilyOwner.isCreatorOwner(context)
    val effectiveAnimateThemes = settings.animateNoteThemes && NotesPlusManager.canUseAnimatedThemes(context)
    val effectiveKeyboardAnim = settings.keyboardToNoteAnimation && NotesPlusManager.canUseKeyboardAnimation(context)

    var section by remember { mutableStateOf("Внешний вид") }
    var confirmReset by remember { mutableStateOf(false) }
    var plusGateInfo by remember { mutableStateOf<Pair<String, String>?>(null) }
    var demoDialogTab by remember { mutableStateOf<Int?>(null) }
    var pinStep by remember { mutableStateOf<PinManageStep?>(null) }
    var showNewsChannelDialog by remember { mutableStateOf(false) }
    var pendingMnplusOutcome by remember { mutableStateOf<AccountRestoreOutcome?>(null) }

    val exportMnplusLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(NotesPlusManager.exportStandaloneLicenseJson(context).toByteArray(Charsets.UTF_8))
            }
            Toast.makeText(context, "Файл подписки .mnplus сохранён", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Не удалось сохранить файл подписки", Toast.LENGTH_SHORT).show()
        }
    }

    val importMnplusLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull().orEmpty()
        if (raw.isBlank()) {
            Toast.makeText(context, "Не удалось прочитать файл .mnplus", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        val outcome = NotesPlusManager.importStandaloneLicenseJson(context, raw)
        when (outcome.status) {
            AccountRestoreStatus.NEEDS_RECOVERY_KEY -> pendingMnplusOutcome = outcome
            else -> Toast.makeText(context, outcome.message.ifBlank { "Готово" }, Toast.LENGTH_LONG).show()
        }
    }

    CustomThemeStore.ensureLoaded(context)
    val sections = listOf("Внешний вид", "Интерфейс", "Поведение", "ИИ-помощник", "Копии", "Ещё")
    val bgTheme = remember(settings.appBackgroundTheme, CustomThemeStore.revision) {
        NoteThemes.find(settings.appBackgroundTheme)
    }
    val themeLocked = bgTheme != null
    val accent = bgTheme?.accentColor ?: accentColor(settings.accent)
    val headerColor = if (bgTheme != null) {
        mixColors(bgTheme.surfaceTint, accent, 0.14f)
    } else {
        roleColor(settings.headerColor, mixColors(MaterialTheme.colorScheme.surface, accent, 0.14f))
    }
    val headerContent = contrastColor(headerColor)
    val headerShape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)

    val headerGlowPhase = if (effectiveAnimateThemes) {
        rememberInfiniteTransition(label = "settings-header-glow").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing), RepeatMode.Restart),
            label = "glow-phase"
        ).value
    } else 0.25f

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, headerShape, clip = false)
                .clip(headerShape)
                .background(
                    Brush.verticalGradient(
                        listOf(headerColor, mixColors(headerColor, Color.Black, 0.14f))
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cx = size.width * (0.72f + 0.18f * sin(headerGlowPhase * 2f * PI.toFloat()))
                val cy = size.height * 0.22f
                val r = maxOf(size.width * 0.45f, 1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 14.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = headerContent.copy(alpha = 0.11f),
                        modifier = Modifier
                            .padding(start = 4.dp, end = 6.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBack)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = headerContent, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Настройки", color = headerContent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Персонализация, Хаб фонов и перенос по QR",
                            color = headerContent.copy(alpha = 0.74f),
                            fontSize = 12.sp
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = headerContent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, headerContent.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { showNewsChannelDialog = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = "Новости проекта",
                                tint = headerContent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sections.forEach { item ->
                        val selected = section == item
                        val chipBg by animateColorAsState(
                            targetValue = if (selected) accent else headerContent.copy(alpha = 0.12f),
                            animationSpec = tween(220, easing = SettingsEase),
                            label = "settings-tab-bg"
                        )
                        val chipScale by animateFloatAsState(
                            targetValue = if (selected) 1.04f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "settings-tab-scale"
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = chipBg,
                            border = if (selected) BorderStroke(1.dp, headerContent.copy(alpha = 0.28f)) else null,
                            modifier = Modifier
                                .graphicsLayer { scaleX = chipScale; scaleY = chipScale }
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { section = item }
                        ) {
                            Text(
                                item,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                color = if (selected) contrastColor(accent) else headerContent.copy(alpha = 0.9f),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = section,
            modifier = Modifier.fillMaxWidth().weight(1f),
            transitionSpec = {
                (fadeIn(tween(240, easing = SettingsEase)) +
                        slideInVertically(tween(260, easing = SettingsEase)) { it / 18 } +
                        scaleIn(tween(260, easing = SettingsEase), initialScale = 0.985f)) togetherWith
                        fadeOut(tween(150))
            },
            label = "settings-section-content"
        ) { currentSection ->
            val settingsListState = rememberLazyListState()
            LazyColumn(
                state = settingsListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 14.dp,
                    bottom = 24.dp + navBottomInset
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (currentSection) {
                    "Внешний вид" -> {
                        item {
                            SettingsStaggeredItem(0) {
                                NotesPlusBannerCard(onOpenPlus = onOpenPlus)
                            }
                        }
                        if (isCreatorOwner) {
                            item {
                                SettingsStaggeredItem(1) {
                                    DevFamilyOwner.CreatorOwnerSettingsCard()
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(if (isCreatorOwner) 2 else 1) {
                                SettingsCard("🎨  Хаб фонов и тем") {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable(onClick = onOpenThemeHub)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(15.dp))
                                                    .border(1.2.dp, accent.copy(alpha = 0.58f), RoundedCornerShape(15.dp))
                                            ) {
                                                NoteThemeCanvas(
                                                    themeId = settings.appBackgroundTheme,
                                                    isMiniPreview = true,
                                                    animated = effectiveAnimateThemes
                                                )
                                            }
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        bgTheme?.title ?: "Обычная тема",
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (bgTheme?.isPlus == true) {
                                                        PlusBadgeChip()
                                                    }
                                                }
                                                Text(
                                                    "Открыть Хаб: категории, предпросмотр анимации/статики и загрузка своих фото/GIF/видео",
                                                    fontSize = 12.sp,
                                                    lineHeight = 16.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text("›", color = accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = bgTheme != null,
                                        enter = fadeIn() + expandVertically(),
                                        exit = fadeOut() + shrinkVertically()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = accent.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    "Активен: ${bgTheme?.title.orEmpty()}",
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    color = accent,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            TextButton(onClick = {
                                                onSettingsChange(settings.copy(appBackgroundTheme = ""))
                                            }) {
                                                Text("Вернуть темы и цвета")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(if (isCreatorOwner) 3 else 2) {
                                SettingsCard("✨  Анимации") {
                                    PlusSettingSwitch(
                                        icon = "⌨️",
                                        label = "Анимация «клавиатура → заметки»",
                                        subtitle = "Набранные буквы вылетают прямо с клавиш клавиатуры в точку вставки в заметке.",
                                        value = effectiveKeyboardAnim,
                                        lockedByPlus = !isPlus,
                                        accent = accent,
                                        onOpenDemo = { demoDialogTab = 0 }
                                    ) { enabled ->
                                        if (!isPlus) {
                                            plusGateInfo = "Анимация «клавиатура → заметки»" to
                                                    "Эффект вылетающих с клавиатуры букв прямо в текст заметки доступен в «Заметки +»."
                                        } else {
                                            onSettingsChange(settings.copy(keyboardToNoteAnimation = enabled))
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    PlusSettingSwitch(
                                        icon = "🌌",
                                        label = "Анимированные фоны и темы",
                                        subtitle = "Живое сияние, волны озера, падающие лепестки, огонь камина и капли дождя на фонах.",
                                        value = effectiveAnimateThemes,
                                        lockedByPlus = !isPlus,
                                        accent = accent,
                                        onOpenDemo = { demoDialogTab = 1 }
                                    ) { enabled ->
                                        if (!isPlus) {
                                            plusGateInfo = "Живые анимированные фоны" to
                                                    "Анимация волн, сияния, дождя, падающих лепестков и огня на фонах входит в «Заметки +»."
                                        } else {
                                            onSettingsChange(settings.copy(animateNoteThemes = enabled))
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    SettingSwitch("Анимация при запуске", settings.showStartupAnimation) { enabled ->
                                        onSettingsChange(settings.copy(showStartupAnimation = enabled))
                                    }
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(if (isCreatorOwner) 4 else 3) {
                                SettingsCard("🎨  Тема и шрифт") {
                                    AnimatedVisibility(visible = bgTheme != null) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                "Оформление и акцент отключены, так как применён фон «${bgTheme?.title.orEmpty()}».",
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    ChoiceRow(
                                        label = "Оформление",
                                        value = if (themeLocked) "Фон" else settings.theme,
                                        options = listOf("Тёмная", "Светлая", "Системная"),
                                        enabled = !themeLocked
                                    ) { onSettingsChange(settings.copy(theme = it)) }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    ChoiceRow(
                                        label = "Акцент интерфейса",
                                        value = if (themeLocked) "Из фона" else settings.accent,
                                        options = listOf("Зелёный", "Синий", "Фиолетовый", "Бирюзовый", "Терракотовый", "Розовый"),
                                        enabled = !themeLocked
                                    ) { onSettingsChange(settings.copy(accent = it)) }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    ChoiceRow("Размер текста заметок", settings.noteTextSize, listOf("Маленький", "Средний", "Большой")) {
                                        onSettingsChange(settings.copy(noteTextSize = it))
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    IconBackgroundSetting(settings.iconBackground) { colorName ->
                                        setLauncherIconColor(context, colorName)
                                        onSettingsChange(settings.copy(iconBackground = colorName))
                                    }
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(if (isCreatorOwner) 5 else 4) {
                                SettingsCard("🖌️  Своя палитра") {
                                    Text(
                                        if (bgTheme != null) {
                                            "Отключено: применён фон главного экрана «${bgTheme.title}». Сбросьте фон в Хабе выше, чтобы настроить цвета вручную."
                                        } else {
                                            "Перекрасьте любой элемент под своё настроение или оставьте «Авто»."
                                        },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                    ColorSetting("Верхняя панель", settings.headerColor, accent, enabled = !themeLocked) {
                                        onSettingsChange(settings.copy(headerColor = it))
                                    }
                                    ColorSetting("Кнопки разделов", settings.sectionColor, accent, enabled = !themeLocked) {
                                        onSettingsChange(settings.copy(sectionColor = it))
                                    }
                                    ColorSetting("Карточки заметок", settings.noteColor, MaterialTheme.colorScheme.surface, enabled = !themeLocked) {
                                        onSettingsChange(settings.copy(noteColor = it))
                                    }
                                    ColorSetting("Таблицы в заметках", settings.tableColor, MaterialTheme.colorScheme.surfaceVariant, enabled = !themeLocked) {
                                        onSettingsChange(settings.copy(tableColor = it))
                                    }
                                    ColorSetting("Кнопка «+»", settings.addButtonColor, accent, enabled = !themeLocked) {
                                        onSettingsChange(settings.copy(addButtonColor = it))
                                    }
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(if (isCreatorOwner) 6 else 5) {
                                SettingsCard("🗂️  Список заметок") {
                                    ChoiceRow("Плотность", settings.density, listOf("Компактно", "Просторно")) { onSettingsChange(settings.copy(density = it)) }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    ChoiceRow("Вид списка", settings.listStyle, listOf("Карточки", "Строки")) { onSettingsChange(settings.copy(listStyle = it)) }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    ChoiceRow("Скругление карточек", settings.corner, listOf("Маленькое", "Среднее", "Большое")) { onSettingsChange(settings.copy(corner = it)) }
                                }
                            }
                        }
                    }
                    "Интерфейс" -> {
                        item {
                            SettingsStaggeredItem(0) {
                                SettingsCard("🔒  Приватность и ПИН-код") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            if (isPlus) "Защищено заметок: $lockedNotesCount"
                                            else "Защищено: $lockedNotesCount из ${NotesPlusConfig.FREE_LOCKED_NOTES_LIMIT} бесплатно",
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (isPlus) {
                                            PlusBadgeChip(label = "∞ БЕЗЛИМИТ")
                                        } else {
                                            PlusBadgeChip(
                                                label = "БЕЗЛИМИТ",
                                                modifier = Modifier.clickable(onClick = onOpenPlus)
                                            )
                                        }
                                    }
                                    if (!isPlus) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            repeat(NotesPlusConfig.FREE_LOCKED_NOTES_LIMIT) { slot ->
                                                val filled = slot < lockedNotesCount
                                                val segColor by animateColorAsState(
                                                    targetValue = if (filled) NotesPlusGold else MaterialTheme.colorScheme.surfaceVariant,
                                                    animationSpec = tween(250),
                                                    label = "pin-slot-$slot"
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(segColor)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        "Откройте раздел «Замки заметок» (вход по постоянному ПИН-коду): там видны только заголовки и темы, чтобы удобно ставить и снимать замки.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                    Button(
                                        onClick = onOpenNoteLocks,
                                        modifier = Modifier.fillMaxWidth().height(46.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NotesPlusGold,
                                            contentColor = Color(0xFF1A140B)
                                        )
                                    ) {
                                        Text("🔐 Замки заметок (управление по ПИН)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (settings.notesPinCode.length != 4) {
                                        OutlinedButton(
                                            onClick = { pinStep = PinManageStep.CREATE },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text("Задать 4-значный ПИН-код", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { pinStep = PinManageStep.VERIFY_FOR_CHANGE },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text("Сменить ПИН", fontSize = 13.sp)
                                            }
                                            Button(
                                                onClick = { pinStep = PinManageStep.VERIFY_FOR_REMOVE },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                                                    contentColor = MaterialTheme.colorScheme.error
                                                )
                                            ) {
                                                Text("Удалить ПИН", fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(1) {
                                SettingsCard("🧩  Каталог элементов главного экрана") {
                                    Text(
                                        "Выберите сами, какие кнопки и разделы показывать на главном экране, чтобы ничего не мешало.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = accent.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable {
                                                onSettingsChange(
                                                    settings.copy(
                                                        showHeaderStats = true,
                                                        showAboutButton = true,
                                                        showPluginsButton = true,
                                                        showPluginsBar = true,
                                                        showRemindersButton = true,
                                                        showTrashButton = true,
                                                        enableGlobalSearch = true
                                                    )
                                                )
                                            }
                                        ) {
                                            Text(
                                                "Показать всё",
                                                modifier = Modifier.padding(vertical = 9.dp),
                                                color = accent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable {
                                                onSettingsChange(
                                                    settings.copy(
                                                        showHeaderStats = false,
                                                        showAboutButton = false,
                                                        showPluginsButton = true,
                                                        showPluginsBar = false,
                                                        showRemindersButton = false,
                                                        showTrashButton = true,
                                                        enableGlobalSearch = true
                                                    )
                                                )
                                            }
                                        ) {
                                            Text(
                                                "Минимализм",
                                                modifier = Modifier.padding(vertical = 9.dp),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    SettingSwitch("Счётчик заметок и избранного в шапке", settings.showHeaderStats) {
                                        onSettingsChange(settings.copy(showHeaderStats = it))
                                    }
                                    SettingSwitch("Кнопка «О приложении» (ⓘ) в шапке", settings.showAboutButton) {
                                        onSettingsChange(settings.copy(showAboutButton = it))
                                    }
                                    SettingSwitch("Кнопка «Плагины» (🧩) в шапке", settings.showPluginsButton) {
                                        onSettingsChange(settings.copy(showPluginsButton = it))
                                    }
                                    SettingSwitch("Полоса быстрых плагинов под шапкой", settings.showPluginsBar) {
                                        onSettingsChange(settings.copy(showPluginsBar = it))
                                    }
                                    SettingSwitch("Кнопка «Напоминания» (🔔) на панели", settings.showRemindersButton) {
                                        onSettingsChange(settings.copy(showRemindersButton = it))
                                    }
                                    SettingSwitch("Кнопка «Корзина» (🗑️) на панели", settings.showTrashButton) {
                                        onSettingsChange(settings.copy(showTrashButton = it))
                                    }
                                    SettingSwitch("Поиск по всем разделам сразу", settings.enableGlobalSearch) {
                                        onSettingsChange(settings.copy(enableGlobalSearch = it))
                                    }
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(2) {
                                SettingsCard("➕  Плагины при создании заметки") {
                                    SettingSwitch("Запоминать выбранные плагины при «+»", settings.rememberNotePlugins) { enabled ->
                                        onSettingsChange(
                                            settings.copy(
                                                rememberNotePlugins = enabled,
                                                defaultNotePlugins = if (enabled) settings.defaultNotePlugins else emptyList()
                                            )
                                        )
                                    }
                                    Text(
                                        "Когда включено, при создании следующей заметки через «+» нужные плагины уже будут отмечены галочками.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                    AnimatedVisibility(visible = settings.defaultNotePlugins.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Сохранено плагинов: ${settings.defaultNotePlugins.size}",
                                                color = accent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            TextButton(onClick = {
                                                onSettingsChange(settings.copy(rememberNotePlugins = false, defaultNotePlugins = emptyList()))
                                            }) {
                                                Text("Сбросить")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "Поведение" -> item {
                        SettingsStaggeredItem(0) {
                            SettingsCard("⚡  Удобство работы") {
                                ChoiceRow("Сортировка", settings.sortBy, listOf("По дате изменения", "По дате создания", "По названию", "Пользовательский")) { onSettingsChange(settings.copy(sortBy = it)) }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                ChoiceRow("Избранное", settings.favoriteBehavior, listOf("Поднимать наверх", "Только избранное", "Обычный порядок")) { onSettingsChange(settings.copy(favoriteBehavior = it)) }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                SettingSwitch("Автосохранение при вводе", settings.autoSave) { onSettingsChange(settings.copy(autoSave = it)) }
                                SettingSwitch("Подтверждать удаление", settings.confirmDelete) { onSettingsChange(settings.copy(confirmDelete = it)) }
                                SettingSwitch("Показывать дату изменения", settings.showModifiedDate) { onSettingsChange(settings.copy(showModifiedDate = it)) }
                            }
                        }
                    }
                    "ИИ-помощник" -> item {
                        SettingsStaggeredItem(0) {
                            SettingsCard("Передача в ИИ") {
                                Text("Доступные помощники (выбираются прямо внутри каждой заметки):", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    availableAiAssistants.filter { it != "Без ИИ" }.forEach { ai ->
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                AiAssistantIcon(ai, size = 18.dp)
                                                Text(ai, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                ChoiceRow("Действие кнопки", settings.aiTransfer, listOf("Открыть приложение ИИ", "Копировать запрос")) { onSettingsChange(settings.copy(aiTransfer = it)) }
                            }
                        }
                    }
                    "Копии" -> {
                        if (isCreatorOwner) {
                            item {
                                SettingsStaggeredItem(0) {
                                    DevFamilyOwner.CreatorOwnerSettingsCard()
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(if (isCreatorOwner) 1 else 0) {
                                SettingsCard("📲  Перенос и устройства (QR)") {
                                    Text(
                                        "Единый раздел: сканирование QR-кода камерой прямо в приложении для подключения ПК, передачи заметок на другой телефон и получения доступа «Заметки +».",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                    Button(
                                        onClick = onOpenQrNotes,
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NotesPlusGold,
                                            contentColor = Color(0xFF1A140B)
                                        )
                                    ) {
                                        Text("📷 Открыть сканер и QR (ПК и телефоны)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(if (isCreatorOwner) 2 else 1) {
                                SettingsCard("💾  Локальные резервные копии") {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "Сейчас на устройстве: $noteCount заметок · $categoryCount разделов",
                                            modifier = Modifier.padding(12.dp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Text(
                                        "Резервная копия JSON сохраняет заметки, фотографии, файлы, чек-листы, фоны, таблицы, разделы, ПИН-код и профиль.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = onExport, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                            Text("Экспорт", fontSize = 13.sp)
                                        }
                                        Button(
                                            onClick = onImport,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            )
                                        ) {
                                            Text("Импорт", fontSize = 13.sp)
                                        }
                                    }
                                    Text("Импорт заменит текущие заметки и разделы.", color = Color(0xFFFFC56D), fontSize = 12.sp)
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(if (isCreatorOwner) 3 else 2) {
                                SettingsCard("🪪  Конфиг активации «Заметки +» (.mnplus)") {
                                    Text(
                                        "Отдельный небольшой файл сохраняется в Загрузки/Документы и не удаляется при удалении приложения. С его помощью можно быстро вернуть профиль после переустановки.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val accId = NotesPlusManager.getOrCreateAccountId(context)
                                                exportMnplusLauncher.launch("MomNotes_Plus_$accId.mnplus")
                                            },
                                            modifier = Modifier.weight(1f).height(44.dp),
                                            shape = RoundedCornerShape(13.dp)
                                        ) {
                                            Text("Сохранить .mnplus", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        OutlinedButton(
                                            onClick = { importMnplusLauncher.launch(arrayOf("*/*")) },
                                            modifier = Modifier.weight(1f).height(44.dp),
                                            shape = RoundedCornerShape(13.dp)
                                        ) {
                                            Text("Восстановить файл", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        item {
                            SettingsStaggeredItem(0) {
                                NotesPlusBannerCard(onOpenPlus = onOpenPlus)
                            }
                        }
                        item {
                            SettingsStaggeredItem(1) {
                                SettingsCard("📢  Новости и сообщество") {
                                    Text(
                                        "Официальный Telegram-канал с новостями обновлений, советами и розыгрышами.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp
                                    )
                                    Button(
                                        onClick = { showNewsChannelDialog = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF2AABEE),
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Text("Открыть новости проекта", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(2) {
                                SettingsCard("🧭  Экскурс по приложению") {
                                    Text(
                                        "Короткий обзор необычных возможностей: ИИ-помощник, будильник, плагины, перетаскивание заметок и живые фоны.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp
                                    )
                                    Button(
                                        onClick = onStartTour,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Запустить мини-туториал", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        item {
                            SettingsStaggeredItem(3) {
                                SettingsCard("⚙️  Система") {
                                    ChoiceRow("Язык интерфейса", settings.language, listOf("Русский")) { onSettingsChange(settings.copy(language = it)) }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    SettingSwitch("Вибрация при действиях", settings.vibration) { onSettingsChange(settings.copy(vibration = it)) }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    ChoiceRow("Язык голосового ввода", settings.voiceLanguage, listOf("Русский", "Системный")) { onSettingsChange(settings.copy(voiceLanguage = it)) }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        TextButton(onClick = { confirmReset = true }) { Text("Сбросить настройки", color = MaterialTheme.colorScheme.error) }
                                        TextButton(onClick = onAbout) { Text("О приложении →") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewsChannelDialog) {
        TelegramNewsChannelDialog(
            themeId = settings.appBackgroundTheme,
            onDismiss = { showNewsChannelDialog = false }
        )
    }

    pendingMnplusOutcome?.let { outcome ->
        AccountRecoveryKeyDialog(
            outcome = outcome,
            themeId = settings.appBackgroundTheme,
            animateBackground = effectiveAnimateThemes,
            onDismiss = { pendingMnplusOutcome = null },
            onRecovered = { res ->
                pendingMnplusOutcome = null
                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
            }
        )
    }

    pinStep?.let { step ->
        when (step) {
            PinManageStep.CREATE, PinManageStep.CREATE_AFTER_VERIFY -> {
                CustomPinDialog(
                    themeId = settings.appBackgroundTheme,
                    animateBackground = effectiveAnimateThemes,
                    isCreateMode = true,
                    title = if (step == PinManageStep.CREATE_AFTER_VERIFY) "Новый ПИН-код" else "Задать ПИН-код",
                    onDismiss = { pinStep = null },
                    onSuccess = { newPin ->
                        onSettingsChange(settings.copy(notesPinCode = newPin))
                        pinStep = null
                        Toast.makeText(context, "ПИН-код сохранён", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            PinManageStep.VERIFY_FOR_CHANGE -> {
                CustomPinDialog(
                    themeId = settings.appBackgroundTheme,
                    animateBackground = effectiveAnimateThemes,
                    isCreateMode = false,
                    expectedPin = settings.notesPinCode,
                    title = "Текущий ПИН-код",
                    subtitle = "Введите старый ПИН для смены",
                    onDismiss = { pinStep = null },
                    onSuccess = { pinStep = PinManageStep.CREATE_AFTER_VERIFY }
                )
            }

            PinManageStep.VERIFY_FOR_REMOVE -> {
                CustomPinDialog(
                    themeId = settings.appBackgroundTheme,
                    animateBackground = effectiveAnimateThemes,
                    isCreateMode = false,
                    expectedPin = settings.notesPinCode,
                    title = "Удалить ПИН-код",
                    subtitle = "Введите ПИН-код для отключения",
                    onDismiss = { pinStep = null },
                    onSuccess = {
                        onSettingsChange(settings.copy(notesPinCode = ""))
                        pinStep = null
                        Toast.makeText(context, "ПИН-код отключён", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    demoDialogTab?.let { initialTab ->
        AnimationDemoDialog(
            initialTab = initialTab,
            themeId = settings.appBackgroundTheme,
            animateBackground = effectiveAnimateThemes,
            isPlusActive = isPlus,
            onOpenPlusScreen = {
                demoDialogTab = null
                onOpenPlus()
            },
            onDismiss = { demoDialogTab = null }
        )
    }

    plusGateInfo?.let { (featName, featDesc) ->
        NotesPlusGateDialog(
            featureName = featName,
            featureDescription = featDesc,
            themeId = settings.appBackgroundTheme,
            animateBackground = effectiveAnimateThemes,
            onOpenPlusScreen = {
                plusGateInfo = null
                onOpenPlus()
            },
            onDismiss = { plusGateInfo = null }
        )
    }

    if (confirmReset) {
        CustomConfirmDialog(
            title = "Сбросить настройки?",
            message = "Настройки оформления и поведения вернутся к исходным. Заметки и ПИН-код не удалятся.",
            confirmText = "Сбросить",
            isDanger = true,
            themeId = settings.appBackgroundTheme,
            animateBackground = effectiveAnimateThemes,
            onDismiss = { confirmReset = false },
            onConfirm = {
                onReset()
                confirmReset = false
            }
        )
    }
}

@Composable
private fun SettingsStaggeredItem(
    index: Int,
    content: @Composable () -> Unit
) {
    val alphaAnim = remember { Animatable(0f) }
    val offsetAnim = remember { Animatable(18f) }
    LaunchedEffect(Unit) {
        delay((index * 38L).coerceAtMost(200L))
        launch { alphaAnim.animateTo(1f, tween(280, easing = SettingsEase)) }
        launch { offsetAnim.animateTo(0f, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) }
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetAnim.value
        }
    ) {
        content()
    }
}

@Composable
internal fun TelegramNewsChannelDialog(
    themeId: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = rememberNoteThemePalette(themeId)
    val tgBlue = Color(0xFF2AABEE)
    val accountId = remember { NotesPlusManager.getOrCreateAccountId(context) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(26.dp),
            color = palette.bg,
            border = BorderStroke(1.3.dp, tgBlue.copy(alpha = 0.65f)),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(tgBlue.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("📢", fontSize = 20.sp)
                        }
                        Column {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tgBlue.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    "TELEGRAM-КАНАЛ",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    color = tgBlue,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text("Новости и сообщество", color = palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.cardBg,
                        modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = palette.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Text(
                    "В официальном канале «Удобных заметок» мы публикуем:\n" +
                            "• анонсы новых версий, тем и плагинов;\n" +
                            "• советы и фишки по работе с заметками;\n" +
                            "• новости о розыгрышах и подарочных промокодах.",
                    color = palette.muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.cardBg,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                        copyToClipboard(context, "ID профиля", accountId)
                        Toast.makeText(context, "ID профиля скопирован: $accountId", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text(
                        "Ваш ID профиля: $accountId (нажмите чтобы скопировать)",
                        modifier = Modifier.padding(11.dp),
                        color = tgBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier
                            .weight(0.9f)
                            .height(45.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onDismiss),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.cardBg
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Закрыть", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Button(
                        onClick = {
                            copyToClipboard(context, "ID профиля", accountId)
                            Toast.makeText(context, "ID профиля $accountId скопирован", Toast.LENGTH_SHORT).show()
                            onDismiss()
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(TG_NEWS_CHANNEL_URL)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }.onFailure {
                                copyToClipboard(context, "Telegram-канал", TG_NEWS_CHANNEL_URL)
                                Toast.makeText(context, "Не удалось открыть Telegram — ссылка скопирована", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.weight(1.4f).height(45.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tgBlue, contentColor = Color.White)
                    ) {
                        Text("Перейти в канал", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlusSettingSwitch(
    icon: String,
    label: String,
    subtitle: String,
    value: Boolean,
    lockedByPlus: Boolean,
    accent: Color,
    onOpenDemo: () -> Unit,
    onChange: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onChange(!value) }
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (lockedByPlus) NotesPlusGold.copy(alpha = 0.16f)
                        else accent.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(icon, fontSize = 17.sp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    label,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (lockedByPlus) {
                    Text(
                        "Доступно в «Заметки +»",
                        color = NotesPlusGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Switch(checked = value, onCheckedChange = onChange)
        }
        Text(
            subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = NotesPlusGold.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.45f)),
            modifier = Modifier
                .clip(RoundedCornerShape(11.dp))
                .clickable(onClick = onOpenDemo)
        ) {
            Text(
                "🎬 Смотреть живое демо",
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                color = NotesPlusGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
internal fun ChoiceRow(
    label: String,
    value: String,
    options: List<String>,
    enabled: Boolean = true,
    onSelect: (String) -> Unit
) {
    val useSegmented = enabled && options.size in 2..3 && options.all { it.length <= 13 }
    if (useSegmented) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    options.forEach { option ->
                        val selected = value == option
                        val segBg by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            animationSpec = tween(200),
                            label = "seg-bg-$option"
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = segBg,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelect(option) }
                        ) {
                            Text(
                                option,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                color = if (selected) contrastColor(MaterialTheme.colorScheme.primary)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        return
    }

    var expanded by remember(label) { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { expanded = true }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, modifier = Modifier.weight(1f).padding(end = 10.dp), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
        Box {
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 0.14f else 0.08f)
            ) {
                Text(
                    "$value  ▾",
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = { onSelect(option); expanded = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSetting(
    label: String,
    value: String,
    defaultColor: Color,
    enabled: Boolean = true,
    onChange: (String) -> Unit
) {
    var showPicker by remember(label) { mutableStateOf(false) }
    var customHex by remember(label, value) { mutableStateOf(value.ifBlank { colorHex(defaultColor) }) }
    val chosenColor = parseHexColor(value) ?: defaultColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { customHex = value.ifBlank { colorHex(defaultColor) }; showPicker = true }
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ) {
            Text(
                if (!enabled) "Фон" else if (value.isBlank()) "Авто" else "Свой",
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(chosenColor)
                .border(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f), CircleShape)
        )
    }
    if (showPicker && enabled) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Готовые цвета", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        themeColorChoices.forEach { (_, hex) ->
                            val swatch = parseHexColor(hex) ?: Color.Gray
                            Box(
                                Modifier.size(34.dp).clip(CircleShape).background(swatch)
                                    .border(if (value.equals(hex, true)) 3.dp else 1.dp, if (value.equals(hex, true)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable { onChange(hex); showPicker = false }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customHex,
                        onValueChange = { customHex = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Свой цвет, например #E8C52E") },
                        singleLine = true
                    )
                    TextButton(onClick = { onChange(""); showPicker = false }) { Text("Автоматически из темы") }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val normalized = parseHexColor(customHex)?.let(::colorHex)
                    if (normalized != null) { onChange(normalized); showPicker = false }
                }, enabled = parseHexColor(customHex) != null) { Text("Применить") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun IconBackgroundSetting(value: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val customRev = CustomIconStore.revision
    val customConfig = remember(customRev) { CustomIconStore.read(context) }
    var showStudio by remember { mutableStateOf(false) }
    val selectedAccent = remember(value) {
        themeColorChoices.firstOrNull { it.first == value }?.second?.let(::parseHexColor) ?: Color(0xFF31824B)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLauncherIconArtwork(
                accent = selectedAccent,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(46.dp)
            )
            Column(Modifier.weight(1f)) {
                Text("Иконка приложения", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(
                    if (customConfig.enabled) "Свой дизайн (Мини-пейнт / градиент)"
                    else "Цвет ярлыка: $value",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.clip(RoundedCornerShape(11.dp)).clickable { showStudio = true }
            ) {
                Text(
                    "Своя иконка",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            themeColorChoices.forEach { (name, hex) ->
                val swatch = parseHexColor(hex) ?: Color.Gray
                val isSelected = !customConfig.enabled && name == value
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.12f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "icon-swatch-scale"
                )
                Box(
                    modifier = Modifier.size(34.dp)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            if (isSelected) 2.5.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            CircleShape
                        )
                        .clickable {
                            CustomIconStore.setEnabled(context, false)
                            onChange(name)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = name,
                            tint = contrastColor(swatch),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showStudio) {
        CustomIconMiniPaintDialog(
            fallbackAccent = selectedAccent,
            onDismiss = { showStudio = false },
            onSaved = { showStudio = false }
        )
    }
}

@Composable
internal fun SettingSwitch(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f).padding(end = 8.dp), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
        Switch(checked = value, onCheckedChange = onChange)
    }
}

@Composable
internal fun AboutScreen(
    onStartTour: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appName = remember {
        context.packageManager.getApplicationLabel(context.applicationInfo).toString()
    }
    val appVersion = remember {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { APP_VERSION_DISPLAY }
    }
    val version35Description = remember { context.getString(R.string.about_version_description) }
    val accent = MaterialTheme.colorScheme.primary

    val emblemPulse = rememberInfiniteTransition(label = "about-emblem")
    val haloScale by emblemPulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "halo"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text("О приложении", color = MaterialTheme.colorScheme.onBackground, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        SettingsStaggeredItem(0) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .graphicsLayer { scaleX = haloScale; scaleY = haloScale }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(accent.copy(alpha = 0.28f), Color.Transparent)
                                    )
                                )
                        )
                        AppLauncherIconArtwork(
                            accent = accent,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.size(68.dp)
                        )
                    }
                    Text(appName, color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            "Версия $appVersion",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        SettingsStaggeredItem(1) {
            SettingsCard("Что нового в 4.0") {
                Text(
                    "• Хаб фонов и тем с категориями, живыми сценами и полноэкранным предпросмотром.\n" +
                            "• Живые демо «Заметки +»: анимированные фоны и «клавиатура → заметки».\n" +
                            "• Раздел «Замки заметок» под постоянным ПИН-кодом.\n" +
                            "• Свои фото, GIF и видео-фоны (влезают целиком) в «Заметки +».\n" +
                            "• Офлайн перенос заметок на ПК и другой телефон по QR со сканером.\n" +
                            "• Все плагины полностью бесплатны.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
        }

        SettingsStaggeredItem(2) {
            SettingsCard("Хранение и приватность") {
                Text(
                    "Все ваши заметки, таблицы, фото, напоминания и данные плагинов хранятся локально на вашем устройстве — без обязательной регистрации.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }.onFailure {
                        Toast.makeText(context, "Не удалось открыть браузер", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Политика конфиденциальности →")
                }
            }
        }

        SettingsStaggeredItem(3) {
            SettingsCard("Мини-туториал") {
                Text(
                    "Короткий экскурс по возможностям приложения без лишних шагов.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Button(
                    onClick = onStartTour,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Открыть экскурс по фичам", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        SettingsStaggeredItem(4) {
            SettingsCard("О проекте (версия 3.5)") {
                Text(
                    version35Description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        }
    }
}