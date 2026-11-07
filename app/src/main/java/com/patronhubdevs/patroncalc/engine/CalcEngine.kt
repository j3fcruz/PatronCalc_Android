package com.patronhubdevs.patroncalc.engine

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

class CalculatorError(message: String) : IllegalArgumentException(message)

/**
 * Restricted, BigDecimal-based expression engine (no eval, no reflection).
 * Port of PatronCalc desktop engine.py with identical limits:
 * 160 chars, 80-digit literals, nesting depth 24, integer exponents in [-1000, 1000],
 * 28 significant digits, exponent range +/-999.
 *
 * Grammar (Python-compatible precedence, so -2**2 == -4 and 2**-3 is legal):
 *   expr   := term (('+'|'-') term)*
 *   term   := factor (('*'|'/') factor)*
 *   factor := ('+'|'-') factor | power
 *   power  := atom ('**' factor)?
 *   atom   := number | name | name '(' expr ')' | '(' expr ')'
 */
object CalcEngine {
    private val MC = MathContext(28, RoundingMode.HALF_EVEN)
    private val WC = MathContext(45, RoundingMode.HALF_EVEN)
    private const val MAX_EXPR = 160
    private const val MAX_LITERAL = 80
    private const val MAX_DEPTH = 24
    private const val EMAX = 999

    val PI: BigDecimal = BigDecimal("3.1415926535897932384626433832795028841971693993751")
    val E: BigDecimal = BigDecimal("2.7182818284590452353602874713526624977572470936999")

    private val EPS = BigDecimal("1E-42")
    private val HALF = BigDecimal("0.5")
    private val OUT_OF_RANGE = "Invalid calculation or result out of range"

    // ---------------------------------------------------------------- tokens
    private sealed interface Tok {
        data class Num(val v: BigDecimal) : Tok
        data class Name(val s: String) : Tok
        data class Op(val s: String) : Tok
    }

    private fun tokenize(src: String): List<Tok> {
        val out = ArrayList<Tok>()
        var i = 0
        val n = src.length
        while (i < n) {
            val c = src[i]
            when {
                c == ' ' || c == '\t' -> i++
                c.isAsciiDigit() || (c == '.' && i + 1 < n && src[i + 1].isAsciiDigit()) -> {
                    val start = i
                    while (i < n && src[i].isAsciiDigit()) i++
                    if (i < n && src[i] == '.') { i++; while (i < n && src[i].isAsciiDigit()) i++ }
                    if (i < n && (src[i] == 'e' || src[i] == 'E')) {
                        var j = i + 1
                        if (j < n && (src[j] == '+' || src[j] == '-')) j++
                        if (j < n && src[j].isAsciiDigit()) {
                            while (j < n && src[j].isAsciiDigit()) j++
                            i = j
                        }
                    }
                    val lit = src.substring(start, i)
                    if (lit.length > MAX_LITERAL) throw CalculatorError("Number too long")
                    out += Tok.Num(try { BigDecimal(lit) } catch (e: NumberFormatException) {
                        throw CalculatorError("Incomplete expression")
                    })
                }
                c.isAsciiLetter() || c == '_' -> {
                    val start = i
                    while (i < n && (src[i].isAsciiLetter() || src[i].isAsciiDigit() || src[i] == '_')) i++
                    out += Tok.Name(src.substring(start, i))
                }
                c == '*' && i + 1 < n && src[i + 1] == '*' -> { out += Tok.Op("**"); i += 2 }
                c == '+' || c == '-' || c == '*' || c == '/' || c == '(' || c == ')' -> { out += Tok.Op(c.toString()); i++ }
                c == ',' -> throw CalculatorError("Unsupported function call")
                else -> throw CalculatorError("Unsupported expression")
            }
        }
        return out
    }

    private fun Char.isAsciiDigit() = this in '0'..'9'
    private fun Char.isAsciiLetter() = this in 'a'..'z' || this in 'A'..'Z'

    // ---------------------------------------------------------------- parser
    private class Parser(val toks: List<Tok>, val angleMode: String) {
        var pos = 0
        var depth = 0

        fun peekOp(): String? = (toks.getOrNull(pos) as? Tok.Op)?.s
        fun accept(op: String): Boolean = if (peekOp() == op) { pos++; true } else false

        fun parse(): BigDecimal {
            val v = expr()
            if (pos != toks.size) throw CalculatorError("Incomplete expression")
            return v
        }

        inline fun <T> nested(block: () -> T): T {
            if (++depth > MAX_DEPTH) throw CalculatorError("Expression too complex")
            try { return block() } finally { depth-- }
        }

        fun expr(): BigDecimal {
            var left = term()
            while (true) {
                left = when {
                    accept("+") -> chk(left.add(term(), MC))
                    accept("-") -> chk(left.subtract(term(), MC))
                    else -> return left
                }
            }
        }

        fun term(): BigDecimal {
            var left = factor()
            while (true) {
                left = when {
                    accept("*") -> chk(left.multiply(factor(), MC))
                    accept("/") -> {
                        val r = factor()
                        if (r.signum() == 0) throw CalculatorError("Cannot divide by zero")
                        chk(left.divide(r, MC))
                    }
                    else -> return left
                }
            }
        }

        fun factor(): BigDecimal = when {
            accept("-") -> nested { factor().negate() }
            accept("+") -> nested { factor() }
            else -> power()
        }

        fun power(): BigDecimal {
            val base = atom()
            if (!accept("**")) return base
            val exp = nested { factor() }
            return pow(base, exp)
        }

        fun atom(): BigDecimal {
            val t = toks.getOrNull(pos) ?: throw CalculatorError("Incomplete expression")
            pos++
            return when (t) {
                is Tok.Num -> t.v
                is Tok.Op -> if (t.s == "(") {
                    val v = nested { expr() }
                    if (!accept(")")) throw CalculatorError("Incomplete expression")
                    v
                } else throw CalculatorError("Incomplete expression")
                is Tok.Name -> if (peekOp() == "(") {
                    pos++
                    val arg = nested { expr() }
                    if (!accept(")")) throw CalculatorError("Incomplete expression")
                    chk(function(t.s, arg, angleMode))
                } else when (t.s) {
                    "pi" -> PI.round(MC)
                    "e" -> E.round(MC)
                    else -> throw CalculatorError("Unknown constant")
                }
            }
        }
    }

    // ------------------------------------------------------------ arithmetic
    private fun adjusted(x: BigDecimal): Int = x.precision() - x.scale() - 1

    private fun chk(x: BigDecimal): BigDecimal {
        if (x.signum() != 0 && Math.abs(adjusted(x)) > EMAX) throw CalculatorError(OUT_OF_RANGE)
        return x
    }

    private fun isIntegral(x: BigDecimal) = x.signum() == 0 || x.stripTrailingZeros().scale() <= 0

    private fun pow(left: BigDecimal, right: BigDecimal): BigDecimal {
        if (!isIntegral(right) || right.abs() > BigDecimal(1000))
            throw CalculatorError("Power exponent must be an integer from -1000 to 1000")
        val n = right.toInt()
        if (left.signum() != 0 && Math.abs(adjusted(left)).toLong() * Math.abs(n) > 900)
            throw CalculatorError("Power result too large")
        if (left.signum() == 0 && n < 0) throw CalculatorError("Cannot divide by zero")
        if (left.signum() == 0 && n == 0) throw CalculatorError(OUT_OF_RANGE)
        if (n == 0) return BigDecimal.ONE
        val p = left.pow(Math.abs(n), MC)
        return chk(if (n > 0) p else BigDecimal.ONE.divide(p, MC))
    }

    /** Square root of a non-negative value, 28 significant digits. */
    fun sqrt(v: BigDecimal): BigDecimal {
        if (v.signum() == 0) return BigDecimal.ZERO
        var g = BigDecimal.ONE.scaleByPowerOfTen(adjusted(v) / 2)
        repeat(300) {
            val next = g.add(v.divide(g, WC), WC).multiply(HALF, WC)
            val done = next.subtract(g).abs() <= next.scaleByPowerOfTen(-44)
            g = next
            if (done) return g.round(MC)
        }
        return g.round(MC)
    }

    /** atanh(y) = y + y^3/3 + y^5/5 + ... for |y| < 1. */
    private fun atanh(y: BigDecimal): BigDecimal {
        val y2 = y.multiply(y, WC)
        var term = y
        var sum = BigDecimal.ZERO
        var n = 1
        do {
            sum = sum.add(term.divide(BigDecimal(n), WC), WC)
            term = term.multiply(y2, WC)
            n += 2
        } while (term.abs() >= EPS)
        return sum
    }

    private val LN2: BigDecimal by lazy { atanh(BigDecimal.ONE.divide(BigDecimal(3), WC)).multiply(BigDecimal(2), WC) }
    private val LN10: BigDecimal by lazy { lnCore(BigDecimal.TEN) }

    /** ln for any positive value via halving into [0.75, 1.5] + atanh series. */
    private fun lnCore(x: BigDecimal): BigDecimal {
        var m = x
        var k = 0
        val hi = BigDecimal("1.5")
        val lo = BigDecimal("0.75")
        val two = BigDecimal(2)
        while (m > hi) { m = m.divide(two, WC); k++ }
        while (m < lo) { m = m.multiply(two, WC); k-- }
        val y = m.subtract(BigDecimal.ONE).divide(m.add(BigDecimal.ONE), WC)
        return atanh(y).multiply(two, WC).add(LN2.multiply(BigDecimal(k), WC), WC)
    }

    /** Reduces by decades first so huge/tiny inputs need only a few halvings. */
    private fun ln(x: BigDecimal): BigDecimal {
        val dec = adjusted(x)
        return if (dec == 0) lnCore(x)
        else lnCore(x.scaleByPowerOfTen(-dec)).add(LN10.multiply(BigDecimal(dec), WC), WC)
    }

    private fun function(name: String, v: BigDecimal, angleMode: String): BigDecimal = when (name) {
        "abs" -> v.abs()
        "sqrt" -> { if (v.signum() < 0) throw CalculatorError("Square root requires a nonnegative number"); sqrt(v) }
        "fact" -> {
            if (!isIntegral(v) || v.signum() < 0 || v > BigDecimal(200))
                throw CalculatorError("Factorial requires an integer from 0 to 200")
            var f = BigInteger.ONE
            for (i in 2..v.toInt()) f = f.multiply(BigInteger.valueOf(i.toLong()))
            BigDecimal(f).round(MC)
        }
        "inv" -> { if (v.signum() == 0) throw CalculatorError("Cannot divide by zero"); BigDecimal.ONE.divide(v, MC) }
        "ln" -> { if (v.signum() <= 0) throw CalculatorError("Logarithm requires positive input"); ln(v).round(MC) }
        "log" -> {
            if (v.signum() <= 0) throw CalculatorError("Logarithm requires positive input")
            val s = v.stripTrailingZeros()
            if (s.unscaledValue() == BigInteger.ONE) BigDecimal(-s.scale())   // exact powers of ten
            else ln(v).divide(LN10, WC).round(MC)
        }
        "sin", "cos", "tan" -> {
            if (v.abs() > BigDecimal("1E12")) throw CalculatorError("Trigonometric input too large")
            val radians = (if (angleMode == "RAD") v else v.multiply(PI, MC).divide(BigDecimal(180), MC)).toDouble()
            if (name == "tan" && Math.abs(Math.cos(radians)) < 1e-12) throw CalculatorError("Tangent undefined at this angle")
            var ans = when (name) { "sin" -> Math.sin(radians); "cos" -> Math.cos(radians); else -> Math.tan(radians) }
            if (!ans.isFinite()) throw CalculatorError("Result out of range")
            if (Math.abs(ans) < 1e-14) ans = 0.0
            BigDecimal(ans.toString())
        }
        else -> throw CalculatorError("Unsupported function")
    }

    // ---------------------------------------------------------------- public
    fun evaluate(expression: String, angleMode: String = "DEG"): BigDecimal {
        if (expression.isEmpty() || expression.length > MAX_EXPR) throw CalculatorError("Empty or oversized expression")
        if (angleMode != "DEG" && angleMode != "RAD") throw CalculatorError("Invalid angle mode")
        val toks = tokenize(expression)
        if (toks.isEmpty()) throw CalculatorError("Incomplete expression")
        try {
            return chk(Parser(toks, angleMode).parse().round(MC))
        } catch (e: ArithmeticException) {
            throw CalculatorError(OUT_OF_RANGE)
        } catch (e: NumberFormatException) {
            throw CalculatorError(OUT_OF_RANGE)
        }
    }

    fun formatNumber(number: BigDecimal): String {
        if (number.signum() == 0) return "0"
        val n = number.stripTrailingZeros()
        val adj = adjusted(n)
        if (adj > 16 || adj < -10) {
            val r = n.round(MathContext(13, RoundingMode.HALF_EVEN))
            val digits = r.unscaledValue().abs().toString().padEnd(13, '0').substring(0, 13)
            val exp = adjusted(r)
            val sign = if (r.signum() < 0) "-" else ""
            return "$sign${digits[0]}.${digits.substring(1)}e${if (exp >= 0) "+" else "-"}${Math.abs(exp)}"
        }
        return n.toPlainString()
    }
}
