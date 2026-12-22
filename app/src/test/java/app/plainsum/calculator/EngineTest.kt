package app.plainsum.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EngineTest {
    private fun check(expected: String, expression: String, degrees: Boolean = true, ans: Double = 0.0) =
        assertEquals(expression, expected, formatNumber(evaluate(expression, degrees, ans)))

    private fun fails(expected: CalcError, expression: String, degrees: Boolean = true) =
        assertEquals(expression, expected, assertThrows(expression, CalcException::class.java) { evaluate(expression, degrees) }.error)

    @Test fun `multiplies before adding`() = check("14", "2+3×4")
    @Test fun `works left to right`() { check("5", "10−3−2"); check("2", "12÷3÷2") }
    @Test fun `brackets go first`() = check("20", "(2+3)×4")
    @Test fun `closes missing brackets`() = check("20", "4×(2+3")
    @Test fun `powers group from the right`() = check("512", "2^3^2")
    @Test fun `minus applies after a power`() { check("−4", "−2^2"); check("−4", "−2²"); check("4", "(−2)²") }
    @Test fun `allows a negative exponent`() = check("0.25", "2^−2")
    @Test fun `allows minus after an operator`() = check("−6", "2×−3")
    @Test fun `multiplies when the sign is left out`() {
        check("6", "2(3)"); check("6.28318530718", "2π"); check("1", "2sin(30)"); check("20", "(2+3)(4)")
    }
    @Test fun `postfix keys`() { check("120", "5!"); check("1", "0!"); check("0.25", "4⁻¹"); check("27", "3^3") }
    @Test fun `percent of the number before it`() {
        check("220", "200+10%"); check("180", "200−10%"); check("20", "200×10%"); check("0.5", "50%")
        check("100.2", "100+2×10%")
    }
    @Test fun `roots and size`() { check("3", "√(9)"); check("−2", "∛(−8)"); check("5", "abs(−5)") }
    @Test fun `logs`() { check("3", "log(1000)"); check("1", "ln(e)") }
    @Test fun `scientific entry`() { check("1500", "1.5E3"); check("0.0015", "1.5E−3") }
    @Test fun `uses the last answer`() = check("14", "Ans×2", ans = 7.0)
    @Test fun `trig in degrees is exact at the familiar angles`() {
        check("0.5", "sin(30)"); check("0", "sin(180)"); check("0", "cos(90)"); check("0.5", "cos(60)"); check("1", "tan(45)")
        check("30", "sin⁻¹(0.5)"); check("60", "cos⁻¹(0.5)"); check("45", "tan⁻¹(1)")
    }
    @Test fun `trig in radians`() {
        check("0", "sin(π)", degrees = false); check("−1", "cos(π)", degrees = false)
        check("0", "cos(π÷2)", degrees = false); check("0.785398163397", "tan⁻¹(1)", degrees = false)
        check("1E−20", "sin(1E−20)", degrees = false)
    }
    @Test fun `hyperbolic functions ignore the angle unit`() {
        check("0", "sinh(0)"); check("1", "cosh(0)"); check("0.761594155956", "tanh(1)")
    }
    @Test fun `hides binary rounding noise`() { check("0.3", "0.1+0.2"); check("0", "0.1+0.2−0.3") }
    @Test fun `keeps small real differences`() = check("1E−10", "1.0000000001−1")

    @Test fun `reports bad input`() {
        for (s in listOf("", "2+", "×2", "()", "1.2.3", ".", "2)", "sin(", "foo", "2E")) fails(CalcError.Syntax, s)
    }
    @Test fun `reports division by zero`() { fails(CalcError.DivideByZero, "1÷0"); fails(CalcError.DivideByZero, "0⁻¹") }
    @Test fun `reports undefined results`() {
        for (s in listOf("√(−1)", "log(0)", "ln(−1)", "tan(90)", "sin⁻¹(2)", "(−1)!", "2.5!", "(−8)^0.5", "0^0")) fails(CalcError.Undefined, s)
        fails(CalcError.Undefined, "tan(π÷2)", degrees = false)
    }
    @Test fun `reports results that are too large`() { fails(CalcError.TooLarge, "171!"); fails(CalcError.TooLarge, "10^999") }

    @Test fun `formats numbers`() {
        assertEquals("0", formatNumber(-0.0))
        assertEquals("999999999999", formatNumber(999999999999.0))
        assertEquals("1E12", formatNumber(1e12))
        assertEquals("−1.5E−9", formatNumber(-1.5e-9))
        assertEquals("0.333333333333", formatNumber(1.0 / 3))
        assertEquals("100", formatNumber(100.0))
    }
}
