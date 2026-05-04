package fi.mielivihko.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import fi.mielivihko.app.domain.SortOrder
import fi.mielivihko.app.domain.ThemeMode
import fi.mielivihko.app.domain.UserPreferences
import fi.mielivihko.app.domain.UserPrefsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserPrefsRepositoryImpl(private val context: Context) : UserPrefsRepository {

    private object Keys {
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode")
        val COACHMARK_SEEN = booleanPreferencesKey("coachmark_seen")
        val MILESTONES_SEEN = stringPreferencesKey("milestones_seen") // CSV
    }

    override fun observe(): Flow<UserPreferences> =
        context.userPrefsDataStore.data
            .catch { e ->
                if (e is IOException) emit(emptyPreferences()) else throw e
            }
            .map { p ->
                UserPreferences(
                    sortOrder = SortOrder.fromString(p[Keys.SORT_ORDER]),
                    themeMode = ThemeMode.fromString(p[Keys.THEME_MODE]),
                    dynamicColor = p[Keys.DYNAMIC_COLOR] ?: false,
                    compactMode = p[Keys.COMPACT_MODE] ?: false,
                    coachmarkSeen = p[Keys.COACHMARK_SEEN] ?: false,
                    milestonesSeen = parseMilestones(p),
                )
            }

    private fun parseMilestones(p: Preferences): Set<Int> =
        (p[Keys.MILESTONES_SEEN] ?: "")
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()

    override suspend fun setSortOrder(order: SortOrder) {
        context.userPrefsDataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.userPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setCompactMode(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.COMPACT_MODE] = enabled }
    }

    override suspend fun markCoachmarkSeen() {
        context.userPrefsDataStore.edit { it[Keys.COACHMARK_SEEN] = true }
    }

    override suspend fun addMilestone(count: Int): Boolean {
        var added = false
        context.userPrefsDataStore.edit { p ->
            val current = parseMilestones(p)
            if (count !in current) {
                val updated = current + count
                p[Keys.MILESTONES_SEEN] = updated.sorted().joinToString(",")
                added = true
            }
        }
        return added
    }
}
