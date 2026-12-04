package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.KeypadLayoutStyle
import com.example.data.OperatorHandedness
import com.example.engine.ScientificConstants
import com.example.engine.ScientificEngine
import com.example.ui.CalculatorViewModel
import com.example.ui.components.LtrMathContainer
import com.example.ui.components.PrecisionCalcKey
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCalcPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScientificScreen(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.scientific.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val variables by viewModel.variables.collectAsStateWithLifecycle()
    val palette = LocalCalcPalette.current
    val context = LocalContext.current
    val isPersian = settings.language == AppLanguage.FA

    var showConstantsSheet by remember { mutableStateOf(false) }
    var showVariablesSheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Precision Display Panel
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.27f),
                shape = RoundedCornerShape(18.dp),
                color = palette.displayPanel,
                border = BorderStroke(1.dp, palette.cardBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Status badges row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusBadgeChip(
                                text = settings.angleUnit.shortLabel,
                                active = true,
                                onClick = { viewModel.cycleAngleUnit() },
                                tag = "angle_unit_button",
                            )
                            StatusBadgeChip(
                                text = if (state.isSecondMode) "2nd ON" else "2nd",
                                active = state.isSecondMode,
                                onClick = { viewModel.toggleSecondMode() },
                                tag = "second_mode_button",
                            )
                            StatusBadgeChip(
                                text = strings.complexModeLabel,
                                active = state.complexMode || state.polarForm != null,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                onClick = { viewModel.toggleComplexMode() },
                                tag = "complex_mode_button",
                            )
                            StatusBadgeChip(
                                text = when (settings.keypadLayout) {
                                    KeypadLayoutStyle.STANDARD -> "STD"
                                    KeypadLayoutStyle.COMPACT -> "CMP"
                                    KeypadLayoutStyle.WORKSTATION -> "WRK"
                                },
                                active = false,
                                onClick = {
                                    val next = when (settings.keypadLayout) {
                                        KeypadLayoutStyle.STANDARD -> KeypadLayoutStyle.COMPACT
                                        KeypadLayoutStyle.COMPACT -> KeypadLayoutStyle.WORKSTATION
                                        KeypadLayoutStyle.WORKSTATION -> KeypadLayoutStyle.STANDARD
                                    }
                                    viewModel.setKeypadLayout(next)
                                },
                                tag = "keypad_layout_cycle_button",
                            )
                            if (settings.hasMemory) {
                                StatusBadgeChip(
                                    text = "M=${ScientificEngine.formatNumber(settings.memoryValue, 4, false, settings.numberFormat)}",
                                    active = true,
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    onClick = { viewModel.memoryRecall() },
                                    tag = "memory_indicator_chip",
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { showConstantsSheet = true },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("constants_sheet_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Science,
                                    contentDescription = strings.constants,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            IconButton(
                                onClick = { showVariablesSheet = true },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("variables_sheet_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Functions,
                                    contentDescription = strings.variables,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    val valueToCopy = if (state.justEvaluated || state.expression.isEmpty()) {
                                        state.lastResult
                                    } else if (state.livePreview.isNotEmpty()) {
                                        state.livePreview
                                    } else {
                                        state.expression
                                    }
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("epsilon_result", valueToCopy))
                                    Toast.makeText(context, strings.copied, Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("copy_result_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = strings.copy,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    // Expression & Result readouts (Always LTR)
                    LtrMathContainer {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.End,
                        ) {
                            val exprScroll = rememberScrollState()
                            Text(
                                text = state.expression.ifEmpty { "0" },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = if (state.expression.length > 20) 20.sp else 25.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (state.justEvaluated) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(exprScroll)
                                    .testTag("scientific_expression_display"),
                                textAlign = TextAlign.End,
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            val errText = state.errorCode?.let { strings.errorText(it) }
                            if (errText != null) {
                                Text(
                                    text = errText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("scientific_error_display"),
                                )
                            } else {
                                val displayOutput = when {
                                    state.justEvaluated -> "= ${state.lastResult}"
                                    state.livePreview.isNotEmpty() -> "= ${state.livePreview}"
                                    state.ansComplex != null -> "Ans = ${ScientificEngine.formatComplex(state.ansComplex!!, settings.precision, settings.useGrouping, settings.numberFormat)}"
                                    else -> "Ans = ${ScientificEngine.formatNumber(state.ansValue, settings.precision, settings.useGrouping, settings.numberFormat)}"
                                }
                                val outColor = when {
                                    state.justEvaluated -> MaterialTheme.colorScheme.primary
                                    state.livePreview.isNotEmpty() -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                }
                                val outSize = if (state.justEvaluated) 26.sp else if (state.livePreview.isNotEmpty()) 20.sp else 13.sp
                                val outScroll = rememberScrollState()
                                Text(
                                    text = displayOutput,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = outSize,
                                    fontWeight = if (state.justEvaluated) FontWeight.Bold else FontWeight.Medium,
                                    color = outColor,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(outScroll)
                                        .testTag("scientific_result_display"),
                                    textAlign = TextAlign.End,
                                )
                                val subBadgeText = when {
                                    state.justEvaluated && state.polarForm != null -> "${strings.polarFormLabel}: ${state.polarForm}"
                                    state.justEvaluated && state.exactForm != null -> "${strings.exactFormLabel}: ${state.exactForm}"
                                    else -> null
                                }
                                if (subBadgeText != null) {
                                    Text(
                                        text = subBadgeText,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        modifier = Modifier.testTag("scientific_sub_result"),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Complex quick strip when Complex mode is enabled
            if (state.complexMode) {
                LtrMathContainer {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val haptic = settings.hapticEnabled
                        listOf(
                            "i" to "i",
                            "∠" to "∠",
                            "re" to "re(",
                            "im" to "im(",
                            "arg" to "arg(",
                            "conj" to "conj(",
                        ).forEach { (lbl, tok) ->
                            PrecisionCalcKey(
                                label = lbl,
                                onClick = { viewModel.appendToken(tok) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp),
                                backgroundColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                contentColor = MaterialTheme.colorScheme.secondary,
                                fontSize = 12.sp,
                                hapticEnabled = haptic,
                                tag = "cmplx_$lbl",
                            )
                        }
                    }
                }
            }

            // Memory Bar
            LtrMathContainer {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val haptic = settings.hapticEnabled
                    listOf(
                        "MC" to { viewModel.memoryClear() },
                        "MR" to { viewModel.memoryRecall() },
                        "M+" to { viewModel.memoryAdd() },
                        "M-" to { viewModel.memorySubtract() },
                        "MS" to { viewModel.memoryStore() },
                    ).forEach { (lbl, action) ->
                        PrecisionCalcKey(
                            label = lbl,
                            onClick = action,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            backgroundColor = palette.functionKey,
                            contentColor = MaterialTheme.colorScheme.tertiary,
                            fontSize = 12.sp,
                            hapticEnabled = haptic,
                            tag = "mem_$lbl",
                        )
                    }
                }
            }

            // Adaptive Keypad Layout (Standard / Compact / Workstation) + Handedness
            LtrMathContainer {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.73f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    when (settings.keypadLayout) {
                        KeypadLayoutStyle.STANDARD -> StandardKeypadLayout(
                            viewModel = viewModel,
                            isSecond = state.isSecondMode,
                            haptic = settings.hapticEnabled,
                            leftHanded = settings.handedness == OperatorHandedness.LEFT,
                        )
                        KeypadLayoutStyle.COMPACT -> CompactKeypadLayout(
                            viewModel = viewModel,
                            isSecond = state.isSecondMode,
                            haptic = settings.hapticEnabled,
                            leftHanded = settings.handedness == OperatorHandedness.LEFT,
                        )
                        KeypadLayoutStyle.WORKSTATION -> WorkstationKeypadLayout(
                            viewModel = viewModel,
                            haptic = settings.hapticEnabled,
                            leftHanded = settings.handedness == OperatorHandedness.LEFT,
                        )
                    }
                }
            }
        }
    }

    // Constants Bottom Sheet
    if (showConstantsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showConstantsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = strings.constants,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ScientificConstants.all) { c ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.appendToken(c.token)
                                    showConstantsSheet = false
                                },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isPersian) c.nameFa else c.nameEn,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = "${c.token}  •  ${c.unit}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                LtrMathContainer {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = c.symbol,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = ScientificEngine.formatNumber(c.value, 6, false, settings.numberFormat),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Custom Variables Bottom Sheet
    if (showVariablesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showVariablesSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = strings.variables,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                if (variables.isEmpty()) {
                    Text(
                        text = strings.noVariables,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(variables, key = { it.name }) { v ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        viewModel.appendToken(v.name)
                                        showVariablesSheet = false
                                    },
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = v.name,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        if (v.note.isNotBlank()) {
                                            Text(
                                                text = v.note,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    LtrMathContainer {
                                        Text(
                                            text = ScientificEngine.formatNumber(v.value, settings.precision, settings.useGrouping, settings.numberFormat),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.3f))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ColumnScope.StandardKeypadLayout(
    viewModel: CalculatorViewModel,
    isSecond: Boolean,
    haptic: Boolean,
    leftHanded: Boolean,
) {
    val palette = LocalCalcPalette.current
    val fnBg = palette.functionKey
    val fnColor = MaterialTheme.colorScheme.secondary
    val numBg = palette.numberKey
    val opBg = palette.operatorKey
    val opColor = palette.operatorText

    // Row 1
    Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PrecisionCalcKey(if (isSecond) "asin" else "sin", { viewModel.appendToken(if (isSecond) "asin(" else "sin(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 13.sp, hapticEnabled = haptic, tag = "key_sin")
        PrecisionCalcKey(if (isSecond) "acos" else "cos", { viewModel.appendToken(if (isSecond) "acos(" else "cos(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 13.sp, hapticEnabled = haptic, tag = "key_cos")
        PrecisionCalcKey(if (isSecond) "atan" else "tan", { viewModel.appendToken(if (isSecond) "atan(" else "tan(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 13.sp, hapticEnabled = haptic, tag = "key_tan")
        PrecisionCalcKey(if (isSecond) "e^x" else "ln", { viewModel.appendToken(if (isSecond) "exp(" else "ln(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 13.sp, hapticEnabled = haptic, tag = "key_ln")
        PrecisionCalcKey(if (isSecond) "10^x" else "log", { viewModel.appendToken(if (isSecond) "10^" else "log(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 13.sp, hapticEnabled = haptic, tag = "key_log")
    }

    // Row 2
    Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PrecisionCalcKey(if (isSecond) "sinh" else "π", { viewModel.appendToken(if (isSecond) "sinh(" else "π") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 14.sp, hapticEnabled = haptic, tag = "key_pi_sinh")
        PrecisionCalcKey(if (isSecond) "cosh" else "e", { viewModel.appendToken(if (isSecond) "cosh(" else "e") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 14.sp, hapticEnabled = haptic, tag = "key_e_cosh")
        PrecisionCalcKey(if (isSecond) "tanh" else "x^y", { viewModel.appendToken(if (isSecond) "tanh(" else "^") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 14.sp, hapticEnabled = haptic, tag = "key_pow_tanh")
        PrecisionCalcKey(if (isSecond) "∛x" else "√x", { viewModel.appendToken(if (isSecond) "cbrt(" else "sqrt(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 14.sp, hapticEnabled = haptic, tag = "key_sqrt")
        PrecisionCalcKey(if (isSecond) "nCr" else "n!", { viewModel.appendToken(if (isSecond) "nCr(" else "!") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 14.sp, hapticEnabled = haptic, tag = "key_fact_ncr")
    }

    // Row 3..7 respect Left/Right handedness for the operator column
    @Composable
    fun HandedRow(
        opBlock: @Composable () -> Unit,
        fnBlock: @Composable () -> Unit,
        center1: @Composable () -> Unit,
        center2: @Composable () -> Unit,
        center3: @Composable () -> Unit,
    ) {
        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (leftHanded) {
                opBlock(); fnBlock(); center1(); center2(); center3()
            } else {
                fnBlock(); center1(); center2(); center3(); opBlock()
            }
        }
    }

    HandedRow(
        opBlock = { PrecisionCalcKey("÷", { viewModel.appendToken("÷") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 20.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_div") },
        fnBlock = { PrecisionCalcKey("AC", { viewModel.clearScientific() }, Modifier.weight(1f).fillMaxSize(), palette.clearKey, palette.clearText, 15.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_ac") },
        center1 = { PrecisionCalcKey("(", { viewModel.appendToken("(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fontSize = 16.sp, hapticEnabled = haptic, tag = "key_lparen") },
        center2 = { PrecisionCalcKey(")", { viewModel.appendToken(")") }, Modifier.weight(1f).fillMaxSize(), fnBg, fontSize = 16.sp, hapticEnabled = haptic, tag = "key_rparen") },
        center3 = { PrecisionCalcKey(if (isSecond) "," else "mod", { viewModel.appendToken(if (isSecond) "," else " mod ") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 13.sp, hapticEnabled = haptic, tag = "key_mod") },
    )

    HandedRow(
        opBlock = { PrecisionCalcKey("×", { viewModel.appendToken("×") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 20.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_mul") },
        fnBlock = { PrecisionCalcKey(if (isSecond) "|x|" else "x²", { viewModel.appendToken(if (isSecond) "abs(" else "^2") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 14.sp, hapticEnabled = haptic, tag = "key_sq") },
        center1 = { PrecisionCalcKey("7", { viewModel.appendToken("7") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_7") },
        center2 = { PrecisionCalcKey("8", { viewModel.appendToken("8") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_8") },
        center3 = { PrecisionCalcKey("9", { viewModel.appendToken("9") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_9") },
    )

    HandedRow(
        opBlock = { PrecisionCalcKey("-", { viewModel.appendToken("-") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 22.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_sub") },
        fnBlock = { PrecisionCalcKey(if (isSecond) "nPr" else "1/x", { viewModel.appendToken(if (isSecond) "nPr(" else "^(-1)") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 13.sp, hapticEnabled = haptic, tag = "key_inv") },
        center1 = { PrecisionCalcKey("4", { viewModel.appendToken("4") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_4") },
        center2 = { PrecisionCalcKey("5", { viewModel.appendToken("5") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_5") },
        center3 = { PrecisionCalcKey("6", { viewModel.appendToken("6") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_6") },
    )

    HandedRow(
        opBlock = { PrecisionCalcKey("+", { viewModel.appendToken("+") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 20.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_add") },
        fnBlock = { PrecisionCalcKey(if (isSecond) "gcd" else "%", { viewModel.appendToken(if (isSecond) "gcd(" else "%") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 15.sp, hapticEnabled = haptic, tag = "key_pct") },
        center1 = { PrecisionCalcKey("1", { viewModel.appendToken("1") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_1") },
        center2 = { PrecisionCalcKey("2", { viewModel.appendToken("2") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_2") },
        center3 = { PrecisionCalcKey("3", { viewModel.appendToken("3") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_3") },
    )

    HandedRow(
        opBlock = { PrecisionCalcKey("=", { viewModel.evaluateScientific() }, Modifier.weight(1f).fillMaxSize(), palette.equalsKey, palette.equalsText, 22.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_equals") },
        fnBlock = { PrecisionCalcKey("Ans", { viewModel.appendToken("Ans") }, Modifier.weight(1f).fillMaxSize(), fnBg, MaterialTheme.colorScheme.primary, 13.sp, FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_ans") },
        center1 = { PrecisionCalcKey("0", { viewModel.appendToken("0") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_0") },
        center2 = { PrecisionCalcKey(".", { viewModel.appendToken(".") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.Bold, hapticEnabled = haptic, tag = "key_dot") },
        center3 = { BackspaceKey(Modifier.weight(1f).fillMaxSize(), fnBg, palette.cardBorder) { viewModel.backspaceScientific() } },
    )
}

@Composable
private fun ColumnScope.CompactKeypadLayout(
    viewModel: CalculatorViewModel,
    isSecond: Boolean,
    haptic: Boolean,
    leftHanded: Boolean,
) {
    val palette = LocalCalcPalette.current
    val fnBg = palette.functionKey
    val fnColor = MaterialTheme.colorScheme.secondary
    val numBg = palette.numberKey
    val opBg = palette.operatorKey
    val opColor = palette.operatorText

    // Horizontal quick scientific strip
    val quickStrip = if (isSecond) {
        listOf("asin(" to "asin", "acos(" to "acos", "atan(" to "atan", "exp(" to "e^x", "10^" to "10^x", "cbrt(" to "∛", "abs(" to "|x|", "nCr(" to "nCr", "nPr(" to "nPr", "Ans" to "Ans")
    } else {
        listOf("sin(" to "sin", "cos(" to "cos", "tan(" to "tan", "ln(" to "ln", "log(" to "log", "sqrt(" to "√", "^" to "x^y", "π" to "π", "e" to "e", "!" to "n!", "Ans" to "Ans")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        quickStrip.forEach { (tok, lbl) ->
            PrecisionCalcKey(
                label = lbl,
                onClick = { viewModel.appendToken(tok) },
                modifier = Modifier.height(42.dp).widthIn(min = 52.dp),
                backgroundColor = fnBg,
                contentColor = fnColor,
                fontSize = 13.sp,
                hapticEnabled = haptic,
            )
        }
    }

    @Composable
    fun CompactRow(
        opBlock: @Composable () -> Unit,
        c1: @Composable () -> Unit,
        c2: @Composable () -> Unit,
        c3: @Composable () -> Unit,
    ) {
        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (leftHanded) {
                opBlock(); c1(); c2(); c3()
            } else {
                c1(); c2(); c3(); opBlock()
            }
        }
    }

    CompactRow(
        opBlock = { PrecisionCalcKey("÷", { viewModel.appendToken("÷") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 22.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_div") },
        c1 = { PrecisionCalcKey("AC", { viewModel.clearScientific() }, Modifier.weight(1f).fillMaxSize(), palette.clearKey, palette.clearText, 16.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_ac") },
        c2 = { PrecisionCalcKey("(", { viewModel.appendToken("(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fontSize = 18.sp, hapticEnabled = haptic) },
        c3 = { PrecisionCalcKey(")", { viewModel.appendToken(")") }, Modifier.weight(1f).fillMaxSize(), fnBg, fontSize = 18.sp, hapticEnabled = haptic) },
    )
    CompactRow(
        opBlock = { PrecisionCalcKey("×", { viewModel.appendToken("×") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 22.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_mul") },
        c1 = { PrecisionCalcKey("7", { viewModel.appendToken("7") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_7") },
        c2 = { PrecisionCalcKey("8", { viewModel.appendToken("8") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_8") },
        c3 = { PrecisionCalcKey("9", { viewModel.appendToken("9") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_9") },
    )
    CompactRow(
        opBlock = { PrecisionCalcKey("-", { viewModel.appendToken("-") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 24.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_sub") },
        c1 = { PrecisionCalcKey("4", { viewModel.appendToken("4") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_4") },
        c2 = { PrecisionCalcKey("5", { viewModel.appendToken("5") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_5") },
        c3 = { PrecisionCalcKey("6", { viewModel.appendToken("6") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_6") },
    )
    CompactRow(
        opBlock = { PrecisionCalcKey("+", { viewModel.appendToken("+") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 22.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_add") },
        c1 = { PrecisionCalcKey("1", { viewModel.appendToken("1") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_1") },
        c2 = { PrecisionCalcKey("2", { viewModel.appendToken("2") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_2") },
        c3 = { PrecisionCalcKey("3", { viewModel.appendToken("3") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_3") },
    )
    CompactRow(
        opBlock = { PrecisionCalcKey("=", { viewModel.evaluateScientific() }, Modifier.weight(1f).fillMaxSize(), palette.equalsKey, palette.equalsText, 24.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_equals") },
        c1 = { PrecisionCalcKey("%", { viewModel.appendToken("%") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 18.sp, hapticEnabled = haptic) },
        c2 = { PrecisionCalcKey("0", { viewModel.appendToken("0") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_0") },
        c3 = {
            Row(modifier = Modifier.weight(1f).fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PrecisionCalcKey(".", { viewModel.appendToken(".") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 22.sp, fontWeight = FontWeight.Bold, hapticEnabled = haptic)
                BackspaceKey(Modifier.weight(1f).fillMaxSize(), fnBg, palette.cardBorder) { viewModel.backspaceScientific() }
            }
        },
    )
}

@Composable
private fun ColumnScope.WorkstationKeypadLayout(
    viewModel: CalculatorViewModel,
    haptic: Boolean,
    leftHanded: Boolean,
) {
    val palette = LocalCalcPalette.current
    val fnBg = palette.functionKey
    val fnColor = MaterialTheme.colorScheme.secondary
    val numBg = palette.numberKey
    val opBg = palette.operatorKey
    val opColor = palette.operatorText

    // 6-column full workstation layout exposing trig, inverse trig, hyperbolic, log, roots, and combinatorics directly
    Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        PrecisionCalcKey("sin", { viewModel.appendToken("sin(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 12.sp, hapticEnabled = haptic)
        PrecisionCalcKey("cos", { viewModel.appendToken("cos(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 12.sp, hapticEnabled = haptic)
        PrecisionCalcKey("tan", { viewModel.appendToken("tan(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 12.sp, hapticEnabled = haptic)
        PrecisionCalcKey("asin", { viewModel.appendToken("asin(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 11.sp, hapticEnabled = haptic)
        PrecisionCalcKey("acos", { viewModel.appendToken("acos(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 11.sp, hapticEnabled = haptic)
        PrecisionCalcKey("atan", { viewModel.appendToken("atan(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 11.sp, hapticEnabled = haptic)
    }

    Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        PrecisionCalcKey("sinh", { viewModel.appendToken("sinh(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 11.sp, hapticEnabled = haptic)
        PrecisionCalcKey("cosh", { viewModel.appendToken("cosh(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 11.sp, hapticEnabled = haptic)
        PrecisionCalcKey("ln", { viewModel.appendToken("ln(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 12.sp, hapticEnabled = haptic)
        PrecisionCalcKey("log", { viewModel.appendToken("log(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 12.sp, hapticEnabled = haptic)
        PrecisionCalcKey("e^x", { viewModel.appendToken("exp(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 12.sp, hapticEnabled = haptic)
        PrecisionCalcKey("nCr", { viewModel.appendToken("nCr(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 12.sp, hapticEnabled = haptic)
    }

    @Composable
    fun WorkRow(
        opBlock: @Composable () -> Unit,
        f1: @Composable () -> Unit,
        f2: @Composable () -> Unit,
        c1: @Composable () -> Unit,
        c2: @Composable () -> Unit,
        c3: @Composable () -> Unit,
    ) {
        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (leftHanded) {
                opBlock(); f1(); f2(); c1(); c2(); c3()
            } else {
                f1(); f2(); c1(); c2(); c3(); opBlock()
            }
        }
    }

    WorkRow(
        opBlock = { PrecisionCalcKey("÷", { viewModel.appendToken("÷") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 19.sp, FontWeight.Bold, hapticEnabled = haptic) },
        f1 = { PrecisionCalcKey("AC", { viewModel.clearScientific() }, Modifier.weight(1f).fillMaxSize(), palette.clearKey, palette.clearText, 13.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_ac") },
        f2 = { PrecisionCalcKey("π", { viewModel.appendToken("π") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 14.sp, hapticEnabled = haptic) },
        c1 = { PrecisionCalcKey("(", { viewModel.appendToken("(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fontSize = 15.sp, hapticEnabled = haptic) },
        c2 = { PrecisionCalcKey(")", { viewModel.appendToken(")") }, Modifier.weight(1f).fillMaxSize(), fnBg, fontSize = 15.sp, hapticEnabled = haptic) },
        c3 = { PrecisionCalcKey(",", { viewModel.appendToken(",") }, Modifier.weight(1f).fillMaxSize(), fnBg, fontSize = 15.sp, hapticEnabled = haptic) },
    )

    WorkRow(
        opBlock = { PrecisionCalcKey("×", { viewModel.appendToken("×") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 19.sp, FontWeight.Bold, hapticEnabled = haptic) },
        f1 = { PrecisionCalcKey("√", { viewModel.appendToken("sqrt(") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 14.sp, hapticEnabled = haptic) },
        f2 = { PrecisionCalcKey("x^y", { viewModel.appendToken("^") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 12.sp, hapticEnabled = haptic) },
        c1 = { PrecisionCalcKey("7", { viewModel.appendToken("7") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_7") },
        c2 = { PrecisionCalcKey("8", { viewModel.appendToken("8") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_8") },
        c3 = { PrecisionCalcKey("9", { viewModel.appendToken("9") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_9") },
    )

    WorkRow(
        opBlock = { PrecisionCalcKey("-", { viewModel.appendToken("-") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 20.sp, FontWeight.Bold, hapticEnabled = haptic) },
        f1 = { PrecisionCalcKey("x²", { viewModel.appendToken("^2") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 13.sp, hapticEnabled = haptic) },
        f2 = { PrecisionCalcKey("n!", { viewModel.appendToken("!") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 13.sp, hapticEnabled = haptic) },
        c1 = { PrecisionCalcKey("4", { viewModel.appendToken("4") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_4") },
        c2 = { PrecisionCalcKey("5", { viewModel.appendToken("5") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_5") },
        c3 = { PrecisionCalcKey("6", { viewModel.appendToken("6") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_6") },
    )

    WorkRow(
        opBlock = { PrecisionCalcKey("+", { viewModel.appendToken("+") }, Modifier.weight(1f).fillMaxSize(), opBg, opColor, 19.sp, FontWeight.Bold, hapticEnabled = haptic) },
        f1 = { PrecisionCalcKey("e", { viewModel.appendToken("e") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 14.sp, hapticEnabled = haptic) },
        f2 = { PrecisionCalcKey("mod", { viewModel.appendToken(" mod ") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 11.sp, hapticEnabled = haptic) },
        c1 = { PrecisionCalcKey("1", { viewModel.appendToken("1") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_1") },
        c2 = { PrecisionCalcKey("2", { viewModel.appendToken("2") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_2") },
        c3 = { PrecisionCalcKey("3", { viewModel.appendToken("3") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_3") },
    )

    WorkRow(
        opBlock = { PrecisionCalcKey("=", { viewModel.evaluateScientific() }, Modifier.weight(1f).fillMaxSize(), palette.equalsKey, palette.equalsText, 20.sp, FontWeight.Bold, hapticEnabled = haptic, tag = "key_equals") },
        f1 = { PrecisionCalcKey("Ans", { viewModel.appendToken("Ans") }, Modifier.weight(1f).fillMaxSize(), fnBg, MaterialTheme.colorScheme.primary, 12.sp, FontWeight.SemiBold, hapticEnabled = haptic) },
        f2 = { PrecisionCalcKey("%", { viewModel.appendToken("%") }, Modifier.weight(1f).fillMaxSize(), fnBg, fnColor, 14.sp, hapticEnabled = haptic) },
        c1 = { PrecisionCalcKey("0", { viewModel.appendToken("0") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, hapticEnabled = haptic, tag = "key_0") },
        c2 = { PrecisionCalcKey(".", { viewModel.appendToken(".") }, Modifier.weight(1f).fillMaxSize(), numBg, fontSize = 20.sp, fontWeight = FontWeight.Bold, hapticEnabled = haptic) },
        c3 = { BackspaceKey(Modifier.weight(1f).fillMaxSize(), fnBg, palette.cardBorder) { viewModel.backspaceScientific() } },
    )
}

@Composable
private fun BackspaceKey(
    modifier: Modifier,
    backgroundColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("key_backspace"),
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.65f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = "Backspace",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun StatusBadgeChip(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(8.dp),
        color = if (active) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            1.dp,
            if (active) accentColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        ),
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .background(Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
