package com.patronhubdevs.patroncalc.engine

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class EngineeringTest {
    private fun cat(name: String) = Engineering.categories.indexOfFirst { it.name == name }.also { assertTrue(name, it >= 0) }
    private fun unit(c: String, sym: String) = Engineering.categories[cat(c)].units.indexOfFirst { it.symbol == sym }.also { assertTrue("$c $sym", it >= 0) }
    private fun conv(v: String, c: String, from: String, to: String) =
        Engineering.convert(BigDecimal(v), cat(c), unit(c, from), unit(c, to))
    private fun eq(expected: String, actual: BigDecimal) =
        assertTrue("expected $expected but was $actual", BigDecimal(expected).compareTo(actual) == 0)
    private fun near(expected: Double, actual: BigDecimal, rel: Double = 1e-12) =
        assertEquals(expected, actual.toDouble(), Math.abs(expected) * rel)

    @Test fun length() {
        eq("25.4", conv("1", "Length", "in", "mm"))
        eq("1609.344", conv("1", "Length", "mi", "m"))
        eq("1.2", conv("0.1", "Length", "ft", "in"))
        eq("5280", conv("1", "Length", "mi", "ft"))
    }

    @Test fun massAreaVolume() {
        eq("453.59237", conv("1", "Mass", "lb", "g"))
        eq("4046.8564224", conv("1", "Area", "ac", "m²"))
        eq("3.785411784", conv("1", "Volume", "gal", "L"))
    }

    @Test fun pressure() {
        eq("101.325", conv("1", "Pressure", "atm", "kPa"))
        near(6.894757293168361, conv("1", "Pressure", "psi", "kPa"))
        near(14.695948775, conv("1", "Pressure", "atm", "psi"), 1e-9)
    }

    @Test fun forceEnergyPower() {
        eq("9.80665", conv("1", "Force", "kgf", "N"))
        eq("3.6", conv("1", "Energy", "kWh", "MJ"))
        eq("4184", conv("1", "Energy", "kcal", "J"))
        near(745.6998715822702, conv("1", "Power", "hp", "W"))
        near(0.7456998715822702, conv("1", "Power", "hp", "kW"))
    }

    @Test fun speedFrequency() {
        eq("1", conv("3.6", "Speed", "km/h", "m/s"))
        near(0.514444444444, conv("1", "Speed", "kn", "m/s"), 1e-9)
        eq("1", conv("60", "Frequency", "rpm", "Hz"))
    }

    @Test fun angle() {
        near(Math.PI, conv("180", "Angle", "°", "rad"), 1e-15)
        near(360.0, conv("1", "Angle", "rev", "°"), 1e-15)
        near(3600.0, conv("1", "Angle", "°", "″"), 1e-15)
    }

    @Test fun temperature() {
        eq("212", conv("100", "Temperature", "°C", "°F"))
        eq("-40", conv("-40", "Temperature", "°F", "°C"))
        eq("-273.15", conv("0", "Temperature", "K", "°C"))
        eq("491.67", conv("0", "Temperature", "°C", "°R"))
        eq("273.15", conv("0", "Temperature", "°C", "K"))
    }

    @Test fun belowAbsoluteZero() {
        try { conv("-1", "Temperature", "K", "°C"); fail() } catch (_: CalculatorError) {}
        try { conv("-300", "Temperature", "°C", "K"); fail() } catch (_: CalculatorError) {}
    }

    @Test fun roundTripEveryLinearCategory() {
        for ((ci, c) in Engineering.categories.withIndex()) {
            if (c.name == "Temperature") continue
            for (a in c.units.indices) for (b in c.units.indices) {
                val there = Engineering.convert(BigDecimal("123.456"), ci, a, b)
                val back = Engineering.convert(there, ci, b, a)
                near(123.456, back, 1e-20)
            }
        }
    }

    @Test fun badIndexRejected() {
        try { Engineering.convert(BigDecimal.ONE, 99, 0, 1); fail() } catch (_: CalculatorError) {}
        try { Engineering.convert(BigDecimal.ONE, 0, 0, 99); fail() } catch (_: CalculatorError) {}
    }

    @Test fun outOfRangeRejected() {
        try { Engineering.convert(BigDecimal("1E990"), cat("Length"), unit("Length", "km"), unit("Length", "nm")); fail() }
        catch (_: CalculatorError) {}
    }

    @Test fun engineeringNotation() {
        assertEquals("12.5 × 10³", Engineering.engineeringNotation(BigDecimal("12500")))
        assertEquals("470 × 10⁻⁶", Engineering.engineeringNotation(BigDecimal("0.00047")))
        assertEquals("1 × 10⁶", Engineering.engineeringNotation(BigDecimal("999999.9")))   // rounds up across a decade
        assertEquals("-2.5 × 10⁰", Engineering.engineeringNotation(BigDecimal("-2.5")))
        assertEquals("100 × 10³", Engineering.engineeringNotation(BigDecimal("100000")))
        assertEquals("1.5 × 10³⁰", Engineering.engineeringNotation(BigDecimal("1.5E30")))
        assertEquals("0", Engineering.engineeringNotation(BigDecimal.ZERO))
    }

    @Test fun constantsAreValidExpressionLiterals() {
        for (k in Engineering.constants) {
            val v = CalcEngine.evaluate(k.value)
            assertTrue(k.symbol, v.signum() > 0)
        }
        near(299792458.0, CalcEngine.evaluate("c".let { Engineering.constants.first { k -> k.symbol == it }.value }))
        // h*c should be ~1.98644586e-25 J·m
        val hc = CalcEngine.evaluate(Engineering.constants.first { it.symbol == "h" }.value + "*" + Engineering.constants.first { it.symbol == "c" }.value)
        near(1.98644586e-25, hc, 1e-8)
    }

    // ---------------------------------------------------------------- v1.6.0 categories
    @Test fun dataStorageDecimalVersusBinary() {
        eq("1000", conv("1", "Data storage", "GB", "MB"))
        eq("1024", conv("1", "Data storage", "GiB", "MiB"))
        eq("8", conv("1", "Data storage", "B", "bit"))
        near(931.3225746154785, conv("1", "Data storage", "TB", "GiB"), 1e-14)          // a "1 TB" drive
        near(953.67431640625, conv("1", "Data storage", "GB", "MiB"), 1e-14)
        eq("125000", conv("1", "Data storage", "Mbit", "B"))
    }

    @Test fun dataRate() {
        eq("12.5", conv("100", "Data rate", "Mbit/s", "MB/s"))                         // 100 Mbps line = 12.5 MB/s
        eq("1000", conv("1", "Data rate", "Gbit/s", "Mbit/s"))
        eq("8", conv("1", "Data rate", "B/s", "bit/s"))
        near(8.388608, conv("1", "Data rate", "MiB/s", "Mbit/s"))
    }

    @Test fun time() {
        eq("24", conv("1", "Time", "d", "h"))
        eq("7", conv("1", "Time", "wk", "d"))
        eq("365.25", conv("1", "Time", "yr", "d"))
        eq("90", conv("1.5", "Time", "h", "min"))
        eq("1000000", conv("1", "Time", "s", "µs"))
    }

    @Test fun electrical() {
        eq("5000", conv("5", "Current", "mA", "µA"))
        eq("1000", conv("1", "Resistance", "kΩ", "Ω"))
        eq("3600", conv("1", "Charge", "Ah", "C"))
        eq("3.6", conv("1", "Charge", "mAh", "C"))
        eq("0.0001", conv("1", "Magnetic flux density", "G", "T"))
        near(79.57747154594767, conv("1", "Magnetic field strength", "Oe", "A/m"), 1e-12)
        eq("1000000", conv("1", "Conductance", "S", "µS"))
        eq("0.000001", conv("1", "Resistivity", "Ω·mm²/m", "Ω·m"))
        near(39.37007874015748, conv("1", "Electric field", "V/in", "V/m"), 1e-12)         // 1 V across 1 inch
        eq("1000", conv("1", "Voltage", "kV", "V"))
    }

    @Test fun motionAndFlow() {
        near(9.80665, conv("1", "Acceleration", "g", "m/s²"))
        near(6.283185307179586, conv("1", "Angular speed", "Hz", "rad/s"), 1e-12)
        near(104.71975511965977, conv("1000", "Angular speed", "rpm", "rad/s"), 1e-12)
        near(3.785411784, conv("1", "Volume flow", "gpm", "L/min"), 1e-12)
        eq("1", conv("3600", "Mass flow", "lb/h", "lb/s"))
        near(0.001, conv("1", "Dynamic viscosity", "cP", "Pa·s"))
        eq("10000", conv("1", "Illuminance", "phot", "lx"))
        near(10.763910416709722, conv("1", "Illuminance", "fc", "lx"), 1e-12)
    }

    @Test fun fuelConsumptionIncludingTheReciprocalUnit() {
        eq("12.5", conv("8", "Fuel consumption", "L/100km", "km/L"))
        near(7.840, conv("30", "Fuel consumption", "mpg (US)", "L/100km"), 1e-3)
        near(23.5215, conv("10", "Fuel consumption", "km/L", "mpg (US)"), 1e-4)
        near(35.0, conv("35", "Fuel consumption", "mpg (UK)", "mpg (UK)"))
        try { conv("0", "Fuel consumption", "L/100km", "km/L"); fail("0 L/100 km is not a valid consumption") }
        catch (e: CalculatorError) { assertEquals("Cannot divide by zero", e.message) }
    }

    @Test fun categoryListIsStableAndWellFormed() {
        val names = Engineering.categories.map { it.name }
        assertEquals(37, names.size)
        assertEquals(names.size, names.toSet().size)                                      // unique names
        // the first 13 keep their positions so category indices saved by earlier versions still mean the same thing
        assertEquals(listOf("Length", "Mass", "Area", "Volume", "Pressure", "Force", "Torque", "Energy", "Power", "Speed", "Frequency", "Angle", "Temperature"),
            names.take(13))
        for (c in Engineering.categories) {
            assertTrue("${c.name} needs at least two units", c.units.size >= 2)
            assertEquals("${c.name}: first unit is the base unit", 0, BigDecimal.ONE.compareTo(c.units[0].toBase(BigDecimal.ONE)))
            assertEquals("${c.name}: unit symbols unique", c.units.size, c.units.map { it.symbol }.toSet().size)
        }
    }

    @Test fun pickerGroupsCoverEveryCategoryExactlyOnce() {
        val grouped = Engineering.categoryGroups.flatMap { it.second }
        assertEquals(grouped.size, grouped.toSet().size)
        assertEquals(Engineering.categories.map { it.name }.toSet(), grouped.toSet())
    }

    @Test fun formulaOnlyQuantitiesAreNotDuplicatedInTheConverter() {
        val converter = Engineering.categories.map { it.name }.toSet()
        for (c in Engineering.formulaCategories) assertTrue(c.name, c.name !in converter)
    }
}
