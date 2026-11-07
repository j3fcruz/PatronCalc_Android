package com.patronhubdevs.patroncalc.widget

import android.content.Context
import com.patronhubdevs.patroncalc.engine.EngineeringConverter
import com.patronhubdevs.patroncalc.engine.Engineering
import com.patronhubdevs.patroncalc.engine.Programmer
import com.patronhubdevs.patroncalc.engine.ProgrammerCalculator
import com.patronhubdevs.patroncalc.engine.StandardCalculator

/**
 * Widget calculator state (Standard/Scientific, Programmer, Engineering), persisted in app-private SharedPreferences
 * so it survives process death. All widget instances share one state; it is independent of the in-app history.
 */
internal class WidgetState(
    val calc: StandardCalculator,
    val prg: ProgrammerCalculator,
    val eng: EngineeringConverter,
    var scientific: Boolean,
    var mode: String,
) {

    fun apply(key: String) {
        when (key) {
            WidgetKeys.MODE_STD -> mode = MODE_STD
            WidgetKeys.MODE_PRG -> mode = MODE_PRG
            WidgetKeys.MODE_ENG -> mode = MODE_ENG
            WidgetKeys.KEY_SCI -> if (mode == MODE_STD) scientific = !scientific
            else -> when (mode) {
                MODE_PRG -> prg.press(key)
                MODE_ENG -> eng.press(key)
                else -> if (key in WidgetKeys.SCI_KEYS) calc.scientific(key) else calc.press(key)
            }
        }
    }

    fun save(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("mode", mode)
            .putBoolean("scientific", scientific)
            .putString("expression", calc.expression)
            .putString("detail", calc.detail)
            .putBoolean("just_evaluated", calc.justEvaluated)
            .putBoolean("error", calc.error)
            .putString("angle_mode", calc.angleMode)
            .putString("prg_base", prg.base)
            .putInt("prg_bits", prg.bits)
            .putString("prg_value", prg.value.toString())
            .putString("prg_input", prg.input)
            .putString("prg_pending", prg.pending ?: "")
            .putString("prg_operand", prg.operand?.toString() ?: "")
            .putString("prg_detail", prg.detail)
            .putInt("eng_category", eng.category)
            .putInt("eng_from", eng.from)
            .putInt("eng_to", eng.to)
            .putString("eng_input", eng.input)
            .apply()
    }

    companion object {
        const val MODE_STD = "std"
        const val MODE_PRG = "prg"
        const val MODE_ENG = "eng"

        private const val PREFS = "patroncalc_widget"
        private val PENDING_OPS = setOf("AND", "OR", "XOR", "<<", ">>", "+", "-", "*", "/", "%")
        private val ENG_INPUT = Regex("""-?[0-9]*\.?[0-9]*(e-?[0-9]{0,3})?""")

        /** Loads and validates: a corrupted or older preference file never crashes the widget. */
        fun load(context: Context): WidgetState {
            val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

            val angle = p.getString("angle_mode", "DEG").takeIf { it == "DEG" || it == "RAD" } ?: "DEG"
            val calc = StandardCalculator(
                expression = (p.getString("expression", "") ?: "").take(StandardCalculator.MAX_EXPR),
                detail = p.getString("detail", "READY") ?: "READY",
                justEvaluated = p.getBoolean("just_evaluated", false),
                error = p.getBoolean("error", false),
                angleMode = angle,
            )

            val base = p.getString("prg_base", "DEC").takeIf { it in Programmer.BASES } ?: "DEC"
            val bits = p.getInt("prg_bits", 64).takeIf { it in Programmer.BITS } ?: 64
            val input = (p.getString("prg_input", "0") ?: "0").takeIf { it.isNotEmpty() && it.length <= 70 } ?: "0"
            val prg = ProgrammerCalculator(
                base = base,
                bits = bits,
                value = p.getString("prg_value", "0")?.toLongOrNull() ?: 0L,
                input = input,
                pending = p.getString("prg_pending", "")?.takeIf { it in PENDING_OPS },
                operand = p.getString("prg_operand", "")?.toLongOrNull(),
                detail = p.getString("prg_detail", "READY") ?: "READY",
            )

            val category = p.getInt("eng_category", 0).takeIf { it in Engineering.categories.indices } ?: 0
            val units = Engineering.categories[category].units.size
            val engInput = (p.getString("eng_input", "1") ?: "1").takeIf { it.isNotEmpty() && it.length <= 40 && ENG_INPUT.matches(it) } ?: "1"
            val eng = EngineeringConverter(
                category = category,
                from = p.getInt("eng_from", 0).takeIf { it in 0 until units } ?: 0,
                to = p.getInt("eng_to", 1).takeIf { it in 0 until units } ?: minOf(1, units - 1),
                input = engInput,
            )

            val mode = p.getString("mode", MODE_STD).takeIf { it == MODE_PRG || it == MODE_ENG } ?: MODE_STD
            return WidgetState(calc, prg, eng, p.getBoolean("scientific", false), mode)
        }
    }
}
