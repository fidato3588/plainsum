package app.plainsum.calculator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class ScreenTest {
    @get:Rule val compose = createComposeRule()
    private var state by mutableStateOf(Calculator())

    private fun show(initial: Calculator = Calculator()) {
        state = initial
        compose.setContent { CalculatorScreen(state) { state = it } }
    }

    private fun tap(vararg names: String) = names.forEach { compose.onNodeWithContentDescription(it).performClick() }
    private fun shot(name: String) = compose.onRoot().captureRoboImage("${System.getProperty("shots")}/$name.png")

    private val worked = listOf("√(", "3", "²", "+", "4", "²", ")").fold(Calculator()) { c, t -> c.insert(t) }.press(Action.Equals)

    @Test fun `tapping keys works out a sum`() {
        show()
        tap("2", "plus", "3", "equals")
        assertEquals("5", state.result)
        compose.onNodeWithText("5").assertIsDisplayed()
    }

    @Test fun `second switches the function keys`() {
        show()
        tap("second functions", "inverse sine", "1", "equals")
        assertEquals("90", state.result)
    }

    @Test fun `every key is on screen in portrait`() { show(); everyKeyVisible() }

    @Test @Config(qualifiers = "w640dp-h360dp-land-xxhdpi") fun `every key is on screen in landscape`() { show(); everyKeyVisible() }

    @Test @Config(qualifiers = "w800dp-h1280dp-xhdpi") fun `every key is on screen on a tablet`() { show(); everyKeyVisible() }

    private fun everyKeyVisible() {
        for (first in listOf(true, false)) {
            for (key in allKeys) compose.onNodeWithContentDescription((if (first) key else key.second ?: key).spoken).assertIsDisplayed()
            if (first) tap("second functions")
        }
    }

    @Test fun `an error says what went wrong`() {
        show()
        tap("1", "divide", "0", "equals")
        compose.onNodeWithText("Can't divide by zero").assertIsDisplayed()
    }

    @Test fun `history puts an earlier answer back`() {
        show(worked.press(Action.Clear))
        tap("history")
        compose.onNodeWithText("√(3²+4²)").performClick()
        assertEquals("5", state.expression)
        compose.onNodeWithContentDescription("equals").assertIsDisplayed()
    }

    @Test fun `clearing history empties the list`() {
        show(worked)
        tap("history")
        compose.onNodeWithText("Clear history").performClick()
        assertEquals(emptyList<HistoryEntry>(), state.history)
        compose.onNodeWithText("Your answers will be listed here.").assertIsDisplayed()
    }

    @Test fun `pictures - result`() { show(worked); shot("1-result") }
    @Test fun `pictures - typing`() {
        show(listOf("2", "sin(", "4", "5", ")", "×", "√(", "8", ")", "+", "ln(", "e", "²", ")").fold(Calculator()) { c, t -> c.insert(t) })
        shot("2-typing")
    }
    @Test fun `pictures - second`() { show(worked.press(Action.Second)); shot("3-second") }
    @Test fun `pictures - history`() {
        val sums = listOf(listOf("5", "!", "÷", "3", "!"), listOf("2", "0", "0", "+", "1", "0", "%"), listOf("cos(", "6", "0", ")"), listOf("2", "^", "1", "0"))
        show(sums.fold(worked) { c, s -> s.fold(c.press(Action.Clear)) { d, t -> d.insert(t) }.press(Action.Equals) })
        tap("history"); shot("4-history")
    }
    @Test fun `pictures - error`() { show(); tap("1", "divide", "0", "equals"); shot("error") }
    @Test @Config(qualifiers = "w640dp-h360dp-land-xxhdpi") fun `pictures - landscape`() { show(worked); shot("landscape") }
    @Test @Config(qualifiers = "w768dp-h375dp-land-tvdpi") fun `pictures - store banner`() { show(worked); shot("banner") }
    @Test @Config(qualifiers = "w800dp-h1280dp-xhdpi") fun `pictures - tablet`() { show(worked); shot("tablet") }
    @Test @Config(fontScale = 2f) fun `pictures - large text`() { show(worked); shot("large-text") }
}
