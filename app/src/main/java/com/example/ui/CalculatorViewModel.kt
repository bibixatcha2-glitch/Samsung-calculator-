package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.data.local.CalculatorDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.CalculatorRepository
import com.example.domain.math.ConversionCategory
import com.example.domain.math.ConversionUnit
import com.example.domain.math.GraphFunction
import com.example.domain.math.MathEngine
import com.example.domain.math.MathNoteLineResult
import com.example.domain.math.MathNotesEngine
import com.example.domain.math.UnitConverterEngine
import com.example.domain.math.VoiceMathParser
import com.example.domain.model.CalculatorMode
import com.example.domain.model.HistoryItem
import com.example.domain.model.MathNote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

data class CalculatorUiState(
    val mode: CalculatorMode = CalculatorMode.BASIC,
    val expression: String = "",
    val secondaryExpression: String = "",
    val displayResult: String = "0",
    val livePreview: String = "",
    val justEvaluated: Boolean = false,
    val isSecondActive: Boolean = false,
    val isRadians: Boolean = false,
    val memoryValue: Double = 0.0,
    val lastRepeatOp: String? = null,
    val lastRepeatOperand: Double? = null,
    val lastNumericValue: Double = 0.0,

    // Convert state
    val convertCategory: ConversionCategory = ConversionCategory.CURRENCY,
    val convertFromUnit: ConversionUnit = UnitConverterEngine.unitsFor(ConversionCategory.CURRENCY)[0],
    val convertToUnit: ConversionUnit = UnitConverterEngine.unitsFor(ConversionCategory.CURRENCY)[1],
    val convertInputText: String = "1",
    val convertOutputText: String = "12,850",
    val currencyRates: Map<String, Double> = UnitConverterEngine.defaultCurrencyRatesFromUsd,
    val currencyUpdatedAt: Long = 0L,
    val isRefreshingRates: Boolean = false,

    // Math Notes state
    val activeNoteId: Long = 0L,
    val noteTitle: String = "Yangi eslatma",
    val noteContent: String = "x = 12\ny = 3/4\nnatija = x * y + 5 =\nf(x) = x^2 - 4",
    val noteStrokesJson: String = "[]",
    val noteLineResults: List<MathNoteLineResult> = emptyList(),
    val noteGraphs: List<GraphFunction> = emptyList(),

    // Voice & Install Banner
    val lastVoiceResult: VoiceMathParser.VoiceResult? = null
)

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val database = Room.databaseBuilder(
        application,
        CalculatorDatabase::class.java,
        "samsung_calculator.db"
    ).build()

    private val preferencesManager = PreferencesManager(application)
    private val repository = CalculatorRepository(
        historyDao = database.historyDao(),
        mathNoteDao = database.mathNoteDao(),
        preferencesManager = preferencesManager
    )

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    val historyList: StateFlow<List<HistoryItem>> = repository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mathNotesList: StateFlow<List<MathNote>> = repository.mathNotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val installBannerDismissed: StateFlow<Boolean> = repository.installBannerDismissedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        viewModelScope.launch {
            repository.isRadiansFlow.collect { rad ->
                _uiState.update { it.copy(isRadians = rad) }
                recomputePreview()
                recomputeMathNotes()
            }
        }
        viewModelScope.launch {
            repository.memoryValueFlow.collect { mem ->
                _uiState.update { it.copy(memoryValue = mem) }
            }
        }
        recomputeConvert()
        recomputeMathNotes()
        refreshCurrencyRates(force = false)
    }

    fun selectMode(mode: CalculatorMode) {
        _uiState.update { it.copy(mode = mode) }
        if (mode == CalculatorMode.CONVERT) {
            refreshCurrencyRates(force = false)
        }
    }

    fun dismissInstallBanner() {
        viewModelScope.launch {
            repository.dismissInstallBanner()
        }
    }

    // --- Basic & Scientific Keypad Actions ---

    fun onDigitClick(digit: String) {
        _uiState.update { state ->
            val baseExpr = if (state.justEvaluated) "" else state.expression
            // Prevent multiple decimals in the same number segment
            if (digit == ".") {
                val currentSegment = extractTrailingNumberSegment(baseExpr)
                if (currentSegment.contains(".")) return@update state
                val toAppend = if (currentSegment.isEmpty()) "0." else "."
                val updated = baseExpr + toAppend
                return@update state.copy(
                    expression = updated,
                    secondaryExpression = if (state.justEvaluated) "" else state.secondaryExpression,
                    displayResult = updated,
                    justEvaluated = false
                )
            }

            val updated = if (baseExpr == "0" && digit != "00") digit else baseExpr + digit
            state.copy(
                expression = updated,
                secondaryExpression = if (state.justEvaluated) "" else state.secondaryExpression,
                displayResult = updated,
                justEvaluated = false
            )
        }
        recomputePreview()
    }

    fun onOperatorClick(op: String) {
        _uiState.update { state ->
            var baseExpr = if (state.justEvaluated) {
                formatRawNumber(state.lastNumericValue)
            } else {
                state.expression
            }

            if (baseExpr.isEmpty()) {
                if (op == "−" || op == "-") {
                    return@update state.copy(
                        expression = "−",
                        displayResult = "−",
                        justEvaluated = false
                    )
                }
                baseExpr = "0"
            }

            val lastChar = baseExpr.last()
            val updated = if (lastChar in charArrayOf('+', '−', '-', '×', '*', '÷', '/', '^')) {
                baseExpr.dropLast(1) + op
            } else {
                baseExpr + op
            }

            state.copy(
                expression = updated,
                secondaryExpression = if (state.justEvaluated) "" else state.secondaryExpression,
                displayResult = updated,
                justEvaluated = false
            )
        }
        recomputePreview()
    }

    fun onToggleSign() {
        _uiState.update { state ->
            if (state.justEvaluated) {
                val negated = -state.lastNumericValue
                val formatted = MathEngine.formatNumber(negated)
                val raw = formatRawNumber(negated)
                return@update state.copy(
                    expression = raw,
                    displayResult = formatted,
                    lastNumericValue = negated,
                    justEvaluated = false
                )
            }
            val expr = state.expression
            if (expr.isEmpty() || expr == "0") return@update state
            val updated = if (expr.startsWith("−")) {
                expr.drop(1)
            } else if (expr.startsWith("-")) {
                expr.drop(1)
            } else {
                val lastOpIdx = expr.indexOfLast { it in charArrayOf('+', '−', '×', '÷', '^', '(') }
                if (lastOpIdx == -1) {
                    "−$expr"
                } else {
                    val prefix = expr.substring(0, lastOpIdx + 1)
                    val tail = expr.substring(lastOpIdx + 1)
                    if (tail.startsWith("−")) {
                        prefix + tail.drop(1)
                    } else if (tail.isNotEmpty()) {
                        "$prefix(−$tail)"
                    } else {
                        expr
                    }
                }
            }
            state.copy(
                expression = updated,
                displayResult = updated.ifEmpty { "0" }
            )
        }
        recomputePreview()
    }

    fun onPercentClick() {
        _uiState.update { state ->
            val base = if (state.justEvaluated) formatRawNumber(state.lastNumericValue) else state.expression
            if (base.isEmpty()) return@update state
            val last = base.last()
            if (last in charArrayOf('+', '−', '×', '÷', '(', '%')) return@update state
            val updated = "$base%"
            state.copy(
                expression = updated,
                displayResult = updated,
                justEvaluated = false
            )
        }
        recomputePreview()
    }

    fun onBackspace() {
        _uiState.update { state ->
            if (state.justEvaluated) {
                return@update state.copy(
                    expression = "",
                    secondaryExpression = "",
                    displayResult = "0",
                    livePreview = "",
                    justEvaluated = false
                )
            }
            if (state.expression.isEmpty()) return@update state
            // Delete entire function token if at end (e.g. "sin(")
            val funcSuffixes = listOf(
                "asinh(", "acosh(", "atanh(", "sinh(", "cosh(", "tanh(",
                "asin(", "acos(", "atan(", "sin(", "cos(", "tan(",
                "log10(", "log2(", "sqrt(", "cbrt(", "ln("
            )
            val matchedFunc = funcSuffixes.firstOrNull { state.expression.endsWith(it) }
            val updated = if (matchedFunc != null) {
                state.expression.dropLast(matchedFunc.length)
            } else {
                state.expression.dropLast(1)
            }
            state.copy(
                expression = updated,
                displayResult = updated.ifEmpty { "0" }
            )
        }
        recomputePreview()
    }

    fun onClearEntryOrAll() {
        val state = _uiState.value
        if (state.justEvaluated || state.expression.isEmpty()) {
            onAllClear()
            return
        }
        // Clear only the current entered number segment ("C")
        val lastOpIdx = state.expression.indexOfLast { it in charArrayOf('+', '−', '×', '÷', '^', '(') }
        if (lastOpIdx == -1 || lastOpIdx == state.expression.lastIndex) {
            onAllClear()
        } else {
            val trimmed = state.expression.substring(0, lastOpIdx + 1)
            _uiState.update {
                it.copy(
                    expression = trimmed,
                    displayResult = trimmed
                )
            }
            recomputePreview()
        }
    }

    fun onAllClear() {
        _uiState.update {
            it.copy(
                expression = "",
                secondaryExpression = "",
                displayResult = "0",
                livePreview = "",
                justEvaluated = false,
                lastRepeatOp = null,
                lastRepeatOperand = null,
                lastNumericValue = 0.0
            )
        }
    }

    fun onEqualsClick() {
        val state = _uiState.value
        if (state.justEvaluated && state.lastRepeatOp != null && state.lastRepeatOperand != null) {
            // Repeat last operation ("Takrorlash")
            val repeatExpr = "${MathEngine.formatNumber(state.lastNumericValue)}${state.lastRepeatOp}${MathEngine.formatNumber(state.lastRepeatOperand)}"
            when (val res = MathEngine.evaluateRepeat(state.lastNumericValue, state.lastRepeatOp, state.lastRepeatOperand)) {
                is MathEngine.EvalResult.Success -> {
                    _uiState.update {
                        it.copy(
                            secondaryExpression = repeatExpr,
                            displayResult = res.formatted,
                            livePreview = "",
                            lastNumericValue = res.value,
                            justEvaluated = true
                        )
                    }
                    saveHistory(repeatExpr, res.formatted, state.mode)
                }
                is MathEngine.EvalResult.Error -> {
                    _uiState.update {
                        it.copy(displayResult = res.message, livePreview = "", justEvaluated = true)
                    }
                }
            }
            return
        }

        val expr = state.expression
        if (expr.isEmpty()) return

        // Capture trailing binary op + operand for repeat '='
        val repeatPair = extractTrailingBinaryOperation(expr, state.isRadians)

        when (val res = MathEngine.evaluate(expr, state.isRadians)) {
            is MathEngine.EvalResult.Success -> {
                _uiState.update {
                    it.copy(
                        secondaryExpression = expr,
                        displayResult = res.formatted,
                        livePreview = "",
                        expression = formatRawNumber(res.value),
                        lastNumericValue = res.value,
                        justEvaluated = true,
                        lastRepeatOp = repeatPair?.first,
                        lastRepeatOperand = repeatPair?.second
                    )
                }
                saveHistory(expr, res.formatted, state.mode)
            }
            is MathEngine.EvalResult.Error -> {
                _uiState.update {
                    it.copy(
                        secondaryExpression = expr,
                        displayResult = res.message,
                        livePreview = "",
                        justEvaluated = true,
                        lastRepeatOp = null,
                        lastRepeatOperand = null
                    )
                }
            }
        }
    }

    // --- Scientific Functions & Memory ---

    fun toggleSecondFunctions() {
        _uiState.update { it.copy(isSecondActive = !it.isSecondActive) }
    }

    fun toggleRadians() {
        val next = !_uiState.value.isRadians
        viewModelScope.launch { repository.setRadians(next) }
    }

    fun onScientificToken(token: String) {
        _uiState.update { state ->
            val base = if (state.justEvaluated) "" else state.expression
            val updated = base + token
            state.copy(
                expression = updated,
                secondaryExpression = if (state.justEvaluated) "" else state.secondaryExpression,
                displayResult = updated,
                justEvaluated = false
            )
        }
        recomputePreview()
    }

    fun onPostfixScientific(suffix: String) {
        _uiState.update { state ->
            val base = if (state.justEvaluated) {
                formatRawNumber(state.lastNumericValue)
            } else {
                state.expression
            }
            if (base.isEmpty()) return@update state
            val updated = "$base$suffix"
            state.copy(
                expression = updated,
                displayResult = updated,
                justEvaluated = false
            )
        }
        recomputePreview()
    }

    fun onReciprocalClick() {
        _uiState.update { state ->
            val base = if (state.justEvaluated) {
                formatRawNumber(state.lastNumericValue)
            } else {
                state.expression.ifEmpty { "1" }
            }
            val updated = "1÷($base)"
            state.copy(
                expression = updated,
                displayResult = updated,
                justEvaluated = false
            )
        }
        recomputePreview()
    }

    fun onMemoryClear() {
        viewModelScope.launch { repository.setMemoryValue(0.0) }
    }

    fun onMemoryAdd() {
        val current = currentValueForMemory() ?: return
        val next = _uiState.value.memoryValue + current
        viewModelScope.launch { repository.setMemoryValue(next) }
    }

    fun onMemorySubtract() {
        val current = currentValueForMemory() ?: return
        val next = _uiState.value.memoryValue - current
        viewModelScope.launch { repository.setMemoryValue(next) }
    }

    fun onMemoryRecall() {
        val memStr = formatRawNumber(_uiState.value.memoryValue)
        _uiState.update { state ->
            val base = if (state.justEvaluated) "" else state.expression
            val updated = base + memStr
            state.copy(
                expression = updated,
                displayResult = updated,
                justEvaluated = false
            )
        }
        recomputePreview()
    }

    private fun currentValueForMemory(): Double? {
        val state = _uiState.value
        if (state.justEvaluated) return state.lastNumericValue
        if (state.expression.isEmpty()) return 0.0
        return (MathEngine.evaluate(state.expression, state.isRadians) as? MathEngine.EvalResult.Success)?.value
    }

    // --- History Actions ---

    fun loadFromHistory(item: HistoryItem) {
        val raw = item.result.replace(",", "")
        val num = raw.toDoubleOrNull() ?: 0.0
        _uiState.update {
            it.copy(
                mode = if (item.mode == CalculatorMode.SCIENTIFIC) CalculatorMode.SCIENTIFIC else CalculatorMode.BASIC,
                expression = raw,
                secondaryExpression = item.expression,
                displayResult = item.result,
                livePreview = "",
                lastNumericValue = num,
                justEvaluated = true
            )
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    private fun saveHistory(expr: String, result: String, mode: CalculatorMode) {
        viewModelScope.launch {
            repository.addHistory(expr, result, mode)
        }
    }

    // --- Voice Calculation ---

    fun applyVoiceInput(spokenText: String): VoiceMathParser.VoiceResult {
        val parsed = VoiceMathParser.parseAndEvaluate(spokenText)
        _uiState.update { it.copy(lastVoiceResult = parsed) }
        if (parsed.numericValue != null) {
            _uiState.update {
                it.copy(
                    secondaryExpression = parsed.expression,
                    displayResult = parsed.resultText,
                    expression = formatRawNumber(parsed.numericValue),
                    lastNumericValue = parsed.numericValue,
                    justEvaluated = true
                )
            }
            saveHistory(parsed.expression, parsed.resultText, CalculatorMode.BASIC)
        }
        return parsed
    }

    // --- Convert Mode ---

    fun selectConvertCategory(category: ConversionCategory) {
        val units = UnitConverterEngine.unitsFor(category)
        _uiState.update {
            it.copy(
                convertCategory = category,
                convertFromUnit = units.first(),
                convertToUnit = units.getOrElse(1) { units.first() }
            )
        }
        recomputeConvert()
        if (category == ConversionCategory.CURRENCY) {
            refreshCurrencyRates(force = false)
        }
    }

    fun selectConvertFromUnit(unit: ConversionUnit) {
        _uiState.update { it.copy(convertFromUnit = unit) }
        recomputeConvert()
    }

    fun selectConvertToUnit(unit: ConversionUnit) {
        _uiState.update { it.copy(convertToUnit = unit) }
        recomputeConvert()
    }

    fun swapConvertUnits() {
        _uiState.update {
            it.copy(
                convertFromUnit = it.convertToUnit,
                convertToUnit = it.convertFromUnit
            )
        }
        recomputeConvert()
    }

    fun onConvertKey(key: String) {
        _uiState.update { state ->
            val current = state.convertInputText
            val next = when (key) {
                "AC" -> "0"
                "DEL" -> if (current.length <= 1) "0" else current.dropLast(1)
                "SIGN" -> if (current.startsWith("-")) current.drop(1) else if (current == "0") "0" else "-$current"
                "." -> if (current.contains(".")) current else "$current."
                else -> if (current == "0") key else (current + key).take(16)
            }
            state.copy(convertInputText = next)
        }
        recomputeConvert()
    }

    fun refreshCurrencyRates(force: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingRates = true) }
            val (rates, updatedAt) = repository.getCurrencyRates(forceRefresh = force)
            _uiState.update {
                it.copy(
                    currencyRates = rates,
                    currencyUpdatedAt = updatedAt,
                    isRefreshingRates = false
                )
            }
            recomputeConvert()
        }
    }

    private fun recomputeConvert() {
        val state = _uiState.value
        val inputVal = state.convertInputText.toDoubleOrNull() ?: 0.0
        val converted = UnitConverterEngine.convert(
            value = inputVal,
            category = state.convertCategory,
            from = state.convertFromUnit,
            to = state.convertToUnit,
            currencyRatesFromUsd = state.currencyRates
        )
        _uiState.update { it.copy(convertOutputText = MathEngine.formatNumber(converted)) }
    }

    // --- Math Notes Mode ---

    fun updateNoteTitle(title: String) {
        _uiState.update { it.copy(noteTitle = title) }
    }

    fun updateNoteContent(content: String) {
        _uiState.update { it.copy(noteContent = content) }
        recomputeMathNotes()
    }

    fun insertNoteSnippet(snippet: String) {
        _uiState.update { state ->
            val prefix = if (state.noteContent.isNotEmpty() && !state.noteContent.endsWith("\n")) {
                ""
            } else {
                ""
            }
            state.copy(noteContent = state.noteContent + prefix + snippet)
        }
        recomputeMathNotes()
    }

    fun updateNoteStrokesJson(strokesJson: String) {
        _uiState.update { it.copy(noteStrokesJson = strokesJson) }
    }

    fun saveCurrentMathNote() {
        val state = _uiState.value
        viewModelScope.launch {
            val savedId = repository.saveMathNote(
                MathNote(
                    id = state.activeNoteId,
                    title = state.noteTitle.ifBlank { "Matematik eslatma" },
                    content = state.noteContent,
                    strokesJson = state.noteStrokesJson
                )
            )
            if (state.activeNoteId == 0L) {
                _uiState.update { it.copy(activeNoteId = savedId) }
            }
        }
    }

    fun createNewMathNote() {
        _uiState.update {
            it.copy(
                activeNoteId = 0L,
                noteTitle = "Yangi eslatma",
                noteContent = "",
                noteStrokesJson = "[]"
            )
        }
        recomputeMathNotes()
    }

    fun loadMathNote(note: MathNote) {
        _uiState.update {
            it.copy(
                activeNoteId = note.id,
                noteTitle = note.title,
                noteContent = note.content,
                noteStrokesJson = note.strokesJson
            )
        }
        recomputeMathNotes()
    }

    fun deleteMathNote(id: Long) {
        viewModelScope.launch {
            repository.deleteMathNote(id)
            if (_uiState.value.activeNoteId == id) {
                createNewMathNote()
            }
        }
    }

    private fun recomputeMathNotes() {
        val state = _uiState.value
        val (lines, graphs) = MathNotesEngine.evaluateNotebook(state.noteContent, state.isRadians)
        _uiState.update {
            it.copy(
                noteLineResults = lines,
                noteGraphs = graphs
            )
        }
    }

    // --- Helpers ---

    private fun recomputePreview() {
        val state = _uiState.value
        if (state.justEvaluated || state.expression.isEmpty()) {
            _uiState.update { it.copy(livePreview = "") }
            return
        }
        val hasOperatorOrFunc = state.expression.any { it in charArrayOf('+', '−', '×', '÷', '^', '%', '!', '(') } ||
            state.expression.any { it.isLetter() }
        if (!hasOperatorOrFunc) {
            _uiState.update { it.copy(livePreview = "") }
            return
        }
        val res = MathEngine.evaluate(state.expression, state.isRadians)
        val preview = (res as? MathEngine.EvalResult.Success)?.formatted ?: ""
        _uiState.update { it.copy(livePreview = preview) }
    }

    private fun extractTrailingNumberSegment(expr: String): String {
        val idx = expr.indexOfLast { !it.isDigit() && it != '.' }
        return if (idx == -1) expr else expr.substring(idx + 1)
    }

    private fun extractTrailingBinaryOperation(expr: String, isRadians: Boolean): Pair<String, Double>? {
        val ops = charArrayOf('+', '−', '×', '÷', '^')
        // Find last top-level operator (not inside parentheses)
        var depth = 0
        var opIndex = -1
        for (i in expr.indices) {
            when (expr[i]) {
                '(' -> depth++
                ')' -> depth = (depth - 1).coerceAtLeast(0)
                in ops -> if (depth == 0 && i > 0) opIndex = i
            }
        }
        if (opIndex <= 0 || opIndex >= expr.lastIndex) return null
        val op = expr[opIndex].toString()
        val rightExpr = expr.substring(opIndex + 1)
        val eval = MathEngine.evaluate(rightExpr, isRadians)
        return if (eval is MathEngine.EvalResult.Success) {
            op to eval.value
        } else {
            null
        }
    }

    private fun formatRawNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "0"
        val clean = if (abs(value) < 1e-13) 0.0 else value
        return MathEngine.formatNumber(clean).replace(",", "")
    }
}
