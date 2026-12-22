package com.example.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * History में सेव होने वाली एक गणना (expression + result)
 */
data class HistoryEntry(
    val expression: String,
    val result: String
)

/**
 * Calculator की पूरी स्थिति (UI state) एक जगह रखी जाती है।
 */
data class CalculatorState(
    val expression: String = "",
    val history: String = "",
    val preview: String = "",
    val isError: Boolean = false,
    val justEvaluated: Boolean = false,
    val historyList: List<HistoryEntry> = emptyList()
) {
    val displayText: String
        get() = when {
            isError -> "Error"
            expression.isEmpty() -> "0"
            else -> expression
        }
}

/**
 * Pure Kotlin Scientific Calculator Logic:
 * - BigDecimal से exact हिसाब (0.1 + 0.2 = 0.3)
 * - BODMAS / precedence का पूरा ध्यान
 * - Scientific features: (), √, x², ^, π, sin, cos, tan (degrees), log, ln, !
 * - History list support (नवीनतम 50 गणनाएं)
 */
object CalculatorEngine {

    private val basicOperators = setOf('+', '−', '×', '÷', '^')
    private val segmentDelimiters = setOf('+', '−', '×', '÷', '^', '(', ')', 'π', '!')
    private val functionTokens = listOf("sin(", "cos(", "tan(", "log(", "ln(", "√(")
    private const val MAX_LENGTH = 48
    private const val MAX_HISTORY_ITEMS = 50

    fun onDigit(state: CalculatorState, digit: String): CalculatorState {
        val base = if (state.isError || state.justEvaluated) {
            state.copy(expression = "", history = "", preview = "", isError = false, justEvaluated = false)
        } else {
            state
        }

        if (base.expression.length >= MAX_LENGTH) return base

        val currentNumber = lastNumberSegment(base.expression)
        // शुरुआत में बार-बार "00" न आए
        val nextExpr = if (currentNumber == "0" && digit != ".") {
            base.expression.dropLast(1) + digit
        } else {
            base.expression + digit
        }

        return withPreview(base.copy(expression = nextExpr, isError = false, justEvaluated = false))
    }

    fun onDecimal(state: CalculatorState): CalculatorState {
        val base = if (state.isError || state.justEvaluated) {
            state.copy(expression = "", history = "", preview = "", isError = false, justEvaluated = false)
        } else {
            state
        }

        if (base.expression.length >= MAX_LENGTH) return base

        val currentNumber = lastNumberSegment(base.expression)
        if (currentNumber.contains('.')) return base

        val nextExpr = if (currentNumber.isEmpty()) {
            base.expression + "0."
        } else {
            base.expression + "."
        }

        return withPreview(base.copy(expression = nextExpr, isError = false, justEvaluated = false))
    }

    fun onOperator(state: CalculatorState, op: Char): CalculatorState {
        if (state.isError) {
            return if (op == '−') {
                state.copy(expression = "−", history = "", preview = "", isError = false, justEvaluated = false)
            } else {
                state.copy(expression = "", history = "", preview = "", isError = false, justEvaluated = false)
            }
        }

        val expr = state.expression

        // खाली screen या '(' के बाद सिर्फ़ negative संख्या बनाने के लिए '−' allow है
        if (expr.isEmpty() || expr.last() == '(') {
            return if (op == '−') {
                state.copy(expression = expr + "−", history = "", preview = "", justEvaluated = false)
            } else {
                state
            }
        }

        // अकेले '−' को दूसरे operator से न बदलें
        if (expr == "−" || expr.endsWith("(−")) return state

        if (expr.length >= MAX_LENGTH && expr.last() !in basicOperators) return state

        val nextExpr = if (expr.last() in basicOperators) {
            expr.dropLast(1) + op
        } else {
            expr + op
        }

        return state.copy(
            expression = nextExpr,
            history = if (state.justEvaluated) "" else state.history,
            preview = "",
            isError = false,
            justEvaluated = false
        )
    }

    fun onConstantPi(state: CalculatorState): CalculatorState {
        val base = if (state.isError || state.justEvaluated) {
            state.copy(expression = "", history = "", preview = "", isError = false, justEvaluated = false)
        } else {
            state
        }
        if (base.expression.length >= MAX_LENGTH) return base
        return withPreview(base.copy(expression = base.expression + "π", isError = false, justEvaluated = false))
    }

    fun onFunction(state: CalculatorState, funcPrefix: String): CalculatorState {
        val base = if (state.isError || state.justEvaluated) {
            state.copy(expression = "", history = "", preview = "", isError = false, justEvaluated = false)
        } else {
            state
        }
        if (base.expression.length + funcPrefix.length > MAX_LENGTH) return base
        return base.copy(
            expression = base.expression + funcPrefix,
            history = if (state.justEvaluated) "" else base.history,
            preview = "",
            isError = false,
            justEvaluated = false
        )
    }

    fun onOpenParen(state: CalculatorState): CalculatorState {
        val base = if (state.isError || state.justEvaluated) {
            state.copy(expression = "", history = "", preview = "", isError = false, justEvaluated = false)
        } else {
            state
        }
        if (base.expression.length >= MAX_LENGTH) return base
        return base.copy(
            expression = base.expression + "(",
            history = if (state.justEvaluated) "" else base.history,
            preview = "",
            isError = false,
            justEvaluated = false
        )
    }

    fun onCloseParen(state: CalculatorState): CalculatorState {
        if (state.isError || state.expression.isEmpty()) return state
        val openCount = state.expression.count { it == '(' }
        val closeCount = state.expression.count { it == ')' }
        if (openCount <= closeCount) return state

        val last = state.expression.last()
        if (last == '(' || last in basicOperators) return state

        if (state.expression.length >= MAX_LENGTH) return state
        return withPreview(
            state.copy(
                expression = state.expression + ")",
                isError = false,
                justEvaluated = false
            )
        )
    }

    fun onSquare(state: CalculatorState): CalculatorState {
        if (state.isError || state.expression.isEmpty()) return state
        val last = state.expression.last()
        if (last == '(' || last in basicOperators || last == '.') return state
        if (state.expression.length + 2 > MAX_LENGTH) return state

        return withPreview(
            state.copy(
                expression = state.expression + "^2",
                history = if (state.justEvaluated) "" else state.history,
                isError = false,
                justEvaluated = false
            )
        )
    }

    fun onFactorial(state: CalculatorState): CalculatorState {
        if (state.isError || state.expression.isEmpty()) return state
        val last = state.expression.last()
        if (last == '(' || last in basicOperators || last == '.') return state
        if (state.expression.length >= MAX_LENGTH) return state

        return withPreview(
            state.copy(
                expression = state.expression + "!",
                history = if (state.justEvaluated) "" else state.history,
                isError = false,
                justEvaluated = false
            )
        )
    }

    fun onPercent(state: CalculatorState): CalculatorState {
        if (state.isError || state.expression.isEmpty()) return state

        val segment = lastNumberSegment(state.expression)
        if (segment.isEmpty() || segment == ".") return state

        val number = segment.toBigDecimalOrNull() ?: return state
        val divided = number.divide(BigDecimal(100), 10, RoundingMode.HALF_UP)
        val formatted = formatResult(divided)

        val prefix = state.expression.dropLast(segment.length)
        val nextExpr = prefix + formatted

        return withPreview(
            state.copy(
                expression = nextExpr,
                history = if (state.justEvaluated) "" else state.history,
                isError = false,
                justEvaluated = false
            )
        )
    }

    fun onBackspace(state: CalculatorState): CalculatorState {
        if (state.isError) {
            return state.copy(expression = "", history = "", preview = "", isError = false, justEvaluated = false)
        }
        if (state.expression.isEmpty()) return state

        // अगर अंत में sin(, cos(, √( आदि है तो पूरा token एक बार में हटाएं
        val matchedToken = functionTokens.firstOrNull { state.expression.endsWith(it) }
        val nextExpr = if (matchedToken != null) {
            state.expression.dropLast(matchedToken.length)
        } else {
            state.expression.dropLast(1)
        }

        return withPreview(
            state.copy(
                expression = nextExpr,
                history = if (state.justEvaluated) "" else state.history,
                isError = false,
                justEvaluated = false
            )
        )
    }

    fun onClear(state: CalculatorState): CalculatorState =
        CalculatorState(historyList = state.historyList)

    fun onClearHistory(state: CalculatorState): CalculatorState =
        state.copy(historyList = emptyList())

    fun onUseHistoryResult(state: CalculatorState, value: String): CalculatorState =
        state.copy(
            expression = value,
            history = "",
            preview = "",
            isError = false,
            justEvaluated = true
        )

    fun onEquals(state: CalculatorState): CalculatorState {
        if (state.isError || state.expression.isEmpty()) return state
        if (state.expression.last() in basicOperators || state.expression == "−") return state

        val normalizedExpr = autoCloseParens(state.expression)
        val result = evaluateExpression(normalizedExpr)
            ?: return state.copy(
                history = "$normalizedExpr =",
                preview = "",
                isError = true,
                justEvaluated = true
            )

        val updatedHistory = if (normalizedExpr != result) {
            (listOf(HistoryEntry(normalizedExpr, result)) + state.historyList)
                .take(MAX_HISTORY_ITEMS)
        } else {
            state.historyList
        }

        return CalculatorState(
            expression = result,
            history = "$normalizedExpr =",
            preview = "",
            isError = false,
            justEvaluated = true,
            historyList = updatedHistory
        )
    }

    private fun withPreview(state: CalculatorState): CalculatorState {
        val expr = state.expression
        if (expr.isEmpty() || expr.last() in basicOperators || expr.last() == '(') {
            return state.copy(preview = "")
        }
        if (!needsEvaluation(expr)) {
            return state.copy(preview = "")
        }
        val result = evaluateExpression(autoCloseParens(expr))
        return state.copy(preview = result ?: "")
    }

    private fun needsEvaluation(expr: String): Boolean {
        return expr.any { it in setOf('+', '×', '÷', '^', 'π', '!', '√', '(', ')') } ||
            expr.indexOf('−', startIndex = 1) != -1 ||
            expr.any { it.isLetter() }
    }

    private fun autoCloseParens(expr: String): String {
        val openCount = expr.count { it == '(' }
        val closeCount = expr.count { it == ')' }
        val missing = openCount - closeCount
        return if (missing > 0) expr + ")".repeat(missing) else expr
    }

    private fun lastNumberSegment(expr: String): String {
        val lastOpIndex = expr.indexOfLast { it in segmentDelimiters }
        return if (lastOpIndex == -1) expr else expr.substring(lastOpIndex + 1)
    }

    /**
     * Recursive-descent scientific expression parser:
     *   expression := term (('+' | '−') term)*
     *   term       := power (('×' | '÷' | implicit '*') power)*
     *   power      := unary ('^' power)?
     *   unary      := ('−' | '+') unary | postfix
     *   postfix    := primary ('!')*
     *   primary    := NUMBER | 'π' | '(' expr ')' | FUNC '(' expr ')'
     */
    internal fun evaluateExpression(raw: String): String? {
        return try {
            val parser = ExpressionParser(raw)
            val value = parser.parseExpression()
            if (!parser.isAtEnd()) return null
            formatResult(value)
        } catch (_: Exception) {
            null
        }
    }

    private fun formatResult(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val normalized = value.stripTrailingZeros()
        val plain = normalized.toPlainString()
        val result = if (plain.length > 14) {
            normalized.round(MathContext(10, RoundingMode.HALF_UP)).stripTrailingZeros().toString()
        } else {
            plain
        }
        return result.replace('-', '−')
    }

    private fun fromDouble(d: Double): BigDecimal {
        if (d.isNaN() || d.isInfinite()) throw ArithmeticException("Invalid math result")
        val cleaned = if (abs(d) < 1e-12) 0.0 else d
        return BigDecimal.valueOf(cleaned)
            .round(MathContext(12, RoundingMode.HALF_UP))
            .stripTrailingZeros()
    }

    private fun factorial(value: BigDecimal): BigDecimal {
        val stripped = value.stripTrailingZeros()
        if (stripped.scale() > 0) throw IllegalArgumentException("Factorial requires integer")
        val n = stripped.intValueExact()
        if (n < 0 || n > 100) throw IllegalArgumentException("Factorial out of range")
        var acc = BigDecimal.ONE
        for (i in 2..n) {
            acc = acc.multiply(BigDecimal.valueOf(i.toLong()))
        }
        return acc
    }

    private class ExpressionParser(private val input: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (pos < input.length && (input[pos] == '+' || input[pos] == '−')) {
                val op = input[pos++]
                val right = parseTerm()
                left = if (op == '+') left.add(right) else left.subtract(right)
            }
            return left
        }

        private fun parseTerm(): BigDecimal {
            var left = parsePower()
            while (pos < input.length) {
                val ch = input[pos]
                when {
                    ch == '×' -> {
                        pos++
                        left = left.multiply(parsePower())
                    }
                    ch == '÷' -> {
                        pos++
                        val right = parsePower()
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw ArithmeticException("Division by zero")
                        }
                        left = left.divide(right, 10, RoundingMode.HALF_UP)
                    }
                    // Implicit multiplication: जैसे 2π, 2(3+4), (2)(3), 2sin(30), 2√(9)
                    ch == '(' || ch == 'π' || ch == '√' || ch.isLetter() || ch.isDigit() || ch == '.' -> {
                        left = left.multiply(parsePower())
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parsePower(): BigDecimal {
            val base = parseUnary()
            return if (pos < input.length && input[pos] == '^') {
                pos++
                val exponent = parsePower()
                val strippedExp = exponent.stripTrailingZeros()
                if (strippedExp.scale() <= 0 &&
                    strippedExp.compareTo(BigDecimal.ZERO) >= 0 &&
                    strippedExp.compareTo(BigDecimal.valueOf(1000)) <= 0
                ) {
                    base.pow(strippedExp.intValueExact(), MathContext(15, RoundingMode.HALF_UP))
                } else {
                    fromDouble(base.toDouble().pow(exponent.toDouble()))
                }
            } else {
                base
            }
        }

        private fun parseUnary(): BigDecimal {
            if (pos < input.length) {
                when (input[pos]) {
                    '−' -> {
                        pos++
                        return parseUnary().negate()
                    }
                    '+' -> {
                        pos++
                        return parseUnary()
                    }
                }
            }
            return parsePostfix()
        }

        private fun parsePostfix(): BigDecimal {
            var value = parsePrimary()
            while (pos < input.length && input[pos] == '!') {
                pos++
                value = factorial(value)
            }
            return value
        }

        private fun parsePrimary(): BigDecimal {
            if (pos >= input.length) throw IllegalArgumentException("Unexpected end")
            val ch = input[pos]

            return when {
                ch == 'π' -> {
                    pos++
                    fromDouble(Math.PI)
                }
                ch == '(' -> {
                    pos++
                    val inner = parseExpression()
                    if (pos < input.length && input[pos] == ')') {
                        pos++
                    } else {
                        throw IllegalArgumentException("Missing closing parenthesis")
                    }
                    inner
                }
                ch == '√' -> {
                    pos++
                    val inner = if (pos < input.length && input[pos] == '(') {
                        parsePrimary()
                    } else {
                        parseUnary()
                    }
                    if (inner.compareTo(BigDecimal.ZERO) < 0) {
                        throw ArithmeticException("Square root of negative number")
                    }
                    fromDouble(sqrt(inner.toDouble()))
                }
                ch.isLetter() -> {
                    val start = pos
                    while (pos < input.length && input[pos].isLetter()) pos++
                    val funcName = input.substring(start, pos)
                    if (pos >= input.length || input[pos] != '(') {
                        throw IllegalArgumentException("Expected '(' after $funcName")
                    }
                    val arg = parsePrimary()
                    val d = arg.toDouble()
                    when (funcName) {
                        "sin" -> fromDouble(sin(Math.toRadians(d)))
                        "cos" -> fromDouble(cos(Math.toRadians(d)))
                        "tan" -> {
                            val cosVal = cos(Math.toRadians(d))
                            if (abs(cosVal) < 1e-12) throw ArithmeticException("Undefined tan")
                            fromDouble(tan(Math.toRadians(d)))
                        }
                        "log" -> {
                            if (d <= 0.0) throw ArithmeticException("log domain error")
                            fromDouble(log10(d))
                        }
                        "ln" -> {
                            if (d <= 0.0) throw ArithmeticException("ln domain error")
                            fromDouble(ln(d))
                        }
                        else -> throw IllegalArgumentException("Unknown function: $funcName")
                    }
                }
                ch.isDigit() || ch == '.' -> {
                    val start = pos
                    while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                        pos++
                    }
                    BigDecimal(input.substring(start, pos))
                }
                else -> throw IllegalArgumentException("Unexpected character: $ch")
            }
        }
    }
}
