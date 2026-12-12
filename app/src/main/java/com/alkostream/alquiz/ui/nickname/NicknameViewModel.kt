package com.alkostream.alquiz.ui.nickname

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alkostream.alquiz.AlquizApp
import com.alkostream.alquiz.data.model.NicknameError
import com.alkostream.alquiz.data.model.NicknameResult
import com.alkostream.alquiz.data.model.NicknameRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NicknameState(
    val input: String = "",
    val error: NicknameError? = null,
    val saving: Boolean = false
)

class NicknameViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as AlquizApp).profileRepository

    private val _state = MutableStateFlow(NicknameState(input = NicknameRules.suggest()))
    val state: StateFlow<NicknameState> = _state.asStateFlow()

    fun onInput(value: String) {
        _state.update { it.copy(input = value.take(24), error = null) }
    }

    fun suggest() {
        _state.update { it.copy(input = NicknameRules.suggest(), error = null) }
    }

    /** Pas ruajtjes, rrjedha e nofkës ndryshon dhe AppRoot kalon vetë te lojës. */
    fun submit() {
        if (_state.value.saving) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            when (val result = repo.saveNickname(_state.value.input)) {
                is NicknameResult.Invalid -> _state.update { it.copy(error = result.error, saving = false) }
                is NicknameResult.Saved -> _state.update { it.copy(saving = false) }
            }
        }
    }
}