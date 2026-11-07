package com.patronhubdevs.patroncalc.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StandardCalculatorTest {
    private fun run(vararg keys: String): StandardCalculator = StandardCalculator().also { c ->
        keys.forEach { k -> if (k in SCI) c.scientific(k) else c.press(k) }
    }
    private val SCI = setOf("DEG/RAD", "π", "e", "sin", "cos", "tan", "log", "ln", "x²", "xʸ", "n!", "1/x")

    @Test fun precedence() = assertEquals("14", run("2", "+", "3", "×", "4", "=").display)
    @Test fun decimalExact() = assertEquals("0.3", run("0", ".", "1", "+", "0", ".", "2", "=").display)
    @Test fun divideByZero() {
        val c = run("7", "÷", "0", "=")
        assertTrue(c.error); assertEquals("Error", c.display); assertEquals("CANNOT DIVIDE BY ZERO", c.detail)
        c.press("5"); assertFalse(c.error); assertEquals("5", c.display)      // recovers on next key
    }
    @Test fun leadingDecimalGetsZero() = assertEquals("0.5", run(".", "5").display)
    @Test fun onlyOneDecimalPoint() = assertEquals("1.5", run("1", ".", "5", ".").display)
    @Test fun operatorReplacement() = assertEquals("6", run("2", "+", "×", "3", "=").display)
    @Test fun implicitMultiplyBeforeParen() = assertEquals("6", run("2", "(", "3", ")", "=").display)
    @Test fun backspaceAndClearEntry() {
        assertEquals("1", run("1", "2", "⌫").display)
        assertEquals("1+", run("1", "+", "2", "3", "CE").display)
        assertEquals("0", run("9", "C").display)
    }
    @Test fun signPercentRoot() {
        assertEquals("−5", run("5", "±").display)
        assertEquals("0.5", run("5", "0", "%").display)
        assertEquals("9", run("8", "1", "√").display)
        assertEquals("−", run("±").display)                                // empty + sign key starts a negative number
        assertEquals("−4", run("±", "4").display)
    }
    @Test fun digitAfterResultStartsFresh() = assertEquals("7", run("1", "+", "1", "=", "7").display)
    @Test fun resultCanBeContinued() = assertEquals("12", run("2", "+", "4", "=", "×", "2", "=").display)
    @Test fun exponentLiteralFromResultRoundTrips() {
        val c = StandardCalculator(expression = "1.5e+20", justEvaluated = true)
        c.press("+"); c.press("3"); c.press("=")
        assertEquals("1.500000000000e+20", c.display)   // >16 digits shown in scientific form, as on desktop
    }
    @Test fun lengthCap() {
        val c = StandardCalculator()
        repeat(300) { c.press("1") }
        assertEquals(160, c.expression.length)
    }

    @Test fun scientificBasics() {
        assertEquals(0.5, run("sin", "3", "0", ")", "=").display.toDouble(), 1e-12)
        assertEquals(120.0, run("5", "n!", "=").display.toDouble(), 0.0)
        assertEquals("25", run("5", "x²", "=").display)
        assertEquals("0.25", run("4", "1/x", "=").display)
        assertEquals("8", run("2", "xʸ", "3", "=").display)
        assertEquals("1000", run("1", "0", "xʸ", "3", "=").display)
    }
    @Test fun radiansMode() {
        val c = run("DEG/RAD", "sin", "π", "÷", "2", ")", "=")
        assertEquals("RAD", c.angleMode)
        assertEquals(1.0, c.display.toDouble(), 1e-12)
    }
    @Test fun constantsAndImplicitMultiply() {
        assertEquals("2*pi", StandardCalculator(expression = "2").also { it.scientific("π") }.expression)
        assertEquals("3", run("log", "1", "0", "0", "0", ")", "=").display)
    }
    @Test fun scientificKeysNeedOperand() = assertEquals("0", run("x²").display)

    @Test fun failAndCurrentValue() {
        val c = run("2", "+", "3")
        assertEquals(5.0, c.currentValue().toDouble(), 0.0)
        c.fail("Boom")
        assertTrue(c.error); assertEquals("BOOM", c.detail); assertEquals("", c.expression)
    }
}
