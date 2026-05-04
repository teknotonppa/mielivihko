package fi.mielivihko.app.domain

import kotlinx.coroutines.flow.Flow

interface UserPrefsRepository {
    fun observe(): Flow<UserPreferences>
    suspend fun setSortOrder(order: SortOrder)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setCompactMode(enabled: Boolean)
    suspend fun markCoachmarkSeen()
    suspend fun addMilestone(count: Int): Boolean
}
