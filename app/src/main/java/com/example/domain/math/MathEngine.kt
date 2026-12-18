package com.example.domain.math

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.acosh
import kotlin.math.asin
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.atanh
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.E
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

object MathEngine {

    sealed class EvalResult {
        data class Success(val value: Double, val formatted: String, val fraction: String? = null) : EvalResult()
        data class Error(val message: String) : EvalResult()
    }

    fun evaluate(
        rawExpression: String,
        isRadians: Boolean = false,
        variables: Map<String, Double> = emptyMap()
    ): EvalResult {
        val cleaned = preprocessExpression(rawExpression)
        if (cleaned.isEmpty()) return EvalResult.Error("Bo‘sh ifoda")

        return try {
            val tokens = tokenize(cleaned, variables)
            val parser = Parser(tokens, isRadians, variables)
            val value = parser.parseExpression()
            if (parser.hasRemaining()) {
                return EvalResult.Error("Noto‘g‘ri sintaksis")
            }
            if (value.isNaN() || value.isInfinite()) {
                return EvalResult.Error("Xato")
            }
            val normalized = if (abs(value) < 1e-15) 0.0 else value
            val formatted = formatNumber(normalized)
            val fraction = toFractionString(normalized)
            EvalResult.Success(normalized, formatted, fraction)
        } catch (e: ArithmeticException) {
            EvalResult.Error(e.message ?: "Xato")
        } catch (_: Exception) {
            EvalResult.Error("Xato")
        }
    }

    fun evaluateRepeat(
        currentValue: Double,
        operator: String,
        operand: Double
    ): EvalResult {
        val next = when (operator) {
            "+" -> currentValue + operand
            "-", "−" -> currentValue - operand
            "*", "×" -> currentValue * operand
            "/", "÷" -> if (operand == 0.0) return EvalResult.Error("0 ga bo‘lib bo‘lmaydi") else currentValue / operand
            "^" -> currentValue.pow(operand)
            else -> return EvalResult.Error("Xato")
        }
        if (next.isNaN() || next.isInfinite()) return EvalResult.Error("Xato")
        val normalized = if (abs(next) < 1e-15) 0.0 else next
        return EvalResult.Success(normalized, formatNumber(normalized), toFractionString(normalized))
    }

    fun preprocessExpression(expr: String): String {
        var s = expr.trim()
            .replace(",", "")
            .replace(" ", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace("²", "^2")
            .replace("³", "^3")
            .replace("√(", "sqrt(")
            .replace("√", "sqrt")

        // Balance unclosed parentheses gracefully for live preview / '=' convenience
        var openCount = 0
        var closeCount = 0
        for (ch in s) {
            if (ch == '(') openCount++
            else if (ch == ')') closeCount++
        }
        if (openCount > closeCount) {
            s += ")".repeat(openCount - closeCount)
        }
        return s
    }

    fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Xato"
        val clean = if (abs(value) < 1e-13) 0.0 else value
        val absVal = abs(clean)

        if (absVal != 0.0 && (absVal >= 1e12 || absVal < 1e-9)) {
            val sciSymbols = DecimalFormatSymbols(Locale.US)
            val sciFormat = DecimalFormat("0.######E0", sciSymbols)
            return sciFormat.format(clean)
        }

        // Round floating point noise at 11 significant fractional digits
        val roundedLong = clean.roundToLong()
        if (abs(clean - roundedLong.toDouble()) < 1e-11 && absVal < 9e15) {
            val intSymbols = DecimalFormatSymbols(Locale.US)
            val intFormat = DecimalFormat("#,##0", intSymbols)
            return intFormat.format(roundedLong)
        }

        val symbols = DecimalFormatSymbols(Locale.US)
        val df = DecimalFormat("#,##0.##########", symbols)
        return df.format(clean)
    }

    fun toFractionString(value: Double, maxDenominator: Int = 1000): String? {
        if (value.isNaN() || value.isInfinite()) return null
        val absVal = abs(value)
        if (absVal > 10000.0 || absVal < 1e-6) return null
        val whole = floor(absVal).toLong()
        val frac = absVal - whole
        if (frac < 1e-7 || abs(1.0 - frac) < 1e-7) return null

        // Continued fraction approximation
        var h1 = 1L
        var h2 = 0L
        var k1 = 0L
        var k2 = 1L
        var b = frac
        var iterations = 0
        while (iterations < 24) {
            val a = floor(b).toLong()
            val auxH = h1
            h1 = a * h1 + h2
            h2 = auxH
            val auxK = k1
            k1 = a * k1 + k2
            k2 = auxK
            if (k1 > maxDenominator) break
            val approx = h1.toDouble() / k1.toDouble()
            if (abs(frac - approx) < 1e-7) {
                val num = whole * k1 + h1
                val sign = if (value < 0) "-" else ""
                return "$sign$num/$k1"
            }
            val rem = b - a
            if (rem < 1e-12) break
            b = 1.0 / rem
            iterations++
        }
        return null
    }

    private sealed class Token {
        data class Number(val value: Double) : Token()
        data class Identifier(val name: String) : Token()
        data class Operator(val symbol: String) : Token()
        data object LeftParen : Token()
        data object RightParen : Token()
        data object Comma : Token()
        data object Percent : Token()
        data object Factorial : Token()
    }

    private fun tokenize(input: String, variables: Map<String, Double>): List<Token> {
        val rawTokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    while (i < input.length && (input[i].isDigit() || input[i] == '.')) {
                        i++
                    }
                    // Handle scientific E notation (e.g., 1.5E6 or 2e-3)
                    if (i < input.length && (input[i] == 'E' || (input[i] == 'e' && i + 1 < input.length && (input[i + 1].isDigit() || input[i + 1] == '+' || input[i + 1] == '-')))) {
                        i++
                        if (i < input.length && (input[i] == '+' || input[i] == '-')) {
                            i++
                        }
                        while (i < input.length && input[i].isDigit()) {
                            i++
                        }
                    }
                    val num = input.substring(start, i).toDoubleOrNull()
                        ?: throw IllegalArgumentException("Noto‘g‘ri son")
                    rawTokens.add(Token.Number(num))
                }
                ch.isLetter() || ch == '_' -> {
                    val start = i
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) {
                        i++
                    }
                    val name = input.substring(start, i)
                    when (name.lowercase(Locale.US)) {
                        "pi" -> rawTokens.add(Token.Number(PI))
                        "e" -> {
                            if (variables.containsKey("e")) {
                                rawTokens.add(Token.Identifier("e"))
                            } else {
                                rawTokens.add(Token.Number(E))
                            }
                        }
                        "rand" -> rawTokens.add(Token.Number(Math.random()))
                        else -> rawTokens.add(Token.Identifier(name))
                    }
                }
                ch == '(' -> {
                    rawTokens.add(Token.LeftParen)
                    i++
                }
                ch == ')' -> {
                    rawTokens.add(Token.RightParen)
                    i++
                }
                ch == ',' -> {
                    rawTokens.add(Token.Comma)
                    i++
                }
                ch == '%' -> {
                    rawTokens.add(Token.Percent)
                    i++
                }
                ch == '!' -> {
                    rawTokens.add(Token.Factorial)
                    i++
                }
                ch in charArrayOf('+', '-', '*', '/', '^') -> {
                    rawTokens.add(Token.Operator(ch.toString()))
                    i++
                }
                else -> throw IllegalArgumentException("Noma'lum belgi: $ch")
            }
        }

        // Insert implicit multiplication where mathematically unambiguous
        val result = mutableListOf<Token>()
        for (idx in rawTokens.indices) {
            val current = rawTokens[idx]
            if (idx > 0) {
                val prev = rawTokens[idx - 1]
                val prevEndsValue = prev is Token.Number || prev is Token.RightParen ||
                    prev is Token.Percent || prev is Token.Factorial ||
                    (prev is Token.Identifier && !isFunctionName(prev.name, variables))
                val currStartsValue = current is Token.Number || current is Token.LeftParen ||
                    current is Token.Identifier
                if (prevEndsValue && currStartsValue) {
                    result.add(Token.Operator("*"))
                }
            }
            result.add(current)
        }
        return result
    }

    private fun isFunctionName(name: String, variables: Map<String, Double>): Boolean {
        if (variables.containsKey(name)) return false
        return name.lowercase(Locale.US) in setOf(
            "sin", "cos", "tan", "asin", "acos", "atan",
            "sinh", "cosh", "tanh", "asinh", "acosh", "atanh",
            "ln", "log", "log10", "log2", "sqrt", "cbrt",
            "abs", "exp", "pow10", "yroot", "logy", "round", "floor"
        )
    }

    private class Parser(
        private val tokens: List<Token>,
        private val isRadians: Boolean,
        private val variables: Map<String, Double>
    ) {
        private var pos = 0

        fun hasRemaining(): Boolean = pos < tokens.size

        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                val op = (peek() as? Token.Operator)?.symbol
                if (op == "+" || op == "-") {
                    consume()
                    // Smart calculator percentage: e.g. 200 + 10% = 220
                    val rightStart = pos
                    val right = parseTermWithPercentBase(left)
                    left = if (op == "+") left + right else left - right
                    if (rightStart == pos) throw IllegalStateException("Expected term")
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTermWithPercentBase(base: Double): Double {
            // Check if the immediate next factor ends with '%' and has no multiplicative chain
            val savedPos = pos
            val valWithoutPct = parseTerm()
            // Wait: if '%' was already consumed inside parsePostfix, check if raw token at pos-1 was Percent
            // Only apply base * (x / 100) when the term is a simple percentage like "10%"
            if (pos > savedPos && tokens[pos - 1] is Token.Percent && (pos - savedPos) <= 3) {
                return base * valWithoutPct
            }
            return valWithoutPct
        }

        private fun parseTerm(): Double {
            var left = parseUnary()
            while (true) {
                val op = (peek() as? Token.Operator)?.symbol
                if (op == "*" || op == "/") {
                    consume()
                    val right = parseUnary()
                    left = if (op == "*") {
                        left * right
                    } else {
                        if (right == 0.0) throw ArithmeticException("0 ga bo‘lib bo‘lmaydi")
                        left / right
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            val op = (peek() as? Token.Operator)?.symbol
            if (op == "+") {
                consume()
                return parseUnary()
            }
            if (op == "-") {
                consume()
                return -parseUnary()
            }
            return parsePower()
        }

        private fun parsePower(): Double {
            val base = parsePostfix()
            val op = (peek() as? Token.Operator)?.symbol
            if (op == "^") {
                consume()
                val exponent = parseUnary()
                return base.pow(exponent)
            }
            return base
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (true) {
                when (peek()) {
                    is Token.Percent -> {
                        consume()
                        value /= 100.0
                    }
                    is Token.Factorial -> {
                        consume()
                        value = factorial(value)
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): Double {
            return when (val token = peek()) {
                is Token.Number -> {
                    consume()
                    token.value
                }
                is Token.LeftParen -> {
                    consume()
                    val expr = parseExpression()
                    if (peek() is Token.RightParen) {
                        consume()
                    }
                    expr
                }
                is Token.Identifier -> {
                    consume()
                    val name = token.name
                    if (variables.containsKey(name) && peek() !is Token.LeftParen) {
                        return variables[name]!!
                    }
                    val args = mutableListOf<Double>()
                    if (peek() is Token.LeftParen) {
                        consume()
                        if (peek() !is Token.RightParen) {
                            args.add(parseExpression())
                            while (peek() is Token.Comma) {
                                consume()
                                args.add(parseExpression())
                            }
                        }
                        if (peek() is Token.RightParen) {
                            consume()
                        }
                    } else {
                        // Allow e.g. sqrt 9 without parens
                        args.add(parseUnary())
                    }
                    evaluateFunction(name.lowercase(Locale.US), args)
                }
                else -> throw IllegalArgumentException("Kutilmagan belgi")
            }
        }

        private fun toRad(angle: Double): Double = if (isRadians) angle else Math.toRadians(angle)
        private fun fromRad(rad: Double): Double = if (isRadians) rad else Math.toDegrees(rad)

        private fun evaluateFunction(name: String, args: List<Double>): Double {
            val x = args.firstOrNull() ?: throw IllegalArgumentException("Argument yetishmayapti")
            return when (name) {
                "sin" -> sin(toRad(x))
                "cos" -> cos(toRad(x))
                "tan" -> {
                    val r = toRad(x)
                    if (abs(cos(r)) < 1e-12) throw ArithmeticException("Aniqlanmagan")
                    tan(r)
                }
                "asin" -> {
                    if (x < -1.0 || x > 1.0) throw ArithmeticException("Noto‘g‘ri oraliq")
                    fromRad(asin(x))
                }
                "acos" -> {
                    if (x < -1.0 || x > 1.0) throw ArithmeticException("Noto‘g‘ri oraliq")
                    fromRad(acos(x))
                }
                "atan" -> fromRad(atan(x))
                "sinh" -> sinh(x)
                "cosh" -> cosh(x)
                "tanh" -> tanh(x)
                "asinh" -> asinh(x)
                "acosh" -> {
                    if (x < 1.0) throw ArithmeticException("Noto‘g‘ri oraliq")
                    acosh(x)
                }
                "atanh" -> {
                    if (x <= -1.0 || x >= 1.0) throw ArithmeticException("Noto‘g‘ri oraliq")
                    atanh(x)
                }
                "ln" -> {
                    if (x <= 0.0) throw ArithmeticException("Manfiy logarifm")
                    ln(x)
                }
                "log", "log10" -> {
                    if (x <= 0.0) throw ArithmeticException("Manfiy logarifm")
                    log10(x)
                }
                "log2" -> {
                    if (x <= 0.0) throw ArithmeticException("Manfiy logarifm")
                    log2(x)
                }
                "logy" -> {
                    val base = args.getOrNull(1) ?: 10.0
                    if (x <= 0.0 || base <= 0.0 || base == 1.0) throw ArithmeticException("Noto‘g‘ri asos")
                    log(x, base)
                }
                "sqrt" -> {
                    if (x < 0.0) throw ArithmeticException("Manfiy ildiz")
                    sqrt(x)
                }
                "cbrt" -> cbrt(x)
                "yroot" -> {
                    val y = args.getOrNull(1) ?: 2.0
                    if (y == 0.0) throw ArithmeticException("0-darajali ildiz yo‘q")
                    if (x < 0.0 && y % 2.0 == 0.0) throw ArithmeticException("Manfiy ildiz")
                    if (x < 0.0) -((-x).pow(1.0 / y)) else x.pow(1.0 / y)
                }
                "abs" -> abs(x)
                "exp" -> exp(x)
                "pow10" -> 10.0.pow(x)
                "round" -> round(x)
                "floor" -> floor(x)
                else -> throw IllegalArgumentException("Noma'lum funksiya: $name")
            }
        }

        private fun factorial(n: Double): Double {
            if (n < 0 || n > 170 || abs(n - round(n)) > 1e-9) {
                throw ArithmeticException("Faktorial faqat musbat butun sonlar uchun")
            }
            val intN = round(n).toInt()
            var acc = 1.0
            for (k in 2..intN) {
                acc *= k
            }
            return acc
        }
    }
}
