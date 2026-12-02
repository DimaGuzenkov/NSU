package com.devvault.presentation.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devvault.domain.model.ThemeMode
import com.devvault.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ThemeViewModel(private val settings: SettingsRepository) : ViewModel() {
    private val retry = MutableStateFlow(0)
    private val mutableError = MutableStateFlow<String?>(null)
    val error = mutableError.asStateFlow()
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val mode = retry.flatMapLatest {
        settings.observeThemeMode().catch { mutableError.value = it.message ?: "Не удалось прочитать тему" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    fun select(mode: ThemeMode) { viewModelScope.launch {
        try { settings.setThemeMode(mode); mutableError.value = null }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { mutableError.value = e.message ?: "Не удалось сохранить тему" }
    } }
    fun retry() { mutableError.value = null; retry.value++ }
}
