package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.EquationSolverEngine
import com.example.engine.LinearSystemSolution
import com.example.engine.PolynomialSolution
import com.example.engine.ScientificEngine
import com.example.ui.CalculatorViewModel
import com.example.ui.components.FormalPanelCard
import com.example.ui.components.LtrMathContainer
import com.example.ui.components.MetricKeyValueRow
import com.example.ui.components.StepTraceCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EquationSolverScreen(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var mode by remember { mutableIntStateOf(1) } // 0:Linear, 1:Quadratic, 2:Cubic, 3:2x2, 4:3x3

    var aStr by remember { mutableStateOf("1") }
    var bStr by remember { mutableStateOf("-5") }
    var cStr by remember { mutableStateOf("6") }
    var dStr by remember { mutableStateOf("0") }
    var polyResult by remember { mutableStateOf<PolynomialSolution?>(null) }

    val sys2 = remember { mutableStateListOf("2", "1", "5", "1", "-1", "1") }
    val sys3 = remember { mutableStateListOf("1", "1", "1", "6", "2", "-1", "1", "3", "1", "2", "-1", "2") }
    var sysResult by remember { mutableStateOf<LinearSystemSolution?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val modeLabels = listOf(
                strings.eqLinear,
                strings.eqQuadratic,
                strings.eqCubic,
                strings.eqSys2,
                strings.eqSys3,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                modeLabels.forEachIndexed { idx, lbl ->
                    FilterChip(
                        selected = mode == idx,
                        onClick = {
                            mode = idx
                            polyResult = null
                            sysResult = null
                        },
                        label = { Text(lbl) },
                        modifier = Modifier.testTag("eq_mode_$idx"),
                    )
                }
            }

            if (mode in 0..2) {
                FormalPanelCard {
                    val formula = when (mode) {
                        0 -> "ax + b = 0"
                        1 -> "ax² + bx + c = 0"
                        else -> "ax³ + bx² + cx + d = 0"
                    }
                    LtrMathContainer {
                        Text(
                            text = formula,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CoeffField("a", aStr, { aStr = it }, Modifier.weight(1f), "eq_a")
                            CoeffField("b", bStr, { bStr = it }, Modifier.weight(1f), "eq_b")
                            if (mode >= 1) CoeffField("c", cStr, { cStr = it }, Modifier.weight(1f), "eq_c")
                            if (mode >= 2) CoeffField("d", dStr, { dStr = it }, Modifier.weight(1f), "eq_d")
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val a = aStr.toDoubleOrNull() ?: 0.0
                            val b = bStr.toDoubleOrNull() ?: 0.0
                            val c = cStr.toDoubleOrNull() ?: 0.0
                            val d = dStr.toDoubleOrNull() ?: 0.0
                            val sol = when (mode) {
                                0 -> EquationSolverEngine.solveLinear(a, b)
                                1 -> EquationSolverEngine.solveQuadratic(a, b, c)
                                else -> EquationSolverEngine.solveCubic(a, b, c, d)
                            }
                            polyResult = sol
                            val summary = when (sol) {
                                is PolynomialSolution.Linear -> "x = ${ScientificEngine.formatNumber(sol.x, 6, false)}"
                                is PolynomialSolution.Quadratic -> sol.roots.mapIndexed { i, r -> "x${i + 1}=${r.formatted()}" }.joinToString(", ")
                                is PolynomialSolution.Cubic -> sol.roots.mapIndexed { i, r -> "x${i + 1}=${r.formatted()}" }.joinToString(", ")
                                is PolynomialSolution.Degenerate -> if (sol.isInfinite) strings.infiniteSolutions else strings.noSolution
                            }
                            viewModel.recordModuleCalculation("Equation", formula, summary)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("eq_solve_button"),
                    ) {
                        Text(strings.calculate)
                    }
                }

                polyResult?.let { sol ->
                    FormalPanelCard {
                        Text(
                            text = strings.result,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        when (sol) {
                            is PolynomialSolution.Linear -> {
                                MetricKeyValueRow("x", ScientificEngine.formatNumber(sol.x, settings.precision, false), highlightValue = true)
                            }
                            is PolynomialSolution.Quadratic -> {
                                MetricKeyValueRow(
                                    label = strings.discriminantLabel,
                                    value = ScientificEngine.formatNumber(sol.discriminant, 6, false),
                                )
                                sol.roots.forEachIndexed { i, root ->
                                    MetricKeyValueRow("x${i + 1}", root.formatted(settings.precision), highlightValue = true)
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                MetricKeyValueRow(
                                    label = strings.vertexLabel,
                                    value = "(${ScientificEngine.formatNumber(sol.vertexX, 4, false)}, ${ScientificEngine.formatNumber(sol.vertexY, 4, false)})",
                                )
                            }
                            is PolynomialSolution.Cubic -> {
                                MetricKeyValueRow(
                                    label = strings.discriminantLabel,
                                    value = ScientificEngine.formatNumber(sol.discriminant, 6, false),
                                )
                                sol.roots.forEachIndexed { i, root ->
                                    MetricKeyValueRow("x${i + 1}", root.formatted(settings.precision), highlightValue = true)
                                }
                            }
                            is PolynomialSolution.Degenerate -> {
                                Text(
                                    text = if (sol.isInfinite) strings.infiniteSolutions else strings.noSolution,
                                    color = if (sol.isInfinite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                    }

                    StepTraceCard(
                        title = strings.stepsTitle,
                        toggleShowLabel = strings.showSteps,
                        toggleHideLabel = strings.hideSteps,
                        steps = sol.steps,
                    )
                }
            } else {
                val n = if (mode == 3) 2 else 3
                val buf = if (mode == 3) sys2 else sys3
                val cols = n + 1
                FormalPanelCard {
                    Text(
                        text = "${strings.sysCoeffsLabel} (${n}×${n})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    LtrMathContainer {
                        val varNames = listOf("x", "y", "z")
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (r in 0 until n) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    for (c in 0 until cols) {
                                        val idx = r * cols + c
                                        val lbl = if (c < n) "${varNames[c]}${r + 1}" else "b${r + 1}"
                                        CoeffField(lbl, buf[idx], { buf[idx] = it }, Modifier.weight(1f), "sys_${r}_${c}")
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val matA = List(n) { r -> List(n) { c -> buf[r * cols + c].toDoubleOrNull() ?: 0.0 } }
                            val vecB = List(n) { r -> buf[r * cols + n].toDoubleOrNull() ?: 0.0 }
                            val sol = EquationSolverEngine.solveLinearSystem(matA, vecB)
                            sysResult = sol
                            val summary = when (sol) {
                                is LinearSystemSolution.Unique -> sol.values.mapIndexed { i, v ->
                                    "${listOf("x", "y", "z")[i]}=${ScientificEngine.formatNumber(v, 5, false)}"
                                }.joinToString(", ")
                                is LinearSystemSolution.InfiniteSolutions -> strings.infiniteSolutions
                                is LinearSystemSolution.NoSolution -> strings.noSolution
                            }
                            viewModel.recordModuleCalculation("Linear System ${n}x${n}", "AX = B", summary)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sys_solve_button"),
                    ) {
                        Text(strings.calculate)
                    }
                }

                sysResult?.let { sol ->
                    FormalPanelCard {
                        Text(
                            text = strings.result,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        when (sol) {
                            is LinearSystemSolution.Unique -> {
                                MetricKeyValueRow("det(A)", ScientificEngine.formatNumber(sol.determinant, 6, false))
                                val names = listOf("x", "y", "z")
                                sol.values.forEachIndexed { idx, v ->
                                    MetricKeyValueRow(
                                        label = names[idx],
                                        value = ScientificEngine.formatNumber(v, settings.precision, false),
                                        highlightValue = true,
                                    )
                                }
                            }
                            is LinearSystemSolution.InfiniteSolutions -> {
                                MetricKeyValueRow("det(A)", "0")
                                Text(
                                    text = strings.infiniteSolutions,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                            is LinearSystemSolution.NoSolution -> {
                                MetricKeyValueRow("det(A)", "0")
                                Text(
                                    text = strings.noSolution,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    StepTraceCard(
                        title = strings.stepsTitle,
                        toggleShowLabel = strings.showSteps,
                        toggleHideLabel = strings.hideSteps,
                        steps = sol.steps,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CoeffField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    tag: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontFamily = JetBrainsMonoFontFamily) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
        modifier = modifier.testTag(tag),
    )
}
