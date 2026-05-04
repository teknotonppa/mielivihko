package fi.mielivihko.app.util

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

object BulletContinuation {

    private val DASH_PATTERN = Regex("^([-*•]) (.*)$")
    private val NUMBER_PATTERN = Regex("^(\\d+)\\. (.*)$")

    /**
     * If the user just typed a newline at the end of a bullet/numbered line,
     * extend the bullet/number on the new line. If the previous bullet line was empty
     * (only prefix), remove it instead.
     *
     * Returns the adjusted TextFieldValue, or the input unchanged if no rule applies.
     */
    fun apply(old: TextFieldValue, new: TextFieldValue): TextFieldValue {
        // Detect whether a single newline was inserted at the cursor.
        val oldText = old.text
        val newText = new.text
        if (newText.length != oldText.length + 1) return new
        if (new.selection.collapsed.not()) return new
        val cursor = new.selection.start
        if (cursor < 1) return new
        if (newText[cursor - 1] != '\n') return new
        // Verify the inserted char is actually new (Compose may also adjust selection)
        // We check that everything before `cursor - 1` matches old text up to that point.
        val inserted = newText.substring(0, cursor - 1) + newText.substring(cursor)
        if (inserted != oldText) return new

        // Find the line that was just terminated (ends just before the newline)
        val before = newText.substring(0, cursor - 1)
        val precedingLineStart = before.lastIndexOf('\n').let { if (it == -1) 0 else it + 1 }
        val precedingLine = before.substring(precedingLineStart)

        // Check dash/asterisk/bullet
        DASH_PATTERN.matchEntire(precedingLine)?.let { match ->
            val symbol = match.groupValues[1]
            val rest = match.groupValues[2]
            if (rest.isEmpty()) {
                // Empty bullet -> remove the prefix and the newline (exit list mode)
                return removeEmptyBullet(newText, cursor, precedingLineStart, new)
            }
            return insertPrefix(newText, cursor, "$symbol ", new)
        }

        // Check numbered
        NUMBER_PATTERN.matchEntire(precedingLine)?.let { match ->
            val num = match.groupValues[1].toIntOrNull() ?: return new
            val rest = match.groupValues[2]
            if (rest.isEmpty()) {
                return removeEmptyBullet(newText, cursor, precedingLineStart, new)
            }
            return insertPrefix(newText, cursor, "${num + 1}. ", new)
        }

        return new
    }

    private fun insertPrefix(
        text: String,
        cursor: Int,
        prefix: String,
        original: TextFieldValue,
    ): TextFieldValue {
        val newText = text.substring(0, cursor) + prefix + text.substring(cursor)
        val newCursor = cursor + prefix.length
        return TextFieldValue(text = newText, selection = TextRange(newCursor))
    }

    private fun removeEmptyBullet(
        text: String,
        cursor: Int,
        precedingLineStart: Int,
        original: TextFieldValue,
    ): TextFieldValue {
        // text currently has ...\n at cursor; remove the prefix line + newline
        // i.e. text up to precedingLineStart, then text from cursor onward
        val newText = text.substring(0, precedingLineStart) + text.substring(cursor)
        val newCursor = precedingLineStart
        return TextFieldValue(text = newText, selection = TextRange(newCursor))
    }
}
