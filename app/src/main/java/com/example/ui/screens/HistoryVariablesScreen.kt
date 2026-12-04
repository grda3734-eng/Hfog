package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.ScientificEngine
import com.example.ui.CalculatorViewModel
import com.example.ui.components.ExportActionRow
import com.example.ui.components.FormalPanelCard
import com.example.ui.components.LtrMathContainer
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ReportExportHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryVariablesScreen(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    onLoadExpressionToScientific: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    val variables by viewModel.variables.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var tab by remember { mutableIntStateOf(0) } // 0: History, 1: Variables
    var searchQuery by remember { mutableStateOf("") }
    var showAddVarDialog by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("${strings.navHistoryVars.substringBefore(" ")} (${history.size})") },
                    modifier = Modifier.testTag("hv_tab_history"),
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("${strings.variables} (${variables.size})") },
                    modifier = Modifier.testTag("hv_tab_variables"),
                )
                Spacer(modifier = Modifier.weight(1f))
                if (tab == 0 && history.any { !it.isPinned }) {
                    OutlinedButton(
                        onClick = { viewModel.clearUnpinnedHistory() },
                        modifier = Modifier.testTag("clear_unpinned_button"),
                    ) {
                        Text(strings.clearUnpinned, fontSize = 12.sp)
                    }
                }
                if (tab == 1) {
                    Button(
                        onClick = { showAddVarDialog = true },
                        modifier = Modifier.testTag("add_variable_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" ${strings.addVariable}", fontSize = 12.sp)
                    }
                }
            }

            if (tab == 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("history_search"),
                )
                val filtered = remember(history, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) history else history.filter {
                        it.expression.lowercase().contains(q) ||
                            it.result.lowercase().contains(q) ||
                            it.mode.lowercase().contains(q)
                    }
                }
                if (filtered.isNotEmpty()) {
                    ExportActionRow(
                        pdfLabel = strings.exportPdf,
                        csvLabel = strings.exportCsv,
                        onExportPdf = {
                            val lines = filtered.map { item ->
                                "[${dateFormatter.format(Date(item.timestamp))}] (${item.mode}) ${item.expression} = ${item.result}"
                            }
                            ReportExportHelper.exportPdf(context, "epsilon_history", strings.navHistoryVars, "${filtered.size} records", lines, strings.navHistoryVars)
                                .onFailure { Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show() }
                        },
                        onExportCsv = {
                            val csvRows = filtered.map { item ->
                                listOf(dateFormatter.format(Date(item.timestamp)), item.mode, item.expression, item.result)
                            }
                            ReportExportHelper.exportCsv(context, "epsilon_history", listOf("Timestamp", "Mode", "Expression", "Result"), csvRows, strings.navHistoryVars)
                                .onFailure { Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show() }
                        },
                    )
                }
                if (filtered.isEmpty()) {
                    FormalPanelCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(strings.noHistory, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            FormalPanelCard(
                                modifier = Modifier.clickable {
                                    if (item.mode == "Scientific" || item.mode == "Complex") {
                                        onLoadExpressionToScientific(item.expression)
                                    }
                                },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${item.mode}  •  ${dateFormatter.format(Date(item.timestamp))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row {
                                        IconButton(
                                            onClick = { viewModel.togglePin(item) },
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (item.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = "Pin",
                                                tint = if (item.isPinned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteHistoryItem(item.id) },
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = strings.delete,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                LtrMathContainer {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = item.expression,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "= ${item.result}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (variables.isEmpty()) {
                    FormalPanelCard {
                        Text(
                            text = strings.noVariables,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp),
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(variables, key = { it.name }) { v ->
                            FormalPanelCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        LtrMathContainer {
                                            Text(
                                                text = "${v.name} = ${ScientificEngine.formatNumber(v.value, settings.precision, settings.useGrouping)}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        if (v.note.isNotBlank()) {
                                            Text(
                                                text = v.note,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteVariable(v.name) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddVarDialog) {
        var name by remember { mutableStateOf("") }
        var valueStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddVarDialog = false },
            title = { Text(strings.addVariable) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LtrMathContainer {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(strings.variableName) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("var_name_input"),
                        )
                        OutlinedTextField(
                            value = valueStr,
                            onValueChange = { valueStr = it },
                            label = { Text(strings.variableValue) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth().testTag("var_value_input"),
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(strings.variableNote) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = name.trim()
                        val validName = Regex("^[A-Za-z_][A-Za-z0-9_]*$").matches(trimmed)
                        val num = valueStr.toDoubleOrNull()
                        if (!validName) {
                            err = strings.invalidVarNameErr
                        } else if (num == null) {
                            err = strings.invalidNumErr
                        } else {
                            viewModel.saveVariable(trimmed, num, note)
                            showAddVarDialog = false
                        }
                    },
                    modifier = Modifier.testTag("var_save_confirm"),
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddVarDialog = false }) {
                    Text(strings.cancel)
                }
            },
        )
    }
}
