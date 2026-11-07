package com.patronhubdevs.patroncalc.engine

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CalcEngineTest {
    private fun ev(e: String, m: String = "DEG") = CalcEngine.evaluate(e, m)
    private fun eq(expected: String, actual: BigDecimal) =
        assertTrue("expected $expected but was $actual", BigDecimal(expected).compareTo(actual) == 0)
    private fun near(expected: Double, actual: BigDecimal, eps: Double = 1e-12) =
        assertEquals(expected, actual.toDouble(), eps)
    private fun rejects(e: String, m: String = "DEG") {
        try { CalcEngine.evaluate(e, m); fail("should reject: $e") } catch (_: CalculatorError) {}
    }

    // --- engine.py parity
    @Test fun precedence() = eq("14", ev("2+3*4"))
    @Test fun parentheses() = eq("20", ev("(2+3)*4"))
    @Test fun precision() = eq("0.3", ev("0.1+0.2"))
    @Test fun negative() = eq("-3", ev("-5+2"))
    @Test fun division() = assertEquals("0.125", CalcEngine.formatNumber(ev("1/8")))
    @Test fun zeroDivision() = rejects("1/0")
    @Test fun blockCalls() = rejects("__import__(\"os\").system(\"whoami\")")
    @Test fun blockHugePower() = rejects("2**999999")
    @Test fun blockAttribute() = rejects("1 .real")
    @Test fun rejectBig() = rejects("9".repeat(161))
    @Test fun format() = assertEquals("25", CalcEngine.formatNumber(BigDecimal("25.0000")))
    @Test fun formatScientific() {
        assertEquals("1.000000000000e+20", CalcEngine.formatNumber(BigDecimal("1E20")))
        assertEquals("-1.234500000000e-11", CalcEngine.formatNumber(BigDecimal("-1.2345E-11")))
        assertEquals("100", CalcEngine.formatNumber(BigDecimal("1E2")))
    }

    // --- scientific parity
    @Test fun square() = eq("9", ev("3**2"))
    @Test fun negativePower() = eq("0.125", ev("2**-3"))
    @Test fun unaryBelowPower() = eq("-4", ev("-2**2"))
    @Test fun rightAssociativePower() = eq("512", ev("2**3**2"))
    @Test fun factorial() = eq("120", ev("fact(5)"))
    @Test fun inverse() = eq("0.25", ev("inv(4)"))
    @Test fun sqrt() = eq("9", ev("sqrt(81)"))
    @Test fun sqrtTwo() = assertEquals("1.414213562373095048801688724", ev("sqrt(2)").toPlainString())
    @Test fun log() = eq("3", ev("log(1000)"))
    @Test fun logNonPower() = near(Math.log10(2.0), ev("log(2)"), 1e-15)
    @Test fun ln() = near(1.0, ev("ln(e)"), 1e-13)
    @Test fun lnHuge() = near(Math.log(1e300), ev("ln(1" + "0".repeat(60) + "**5)"), 1e-9)
    @Test fun sinDegrees() = near(0.5, ev("sin(30)"))
    @Test fun cosDegrees() = near(0.5, ev("cos(60)"))
    @Test fun radians() = near(1.0, ev("sin(pi/2)", "RAD"))
    @Test fun order() = eq("11", ev("2+3**2"))
    @Test fun scientificLiteralFromResult() = eq("150000000000000000003", ev("1.5e+20+3"))
    @Test fun blockImport() = rejects("__import__(\"os\")")
    @Test fun rejectHugePower() = rejects("99**1000")
    @Test fun rejectFractionalPower() = rejects("2**0.5")
    @Test fun rejectBadFactorial() = rejects("fact(-1)")
    @Test fun rejectTan90() = rejects("tan(90)")
    @Test fun rejectOtherMethods() = rejects("pi.real")
    @Test fun rejectExtraArguments() = rejects("sin(1, 2)")
    @Test fun rejectZeroToZero() = rejects("0**0")
    @Test fun rejectDeepNesting() = rejects("(".repeat(30) + "1" + ")".repeat(30))
    @Test fun rejectUnbalanced() = rejects("(1+2")
    @Test fun rejectTrailingOperator() = rejects("1+")
    @Test fun rejectUnknownConstant() = rejects("x+1")
}
