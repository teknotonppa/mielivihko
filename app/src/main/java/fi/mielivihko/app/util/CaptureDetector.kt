package fi.mielivihko.app.util

object CaptureDetector {

    private val BULLET_PATTERN = Regex("^\\s*([-*•]|\\d+\\.)\\s+(.*)$")

    sealed interface Detected {
        data object Empty : Detected
        data class Text(val body: String) : Detected
        data class List(val title: String, val items: kotlin.collections.List<String>) : Detected
    }

    fun detect(input: String, defaultListTitle: String = "Lista"): Detected {
        if (input.isBlank()) return Detected.Empty

        val lines = input.split('\n')
        val items = mutableListOf<String>()
        val titleParts = mutableListOf<String>()

        for (line in lines) {
            val match = BULLET_PATTERN.matchEntire(line)
            if (match != null) {
                val rest = match.groupValues[2].trim()
                if (rest.isNotEmpty()) items.add(rest)
            } else {
                val trimmed = line.trim()
                if (trimmed.isNotEmpty()) titleParts.add(trimmed)
            }
        }

        return if (items.isEmpty()) {
            val body = titleParts.joinToString("\n")
            if (body.isEmpty()) Detected.Empty else Detected.Text(body)
        } else {
            val title = titleParts.joinToString(" ").ifEmpty { defaultListTitle }
            Detected.List(title, items)
        }
    }
}
