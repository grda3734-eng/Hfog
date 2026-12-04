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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.engine.BitwiseOp
import com.example.engine.NumberBase
import com.example.engine.ProgrammerEngine
import com.example.engine.WordSize
import com.example.ui.CalculatorViewModel
import com.example.ui.components.FormalPanelCard
import com.example.ui.components.LtrMathContainer
import com.example.ui.components.PrecisionCalcKey
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalCalcPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgrammerScreen(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.programmer.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val palette = LocalCalcPalette.current
    var showBitFlipper by remember { mutableStateOf(true) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Word size & signed controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WordSize.entries.forEach { ws ->
                    FilterChip(
                        selected = state.wordSize == ws,
                        onClick = { viewModel.setWordSize(ws) },
                        label = {
                            Text(
                                text = "${ws.bits}b",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                            )
                        },
                        modifier = Modifier.testTag("wordsize_${ws.bits}"),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                FilterChip(
                    selected = state.isSigned,
                    onClick = { viewModel.toggleSigned() },
                    label = {
                        Text(
                            text = if (state.isSigned) "SIGNED" else "UNSIGNED",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                        )
                    },
                    modifier = Modifier.testTag("signed_toggle"),
                )
            }

            // Synchronized 4-Radix Readout Panel
            FormalPanelCard(containerColor = palette.displayPanel) {
                if (state.pendingOp != BitwiseOp.NONE && state.pendingValue != null) {
                    LtrMathContainer {
                        val pendingText = ProgrammerEngine.formatInBase(
                            state.pendingValue!!, state.activeBase, state.wordSize, state.isSigned
                        )
                        Text(
                            text = "$pendingText ${state.pendingOp.symbol}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }

                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }

                LtrMathContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NumberBase.entries.forEach { base ->
                            val selected = state.activeBase == base
                            val formatted = ProgrammerEngine.formatInBase(
                                state.currentValue, base, state.wordSize, state.isSigned
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.setProgrammerBase(base) }
                                    .testTag("radix_${base.label}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                },
                                border = if (selected) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                                } else null,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = base.label,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatted,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = if (base == NumberBase.BIN) 12.sp else 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Bit Flipper Toggle & Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.bitRegisterLabel,
                    style = MaterialTheme.typography.titleMedium,
                )
                FilterChip(
                    selected = showBitFlipper,
                    onClick = { showBitFlipper = !showBitFlipper },
                    label = { Text(if (showBitFlipper) strings.hideSteps else strings.showSteps) },
                )
            }

            if (showBitFlipper) {
                FormalPanelCard {
                    LtrMathContainer {
                        val totalBits = state.wordSize.bits
                        val nibbles = totalBits / 4
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (nibbleIdx in (nibbles - 1) downTo 0) {
                                val highBit = nibbleIdx * 4 + 3
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        for (b in highBit downTo (highBit - 3)) {
                                            val isOne = ((state.currentValue ushr b) and 1L) == 1L
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { viewModel.programmerToggleBit(b) }
                                                    .testTag("bit_$b"),
                                                color = if (isOne) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    palette.functionKey
                                                },
                                                border = BorderStroke(1.dp, palette.cardBorder),
                                            ) {
                                                Text(
                                                    text = if (isOne) "1" else "0",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isOne) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${highBit - 3}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Programmer Keypad (Always LTR)
            LtrMathContainer {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val haptic = settings.hapticEnabled
                    val base = state.activeBase

                    // Bitwise operators row 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "AND" to { viewModel.programmerApplyOp(BitwiseOp.AND) },
                            "OR" to { viewModel.programmerApplyOp(BitwiseOp.OR) },
                            "XOR" to { viewModel.programmerApplyOp(BitwiseOp.XOR) },
                            "NOT" to { viewModel.programmerNot() },
                            "NAND" to { viewModel.programmerApplyOp(BitwiseOp.NAND) },
                            "NOR" to { viewModel.programmerApplyOp(BitwiseOp.NOR) },
                        ).forEach { (lbl, act) ->
                            PrecisionCalcKey(
                                label = lbl,
                                onClick = act,
                                modifier = Modifier.weight(1f).height(48.dp),
                                backgroundColor = palette.functionKey,
                                contentColor = MaterialTheme.colorScheme.secondary,
                                fontSize = 11.sp,
                                hapticEnabled = haptic,
                                tag = "prog_$lbl",
                            )
                        }
                    }

                    // Bitwise shift / rotate row 2
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "<<" to { viewModel.programmerApplyOp(BitwiseOp.SHL) },
                            ">>" to { viewModel.programmerApplyOp(BitwiseOp.SHR) },
                            "ROL" to { viewModel.programmerRotate(true) },
                            "ROR" to { viewModel.programmerRotate(false) },
                            "MOD" to { viewModel.programmerApplyOp(BitwiseOp.MOD) },
                            "CLR" to { viewModel.programmerClear() },
                        ).forEach { (lbl, act) ->
                            val isClr = lbl == "CLR"
                            PrecisionCalcKey(
                                label = lbl,
                                onClick = act,
                                modifier = Modifier.weight(1f).height(48.dp),
                                backgroundColor = if (isClr) palette.clearKey else palette.functionKey,
                                contentColor = if (isClr) palette.clearText else MaterialTheme.colorScheme.secondary,
                                fontSize = 12.sp,
                                hapticEnabled = haptic,
                                tag = "prog_$lbl",
                            )
                        }
                    }

                    // Hex + Digits + Arithmetic grid (5 cols)
                    val rows = listOf(
                        listOf("A", "B", "7", "8", "9", "÷"),
                        listOf("C", "D", "4", "5", "6", "×"),
                        listOf("E", "F", "1", "2", "3", "-"),
                        listOf("+/-", "0", "⌫", "=", "+"),
                    )

                    rows.forEachIndexed { rIdx, rowKeys ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowKeys.forEach { key ->
                                val weight = if (rIdx == 3 && key == "=") 2f else 1f
                                val enabled = isKeyValidForBase(key, base)
                                val (bg, fg) = when (key) {
                                    "=" -> palette.equalsKey to palette.equalsText
                                    "÷", "×", "-", "+" -> palette.operatorKey to palette.operatorText
                                    "A", "B", "C", "D", "E", "F", "+/-", "⌫" -> palette.functionKey to MaterialTheme.colorScheme.onSurface
                                    else -> palette.numberKey to MaterialTheme.colorScheme.onSurface
                                }
                                PrecisionCalcKey(
                                    label = key,
                                    onClick = {
                                        if (!enabled) return@PrecisionCalcKey
                                        when (key) {
                                            "÷" -> viewModel.programmerApplyOp(BitwiseOp.DIV)
                                            "×" -> viewModel.programmerApplyOp(BitwiseOp.MUL)
                                            "-" -> viewModel.programmerApplyOp(BitwiseOp.SUB)
                                            "+" -> viewModel.programmerApplyOp(BitwiseOp.ADD)
                                            "=" -> viewModel.programmerEquals()
                                            "+/-" -> viewModel.programmerNegate()
                                            "⌫" -> viewModel.programmerBackspace()
                                            else -> viewModel.programmerInputDigit(key)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(weight)
                                        .height(50.dp)
                                        .alpha(if (enabled) 1f else 0.3f),
                                    backgroundColor = bg,
                                    contentColor = fg,
                                    fontSize = 16.sp,
                                    hapticEnabled = haptic && enabled,
                                    tag = "prog_key_$key",
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun isKeyValidForBase(key: String, base: NumberBase): Boolean {
    return when (key) {
        "A", "B", "C", "D", "E", "F" -> base == NumberBase.HEX
        "8", "9" -> base == NumberBase.HEX || base == NumberBase.DEC
        "2", "3", "4", "5", "6", "7" -> base != NumberBase.BIN
        else -> true
    }
}
