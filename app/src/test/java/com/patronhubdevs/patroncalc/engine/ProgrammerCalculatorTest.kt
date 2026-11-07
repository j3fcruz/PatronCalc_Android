package com.patronhubdevs.patroncalc.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgrammerCalculatorTest {
    private fun run(c: ProgrammerCalculator = ProgrammerCalculator(), vararg keys: String) = c.also { k -> keys.forEach { k.press(it) } }

    @Test fun decimalEntryAndDisplays() {
        val c = run(keys = arrayOf("2", "5", "5"))
        assertEquals("255", c.input)
        assertEquals("00000000000000FF", c.displays().getValue("HEX"))
    }

    @Test fun bitwiseAnd() {
        val c = run(keys = arrayOf("1", "2", "AND", "1", "0", "="))
        assertEquals("8", c.input)
        assertEquals(8L, c.value)
    }

    @Test fun hexDigitCIsADigitNotClear() {
        val c = ProgrammerCalculator(base = "HEX")
        run(c, "C", "A")
        assertEquals("CA", c.input)
        assertEquals(0xCAL, c.value)
        run(c, "CLR")
        assertEquals("0", c.input)
    }

    @Test fun digitsInvalidForBaseAreIgnored() {
        val c = ProgrammerCalculator(base = "BIN")
        run(c, "1", "2", "0", "1")
        assertEquals("101", c.input)
    }

    @Test fun baseCycleAndConversion() {
        val c = run(ProgrammerCalculator(bits = 16), "2", "5", "5")
        assertEquals("DEC", c.base)
        c.press("BASE")                       // DEC -> OCT
        assertEquals("OCT", c.base); assertEquals("377", c.input)
        c.press("BASE")                       // OCT -> BIN
        assertEquals("11111111", c.input)
        c.press("BASE")                       // BIN -> HEX
        assertEquals("HEX", c.base); assertEquals("FF", c.input)
        c.press("BASE")                       // HEX -> DEC
        assertEquals("255", c.input)
    }

    @Test fun bitsCycleWrapsAndMasks() {
        val c = ProgrammerCalculator(bits = 64)
        c.press("BITS"); assertEquals(8, c.bits)      // 64 wraps to 8
        c.press("BITS"); assertEquals(16, c.bits)
        val d = run(ProgrammerCalculator(bits = 16), "3", "0", "0", "0", "0")
        d.press("BITS")                                // 16 -> 32 keeps value
        assertEquals(30000L, d.value)
        d.changeBits(8)
        assertEquals(30000L and 0xFF, d.value)
    }

    @Test fun signAndNot() {
        val c = run(ProgrammerCalculator(bits = 8), "5", "±")
        assertEquals("-5", c.input)
        assertEquals(-5, Programmer.signed(c.value, 8))
        val n = run(ProgrammerCalculator(bits = 8), "0", "NOT")
        assertEquals(255L, n.value)
    }

    @Test fun shiftsAndErrors() {
        assertEquals(8L, run(ProgrammerCalculator(bits = 8), "1", "<<", "3", "=").value)
        val e = run(ProgrammerCalculator(), "5", "/", "0", "=")
        assertTrue(e.detail, e.detail.startsWith("ERROR"))
        val s = run(ProgrammerCalculator(bits = 8), "1", "<<", "9", "=")
        assertTrue(s.detail.startsWith("ERROR"))
    }

    @Test fun backspaceCeAndInputCap() {
        val c = run(keys = arrayOf("1", "2", "3", "⌫"))
        assertEquals("12", c.input); assertEquals(12L, c.value)
        c.press("CE"); assertEquals("0", c.input)
        val long = ProgrammerCalculator(base = "BIN")
        repeat(100) { long.press("1") }
        assertTrue(long.input.length <= 68)
    }

    @Test fun doubleZero() = assertEquals("100", run(keys = arrayOf("1", "00")).input)

    @Test fun parenthesesAreRejectedWithAMessage() {
        val c = run(keys = arrayOf("5", "("))
        assertEquals("PARENTHESES ARE NOT USED IN PROGRAMMER MODE", c.detail)
        assertEquals("5", c.input)
    }
}
