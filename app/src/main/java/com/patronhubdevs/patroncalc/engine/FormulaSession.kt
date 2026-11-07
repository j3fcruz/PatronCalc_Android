package com.patronhubdevs.patroncalc.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

sealed interface FormulaResult {
    data class Value(val value: BigDecimal) : FormulaResult
    data class Missing(val symbols: List<String>) : FormulaResult
    data class Failed(val message: String) : FormulaResult
}

/**
 * State machine for the formula solver: pick a formula, pick the unknown, type the other values (each in a unit of
 * your choice). Keypad editing rules match [EngineeringConverter]. Pure Kotlin, shared by the app.
 */
class FormulaSession(index: Int = 0) {
    var formulaIndex: Int = 0
        private set
    var target: Int = 0
    var active: Int = 1
    var inputs: MutableList<String> = mutableListOf()
        private set
    var units: MutableList<Int> = mutableListOf()
        private set

    init { select(index) }

    val formula: Formula get() = Formulas.all[formulaIndex]

    fun select(index: Int) {
        if (index !in Formulas.all.indices) return
        formulaIndex = index
        val n = formula.vars.size
        inputs = MutableList(n) { "" }
        units = MutableList(n) { 0 }
        target = 0
        active = 1
    }

    fun selectTarget(index: Int) {
        if (index !in formula.vars.indices) return
        target = index
        if (active == target) active = formula.vars.indices.first { it != target }
    }

    fun selectActive(index: Int) { if (index in formula.vars.indices && index != target) active = index }

    fun selectUnit(variable: Int, unit: Int) {
        val q = formula.vars.getOrNull(variable)?.quantity ?: return
        if (unit in Engineering.quantity(q)!!.units.indices) units[variable] = unit
    }

    private fun unitOf(i: Int): EngUnit? =
        formula.vars[i].quantity?.let { Engineering.quantity(it)?.units?.getOrNull(units[i]) }

    fun unitSymbol(i: Int): String = unitOf(i)?.symbol ?: ""

    private fun parse(s: String): BigDecimal? {
        val t = s.replace(Regex("[eE][+-]?$"), "")
        if (t.isEmpty() || t == "-" || t == "." || t == "-.") return null
        return try { BigDecimal(t) } catch (e: NumberFormatException) { null }
    }

    val result: FormulaResult
        get() {
            val f = formula
            val missing = ArrayList<String>()
            val si = MutableList(f.vars.size) { BigDecimal.ZERO }
            for (i in f.vars.indices) {
                if (i == target) continue
                val value = parse(inputs[i])
                if (value == null) missing += f.vars[i].symbol
                else si[i] = try { unitOf(i)?.toBase(value) ?: value } catch (e: ArithmeticException) { return FormulaResult.Failed("Invalid value") }
            }
            if (missing.isNotEmpty()) return FormulaResult.Missing(missing)
            return try {
                val out = f.solve(target, si)
                FormulaResult.Value((unitOf(target)?.fromBase(out) ?: out).round(MathContext(28, RoundingMode.HALF_EVEN)))
            } catch (e: CalculatorError) {
                FormulaResult.Failed(e.message ?: "Error")
            } catch (e: ArithmeticException) {
                FormulaResult.Failed("Invalid calculation")
            }
        }

    /** Big display text: the solved value with its unit. */
    val headline: String
        get() = when (val r = result) {
            is FormulaResult.Value -> "${CalcEngine.formatNumber(r.value)} ${unitSymbol(target)}".trim()
            is FormulaResult.Missing -> "—"
            is FormulaResult.Failed -> "Error"
        }

    /** Small line under the headline: engineering notation, what is still missing, or the error. */
    val subline: String
        get() = when (val r = result) {
            is FormulaResult.Value -> "ENG  ${Engineering.engineeringNotation(r.value)} ${unitSymbol(target)}".trim()
            is FormulaResult.Missing -> "Enter: " + r.symbols.joinToString(", ")
            is FormulaResult.Failed -> r.message
        }

    val title: String get() = "${formula.name.uppercase()} • SOLVE FOR ${formula.vars[target].symbol}"

    /** Keypad editing of the active variable: digits . EXP ± ⌫ C. */
    fun press(key: String) {
        if (active == target) return
        val s = inputs[active]
        val hasExp = 'e' in s
        when {
            key == "C" -> inputs[active] = ""
            key == "⌫" -> inputs[active] = s.dropLast(1)
            key == "±" -> inputs[active] = if (hasExp) {
                val i = s.indexOf('e')
                val exp = s.substring(i + 1)
                s.substring(0, i + 1) + (if (exp.startsWith("-")) exp.drop(1) else "-$exp")
            } else if (s.startsWith("-")) s.drop(1) else "-$s"
            key == "." -> if (!hasExp && '.' !in s) inputs[active] = if (s.isEmpty() || s == "-") "${s}0." else "$s."
            key == "EXP" -> if (!hasExp && s.any { it.isDigit() }) inputs[active] = s + "e"
            key.length == 1 && key[0] in '0'..'9' -> {
                if (hasExp) {
                    val expDigits = s.substring(s.indexOf('e') + 1).trimStart('-', '+')
                    if (expDigits.length < 3) inputs[active] = s + key
                } else if (s.count { it.isDigit() } < 30) {
                    inputs[active] = when (s) { "0" -> key; "-0" -> "-$key"; else -> s + key }
                }
            }
        }
    }
}
