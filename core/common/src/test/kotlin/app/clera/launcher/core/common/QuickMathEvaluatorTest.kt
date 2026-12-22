package app.clera.launcher.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickMathEvaluatorTest {

    @Test
    fun evaluatesBasicPrecedenceAndParentheses() {
        assertEquals("14", QuickMathEvaluator.evaluate("2 + 3 * 4"))
        assertEquals("20", QuickMathEvaluator.evaluate("(2 + 3) * 4"))
        assertEquals("2.5", QuickMathEvaluator.evaluate("5 / 2"))
        assertEquals("540", QuickMathEvaluator.evaluate("12 × 45"))
    }

    @Test
    fun handlesUnaryNegativeAndDecimals() {
        assertEquals("-3.5", QuickMathEvaluator.evaluate("-5 + 1.5"))
        assertEquals("6", QuickMathEvaluator.evaluate("18 ÷ 3"))
    }

    @Test
    fun rejectsInvalidOrNonMathInputs() {
        assertNull(QuickMathEvaluator.evaluate("camera"))
        assertNull(QuickMathEvaluator.evaluate("42"))
        assertNull(QuickMathEvaluator.evaluate("-42"))
        assertNull(QuickMathEvaluator.evaluate("10 / 0"))
        assertNull(QuickMathEvaluator.evaluate("2 + (3"))
        assertNull(QuickMathEvaluator.evaluate(""))
    }
}
