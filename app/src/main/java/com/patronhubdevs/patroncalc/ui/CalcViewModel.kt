package com.patronhubdevs.patroncalc.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.patronhubdevs.patroncalc.data.SavedState
import com.patronhubdevs.patroncalc.data.SettingsStore
import com.patronhubdevs.patroncalc.engine.CalcEngine
import com.patronhubdevs.patroncalc.engine.CalculatorError
import com.patronhubdevs.patroncalc.engine.ConversionResult
import com.patronhubdevs.patroncalc.engine.EngineeringConverter
import com.patronhubdevs.patroncalc.engine.FormulaResult
import com.patronhubdevs.patroncalc.engine.FormulaSession
import com.patronhubdevs.patroncalc.engine.Formula
import com.patronhubdevs.patroncalc.engine.Formulas
import com.patronhubdevs.patroncalc.engine.Engineering
import com.patronhubdevs.patroncalc.engine.PhysConstant
import com.patronhubdevs.patroncalc.engine.Programmer
import com.patronhubdevs.patroncalc.engine.ProgrammerCalculator
import com.patronhubdevs.patroncalc.engine.StandardCalculator
import java.math.BigDecimal

private const val MAX_HISTORY = 100
private const val MAX_EXPR = StandardCalculator.MAX_EXPR
private val MODES = setOf("standard", "scientific", "programmer", "engineering")

fun pretty(text: String) = StandardCalculator.pretty(text)

/**
 * UI state holder. All key-press logic lives in the pure, unit-tested engine classes ([StandardCalculator],
 * [ProgrammerCalculator], [EngineeringConverter]), which the home-screen widget shares, so the app and widget
 * cannot drift apart. Those classes are plain objects, so Compose observes them through the [rev] counter:
 * every mutating function ends with [changed], and every derived property reads [rev] first.
 */
class CalcViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)

    private val std = StandardCalculator()
    private val prg = ProgrammerCalculator()
    private val eng = EngineeringConverter()
    private val fs = FormulaSession()

    private var rev by mutableStateOf(0)
    private fun changed() { rev++ }

    @Suppress("UNUSED_EXPRESSION")
    private inline fun <T> observed(block: () -> T): T { rev; return block() }

    // ---- state that is plain Compose state (not owned by an engine class)
    var memory by mutableStateOf(BigDecimal.ZERO); private set
    val entries = mutableStateListOf<Pair<String, String>>()
    var historyOpen by mutableStateOf(false); private set

    var mode by mutableStateOf("standard"); private set
    var theme by mutableStateOf(Themes.DEFAULT); private set
    var keepScreenOn by mutableStateOf(false); private set
    var startupMode by mutableStateOf("last"); private set
    var engTab by mutableStateOf("convert"); private set

    // ---- views onto the engine objects
    val angleMode: String get() = observed { std.angleMode }
    val progBase: String get() = observed { prg.base }
    val progBits: Int get() = observed { prg.bits }
    val validDigits: String get() = observed { prg.validDigits }
    fun progDisplay(): Map<String, String> = observed { prg.displays() }

    val engCategory: Int get() = observed { eng.category }
    val engFrom: Int get() = observed { eng.from }
    val engTo: Int get() = observed { eng.to }
    val engInput: String get() = observed { eng.input }
    val engResult: ConversionResult get() = observed { eng.result }

    // formula solver
    val formulaDef: Formula get() = observed { fs.formula }
    val formulaTarget: Int get() = observed { fs.target }
    val formulaActive: Int get() = observed { fs.active }
    val formulaResult: FormulaResult get() = observed { fs.result }
    fun formulaInput(variable: Int): String = observed { fs.inputs[variable] }
    fun formulaUnit(variable: Int): Int = observed { fs.units[variable] }

    val displayText: String
        get() = observed {
            when (mode) {
                "programmer" -> prg.input
                "engineering" -> if (engTab == "formulas") fs.headline else eng.input
                else -> std.display
            }
        }

    /** Top line of the display. */
    val detailText: String
        get() = observed {
            when (mode) {
                "programmer" -> prg.detail
                "engineering" -> if (engTab == "formulas") fs.title else eng.detail
                else -> std.detail
            }
        }

    val memoryFlag: String
        get() = observed {
            when (mode) {
                "programmer" -> "${prg.bits}-BIT • ${prg.base} • TWO’S COMPLEMENT"
                "engineering" -> if (engTab == "formulas") fs.subline else eng.fromUnit.let { "${it.symbol} — ${it.name}" }
                else -> (if (memory.signum() != 0) "● MEMORY: ${CalcEngine.formatNumber(memory)}   •   " else "") +
                    (if (mode == "scientific") std.angleMode else "")
            }
        }

    init {
        store.load()?.let { s ->
            mode = s.mode.takeIf { it in MODES } ?: "standard"
            prg.changeBase(s.progBase.takeIf { it in Programmer.BASES } ?: "DEC")
            prg.changeBits(s.progBits.takeIf { it in Programmer.BITS } ?: 64)
            std.angleMode = s.angleMode.takeIf { it == "DEG" || it == "RAD" } ?: "DEG"
            theme = s.theme.takeIf { Themes.isValid(it) } ?: Themes.DEFAULT
            keepScreenOn = s.keepScreenOn
            startupMode = s.startupMode.takeIf { it == "last" || it in MODES } ?: "last"
            memory = runCatching { BigDecimal(s.memory) }.getOrDefault(BigDecimal.ZERO)
            eng.category = s.engCategory.takeIf { it in Engineering.categories.indices } ?: 0
            val unitCount = Engineering.categories[eng.category].units.size
            eng.from = s.engFrom.takeIf { it in 0 until unitCount } ?: 0
            eng.to = s.engTo.takeIf { it in 0 until unitCount } ?: minOf(1, unitCount - 1)
            fs.select(Formulas.indexOf(s.formulaId))
            entries.addAll(s.history.filter { it.first.length <= MAX_EXPR && it.second.length <= MAX_EXPR }.takeLast(MAX_HISTORY))
        }
        if (startupMode in MODES) mode = startupMode
    }

    // --------------------------------------------------------- persistence
    fun save() {
        store.save(
            SavedState(
                mode = mode, angleMode = std.angleMode, progBase = prg.base, progBits = prg.bits, theme = theme,
                keepScreenOn = keepScreenOn, startupMode = startupMode, memory = memory.toPlainString(),
                history = entries.takeLast(MAX_HISTORY).toList(),
                engCategory = eng.category, engFrom = eng.from, engTo = eng.to, formulaId = fs.formula.id,
            )
        )
    }

    // ------------------------------------------------------------ settings
    fun updateTheme(value: String) { if (Themes.isValid(value)) { theme = value; save() } }
    fun updateStartupMode(value: String) { if (value == "last" || value in MODES) { startupMode = value; save() } }
    fun updateKeepScreenOn(value: Boolean) { keepScreenOn = value; save() }

    fun selectMode(value: String) {
        if (value !in MODES) return
        mode = value
        std.error = false
        val label = value.uppercase() + " MODE"
        if (value == "programmer") prg.detail = label else std.detail = label
        save()
        changed()
    }

    fun toggleHistory() { historyOpen = !historyOpen }
    fun clearHistory() { entries.clear(); save() }

    fun recall(result: String) {
        if (mode == "programmer" || mode == "engineering") mode = "standard"     // history entries are expressions
        std.expression = result
        std.justEvaluated = true
        std.error = false
        std.detail = "RECALLED FROM HISTORY"
        historyOpen = false
        changed()
    }

    fun copyDisplay() {
        val text = when (mode) {
            "programmer" -> prg.input
            "engineering" ->
                if (engTab == "formulas") (fs.result as? FormulaResult.Value)?.let { CalcEngine.formatNumber(it.value) } ?: fs.headline
                else eng.result.value?.let { CalcEngine.formatNumber(it) } ?: eng.input
            else -> std.expression.ifEmpty { "0" }
        }
        val cm = getApplication<Application>().getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText("PatronCalc", text))
        if (mode == "programmer") prg.detail = "COPIED" else std.detail = "COPIED"
        changed()
    }

    // ------------------------------------------------- standard / scientific
    fun press(key: String) {
        val before = std.expression
        std.press(key)
        if (key == "=" && !std.error && before.isNotEmpty()) {          // a successful evaluation
            entries.add(before to std.expression)
            while (entries.size > MAX_HISTORY) entries.removeAt(0)
            save()
        }
        changed()
    }

    fun scientificPress(key: String) {
        std.scientific(key)
        if (key == "DEG/RAD") save()
        changed()
    }

    fun memoryPress(key: String) {
        std.error = false
        try {
            when (key) {
                "MC" -> memory = BigDecimal.ZERO
                "MR" -> { std.expression = CalcEngine.formatNumber(memory); std.justEvaluated = true }
                else -> {
                    val v = std.currentValue()
                    when (key) { "MS" -> memory = v; "M+" -> memory = memory.add(v); "M−" -> memory = memory.subtract(v) }
                }
            }
            save()
        } catch (e: CalculatorError) {
            std.fail(e.message)
        }
        changed()
    }

    /** Inserts a physical constant into the Scientific calculator's expression. */
    fun useConstant(constant: PhysConstant) {
        mode = "scientific"
        historyOpen = false
        std.error = false
        if (std.justEvaluated) { std.expression = ""; std.justEvaluated = false }
        val e = std.expression
        val needsMul = e.isNotEmpty() && (e.last().isDigit() || e.last() == ')')
        std.expression = (e + (if (needsMul) "*" else "") + constant.value).take(MAX_EXPR)
        std.detail = "INSERTED ${constant.symbol} = ${constant.value} ${constant.unit}"
        save()
        changed()
    }

    // ------------------------------------------------------------ programmer
    fun programmerSetBase(base: String) { prg.changeBase(base); save(); changed() }
    fun programmerSetBits(bits: Int) { prg.changeBits(bits); save(); changed() }

    fun programmerPress(key: String) {
        if (key == "COPY") copyDisplay() else prg.press(key)
        changed()
    }

    // ----------------------------------------------------------- engineering
    fun selectEngTab(tab: String) {
        if (tab == "convert" || tab == "formulas" || tab == "constants") { engTab = tab; changed() }
    }

    fun engSelectCategory(index: Int) { eng.selectCategory(index); save(); changed() }
    fun engSelectFrom(index: Int) { eng.selectFrom(index); save(); changed() }
    fun engSelectTo(index: Int) { eng.selectTo(index); save(); changed() }
    fun engSwap() { eng.press("SWAP"); save(); changed() }

    fun engPress(key: String) {
        if (key == "COPY") copyDisplay() else eng.press(key)
        changed()
    }

    fun formulaSelect(index: Int) { fs.select(index); save(); changed() }
    fun formulaSelectTarget(index: Int) { fs.selectTarget(index); changed() }
    fun formulaSelectActive(index: Int) { fs.selectActive(index); changed() }
    fun formulaSelectUnit(variable: Int, unit: Int) { fs.selectUnit(variable, unit); changed() }

    fun formulaPress(key: String) {
        if (key == "COPY") copyDisplay() else fs.press(key)
        changed()
    }

    // --------------------------------------------------- hardware keyboards
    fun onHardwareKey(keyCode: Int, event: KeyEvent): Boolean {
        if (historyOpen) return false
        val named = when (keyCode) {
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> "="
            KeyEvent.KEYCODE_ESCAPE -> "C"
            KeyEvent.KEYCODE_DEL -> "⌫"
            KeyEvent.KEYCODE_FORWARD_DEL -> "CE"
            else -> null
        }
        val ch = event.unicodeChar.takeIf { it != 0 }?.toChar()?.uppercaseChar()
        if (mode == "engineering") {
            val key = when {
                named == "C" || named == "CE" -> "C"
                named == "⌫" -> "⌫"
                ch == 'E' -> "EXP"
                ch != null && (ch in '0'..'9' || ch == '.') -> ch.toString()
                else -> return false
            }
            if (engTab == "formulas") formulaPress(key) else if (engTab == "convert") engPress(key) else return false
            return true
        }
        if (mode == "programmer") {
            val key = (if (named == "C") "CLR" else named) ?: ch?.takeIf { it in "0123456789ABCDEF+-*/%" }?.toString() ?: return false
            programmerPress(key); return true
        }
        if (named != null) { press(named); return true }
        if (ch == '^') { scientificPress("xʸ"); return true }
        if (ch != null && ch in "0123456789.+-*/()%") {
            press(when (ch) { '-' -> "−"; '*' -> "×"; '/' -> "÷"; else -> ch.toString() }); return true
        }
        return false
    }
}
