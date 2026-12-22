package app.plainsum.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorTest {
    private fun typed(vararg tokens: String) = tokens.fold(Calculator()) { c, t -> c.insert(t) }
    private fun Calculator.press(vararg actions: Action) = actions.fold(this) { c, a -> c.press(a) }

    @Test fun `typing builds the expression`() {
        val c = typed("2", "+", "3")
        assertEquals("2+3", c.expression)
        assertEquals(3, c.cursor)
    }

    @Test fun `shows the answer while typing`() {
        assertEquals("5", typed("2", "+", "3").preview)
        assertNull("unfinished", typed("2", "+").preview)
        assertNull("nothing to work out", typed("2", "3").preview)
        assertNull("already answered", typed("2", "+", "3").press(Action.Equals).preview)
    }

    @Test fun `equals gives a result and records it`() {
        val c = typed("2", "+", "3").press(Action.Equals)
        assertEquals("5", c.result)
        assertEquals(5.0, c.ans, 0.0)
        assertEquals(listOf(HistoryEntry("2+3", "5")), c.history)
    }

    @Test fun `equals twice records once`() = assertEquals(1, typed("2", "+", "3").press(Action.Equals, Action.Equals).history.size)
    @Test fun `equals with nothing typed does nothing`() = assertEquals(Calculator(), Calculator().press(Action.Equals))

    @Test fun `a new number starts afresh after a result`() {
        val c = typed("2", "+", "3").press(Action.Equals).insert("7")
        assertEquals("7", c.expression)
        assertNull(c.result)
    }

    @Test fun `an operator or postfix key continues from the answer`() {
        for (key in listOf("+", "−", "×", "÷", "^", "²", "⁻¹", "!", "%")) {
            assertEquals("Ans$key", typed("2", "+", "3").press(Action.Equals).insert(key).expression)
        }
    }

    @Test fun `an error keeps the expression so it can be fixed`() {
        val c = typed("1", "÷", "0").press(Action.Equals)
        assertEquals(CalcError.DivideByZero, c.error)
        assertTrue(c.history.isEmpty())
        val fixed = c.press(Action.Delete).insert("4")
        assertNull(fixed.error)
        assertEquals("1÷4", fixed.expression)
    }

    @Test fun `edits happen at the cursor`() {
        val c = typed("1", "3").press(Action.Left).insert("2")
        assertEquals("123", c.expression)
        assertEquals(2, c.cursor)
        assertEquals("13", c.press(Action.Delete).expression)
    }

    @Test fun `delete removes a whole function`() = assertEquals("2×", typed("2", "×", "sin(").press(Action.Delete).expression)

    @Test fun `cursor stops at both ends`() {
        assertEquals(0, typed("1").press(Action.Left, Action.Left).cursor)
        assertEquals(1, typed("1").press(Action.Right).cursor)
        assertEquals("", Calculator().press(Action.Delete).expression)
    }

    @Test fun `moving the cursor after a result reopens the expression`() {
        val c = typed("2", "+", "3").press(Action.Equals, Action.Left)
        assertNull(c.result)
        assertEquals("2+3", c.expression)
        assertEquals(2, c.cursor)
    }

    @Test fun `clear keeps the answer and history`() {
        val c = typed("2", "+", "3").press(Action.Equals, Action.Clear)
        assertEquals("", c.expression)
        assertNull(c.result)
        assertEquals(5.0, c.ans, 0.0)
        assertEquals(1, c.history.size)
    }

    @Test fun `changing the angle unit reworks a shown result`() {
        val c = typed("sin(", "9", "0").press(Action.Equals, Action.Angle)
        assertFalse(c.degrees)
        assertNull(c.result)
        assertEquals("0.893996663601", c.preview)
    }

    @Test fun `second applies to one key`() {
        val c = Calculator().press(Action.Second)
        assertTrue(c.second)
        assertFalse(c.insert("sin⁻¹(").second)
        assertFalse(c.press(Action.Second).second)
    }

    @Test fun `recalling an answer inserts it safely`() {
        assertEquals("5", Calculator().recall(HistoryEntry("2+3", "5")).expression)
        assertEquals("2×5", typed("2", "×").recall(HistoryEntry("2+3", "5")).expression)
        assertEquals("2(5)", typed("2").recall(HistoryEntry("2+3", "5")).expression)
        assertEquals("3(−5)", typed("3").recall(HistoryEntry("0−5", "−5")).expression)
        assertEquals("5", typed("1", "+", "1").press(Action.Equals).recall(HistoryEntry("2+3", "5")).expression)
    }

    @Test fun `two recalled answers do not run together`() {
        val c = Calculator().recall(HistoryEntry("7×2", "14")).recall(HistoryEntry("2+3", "5"))
        assertEquals("14(5)", c.expression)
    }

    @Test fun `history is newest first and capped`() {
        val c = (1..60).fold(Calculator()) { c, i -> c.insert("$i").insert("+").insert("0").press(Action.Equals) }
        assertEquals(50, c.history.size)
        assertEquals("60", c.history.first().result)
        assertTrue(c.clearHistory().history.isEmpty())
    }

    @Test fun `expression length is capped`() = assertEquals(200, (1..300).fold(Calculator()) { c, _ -> c.insert("(") }.tokens.size)

    @Test fun `survives being saved and restored`() {
        val done = typed("sin(", "3", "0", ")").press(Action.Equals, Action.Angle)
        val editing = typed("1", "+", "2").press(Action.Equals).insert("×").insert("4").press(Action.Left)
        for (c in listOf(Calculator(), done, editing)) assertEquals(c, Calculator.decode(c.encode()))
    }

    @Test fun `unreadable saved data starts fresh`() {
        assertEquals(Calculator(), Calculator.decode(null))
        assertEquals(Calculator(), Calculator.decode("rubbish"))
    }
}
