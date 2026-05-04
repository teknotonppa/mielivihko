package fi.mielivihko.app.domain

data class UserPreferences(
    val sortOrder: SortOrder = SortOrder.UPDATED_NEWEST,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val dynamicColor: Boolean = false,
    val compactMode: Boolean = false,
    val coachmarkSeen: Boolean = false,
    val milestonesSeen: Set<Int> = emptySet(),
)

enum class ThemeMode {
    AUTO, LIGHT, DARK;

    companion object {
        fun fromString(name: String?): ThemeMode =
            values().firstOrNull { it.name == name } ?: AUTO
    }
}
