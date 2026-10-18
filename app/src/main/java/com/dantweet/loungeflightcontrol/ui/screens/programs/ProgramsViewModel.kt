package com.dantweet.loungeflightcontrol.ui.screens.programs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.local.db.SeedData
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.repository.BeneficioRepository
import com.dantweet.loungeflightcontrol.data.repository.ProgramRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ProgramsUiState(
    val programs: List<ProgramEntity> = emptyList()
)

@HiltViewModel
class ProgramsViewModel @Inject constructor(
    private val programRepository: ProgramRepository,
    private val beneficioRepository: BeneficioRepository,
    private val salaVipRepository: SalaVipRepository
) : ViewModel() {

    val uiState: StateFlow<ProgramsUiState> = programRepository.getAll()
        .map { ProgramsUiState(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProgramsUiState()
        )

    fun save(existing: ProgramEntity?, name: String, shortName: String, observacoes: String) {
        if (name.isBlank() || shortName.isBlank()) return
        viewModelScope.launch {
            val program = ProgramEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                name = name.trim(),
                shortName = shortName.trim(),
                colorHex = existing?.colorHex ?: DEFAULT_COLOR,
                observacoes = observacoes.trim()
            )
            programRepository.insert(program)
        }
    }

    /** Deletes the program. onResult(false) when blocked (default program or has dependents). */
    fun delete(program: ProgramEntity, onResult: (Boolean) -> Unit) {
        if (program.id in SeedData.DEFAULT_PROGRAM_IDS) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val dependents = beneficioRepository.countByPrograma(program.id)
            if (dependents > 0) {
                onResult(false)
            } else {
                salaVipRepository.deleteCrossRefsByPrograma(program.id)
                programRepository.deleteById(program.id)
                onResult(true)
            }
        }
    }

    companion object {
        private const val DEFAULT_COLOR = "#4A94D0"
    }
}
