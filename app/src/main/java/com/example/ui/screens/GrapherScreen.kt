package com.example.ui.screens

import android.graphics.Paint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.AngleUnit
import com.example.engine.GraphExtremum
import com.example.engine.ScientificEngine
import com.example.ui.CalculatorViewModel
import com.example.ui.components.ExportActionRow
import com.example.ui.components.FormalPanelCard
import com.example.ui.components.LtrMathContainer
import com.example.ui.components.MetricKeyValueRow
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCalcPalette
import com.example.util.ReportExportHelper
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

private data class GraphAnalysisState(
    val integralText: String,
    val roots: List<Double>,
    val extrema: List<GraphExtremum>,
    val intersections: List<Pair<Double, Double>>,
)

@Composable
fun GrapherScreen(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val variables by viewModel.variables.collectAsStateWithLifecycle()
    val palette = LocalCalcPalette.current
    val context = LocalContext.current
    val customVarMap = remember(variables) { variables.associate { it.name to it.value } }

    var expr1 by remember { mutableStateOf("sin(x) * x / 2") }
    var expr2 by remember { mutableStateOf("x^2 / 4 - 2") }
    var expr3 by remember { mutableStateOf("") }

    var activeTab by remember { mutableIntStateOf(0) } // 0: Plot, 1: Value Table
    var centerX by remember { mutableDoubleStateOf(0.0) }
    var centerY by remember { mutableDoubleStateOf(0.0) }
    var spanX by remember { mutableDoubleStateOf(12.0) }
    var traceMode by remember { mutableStateOf(false) }
    var traceX by remember { mutableDoubleStateOf(1.0) }

    var rangeA by remember { mutableStateOf("-5") }
    var rangeB by remember { mutableStateOf("5") }
    var tableStepStr by remember { mutableStateOf("0.5") }
    var analysis by remember { mutableStateOf<GraphAnalysisState?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Mode Switch: Plot vs Value Table
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text(strings.plotTabLabel) },
                    modifier = Modifier.testTag("graph_tab_plot"),
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text(strings.tableTabLabel) },
                    modifier = Modifier.testTag("graph_tab_table"),
                )
            }

            if (activeTab == 0) {
                // Canvas Plotter Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    color = palette.displayPanel,
                    border = BorderStroke(1.dp, palette.cardBorder),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        val gridColor = palette.gridLine
                        val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
                        val curveColors = palette.graphColors
                        val extremumColor = MaterialTheme.colorScheme.tertiary
                        val intersectionColor = Color(0xFF00E5FF)

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(traceMode, spanX, centerX, centerY) {
                                    if (traceMode) {
                                        detectDragGestures { change, _ ->
                                            change.consume()
                                            val normX = (change.position.x / size.width.toDouble()) - 0.5
                                            traceX = centerX + normX * spanX
                                        }
                                    } else {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            val safeZoom = zoom.coerceIn(0.5f, 2.0f)
                                            val newSpan = (spanX / safeZoom).coerceIn(0.5, 200.0)
                                            val unitsPerPx = newSpan / size.width.toDouble()
                                            centerX -= pan.x * unitsPerPx
                                            centerY += pan.y * unitsPerPx
                                            spanX = newSpan
                                        }
                                    }
                                }
                                .testTag("graph_canvas"),
                        ) {
                            val w = size.width
                            val h = size.height
                            if (w <= 0f || h <= 0f) return@Canvas

                            val spanY = spanX * (h / w)
                            val minX = centerX - spanX / 2.0
                            val maxX = centerX + spanX / 2.0
                            val minY = centerY - spanY / 2.0
                            val maxY = centerY + spanY / 2.0

                            fun toScreenX(x: Double): Float = ((x - minX) / spanX * w).toFloat()
                            fun toScreenY(y: Double): Float = (h - (y - minY) / spanY * h).toFloat()

                            val step = niceGridStep(spanX)
                            val paint = Paint().apply {
                                color = labelColor
                                textSize = 24f
                                isAntiAlias = true
                            }

                            val startGx = floor(minX / step) * step
                            var gx = startGx
                            while (gx <= maxX) {
                                val sx = toScreenX(gx)
                                drawLine(gridColor, Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
                                if (abs(gx) > step * 0.1) {
                                    val labelY = toScreenY(0.0).coerceIn(28f, h - 10f)
                                    drawContext.canvas.nativeCanvas.drawText(
                                        ScientificEngine.formatNumber(gx, 3, false),
                                        sx + 4f,
                                        labelY - 4f,
                                        paint,
                                    )
                                }
                                gx += step
                            }

                            val startGy = floor(minY / step) * step
                            var gy = startGy
                            while (gy <= maxY) {
                                val sy = toScreenY(gy)
                                drawLine(gridColor, Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
                                if (abs(gy) > step * 0.1) {
                                    val labelX = toScreenX(0.0).coerceIn(8f, w - 70f)
                                    drawContext.canvas.nativeCanvas.drawText(
                                        ScientificEngine.formatNumber(gy, 3, false),
                                        labelX + 6f,
                                        sy - 4f,
                                        paint,
                                    )
                                }
                                gy += step
                            }

                            val zeroX = toScreenX(0.0)
                            val zeroY = toScreenY(0.0)
                            if (zeroX in 0f..w) {
                                drawLine(axisColor, Offset(zeroX, 0f), Offset(zeroX, h), strokeWidth = 2f)
                            }
                            if (zeroY in 0f..h) {
                                drawLine(axisColor, Offset(0f, zeroY), Offset(w, zeroY), strokeWidth = 2f)
                            }

                            val expressions = listOf(expr1, expr2, expr3)
                            val sampleSteps = 260
                            expressions.forEachIndexed { idx, expr ->
                                if (expr.isNotBlank()) {
                                    val path = Path()
                                    var drawing = false
                                    var prevScreenY = 0f
                                    for (i in 0..sampleSteps) {
                                        val x = minX + (i.toDouble() / sampleSteps) * spanX
                                        val y = ScientificEngine.evaluateRaw(
                                            expression = expr,
                                            angleUnit = AngleUnit.RAD,
                                            xValue = x,
                                            customVars = customVarMap,
                                        )
                                        if (y != null && y.isFinite()) {
                                            val sx = toScreenX(x)
                                            val sy = toScreenY(y)
                                            if (abs(sy) > h * 4) {
                                                drawing = false
                                            } else if (!drawing || abs(sy - prevScreenY) > h * 0.9f) {
                                                path.moveTo(sx, sy)
                                                drawing = true
                                            } else {
                                                path.lineTo(sx, sy)
                                            }
                                            prevScreenY = sy
                                        } else {
                                            drawing = false
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = curveColors[idx % curveColors.size],
                                        style = Stroke(width = 4f, cap = StrokeCap.Round),
                                    )
                                }
                            }

                            // Plot analyzed roots, extrema, and intersections
                            analysis?.let { aState ->
                                aState.roots.forEach { rx ->
                                    val sx = toScreenX(rx)
                                    val sy = toScreenY(0.0)
                                    if (sx in 0f..w && sy in 0f..h) {
                                        drawCircle(curveColors[0], radius = 8f, center = Offset(sx, sy))
                                        drawCircle(Color.White, radius = 3.5f, center = Offset(sx, sy))
                                    }
                                }
                                aState.extrema.forEach { ex ->
                                    val sx = toScreenX(ex.x)
                                    val sy = toScreenY(ex.y)
                                    if (sx in 0f..w && sy in 0f..h) {
                                        drawCircle(extremumColor, radius = 8f, center = Offset(sx, sy))
                                        drawCircle(Color.White, radius = 3f, center = Offset(sx, sy))
                                    }
                                }
                                aState.intersections.forEach { (ix, iy) ->
                                    val sx = toScreenX(ix)
                                    val sy = toScreenY(iy)
                                    if (sx in 0f..w && sy in 0f..h) {
                                        drawCircle(intersectionColor, radius = 9f, center = Offset(sx, sy))
                                        drawCircle(Color.Black, radius = 3.5f, center = Offset(sx, sy))
                                    }
                                }
                            }

                            // Trace Crosshair on f1(x)
                            if (traceMode && expr1.isNotBlank()) {
                                val ty = ScientificEngine.evaluateRaw(
                                    expression = expr1,
                                    angleUnit = AngleUnit.RAD,
                                    xValue = traceX,
                                    customVars = customVarMap,
                                )
                                val sx = toScreenX(traceX)
                                drawLine(
                                    color = Color.White.copy(alpha = 0.5f),
                                    start = Offset(sx, 0f),
                                    end = Offset(sx, h),
                                    strokeWidth = 1.5f,
                                )
                                if (ty != null && ty.isFinite()) {
                                    val sy = toScreenY(ty)
                                    drawCircle(curveColors[0], radius = 9f, center = Offset(sx, sy))
                                    drawCircle(Color.White, radius = 4f, center = Offset(sx, sy))
                                }
                            }
                        }

                        // Overlay zoom & reset controls
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            ) {
                                Row {
                                    IconButton(
                                        onClick = { spanX = (spanX * 0.7).coerceAtLeast(0.5) },
                                        modifier = Modifier.testTag("graph_zoom_in"),
                                    ) {
                                        Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom In")
                                    }
                                    IconButton(
                                        onClick = { spanX = (spanX * 1.4).coerceAtMost(200.0) },
                                        modifier = Modifier.testTag("graph_zoom_out"),
                                    ) {
                                        Icon(Icons.Outlined.ZoomOut, contentDescription = "Zoom Out")
                                    }
                                    IconButton(
                                        onClick = {
                                            centerX = 0.0
                                            centerY = 0.0
                                            spanX = 12.0
                                        },
                                        modifier = Modifier.testTag("graph_reset"),
                                    ) {
                                        Icon(Icons.Outlined.CenterFocusStrong, contentDescription = "Reset View")
                                    }
                                }
                            }
                        }
                    }
                }

                // Trace readout & toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = traceMode,
                        onClick = { traceMode = !traceMode },
                        label = { Text(strings.traceLabel) },
                        modifier = Modifier.testTag("graph_trace_toggle"),
                    )
                    if (traceMode && expr1.isNotBlank()) {
                        val ty = ScientificEngine.evaluateRaw(expr1, AngleUnit.RAD, traceX, customVars = customVarMap)
                        val dy = ScientificEngine.numericalDerivative(expr1, traceX, AngleUnit.RAD, customVars = customVarMap)
                        LtrMathContainer {
                            Text(
                                text = "x=${ScientificEngine.formatNumber(traceX, 3, false)} | y=${ty?.let { ScientificEngine.formatNumber(it, 4, false) } ?: "—"} | f'=${dy?.let { ScientificEngine.formatNumber(it, 3, false) } ?: "—"}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            } else {
                // Value Table (x, f1(x), f2(x))
                val aVal = rangeA.toDoubleOrNull() ?: -5.0
                val bVal = rangeB.toDoubleOrNull() ?: 5.0
                val stepVal = (tableStepStr.toDoubleOrNull() ?: 0.5).coerceAtLeast(0.05)
                val rows = remember(expr1, expr2, aVal, bVal, stepVal, customVarMap) {
                    ScientificEngine.generateTable(
                        expr1 = expr1,
                        expr2 = expr2,
                        startX = minOf(aVal, bVal),
                        endX = maxOf(aVal, bVal),
                        step = stepVal,
                        angleUnit = AngleUnit.RAD,
                        customVars = customVarMap,
                    )
                }

                FormalPanelCard {
                    LtrMathContainer {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = rangeA,
                                onValueChange = { rangeA = it },
                                label = { Text("a") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = rangeB,
                                onValueChange = { rangeB = it },
                                label = { Text("b") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = tableStepStr,
                                onValueChange = { tableStepStr = it },
                                label = { Text(strings.tableStepLabel) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LtrMathContainer {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("x", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("f₁(x)", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = palette.graphColors[0], modifier = Modifier.weight(1f))
                            Text("f₂(x)", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = palette.graphColors[1], modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(modifier = Modifier.padding(bottom = 4.dp))
                        rows.take(40).forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(ScientificEngine.formatNumber(row.x, 3, false), fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text(row.y1?.let { ScientificEngine.formatNumber(it, 4, false) } ?: "—", fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text(row.y2?.let { ScientificEngine.formatNumber(it, 4, false) } ?: "—", fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ExportActionRow(
                        pdfLabel = strings.exportPdf,
                        csvLabel = strings.exportCsv,
                        onExportPdf = {
                            val lines = listOf("f1(x) = $expr1", "f2(x) = $expr2", "") +
                                rows.map { r -> "x=${ScientificEngine.formatNumber(r.x, 3, false)} | f1=${r.y1?.let { ScientificEngine.formatNumber(it, 4, false) } ?: "—"} | f2=${r.y2?.let { ScientificEngine.formatNumber(it, 4, false) } ?: "—"}" }
                            ReportExportHelper.exportPdf(context, "epsilon_table", strings.tableTabLabel, "[$aVal, $bVal]", lines, strings.tableTabLabel)
                                .onFailure { Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show() }
                        },
                        onExportCsv = {
                            val csvRows = rows.map { r ->
                                listOf(
                                    ScientificEngine.formatNumber(r.x, 4, false),
                                    r.y1?.let { ScientificEngine.formatNumber(it, 6, false) } ?: "",
                                    r.y2?.let { ScientificEngine.formatNumber(it, 6, false) } ?: "",
                                )
                            }
                            ReportExportHelper.exportCsv(context, "epsilon_table", listOf("x", "f1(x)", "f2(x)"), csvRows, strings.tableTabLabel)
                                .onFailure { Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show() }
                        },
                    )
                }
            }

            // Function Inputs (LTR math expressions)
            FormalPanelCard {
                Text(
                    text = strings.functionsHint,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                LtrMathContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FunctionInputRow("f₁(x) =", expr1, { expr1 = it }, palette.graphColors[0], "graph_f1_input")
                        FunctionInputRow("f₂(x) =", expr2, { expr2 = it }, palette.graphColors[1], "graph_f2_input")
                        FunctionInputRow("f₃(x) =", expr3, { expr3 = it }, palette.graphColors[2], "graph_f3_input")
                    }
                }
            }

            // Numerical Roots, Extrema, Intersections & Definite Integral
            FormalPanelCard {
                Text(
                    text = strings.analysisTitle,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                LtrMathContainer {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = rangeA,
                            onValueChange = { rangeA = it },
                            label = { Text("a") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = rangeB,
                            onValueChange = { rangeB = it },
                            label = { Text("b") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                val a = rangeA.toDoubleOrNull() ?: -5.0
                                val b = rangeB.toDoubleOrNull() ?: 5.0
                                val lo = minOf(a, b)
                                val hi = maxOf(a, b)
                                val integral = ScientificEngine.numericalIntegral(expr1, a, b, AngleUnit.RAD, customVars = customVarMap)
                                val roots = ScientificEngine.findRootsInRange(expr1, lo, hi, AngleUnit.RAD, customVars = customVarMap)
                                val extrema = ScientificEngine.findExtremaInRange(expr1, lo, hi, AngleUnit.RAD, customVars = customVarMap)
                                val intersections = ScientificEngine.findIntersections(expr1, expr2, lo, hi, AngleUnit.RAD, customVars = customVarMap)
                                val intText = integral?.let { ScientificEngine.formatNumber(it, 6, false) } ?: strings.noneFoundLabel
                                analysis = GraphAnalysisState(intText, roots, extrema, intersections)
                                viewModel.recordModuleCalculation(
                                    mode = "Grapher Analysis",
                                    expression = "∫[$a,$b] ($expr1) dx",
                                    result = intText,
                                    numeric = integral,
                                )
                            },
                            modifier = Modifier.testTag("graph_analyze_button"),
                        ) {
                            Text(strings.analyzeButton)
                        }
                    }
                }

                analysis?.let { aState ->
                    Spacer(modifier = Modifier.height(10.dp))
                    MetricKeyValueRow(strings.integralLabel, aState.integralText, highlightValue = true)
                    MetricKeyValueRow(
                        label = strings.rootsLabel,
                        value = if (aState.roots.isEmpty()) strings.noneFoundLabel else aState.roots.joinToString(", ") {
                            ScientificEngine.formatNumber(it, 4, false)
                        },
                    )
                    MetricKeyValueRow(
                        label = strings.extremaLabel,
                        value = if (aState.extrema.isEmpty()) strings.noneFoundLabel else aState.extrema.joinToString(" | ") { ex ->
                            val kind = if (ex.isMaximum) "Max" else "Min"
                            "$kind(${ScientificEngine.formatNumber(ex.x, 2, false)}, ${ScientificEngine.formatNumber(ex.y, 2, false)})"
                        },
                    )
                    MetricKeyValueRow(
                        label = strings.intersectionsLabel,
                        value = if (aState.intersections.isEmpty()) strings.noneFoundLabel else aState.intersections.joinToString(" | ") { (ix, iy) ->
                            "(${ScientificEngine.formatNumber(ix, 2, false)}, ${ScientificEngine.formatNumber(iy, 2, false)})"
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun FunctionInputRow(
    prefix: String,
    value: String,
    onValueChange: (String) -> Unit,
    accentColor: Color,
    tag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = prefix,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            modifier = Modifier.width(64.dp),
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            placeholder = { Text("sin(x), x^2 - 1, ...", fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp) },
            modifier = Modifier
                .weight(1f)
                .testTag(tag),
        )
    }
}

private fun niceGridStep(span: Double): Double {
    val raw = span / 6.0
    val mag = 10.0.pow(floor(log10(raw)))
    val norm = raw / mag
    val nice = when {
        norm < 1.5 -> 1.0
        norm < 3.5 -> 2.0
        norm < 7.5 -> 5.0
        else -> 10.0
    }
    return nice * mag
}
