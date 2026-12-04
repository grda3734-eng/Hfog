package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.ScientificEngine
import com.example.engine.StatisticsEngine
import com.example.ui.CalculatorViewModel
import com.example.ui.components.ExportActionRow
import com.example.ui.components.FormalPanelCard
import com.example.ui.components.LtrMathContainer
import com.example.ui.components.MetricKeyValueRow
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ReportExportHelper

@Composable
fun StatisticsScreen(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var datasetText by remember { mutableStateOf("") }
    val parsedValues = remember(datasetText) { StatisticsEngine.parseDataset(datasetText) }
    val summary = remember(parsedValues) { StatisticsEngine.analyze(parsedValues) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormalPanelCard {
                Text(
                    text = strings.statsInputTitle,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                LtrMathContainer {
                    OutlinedTextField(
                        value = datasetText,
                        onValueChange = { datasetText = it },
                        placeholder = {
                            Text(
                                text = strings.statsInputHint,
                                fontFamily = JetBrainsMonoFontFamily,
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stats_input"),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { datasetText = "" },
                        enabled = datasetText.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  ${strings.clear}")
                    }
                    Button(
                        onClick = {
                            summary?.let { s ->
                                val meanStr = ScientificEngine.formatNumber(s.mean, settings.precision, settings.useGrouping)
                                val stdStr = ScientificEngine.formatNumber(s.sampleStdDev, settings.precision, settings.useGrouping)
                                viewModel.recordModuleCalculation(
                                    mode = "Statistics (N=${s.count})",
                                    expression = parsedValues.take(6).joinToString(", ") + if (parsedValues.size > 6) "..." else "",
                                    result = "μ=$meanStr, s=$stdStr",
                                    numeric = s.mean,
                                )
                            }
                        },
                        enabled = summary != null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stats_save_button"),
                    ) {
                        Text(strings.save)
                    }
                }
            }

            if (summary == null) {
                FormalPanelCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Analytics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = strings.statsEmptyHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                // Distribution Histogram
                FormalPanelCard {
                    Text(
                        text = strings.statsHistogramTitle,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                    val barColor = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .testTag("stats_histogram"),
                    ) {
                        val bins = summary.histogramCounts
                        if (bins.isEmpty()) return@Canvas
                        val maxCount = (bins.maxOrNull() ?: 1).coerceAtLeast(1)
                        val gap = 8.dp.toPx()
                        val barWidth = (size.width - gap * (bins.size - 1)) / bins.size
                        bins.forEachIndexed { i, count ->
                            val x = i * (barWidth + gap)
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = CornerRadius(6.dp.toPx()),
                            )
                            val barH = (count.toFloat() / maxCount.toFloat()) * size.height
                            if (barH > 0f) {
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, size.height - barH),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(6.dp.toPx()),
                                )
                            }
                        }
                    }
                }

                // Comprehensive Metrics
                FormalPanelCard {
                    val p = settings.precision
                    val g = settings.useGrouping
                    Text(
                        text = strings.statsMetricsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    MetricKeyValueRow("N", summary.count.toString(), highlightValue = true)
                    MetricKeyValueRow("Σx", ScientificEngine.formatNumber(summary.sum, p, g))
                    MetricKeyValueRow("Mean (μ)", ScientificEngine.formatNumber(summary.mean, p, g), highlightValue = true)
                    MetricKeyValueRow("Median", ScientificEngine.formatNumber(summary.median, p, g))
                    MetricKeyValueRow(
                        label = "Mode(s)",
                        value = if (summary.modes.isEmpty()) "—" else summary.modes.joinToString(", ") { ScientificEngine.formatNumber(it, 4, g) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    MetricKeyValueRow("Sample Std Dev (s)", ScientificEngine.formatNumber(summary.sampleStdDev, p, g), highlightValue = true)
                    MetricKeyValueRow("Population Std Dev (σ)", ScientificEngine.formatNumber(summary.populationStdDev, p, g))
                    MetricKeyValueRow("Sample Variance (s²)", ScientificEngine.formatNumber(summary.sampleVariance, p, g))
                    MetricKeyValueRow("Population Variance (σ²)", ScientificEngine.formatNumber(summary.populationVariance, p, g))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    MetricKeyValueRow("Min .. Max", "${ScientificEngine.formatNumber(summary.min, 4, g)} .. ${ScientificEngine.formatNumber(summary.max, 4, g)}")
                    MetricKeyValueRow("Range", ScientificEngine.formatNumber(summary.range, p, g))
                    MetricKeyValueRow("Q1 / Q3 / IQR", "${ScientificEngine.formatNumber(summary.q1, 3, g)} / ${ScientificEngine.formatNumber(summary.q3, 3, g)} / ${ScientificEngine.formatNumber(summary.iqr, 3, g)}")
                    summary.geometricMean?.let {
                        MetricKeyValueRow("Geometric Mean", ScientificEngine.formatNumber(it, p, g))
                    }
                    summary.harmonicMean?.let {
                        MetricKeyValueRow("Harmonic Mean", ScientificEngine.formatNumber(it, p, g))
                    }
                    summary.skewness?.let {
                        MetricKeyValueRow("Skewness", ScientificEngine.formatNumber(it, 5, false))
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    ExportActionRow(
                        pdfLabel = strings.exportPdf,
                        csvLabel = strings.exportCsv,
                        onExportPdf = {
                            val lines = listOf(
                                "Count (N) = ${summary.count}",
                                "Sum = ${ScientificEngine.formatNumber(summary.sum, p, false)}",
                                "Mean = ${ScientificEngine.formatNumber(summary.mean, p, false)}",
                                "Median = ${ScientificEngine.formatNumber(summary.median, p, false)}",
                                "Sample StdDev (s) = ${ScientificEngine.formatNumber(summary.sampleStdDev, p, false)}",
                                "Pop StdDev (sigma) = ${ScientificEngine.formatNumber(summary.populationStdDev, p, false)}",
                                "Min = ${ScientificEngine.formatNumber(summary.min, 4, false)}, Max = ${ScientificEngine.formatNumber(summary.max, 4, false)}",
                                "Q1 = ${ScientificEngine.formatNumber(summary.q1, 4, false)}, Q3 = ${ScientificEngine.formatNumber(summary.q3, 4, false)}, IQR = ${ScientificEngine.formatNumber(summary.iqr, 4, false)}",
                            )
                            ReportExportHelper.exportPdf(context, "epsilon_stats", strings.navStatistics, "N = ${summary.count}", lines, strings.navStatistics)
                                .onFailure { Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show() }
                        },
                        onExportCsv = {
                            val rows = listOf(
                                listOf("Count", summary.count.toString()),
                                listOf("Sum", ScientificEngine.formatNumber(summary.sum, p, false)),
                                listOf("Mean", ScientificEngine.formatNumber(summary.mean, p, false)),
                                listOf("Median", ScientificEngine.formatNumber(summary.median, p, false)),
                                listOf("Sample StdDev", ScientificEngine.formatNumber(summary.sampleStdDev, p, false)),
                                listOf("Population StdDev", ScientificEngine.formatNumber(summary.populationStdDev, p, false)),
                                listOf("Min", ScientificEngine.formatNumber(summary.min, p, false)),
                                listOf("Max", ScientificEngine.formatNumber(summary.max, p, false)),
                                listOf("Q1", ScientificEngine.formatNumber(summary.q1, p, false)),
                                listOf("Q3", ScientificEngine.formatNumber(summary.q3, p, false)),
                                listOf("IQR", ScientificEngine.formatNumber(summary.iqr, p, false)),
                            )
                            ReportExportHelper.exportCsv(context, "epsilon_stats", listOf("Metric", "Value"), rows, strings.navStatistics)
                                .onFailure { Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show() }
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
