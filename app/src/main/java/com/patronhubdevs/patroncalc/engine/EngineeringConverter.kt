package com.patronhubdevs.patroncalc.engine

import java.math.BigDecimal

/** Exactly one of [value] / [error] is set. */
data class ConversionResult(val value: BigDecimal?, val error: String?)

/**
 * Pure-Kotlin state machine for the unit converter (used by the home-screen widget).
 * Keys: digits . EXP ± ⌫ C, plus CAT / FROM / TO (cycle forward) and SWAP for surfaces without dropdowns.
 */
class EngineeringConverter(
    var category: Int = 0,
    var from: Int = 0,
    var to: Int = 1,
    var input: String = "1",
) {
    private val cat: EngCategory get() = Engineering.categories[category]

    val fromUnit: EngUnit get() = cat.units[from]
    val toUnit: EngUnit get() = cat.units[to]
    val categoryName: String get() = cat.name
    val detail: String get() = "${cat.name.uppercase()} • ${fromUnit.symbol} → ${toUnit.symbol}"

    val result: ConversionResult
        get() = try {
            ConversionResult(Engineering.convert(number(), category, from, to), null)
        } catch (e: CalculatorError) {
            ConversionResult(null, e.message ?: "Error")
        }

    private fun number(): BigDecimal {
        val s = input.replace(Regex("[eE][+-]?$"), "")          // tolerate a half-typed exponent
        if (s.isEmpty() || s == "-" || s == "." || s == "-.") return BigDecimal.ZERO
        return try { BigDecimal(s) } catch (e: NumberFormatException) { BigDecimal.ZERO }
    }

    fun selectCategory(index: Int) {
        if (index !in Engineering.categories.indices) return
        category = index
        from = 0
        to = minOf(1, Engineering.categories[index].units.size - 1)
    }

    fun selectFrom(index: Int) { if (index in cat.units.indices) from = index }

    fun selectTo(index: Int) { if (index in cat.units.indices) to = index }

    fun press(key: String) {
        val s = input
        val hasExp = 'e' in s
        when {
            key == "CAT" -> selectCategory((category + 1) % Engineering.categories.size)
            key == "CATPREV" -> selectCategory((category - 1).mod(Engineering.categories.size))
            key == "FROM" -> from = (from + 1) % cat.units.size
            key == "TO" -> to = (to + 1) % cat.units.size
            key == "SWAP" -> { val f = from; from = to; to = f }
            key == "C" -> input = "0"
            key == "⌫" -> input = s.dropLast(1).let { if (it.isEmpty() || it == "-") "0" else it }
            key == "±" -> input = if (hasExp) {
                val i = s.indexOf('e')
                val exp = s.substring(i + 1)
                s.substring(0, i + 1) + (if (exp.startsWith("-")) exp.drop(1) else "-$exp")
            } else if (s.startsWith("-")) s.drop(1) else "-$s"
            key == "." -> if (!hasExp && '.' !in s) input = "$s."
            key == "EXP" -> if (!hasExp) input = s + "e"
            key.length == 1 && key[0] in '0'..'9' -> {
                if (hasExp) {
                    val expDigits = s.substring(s.indexOf('e') + 1).trimStart('-', '+')
                    if (expDigits.length < 3) input = s + key
                } else if (s.count { it.isDigit() } < 30) {
                    input = when (s) { "0" -> key; "-0" -> "-$key"; else -> s + key }
                }
            }
        }
    }
}
