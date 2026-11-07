package com.patronhubdevs.patroncalc.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** A variable of a formula. [quantity] names an [Engineering.quantity] (units to pick from); null = dimensionless. */
class FVar(val symbol: String, val name: String, val quantity: String?)

/**
 * An equation that can be solved for any one of its variables. [solve] works in SI base units
 * (V, A, Ω, N, m, kg, Pa, K ...); the caller converts to and from the user's chosen units.
 */
class Formula(
    val id: String,
    val group: String,
    val name: String,
    val equation: String,
    val vars: List<FVar>,
    private val solver: (target: Int, si: List<BigDecimal>) -> BigDecimal,
) {
    fun solve(target: Int, si: List<BigDecimal>): BigDecimal {
        require(target in vars.indices && si.size == vars.size) { "bad arguments" }
        try {
            val out = solver(target, si).round(MC)
            if (out.signum() != 0 && Math.abs(out.precision() - out.scale() - 1) > 999) throw CalculatorError("Result out of range")
            return out
        } catch (e: ArithmeticException) {
            throw CalculatorError("Invalid calculation")
        }
    }

    private companion object { val MC = MathContext(28, RoundingMode.HALF_EVEN) }
}

/** The formula library: 25 formulas in three groups, each rearranged for every variable. */
object Formulas {
    private val MC = MathContext(28, RoundingMode.HALF_EVEN)
    private val WC = MathContext(45, RoundingMode.HALF_EVEN)
    private val TWO = BigDecimal(2)
    private val TWO_PI = CalcEngine.PI.multiply(TWO, MC)
    private val G0 = BigDecimal("9.80665")                       // standard gravity, m/s² (exact)
    private val R_GAS = BigDecimal("8.31446261815324")            // N_A × k_B, J/(mol·K) (exact in the 2019 SI)

    // ---- exact-ish helpers (Kotlin's BigDecimal operators would divide at the dividend's scale, so avoid them)
    private fun mul(a: BigDecimal, b: BigDecimal) = a.multiply(b, MC)
    private fun add(a: BigDecimal, b: BigDecimal) = a.add(b, MC)
    private fun sub(a: BigDecimal, b: BigDecimal) = a.subtract(b, MC)
    private fun sq(a: BigDecimal) = a.multiply(a, MC)
    private fun cube(a: BigDecimal) = a.multiply(a, WC).multiply(a, MC)
    private fun n(v: Int) = BigDecimal(v)
    private fun dv(a: BigDecimal, b: BigDecimal): BigDecimal {
        if (b.signum() == 0) throw CalculatorError("Cannot divide by zero")
        return a.divide(b, MC)
    }
    private fun sqrtOf(a: BigDecimal): BigDecimal {
        if (a.signum() < 0) throw CalculatorError("No real solution for these values")
        return CalcEngine.sqrt(a)
    }
    private fun cbrt(x: BigDecimal): BigDecimal {
        if (x.signum() == 0) return BigDecimal.ZERO
        val a = x.abs()
        var g = BigDecimal.ONE.scaleByPowerOfTen((a.precision() - a.scale() - 1) / 3)
        repeat(300) {
            val next = g.multiply(TWO, WC).add(a.divide(g.multiply(g, WC), WC), WC).divide(BigDecimal(3), WC)
            val done = next.subtract(g).abs() <= next.scaleByPowerOfTen(-44)
            g = next
            if (done) return (if (x.signum() < 0) g.negate() else g).round(MC)
        }
        return (if (x.signum() < 0) g.negate() else g).round(MC)
    }

    private fun v(symbol: String, name: String, quantity: String?) = FVar(symbol, name, quantity)

    private fun f(
        id: String, group: String, name: String, equation: String, vars: List<FVar>,
        solver: (Int, List<BigDecimal>) -> BigDecimal,
    ) = Formula(id, group, name, equation, vars, solver)

    const val ELECTRICAL = "Electrical"
    const val MECHANICAL = "Mechanical"
    const val FLUIDS = "Fluids & Thermal"
    val groups: List<String> = listOf(ELECTRICAL, MECHANICAL, FLUIDS)

    val all: List<Formula> = listOf(
        // ------------------------------------------------------------ Electrical
        f("ohm", ELECTRICAL, "Ohm’s law", "V = I × R",
            listOf(v("V", "Voltage", "Voltage"), v("I", "Current", "Current"), v("R", "Resistance", "Resistance"))) { t, x ->
            when (t) { 0 -> mul(x[1], x[2]); 1 -> dv(x[0], x[2]); else -> dv(x[0], x[1]) }
        },
        f("power_vi", ELECTRICAL, "Electric power (V·I)", "P = V × I",
            listOf(v("P", "Power", "Power"), v("V", "Voltage", "Voltage"), v("I", "Current", "Current"))) { t, x ->
            when (t) { 0 -> mul(x[1], x[2]); 1 -> dv(x[0], x[2]); else -> dv(x[0], x[1]) }
        },
        f("power_i2r", ELECTRICAL, "Power from current", "P = I² × R",
            listOf(v("P", "Power", "Power"), v("I", "Current", "Current"), v("R", "Resistance", "Resistance"))) { t, x ->
            when (t) { 0 -> mul(sq(x[1]), x[2]); 1 -> sqrtOf(dv(x[0], x[2])); else -> dv(x[0], sq(x[1])) }
        },
        f("power_v2r", ELECTRICAL, "Power from voltage", "P = V² ÷ R",
            listOf(v("P", "Power", "Power"), v("V", "Voltage", "Voltage"), v("R", "Resistance", "Resistance"))) { t, x ->
            when (t) { 0 -> dv(sq(x[1]), x[2]); 1 -> sqrtOf(mul(x[0], x[2])); else -> dv(sq(x[1]), x[0]) }
        },
        f("r_series", ELECTRICAL, "Resistors in series (2)", "Rt = R1 + R2",
            listOf(v("Rt", "Total", "Resistance"), v("R1", "Resistor 1", "Resistance"), v("R2", "Resistor 2", "Resistance"))) { t, x ->
            when (t) { 0 -> add(x[1], x[2]); 1 -> sub(x[0], x[2]); else -> sub(x[0], x[1]) }
        },
        f("r_parallel", ELECTRICAL, "Resistors in parallel (2)", "Rt = R1 × R2 ÷ (R1 + R2)",
            listOf(v("Rt", "Total", "Resistance"), v("R1", "Resistor 1", "Resistance"), v("R2", "Resistor 2", "Resistance"))) { t, x ->
            when (t) {
                0 -> dv(mul(x[1], x[2]), add(x[1], x[2]))
                1 -> dv(mul(x[0], x[2]), sub(x[2], x[0]))
                else -> dv(mul(x[0], x[1]), sub(x[1], x[0]))
            }
        },
        f("divider", ELECTRICAL, "Voltage divider", "Vout = Vin × R2 ÷ (R1 + R2)",
            listOf(v("Vout", "Output", "Voltage"), v("Vin", "Input", "Voltage"), v("R1", "Upper resistor", "Resistance"), v("R2", "Lower resistor", "Resistance"))) { t, x ->
            when (t) {
                0 -> dv(mul(x[1], x[3]), add(x[2], x[3]))
                1 -> dv(mul(x[0], add(x[2], x[3])), x[3])
                2 -> mul(x[3], sub(dv(x[1], x[0]), BigDecimal.ONE))
                else -> dv(mul(x[0], x[2]), sub(x[1], x[0]))
            }
        },
        f("rc_tau", ELECTRICAL, "RC time constant", "τ = R × C",
            listOf(v("τ", "Time constant", "Time"), v("R", "Resistance", "Resistance"), v("C", "Capacitance", "Capacitance"))) { t, x ->
            when (t) { 0 -> mul(x[1], x[2]); 1 -> dv(x[0], x[2]); else -> dv(x[0], x[1]) }
        },
        f("cap_energy", ELECTRICAL, "Capacitor energy", "E = ½ × C × V²",
            listOf(v("E", "Energy", "Energy"), v("C", "Capacitance", "Capacitance"), v("V", "Voltage", "Voltage"))) { t, x ->
            when (t) { 0 -> dv(mul(x[1], sq(x[2])), TWO); 1 -> dv(mul(TWO, x[0]), sq(x[2])); else -> sqrtOf(dv(mul(TWO, x[0]), x[1])) }
        },
        f("xc", ELECTRICAL, "Capacitive reactance", "Xc = 1 ÷ (2π × f × C)",
            listOf(v("Xc", "Reactance", "Resistance"), v("f", "Frequency", "Frequency"), v("C", "Capacitance", "Capacitance"))) { t, x ->
            when (t) {
                0 -> dv(BigDecimal.ONE, mul(TWO_PI, mul(x[1], x[2])))
                1 -> dv(BigDecimal.ONE, mul(TWO_PI, mul(x[0], x[2])))
                else -> dv(BigDecimal.ONE, mul(TWO_PI, mul(x[0], x[1])))
            }
        },
        f("xl", ELECTRICAL, "Inductive reactance", "XL = 2π × f × L",
            listOf(v("XL", "Reactance", "Resistance"), v("f", "Frequency", "Frequency"), v("L", "Inductance", "Inductance"))) { t, x ->
            when (t) { 0 -> mul(TWO_PI, mul(x[1], x[2])); 1 -> dv(x[0], mul(TWO_PI, x[2])); else -> dv(x[0], mul(TWO_PI, x[1])) }
        },

        // ------------------------------------------------------------ Mechanical
        f("newton", MECHANICAL, "Newton’s second law", "F = m × a",
            listOf(v("F", "Force", "Force"), v("m", "Mass", "Mass"), v("a", "Acceleration", "Acceleration"))) { t, x ->
            when (t) { 0 -> mul(x[1], x[2]); 1 -> dv(x[0], x[2]); else -> dv(x[0], x[1]) }
        },
        f("stress", MECHANICAL, "Direct stress", "σ = F ÷ A",
            listOf(v("σ", "Stress", "Pressure"), v("F", "Force", "Force"), v("A", "Area", "Area"))) { t, x ->
            when (t) { 0 -> dv(x[1], x[2]); 1 -> mul(x[0], x[2]); else -> dv(x[1], x[0]) }
        },
        f("torque", MECHANICAL, "Torque", "T = F × r",
            listOf(v("T", "Torque", "Torque"), v("F", "Force", "Force"), v("r", "Lever arm", "Length"))) { t, x ->
            when (t) { 0 -> mul(x[1], x[2]); 1 -> dv(x[0], x[2]); else -> dv(x[0], x[1]) }
        },
        f("rot_power", MECHANICAL, "Rotational power", "P = T × ω",
            listOf(v("P", "Power", "Power"), v("T", "Torque", "Torque"), v("ω", "Angular speed", "Angular speed"))) { t, x ->
            when (t) { 0 -> mul(x[1], x[2]); 1 -> dv(x[0], x[2]); else -> dv(x[0], x[1]) }
        },
        f("kinetic", MECHANICAL, "Kinetic energy", "E = ½ × m × v²",
            listOf(v("E", "Energy", "Energy"), v("m", "Mass", "Mass"), v("v", "Speed", "Speed"))) { t, x ->
            when (t) { 0 -> dv(mul(x[1], sq(x[2])), TWO); 1 -> dv(mul(TWO, x[0]), sq(x[2])); else -> sqrtOf(dv(mul(TWO, x[0]), x[1])) }
        },
        f("spring", MECHANICAL, "Spring (Hooke’s law)", "F = k × x",
            listOf(v("F", "Force", "Force"), v("k", "Stiffness", "Stiffness"), v("x", "Deflection", "Length"))) { t, x ->
            when (t) { 0 -> mul(x[1], x[2]); 1 -> dv(x[0], x[2]); else -> dv(x[0], x[1]) }
        },
        f("beam", MECHANICAL, "Beam deflection (centre load)", "δ = F × L³ ÷ (48 × E × I)",
            listOf(v("δ", "Max deflection", "Length"), v("F", "Load", "Force"), v("L", "Span", "Length"),
                v("E", "Young’s modulus", "Pressure"), v("I", "Second moment", "Second moment of area"))) { t, x ->
            when (t) {
                0 -> dv(mul(x[1], cube(x[2])), mul(n(48), mul(x[3], x[4])))
                1 -> dv(mul(x[0], mul(n(48), mul(x[3], x[4]))), cube(x[2]))
                2 -> cbrt(dv(mul(x[0], mul(n(48), mul(x[3], x[4]))), x[1]))
                3 -> dv(mul(x[1], cube(x[2])), mul(n(48), mul(x[4], x[0])))
                else -> dv(mul(x[1], cube(x[2])), mul(n(48), mul(x[3], x[0])))
            }
        },
        f("bending", MECHANICAL, "Bending stress", "σ = M × c ÷ I",
            listOf(v("σ", "Stress", "Pressure"), v("M", "Moment", "Torque"), v("c", "Distance to axis", "Length"), v("I", "Second moment", "Second moment of area"))) { t, x ->
            when (t) { 0 -> dv(mul(x[1], x[2]), x[3]); 1 -> dv(mul(x[0], x[3]), x[2]); 2 -> dv(mul(x[0], x[3]), x[1]); else -> dv(mul(x[1], x[2]), x[0]) }
        },
        f("rect_inertia", MECHANICAL, "Rectangle second moment", "I = b × h³ ÷ 12",
            listOf(v("I", "Second moment", "Second moment of area"), v("b", "Width", "Length"), v("h", "Height", "Length"))) { t, x ->
            when (t) { 0 -> dv(mul(x[1], cube(x[2])), n(12)); 1 -> dv(mul(n(12), x[0]), cube(x[2])); else -> cbrt(dv(mul(n(12), x[0]), x[1])) }
        },

        // ------------------------------------------------------------ Fluids & Thermal
        f("hydro", FLUIDS, "Hydrostatic pressure", "P = ρ × g × h",
            listOf(v("P", "Pressure", "Pressure"), v("ρ", "Density", "Density"), v("h", "Depth", "Length"))) { t, x ->
            when (t) { 0 -> mul(x[1], mul(G0, x[2])); 1 -> dv(x[0], mul(G0, x[2])); else -> dv(x[0], mul(G0, x[1])) }
        },
        f("gas", FLUIDS, "Ideal gas law", "P × V = n × R × T",
            listOf(v("P", "Pressure", "Pressure"), v("V", "Volume", "Volume"), v("n", "Amount", "Amount"), v("T", "Temperature", "Temperature"))) { t, x ->
            if (t != 3 && x[3].signum() <= 0) throw CalculatorError("Temperature must be above absolute zero")
            when (t) {
                0 -> dv(mul(x[2], mul(R_GAS, x[3])), x[1])
                1 -> dv(mul(x[2], mul(R_GAS, x[3])), x[0])
                2 -> dv(mul(x[0], x[1]), mul(R_GAS, x[3]))
                else -> dv(mul(x[0], x[1]), mul(x[2], R_GAS))
            }
        },
        f("heat", FLUIDS, "Heat energy", "Q = m × c × ΔT",
            listOf(v("Q", "Heat", "Energy"), v("m", "Mass", "Mass"), v("c", "Specific heat", "Specific heat"), v("ΔT", "Temp. change", "Temperature difference"))) { t, x ->
            when (t) { 0 -> mul(x[1], mul(x[2], x[3])); 1 -> dv(x[0], mul(x[2], x[3])); 2 -> dv(x[0], mul(x[1], x[3])); else -> dv(x[0], mul(x[1], x[2])) }
        },
        f("flow", FLUIDS, "Volume flow rate", "Q = A × v",
            listOf(v("Q", "Flow rate", "Volume flow"), v("A", "Area", "Area"), v("v", "Velocity", "Speed"))) { t, x ->
            when (t) { 0 -> mul(x[1], x[2]); 1 -> dv(x[0], x[2]); else -> dv(x[0], x[1]) }
        },
        f("reynolds", FLUIDS, "Reynolds number", "Re = ρ × v × D ÷ μ",
            listOf(v("Re", "Reynolds number", null), v("ρ", "Density", "Density"), v("v", "Velocity", "Speed"),
                v("D", "Diameter", "Length"), v("μ", "Dynamic viscosity", "Dynamic viscosity"))) { t, x ->
            when (t) {
                0 -> dv(mul(x[1], mul(x[2], x[3])), x[4])
                1 -> dv(mul(x[0], x[4]), mul(x[2], x[3]))
                2 -> dv(mul(x[0], x[4]), mul(x[1], x[3]))
                3 -> dv(mul(x[0], x[4]), mul(x[1], x[2]))
                else -> dv(mul(x[1], mul(x[2], x[3])), x[0])
            }
        },
    )

    fun indexOf(id: String): Int = all.indexOfFirst { it.id == id }.let { if (it < 0) 0 else it }
}
