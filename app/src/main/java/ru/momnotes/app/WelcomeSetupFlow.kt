package ru.momnotes.app

import androidx.activity.compose.BackHandler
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val WelcomeEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private val welcomeAccentNames = listOf(
    "Зелёный",
    "Бирюзовый",
    "Синий",
    "Фиолетовый",
    "Розовый",
    "Терракотовый"
)

@Composable
internal fun WelcomeSetupFlow(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onFinish: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    var showTitle by remember { mutableStateOf(false) }
    var previewAi by remember { mutableStateOf("Алиса") }

    BackHandler(enabled = true) {
        if (page > 1) page--
    }

    LaunchedEffect(Unit) {
        delay(260)
        showTitle = true
        delay(1250)
        page = 1
    }

    val accent by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primary,
        animationSpec = tween(320),
        label = "welcome-accent"
    )
    val secondary by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.secondary,
        animationSpec = tween(320),
        label = "welcome-secondary"
    )

    val ambientTransition = rememberInfiniteTransition(label = "welcome-ambient")
    val ambientPhase by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient-phase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        mixColors(MaterialTheme.colorScheme.background, accent, 0.11f),
                        MaterialTheme.colorScheme.background,
                        mixColors(MaterialTheme.colorScheme.background, secondary, 0.06f)
                    )
                )
            )
    ) {
        // Живые парящие световые сферы на фоне
        Canvas(modifier = Modifier.fillMaxSize()) {
            val orb1Center = Offset(
                x = size.width * (0.22f + 0.10f * sin(ambientPhase)),
                y = size.height * (0.16f + 0.05f * cos(ambientPhase * 0.7f))
            )
            val orb2Center = Offset(
                x = size.width * (0.82f + 0.09f * cos(ambientPhase * 0.8f)),
                y = size.height * (0.78f + 0.06f * sin(ambientPhase))
            )
            val r1 = size.width * 0.62f
            val r2 = size.width * 0.56f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.20f), Color.Transparent),
                    center = orb1Center,
                    radius = r1
                ),
                radius = r1,
                center = orb1Center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.16f), Color.Transparent),
                    center = orb2Center,
                    radius = r2
                ),
                radius = r2,
                center = orb2Center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            if (page > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..3).forEach { step ->
                            val isActive = step == page
                            val isPassed = step < page
                            val pillWidth by animateDpAsState(
                                targetValue = if (isActive) 34.dp else 12.dp,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "step-pill-w"
                            )
                            val pillColor by animateColorAsState(
                                targetValue = when {
                                    isActive -> accent
                                    isPassed -> accent.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                                },
                                animationSpec = tween(250),
                                label = "step-pill-c"
                            )
                            Box(
                                modifier = Modifier
                                    .height(7.dp)
                                    .width(pillWidth)
                                    .clip(CircleShape)
                                    .background(pillColor)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "Шаг $page из 3",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    TextButton(
                        onClick = onFinish,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "Пропустить",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        if (targetState > initialState) {
                            (fadeIn(tween(360, easing = WelcomeEase)) +
                                    slideInHorizontally(tween(400, easing = WelcomeEase)) { it / 6 }) togetherWith
                                    (fadeOut(tween(200)) +
                                            slideOutHorizontally(tween(260)) { -it / 8 })
                        } else {
                            (fadeIn(tween(360, easing = WelcomeEase)) +
                                    slideInHorizontally(tween(400, easing = WelcomeEase)) { -it / 6 }) togetherWith
                                    (fadeOut(tween(200)) +
                                            slideOutHorizontally(tween(260)) { it / 8 })
                        }
                    },
                    label = "welcome-pages"
                ) { current ->
                    if (current == 0) {
                        WelcomeIntroStage(
                            accent = accent,
                            showTitle = showTitle
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(
                                    text = when (current) {
                                        1 -> "Стиль и порядок"
                                        2 -> "ИИ-помощник"
                                        else -> "Всё готово!"
                                    },
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when (current) {
                                        1 -> "Настройте вид под себя — всё можно изменить позже в настройках."
                                        2 -> "Передавайте заметки в Алису, Gemini или DeepSeek в одно касание."
                                        else -> "Ваш личный блокнот настроен и готов к работе."
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                            }

                            when (current) {
                                1 -> WelcomeStepOneCard(
                                    settings = settings,
                                    accent = accent,
                                    onSettingsChange = onSettingsChange
                                )
                                2 -> WelcomeStepTwoCard(
                                    settings = settings,
                                    accent = accent,
                                    previewAi = previewAi,
                                    onPreviewAiChange = { previewAi = it },
                                    onSettingsChange = onSettingsChange
                                )
                                else -> WelcomeStepThreeCard(
                                    settings = settings,
                                    accent = accent
                                )
                            }

                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }

            if (page > 0) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (page > 1) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { page-- }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.ArrowBack,
                                    contentDescription = "Назад",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "Назад",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { if (page < 3) page++ else onFinish() },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = contrastColor(accent)
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = if (page < 3) "Далее →" else "Начать работу",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeIntroStage(
    accent: Color,
    showTitle: Boolean
) {
    val ringProgress = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(0f) }
    val cardScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "intro-scale"
    )

    LaunchedEffect(Unit) {
        launch {
            ringProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            delay(220)
            checkProgress.animateTo(1f, tween(480, easing = WelcomeEase))
        }
        launch {
            delay(460)
            rippleProgress.animateTo(1f, tween(820, easing = FastOutSlowInEasing))
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .size(170.dp)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                },
            contentAlignment = Alignment.Center
        ) {
            // Расходящееся свечение и кольцо
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                        center = center,
                        radius = size.minDimension * 0.5f
                    ),
                    radius = size.minDimension * 0.5f,
                    center = center
                )
                if (rippleProgress.value > 0f && rippleProgress.value < 1f) {
                    val rippleR = size.minDimension * (0.28f + 0.22f * rippleProgress.value)
                    drawCircle(
                        color = accent.copy(alpha = (1f - rippleProgress.value) * 0.48f),
                        radius = rippleR,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                shadowElevation = 12.dp,
                modifier = Modifier.size(104.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val strokeW = size.minDimension * 0.085f
                    val arcInset = strokeW / 2f
                    drawArc(
                        color = accent.copy(alpha = 0.16f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(arcInset, arcInset),
                        size = Size(size.width - strokeW, size.height - strokeW),
                        style = Stroke(width = strokeW)
                    )
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * ringProgress.value,
                        useCenter = false,
                        topLeft = Offset(arcInset, arcInset),
                        size = Size(size.width - strokeW, size.height - strokeW),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    val p = checkProgress.value
                    if (p > 0f) {
                        val p1 = Offset(size.width * 0.28f, size.height * 0.53f)
                        val p2 = Offset(size.width * 0.44f, size.height * 0.69f)
                        val p3 = Offset(size.width * 0.74f, size.height * 0.35f)
                        val path = Path().apply {
                            moveTo(p1.x, p1.y)
                            val firstLeg = (p / 0.42f).coerceIn(0f, 1f)
                            lineTo(
                                p1.x + (p2.x - p1.x) * firstLeg,
                                p1.y + (p2.y - p1.y) * firstLeg
                            )
                            if (p > 0.42f) {
                                val secondLeg = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
                                lineTo(
                                    p2.x + (p3.x - p2.x) * secondLeg,
                                    p2.y + (p3.y - p2.y) * secondLeg
                                )
                            }
                        }
                        drawPath(
                            path = path,
                            color = accent,
                            style = Stroke(
                                width = strokeW,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showTitle,
            enter = fadeIn(tween(420, easing = WelcomeEase)) +
                    slideInVertically(tween(460, easing = WelcomeEase)) { it / 4 }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Отлично!",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Настроим заметки под вас за 10 секунд",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun WelcomeStepOneCard(
    settings: AppSettings,
    accent: Color,
    onSettingsChange: (AppSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Живой мини-предпросмотр заметки
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(accent)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Пример заметки",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                settings.theme,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                color = accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        "Так будут выглядеть карточки в вашем стиле",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.Filled.Star,
                    contentDescription = null,
                    tint = Color(0xFFFFC857),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Визуальные карточки темы
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Тема оформления",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Тёмная", "Светлая", "Системная").forEach { themeName ->
                            val selected = settings.theme == themeName
                            val borderColor by animateColorAsState(
                                targetValue = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                animationSpec = tween(200),
                                label = "theme-card-border"
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                border = BorderStroke(if (selected) 1.6.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSettingsChange(settings.copy(theme = themeName)) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    ThemePreviewSwatch(themeName = themeName, accent = accent)
                                    Text(
                                        themeName,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Выбор главного акцента
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Цвет акцента",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            settings.accent,
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        welcomeAccentNames.forEach { name ->
                            val dotColor = accentColor(name)
                            val chosen = settings.accent == name
                            val scale by animateFloatAsState(
                                targetValue = if (chosen) 1.14f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "accent-dot-scale"
                            )
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .then(
                                        if (chosen) {
                                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                                .padding(2.dp)
                                                .border(1.5.dp, dotColor, CircleShape)
                                        } else Modifier
                                    )
                                    .clickable { onSettingsChange(settings.copy(accent = name)) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (chosen) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = name,
                                        tint = contrastColor(dotColor),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                ChoiceRow(
                    "Сортировка заметок",
                    settings.sortBy,
                    listOf("По дате изменения", "По дате создания", "По названию")
                ) {
                    onSettingsChange(settings.copy(sortBy = it))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                ChoiceRow(
                    "Избранное",
                    settings.favoriteBehavior,
                    listOf("Поднимать наверх", "Только избранное", "Обычный порядок")
                ) {
                    onSettingsChange(settings.copy(favoriteBehavior = it))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                SettingSwitch("Автосохранение при вводе", settings.autoSave) {
                    onSettingsChange(settings.copy(autoSave = it))
                }
                SettingSwitch("Подтверждать удаление", settings.confirmDelete) {
                    onSettingsChange(settings.copy(confirmDelete = it))
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewSwatch(themeName: String, accent: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
    ) {
        when (themeName) {
            "Тёмная" -> {
                Box(Modifier.fillMaxSize().background(Color(0xFF141A17)))
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.width(28.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.8f)))
                        Box(Modifier.width(18.dp).height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
                    }
                }
            }
            "Светлая" -> {
                Box(Modifier.fillMaxSize().background(Color(0xFFF6F7F4)))
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.width(28.dp).height(4.dp).clip(CircleShape).background(Color(0xFF1E2420).copy(alpha = 0.8f)))
                        Box(Modifier.width(18.dp).height(3.dp).clip(CircleShape).background(Color(0xFF1E2420).copy(alpha = 0.35f)))
                    }
                }
            }
            else -> {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).height(34.dp).background(Color(0xFF141A17)))
                    Box(Modifier.weight(1f).height(34.dp).background(Color(0xFFF6F7F4)))
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .border(1.5.dp, Color.White, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun WelcomeStepTwoCard(
    settings: AppSettings,
    accent: Color,
    previewAi: String,
    onPreviewAiChange: (String) -> Unit,
    onSettingsChange: (AppSettings) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Алиса", "Gemini", "DeepSeek").forEach { ai ->
                    val chosen = previewAi == ai
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPreviewAiChange(ai) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (chosen) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            if (chosen) 1.5.dp else 1.dp,
                            if (chosen) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AiAssistantIcon(ai, size = 24.dp)
                            Text(
                                ai,
                                color = if (chosen) accent else MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiAssistantIcon(previewAi, size = 16.dp)
                        Text(
                            "Что получит $previewAi:",
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "Заголовок + текст заметки + таблицы и список дел аккуратным готовым запросом.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            ChoiceRow(
                "Действие кнопки ИИ",
                settings.aiTransfer,
                listOf("Открыть приложение ИИ", "Копировать запрос")
            ) {
                onSettingsChange(settings.copy(aiTransfer = it))
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Подсказка: в любой заметке запрос также автоматически копируется в буфер обмена — достаточно просто вставить.",
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun WelcomeStepThreeCard(
    settings: AppSettings,
    accent: Color
) {
    val pulseTransition = rememberInfiniteTransition(label = "ready-emblem")
    val bobY by pulseTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ready-bob"
    )
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ready-glow"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(104.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(accent.copy(alpha = glowAlpha), Color.Transparent)
                        ),
                        radius = size.minDimension * 0.5f
                    )
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer { translationY = bobY.dp.toPx() }
                        .shadow(10.dp, RoundedCornerShape(22.dp), clip = false)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(accent, mixColors(accent, Color.Black, 0.22f))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(36.dp)) {
                        val w = size.width
                        val h = size.height
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.94f),
                            topLeft = Offset(w * 0.14f, h * 0.08f),
                            size = Size(w * 0.72f, h * 0.84f),
                            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
                        )
                        drawLine(
                            color = accent,
                            start = Offset(w * 0.30f, h * 0.34f),
                            end = Offset(w * 0.70f, h * 0.34f),
                            strokeWidth = w * 0.09f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = accent.copy(alpha = 0.72f),
                            start = Offset(w * 0.30f, h * 0.52f),
                            end = Offset(w * 0.68f, h * 0.52f),
                            strokeWidth = w * 0.08f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = accent.copy(alpha = 0.48f),
                            start = Offset(w * 0.30f, h * 0.70f),
                            end = Offset(w * 0.56f, h * 0.70f),
                            strokeWidth = w * 0.08f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Добро пожаловать в «Удобные заметки»",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Оформление: ${settings.theme} · Акцент: ${settings.accent}",
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WelcomeFeatureHighlightRow(
                    emoji = "🔒",
                    title = "Без регистрации и облака",
                    subtitle = "Заметки хранятся прямо на телефоне, важные можно закрыть ПИН-кодом.",
                    accent = accent
                )
                WelcomeFeatureHighlightRow(
                    emoji = "📲",
                    title = "Быстрый перенос по QR",
                    subtitle = "Перекидывайте заметки на новый телефон или ПК по локальному Wi-Fi.",
                    accent = accent
                )
                WelcomeFeatureHighlightRow(
                    emoji = "🧩",
                    title = "Таблицы, будильники и плагины",
                    subtitle = "Списки дел, живые фоны, экспорт в PDF/HTML и полезные мини-инструменты.",
                    accent = accent
                )
            }
        }
    }
}

@Composable
private fun WelcomeFeatureHighlightRow(
    emoji: String,
    title: String,
    subtitle: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 16.sp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}