package com.patronhubdevs.patroncalc.engine

import java.math.BigDecimal
import java.math.MathContext

/**
 * Pure-Kotlin key-press state machine for the Standard + Scientific keypad (no Android, no Compose).
 * Used by the home-screen widget. Mirrors the rules in CalcViewModel so both behave identically.
 */
class StandardCalculator(
    var expression: String = "",
    var detail: String = "READY",
    var justEvaluated: Boolean = false,
    var error: Boolean = false,
    var angleMode: String = "DEG",
) {
    val display: String
        get() = if (error) "Error" else pretty(expression).ifEmpty { "0" }

    /** Standard keys: digits . ( ) + − × ÷ = C CE ⌫ ± % √ */
    fun press(key: String) {
        error = false
        try {
            when {
                key == "C" -> { expression = ""; detail = "READY"; justEvaluated = false }
                key == "CE" -> { expression = TRAILING_NUMBER.replace(expression, ""); justEvaluated = false }
                key == "⌫" -> { expression = expression.dropLast(1); justEvaluated = false }
                key == "=" -> equalsKey()
                key == "√" || key == "±" || key == "%" -> unaryKey(key)
                key == "+" || key == "−" || key == "×" || key == "÷" -> operatorKey(key)
                key == "(" || key == ")" -> parenKey(key)
                key == "." || (key.length == 1 && key[0] in '0'..'9') -> digitKey(key)
            }
        } catch (e: CalculatorError) {
            fail(e.message)
        }
        if (expression.length > MAX_EXPR) expression = expression.take(MAX_EXPR)
    }

    /** Scientific keys: DEG/RAD π e sin cos tan log ln x² xʸ n! 1/x */
    fun scientific(key: String) {
        error = false
        if (key == "DEG/RAD") {
            angleMode = if (angleMode == "DEG") "RAD" else "DEG"
            detail = "ANGLE MODE: $angleMode"
            return
        }
        if (justEvaluated && key in setOf("π", "e", "sin", "cos", "tan", "log", "ln")) expression = ""
        val needsMul = expression.isNotEmpty() && (expression.last().isDigit() || expression.last() == ')')
        when (key) {
            "π", "e" -> { if (needsMul) expression += "*"; expression += if (key == "π") "pi" else "e" }
            "sin", "cos", "tan", "log", "ln" -> { if (needsMul) expression += "*"; expression += "$key(" }
            "xʸ" -> if (expression.isNotEmpty() && expression.last() !in "+-*/(") expression += "**"
            "x²", "n!", "1/x" -> {
                if (expression.isEmpty()) return
                expression = when (key) { "x²" -> "($expression)**2"; "n!" -> "fact($expression)"; else -> "inv($expression)" }
            }
        }
        if (expression.length > MAX_EXPR) expression = expression.take(MAX_EXPR)
        justEvaluated = false
        detail = "SCIENTIFIC • $angleMode"
    }

    /** Shows [message] as an error and clears the entry. */
    fun fail(message: String?) {
        detail = (message ?: "Error").uppercase()
        expression = ""
        justEvaluated = false
        error = true
    }

    /** Value of the current expression (0 when empty); throws [CalculatorError] if it cannot be evaluated. */
    fun currentValue(): BigDecimal =
        if (expression.isEmpty()) BigDecimal.ZERO else CalcEngine.evaluate(expression, angleMode)

    private fun equalsKey() {
        if (expression.isEmpty()) return
        val expr = expression
        val result = CalcEngine.formatNumber(CalcEngine.evaluate(expr, angleMode))
        detail = pretty(expr) + " ="
        expression = result
        justEvaluated = true
    }

    private fun unaryKey(key: String) {
        when (key) {
            "√" -> {
                val v = currentValue()
                if (v.signum() < 0) throw CalculatorError("Cannot take square root of negative number")
                expression = CalcEngine.formatNumber(CalcEngine.evaluate("sqrt(${CalcEngine.formatNumber(v)})"))
            }
            "±" -> if (expression.isNotEmpty()) {
                expression = CalcEngine.formatNumber(currentValue().negate())
            } else {
                expression = "-"          // start a negative number; the next digit must continue it
                justEvaluated = false
                return
            }
            else -> if (expression.isNotEmpty())
                expression = CalcEngine.formatNumber(currentValue().divide(BigDecimal(100), MathContext(28)))
        }
        justEvaluated = true
    }

    private fun operatorKey(key: String) {
        val op = when (key) { "−" -> "-"; "×" -> "*"; "÷" -> "/"; else -> key }
        justEvaluated = false
        if (expression.isNotEmpty() && expression.last() in "+-*/" && !expression.endsWith("**"))
            expression = expression.dropLast(1) + op
        else if (expression.isNotEmpty()) expression += op
        else if (op == "-") expression = "-"
    }

    private fun parenKey(key: String) {
        if (justEvaluated && key == "(") { expression = ""; justEvaluated = false }
        if (key == "(" && expression.isNotEmpty() && (expression.last().isDigit() || expression.last() == ')'))
            expression += "*"
        expression += key
    }

    private fun digitKey(key: String) {
        if (justEvaluated) { expression = ""; detail = "READY"; justEvaluated = false }
        if (expression.endsWith(")")) expression += "*"
        if (key == ".") {
            val fragment = expression.split(FRAGMENT_SPLIT).last()
            if ('.' in fragment || 'e' in fragment.lowercase()) return
            if (fragment.isEmpty()) expression += "0"
        }
        expression += key
    }

    companion object {
        const val MAX_EXPR = 160
        private val TRAILING_NUMBER = Regex("""(?<![\w.])\d+(?:\.\d*)?$""")
        private val FRAGMENT_SPLIT = Regex("""[+*/()\-]""")

        fun pretty(text: String) = text.replace('*', '×').replace('/', '÷').replace('-', '−')
    }
}
