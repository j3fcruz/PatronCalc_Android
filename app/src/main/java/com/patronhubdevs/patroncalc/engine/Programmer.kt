package com.patronhubdevs.patroncalc.engine

import java.math.BigInteger

class ProgrammerError(message: String) : IllegalArgumentException(message)

/**
 * Fixed-width two's-complement integer arithmetic (8/16/32/64 bit).
 * Values are carried as the raw bit pattern in a Long, masked to the word size.
 * Port of PatronCalc desktop programmer.py.
 */
object Programmer {
    val BITS = intArrayOf(8, 16, 32, 64)
    val BASES = mapOf("HEX" to 16, "DEC" to 10, "OCT" to 8, "BIN" to 2)
    private val DIGITS = Regex("-?[0-9a-fA-F]+")

    private fun check(bits: Int) { if (bits !in BITS) throw ProgrammerError("Unsupported word size") }
    private fun mask(bits: Int): Long = if (bits == 64) -1L else (1L shl bits) - 1

    fun unsigned(value: Long, bits: Int = 64): Long { check(bits); return value and mask(bits) }

    fun signed(value: Long, bits: Int = 64): Long {
        val u = unsigned(value, bits)
        return if (bits == 64) u else if (u and (1L shl (bits - 1)) != 0L) u - (1L shl bits) else u
    }

    fun display(value: Long, bits: Int = 64): Map<String, String> {
        val u = unsigned(value, bits)
        return mapOf(
            "HEX" to java.lang.Long.toHexString(u).uppercase().padStart(bits / 4, '0'),
            "DEC" to signed(u, bits).toString(),
            "OCT" to java.lang.Long.toOctalString(u).padStart((bits + 2) / 3, '0'),
            "BIN" to java.lang.Long.toBinaryString(u).padStart(bits, '0'),
        )
    }

    fun parseValue(text: String, base: String = "DEC", bits: Int = 64): Long {
        val radix = BASES[base] ?: throw ProgrammerError("Invalid base")
        if (text.isBlank() || text.length > 90) throw ProgrammerError("Invalid integer")
        val s = text.trim().replace("_", "")
        if (!DIGITS.matches(s)) throw ProgrammerError("Invalid digits")
        val big = try { BigInteger(s, radix) } catch (e: NumberFormatException) {
            throw ProgrammerError("Digit not valid for this base")
        }
        return unsigned(big.toLong(), bits)   // toLong() keeps the low 64 bits (two's complement)
    }

    fun operate(a: Long, op: String, b: Long? = null, bits: Int = 64): Long {
        check(bits)
        val x = unsigned(a, bits)
        if (op == "NOT") return unsigned(x.inv(), bits)
        val y = b?.let { unsigned(it, bits) } ?: throw ProgrammerError("Missing operand")
        return when (op) {
            "AND" -> x and y
            "OR" -> x or y
            "XOR" -> x xor y
            "+" -> unsigned(x + y, bits)
            "-" -> unsigned(x - y, bits)
            "*" -> unsigned(x * y, bits)
            "<<", ">>" -> {
                if (java.lang.Long.compareUnsigned(y, bits.toLong()) >= 0)
                    throw ProgrammerError("Shift count must be less than word size")
                val s = y.toInt()
                unsigned(if (op == "<<") x shl s else x ushr s, bits)
            }
            "/" -> {
                if (y == 0L) throw ProgrammerError("Cannot divide by zero")
                unsigned(signed(x, bits) / signed(y, bits), bits)   // truncates toward zero
            }
            "%" -> {
                if (y == 0L) throw ProgrammerError("Cannot divide by zero")
                java.lang.Long.remainderUnsigned(x, y)
            }
            else -> throw ProgrammerError("Unknown operation")
        }
    }
}
