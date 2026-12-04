package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.MatrixEngine
import com.example.engine.ScientificEngine
import com.example.ui.CalculatorViewModel
import com.example.ui.components.ExportActionRow
import com.example.ui.components.FormalPanelCard
import com.example.ui.components.LtrMathContainer
import com.example.ui.components.MetricKeyValueRow
import com.example.ui.components.StepTraceCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCalcPalette
import com.example.util.ReportExportHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatrixScreen(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCalcPalette.current
    val context = LocalContext.current

    var size by remember { mutableIntStateOf(3) }
    val cellsA = remember { mutableStateListOf("2", "1", "0", "0", "3", "1", "1", "0", "2", "0", "0", "0", "0", "0", "0", "1") }
    val cellsB = remember { mutableStateListOf("1", "0", "2", "0", "1", "1", "0", "2", "1", "0", "0", "0", "0", "0", "0", "1") }
    var scalarK by remember { mutableStateOf("2") }

    var resultTitle by remember { mutableStateOf<String?>(null) }
    var resultMatrix by remember { mutableStateOf<List<List<Double>>?>(null) }
    var resultMetrics by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var resultSteps by remember { mutableStateOf<List<String>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun readMatrix(buf: List<String>, n: Int): List<List<Double>> =
        List(n) { r -> List(n) { c -> buf[r * 4 + c].toDoubleOrNull() ?: 0.0 } }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.matrixSizeLabel,
                    style = MaterialTheme.typography.titleMedium,
                )
                listOf(2, 3, 4).forEach { n ->
                    FilterChip(
                        selected = size == n,
                        onClick = { size = n },
                        label = { Text("${n}×${n}", fontFamily = JetBrainsMonoFontFamily) },
                        modifier = Modifier.testTag("matrix_size_$n"),
                    )
                }
            }

            // Matrix A
            MatrixEditorCard(
                title = strings.matrixALabel,
                size = size,
                buffer = cellsA,
                onIdentity = {
                    for (r in 0 until 4) for (c in 0 until 4) cellsA[r * 4 + c] = if (r == c) "1" else "0"
                },
                onZero = {
                    for (i in 0 until 16) cellsA[i] = "0"
                },
                tagPrefix = "matA",
                strings = strings,
            )

            // Matrix B
            MatrixEditorCard(
                title = strings.matrixBLabel,
                size = size,
                buffer = cellsB,
                onIdentity = {
                    for (r in 0 until 4) for (c in 0 until 4) cellsB[r * 4 + c] = if (r == c) "1" else "0"
                },
                onZero = {
                    for (i in 0 until 16) cellsB[i] = "0"
                },
                tagPrefix = "matB",
                strings = strings,
            )

            // Operations
            FormalPanelCard {
                Text(
                    text = strings.matrixOpsLabel,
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
                            value = scalarK,
                            onValueChange = { scalarK = it },
                            label = { Text("k") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.32f),
                        )
                        FlowRow(
                            modifier = Modifier.weight(0.68f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            fun execMatrix(label: String, block: () -> Unit) {
                                errorMsg = null
                                resultMetrics = emptyList()
                                resultMatrix = null
                                resultSteps = emptyList()
                                resultTitle = label
                                block()
                            }

                            Button(onClick = {
                                execMatrix("A + B") {
                                    val res = MatrixEngine.add(readMatrix(cellsA, size), readMatrix(cellsB, size))
                                    resultMatrix = res
                                    viewModel.recordModuleCalculation("Matrix ${size}x${size}", "A + B", formatMatrixCompact(res))
                                }
                            }, modifier = Modifier.testTag("mat_add")) { Text("A + B") }

                            Button(onClick = {
                                execMatrix("A - B") {
                                    val res = MatrixEngine.subtract(readMatrix(cellsA, size), readMatrix(cellsB, size))
                                    resultMatrix = res
                                    viewModel.recordModuleCalculation("Matrix ${size}x${size}", "A - B", formatMatrixCompact(res))
                                }
                            }, modifier = Modifier.testTag("mat_sub")) { Text("A − B") }

                            Button(onClick = {
                                execMatrix("A × B") {
                                    val res = MatrixEngine.multiply(readMatrix(cellsA, size), readMatrix(cellsB, size))
                                    resultMatrix = res
                                    viewModel.recordModuleCalculation("Matrix ${size}x${size}", "A × B", formatMatrixCompact(res))
                                }
                            }, modifier = Modifier.testTag("mat_mul")) { Text("A × B") }

                            OutlinedButton(onClick = {
                                execMatrix("k · A") {
                                    val k = scalarK.toDoubleOrNull() ?: 1.0
                                    resultMatrix = MatrixEngine.scalarMultiply(readMatrix(cellsA, size), k)
                                }
                            }) { Text("k·A") }

                            OutlinedButton(onClick = {
                                execMatrix("Aᵀ") {
                                    resultMatrix = MatrixEngine.transpose(readMatrix(cellsA, size))
                                }
                            }) { Text("Aᵀ") }

                            OutlinedButton(onClick = {
                                execMatrix("A⁻¹") {
                                    val stepRes = MatrixEngine.inverseWithSteps(readMatrix(cellsA, size))
                                    resultSteps = stepRes.steps
                                    if (stepRes.matrix == null) {
                                        errorMsg = strings.singularMatrixError
                                    } else {
                                        resultMatrix = stepRes.matrix
                                        viewModel.recordModuleCalculation("Matrix ${size}x${size}", "inv(A)", formatMatrixCompact(stepRes.matrix))
                                    }
                                }
                            }, modifier = Modifier.testTag("mat_inv")) { Text("A⁻¹") }

                            OutlinedButton(onClick = {
                                execMatrix(strings.matrixPropsLabel) {
                                    val matA = readMatrix(cellsA, size)
                                    val detRes = MatrixEngine.determinantWithSteps(matA)
                                    val det = detRes.scalarValue ?: 0.0
                                    val tr = MatrixEngine.trace(matA)
                                    val rnk = MatrixEngine.rank(matA)
                                    resultSteps = detRes.steps
                                    val list = mutableListOf(
                                        "det(A)" to ScientificEngine.formatNumber(det, 6, false),
                                        "tr(A)" to ScientificEngine.formatNumber(tr, 6, false),
                                        "rank(A)" to rnk.toString(),
                                    )
                                    if (size == 2) {
                                        val eigs = MatrixEngine.eigenvalues2x2(matA)
                                        if (eigs != null) {
                                            list.add("λ₁" to eigs[0].formatted(5))
                                            list.add("λ₂" to eigs[1].formatted(5))
                                        }
                                    }
                                    resultMetrics = list
                                    viewModel.recordModuleCalculation("Matrix ${size}x${size}", "det(A), rank(A)", "det=${list[0].second}, rank=$rnk", det)
                                }
                            }, modifier = Modifier.testTag("mat_props")) {
                                Text("det / rank / λ")
                            }
                        }
                    }
                }
            }

            if (errorMsg != null || resultMatrix != null || resultMetrics.isNotEmpty()) {
                FormalPanelCard(containerColor = palette.displayPanel) {
                    Text(
                        text = resultTitle ?: "",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    errorMsg?.let {
                        Text(text = it, color = MaterialTheme.colorScheme.error)
                    }
                    resultMetrics.forEach { (k, v) ->
                        MetricKeyValueRow(k, v, highlightValue = true)
                    }
                    resultMatrix?.let { mat ->
                        LtrMathContainer {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                mat.forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        row.forEach { cell ->
                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                border = BorderStroke(1.dp, palette.cardBorder),
                                            ) {
                                                Text(
                                                    text = ScientificEngine.formatNumber(cell, 4, false),
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 13.sp,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    ExportActionRow(
                        pdfLabel = strings.exportPdf,
                        csvLabel = strings.exportCsv,
                        onExportPdf = {
                            val lines = buildList {
                                resultMetrics.forEach { (k, v) -> add("$k = $v") }
                                resultMatrix?.forEach { r ->
                                    add("[ " + r.joinToString("  ") { ScientificEngine.formatNumber(it, 4, false) } + " ]")
                                }
                                if (resultSteps.isNotEmpty()) {
                                    add("")
                                    add("Steps:")
                                    resultSteps.forEachIndexed { idx, s -> add("${idx + 1}. $s") }
                                }
                            }
                            ReportExportHelper.exportPdf(context, "epsilon_matrix", resultTitle ?: "Matrix", "${size}x${size}", lines, strings.navMatrices)
                                .onFailure { Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show() }
                        },
                        onExportCsv = {
                            val headers = resultMatrix?.firstOrNull()?.indices?.map { "C${it + 1}" } ?: listOf("Metric", "Value")
                            val csvRows = resultMatrix?.map { row ->
                                row.map { ScientificEngine.formatNumber(it, 6, false) }
                            } ?: resultMetrics.map { listOf(it.first, it.second) }
                            ReportExportHelper.exportCsv(context, "epsilon_matrix", headers, csvRows, strings.navMatrices)
                                .onFailure { Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show() }
                        },
                    )
                }

                StepTraceCard(
                    title = strings.stepsTitle,
                    toggleShowLabel = strings.showSteps,
                    toggleHideLabel = strings.hideSteps,
                    steps = resultSteps,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MatrixEditorCard(
    title: String,
    size: Int,
    buffer: MutableList<String>,
    onIdentity: () -> Unit,
    onZero: () -> Unit,
    tagPrefix: String,
    strings: AppStrings,
) {
    FormalPanelCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onIdentity) {
                    Text(strings.identityLabel)
                }
                OutlinedButton(onClick = onZero) {
                    Text(strings.zeroLabel)
                }
            }
        }
        LtrMathContainer {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until size) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (c in 0 until size) {
                            val idx = r * 4 + c
                            OutlinedTextField(
                                value = buffer[idx],
                                onValueChange = { buffer[idx] = it },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    textAlign = TextAlign.Center,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("${tagPrefix}_${r}_${c}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatMatrixCompact(m: List<List<Double>>): String =
    m.joinToString("; ") { row -> row.joinToString(", ") { ScientificEngine.formatNumber(it, 3, false) } }
