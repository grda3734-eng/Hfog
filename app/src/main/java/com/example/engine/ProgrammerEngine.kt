package com.example.engine

enum class NumberBase(val radix: Int, val label: String) {
    HEX(16, "HEX"),
    DEC(10, "DEC"),
    OCT(8, "OCT"),
    BIN(2, "BIN"),
}

enum class WordSize(val bits: Int, val label: String, val mask: Long) {
    QWORD(64, "QWORD (64-bit)", -1L),
    DWORD(32, "DWORD (32-bit)", 0xFFFFFFFFL),
    WORD(16, "WORD (16-bit)", 0xFFFFL),
    BYTE(8, "BYTE (8-bit)", 0xFFL),
}

enum class BitwiseOp(val symbol: String) {
    NONE(""),
    ADD("+"),
    SUB("-"),
    MUL("×"),
    DIV("÷"),
    MOD("MOD"),
    AND("AND"),
    OR("OR"),
    XOR("XOR"),
    NAND("NAND"),
    NOR("NOR"),
    SHL("<<"),
    SHR(">>"),
}

object ProgrammerEngine {

    fun maskValue(value: Long, wordSize: WordSize, signed: Boolean): Long {
        val masked = value and wordSize.mask
        if (!signed || wordSize == WordSize.QWORD) return masked
        val signBit = 1L shl (wordSize.bits - 1)
        return if ((masked and signBit) != 0L) {
            masked or wordSize.mask.inv()
        } else {
            masked
        }
    }

    fun applyBinaryOp(
        a: Long,
        b: Long,
        op: BitwiseOp,
        wordSize: WordSize,
        signed: Boolean,
    ): Result<Long> {
        val left = maskValue(a, wordSize, signed)
        val right = maskValue(b, wordSize, signed)
        val raw = when (op) {
            BitwiseOp.NONE -> right
            BitwiseOp.ADD -> left + right
            BitwiseOp.SUB -> left - right
            BitwiseOp.MUL -> left * right
            BitwiseOp.DIV -> {
                if (right == 0L) return Result.failure(ArithmeticException("Division by zero"))
                if (signed) left / right else java.lang.Long.divideUnsigned(left and wordSize.mask, right and wordSize.mask)
            }
            BitwiseOp.MOD -> {
                if (right == 0L) return Result.failure(ArithmeticException("Modulo by zero"))
                if (signed) left % right else java.lang.Long.remainderUnsigned(left and wordSize.mask, right and wordSize.mask)
            }
            BitwiseOp.AND -> left and right
            BitwiseOp.OR -> left or right
            BitwiseOp.XOR -> left xor right
            BitwiseOp.NAND -> (left and right).inv()
            BitwiseOp.NOR -> (left or right).inv()
            BitwiseOp.SHL -> (left and wordSize.mask) shl (right.toInt() and 63)
            BitwiseOp.SHR -> {
                val shift = right.toInt() and 63
                if (signed) left shr shift else (left and wordSize.mask) ushr shift
            }
        }
        return Result.success(maskValue(raw, wordSize, signed))
    }

    fun rotateLeft(value: Long, wordSize: WordSize, signed: Boolean): Long {
        val masked = value and wordSize.mask
        val bits = wordSize.bits
        val rotated = ((masked shl 1) or (masked ushr (bits - 1))) and wordSize.mask
        return maskValue(rotated, wordSize, signed)
    }

    fun rotateRight(value: Long, wordSize: WordSize, signed: Boolean): Long {
        val masked = value and wordSize.mask
        val bits = wordSize.bits
        val rotated = ((masked ushr 1) or (masked shl (bits - 1))) and wordSize.mask
        return maskValue(rotated, wordSize, signed)
    }

    fun toggleBit(value: Long, bitIndex: Int, wordSize: WordSize, signed: Boolean): Long {
        if (bitIndex !in 0 until wordSize.bits) return value
        val toggled = value xor (1L shl bitIndex)
        return maskValue(toggled, wordSize, signed)
    }

    fun formatInBase(value: Long, base: NumberBase, wordSize: WordSize, signed: Boolean): String {
        val unsignedBits = value and wordSize.mask
        return when (base) {
            NumberBase.HEX -> {
                val hex = java.lang.Long.toHexString(unsignedBits).uppercase()
                hex.reversed().chunked(4).joinToString(" ").reversed()
            }
            NumberBase.DEC -> {
                if (signed) {
                    maskValue(value, wordSize, true).toString()
                } else {
                    java.lang.Long.toUnsignedString(unsignedBits)
                }
            }
            NumberBase.OCT -> {
                java.lang.Long.toOctalString(unsignedBits)
                    .reversed().chunked(3).joinToString(" ").reversed()
            }
            NumberBase.BIN -> {
                val bin = java.lang.Long.toBinaryString(unsignedBits)
                val paddedLen = ((bin.length + 3) / 4) * 4
                bin.padStart(paddedLen, '0').chunked(4).joinToString(" ")
            }
        }
    }

    fun parseInBase(text: String, base: NumberBase, wordSize: WordSize, signed: Boolean): Long? {
        val cleaned = text.replace(" ", "").trim()
        if (cleaned.isEmpty() || cleaned == "-") return 0L
        return try {
            val parsed = if (base == NumberBase.DEC && signed) {
                cleaned.toLong(10)
            } else {
                java.lang.Long.parseUnsignedLong(cleaned, base.radix)
            }
            maskValue(parsed, wordSize, signed)
        } catch (_: NumberFormatException) {
            null
        }
    }
}
