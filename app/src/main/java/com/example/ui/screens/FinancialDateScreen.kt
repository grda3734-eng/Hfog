package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.FinancialDateEngine
import com.example.engine.ScientificEngine
import com.example.engine.SimpleDate
import com.example.ui.CalculatorViewModel
import com.example.ui.components.ExportActionRow
import com.example.ui.components.FormalPanelCard
import com.example.ui.components.LtrMathContainer
import com.example.ui.components.MetricKeyValueRow
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ReportExportHelper

@Composable
fun FinancialDateScreen(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) } // 0: Loan EMI, 1: Compound Interest, 2: Calendar & Date Diff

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val tabs = listOf(strings.finLoanTab, strings.finCompoundTab, strings.finCalendarTab)
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag("fin_tab_$idx"),
                    )
                }
            }

            when (tab) {
                0 -> LoanTab(viewModel, strings, settings.useGrouping)
                1 -> CompoundTab(viewModel, strings, settings.useGrouping)
                else -> CalendarDateTab(strings)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LoanTab(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    useGrouping: Boolean,
) {
    val context = LocalContext.current
    var principalStr by remember { mutableStateOf("100000000") }
    var rateStr by remember { mutableStateOf("18") }
    var monthsStr by remember { mutableStateOf("36") }

    val result = remember(principalStr, rateStr, monthsStr) {
        val p = principalStr.toDoubleOrNull() ?: return@remember null
        val r = rateStr.toDoubleOrNull() ?: return@remember null
        val m = monthsStr.toIntOrNull() ?: return@remember null
        FinancialDateEngine.calculateLoan(p, r, m)
    }

    FormalPanelCard {
        LtrMathContainer {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = principalStr,
                    onValueChange = { principalStr = it },
                    label = { Text(strings.loanPrincipalLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.fillMaxWidth().testTag("loan_principal"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = { Text(strings.annualRateLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.weight(1f).testTag("loan_rate"),
                    )
                    OutlinedTextField(
                        value = monthsStr,
                        onValueChange = { monthsStr = it },
                        label = { Text(strings.termMonthsLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        modifier = Modifier.weight(1f).testTag("loan_months"),
                    )
                }
            }
        }

        result?.let { res ->
            Spacer(modifier = Modifier.height(12.dp))
            val emiText = ScientificEngine.formatNumber(res.monthlyPayment, 2, useGrouping)
            MetricKeyValueRow(strings.monthlyPaymentLabel, emiText, highlightValue = true)
            MetricKeyValueRow(strings.totalPaymentLabel, ScientificEngine.formatNumber(res.totalPayment, 2, useGrouping))
            MetricKeyValueRow(strings.totalInterestLabel, ScientificEngine.formatNumber(res.totalInterest, 2, useGrouping))
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (res.principalRatioPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    viewModel.recordModuleCalculation(
                        mode = "Loan EMI",
                        expression = "P=$principalStr, r=$rateStr%, n=$monthsStr",
                        result = emiText,
                        numeric = res.monthlyPayment,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(strings.save)
            }
            Spacer(modifier = Modifier.height(8.dp))
            ExportActionRow(
                pdfLabel = strings.exportPdf,
                csvLabel = strings.exportCsv,
                onExportPdf = {
                    val p = principalStr.toDoubleOrNull() ?: 0.0
                    val r = rateStr.toDoubleOrNull() ?: 0.0
                    val m = monthsStr.toIntOrNull() ?: 0
                    val schedule = FinancialDateEngine.calculateAmortizationSchedule(p, r, m)
                    val lines = listOf(
                        "Principal: $principalStr | Annual Rate: $rateStr% | Months: $monthsStr",
                        "Monthly EMI: $emiText",
                        "Total Payment: ${ScientificEngine.formatNumber(res.totalPayment, 2, false)}",
                        "Total Interest: ${ScientificEngine.formatNumber(res.totalInterest, 2, false)}",
                        "",
                        "Month | Payment | Principal | Interest | Balance",
                    ) + schedule.map { row ->
                        "${row.month} | ${ScientificEngine.formatNumber(row.payment, 2, false)} | ${ScientificEngine.formatNumber(row.principalPaid, 2, false)} | ${ScientificEngine.formatNumber(row.interestPaid, 2, false)} | ${ScientificEngine.formatNumber(row.remainingBalance, 2, false)}"
                    }
                    ReportExportHelper.exportPdf(context, "epsilon_loan", strings.finLoanTab, strings.amortizationTitle, lines, strings.finLoanTab)
                        .onFailure { Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show() }
                },
                onExportCsv = {
                    val p = principalStr.toDoubleOrNull() ?: 0.0
                    val r = rateStr.toDoubleOrNull() ?: 0.0
                    val m = monthsStr.toIntOrNull() ?: 0
                    val schedule = FinancialDateEngine.calculateAmortizationSchedule(p, r, m)
                    val csvRows = schedule.map { row ->
                        listOf(
                            row.month.toString(),
                            ScientificEngine.formatNumber(row.payment, 2, false),
                            ScientificEngine.formatNumber(row.principalPaid, 2, false),
                            ScientificEngine.formatNumber(row.interestPaid, 2, false),
                            ScientificEngine.formatNumber(row.remainingBalance, 2, false),
                        )
                    }
                    ReportExportHelper.exportCsv(
                        context,
                        "epsilon_loan_schedule",
                        listOf("Month", "Payment", "Principal", "Interest", "RemainingBalance"),
                        csvRows,
                        strings.finLoanTab,
                    ).onFailure { Toast.makeText(context, strings.exportError, Toast.LENGTH_SHORT).show() }
                },
            )
        }
    }
}

@Composable
private fun CompoundTab(
    viewModel: CalculatorViewModel,
    strings: AppStrings,
    useGrouping: Boolean,
) {
    var principalStr by remember { mutableStateOf("50000000") }
    var rateStr by remember { mutableStateOf("20") }
    var yearsStr by remember { mutableStateOf("5") }
    var monthlyStr by remember { mutableStateOf("1000000") }
    var compoundsPerYear by remember { mutableIntStateOf(12) }

    val res = remember(principalStr, rateStr, yearsStr, monthlyStr, compoundsPerYear) {
        val p = principalStr.toDoubleOrNull() ?: return@remember null
        val r = rateStr.toDoubleOrNull() ?: return@remember null
        val y = yearsStr.toDoubleOrNull() ?: return@remember null
        val m = monthlyStr.toDoubleOrNull() ?: 0.0
        FinancialDateEngine.calculateCompoundInterest(p, r, y, compoundsPerYear, m)
    }

    FormalPanelCard {
        LtrMathContainer {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = principalStr,
                    onValueChange = { principalStr = it },
                    label = { Text(strings.initialPrincipalLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateStr,
                        onValueChange = { rateStr = it },
                        label = { Text(strings.annualRateLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = yearsStr,
                        onValueChange = { yearsStr = it },
                        label = { Text(strings.yearsLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = monthlyStr,
                    onValueChange = { monthlyStr = it },
                    label = { Text(strings.monthlyContribLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1 to "1/yr", 4 to "4/yr", 12 to "12/yr").forEach { (freq, lbl) ->
                FilterChip(
                    selected = compoundsPerYear == freq,
                    onClick = { compoundsPerYear = freq },
                    label = { Text(lbl, fontFamily = JetBrainsMonoFontFamily) },
                )
            }
        }

        res?.let {
            Spacer(modifier = Modifier.height(10.dp))
            val fvText = ScientificEngine.formatNumber(it.futureValue, 2, useGrouping)
            MetricKeyValueRow(strings.futureValueLabel, fvText, highlightValue = true)
            MetricKeyValueRow(strings.initialPrincipalLabel, ScientificEngine.formatNumber(it.totalPrincipal, 2, useGrouping))
            MetricKeyValueRow(strings.totalInterestLabel, ScientificEngine.formatNumber(it.totalInterest, 2, useGrouping))
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    viewModel.recordModuleCalculation(
                        mode = "Compound Interest",
                        expression = "P=$principalStr, r=$rateStr%, t=$yearsStr",
                        result = fvText,
                        numeric = it.futureValue,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(strings.save)
            }
        }
    }
}

@Composable
private fun CalendarDateTab(strings: AppStrings) {
    var jYear by remember { mutableStateOf("1405") }
    var jMonth by remember { mutableStateOf("9") }
    var jDay by remember { mutableStateOf("13") }

    var gYear by remember { mutableStateOf("2026") }
    var gMonth by remember { mutableStateOf("12") }
    var gDay by remember { mutableStateOf("4") }

    val jalaliToGreg = remember(jYear, jMonth, jDay) {
        val y = jYear.toIntOrNull() ?: return@remember null
        val m = jMonth.toIntOrNull() ?: return@remember null
        val d = jDay.toIntOrNull() ?: return@remember null
        if (!FinancialDateEngine.isValidJalali(y, m, d)) null else FinancialDateEngine.jalaliToGregorian(y, m, d)
    }

    val gregToJalali = remember(gYear, gMonth, gDay) {
        val y = gYear.toIntOrNull() ?: return@remember null
        val m = gMonth.toIntOrNull() ?: return@remember null
        val d = gDay.toIntOrNull() ?: return@remember null
        if (!FinancialDateEngine.isValidGregorian(y, m, d)) null else FinancialDateEngine.gregorianToJalali(y, m, d)
    }

    FormalPanelCard {
        Text(
            text = strings.jalaliToGregTitle,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        LtrMathContainer {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = jYear, onValueChange = { jYear = it }, label = { Text(strings.yearLabel) }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = jMonth, onValueChange = { jMonth = it }, label = { Text(strings.monthLabel) }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = jDay, onValueChange = { jDay = it }, label = { Text(strings.dayLabel) }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        MetricKeyValueRow(
            label = "Gregorian",
            value = jalaliToGreg?.let { "${it.year}-${it.month.toString().padStart(2, '0')}-${it.day.toString().padStart(2, '0')}" }
                ?: strings.invalidDateLabel,
            highlightValue = true,
        )
    }

    FormalPanelCard {
        Text(
            text = strings.gregToJalaliTitle,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        LtrMathContainer {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = gYear, onValueChange = { gYear = it }, label = { Text(strings.yearLabel) }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = gMonth, onValueChange = { gMonth = it }, label = { Text(strings.monthLabel) }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = gDay, onValueChange = { gDay = it }, label = { Text(strings.dayLabel) }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        MetricKeyValueRow(
            label = "Jalali",
            value = gregToJalali?.let { "${it.year}/${it.month.toString().padStart(2, '0')}/${it.day.toString().padStart(2, '0')}" }
                ?: strings.invalidDateLabel,
            highlightValue = true,
        )
    }

    var d1Y by remember { mutableStateOf("2020") }
    var d1M by remember { mutableStateOf("1") }
    var d1D by remember { mutableStateOf("1") }
    var d2Y by remember { mutableStateOf("2026") }
    var d2M by remember { mutableStateOf("12") }
    var d2D by remember { mutableStateOf("4") }

    val diff = remember(d1Y, d1M, d1D, d2Y, d2M, d2D) {
        val s1 = SimpleDate(d1Y.toIntOrNull() ?: 0, d1M.toIntOrNull() ?: 0, d1D.toIntOrNull() ?: 0)
        val s2 = SimpleDate(d2Y.toIntOrNull() ?: 0, d2M.toIntOrNull() ?: 0, d2D.toIntOrNull() ?: 0)
        FinancialDateEngine.dateDifferenceGregorian(s1, s2)
    }

    FormalPanelCard {
        Text(
            text = strings.dateDiffTitle,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        LtrMathContainer {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = d1Y, onValueChange = { d1Y = it }, label = { Text("Y1") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = d1M, onValueChange = { d1M = it }, label = { Text("M1") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = d1D, onValueChange = { d1D = it }, label = { Text("D1") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = d2Y, onValueChange = { d2Y = it }, label = { Text("Y2") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = d2M, onValueChange = { d2M = it }, label = { Text("M2") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = d2D, onValueChange = { d2D = it }, label = { Text("D2") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (diff != null) {
            MetricKeyValueRow("Span", "${diff.years}y ${diff.months}m ${diff.days}d", highlightValue = true)
            MetricKeyValueRow("Days", diff.totalDays.toString())
            MetricKeyValueRow("Weeks", ScientificEngine.formatNumber(diff.totalWeeks, 2, false))
            MetricKeyValueRow("Hours", diff.totalHours.toString())
        } else {
            Text(text = strings.invalidDateLabel, color = MaterialTheme.colorScheme.error)
        }
    }
}
