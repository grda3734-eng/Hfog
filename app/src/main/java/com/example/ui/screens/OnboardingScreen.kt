package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.KeypadLayoutStyle
import com.example.data.NavigationLayoutMode
import com.example.data.ThemePreference
import com.example.data.UserSettings
import com.example.ui.CalculatorViewModel
import com.example.ui.components.FormalPanelCard
import com.example.ui.components.LtrMathContainer
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCalcPalette
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

@Composable
fun OnboardingScreen(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val infinite = rememberInfiniteTransition(label = "onboarding_anim")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                // Top bar: Brand + Skip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LtrMathContainer {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = "ε",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                            Text(
                                text = "epsilon",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }

                    TextButton(
                        onClick = { viewModel.completeOnboarding() },
                        modifier = Modifier.testTag("onboarding_skip_button"),
                    ) {
                        Text(strings.onboardingSkip)
                    }
                }

                // Pager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { page ->
                    when (page) {
                        0 -> WelcomeLanguageSlide(
                            phase = phase,
                            settings = settings,
                            strings = strings,
                            onSelectLanguage = { viewModel.setLanguage(it) },
                        )
                        1 -> EnginesBlueprintSlide(
                            phase = phase,
                            strings = strings,
                            language = settings.language,
                        )
                        2 -> LayoutCustomizerSlide(
                            settings = settings,
                            strings = strings,
                            onKeypadSelect = { viewModel.setKeypadLayout(it) },
                            onNavSelect = { viewModel.setNavigationLayout(it) },
                            onThemeSelect = { viewModel.setTheme(it) },
                        )
                        else -> PrivacyPrecisionSlide(
                            phase = phase,
                            strings = strings,
                        )
                    }
                }

                // Bottom Navigation Controls & Page Dots
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            modifier = Modifier.testTag("onboarding_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.onboardingBack)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(88.dp))
                    }

                    // Indicator Dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(4) { idx ->
                            val selected = pagerState.currentPage == idx
                            val dotWidth by animateDpAsState(
                                targetValue = if (selected) 24.dp else 8.dp,
                                animationSpec = spring(),
                                label = "dot_w",
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(dotWidth)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                    ),
                            )
                        }
                    }

                    if (pagerState.currentPage < 3) {
                        Button(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            },
                            modifier = Modifier.testTag("onboarding_next_button"),
                        ) {
                            Text(strings.onboardingNext)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        Button(
                            onClick = { viewModel.completeOnboarding() },
                            modifier = Modifier.testTag("onboarding_launch_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.onboardingLaunch)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeLanguageSlide(
    phase: Float,
    settings: UserSettings,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val palette = LocalCalcPalette.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val gridColor = palette.gridLine

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Creative Precision Harmonic & Reticle Canvas
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            shape = RoundedCornerShape(20.dp),
            color = palette.displayPanel,
            border = BorderStroke(1.dp, palette.cardBorder),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val step = 28.dp.toPx()

                    var gx = 0f
                    while (gx < w) {
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                        gx += step
                    }
                    var gy = 0f
                    while (gy < h) {
                        drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                        gy += step
                    }

                    // Damped harmonic wave e^(-x^2) * cos(kx - phase)
                    val wave1 = Path()
                    val wave2 = Path()
                    val samples = 140
                    for (i in 0..samples) {
                        val t = i.toFloat() / samples
                        val nx = (t - 0.5f) * 4f
                        val env = exp((-nx * nx * 0.45f).toDouble()).toFloat()
                        val y1 = h * 0.5f - env * sin(nx * 3.5f - phase) * (h * 0.28f)
                        val y2 = h * 0.5f - env * cos(nx * 2.5f + phase * 0.7f) * (h * 0.20f)
                        val sx = t * w
                        if (i == 0) {
                            wave1.moveTo(sx, y1)
                            wave2.moveTo(sx, y2)
                        } else {
                            wave1.lineTo(sx, y1)
                            wave2.lineTo(sx, y2)
                        }
                    }
                    drawPath(wave2, color = secondary.copy(alpha = 0.55f), style = Stroke(width = 3f, cap = StrokeCap.Round))
                    drawPath(wave1, color = primary, style = Stroke(width = 4.5f, cap = StrokeCap.Round))

                    // Concentric precision reticle
                    val cx = w / 2f
                    val cy = h / 2f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = 96.dp.toPx(),
                        ),
                        radius = 96.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                    drawCircle(primary.copy(alpha = 0.45f), radius = 48.dp.toPx(), center = Offset(cx, cy), style = Stroke(2f))
                    drawCircle(secondary.copy(alpha = 0.35f), radius = 68.dp.toPx(), center = Offset(cx, cy), style = Stroke(1.2f))
                }

                Text(
                    text = "ε",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 54.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Text(
            text = strings.onboardingTitle1,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = strings.onboardingSubtitle1,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        FormalPanelCard {
            Text(
                text = strings.onboardingChooseLang,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = settings.language == lang,
                        onClick = { onSelectLanguage(lang) },
                        label = {
                            Text(
                                text = lang.nativeLabel,
                                fontWeight = if (settings.language == lang) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        modifier = Modifier.testTag("onb_lang_${lang.code}"),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EnginesBlueprintSlide(
    phase: Float,
    strings: AppStrings,
    language: AppLanguage,
) {
    val palette = LocalCalcPalette.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            shape = RoundedCornerShape(20.dp),
            color = palette.displayPanel,
            border = BorderStroke(1.dp, palette.cardBorder),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val orbitR = minOf(size.width, size.height) * 0.34f

                drawCircle(primary.copy(alpha = 0.25f), radius = orbitR, center = Offset(cx, cy), style = Stroke(2f))
                drawCircle(secondary.copy(alpha = 0.20f), radius = orbitR * 0.56f, center = Offset(cx, cy), style = Stroke(1.5f))

                // 10 orbital precision nodes
                val nodeColors = listOf(primary, secondary, tertiary)
                for (i in 0 until 10) {
                    val angle = (i * 2.0 * PI / 10.0) + phase * 0.25
                    val nx = cx + (orbitR * cos(angle)).toFloat()
                    val ny = cy + (orbitR * sin(angle)).toFloat()
                    drawLine(
                        color = primary.copy(alpha = 0.3f),
                        start = Offset(cx, cy),
                        end = Offset(nx, ny),
                        strokeWidth = 1.5f,
                    )
                    drawCircle(
                        color = nodeColors[i % 3],
                        radius = 7.dp.toPx(),
                        center = Offset(nx, ny),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.8f),
                        radius = 2.5.dp.toPx(),
                        center = Offset(nx, ny),
                    )
                }
                drawCircle(primary, radius = 16.dp.toPx(), center = Offset(cx, cy))
                drawCircle(Color.White, radius = 5.dp.toPx(), center = Offset(cx, cy))
            }
        }

        Text(
            text = strings.onboardingTitle2,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = strings.onboardingSubtitle2,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        FormalPanelCard {
            val moduleTags = listOf(
                strings.navScientific,
                strings.navProgrammer,
                strings.navGrapher,
                strings.navEquations,
                strings.navMatrices,
                strings.navFormulas,
                strings.navStatistics,
                strings.navUnits,
                strings.navFinanceDate,
                strings.navHistoryVars,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                moduleTags.forEach { title ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, palette.cardBorder),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LayoutCustomizerSlide(
    settings: UserSettings,
    strings: AppStrings,
    onKeypadSelect: (KeypadLayoutStyle) -> Unit,
    onNavSelect: (NavigationLayoutMode) -> Unit,
    onThemeSelect: (ThemePreference) -> Unit,
) {
    val palette = LocalCalcPalette.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Live Blueprint Wireframe Preview of chosen Keypad & Navigation Layout
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            shape = RoundedCornerShape(18.dp),
            color = palette.displayPanel,
            border = BorderStroke(1.dp, palette.cardBorder),
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                val w = size.width
                val h = size.height
                val cols = when (settings.keypadLayout) {
                    KeypadLayoutStyle.COMPACT -> 4
                    KeypadLayoutStyle.STANDARD -> 5
                    KeypadLayoutStyle.WORKSTATION -> 6
                }
                val hasBottomBar = settings.navigationLayout == NavigationLayoutMode.BOTTOM_BAR
                val hasDrawerIndicator = settings.navigationLayout == NavigationLayoutMode.DRAWER

                // Display bar wireframe
                val dispH = h * 0.24f
                drawRoundRect(
                    color = primary.copy(alpha = 0.22f),
                    topLeft = Offset(0f, 0f),
                    size = Size(w, dispH),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                )
                if (hasDrawerIndicator) {
                    drawRoundRect(
                        color = secondary.copy(alpha = 0.8f),
                        topLeft = Offset(8.dp.toPx(), 6.dp.toPx()),
                        size = Size(16.dp.toPx(), dispH - 12.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                }

                // Grid wireframe
                val gridTop = dispH + 8.dp.toPx()
                val bottomReserve = if (hasBottomBar) 22.dp.toPx() else 0f
                val gridH = (h - gridTop - bottomReserve).coerceAtLeast(24f)
                val rows = 4
                val gap = 4.dp.toPx()
                val cellW = (w - gap * (cols - 1)) / cols
                val cellH = (gridH - gap * (rows - 1)) / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val isEq = (r == rows - 1 && c == cols - 1)
                        drawRoundRect(
                            color = if (isEq) primary else palette.cardBorder,
                            topLeft = Offset(c * (cellW + gap), gridTop + r * (cellH + gap)),
                            size = Size(cellW, cellH),
                            cornerRadius = CornerRadius(4.dp.toPx()),
                        )
                    }
                }
                if (hasBottomBar) {
                    drawRoundRect(
                        color = secondary.copy(alpha = 0.3f),
                        topLeft = Offset(0f, h - 16.dp.toPx()),
                        size = Size(w, 16.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                    )
                }
            }
        }

        Text(
            text = strings.onboardingTitle3,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = strings.onboardingSubtitle3,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        FormalPanelCard {
            Text(strings.keypadLayoutLabel, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    KeypadLayoutStyle.STANDARD to strings.keypadStandard,
                    KeypadLayoutStyle.COMPACT to strings.keypadCompact,
                    KeypadLayoutStyle.WORKSTATION to strings.keypadWorkstation,
                ).forEach { (style, lbl) ->
                    FilterChip(
                        selected = settings.keypadLayout == style,
                        onClick = { onKeypadSelect(style) },
                        label = { Text(lbl) },
                        modifier = Modifier.testTag("onb_keypad_${style.name}"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(strings.navLayoutLabel, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    NavigationLayoutMode.ADAPTIVE to strings.navLayoutAdaptive,
                    NavigationLayoutMode.DRAWER to strings.navLayoutDrawer,
                    NavigationLayoutMode.BOTTOM_BAR to strings.navLayoutBottom,
                ).forEach { (mode, lbl) ->
                    FilterChip(
                        selected = settings.navigationLayout == mode,
                        onClick = { onNavSelect(mode) },
                        label = { Text(lbl) },
                        modifier = Modifier.testTag("onb_nav_${mode.name}"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(strings.themeLabel, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    ThemePreference.DARK to strings.themeDark,
                    ThemePreference.LIGHT to strings.themeLight,
                    ThemePreference.SYSTEM to strings.themeSystem,
                ).forEach { (pref, lbl) ->
                    FilterChip(
                        selected = settings.themePreference == pref,
                        onClick = { onThemeSelect(pref) },
                        label = { Text(lbl) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyPrecisionSlide(
    phase: Float,
    strings: AppStrings,
) {
    val palette = LocalCalcPalette.current
    val secondary = MaterialTheme.colorScheme.secondary
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            shape = RoundedCornerShape(20.dp),
            color = palette.displayPanel,
            border = BorderStroke(1.dp, palette.cardBorder),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = minOf(size.width, size.height) * 0.38f

                    // Rotating geometric octagon shield
                    val sides = 8
                    for (ring in 1..3) {
                        val r = maxR * (ring / 3f)
                        val rot = phase * (if (ring % 2 == 0) 0.25f else -0.2f)
                        val path = Path()
                        for (i in 0 until sides) {
                            val a = rot + (i * 2.0 * PI / sides).toFloat()
                            val px = cx + r * cos(a)
                            val py = cy + r * sin(a)
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        path.close()
                        drawPath(
                            path = path,
                            color = if (ring == 3) secondary else primary.copy(alpha = 0.45f),
                            style = Stroke(width = if (ring == 3) 3f else 1.5f),
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = strings.precisionBadge,
                    tint = secondary,
                    modifier = Modifier.size(44.dp),
                )
            }
        }

        Text(
            text = strings.onboardingTitle4,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = strings.onboardingSubtitle4,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        FormalPanelCard(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp).size(24.dp),
                    )
                }
                Column {
                    Text(
                        text = strings.aboutCreatorLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = strings.aboutCreatorName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = strings.precisionBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}
