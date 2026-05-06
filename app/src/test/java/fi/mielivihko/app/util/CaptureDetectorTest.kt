package fi.mielivihko.app.util

import fi.mielivihko.app.util.CaptureDetector.Detected
import org.junit.Assert.assertEquals
import org.junit.Test

class CaptureDetectorTest {

    @Test fun `empty input is Empty`() {
        assertEquals(Detected.Empty, CaptureDetector.detect(""))
    }

    @Test fun `whitespace only is Empty`() {
        assertEquals(Detected.Empty, CaptureDetector.detect("   \n  \n"))
    }

    @Test fun `single line text`() {
        assertEquals(Detected.Text("yksi rivi"), CaptureDetector.detect("yksi rivi"))
    }

    @Test fun `text with surrounding blank lines is trimmed`() {
        assertEquals(Detected.Text("yksi rivi"), CaptureDetector.detect("\n\nyksi rivi\n"))
    }

    @Test fun `multi-line text without bullets stays text`() {
        assertEquals(
            Detected.Text("eka rivi\ntoka rivi"),
            CaptureDetector.detect("eka rivi\ntoka rivi"),
        )
    }

    @Test fun `title plus dash items`() {
        assertEquals(
            Detected.List("Kauppa", listOf("maitoa", "leipä")),
            CaptureDetector.detect("Kauppa\n- maitoa\n- leipä"),
        )
    }

    @Test fun `dash items only fall back to default title`() {
        assertEquals(
            Detected.List("Lista", listOf("maitoa", "leipä")),
            CaptureDetector.detect("- maitoa\n- leipä"),
        )
    }

    @Test fun `asterisk bullets`() {
        assertEquals(
            Detected.List("Lista", listOf("maitoa")),
            CaptureDetector.detect("* maitoa"),
        )
    }

    @Test fun `bullet character`() {
        assertEquals(
            Detected.List("Lista", listOf("maitoa")),
            CaptureDetector.detect("• maitoa"),
        )
    }

    @Test fun `numbered bullets`() {
        assertEquals(
            Detected.List("Lista", listOf("eka", "toka")),
            CaptureDetector.detect("1. eka\n2. toka"),
        )
    }

    @Test fun `non-bullet between bullets joined into title`() {
        assertEquals(
            Detected.List("Otsikko Välirivi", listOf("a", "b")),
            CaptureDetector.detect("Otsikko\n- a\nVälirivi\n- b"),
        )
    }

    @Test fun `leading whitespace before bullet still detected`() {
        assertEquals(
            Detected.List("Lista", listOf("leading whitespace")),
            CaptureDetector.detect("  - leading whitespace"),
        )
    }

    @Test fun `blank lines between items are dropped`() {
        assertEquals(
            Detected.List("Title", listOf("a", "b")),
            CaptureDetector.detect("Title\n\n- a\n\n- b"),
        )
    }

    @Test fun `dash without space is not a bullet`() {
        assertEquals(
            Detected.Text("-x"),
            CaptureDetector.detect("-x"),
        )
    }

    @Test fun `bullet line with only marker is dropped`() {
        // "- " with no rest should not produce an empty item
        assertEquals(
            Detected.Text("foo"),
            CaptureDetector.detect("foo\n- "),
        )
    }

    @Test fun `custom default list title`() {
        assertEquals(
            Detected.List("Kauppalista", listOf("a")),
            CaptureDetector.detect("- a", defaultListTitle = "Kauppalista"),
        )
    }
}
