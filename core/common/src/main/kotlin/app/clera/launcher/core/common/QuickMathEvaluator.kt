package app.clera.launcher.core.common

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Safe recursive-descent arithmetic evaluator for CLERA instant search calculations.
 * Supports +, -, *, /, parentheses, unary minus/plus, and decimal numbers.
 * Never uses reflection or script evaluation.
 */
object QuickMathEvaluator {

    private val allowedPattern = Regex("""^[0-9+\-*/().\s×÷]+$""")
    private val operatorPattern = Regex("""[+\-*/×÷]""")

    /**
     * Evaluates [rawExpression] and returns a formatted result string, or null if the input
     * is not a valid arithmetic expression containing at least one operator.
     */
    fun evaluate(rawExpression: String): String? {
        val cleaned = rawExpression
            .trim()
            .replace('×', '*')
            .replace('÷', '/')

        if (cleaned.isEmpty() || !allowedPattern.matches(cleaned)) return null
        if (!operatorPattern.containsMatchIn(cleaned)) return null
        // Avoid treating a single leading negative number like "-5" as a calculation.
        if (cleaned.matches(Regex("""^-\s*\d+(\.\d+)?$"""))) return null

        val parser = Parser(cleaned)
        val result = parser.parseExpression() ?: return null
        if (!parser.isAtEnd()) return null
        if (!result.isFinite()) return null

        return formatNumber(result)
    }

    private fun formatNumber(value: Double): String {
        val normalized = if (value == 0.0) 0.0 else value
        val bd = BigDecimal.valueOf(normalized)
            .setScale(8, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        return bd.toPlainString()
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun isAtEnd(): Boolean {
            skipWhitespace()
            return pos >= input.length
        }

        fun parseExpression(): Double? {
            var left = parseTerm() ?: return null
            while (true) {
                skipWhitespace()
                left = when {
                    match('+') -> left + (parseTerm() ?: return null)
                    match('-') -> left - (parseTerm() ?: return null)
                    else -> return left
                }
            }
        }

        private fun parseTerm(): Double? {
            var left = parseFactor() ?: return null
            while (true) {
                skipWhitespace()
                left = when {
                    match('*') -> left * (parseFactor() ?: return null)
                    match('/') -> {
                        val right = parseFactor() ?: return null
                        if (right == 0.0) return null
                        left / right
                    }
                    else -> return left
                }
            }
        }

        private fun parseFactor(): Double? {
            skipWhitespace()
            if (match('+')) return parseFactor()
            if (match('-')) return (parseFactor() ?: return null).unaryMinus()
            if (match('(')) {
                val value = parseExpression() ?: return null
                skipWhitespace()
                if (!match(')')) return null
                return value
            }
            return parseNumber()
        }

        private fun parseNumber(): Double? {
            skipWhitespace()
            val start = pos
            var hasDot = false
            while (pos < input.length) {
                val c = input[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.' && !hasDot) {
                    hasDot = true
                    pos++
                } else {
                    break
                }
            }
            if (pos == start) return null
            val token = input.substring(start, pos)
            if (token == ".") return null
            return token.toDoubleOrNull()
        }

        private fun match(expected: Char): Boolean {
            if (pos < input.length && input[pos] == expected) {
                pos++
                return true
            }
            return false
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) {
                pos++
            }
        }
    }
}
