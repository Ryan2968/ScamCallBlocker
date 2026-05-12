package com.cixiidae.scamcallblocker

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BlockerUiState(
    val isEnabled: Boolean = true,
    val prefix: String = "660"
)

/**
 * ViewModel handles all business logic and state management, completely decoupled
 * from the Compose UI layer. This follows Unidirectional Data Flow (UDF).
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("ScamCallPrefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        BlockerUiState(
            isEnabled = prefs.getBoolean("is_blocking_enabled", true),
            prefix = prefs.getString("block_prefix", "660") ?: "660"
        )
    )
    val uiState: StateFlow<BlockerUiState> = _uiState.asStateFlow()

    fun toggleBlocking(enabled: Boolean) {
        prefs.edit().putBoolean("is_blocking_enabled", enabled).apply()
        _uiState.update { it.copy(isEnabled = enabled) }
    }

    fun updatePrefix(newPrefix: String) {
        // Sanitize input: Only allow digits
        val sanitized = newPrefix.filter { it.isDigit() }
        prefs.edit().putString("block_prefix", sanitized).apply()
        _uiState.update { it.copy(prefix = sanitized) }
    }
}