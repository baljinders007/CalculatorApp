package com.example.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Calculator की पूरी स्थिति (UI state) एक जगह रखी जाती है।
 */
data class CalculatorState(
    val expression: String = "",
    val history: String = "",
    val preview: String = "",
    val isError: Boolean = false,
    val justEvaluated: Boolean = false
) {
    val displayText: String
        get() = when {
            isError -> "Error"
            expression.isEmpty() -> "0"
            else -> expression
        }
}

/**
 * Pure Kotlin Calculator Logic:
 * - BigDecimal से exact हिसाब (0.1 + 0.2 = 0.3, कोई floating-point गड़बड़ी नहीं)
 * - BODMAS / precedence का ध्यान (× और ÷ पहले, + और − बाद में)
 */
object CalculatorEngine {

    private val operators = setOf('+', '−', '×', '÷')
    private const val MAX_LENGTH = 28

    fun onDigit(state: CalculatorState, digit: String): CalculatorState {
        val base = if (state.isError || state.justEvaluated) {
            CalculatorState()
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
            CalculatorState()
        } else {
            state
        }

        if (base.expression.length >= MAX_LENGTH) return base

        val currentNumber = lastNumberSegment(base.expression)
        // एक ही संख्या में दो बार '.' नहीं आ सकता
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
            return if (op == '−') CalculatorState(expression = "−") else CalculatorState()
        }

        val expr = state.expression

        // खाली screen पर सिर्फ़ negative संख्या बनाने के लिए '−' allow है
        if (expr.isEmpty()) {
            return if (op == '−') state.copy(expression = "−", history = "") else state
        }

        // अकेले '−' को दूसरे operator से न बदलें
        if (expr == "−") return state

        if (expr.length >= MAX_LENGTH && expr.last() !in operators) return state

        val nextExpr = if (expr.last() in operators) {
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

    fun onPercent(state: CalculatorState): CalculatorState {
        if (state.isError || state.expression.isEmpty()) return state

        val segment = lastNumberSegment(state.expression)
        if (segment.isEmpty() || segment == "−" || segment == ".") return state

        val number = segment.replace('−', '-').toBigDecimalOrNull() ?: return state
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
        if (state.isError) return CalculatorState()
        if (state.expression.isEmpty()) return state

        val nextExpr = state.expression.dropLast(1)
        return withPreview(
            state.copy(
                expression = nextExpr,
                history = if (state.justEvaluated) "" else state.history,
                isError = false,
                justEvaluated = false
            )
        )
    }

    fun onClear(): CalculatorState = CalculatorState()

    fun onEquals(state: CalculatorState): CalculatorState {
        if (state.isError || state.expression.isEmpty()) return state
        if (state.expression.last() in operators || state.expression == "−") return state

        val result = evaluateExpression(state.expression)
            ?: return state.copy(history = "${state.expression} =", preview = "", isError = true, justEvaluated = true)

        return CalculatorState(
            expression = result,
            history = "${state.expression} =",
            preview = "",
            isError = false,
            justEvaluated = true
        )
    }

    private fun withPreview(state: CalculatorState): CalculatorState {
        val expr = state.expression
        if (expr.isEmpty() || expr.last() in operators || !hasBinaryOperator(expr)) {
            return state.copy(preview = "")
        }
        val result = evaluateExpression(expr)
        return state.copy(preview = result ?: "")
    }

    private fun hasBinaryOperator(expr: String): Boolean {
        for (i in expr.indices) {
            if (i > 0 && expr[i] in operators) return true
        }
        return false
    }

    private fun lastNumberSegment(expr: String): String {
        val lastOpIndex = expr.indexOfLast { it in operators }
        return if (lastOpIndex == -1) {
            expr
        } else {
            expr.substring(lastOpIndex + 1)
        }
    }

    /**
     * Recursive-descent parser:
     *   expression := term (('+' | '−') term)*
     *   term       := factor (('×' | '÷') factor)*
     *   factor     := '−'? number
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
            var left = parseFactor()
            while (pos < input.length && (input[pos] == '×' || input[pos] == '÷')) {
                val op = input[pos++]
                val right = parseFactor()
                left = if (op == '×') {
                    left.multiply(right)
                } else {
                    if (right.compareTo(BigDecimal.ZERO) == 0) {
                        throw ArithmeticException("Division by zero")
                    }
                    left.divide(right, 10, RoundingMode.HALF_UP)
                }
            }
            return left
        }

        private fun parseFactor(): BigDecimal {
            var negative = false
            if (pos < input.length && input[pos] == '−') {
                negative = true
                pos++
            }
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                pos++
            }
            if (start == pos) throw IllegalArgumentException("Expected number")
            val numStr = input.substring(start, pos)
            val value = BigDecimal(numStr)
            return if (negative) value.negate() else value
        }
    }
}
