package fi.mielivihko.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fi.mielivihko.app.domain.SortOrder
import fi.mielivihko.app.domain.ThemeMode
import fi.mielivihko.app.domain.UserPreferences
import fi.mielivihko.app.domain.UserPrefsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val prefs: UserPrefsRepository,
) : ViewModel() {

    val state: StateFlow<UserPreferences> = prefs.observe().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = UserPreferences(),
    )

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { prefs.setDynamicColor(enabled) }
    fun setCompactMode(enabled: Boolean) = viewModelScope.launch { prefs.setCompactMode(enabled) }
    fun setSortOrder(order: SortOrder) = viewModelScope.launch { prefs.setSortOrder(order) }
}
