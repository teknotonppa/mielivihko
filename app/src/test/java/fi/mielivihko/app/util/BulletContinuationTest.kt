package fi.mielivihko.app.util

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class BulletContinuationTest {

    private fun typed(before: String, after: String): TextFieldValue {
        // Simulate: user typed Enter at the end of `before`, producing `after`
        val cursor = after.indexOf('\n').let { if (it == -1) after.length else it + 1 }
        return TextFieldValue(text = after, selection = TextRange(cursor))
    }

    @Test fun `dash bullet continues`() {
        val old = TextFieldValue("- maitoa", TextRange(8))
        val new = TextFieldValue("- maitoa\n", TextRange(9))
        val result = BulletContinuation.apply(old, new)
        assertEquals("- maitoa\n- ", result.text)
        assertEquals(11, result.selection.start)
    }

    @Test fun `asterisk bullet continues`() {
        val old = TextFieldValue("* foo", TextRange(5))
        val new = TextFieldValue("* foo\n", TextRange(6))
        val result = BulletContinuation.apply(old, new)
        assertEquals("* foo\n* ", result.text)
    }

    @Test fun `bullet character continues`() {
        val old = TextFieldValue("• foo", TextRange(5))
        val new = TextFieldValue("• foo\n", TextRange(6))
        val result = BulletContinuation.apply(old, new)
        assertEquals("• foo\n• ", result.text)
    }

    @Test fun `numbered list increments`() {
        val old = TextFieldValue("1. foo", TextRange(6))
        val new = TextFieldValue("1. foo\n", TextRange(7))
        val result = BulletContinuation.apply(old, new)
        assertEquals("1. foo\n2. ", result.text)
        assertEquals(10, result.selection.start)
    }

    @Test fun `numbered list increments at 9 to 10`() {
        val old = TextFieldValue("9. nine", TextRange(7))
        val new = TextFieldValue("9. nine\n", TextRange(8))
        val result = BulletContinuation.apply(old, new)
        assertEquals("9. nine\n10. ", result.text)
    }

    @Test fun `empty dash bullet exits list`() {
        // User types "- " then Enter on empty bullet -> exit list (remove the dash line)
        val old = TextFieldValue("foo\n- ", TextRange(6))
        val new = TextFieldValue("foo\n- \n", TextRange(7))
        val result = BulletContinuation.apply(old, new)
        assertEquals("foo\n", result.text)
        assertEquals(4, result.selection.start)
    }

    @Test fun `empty numbered bullet exits list`() {
        val old = TextFieldValue("foo\n1. ", TextRange(7))
        val new = TextFieldValue("foo\n1. \n", TextRange(8))
        val result = BulletContinuation.apply(old, new)
        assertEquals("foo\n", result.text)
    }

    @Test fun `non-list line passes through`() {
        val old = TextFieldValue("foo bar", TextRange(7))
        val new = TextFieldValue("foo bar\n", TextRange(8))
        val result = BulletContinuation.apply(old, new)
        assertEquals("foo bar\n", result.text)
    }

    @Test fun `multi-line list continues from last line`() {
        val old = TextFieldValue("- a\n- b", TextRange(7))
        val new = TextFieldValue("- a\n- b\n", TextRange(8))
        val result = BulletContinuation.apply(old, new)
        assertEquals("- a\n- b\n- ", result.text)
    }

    @Test fun `non-newline change passes through`() {
        // User types regular character
        val old = TextFieldValue("- foo", TextRange(5))
        val new = TextFieldValue("- foob", TextRange(6))
        val result = BulletContinuation.apply(old, new)
        assertEquals("- foob", result.text)
    }

    @Test fun `paste of multi-line text passes through`() {
        // User pastes "x\ny" -> length difference is 3 not 1, should pass through
        val old = TextFieldValue("foo", TextRange(3))
        val new = TextFieldValue("foox\ny", TextRange(6))
        val result = BulletContinuation.apply(old, new)
        assertEquals("foox\ny", result.text)
    }

    @Test fun `dash without space does not trigger`() {
        val old = TextFieldValue("-x", TextRange(2))
        val new = TextFieldValue("-x\n", TextRange(3))
        val result = BulletContinuation.apply(old, new)
        assertEquals("-x\n", result.text)
    }
}
