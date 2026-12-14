package com.dantweet.loungeflightcontrol.ui.retrospective

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.domain.model.AccentOption
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectivePolicy
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveRepository
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveYear
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

/** Estado da tela da Retrospectiva: carregando, pronta ou indisponível (ano não liberado / sem viagens). */
sealed interface RetrospectiveUiState {
    data object Loading : RetrospectiveUiState
    data object Unavailable : RetrospectiveUiState
    data class Ready(val data: RetrospectiveYear) : RetrospectiveUiState
}

/**
 * AJUSTE (Retrospectiva do ano): carrega a retrospectiva do ano da rota
 * (`retrospective/{year}`). Um ano ainda não liberado (antes de 1º/jan 15h do ano
 * seguinte — ex.: deep link antigo ou relógio adiantado) nunca é mostrado.
 */
@HiltViewModel
class RetrospectiveViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: RetrospectiveRepository,
    userPreferences: UserPreferences
) : ViewModel() {

    val year: Int = savedStateHandle.get<String>(Screen.Retrospective.ARG)?.toIntOrNull() ?: -1

    private val _state = MutableStateFlow<RetrospectiveUiState>(RetrospectiveUiState.Loading)
    val state: StateFlow<RetrospectiveUiState> = _state.asStateFlow()

    val accent: StateFlow<AccentOption> = userPreferences.accentColor
        .map { AccentOption.fromHex(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AccentOption.PETROLEUM)

    /** null = seguir o sistema (mesma regra da MainActivity). */
    val themeDark: StateFlow<Boolean?> = userPreferences.themeDark
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            val now = LocalDateTime.now()
            val released = RetrospectivePolicy.latestReleasedYear(now)
            val data = if (year > 0 && released != null && year <= released) {
                runCatching { repository.forYear(year, now.toLocalDate()) }.getOrNull()
            } else null
            _state.value = data?.let { RetrospectiveUiState.Ready(it) } ?: RetrospectiveUiState.Unavailable
        }
    }
}
