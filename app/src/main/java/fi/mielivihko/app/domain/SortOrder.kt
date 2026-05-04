package fi.mielivihko.app.domain

enum class SortOrder {
    UPDATED_NEWEST,
    CREATED_NEWEST,
    CREATED_OLDEST;

    companion object {
        fun fromString(name: String?): SortOrder =
            values().firstOrNull { it.name == name } ?: UPDATED_NEWEST
    }
}
