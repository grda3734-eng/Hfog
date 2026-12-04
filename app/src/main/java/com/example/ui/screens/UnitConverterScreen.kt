package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.engine.ScientificEngine
import com.example.engine.UnitCategory
import com.example.engine.UnitConverterEngine
import com.example.engine.UnitItem
import com.example.ui.CalculatorViewModel
import com.example.ui.components.FormalPanelCard
import com.example.ui.components.LtrMathContainer
import com.example.ui.components.MetricKeyValueRow
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun UnitConverterScreen(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isPersian = settings.language == AppLanguage.FA

    var selectedCategory by remember { mutableStateOf(UnitCategory.LENGTH) }
    val units = UnitConverterEngine.unitsByCategory[selectedCategory].orEmpty()
    var fromUnit by remember(selectedCategory) { mutableStateOf(units.first()) }
    var toUnit by remember(selectedCategory) { mutableStateOf(units.getOrElse(1) { units.first() }) }
    var inputStr by remember { mutableStateOf("1") }

    val inputNum = inputStr.toDoubleOrNull()
    val convertedVal = remember(inputNum, selectedCategory, fromUnit, toUnit) {
        inputNum?.let { UnitConverterEngine.convert(it, selectedCategory, fromUnit, toUnit) }
    }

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
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(UnitCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(strings.unitCategoryLabel(cat)) },
                        modifier = Modifier.testTag("unit_cat_${cat.name}"),
                    )
                }
            }

            FormalPanelCard {
                LtrMathContainer {
                    OutlinedTextField(
                        value = inputStr,
                        onValueChange = { inputStr = it },
                        label = { Text(strings.unitInputLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unit_input"),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UnitDropdown(
                        label = strings.unitFromLabel,
                        units = units,
                        selected = fromUnit,
                        onSelect = { fromUnit = it },
                        isPersian = isPersian,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            val tmp = fromUnit
                            fromUnit = toUnit
                            toUnit = tmp
                        },
                        modifier = Modifier.testTag("unit_swap_button"),
                    ) {
                        Icon(Icons.Outlined.SwapVert, contentDescription = "${strings.unitFromLabel} / ${strings.unitToLabel}")
                    }
                    UnitDropdown(
                        label = strings.unitToLabel,
                        units = units,
                        selected = toUnit,
                        onSelect = { toUnit = it },
                        isPersian = isPersian,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                LtrMathContainer {
                    val outText = convertedVal?.let {
                        "${ScientificEngine.formatNumber(it, settings.precision, settings.useGrouping, settings.numberFormat)} ${toUnit.symbol}"
                    } ?: "—"
                    Text(
                        text = outText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("unit_result_display"),
                    )
                }
            }

            // Simultaneous Multi-Unit Table
            if (inputNum != null) {
                FormalPanelCard {
                    Text(
                        text = strings.unitTableTitle,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    units.forEachIndexed { idx, target ->
                        val v = UnitConverterEngine.convert(inputNum, selectedCategory, fromUnit, target)
                        MetricKeyValueRow(
                            label = if (isPersian) "${target.nameFa} (${target.symbol})" else "${target.nameEn} (${target.symbol})",
                            value = ScientificEngine.formatNumber(v, settings.precision, settings.useGrouping, settings.numberFormat),
                            highlightValue = target.id == toUnit.id,
                        )
                        if (idx < units.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitDropdown(
    label: String,
    units: List<UnitItem>,
    selected: UnitItem,
    onSelect: (UnitItem) -> Unit,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = "${if (isPersian) selected.nameFa else selected.nameEn} (${selected.symbol})",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            units.forEach { item ->
                DropdownMenuItem(
                    text = { Text("${if (isPersian) item.nameFa else item.nameEn} (${item.symbol})") },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    },
                )
            }
        }
    }
}
