package com.dantweet.loungeflightcontrol.ui.screens.expense_form

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupPreferences
import com.dantweet.loungeflightcontrol.data.cloud.TravelModeBackupWorker
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.ExpenseLinkTarget
import com.dantweet.loungeflightcontrol.data.repository.ExpenseRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import com.dantweet.loungeflightcontrol.data.repository.TripParticipantRepository
import com.dantweet.loungeflightcontrol.domain.model.ExpenseCurrency
import com.dantweet.loungeflightcontrol.domain.usecase.ExpenseSplitCalculator
import com.dantweet.loungeflightcontrol.domain.usecase.RecurringParticipantGroup
import com.dantweet.loungeflightcontrol.domain.util.ExpenseCategoryKeywordMatcher
import com.dantweet.loungeflightcontrol.domain.util.MoneyInput
import com.dantweet.loungeflightcontrol.ui.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class ExpenseFormUiState(
    val isEditing: Boolean = false,
    val description: String = "",
    val amountRawText: String = "",
    val currency: ExpenseCurrency = ExpenseCurrency.BRL,
    val date: String = "",
    /** AJUSTE 6: [com.dantweet.loungeflightcontrol.data.local.entity.ExpenseCategory] name, or null (nenhuma selecionada). */
    val category: String? = null,
    // AJUSTE (categorização automática pela descrição): true assim que o
    // usuário escolhe/desmarca manualmente um chip de categoria — a partir
    // daí, novas edições na Descrição nunca mais sobrescrevem `category`
    // automaticamente, nesta mesma sessão de formulário. Despesa existente
    // com categoria já salva também nasce com isto true (ver init), para não
    // recategorizar silenciosamente ao editar a descrição de um registro antigo.
    val categoryManuallySet: Boolean = false,
    val payerId: String = "",
    val payerName: String = "",
    val participantCandidates: List<TripParticipantEntity> = emptyList(),
    val selectedParticipantIds: Set<String> = emptySet(),
    val splitMode: String = ExpenseEntity.EQUAL,
    /** Raw (comma-decimal) text per participantId — only meaningful in CUSTOM mode. */
    val customAmounts: Map<String, String> = emptyMap(),
    val loaded: Boolean = false,
    val saveAttempted: Boolean = false,
    // AJUSTE (vínculo Valor Pago → Despesas): id pré-gerado a usar ao salvar
    // esta despesa NOVA, em vez de um UUID aleatório — permite que o registro
    // de origem (Hospedagem/Aluguel/Outro Transporte) já saiba, antes mesmo
    // do usuário salvar aqui, qual será o id da despesa vinculada. Nulo em
    // toda despesa nova criada normalmente (não afetado).
    val forcedId: String? = null,
    // AJUSTE (salvamento duplicado, v3.3.72): true do primeiro toque em "Salvar despesa" até a
    // gravação terminar — o botão fica desabilitado. A trava de verdade está no ViewModel
    // (saveInProgress); isto é só o reflexo visual.
    val isSaving: Boolean = false,
    /** A última tentativa de salvar falhou: mostra o aviso; o formulário continua preenchido. */
    val saveFailed: Boolean = false
) {
    val amountMinor: Long? get() = MoneyInput.parseToMinor(amountRawText)
    val descriptionValid: Boolean get() = description.isNotBlank()
    val amountValid: Boolean get() = (amountMinor ?: 0L) > 0L
    val dateValid: Boolean get() = date.isNotBlank()
    val payerValid: Boolean get() = payerId.isNotBlank()
    val ownerId: String? get() = participantCandidates.firstOrNull { it.isOwner }?.id
    val allSelected: Boolean get() = participantCandidates.isNotEmpty() && participantCandidates.all { it.id in selectedParticipantIds }
    /** Only shown when there's actually something to split differently. */
    val showsSplitModeToggle: Boolean get() = selectedParticipantIds.size > 1

    private fun parsedCustomAmounts(): Map<String, Long> =
        selectedParticipantIds.mapNotNull { id ->
            MoneyInput.parseToMinor(customAmounts[id].orEmpty())?.let { id to it }
        }.toMap()

    /** AJUSTE (mensagem de diferença): distribuído - total, com sinal — null quando não se aplica. */
    val customSplitDifferenceMinor: Long?
        get() {
            if (splitMode != ExpenseEntity.CUSTOM || !showsSplitModeToggle) return null
            val total = amountMinor ?: return null
            return ExpenseSplitCalculator.customSplitTotal(parsedCustomAmounts()) - total
        }

    /** The concrete, resolved shares this expense would save right now (AJUSTE 15 — never an abstract "Todos" rule). */
    fun resolvedShares(): Map<String, Long> {
        val total = amountMinor ?: return emptyMap()
        if (selectedParticipantIds.isEmpty()) {
            // AJUSTE 13: nenhuma seleção = pagador assume 100%.
            return if (payerId.isNotBlank()) mapOf(payerId to total) else emptyMap()
        }
        return if (splitMode == ExpenseEntity.CUSTOM && showsSplitModeToggle) {
            parsedCustomAmounts()
        } else {
            ExpenseSplitCalculator.equalSplit(total, selectedParticipantIds.toList(), ownerId ?: payerId)
        }
    }

    val customSplitValid: Boolean
        get() {
            if (splitMode != ExpenseEntity.CUSTOM || !showsSplitModeToggle) return true
            val total = amountMinor ?: return false
            val parts = parsedCustomAmounts()
            // AJUSTE (Rodada 12, auditoria B10): toda pessoa selecionada precisa ter
            // valor — antes, quem ficava em branco sumia do rateio sem aviso.
            return parts.keys == selectedParticipantIds && ExpenseSplitCalculator.isValidCustomSplit(total, parts)
        }

    /** AJUSTE (Rodada 12, auditoria B10): pessoas selecionadas sem valor válido no rateio personalizado. */
    val customSplitMissingIds: Set<String>
        get() {
            if (splitMode != ExpenseEntity.CUSTOM || !showsSplitModeToggle) return emptySet()
            return selectedParticipantIds - parsedCustomAmounts().keys
        }

    val canSave: Boolean
        get() = descriptionValid && amountValid && dateValid && payerValid && customSplitValid
}

/**
 * AJUSTE (integração Valor Pago → Despesas): dados de pré-preenchimento para o
 * PRÓXIMO registro novo de despesa aberto — setado pela tela de origem
 * (Hospedagem/Aluguel de Carro/Outro Transporte, ver TravelDetailScreen) só
 * quando o usuário confirma "Sim" na pergunta pós-salvar, e consumido uma
 * única vez no init (nunca reaproveitado por um "Adicionar despesa" comum
 * logo em seguida). Mesmo padrão já usado por
 * [com.dantweet.loungeflightcontrol.ui.screens.lounges.LoungesViewModel.pendingNextTripFilter].
 */
data class ExpensePrefill(
    val description: String,
    // AJUSTE (despesa única de voos): para a despesa global dos voos de uma
    // viagem, é a SOMA dos valores de todos os trechos da operação concluída
    // (ida + volta + conexões, zeros incluídos) — nunca um valor individual
    // nem inventado. Ver TravelDetailViewModel.flightsExpensePrefill.
    val amountMinor: Long,
    val currencyCode: String,
    val date: String,
    // AJUSTE (vínculo Valor Pago → Despesas): não-nulo só no caminho de
    // CRIAÇÃO (ver TravelDetailScreen.PendingExpenseAction.Create) — força o
    // id da despesa nova, para o registro de origem já poder salvar esse
    // mesmo id como linkedExpenseId antes de navegar. No caminho de
    // ATUALIZAÇÃO a despesa já existe (a rota carrega o expenseId real), então
    // este campo fica nulo e não é usado.
    val expenseId: String? = null,
    // AJUSTE (categoria automática ao gerar despesa a partir de item da
    // viagem): [com.dantweet.loungeflightcontrol.data.local.entity.ExpenseCategory]
    // name a pré-selecionar — só usado no caminho de CRIAÇÃO (ver
    // ExpenseFormViewModel.init); no caminho de ATUALIZAÇÃO a categoria já
    // salva na despesa é sempre preservada, nunca sobrescrita por aqui.
    val category: String? = null,
    // AJUSTE (Rodada 12, auditoria B18): registros de origem a vincular quando
    // (e somente se) a despesa nova for salva — ver ExpenseRepository.save.
    val linkTarget: ExpenseLinkTarget? = null
)

@HiltViewModel
class ExpenseFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val expenseRepository: ExpenseRepository,
    private val tripParticipantRepository: TripParticipantRepository,
    private val userPreferences: UserPreferences,
    private val travelRepository: TravelRepository,
    private val cloudBackupPreferences: CloudBackupPreferences,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    companion object {
        var pendingPrefill: ExpensePrefill? = null
    }

    val travelId: String = requireNotNull(savedStateHandle.get<String>(Screen.ExpenseForm.ARG_TRAVEL_ID))
    private val expenseId: String? = savedStateHandle.get<String>(Screen.ExpenseForm.ARG_EXPENSE_ID)

    // AJUSTE (salvamento duplicado, v3.3.72): execução única de save(). Antes, cada toque abria uma
    // corrotina nova com um UUID novo — toques rápidos gravavam a mesma despesa várias vezes.
    // compareAndSet garante que só um salvamento roda por vez; depois de um sucesso a trava não é
    // liberada (o formulário está saindo), e numa falha é liberada para permitir nova tentativa.
    private val saveInProgress = AtomicBoolean(false)
    // Id da despesa NOVA, sorteado uma vez por formulário: mesmo que duas gravações escapassem da
    // trava, a segunda atualizaria o mesmo registro em vez de criar outro.
    private val newExpenseId: String = UUID.randomUUID().toString()
    // AJUSTE (Rodada 12, auditoria B18): só no caminho de criação vindo de uma sugestão.
    private var linkTarget: ExpenseLinkTarget? = null

    private val _uiState = MutableStateFlow(ExpenseFormUiState(isEditing = expenseId != null))
    val uiState: StateFlow<ExpenseFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val participants = tripParticipantRepository.getByTripList(travelId).ordered()
            val owner = participants.firstOrNull { it.isOwner }
            // AJUSTE (vínculo Valor Pago → Despesas): consumido uma única vez,
            // aqui em cima — vale tanto para o caminho de edição (atualização
            // de uma despesa já vinculada) quanto para o de criação abaixo.
            val prefill = pendingPrefill
            pendingPrefill = null
            val existing = expenseId?.let { expenseRepository.getById(it) }
            if (existing == null) linkTarget = prefill?.linkTarget
            if (existing != null) {
                val shares = expenseRepository.getSharesByExpenseList(existing.id)
                // AJUSTE 40: se o pagador ou algum participante do rateio já não estiver
                // mais entre os viajantes atuais da viagem (removido depois), ele ainda
                // precisa aparecer aqui — via seu snapshot — para a tela continuar
                // mostrando/editando a despesa corretamente.
                val extraCandidates = buildList {
                    if (participants.none { it.id == existing.paidByParticipantId }) {
                        add(TripParticipantEntity(id = existing.paidByParticipantId, tripId = travelId, name = existing.paidByName, isOwner = false))
                    }
                    shares.forEach { share ->
                        if (participants.none { it.id == share.participantId } && none { it.id == share.participantId }) {
                            add(TripParticipantEntity(id = share.participantId, tripId = travelId, name = share.participantName, isOwner = false))
                        }
                    }
                }
                _uiState.update {
                    it.copy(
                        // AJUSTE (vínculo Valor Pago → Despesas — atualização): quando há
                        // prefill, sobrescreve só descrição/valor/moeda/data com os novos
                        // valores do registro de origem — pagador e rateio continuam os
                        // mesmos já salvos nesta despesa, o usuário pode ajustar/cancelar
                        // livremente antes de salvar, como em qualquer edição normal.
                        description = prefill?.description ?: existing.description,
                        // AJUSTE (bug do botão Salvar): MoneyInput.fromMinor, não
                        // MoneyFormatter.formatAmount — este último insere separador de
                        // milhar ("1.234,56"), que MoneyInput.parseToMinor não reconhece
                        // (trata o "." como caractere inválido) e devolve null, deixando
                        // amountValid/canSave falso mesmo com o campo visualmente preenchido.
                        amountRawText = prefill?.let { p -> MoneyInput.fromMinor(p.amountMinor) } ?: MoneyInput.fromMinor(existing.amountMinor),
                        currency = prefill?.let { p -> ExpenseCurrency.fromCode(p.currencyCode) } ?: ExpenseCurrency.fromCode(existing.currency),
                        date = prefill?.date ?: existing.date,
                        // AJUSTE 4: despesas legadas sem categoria salva (category == null)
                        // continuam null aqui — o fallback para "Outros" é só de
                        // apresentação (ver ExpenseFormScreen, chip de categoria) para não
                        // sobrescrever o dado real no banco caso o usuário salve sem tocar
                        // no campo Categoria.
                        category = existing.category,
                        categoryManuallySet = existing.category != null,
                        payerId = existing.paidByParticipantId,
                        payerName = existing.paidByName,
                        participantCandidates = participants + extraCandidates,
                        selectedParticipantIds = shares.map { s -> s.participantId }.toSet(),
                        splitMode = existing.splitMode,
                        customAmounts = if (existing.splitMode == ExpenseEntity.CUSTOM) {
                            shares.associate { s -> s.participantId to MoneyInput.fromMinor(s.amountMinor) }
                        } else emptyMap(),
                        loaded = true
                    )
                }
            } else {
                // AJUSTE (grupo recorrente, v3.3.72): se as últimas despesas desta viagem foram
                // divididas sempre entre as mesmas pessoas, a nova já começa com esse grupo.
                val recurringGroup = recurringParticipantGroup(participants.map { p -> p.id }.toSet())
                _uiState.update {
                    it.copy(
                        forcedId = prefill?.expenseId,
                        description = prefill?.description ?: it.description,
                        amountRawText = prefill?.let { p -> MoneyInput.fromMinor(p.amountMinor) } ?: it.amountRawText,
                        currency = prefill?.let { p -> ExpenseCurrency.fromCode(p.currencyCode) }
                            ?: ExpenseCurrency.defaultForAppLanguage(userPreferences.appLanguage.first()),
                        date = prefill?.date ?: LocalDate.now().toString(),
                        // AJUSTE (categoria automática ao gerar despesa a partir de item da
                        // viagem): só no caminho de criação — Hospedagem/Aluguel de Carro/
                        // Outro Transporte já chegam com a categoria correspondente.
                        category = prefill?.category ?: it.category,
                        payerId = owner?.id.orEmpty(),
                        payerName = owner?.name.orEmpty(),
                        participantCandidates = participants,
                        // AJUSTE (proprietário como padrão na divisão): tanto a despesa
                        // vinculada (Hospedagem/Aluguel de carro/Outro transporte,
                        // prefill != null) quanto o cadastro manual comum (prefill == null)
                        // começam com "Dividir entre" marcando só o proprietário (mesmo
                        // viajante já usado como "Pago por") — nenhum outro viajante
                        // pré-selecionado. É apenas o preenchimento inicial: o usuário
                        // continua livre para marcar/desmarcar qualquer viajante ou "Todos",
                        // como em qualquer despesa.
                        // AJUSTE (grupo recorrente, v3.3.72): quando há um grupo recorrente
                        // na viagem (ver RecurringParticipantGroup), ele substitui esse padrão.
                        selectedParticipantIds = recurringGroup ?: setOfNotNull(owner?.id),
                        loaded = true
                    )
                }
            }
        }
    }

    /** Grupo recorrente das despesas DESTA viagem, da registrada mais recentemente para a mais antiga. */
    private suspend fun recurringParticipantGroup(currentParticipantIds: Set<String>): Set<String>? {
        val recent = expenseRepository.getByTripList(travelId)
            .sortedByDescending { e -> e.createdAt }
            .take(RecurringParticipantGroup.REQUIRED_CONSECUTIVE)
        val groups = recent.map { e -> expenseRepository.getSharesByExpenseList(e.id).map { sh -> sh.participantId }.toSet() }
        return RecurringParticipantGroup.find(groups, currentParticipantIds)
    }

    fun setDescription(value: String) = _uiState.update { state ->
        val capitalized = value.replaceFirstChar { c -> if (c.isLowerCase()) c.titlecase() else c.toString() }
        // AJUSTE (categorização automática pela descrição): só sugere enquanto
        // o usuário não tiver escolhido/desmarcado manualmente uma categoria
        // nesta sessão de formulário (ver categoryManuallySet). Sem
        // correspondência de palavra-chave, a categoria atual é preservada.
        val suggestedCategory = if (!state.categoryManuallySet) {
            ExpenseCategoryKeywordMatcher.suggestCategory(capitalized)?.name
        } else null
        state.copy(
            description = capitalized,
            category = suggestedCategory ?: state.category
        )
    }

    fun setAmountRawText(value: String) = _uiState.update { state ->
        val sanitized = MoneyInput.sanitize(value)
        // AJUSTE 19: mudar o valor total em rateio personalizado volta para igual.
        if (state.splitMode == ExpenseEntity.CUSTOM) {
            state.copy(amountRawText = sanitized, splitMode = ExpenseEntity.EQUAL, customAmounts = emptyMap())
        } else {
            state.copy(amountRawText = sanitized)
        }
    }

    /** AJUSTE 9/21: só troca a moeda — nunca converte, nunca mexe no rateio personalizado. */
    fun setCurrency(currency: ExpenseCurrency) = _uiState.update { it.copy(currency = currency) }

    fun setDate(value: String) = _uiState.update { it.copy(date = value) }

    // AJUSTE (categorização automática pela descrição): escolha manual do
    // usuário (inclusive desmarcar) sempre prevalece sobre a sugestão
    // automática a partir daqui, nesta sessão de formulário.
    fun setCategory(value: String?) = _uiState.update { it.copy(category = value, categoryManuallySet = true) }

    // AJUSTE ("Pago por" -> "Dividir entre", v3.3.72): quem pagou entra no rateio se ainda não
    // estiver; ninguém é removido e o usuário pode desmarcá-lo depois em "Dividir entre".
    fun setPayer(participant: TripParticipantEntity) = _uiState.update { state ->
        val withPayer = state.copy(payerId = participant.id, payerName = participant.name)
        if (participant.id in state.selectedParticipantIds) withPayer
        else withPayer.resetToEqualOnParticipantChange(state.selectedParticipantIds + participant.id)
    }

    fun toggleParticipant(participantId: String) = _uiState.update { state ->
        val updated = if (participantId in state.selectedParticipantIds) {
            state.selectedParticipantIds - participantId
        } else {
            state.selectedParticipantIds + participantId
        }
        state.resetToEqualOnParticipantChange(updated)
    }

    fun toggleAll() = _uiState.update { state ->
        val updated = if (state.allSelected) emptySet() else state.participantCandidates.map { it.id }.toSet()
        state.resetToEqualOnParticipantChange(updated)
    }

    // AJUSTE 20: qualquer alteração de participantes em rateio personalizado volta para igual.
    private fun ExpenseFormUiState.resetToEqualOnParticipantChange(updatedSelection: Set<String>): ExpenseFormUiState =
        if (splitMode == ExpenseEntity.CUSTOM) {
            copy(selectedParticipantIds = updatedSelection, splitMode = ExpenseEntity.EQUAL, customAmounts = emptyMap())
        } else {
            copy(selectedParticipantIds = updatedSelection)
        }

    fun setSplitMode(mode: String) = _uiState.update { state ->
        if (mode == ExpenseEntity.CUSTOM && state.splitMode != ExpenseEntity.CUSTOM) {
            // Semeia a personalizada a partir do resultado da divisão igual atual —
            // ponto de partida editável, já respeitando a regra do centavo extra.
            val total = state.amountMinor
            val seeded = if (total != null && state.selectedParticipantIds.isNotEmpty()) {
                ExpenseSplitCalculator.equalSplit(total, state.selectedParticipantIds.toList(), state.ownerId ?: state.payerId)
                    .mapValues { (_, v) -> MoneyInput.fromMinor(v) }
            } else emptyMap()
            state.copy(splitMode = ExpenseEntity.CUSTOM, customAmounts = seeded)
        } else if (mode == ExpenseEntity.EQUAL) {
            state.copy(splitMode = ExpenseEntity.EQUAL, customAmounts = emptyMap())
        } else {
            state
        }
    }

    fun setCustomAmount(participantId: String, rawText: String) = _uiState.update {
        it.copy(customAmounts = it.customAmounts + (participantId to MoneyInput.sanitize(rawText)))
    }

    fun markSaveAttempted() = _uiState.update { it.copy(saveAttempted = true) }

    fun save(onSaved: () -> Unit) {
        val state = _uiState.value
        if (!state.canSave) {
            markSaveAttempted()
            return
        }
        val total = state.amountMinor ?: return
        if (!saveInProgress.compareAndSet(false, true)) return
        _uiState.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val id = expenseId ?: state.forcedId ?: newExpenseId
            // LIM-019 (v3.3.73): numa edição, mantém a data de registro original. Antes o
            // ExpenseEntity era montado sem createdAt e a edição gravava a hora atual — a
            // despesa editada mudava de posição na ordem "por registro" e passava a contar
            // como a mais recente para o grupo recorrente.
            val createdAt = runCatching { expenseRepository.getById(id)?.createdAt }.getOrNull()
                ?: System.currentTimeMillis()
            val expense = ExpenseEntity(
                id = id,
                tripId = travelId,
                createdAt = createdAt,
                description = state.description.trim(),
                amountMinor = total,
                currency = state.currency.code,
                date = state.date,
                paidByParticipantId = state.payerId,
                paidByName = state.payerName,
                splitMode = if (state.showsSplitModeToggle) state.splitMode else ExpenseEntity.EQUAL,
                category = state.category
            )
            val resolvedShares = state.resolvedShares()
            val nameById = (state.participantCandidates.associateBy { it.id }.mapValues { (_, p) -> p.name }) +
                (if (state.payerId !in state.participantCandidates.map { it.id }) mapOf(state.payerId to state.payerName) else emptyMap())
            // AJUSTE (regra do pagador): quando o próprio pagador está entre os
            // participantes selecionados no rateio, sua parcela já nasce Paga —
            // ele pagou a despesa inteira, então não faz sentido "dever a si
            // mesmo". Só se aplica quando ele já está no rateio (nunca o
            // adiciona automaticamente — resolvedShares() já reflete só
            // selectedParticipantIds, sem alteração aqui; desde a v3.3.72 é o
            // setPayer que o inclui em "Dividir entre" ao trocar o pagador).
            val shares = resolvedShares.map { (participantId, amount) ->
                ExpenseShareEntity(
                    id = UUID.randomUUID().toString(),
                    expenseId = id,
                    participantId = participantId,
                    participantName = nameById[participantId] ?: participantId,
                    amountMinor = amount,
                    isPaid = participantId == state.payerId
                )
            }
            try {
                expenseRepository.save(expense, shares, linkTarget)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Falha: nada foi gravado (transação); libera a trava e mantém o formulário como está.
                saveInProgress.set(false)
                _uiState.update { it.copy(isSaving = false, saveFailed = true) }
                return@launch
            }
            // AJUSTE 3 (Backup no Modo Viagem — debounce de 30s): a despesa já
            // está salva no Room na linha acima — onSaved() dispara AGORA, sem
            // esperar nada relacionado a backup/upload (antes, `runCatching {
            // triggerTravelModeBackupIfNeeded() }` chamava backupNow() aqui
            // mesmo e SUSPENDIA até a chamada de rede terminar, atrasando a
            // navegação de volta — essa é a causa do atraso relatado).
            onSaved()
            // Fire-and-forget: elegibilidade (preferência + período da viagem)
            // é local/rápida; o upload em si nunca roda aqui, só agenda o
            // debounce (ver triggerTravelModeBackupIfNeeded).
            launch { runCatching { triggerTravelModeBackupIfNeeded() } }
        }
    }

    /**
     * AJUSTE 3 (Backup no Modo Viagem — debounce de 30s): quando a preferência
     * está ativada e a data de hoje está dentro do período (start/end,
     * inclusive) da viagem desta despesa, agenda — não executa diretamente —
     * o backup completo já existente, via um único `WorkManager` (unique work
     * "travel_mode_backup_debounce" com `ExistingWorkPolicy.REPLACE` e 30s de
     * atraso inicial). Cada nova despesa elegível reagenda esse mesmo
     * trabalho, cancelando o atraso anterior e recomeçando a contagem — só a
     * última despesa da janela efetivamente dispara o upload, 30s depois de o
     * usuário parar de lançar despesas (ver [TravelModeBackupWorker]). O
     * agendamento é persistido pelo próprio WorkManager, não por um `delay()`
     * em memória — sobrevive ao app ser fechado antes dos 30s.
     */
    private suspend fun triggerTravelModeBackupIfNeeded() {
        if (!cloudBackupPreferences.travelModeBackupEnabled.first()) return
        val travel = travelRepository.getById(travelId) ?: return
        val start = runCatching { LocalDate.parse(travel.startDate) }.getOrNull() ?: return
        val end = runCatching { LocalDate.parse(travel.endDate) }.getOrNull() ?: return
        val today = LocalDate.now()
        if (today.isBefore(start) || today.isAfter(end)) return
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            TravelModeBackupWorker.WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<TravelModeBackupWorker>()
                .setInitialDelay(30, TimeUnit.SECONDS)
                .build()
        )
    }
}

/** AJUSTE 13: usuário principal sempre primeiro; demais em ordem alfabética pelo nome completo. */
private fun List<TripParticipantEntity>.ordered(): List<TripParticipantEntity> =
    sortedWith(compareByDescending<TripParticipantEntity> { it.isOwner }.thenBy { it.name.lowercase() })
