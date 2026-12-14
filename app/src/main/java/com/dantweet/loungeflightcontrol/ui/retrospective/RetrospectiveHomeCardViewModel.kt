package com.dantweet.loungeflightcontrol.ui.retrospective

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveRepository
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveSchedule
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * AJUSTE (Retrospectiva do ano): ano do card "Retrospectiva {ano}" no bloco
 * Informações da Home — visível de 1º/jan às 15h até 31/jan às 23h59 do ano
 * seguinte e só se houve viagem concluída no ano. Nada fixo: o ano vem do relógio.
 * Reavalia sozinho na virada (15h do dia 1º / fim de janeiro) e, por segurança
 * contra mudança de fuso/relógio, no máximo a cada hora. ViewModel separado para
 * não mexer na cadeia reativa do HomeViewModel.
 */
@HiltViewModel
class RetrospectiveHomeCardViewModel @Inject constructor(
    private val repository: RetrospectiveRepository
) : ViewModel() {

    private val _year = MutableStateFlow<Int?>(null)
    val year: StateFlow<Int?> = _year.asStateFlow()

    init {
        viewModelScope.launch {
            while (isActive) {
                val now = LocalDateTime.now()
                val candidate = RetrospectiveSchedule.homeCardYear(now)
                _year.value = candidate?.takeIf {
                    runCatching { repository.forYear(it, now.toLocalDate()) != null }.getOrDefault(false)
                }
                val untilBoundary = Duration.between(now, RetrospectiveSchedule.nextHomeCardBoundary(now)).toMillis()
                delay(untilBoundary.coerceIn(1_000L, MAX_RECHECK_MS))
            }
        }
    }

    private companion object {
        const val MAX_RECHECK_MS = 60 * 60 * 1000L
    }
}
