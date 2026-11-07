package com.patronhubdevs.patroncalc.engine

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineeringConverterTest {
    private fun run(c: EngineeringConverter = EngineeringConverter(), vararg keys: String) = c.also { k -> keys.forEach { k.press(it) } }
    private fun eq(expected: String, actual: BigDecimal?) {
        assertNotNull(actual); assertTrue("expected $expected was $actual", BigDecimal(expected).compareTo(actual) == 0)
    }

    @Test fun defaultsConvertOneMetreToKilometres() {
        val c = EngineeringConverter()
        assertEquals("LENGTH • m → km", c.detail)
        eq("0.001", c.result.value)
    }

    @Test fun typingReplacesTheLeadingValue() {
        val c = run(EngineeringConverter(from = 6, to = 3), "C", "2", "5", ".", "4")   // in -> mm? idx: in=6, mm=3
        assertEquals("25.4", c.input)
        c.press("C"); c.press("1")
        eq("25.4", c.result.value)                                                       // 1 in = 25.4 mm
    }

    @Test fun exponentEntryAndSign() {
        val c = run(keys = arrayOf("C", "4", ".", "7", "EXP", "±", "6"))
        assertEquals("4.7e-6", c.input)
        c.press("±"); assertEquals("4.7e6", c.input)
        c.press("EXP"); assertEquals("4.7e6", c.input)                                   // only one exponent
    }

    @Test fun halfTypedExponentStillConverts() {
        val c = run(EngineeringConverter(from = 0, to = 0), "C", "5", "EXP")
        eq("5", c.result.value)
    }

    @Test fun exponentDigitsAreCapped() {
        val c = run(keys = arrayOf("C", "1", "EXP", "1", "2", "3", "4"))
        assertEquals("1e123", c.input)
    }

    @Test fun cyclingCategoryResetsUnits() {
        val c = EngineeringConverter(category = 0, from = 5, to = 7)
        c.press("CAT")
        assertEquals("Mass", c.categoryName); assertEquals(0, c.from); assertEquals(1, c.to)
        repeat(Engineering.categories.size - 1) { c.press("CAT") }
        assertEquals("Length", c.categoryName)                                           // wraps around
    }

    @Test fun cyclingUnitsWrapsAndSwapSwaps() {
        val c = EngineeringConverter()
        val n = Engineering.categories[0].units.size
        repeat(n) { c.press("FROM") }; assertEquals(0, c.from)
        repeat(n) { c.press("TO") }; assertEquals(1, c.to)
        c.press("SWAP"); assertEquals(1, c.from); assertEquals(0, c.to)
    }

    @Test fun belowAbsoluteZeroIsAnError() {
        val t = Engineering.categories.indexOfFirst { it.name == "Temperature" }
        val c = EngineeringConverter(category = t, from = 0, to = 1, input = "-1")       // -1 K
        assertNull(c.result.value); assertEquals("Below absolute zero", c.result.error)
    }

    @Test fun backspaceSignAndClear() {
        val c = run(keys = arrayOf("C", "1", "2", "⌫"))
        assertEquals("1", c.input)
        c.press("⌫"); assertEquals("0", c.input)
        run(c, "5", "±"); assertEquals("-5", c.input)
        c.press("C"); assertEquals("0", c.input)
    }

    @Test fun singleDecimalPoint() = assertEquals("1.5", run(keys = arrayOf("C", "1", ".", "5", ".")).input)

    @Test fun explicitUnitSelectionIsValidated() {
        val c = EngineeringConverter()
        c.selectFrom(5); c.selectTo(7)
        assertEquals(5, c.from); assertEquals(7, c.to)
        c.selectFrom(999); c.selectTo(-1)
        assertEquals(5, c.from); assertEquals(7, c.to)                // out of range is ignored
    }

    @Test fun previousCategoryWrapsAndResetsUnits() {
        val c = EngineeringConverter(category = 0, from = 4, to = 6)
        c.press("CATPREV")
        assertEquals(Engineering.categories.size - 1, c.category)                       // wraps to the last category
        assertEquals(0, c.from); assertEquals(1, c.to)
        c.press("CAT"); assertEquals(0, c.category)
        c.press("CATLABEL"); assertEquals(0, c.category)                                 // label key is a no-op
    }
}
