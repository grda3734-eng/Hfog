package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppLanguage
import com.example.data.CalculationHistoryEntity
import com.example.data.CalculatorRepository
import com.example.data.KeypadLayoutStyle
import com.example.data.NavigationLayoutMode
import com.example.data.OperatorHandedness
import com.example.data.SettingsDataStore
import com.example.data.ThemePreference
import com.example.data.UserSettings
import com.example.data.UserVariableEntity
import com.example.engine.AngleUnit
import com.example.engine.BitwiseOp
import com.example.engine.ComplexNumber
import com.example.engine.EvalResult
import com.example.engine.MathErrorCode
import com.example.engine.NumberBase
import com.example.engine.NumberFormatStyle
import com.example.engine.ProgrammerEngine
import com.example.engine.ScientificEngine
import com.example.engine.WordSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScientificUiState(
    val expression: String = "",
    val livePreview: String = "",
    val lastResult: String = "0",
    val exactForm: String? = null,
    val polarForm: String? = null,
    val lastNumericValue: Double = 0.0,
    val ansValue: Double = 0.0,
    val ansComplex: ComplexNumber? = null,
    val complexMode: Boolean = false,
    val errorCode: MathErrorCode? = null,
    val isSecondMode: Boolean = false,
    val justEvaluated: Boolean = false,
)

data class ProgrammerUiState(
    val currentValue: Long = 0L,
    val entryBuffer: String = "0",
    val pendingValue: Long? = null,
    val pendingOp: BitwiseOp = BitwiseOp.NONE,
    val activeBase: NumberBase = NumberBase.DEC,
    val wordSize: WordSize = WordSize.DWORD,
    val isSigned: Boolean = true,
    val justEvaluated: Boolean = false,
    val errorMessage: String? = null,
)

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = CalculatorRepository(database.calculatorDao())
    private val settingsStore = SettingsDataStore(application)

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsStore.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings(),
    )

    val history: StateFlow<List<CalculationHistoryEntity>> = repository.history.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val variables: StateFlow<List<UserVariableEntity>> = repository.variables.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _scientific = MutableStateFlow(ScientificUiState())
    val scientific: StateFlow<ScientificUiState> = _scientific.asStateFlow()

    private val _programmer = MutableStateFlow(ProgrammerUiState())
    val programmer: StateFlow<ProgrammerUiState> = _programmer.asStateFlow()

    init {
        viewModelScope.launch {
            settingsStore.settings.collect {
                _isSettingsLoaded.value = true
            }
        }
        viewModelScope.launch {
            combine(settings, variables) { s, vars -> s to vars }.collect { (s, vars) ->
                val expr = _scientific.value.expression
                if (expr.isNotBlank() && !_scientific.value.justEvaluated) {
                    recomputePreview(expr, s, vars)
                }
            }
        }
    }

    private fun customVarMap(vars: List<UserVariableEntity> = variables.value): Map<String, Double> =
        vars.associate { it.name to it.value }

    private fun recomputePreview(
        expr: String,
        s: UserSettings = settings.value,
        vars: List<UserVariableEntity> = variables.value,
    ) {
        if (expr.isBlank()) {
            _scientific.update { it.copy(livePreview = "", errorCode = null) }
            return
        }
        val cur = _scientific.value
        val res = ScientificEngine.evaluate(
            expression = expr,
            angleUnit = s.angleUnit,
            ans = cur.ansValue,
            ansComplex = cur.ansComplex,
            customVars = customVarMap(vars),
            precision = s.precision,
            useGrouping = s.useGrouping,
            formatStyle = s.numberFormat,
            complexMode = cur.complexMode,
        )
        when (res) {
            is EvalResult.Success -> _scientific.update {
                it.copy(livePreview = res.formatted, errorCode = null)
            }
            is EvalResult.SuccessComplex -> _scientific.update {
                it.copy(livePreview = res.formatted, errorCode = null)
            }
            is EvalResult.Error -> _scientific.update {
                it.copy(livePreview = "")
            }
        }
    }

    fun appendToken(token: String) {
        val cur = _scientific.value
        val isOp = token in setOf("+", "-", "×", "÷", "^", "mod", "%", "!", "∠")
        val nextExpr = if (cur.justEvaluated && !isOp) {
            token
        } else if (cur.justEvaluated && isOp) {
            "Ans$token"
        } else {
            cur.expression + token
        }
        _scientific.update {
            it.copy(
                expression = nextExpr,
                justEvaluated = false,
                errorCode = null,
            )
        }
        recomputePreview(nextExpr)
    }

    fun setExpression(expr: String) {
        _scientific.update {
            it.copy(expression = expr, justEvaluated = false, errorCode = null)
        }
        recomputePreview(expr)
    }

    fun backspaceScientific() {
        val cur = _scientific.value
        if (cur.expression.isEmpty()) return
        val functions = listOf(
            "asinh(", "acosh(", "atanh(", "asin(", "acos(", "atan(",
            "sinh(", "cosh(", "tanh(", "log10(", "log2(", "sqrt(",
            "cbrt(", "floor(", "ceil(", "round(", "conj(", "sin(", "cos(",
            "tan(", "cot(", "sec(", "csc(", "abs(", "exp(", "arg(", "ln(",
            "log(", "re(", "im(", "Ans", "mod"
        )
        var next = cur.expression
        val matched = functions.firstOrNull { next.endsWith(it) }
        next = if (matched != null) {
            next.dropLast(matched.length)
        } else {
            next.dropLast(1)
        }
        _scientific.update {
            it.copy(expression = next, justEvaluated = false, errorCode = null)
        }
        recomputePreview(next)
    }

    fun clearScientific() {
        _scientific.update {
            it.copy(
                expression = "",
                livePreview = "",
                exactForm = null,
                polarForm = null,
                errorCode = null,
                justEvaluated = false,
            )
        }
    }

    fun toggleSecondMode() {
        _scientific.update { it.copy(isSecondMode = !it.isSecondMode) }
    }

    fun toggleComplexMode() {
        val next = !_scientific.value.complexMode
        _scientific.update { it.copy(complexMode = next) }
        val expr = _scientific.value.expression
        if (expr.isNotBlank() && !_scientific.value.justEvaluated) {
            recomputePreview(expr)
        }
    }

    fun cycleAngleUnit() {
        val next = when (settings.value.angleUnit) {
            AngleUnit.DEG -> AngleUnit.RAD
            AngleUnit.RAD -> AngleUnit.GRAD
            AngleUnit.GRAD -> AngleUnit.DEG
        }
        viewModelScope.launch { settingsStore.setAngleUnit(next) }
    }

    fun evaluateScientific() {
        val expr = _scientific.value.expression.trim()
        if (expr.isEmpty()) return
        val s = settings.value
        val cur = _scientific.value
        val res = ScientificEngine.evaluate(
            expression = expr,
            angleUnit = s.angleUnit,
            ans = cur.ansValue,
            ansComplex = cur.ansComplex,
            customVars = customVarMap(),
            precision = s.precision,
            useGrouping = s.useGrouping,
            formatStyle = s.numberFormat,
            complexMode = cur.complexMode,
        )
        when (res) {
            is EvalResult.Success -> {
                _scientific.update {
                    it.copy(
                        lastResult = res.formatted,
                        exactForm = res.exactForm,
                        polarForm = null,
                        lastNumericValue = res.value,
                        ansValue = res.value,
                        ansComplex = null,
                        livePreview = "",
                        errorCode = null,
                        justEvaluated = true,
                    )
                }
                viewModelScope.launch {
                    repository.saveCalculation(
                        mode = "Scientific",
                        expression = expr,
                        result = res.formatted,
                        numericValue = res.value,
                    )
                }
            }
            is EvalResult.SuccessComplex -> {
                _scientific.update {
                    it.copy(
                        lastResult = res.formatted,
                        exactForm = null,
                        polarForm = res.polarForm,
                        lastNumericValue = res.complex.real,
                        ansValue = res.complex.real,
                        ansComplex = res.complex,
                        livePreview = "",
                        errorCode = null,
                        justEvaluated = true,
                    )
                }
                viewModelScope.launch {
                    repository.saveCalculation(
                        mode = "Complex",
                        expression = expr,
                        result = "${res.formatted} (${res.polarForm})",
                        numericValue = res.complex.real,
                    )
                }
            }
            is EvalResult.Error -> {
                _scientific.update {
                    it.copy(
                        errorCode = res.code,
                        justEvaluated = false,
                    )
                }
            }
        }
    }

    private fun currentValueForMemory(): Double? {
        val s = settings.value
        val cur = _scientific.value
        if (cur.justEvaluated) return cur.lastNumericValue
        if (cur.expression.isNotBlank()) {
            val res = ScientificEngine.evaluate(
                expression = cur.expression,
                angleUnit = s.angleUnit,
                ans = cur.ansValue,
                customVars = customVarMap(),
                precision = s.precision,
                useGrouping = false,
            )
            if (res is EvalResult.Success) return res.value
        }
        return cur.ansValue
    }

    fun memoryClear() {
        viewModelScope.launch { settingsStore.setMemory(0.0, false) }
    }

    fun memoryStore() {
        val v = currentValueForMemory() ?: return
        viewModelScope.launch { settingsStore.setMemory(v, true) }
    }

    fun memoryAdd() {
        val v = currentValueForMemory() ?: return
        val updated = (if (settings.value.hasMemory) settings.value.memoryValue else 0.0) + v
        viewModelScope.launch { settingsStore.setMemory(updated, true) }
    }

    fun memorySubtract() {
        val v = currentValueForMemory() ?: return
        val updated = (if (settings.value.hasMemory) settings.value.memoryValue else 0.0) - v
        viewModelScope.launch { settingsStore.setMemory(updated, true) }
    }

    fun memoryRecall() {
        if (!settings.value.hasMemory) return
        val formatted = ScientificEngine.formatNumber(settings.value.memoryValue, settings.value.precision, false)
        appendToken(formatted)
    }

    // --- Programmer Calculator ---

    fun setProgrammerBase(base: NumberBase) {
        _programmer.update { state ->
            val buf = ProgrammerEngine.formatInBase(state.currentValue, base, state.wordSize, state.isSigned)
                .replace(" ", "")
            state.copy(activeBase = base, entryBuffer = buf, errorMessage = null)
        }
    }

    fun setWordSize(size: WordSize) {
        _programmer.update { state ->
            val masked = ProgrammerEngine.maskValue(state.currentValue, size, state.isSigned)
            val buf = ProgrammerEngine.formatInBase(masked, state.activeBase, size, state.isSigned)
                .replace(" ", "")
            state.copy(wordSize = size, currentValue = masked, entryBuffer = buf, errorMessage = null)
        }
    }

    fun toggleSigned() {
        _programmer.update { state ->
            val newSigned = !state.isSigned
            val masked = ProgrammerEngine.maskValue(state.currentValue, state.wordSize, newSigned)
            val buf = ProgrammerEngine.formatInBase(masked, state.activeBase, state.wordSize, newSigned)
                .replace(" ", "")
            state.copy(isSigned = newSigned, currentValue = masked, entryBuffer = buf)
        }
    }

    fun programmerInputDigit(digit: String) {
        _programmer.update { state ->
            val cleanPrev = if (state.justEvaluated || state.entryBuffer == "0") "" else state.entryBuffer
            val candidate = cleanPrev + digit
            val parsed = ProgrammerEngine.parseInBase(candidate, state.activeBase, state.wordSize, state.isSigned)
            if (parsed != null) {
                state.copy(
                    entryBuffer = candidate,
                    currentValue = parsed,
                    justEvaluated = false,
                    errorMessage = null,
                )
            } else {
                state
            }
        }
    }

    fun programmerBackspace() {
        _programmer.update { state ->
            val next = if (state.entryBuffer.length <= 1) "0" else state.entryBuffer.dropLast(1)
            val parsed = ProgrammerEngine.parseInBase(next, state.activeBase, state.wordSize, state.isSigned) ?: 0L
            state.copy(entryBuffer = next, currentValue = parsed, errorMessage = null)
        }
    }

    fun programmerClear() {
        _programmer.update { state ->
            state.copy(
                currentValue = 0L,
                entryBuffer = "0",
                pendingValue = null,
                pendingOp = BitwiseOp.NONE,
                justEvaluated = false,
                errorMessage = null,
            )
        }
    }

    fun programmerToggleBit(bitIndex: Int) {
        _programmer.update { state ->
            val updated = ProgrammerEngine.toggleBit(state.currentValue, bitIndex, state.wordSize, state.isSigned)
            val buf = ProgrammerEngine.formatInBase(updated, state.activeBase, state.wordSize, state.isSigned)
                .replace(" ", "")
            state.copy(currentValue = updated, entryBuffer = buf, justEvaluated = false, errorMessage = null)
        }
    }

    fun programmerNot() {
        _programmer.update { state ->
            val updated = ProgrammerEngine.maskValue(state.currentValue.inv(), state.wordSize, state.isSigned)
            val buf = ProgrammerEngine.formatInBase(updated, state.activeBase, state.wordSize, state.isSigned)
                .replace(" ", "")
            state.copy(currentValue = updated, entryBuffer = buf, justEvaluated = true, errorMessage = null)
        }
    }

    fun programmerNegate() {
        _programmer.update { state ->
            val updated = ProgrammerEngine.maskValue(-state.currentValue, state.wordSize, state.isSigned)
            val buf = ProgrammerEngine.formatInBase(updated, state.activeBase, state.wordSize, state.isSigned)
                .replace(" ", "")
            state.copy(currentValue = updated, entryBuffer = buf, justEvaluated = true, errorMessage = null)
        }
    }

    fun programmerRotate(left: Boolean) {
        _programmer.update { state ->
            val updated = if (left) {
                ProgrammerEngine.rotateLeft(state.currentValue, state.wordSize, state.isSigned)
            } else {
                ProgrammerEngine.rotateRight(state.currentValue, state.wordSize, state.isSigned)
            }
            val buf = ProgrammerEngine.formatInBase(updated, state.activeBase, state.wordSize, state.isSigned)
                .replace(" ", "")
            state.copy(currentValue = updated, entryBuffer = buf, justEvaluated = true, errorMessage = null)
        }
    }

    fun programmerApplyOp(op: BitwiseOp) {
        _programmer.update { state ->
            if (state.pendingValue != null && state.pendingOp != BitwiseOp.NONE && !state.justEvaluated) {
                val res = ProgrammerEngine.applyBinaryOp(
                    state.pendingValue, state.currentValue, state.pendingOp, state.wordSize, state.isSigned
                )
                res.fold(
                    onSuccess = { computed ->
                        val buf = ProgrammerEngine.formatInBase(computed, state.activeBase, state.wordSize, state.isSigned)
                            .replace(" ", "")
                        state.copy(
                            currentValue = computed,
                            entryBuffer = buf,
                            pendingValue = computed,
                            pendingOp = op,
                            justEvaluated = true,
                            errorMessage = null,
                        )
                    },
                    onFailure = { err ->
                        state.copy(errorMessage = err.message ?: "Error")
                    }
                )
            } else {
                state.copy(
                    pendingValue = state.currentValue,
                    pendingOp = op,
                    justEvaluated = true,
                    errorMessage = null,
                )
            }
        }
    }

    fun programmerEquals() {
        val state = _programmer.value
        val left = state.pendingValue ?: return
        if (state.pendingOp == BitwiseOp.NONE) return
        val res = ProgrammerEngine.applyBinaryOp(left, state.currentValue, state.pendingOp, state.wordSize, state.isSigned)
        res.fold(
            onSuccess = { computed ->
                val buf = ProgrammerEngine.formatInBase(computed, state.activeBase, state.wordSize, state.isSigned)
                    .replace(" ", "")
                val leftStr = ProgrammerEngine.formatInBase(left, state.activeBase, state.wordSize, state.isSigned)
                val rightStr = ProgrammerEngine.formatInBase(state.currentValue, state.activeBase, state.wordSize, state.isSigned)
                val resStr = ProgrammerEngine.formatInBase(computed, state.activeBase, state.wordSize, state.isSigned)
                _programmer.update {
                    it.copy(
                        currentValue = computed,
                        entryBuffer = buf,
                        pendingValue = null,
                        pendingOp = BitwiseOp.NONE,
                        justEvaluated = true,
                        errorMessage = null,
                    )
                }
                viewModelScope.launch {
                    repository.saveCalculation(
                        mode = "Programmer (${state.activeBase.label})",
                        expression = "$leftStr ${state.pendingOp.symbol} $rightStr",
                        result = resStr,
                        numericValue = computed.toDouble(),
                    )
                }
            },
            onFailure = { err ->
                _programmer.update { it.copy(errorMessage = err.message ?: "Arithmetic Error") }
            }
        )
    }

    // --- Persistence helpers ---

    fun recordModuleCalculation(mode: String, expression: String, result: String, numeric: Double? = null) {
        viewModelScope.launch {
            repository.saveCalculation(mode, expression, result, numeric)
        }
    }

    fun togglePin(item: CalculationHistoryEntity) {
        viewModelScope.launch { repository.togglePin(item.id, item.isPinned) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearUnpinnedHistory() {
        viewModelScope.launch { repository.clearUnpinnedHistory() }
    }

    fun saveVariable(name: String, value: Double, note: String) {
        viewModelScope.launch { repository.saveVariable(name, value, note) }
    }

    fun deleteVariable(name: String) {
        viewModelScope.launch { repository.deleteVariable(name) }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { settingsStore.setLanguage(lang) }
    }

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch { settingsStore.setTheme(theme) }
    }

    fun setNavigationLayout(mode: NavigationLayoutMode) {
        viewModelScope.launch { settingsStore.setNavigationLayout(mode) }
    }

    fun setKeypadLayout(style: KeypadLayoutStyle) {
        viewModelScope.launch { settingsStore.setKeypadLayout(style) }
    }

    fun setHandedness(handedness: OperatorHandedness) {
        viewModelScope.launch { settingsStore.setHandedness(handedness) }
    }

    fun setNumberFormat(style: NumberFormatStyle) {
        viewModelScope.launch { settingsStore.setNumberFormat(style) }
    }

    fun setPrecision(precision: Int) {
        viewModelScope.launch { settingsStore.setPrecision(precision) }
    }

    fun setUseGrouping(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setUseGrouping(enabled) }
    }

    fun setHaptic(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setHapticEnabled(enabled) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { settingsStore.setOnboardingCompleted(true) }
    }

    fun replayOnboarding() {
        viewModelScope.launch { settingsStore.setOnboardingCompleted(false) }
    }
}
