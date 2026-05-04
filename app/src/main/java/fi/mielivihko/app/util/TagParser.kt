package fi.mielivihko.app.util

class TagParser {

    fun parse(body: String): List<String> {
        if (body.isEmpty()) return emptyList()
        return TAG_REGEX.findAll(body)
            .map { it.value.removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()
    }

    private companion object {
        // Matches #tag — letters (any unicode), digits, underscore, hyphen
        val TAG_REGEX = Regex("#[\\p{L}\\p{N}_-]+")
    }
}
