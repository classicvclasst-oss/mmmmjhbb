package com.example.domain

import kotlin.math.pow

object SafeMathEvaluator {

    fun evaluate(expression: String): Double {
        val cleaned = expression.replace(" ", "")
        if (cleaned.isEmpty()) throw IllegalArgumentException("Empty expression")
        val parser = Parser(cleaned)
        val result = parser.parseExpression()
        if (parser.pos < cleaned.length) {
            throw IllegalArgumentException("Unexpected character '${cleaned[parser.pos]}'")
        }
        return result
    }

    private class Parser(private val str: String) {
        var pos = 0

        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < str.length) {
                when (str[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> return x
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (pos < str.length) {
                when (str[pos]) {
                    '*' -> { pos++; x *= parsePower() }
                    '/' -> {
                        pos++
                        val divisor = parsePower()
                        if (divisor == 0.0) throw ArithmeticException("Division by zero")
                        x /= divisor
                    }
                    '%' -> {
                        pos++
                        val divisor = parsePower()
                        if (divisor == 0.0) throw ArithmeticException("Modulo by zero")
                        x %= divisor
                    }
                    else -> return x
                }
            }
            return x
        }

        private fun parsePower(): Double {
            val base = parseFactor()
            if (pos < str.length && str[pos] == '^') {
                pos++
                val exp = parsePower()
                return base.pow(exp)
            }
            return base
        }

        private fun parseFactor(): Double {
            if (pos < str.length && str[pos] == '+') {
                pos++
                return parseFactor()
            }
            if (pos < str.length && str[pos] == '-') {
                pos++
                return -parseFactor()
            }

            if (pos < str.length && str[pos] == '(') {
                pos++
                val x = parseExpression()
                if (pos >= str.length || str[pos] != ')') {
                    throw IllegalArgumentException("Missing closing parenthesis")
                }
                pos++
                return x
            }

            val start = pos
            while (pos < str.length && (str[pos] in '0'..'9' || str[pos] == '.')) {
                pos++
            }
            if (start == pos) {
                throw IllegalArgumentException("Invalid syntax at position $pos")
            }
            return str.substring(start, pos).toDouble()
        }
    }
}
