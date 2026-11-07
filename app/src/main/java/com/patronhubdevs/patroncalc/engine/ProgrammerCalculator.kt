package com.patronhubdevs.patroncalc.engine

/**
 * Pure-Kotlin key-press state machine for Programmer mode (used by the home-screen widget).
 * Same rules as CalcViewModel's programmer logic; "CLR" clears, "C" is hex digit C.
 * Extra keys for small surfaces: "BASE" and "BITS" cycle the base and word size.
 */
class ProgrammerCalculator(
    var base: String = "DEC",
    var bits: Int = 64,
    var value: Long = 0L,
    var input: String = "0",
    var pending: String? = null,
    var operand: Long? = null,
    var detail: String = "READY",
) {
    val validDigits: String
        get() = "0123456789ABCDEF".take(when (base) { "BIN" -> 2; "OCT" -> 8; "DEC" -> 10; else -> 16 })

    fun displays(): Map<String, String> = Programmer.display(value, bits)

    private fun format(v: Long): String =
        if (base == "DEC") Programmer.signed(v, bits).toString()
        else Programmer.display(v, bits).getValue(base).trimStart('0').ifEmpty { "0" }

    fun changeBase(newBase: String) {
        if (newBase !in Programmer.BASES) return
        base = newBase
        input = format(value)
    }

    fun changeBits(newBits: Int) {
        if (newBits !in Programmer.BITS) return
        bits = newBits
        value = Programmer.unsigned(value, newBits)
        operand = operand?.let { Programmer.unsigned(it, newBits) }
        input = format(value)
    }

    fun press(key: String) {
        try {
            when {
                key == "BASE" -> changeBase(BASE_CYCLE[(BASE_CYCLE.indexOf(base) + 1).mod(BASE_CYCLE.size)])
                key == "BITS" -> changeBits(Programmer.BITS[(Programmer.BITS.indexOf(bits) + 1).mod(Programmer.BITS.size)])
                key == "CLR" -> { value = 0; input = "0"; pending = null; operand = null; detail = "READY" }
                key == "CE" -> { value = 0; input = "0" }
                key == "⌫" -> {
                    input = input.dropLast(1).ifEmpty { "0" }
                    value = Programmer.parseValue(input, base, bits)
                }
                key == "±" -> {
                    value = Programmer.unsigned(-Programmer.signed(value, bits), bits)
                    input = format(value)
                }
                key == "NOT" -> { value = Programmer.operate(value, "NOT", bits = bits); input = format(value) }
                key in BINARY_OPS -> {
                    operand = value; pending = key
                    input = "0"; value = 0
                    detail = "PROGRAMMER • $key"
                }
                key == "=" -> pending?.let { op ->
                    value = Programmer.operate(operand ?: 0L, op, value, bits)
                    input = format(value)
                    pending = null; operand = null
                }
                key == "(" || key == ")" -> detail = "PARENTHESES ARE NOT USED IN PROGRAMMER MODE"
                key == "00" || (key.length == 1 && key[0].uppercaseChar() in "0123456789ABCDEF") -> {
                    if (key != "00" && key !in validDigits) return
                    val candidate = (if (input != "0") input else "") + key
                    if (candidate.length > 68) throw ProgrammerError("Input too long")
                    value = Programmer.parseValue(candidate, base, bits)
                    input = candidate
                }
            }
        } catch (e: ProgrammerError) {
            detail = "ERROR: " + (e.message ?: "").uppercase()
        }
    }

    companion object {
        val BASE_CYCLE = listOf("HEX", "DEC", "OCT", "BIN")
        private val BINARY_OPS = setOf("AND", "OR", "XOR", "<<", ">>", "+", "-", "*", "/", "%")
    }
}
