package app.plainsum.calculator

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.cosh
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tanh

enum class CalcError { Syntax, DivideByZero, Undefined, TooLarge }

class CalcException(val error: CalcError) : Exception(error.name)

/** Works out [expression], written with the symbols on the keys. Missing closing brackets are assumed. */
fun evaluate(expression: String, degrees: Boolean = true, ans: Double = 0.0): Double =
    Parser(expression, degrees, ans).parse()

/** Shows up to 12 significant digits, which hides the rounding noise in the last few digits of a Double. */
fun formatNumber(value: Double): String {
    if (value == 0.0) return "0"
    val rounded = BigDecimal(value).round(MathContext(12)).stripTrailingZeros()
    val exponent = rounded.precision() - rounded.scale() - 1
    val text = if (exponent in -7..11) {
        rounded.toPlainString()
    } else {
        rounded.movePointLeft(exponent).stripTrailingZeros().toPlainString() + "E" + exponent
    }
    return text.replace('-', '−')
}

private fun fail(error: CalcError): Nothing = throw CalcException(error)

private val functions = listOf(
    "sin⁻¹(", "cos⁻¹(", "tan⁻¹(", "sinh(", "cosh(", "tanh(", "sin(", "cos(", "tan(", "ln(", "log(", "√(", "∛(", "abs(",
)

/** Recursive descent, loosest binding first: sum, product, unary minus, power, postfix, atom. */
private class Parser(private val text: String, private val degrees: Boolean, private val ans: Double) {
    private var pos = 0

    /** True while the value just read is a bare percentage, so 200+10% can mean 220. */
    private var isPercent = false

    fun parse(): Double {
        val value = sum()
        if (pos < text.length) fail(CalcError.Syntax)
        return value
    }

    private fun take(symbol: String): Boolean {
        if (!text.startsWith(symbol, pos)) return false
        pos += symbol.length
        return true
    }

    private fun checked(value: Double): Double = when {
        value.isNaN() -> fail(CalcError.Undefined)
        value.isInfinite() -> fail(CalcError.TooLarge)
        else -> value
    }

    private fun sum(): Double {
        var left = product()
        while (true) {
            val sign = if (take("+")) 1 else if (take("−")) -1 else return left
            var right = product()
            if (isPercent) right = checked(left * right)
            left = add(left, sign * right)
            isPercent = false
        }
    }

    /** Adds in decimal, so 1.0000000001−1 is exact, and drops leftovers too small to be real. */
    private fun add(a: Double, b: Double): Double {
        val total = checked(BigDecimal.valueOf(a).add(BigDecimal.valueOf(b)).toDouble())
        return if (abs(total) < 1e-15 * max(abs(a), abs(b))) 0.0 else total
    }

    private fun product(): Double {
        var left = unary()
        while (true) {
            left = when {
                take("×") -> checked(left * unary())
                take("÷") -> divide(left, unary())
                pos < text.length && text[pos] !in "+−)" -> checked(left * power())
                else -> return left
            }
            isPercent = false
        }
    }

    private fun divide(a: Double, b: Double): Double =
        if (b == 0.0) fail(CalcError.DivideByZero) else checked(a / b)

    private fun unary(): Double = if (take("−")) -unary() else power()

    private fun power(): Double {
        val base = postfix()
        if (!take("^")) return base
        val exponent = unary()
        isPercent = false
        if (base == 0.0 && exponent == 0.0) fail(CalcError.Undefined)
        if (base == 0.0 && exponent < 0) fail(CalcError.DivideByZero)
        return checked(base.pow(exponent))
    }

    private fun postfix(): Double {
        var value = atom()
        isPercent = false
        while (true) {
            value = when {
                take("²") -> checked(value * value)
                take("⁻¹") -> divide(1.0, value)
                take("!") -> factorial(value)
                take("%") -> { isPercent = true; value / 100 }
                else -> return value
            }
            if (text[pos - 1] != '%') isPercent = false
        }
    }

    private fun factorial(n: Double): Double {
        if (n < 0 || n != Math.floor(n)) fail(CalcError.Undefined)
        if (n > 170) fail(CalcError.TooLarge)
        return (2..n.toInt()).fold(1.0) { product, i -> product * i }
    }

    private fun atom(): Double {
        if (take("(")) return bracketed()
        functions.firstOrNull { take(it) }?.let { return checked(call(it, bracketed())) }
        if (take("Ans")) return ans
        if (take("π")) return Math.PI
        if (take("e")) return Math.E
        val number = Regex("""(\d+\.?\d*|\.\d+)(E−?\d+)?""").matchAt(text, pos) ?: fail(CalcError.Syntax)
        pos = number.range.last + 1
        if (text.startsWith(".", pos)) fail(CalcError.Syntax) // 1.2.3 is a typo, not 1.2 × .3
        return checked(number.value.replace('−', '-').toDouble())
    }

    private fun bracketed(): Double {
        val value = sum()
        if (!take(")") && pos < text.length) fail(CalcError.Syntax)
        return value
    }

    private fun call(name: String, x: Double): Double = when (name) {
        "sin(" -> sine(x)
        "cos(" -> cosine(x)
        "tan(" -> cosine(x).let { if (it == 0.0) fail(CalcError.Undefined) else sine(x) / it }
        "sin⁻¹(" -> fromRadians(Math.asin(x))
        "cos⁻¹(" -> fromRadians(Math.acos(x))
        "tan⁻¹(" -> fromRadians(Math.atan(x))
        "sinh(" -> sinh(x)
        "cosh(" -> cosh(x)
        "tanh(" -> tanh(x)
        "ln(" -> if (x <= 0) fail(CalcError.Undefined) else ln(x)
        "log(" -> if (x <= 0) fail(CalcError.Undefined) else log10(x)
        "√(" -> sqrt(x)
        "∛(" -> cbrt(x)
        else -> abs(x)
    }

    private fun fromRadians(x: Double) = if (degrees) Math.toDegrees(x) else x

    private fun sine(x: Double): Double {
        if (degrees) return if (x % 180 == 0.0) 0.0 else sin(Math.toRadians(x % 360))
        return withoutNoise(sin(x), x)
    }

    private fun cosine(x: Double): Double {
        if (degrees) return if (abs(x % 180) == 90.0) 0.0 else Math.cos(Math.toRadians(x % 360))
        return withoutNoise(Math.cos(x), x)
    }

    /** π can't be stored exactly, so sin(π) comes out near 1E−16. Tiny inputs keep their tiny sines. */
    private fun withoutNoise(value: Double, x: Double): Double =
        if (abs(x) > 1 && abs(value) < min(1e-15 * abs(x), 1e-9)) 0.0 else value
}
