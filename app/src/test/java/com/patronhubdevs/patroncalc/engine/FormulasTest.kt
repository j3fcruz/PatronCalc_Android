package com.patronhubdevs.patroncalc.engine

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class FormulasTest {
    private fun bd(s: String) = BigDecimal(s)
    private fun near(expected: Double, actual: BigDecimal, rel: Double = 1e-12) =
        assertEquals(expected, actual.toDouble(), Math.abs(expected) * rel + 1e-300)
    private fun f(id: String) = Formulas.all[Formulas.indexOf(id)]
    private fun solve(id: String, target: Int, vararg si: String) = f(id).solve(target, si.map { bd(it) })

    @Test fun libraryShape() {
        assertEquals(25, Formulas.all.size)
        assertEquals(Formulas.all.size, Formulas.all.map { it.id }.toSet().size)          // ids are unique
        for (g in Formulas.groups) assertTrue(g, Formulas.all.any { it.group == g })
        for (fm in Formulas.all) {
            assertEquals(fm.id, fm.vars.size, fm.vars.map { it.symbol }.toSet().size)     // symbols unique per formula
            assertTrue(fm.id, fm.vars.size in 3..5)
        }
    }

    @Test fun everyQuantityExistsAndStartsWithItsBaseUnit() {
        for (fm in Formulas.all) for (v in fm.vars) {
            val q = v.quantity ?: continue
            val cat = Engineering.quantity(q)
            assertNotNull("${fm.id}.${v.symbol} -> $q", cat)
            assertEquals("$q base unit must be 1:1", 0, BigDecimal.ONE.compareTo(cat!!.units[0].toBase(BigDecimal.ONE)))
        }
    }

    /** Derive var 0 from the others, then every variable must be recoverable from the rest: catches any algebra slip. */
    @Test fun roundTripEveryFormulaEveryVariable() {
        for (fm in Formulas.all) {
            val base = fm.vars.indices.map { BigDecimal(it + 2).multiply(bd("1.7")) }.toMutableList()   // distinct, positive
            base[0] = fm.solve(0, base)
            for (t in fm.vars.indices) {
                val got = fm.solve(t, base)
                val want = base[t].toDouble()
                assertEquals("${fm.id} target ${fm.vars[t].symbol}", want, got.toDouble(), Math.abs(want) * 1e-20)
            }
        }
    }

    @Test fun electricalKnownValues() {
        near(24.0, solve("ohm", 0, "0", "2", "12"))                       // 2 A × 12 Ω
        near(6.0, solve("ohm", 2, "12", "2", "0"))                        // 12 V / 2 A
        near(40.0, solve("power_i2r", 0, "0", "2", "10"))
        near(2.0, solve("power_i2r", 1, "40", "0", "10"))
        near(50.0, solve("r_parallel", 0, "0", "100", "100"))
        near(100.0, solve("r_parallel", 1, "50", "0", "100"))
        near(5.0, solve("divider", 0, "0", "10", "1000", "1000"))
        near(1000.0, solve("divider", 3, "5", "10", "1000", "0"))
        near(159.15494309189535, solve("xc", 0, "0", "1000", "0.000001"))    // 1 µF at 1 kHz
        near(0.001, solve("rc_tau", 0, "0", "1000", "0.000001"))            // 1 kΩ × 1 µF = 1 ms
    }

    @Test fun mechanicalKnownValues() {
        near(2.0e-4, solve("beam", 0, "0", "1000", "2", "200000000000", "0.00000416666666666667"), 1e-9)
        near(2.0, solve("beam", 2, "0.0002", "1000", "0", "200000000000", "0.00000416666666666667"), 1e-9)   // span
        near(4.1666666666e-6, solve("rect_inertia", 0, "0", "0.05", "0.1"), 1e-9)
        near(0.1, solve("rect_inertia", 2, "0.000004166666666666667", "0.05", "0"), 1e-9)
        near(10.0, solve("kinetic", 0, "0", "0.2", "10"))
        near(100000000.0, solve("stress", 0, "0", "100000", "0.001"))
    }

    @Test fun fluidsAndThermalKnownValues() {
        near(98066.5, solve("hydro", 0, "0", "1000", "10"))                    // 10 m of water
        near(50000.0, solve("reynolds", 0, "0", "1000", "1", "0.05", "0.001"))
        near(0.022414, solve("gas", 1, "101325", "0", "1", "273.15"), 1e-4)    // 1 mol at STP ≈ 22.4 L
        near(419000.0, solve("heat", 0, "0", "1", "4190", "100"))
    }

    @Test fun badInputsAreReportedNotThrownRaw() {
        for (call in listOf<() -> BigDecimal>(
            { solve("ohm", 2, "12", "0", "0") },                      // 12 V / 0 A
            { solve("power_i2r", 1, "-5", "0", "10") },               // imaginary current
            { solve("gas", 0, "0", "1", "1", "0") },                  // T = 0 K
            { solve("rect_inertia", 1, "1", "0", "0") },              // divide by h³ = 0
        )) {
            try { call(); fail("expected CalculatorError") } catch (_: CalculatorError) {}
        }
    }

    @Test fun cubeRootHandlesNegativeAndHugeValues() {
        // beam span from a negative deflection would be negative; the cube root must stay real and finite
        val x = solve("beam", 2, "-0.0002", "1000", "0", "200000000000", "0.00000416666666666667")
        near(-2.0, x, 1e-9)
        assertTrue(solve("rect_inertia", 2, "1E300", "1", "0").signum() > 0)
    }
}
