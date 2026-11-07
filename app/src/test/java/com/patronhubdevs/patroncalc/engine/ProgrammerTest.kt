package com.patronhubdevs.patroncalc.engine

import com.patronhubdevs.patroncalc.engine.Programmer.display
import com.patronhubdevs.patroncalc.engine.Programmer.operate
import com.patronhubdevs.patroncalc.engine.Programmer.parseValue
import com.patronhubdevs.patroncalc.engine.Programmer.signed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ProgrammerTest {
    private fun fails(block: () -> Unit) {
        try { block(); fail("expected ProgrammerError") } catch (_: ProgrammerError) {}
    }

    @Test fun bases() {
        assertEquals(mapOf("HEX" to "FF", "DEC" to "-1", "OCT" to "377", "BIN" to "11111111"), display(255, 8))
        assertTrue(display(10, 16)["BIN"]!!.endsWith("1010"))
        assertEquals("FFFFFFFFFFFFFFFF", display(-1L, 64)["HEX"])
        assertEquals("1777777777777777777777", display(-1L, 64)["OCT"])
    }

    @Test fun parse() {
        assertEquals(255L, parseValue("FF", "HEX", 8))
        assertEquals(10L, parseValue("1010", "BIN", 8))
        assertEquals(255L, parseValue("-1", "DEC", 8))
        assertEquals(-1L, parseValue("FFFFFFFFFFFFFFFF", "HEX", 64))
    }

    @Test fun bitwise() {
        assertEquals(8L, operate(12, "AND", 10, 8))
        assertEquals(14L, operate(12, "OR", 10, 8))
        assertEquals(6L, operate(12, "XOR", 10, 8))
        assertEquals(255L, operate(0, "NOT", bits = 8))
    }

    @Test fun shifts() {
        assertEquals(8L, operate(1, "<<", 3, 8))
        assertEquals(4L, operate(16, ">>", 2, 8))
        fails { operate(1, "<<", 8, 8) }
        assertEquals(1L, operate(Long.MIN_VALUE, ">>", 63, 64))   // logical shift
    }

    @Test fun bounds() {
        assertEquals(0L, operate(255, "+", 1, 8))
        assertEquals(255L, operate(0, "-", 1, 8))
        assertEquals(144L, operate(200, "*", 2, 8))
    }

    @Test fun errors() {
        fails { parseValue("2", "BIN") }
        fails { operate(1, "/", 0, 8) }
        fails { operate(1, "???", 1, 8) }
        fails { operate(1, "+", null, 8) }
    }

    @Test fun largeDivision() {
        assertEquals(Long.MIN_VALUE, signed(operate(Long.MIN_VALUE, "/", 1, 64), 64))
        assertEquals(-(Long.MIN_VALUE.toBigInteger().negate() / 3.toBigInteger()).toLong(), signed(operate(Long.MIN_VALUE, "/", 3, 64), 64))
    }

    @Test fun division() {
        assertEquals(-3L, signed(operate(-7, "/", 2, 8), 8))
        assertEquals(1L, signed(operate(-7, "%", 2, 8), 8))   // unsigned remainder, as in the desktop app
    }
}
