package com.patronhubdevs.patroncalc.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** A unit expressed as conversions to/from the category's SI base unit. */
class EngUnit(
    val symbol: String,
    val name: String,
    val toBase: (BigDecimal) -> BigDecimal,
    val fromBase: (BigDecimal) -> BigDecimal,
)

class EngCategory(val name: String, val units: List<EngUnit>)

/** [value] is kept as a literal so it can be inserted verbatim into an expression. */
class PhysConstant(val symbol: String, val name: String, val value: String, val unit: String)

/**
 * Unit conversion (BigDecimal, 28 significant digits), engineering notation and physical constants.
 * Pure Kotlin: no Android dependencies, unit-tested on the JVM.
 */
object Engineering {
    private val MC = MathContext(28, RoundingMode.HALF_EVEN)
    private val PI = CalcEngine.PI

    private fun d(s: String) = BigDecimal(s)

    /** Linear unit: base = value * (num / den). */
    private fun u(symbol: String, name: String, num: String, den: String = "1"): EngUnit =
        u(symbol, name, d(num).divide(d(den), MC))

    private fun u(symbol: String, name: String, f: BigDecimal): EngUnit =
        EngUnit(symbol, name, { it.multiply(f, MC) }, { it.divide(f, MC) })

    private fun pi(div: Int, mul: Int = 1): BigDecimal = PI.multiply(BigDecimal(mul), MC).divide(BigDecimal(div), MC)

    val categories: List<EngCategory> = listOf(
        EngCategory("Length", listOf(
            u("m", "metre", "1"), u("km", "kilometre", "1000"), u("cm", "centimetre", "0.01"),
            u("mm", "millimetre", "0.001"), u("µm", "micrometre", "0.000001"), u("nm", "nanometre", "0.000000001"),
            u("in", "inch", "0.0254"), u("ft", "foot", "0.3048"), u("yd", "yard", "0.9144"),
            u("mi", "mile", "1609.344"), u("nmi", "nautical mile", "1852"),
        )),
        EngCategory("Mass", listOf(
            u("kg", "kilogram", "1"), u("g", "gram", "0.001"), u("mg", "milligram", "0.000001"),
            u("t", "tonne", "1000"), u("lb", "pound", "0.45359237"), u("oz", "ounce", "0.028349523125"),
            u("slug", "slug", "14.59390293720636"),
        )),
        EngCategory("Area", listOf(
            u("m²", "square metre", "1"), u("cm²", "square centimetre", "0.0001"), u("mm²", "square millimetre", "0.000001"),
            u("km²", "square kilometre", "1000000"), u("ha", "hectare", "10000"), u("in²", "square inch", "0.00064516"),
            u("ft²", "square foot", "0.09290304"), u("yd²", "square yard", "0.83612736"), u("ac", "acre", "4046.8564224"),
        )),
        EngCategory("Volume", listOf(
            u("m³", "cubic metre", "1"), u("L", "litre", "0.001"), u("mL", "millilitre", "0.000001"),
            u("in³", "cubic inch", "0.000016387064"), u("ft³", "cubic foot", "0.028316846592"),
            u("gal", "US gallon", "0.003785411784"), u("qt", "US quart", "0.000946352946"),
            u("fl oz", "US fluid ounce", "0.0000295735295625"),
        )),
        EngCategory("Pressure", listOf(
            u("Pa", "pascal", "1"), u("kPa", "kilopascal", "1000"), u("MPa", "megapascal", "1000000"),
            u("GPa", "gigapascal", "1000000000"), u("bar", "bar", "100000"), u("mbar", "millibar", "100"),
            u("atm", "standard atmosphere", "101325"), u("psi", "pound per sq inch", "6894.757293168361"),
            u("ksi", "kilopound per sq inch", "6894757.293168361"), u("mmHg", "millimetre of mercury", "133.322387415"),
            u("kgf/cm²", "kilogram-force per cm²", "98066.5"),
        )),
        EngCategory("Force", listOf(
            u("N", "newton", "1"), u("kN", "kilonewton", "1000"), u("MN", "meganewton", "1000000"),
            u("kgf", "kilogram-force", "9.80665"), u("lbf", "pound-force", "4.4482216152605"),
            u("kip", "kilopound-force", "4448.2216152605"), u("dyn", "dyne", "0.00001"),
        )),
        EngCategory("Torque", listOf(
            u("N·m", "newton metre", "1"), u("kN·m", "kilonewton metre", "1000"), u("kgf·m", "kilogram-force metre", "9.80665"),
            u("lbf·ft", "pound-force foot", "1.3558179483314004"), u("lbf·in", "pound-force inch", "0.1129848290276167"),
        )),
        EngCategory("Energy", listOf(
            u("J", "joule", "1"), u("kJ", "kilojoule", "1000"), u("MJ", "megajoule", "1000000"),
            u("Wh", "watt-hour", "3600"), u("kWh", "kilowatt-hour", "3600000"), u("cal", "calorie (thermochemical)", "4.184"),
            u("kcal", "kilocalorie", "4184"), u("BTU", "BTU (IT)", "1055.05585262"),
            u("ft·lbf", "foot pound-force", "1.3558179483314004"), u("eV", "electronvolt", "0.0000000000000000001602176634"),
        )),
        EngCategory("Power", listOf(
            u("W", "watt", "1"), u("kW", "kilowatt", "1000"), u("MW", "megawatt", "1000000"),
            u("hp", "horsepower (mechanical)", "745.6998715822702"), u("PS", "metric horsepower", "735.49875"),
            u("BTU/h", "BTU per hour", "0.29307107017222"),
        )),
        EngCategory("Speed", listOf(
            u("m/s", "metre per second", "1"), u("km/h", "kilometre per hour", "1", "3.6"),
            u("mph", "mile per hour", "0.44704"), u("ft/s", "foot per second", "0.3048"), u("kn", "knot", "1852", "3600"),
        )),
        EngCategory("Frequency", listOf(
            u("Hz", "hertz", "1"), u("kHz", "kilohertz", "1000"), u("MHz", "megahertz", "1000000"),
            u("GHz", "gigahertz", "1000000000"), u("rpm", "revolution per minute", "1", "60"),
        )),
        EngCategory("Angle", listOf(
            u("rad", "radian", "1"), u("°", "degree", pi(180)), u("grad", "gradian", pi(200)),
            u("rev", "revolution", pi(1, 2)), u("′", "arcminute", pi(10800)), u("″", "arcsecond", pi(648000)),
        )),
        EngCategory("Temperature", listOf(   // base unit: kelvin
            EngUnit("K", "kelvin", { it }, { it }),
            EngUnit("°C", "degree Celsius", { it.add(d("273.15")) }, { it.subtract(d("273.15")) }),
            EngUnit("°F", "degree Fahrenheit",
                { it.add(d("459.67")).multiply(BigDecimal(5), MC).divide(BigDecimal(9), MC) },
                { it.multiply(BigDecimal(9), MC).divide(BigDecimal(5), MC).subtract(d("459.67")) }),
            EngUnit("°R", "degree Rankine",
                { it.multiply(BigDecimal(5), MC).divide(BigDecimal(9), MC) },
                { it.multiply(BigDecimal(9), MC).divide(BigDecimal(5), MC) }),
        )),
        // ---- appended in v1.6.0: keep the original 13 first so saved category indices stay valid
        EngCategory("Data storage", listOf(   // base: byte. SI (kB = 1000 B) and binary (KiB = 1024 B) prefixes
            u("B", "byte", "1"), u("bit", "bit", "1", "8"), u("kB", "kilobyte", "1000"), u("MB", "megabyte", "1000000"),
            u("GB", "gigabyte", "1000000000"), u("TB", "terabyte", "1000000000000"), u("PB", "petabyte", "1000000000000000"),
            u("KiB", "kibibyte", "1024"), u("MiB", "mebibyte", "1048576"), u("GiB", "gibibyte", "1073741824"),
            u("TiB", "tebibyte", "1099511627776"), u("PiB", "pebibyte", "1125899906842624"),
            u("kbit", "kilobit", "125"), u("Mbit", "megabit", "125000"), u("Gbit", "gigabit", "125000000"),
        )),
        EngCategory("Data rate", listOf(      // base: bit per second
            u("bit/s", "bit per second", "1"), u("kbit/s", "kilobit per second", "1000"), u("Mbit/s", "megabit per second", "1000000"),
            u("Gbit/s", "gigabit per second", "1000000000"), u("Tbit/s", "terabit per second", "1000000000000"),
            u("B/s", "byte per second", "8"), u("kB/s", "kilobyte per second", "8000"), u("MB/s", "megabyte per second", "8000000"),
            u("GB/s", "gigabyte per second", "8000000000"), u("KiB/s", "kibibyte per second", "8192"),
            u("MiB/s", "mebibyte per second", "8388608"), u("GiB/s", "gibibyte per second", "8589934592"),
        )),
        EngCategory("Time", listOf(
            u("s", "second", "1"), u("ms", "millisecond", "0.001"), u("µs", "microsecond", "0.000001"), u("ns", "nanosecond", "0.000000001"),
            u("min", "minute", "60"), u("h", "hour", "3600"), u("d", "day", "86400"), u("wk", "week", "604800"),
            u("yr", "year (365.25 days)", "31557600"),
        )),
        EngCategory("Voltage", listOf(u("V", "volt", "1"), u("mV", "millivolt", "0.001"), u("µV", "microvolt", "0.000001"), u("kV", "kilovolt", "1000"), u("MV", "megavolt", "1000000"))),
        EngCategory("Current", listOf(u("A", "ampere", "1"), u("mA", "milliampere", "0.001"), u("µA", "microampere", "0.000001"), u("kA", "kiloampere", "1000"))),
        EngCategory("Resistance", listOf(u("Ω", "ohm", "1"), u("mΩ", "milliohm", "0.001"), u("kΩ", "kilohm", "1000"), u("MΩ", "megohm", "1000000"), u("GΩ", "gigaohm", "1000000000"))),
        EngCategory("Capacitance", listOf(u("F", "farad", "1"), u("mF", "millifarad", "0.001"), u("µF", "microfarad", "0.000001"), u("nF", "nanofarad", "0.000000001"), u("pF", "picofarad", "0.000000000001"))),
        EngCategory("Inductance", listOf(u("H", "henry", "1"), u("mH", "millihenry", "0.001"), u("µH", "microhenry", "0.000001"), u("nH", "nanohenry", "0.000000001"))),
        EngCategory("Charge", listOf(
            u("C", "coulomb", "1"), u("mC", "millicoulomb", "0.001"), u("µC", "microcoulomb", "0.000001"), u("nC", "nanocoulomb", "0.000000001"),
            u("Ah", "ampere-hour", "3600"), u("mAh", "milliampere-hour", "3.6"), u("e", "elementary charge", "0.0000000000000000001602176634"),
        )),
        EngCategory("Conductance", listOf(u("S", "siemens", "1"), u("mS", "millisiemens", "0.001"), u("µS", "microsiemens", "0.000001"), u("kS", "kilosiemens", "1000"))),
        EngCategory("Resistivity", listOf(
            u("Ω·m", "ohm metre", "1"), u("Ω·cm", "ohm centimetre", "0.01"), u("Ω·mm²/m", "ohm square-millimetre per metre", "0.000001"),
            u("µΩ·cm", "micro-ohm centimetre", "0.00000001"), u("Ω·in", "ohm inch", "0.0254"),
        )),
        EngCategory("Electric field", listOf(
            u("V/m", "volt per metre", "1"), u("kV/m", "kilovolt per metre", "1000"), u("V/cm", "volt per centimetre", "100"),
            u("V/mm", "volt per millimetre", "1000"), u("kV/mm", "kilovolt per millimetre", "1000000"), u("V/in", "volt per inch", "1", "0.0254"),
        )),
        EngCategory("Magnetic flux density", listOf(
            u("T", "tesla", "1"), u("mT", "millitesla", "0.001"), u("µT", "microtesla", "0.000001"), u("nT", "nanotesla", "0.000000001"),
            u("G", "gauss", "0.0001"),
        )),
        EngCategory("Magnetic field strength", listOf(
            u("A/m", "ampere per metre", "1"), u("kA/m", "kiloampere per metre", "1000"),
            u("Oe", "oersted", d("1000").divide(PI.multiply(BigDecimal(4), MC), MC)),
        )),
        EngCategory("Magnetic flux", listOf(u("Wb", "weber", "1"), u("mWb", "milliweber", "0.001"), u("µWb", "microweber", "0.000001"), u("Mx", "maxwell", "0.00000001"))),
        EngCategory("Acceleration", listOf(
            u("m/s²", "metre per second squared", "1"), u("g", "standard gravity", "9.80665"), u("ft/s²", "foot per second squared", "0.3048"),
            u("cm/s²", "gal (centimetre per second squared)", "0.01"),
        )),
        EngCategory("Angular speed", listOf(
            u("rad/s", "radian per second", "1"), u("rpm", "revolution per minute", pi(60, 2)),
            u("°/s", "degree per second", pi(180)), u("Hz", "cycle per second", pi(1, 2)),
        )),
        EngCategory("Angular acceleration", listOf(
            u("rad/s²", "radian per second squared", "1"), u("°/s²", "degree per second squared", pi(180)),
            u("rpm/s", "revolution per minute per second", pi(60, 2)), u("rev/s²", "revolution per second squared", pi(1, 2)),
        )),
        EngCategory("Density", listOf(
            u("kg/m³", "kilogram per cubic metre", "1"), u("g/cm³", "gram per cubic centimetre", "1000"), u("kg/L", "kilogram per litre", "1000"),
            u("g/L", "gram per litre", "1"), u("lb/ft³", "pound per cubic foot", "0.45359237", "0.028316846592"),
            u("lb/in³", "pound per cubic inch", "0.45359237", "0.000016387064"),
        )),
        EngCategory("Volume flow", listOf(
            u("m³/s", "cubic metre per second", "1"), u("L/s", "litre per second", "0.001"), u("L/min", "litre per minute", "0.001", "60"),
            u("m³/h", "cubic metre per hour", "1", "3600"), u("gpm", "US gallon per minute", "0.003785411784", "60"),
            u("cfm", "cubic foot per minute", "0.028316846592", "60"),
        )),
        EngCategory("Mass flow", listOf(
            u("kg/s", "kilogram per second", "1"), u("g/s", "gram per second", "0.001"), u("kg/min", "kilogram per minute", "1", "60"),
            u("kg/h", "kilogram per hour", "1", "3600"), u("t/h", "tonne per hour", "1000", "3600"),
            u("lb/s", "pound per second", "0.45359237"), u("lb/min", "pound per minute", "0.45359237", "60"), u("lb/h", "pound per hour", "0.45359237", "3600"),
        )),
        EngCategory("Dynamic viscosity", listOf(u("Pa·s", "pascal second", "1"), u("mPa·s", "millipascal second", "0.001"), u("cP", "centipoise", "0.001"), u("P", "poise", "0.1"))),
        EngCategory("Fuel consumption", listOf(   // base: km per litre. L/100 km is the reciprocal, so it needs custom maths
            u("km/L", "kilometre per litre", "1"),
            EngUnit("L/100km", "litres per 100 km", reciprocal(BigDecimal(100)), reciprocal(BigDecimal(100))),
            u("mpg (US)", "miles per US gallon", "1.609344", "3.785411784"), u("mpg (UK)", "miles per imperial gallon", "1.609344", "4.54609"),
            u("mi/L", "miles per litre", "1.609344"),
        )),
        EngCategory("Illuminance", listOf(u("lx", "lux", "1"), u("klx", "kilolux", "1000"), u("fc", "foot-candle", "1", "0.09290304"), u("phot", "phot", "10000"))),
    )

    /** Domain grouping for the category picker (display order only; indices in [categories] never change). */
    val categoryGroups: List<Pair<String, List<String>>> = listOf(
        "General" to listOf("Length", "Area", "Volume", "Mass", "Time", "Speed", "Acceleration", "Angle", "Angular speed", "Angular acceleration", "Frequency"),
        "Mechanics & energy" to listOf("Force", "Torque", "Pressure", "Energy", "Power", "Density", "Volume flow", "Mass flow", "Dynamic viscosity", "Fuel consumption"),
        "Electrical & magnetic" to listOf("Voltage", "Current", "Resistance", "Conductance", "Capacitance", "Inductance", "Charge", "Resistivity", "Electric field", "Magnetic flux density", "Magnetic field strength", "Magnetic flux"),
        "Light" to listOf("Illuminance"),
        "Thermal" to listOf("Temperature"),
        "Computing" to listOf("Data storage", "Data rate"),
    )

    private fun reciprocal(k: BigDecimal): (BigDecimal) -> BigDecimal = { x ->
        if (x.signum() == 0) throw CalculatorError("Cannot divide by zero")
        k.divide(x, MC)
    }

    /** Quantities used only by the formula solver (everything else it needs is in [categories]). */
    val formulaCategories: List<EngCategory> = listOf(
        EngCategory("Stiffness", listOf(u("N/m", "newton per metre", "1"), u("kN/m", "kilonewton per metre", "1000"), u("N/mm", "newton per millimetre", "1000"), u("lbf/in", "pound-force per inch", "4.4482216152605", "0.0254"), u("lbf/ft", "pound-force per foot", "4.4482216152605", "0.3048"))),
        EngCategory("Second moment of area", listOf(u("m⁴", "metre⁴", "1"), u("cm⁴", "centimetre⁴", "0.00000001"), u("mm⁴", "millimetre⁴", "0.000000000001"), u("in⁴", "inch⁴", d("0.0254").pow(4)), u("ft⁴", "foot⁴", d("0.3048").pow(4)))),
        EngCategory("Amount", listOf(u("mol", "mole", "1"), u("mmol", "millimole", "0.001"), u("kmol", "kilomole", "1000"))),
        EngCategory("Temperature difference", listOf(u("K", "kelvin (difference)", "1"), u("°C", "degree Celsius (difference)", "1"), u("°F", "degree Fahrenheit (difference)", "5", "9"), u("°R", "degree Rankine (difference)", "5", "9"))),
        EngCategory("Specific heat", listOf(u("J/(kg·K)", "joule per kilogram kelvin", "1"), u("kJ/(kg·K)", "kilojoule per kilogram kelvin", "1000"), u("J/(g·K)", "joule per gram kelvin", "1000"), u("cal/(g·K)", "calorie per gram kelvin", "4184"), u("BTU/(lb·°F)", "BTU per pound degree F", "4186.8"))),
    )

    /** Looks a quantity up in the converter categories first, then the formula-only ones. */
    fun quantity(name: String): EngCategory? =
        categories.firstOrNull { it.name == name } ?: formulaCategories.firstOrNull { it.name == name }

    /** CODATA 2022 recommended values; SI-defining constants are exact. Verify against NIST for critical work. */
    val constants: List<PhysConstant> = listOf(
        PhysConstant("c", "Speed of light in vacuum", "299792458", "m/s"),
        PhysConstant("g₀", "Standard gravity", "9.80665", "m/s²"),
        PhysConstant("h", "Planck constant", "6.62607015e-34", "J·s"),
        PhysConstant("e", "Elementary charge", "1.602176634e-19", "C"),
        PhysConstant("k_B", "Boltzmann constant", "1.380649e-23", "J/K"),
        PhysConstant("N_A", "Avogadro constant", "6.02214076e23", "1/mol"),
        PhysConstant("R", "Molar gas constant", "8.314462618", "J/(mol·K)"),
        PhysConstant("G", "Gravitational constant", "6.6743e-11", "m³/(kg·s²)"),
        PhysConstant("σ", "Stefan–Boltzmann constant", "5.670374419e-8", "W/(m²·K⁴)"),
        PhysConstant("ε₀", "Vacuum permittivity", "8.8541878188e-12", "F/m"),
        PhysConstant("μ₀", "Vacuum permeability", "1.25663706127e-6", "N/A²"),
        PhysConstant("m_e", "Electron mass", "9.1093837139e-31", "kg"),
        PhysConstant("m_p", "Proton mass", "1.67262192595e-27", "kg"),
        PhysConstant("atm", "Standard atmosphere", "101325", "Pa"),
        PhysConstant("T₀", "0 °C in kelvin", "273.15", "K"),
    )

    private fun adjusted(x: BigDecimal): Int = x.precision() - x.scale() - 1

    fun convert(value: BigDecimal, category: Int, from: Int, to: Int): BigDecimal {
        val c = categories.getOrNull(category) ?: throw CalculatorError("Unknown category")
        val a = c.units.getOrNull(from) ?: throw CalculatorError("Unknown unit")
        val b = c.units.getOrNull(to) ?: throw CalculatorError("Unknown unit")
        try {
            val base = a.toBase(value)
            if (c.name == "Temperature" && base.signum() < 0) throw CalculatorError("Below absolute zero")
            val out = b.fromBase(base).round(MC)
            if (out.signum() != 0 && Math.abs(adjusted(out)) > 999) throw CalculatorError("Result out of range")
            return out
        } catch (e: ArithmeticException) {
            throw CalculatorError("Invalid conversion")
        }
    }

    private const val SUPERSCRIPT = "⁰¹²³⁴⁵⁶⁷⁸⁹"

    private fun superscript(n: Int): String =
        n.toString().map { if (it == '-') '⁻' else SUPERSCRIPT[it - '0'] }.joinToString("")

    /** Engineering notation: mantissa in [1, 1000) and an exponent that is a multiple of 3. */
    fun engineeringNotation(x: BigDecimal, digits: Int = 6): String {
        if (x.signum() == 0) return "0"
        val r = x.round(MathContext(digits, RoundingMode.HALF_EVEN))
        val exp3 = Math.floorDiv(adjusted(r), 3) * 3
        val mantissa = r.scaleByPowerOfTen(-exp3).stripTrailingZeros().toPlainString()
        return "$mantissa × 10${superscript(exp3)}"
    }
}
