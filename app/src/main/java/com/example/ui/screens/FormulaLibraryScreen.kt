package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.engine.EngineeringFormula
import com.example.engine.FormulaCategory
import com.example.engine.FormulaLibraryEngine
import com.example.engine.FormulaVariable
import com.example.engine.ScientificEngine
import com.example.ui.CalculatorViewModel
import com.example.ui.components.FormalPanelCard
import com.example.ui.components.LtrMathContainer
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCalcPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormulaLibraryScreen(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val palette = LocalCalcPalette.current
    val lang = settings.language

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<FormulaCategory?>(null) }
    var selectedFormulaId by remember { mutableStateOf(FormulaLibraryEngine.formulas.first().id) }

    val filteredFormulas = remember(searchQuery, selectedCategory, lang) {
        val q = searchQuery.trim().lowercase()
        FormulaLibraryEngine.formulas.filter { f ->
            val catOk = selectedCategory == null || f.category == selectedCategory
            val qOk = q.isEmpty() ||
                f.titleEn.lowercase().contains(q) ||
                f.titleFa.contains(q) ||
                f.titleAr.contains(q) ||
                f.equationText.lowercase().contains(q)
            catOk && qOk
        }
    }

    val activeFormula = remember(selectedFormulaId, filteredFormulas) {
        FormulaLibraryEngine.formulas.firstOrNull { it.id == selectedFormulaId }
            ?: filteredFormulas.firstOrNull()
            ?: FormulaLibraryEngine.formulas.first()
    }

    var targetSymbol by remember(activeFormula.id) {
        mutableStateOf(activeFormula.variables.first().symbol)
    }

    val inputs = remember(activeFormula.id) {
        mutableStateMapOf<String, String>().apply {
            activeFormula.variables.forEach { v -> put(v.symbol, v.defaultValue) }
        }
    }

    val solvedResult = remember(activeFormula.id, targetSymbol, inputs.toMap()) {
        val known = mutableMapOf<String, Double>()
        var missing = false
        for (v in activeFormula.variables) {
            if (v.symbol == targetSymbol) continue
            val parsed = inputs[v.symbol]?.toDoubleOrNull()
            if (parsed == null) {
                missing = true
                break
            }
            known[v.symbol] = parsed
        }
        if (missing) null else activeFormula.solver(targetSymbol, known)
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Search & Category Filter
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.formulaSearchHint) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("formula_search"),
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text(strings.formulaAllCategory) },
                    )
                }
                items(FormulaCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(strings.formulaCategoryLabel(cat)) },
                        modifier = Modifier.testTag("formula_cat_${cat.name}"),
                    )
                }
            }

            // Formula Selector Strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(filteredFormulas, key = { it.id }) { formula ->
                    val selected = formula.id == activeFormula.id
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedFormulaId = formula.id }
                            .testTag("formula_card_${formula.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else palette.cardBorder,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = formulaTitle(formula, lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            LtrMathContainer {
                                Text(
                                    text = formula.equationText,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Active Multi-Variable Formula Workbench
            FormalPanelCard(containerColor = palette.displayPanel) {
                SectionHeader(
                    title = formulaTitle(activeFormula, lang),
                    icon = Icons.Outlined.Calculate,
                )
                Spacer(modifier = Modifier.height(10.dp))
                LtrMathContainer {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, palette.cardBorder),
                    ) {
                        Text(
                            text = activeFormula.equationText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.solveForLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    activeFormula.variables.forEach { variable ->
                        FilterChip(
                            selected = targetSymbol == variable.symbol,
                            onClick = { targetSymbol = variable.symbol },
                            label = {
                                Text(
                                    text = "${variable.symbol} (${variableLabel(variable, lang)})",
                                    fontSize = 13.sp,
                                )
                            },
                            modifier = Modifier.testTag("solve_for_${variable.symbol}"),
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Input fields for known variables
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeFormula.variables.filter { it.symbol != targetSymbol }.forEach { v ->
                        LtrMathContainer {
                            OutlinedTextField(
                                value = inputs[v.symbol] ?: "",
                                onValueChange = { inputs[v.symbol] = it },
                                label = { Text("${v.symbol} — ${variableLabel(v, lang)} (${v.unit})") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("formula_in_${v.symbol}"),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Solved Result Display
                val targetVar = activeFormula.variables.first { it.symbol == targetSymbol }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "${strings.solvedValueLabel}: ${targetVar.symbol} (${variableLabel(targetVar, lang)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LtrMathContainer {
                            val outputText = when {
                                solvedResult == null -> "—"
                                solvedResult.isSuccess -> {
                                    val v = solvedResult.getOrNull() ?: 0.0
                                    "${ScientificEngine.formatNumber(v, settings.precision, settings.useGrouping, settings.numberFormat)} ${targetVar.unit}"
                                }
                                else -> strings.errDomain
                            }
                            Text(
                                text = outputText,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = if (solvedResult?.isFailure == true) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("formula_result_text"),
                            )
                        }
                    }
                }

                if (solvedResult?.isSuccess == true) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val v = solvedResult.getOrNull() ?: 0.0
                            val fmtVal = ScientificEngine.formatNumber(v, settings.precision, settings.useGrouping, settings.numberFormat)
                            viewModel.recordModuleCalculation(
                                mode = "Formula (${activeFormula.titleEn})",
                                expression = "${activeFormula.equationText} | solve ${targetVar.symbol}",
                                result = "$fmtVal ${targetVar.unit}",
                                numeric = v,
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("formula_save_button"),
                    ) {
                        Text(strings.save)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun formulaTitle(f: EngineeringFormula, lang: AppLanguage): String = when (lang) {
    AppLanguage.FA -> f.titleFa
    AppLanguage.AR -> f.titleAr
    else -> f.titleEn
}

private fun variableLabel(v: FormulaVariable, lang: AppLanguage): String = when (lang) {
    AppLanguage.FA -> v.labelFa
    AppLanguage.AR -> v.labelAr
    else -> v.labelEn
}
