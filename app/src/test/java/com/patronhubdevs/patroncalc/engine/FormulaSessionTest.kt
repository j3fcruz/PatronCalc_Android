package com.patronhubdevs.patroncalc.engine

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormulaSessionTest {
    private fun unitIndex(quantity: String, symbol: String) =
        Engineering.quantity(quantity)!!.units.indexOfFirst { it.symbol == symbol }.also { assertTrue("$quantity $symbol", it >= 0) }
    private fun type(s: FormulaSession, text: String) = text.forEach { s.press(it.toString()) }
    private fun value(s: FormulaSession) = (s.result as FormulaResult.Value).value
    private fun near(expected: Double, actual: BigDecimal, rel: Double = 1e-12) =
        assertEquals(expected, actual.toDouble(), Math.abs(expected) * rel)

    @Test fun startsOnOhmsLawWaitingForInputs() {
        val s = FormulaSession()
        assertEquals("ohm", s.formula.id)
        assertTrue(s.result is FormulaResult.Missing)
        assertEquals("—", s.headline)
        assertEquals("Enter: I, R", s.subline)
        assertEquals("OHM’S LAW • SOLVE FOR V", s.title)
    }

    @Test fun solveVoltageFromCurrentAndResistance() {
        val s = FormulaSession()
        type(s, "2")                              // I = 2 A (active var starts on index 1)
        s.selectActive(2); type(s, "12")          // R = 12 Ω
        near(24.0, value(s))
        assertEquals("24 V", s.headline)
    }

    @Test fun inputUnitsAndResultUnitsAreConverted() {
        val s = FormulaSession()
        s.selectUnit(1, unitIndex("Current", "mA")); type(s, "2")            // 2 mA
        s.selectActive(2); s.selectUnit(2, unitIndex("Resistance", "kΩ")); type(s, "3")   // 3 kΩ
        near(6.0, value(s))                                                  // = 6 V
        s.selectUnit(0, unitIndex("Voltage", "mV"))                          // show the result in mV
        near(6000.0, value(s))
        assertEquals("6000 mV", s.headline)
    }

    @Test fun changingTheUnknownMovesTheActiveField() {
        val s = FormulaSession()
        s.selectTarget(1)                          // solve for I
        assertEquals(0, s.active)                  // active can't be the unknown; moves to the first other variable
        type(s, "12"); s.selectActive(2); type(s, "6")
        near(2.0, value(s))
        s.press("C")                               // clears R
        assertTrue(s.result is FormulaResult.Missing)
    }

    @Test fun cannotEditTheUnknown() {
        val s = FormulaSession()
        s.selectActive(0)                          // ignored: 0 is the target
        assertEquals(1, s.active)
        val before = s.inputs.toList()
        s.target = s.active; s.press("5")
        assertEquals(before, s.inputs.toList())
    }

    @Test fun exponentEntryAndSign() {
        val s = FormulaSession()
        type(s, "4.7"); s.press("EXP"); s.press("±"); s.press("6")
        assertEquals("4.7e-6", s.inputs[1])
        s.press("EXP"); assertEquals("4.7e-6", s.inputs[1])                   // single exponent only
        s.press("⌫"); assertEquals("4.7e-", s.inputs[1])
        s.press("⌫"); assertEquals("4.7e", s.inputs[1])
    }

    @Test fun decimalPointAndBackspace() {
        val s = FormulaSession()
        s.press("."); assertEquals("0.", s.inputs[1])
        s.press("5"); s.press("."); assertEquals("0.5", s.inputs[1])
        s.press("⌫"); s.press("⌫"); s.press("⌫"); assertEquals("", s.inputs[1])
    }

    @Test fun errorsAreShownNotThrown() {
        val s = FormulaSession(Formulas.indexOf("ohm"))
        s.selectTarget(2)                          // solve R = V / I
        s.selectActive(0); type(s, "12")           // V = 12
        s.selectActive(1); type(s, "0")            // I = 0
        assertTrue(s.result is FormulaResult.Failed)
        assertEquals("Error", s.headline)
        assertEquals("Cannot divide by zero", s.subline)
    }

    @Test fun temperatureUnitsGoThroughKelvin() {
        val s = FormulaSession(Formulas.indexOf("gas"))        // P V = n R T ; solve V
        s.selectTarget(1)
        s.selectActive(0); s.selectUnit(0, unitIndex("Pressure", "kPa")); type(s, "101.325")
        s.selectActive(2); type(s, "1")
        s.selectActive(3); s.selectUnit(3, unitIndex("Temperature", "°C")); type(s, "0")
        near(0.0224139, value(s), 1e-4)
        s.selectUnit(1, unitIndex("Volume", "L")); near(22.4139, value(s), 1e-4)
        // −300 °C is below absolute zero
        s.press("⌫"); type(s, "-300".replace("-", "")); s.press("±")
        assertTrue(s.result is FormulaResult.Failed)
    }

    @Test fun switchingFormulaResetsState() {
        val s = FormulaSession()
        type(s, "9"); s.select(Formulas.indexOf("beam"))
        assertEquals(5, s.inputs.size)
        assertTrue(s.inputs.all { it.isEmpty() })
        assertEquals(0, s.target); assertEquals(1, s.active)
        s.select(999)                                           // invalid index ignored
        assertEquals("beam", s.formula.id)
    }

    @Test fun dimensionlessVariableHasNoUnit() {
        val s = FormulaSession(Formulas.indexOf("reynolds"))
        s.selectActive(1); type(s, "1000")
        s.selectActive(2); type(s, "1")
        s.selectActive(3); type(s, "0.05")
        s.selectActive(4); type(s, "0.001")
        near(50000.0, value(s))
        assertEquals("", s.unitSymbol(0))
        assertEquals("50000", s.headline)
    }
}
