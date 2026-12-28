package com.dantweet.loungeflightcontrol.ui.screens.onboarding

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.cloud.GoogleAuthManager
import com.dantweet.loungeflightcontrol.data.cloud.SignInResult
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.CardRepository
import com.dantweet.loungeflightcontrol.data.repository.FlightRepository
import com.dantweet.loungeflightcontrol.data.repository.TravelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** AJUSTE (Onboarding Inicial): ordered sequence of the new first-run onboarding —
 *  persisted by name in [UserPreferences.onboardingStep] so the flow resumes on
 *  the exact step it was on if the app is closed mid-way. */
enum class OnboardingStep { GOOGLE, TRAVEL, FLIGHT, CARD, FINISH }

/**
 * AJUSTE (Verificação e restauração de backup no onboarding): transient (never
 * persisted) state of the post-Google-connect backup check — only ever set
 * while the user is on [OnboardingStep.GOOGLE] during THIS onboarding run; a
 * process death mid-check simply loses it, same as any other in-memory
 * ViewModel state, and the user lands back on the Google step to retry.
 */
sealed interface BackupCheckState {
    data object Idle : BackupCheckState
    data object Checking : BackupCheckState
    data class Found(val fileId: String) : BackupCheckState
    data class Restoring(val fileId: String) : BackupCheckState
}

data class OnboardingUiState(
    // true only once the persisted state has loaded at least once — the gate in
    // AppNavGraph waits on this before picking a start destination, so a fresh
    // install is never shown Home for a frame before correctly switching to
    // onboarding (and vice-versa for an upgrading install).
    val loaded: Boolean = false,
    val completed: Boolean = false,
    val step: OnboardingStep = OnboardingStep.GOOGLE,
    val travelId: String? = null,
    val signedInEmail: String = "",
    val signInFailed: Boolean = false,
    // AJUSTE (Rodada 12, auditoria Q11): falha por não haver conta Google no aparelho.
    val signInNoAccount: Boolean = false,
    val backupCheck: BackupCheckState = BackupCheckState.Idle
) {
    val isSignedIn: Boolean get() = signedInEmail.isNotBlank()
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val authManager: GoogleAuthManager,
    private val travelRepository: TravelRepository,
    private val cardRepository: CardRepository,
    private val flightRepository: FlightRepository
) : ViewModel() {

    // null = sem erro; false = falha técnica; true = nenhuma conta no aparelho.
    private val _signInFailure = MutableStateFlow<Boolean?>(null)
    private val _backupCheck = MutableStateFlow<BackupCheckState>(BackupCheckState.Idle)

    // Pre-combined so the top-level combine() below stays within the 5-flow typed overload.
    private val signInExtrasFlow = combine(_signInFailure, _backupCheck) { failure, backupCheck -> failure to backupCheck }

    val uiState: StateFlow<OnboardingUiState> = combine(
        userPreferences.onboardingCompleted,
        userPreferences.onboardingStep,
        userPreferences.onboardingTravelId,
        authManager.signedInEmail,
        signInExtrasFlow
    ) { completed, stepName, travelId, email, (failure, backupCheck) ->
        OnboardingUiState(
            loaded = true,
            completed = completed,
            step = runCatching { OnboardingStep.valueOf(stepName) }.getOrDefault(OnboardingStep.GOOGLE),
            travelId = travelId.ifBlank { null },
            signedInEmail = email,
            signInFailed = failure != null,
            signInNoAccount = failure == true,
            backupCheck = backupCheck
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OnboardingUiState()
    )

    // AJUSTE (Verificação e restauração de backup no onboarding): which steps to
    // skip because the restored backup already had that data — set once, right
    // after a successful restore (see [onBackupRestored]), never persisted.
    // Empty for every onboarding run that never restores a backup, so the
    // existing goToTravel()/goToFlight()/goToCard() sequence is completely
    // unaffected for that (today's only) case.
    private val _skipSteps = MutableStateFlow<Set<OnboardingStep>>(emptySet())

    // AJUSTE (verificação de backup em todos os pontos de primeiro login):
    // captured when a check starts, so the post-check navigation only forces
    // a step change (goToTravel) when the check started from the Google step
    // itself — the "Tudo pronto" step's own "Conectar com Google" button
    // triggers the exact same check/prompt/restore state machine, but a
    // "nothing to offer"/declined outcome from there must leave the user
    // right where they already were (Tudo pronto), never jump them backward.
    // An actual restore ([onBackupRestored]) always re-evaluates where to
    // land regardless of this flag — restoring real data should always be
    // considered, no matter which step triggered the check.
    private var backupCheckStartedFromGoogleStep = false

    /**
     * Must be called with an Activity context (Credential Manager shows UI) —
     * same requirement as every other caller of [GoogleAuthManager.signIn].
     * Also reused as-is by the "Tudo pronto" step's own offer to connect for a
     * user who skipped the first Google step — both call sites trigger the
     * same post-login backup check (AJUSTE: Verificação e restauração de
     * backup no onboarding / verificação em todos os pontos de primeiro login).
     */
    fun connectGoogle(context: Context) {
        viewModelScope.launch {
            _signInFailure.value = null
            val wasOnGoogleStep = uiState.value.step == OnboardingStep.GOOGLE
            when (authManager.signIn(context)) {
                is SignInResult.Success -> {
                    backupCheckStartedFromGoogleStep = wasOnGoogleStep
                    _backupCheck.value = BackupCheckState.Checking
                }
                is SignInResult.Cancelled -> Unit
                is SignInResult.NoAccount -> _signInFailure.value = true
                is SignInResult.Error -> _signInFailure.value = false
            }
        }
    }

    fun skipGoogle() = goToTravel()

    // AJUSTE (Verificação e restauração de backup no onboarding): called by the
    // UI once it has listed the signed-in account's cloud backups (reusing
    // CloudBackupManager/ManageCloudBackupsViewModel's existing listing —
    // never duplicated here) — [mostRecentFileId] is null when there are none,
    // or the listing failed/needs consent in a way the UI already resolved to
    // "nothing to offer". Either path simply continues the onboarding exactly
    // as before this ajuste (section 7/8 of the prompt: no backup and a failed
    // check behave the same — fail open, never block the flow).
    fun onBackupCheckResolved(mostRecentFileId: String?) {
        _backupCheck.value = if (mostRecentFileId != null) {
            BackupCheckState.Found(mostRecentFileId)
        } else {
            BackupCheckState.Idle
        }
        if (mostRecentFileId == null && backupCheckStartedFromGoogleStep) goToTravel()
    }

    /** "Não" on the restore prompt — no restoration, no data change, resumes
     *  the onboarding exactly as if no backup had been found. */
    fun declineRestore() {
        _backupCheck.value = BackupCheckState.Idle
        if (backupCheckStartedFromGoogleStep) goToTravel()
    }

    fun confirmRestore() {
        val fileId = (_backupCheck.value as? BackupCheckState.Found)?.fileId ?: return
        _backupCheck.value = BackupCheckState.Restoring(fileId)
    }

    /**
     * Called by the UI after the reused restore mechanism (SettingsViewModel.
     * restoreSelectedBackup — never duplicated here) reports success. Decides
     * whether to end the onboarding immediately (Viagem + Cartão + Voo all
     * present) or continue it, skipping only the steps whose data the restore
     * already recovered — see [_skipSteps].
     */
    fun onBackupRestored() {
        viewModelScope.launch {
            val hasTravel = travelRepository.getAllList().isNotEmpty()
            val hasCard = cardRepository.getActiveCards().first().isNotEmpty()
            val hasFlight = flightRepository.getAllList().isNotEmpty()
            _backupCheck.value = BackupCheckState.Idle
            if (hasTravel && hasCard && hasFlight) {
                finishOnboarding()
                return@launch
            }
            _skipSteps.value = buildSet {
                if (hasTravel) add(OnboardingStep.TRAVEL)
                if (hasFlight) add(OnboardingStep.FLIGHT)
                if (hasCard) add(OnboardingStep.CARD)
            }
            goToTravel()
        }
    }

    /** A failed restore (section 8 of the prompt): never corrupts onboarding
     *  state — simply continues exactly as if no backup had been restored. */
    fun onBackupRestoreFailed() {
        _backupCheck.value = BackupCheckState.Idle
        if (backupCheckStartedFromGoogleStep) goToTravel()
    }

    private fun goToTravel() = advanceTo(OnboardingStep.TRAVEL)
    private fun goToFlight() = advanceTo(OnboardingStep.FLIGHT)
    private fun goToCard() = advanceTo(OnboardingStep.CARD)
    private fun goToFinish() = setStep(OnboardingStep.FINISH)

    /** Lands on [step], or — only when a backup restore marked it in
     *  [_skipSteps] as already satisfied — the next step after it in the fixed
     *  TRAVEL -> FLIGHT -> CARD -> FINISH sequence that isn't. A run that never
     *  restores a backup always finds [_skipSteps] empty, so this behaves
     *  exactly like `setStep(step)` did before this ajuste. */
    private fun advanceTo(step: OnboardingStep) {
        var candidate = step
        while (candidate != OnboardingStep.FINISH && candidate in _skipSteps.value) {
            candidate = when (candidate) {
                OnboardingStep.GOOGLE -> OnboardingStep.TRAVEL
                OnboardingStep.TRAVEL -> OnboardingStep.FLIGHT
                OnboardingStep.FLIGHT -> OnboardingStep.CARD
                OnboardingStep.CARD -> OnboardingStep.FINISH
                OnboardingStep.FINISH -> OnboardingStep.FINISH
            }
        }
        setStep(candidate)
    }

    fun skipTravel() = goToFlight()

    /** Called when the reused TravelEditScreen saves a new trip — keeps the
     *  created travel's id so the Voo step can auto-link to it (see
     *  [TravelRepository.linkFlight]), persisted so it survives the app being
     *  closed between this step and the next. */
    fun onTravelCreated(travelId: String) {
        viewModelScope.launch {
            userPreferences.setOnboardingTravelId(travelId)
            goToFlight()
        }
    }

    /** Returning from TravelEditScreen without saving (system back/cancel) still
     *  advances the onboarding sequence — the Voo step is always offered next
     *  regardless of whether a trip was created. */
    fun onTravelStepReturnedWithoutSaving() = goToFlight()

    fun skipFlight() = goToCard()

    fun onFlightStepReturned() = goToCard()

    /** The travel created earlier in this onboarding run, re-fetched fresh right
     *  before opening the Voo form so its current startDate/endDate can pre-fill
     *  the flight's date — mirrors how TravelDetailScreen's "Novo voo" already
     *  passes travelStartDate/travelEndDate into FlightsViewModel.openAddForm(). */
    suspend fun currentOnboardingTravel(): TravelEntity? =
        uiState.value.travelId?.let { travelRepository.getById(it) }

    /** Reuses [TravelRepository.linkFlight] directly — the same cross-ref insert
     *  TravelDetailViewModel.linkFlight() performs — since onboarding never opens
     *  TravelDetailScreen (so no TravelDetailViewModel instance exists to reuse). */
    fun linkFlightToOnboardingTravel(flightId: String) {
        val travelId = uiState.value.travelId ?: return
        viewModelScope.launch { travelRepository.linkFlight(travelId, flightId) }
    }

    fun skipCard() = goToFinish()

    /** Returning from CardEditScreen — its own onBack already doubles as the
     *  post-save callback (see CardEditScreen's "Salvar" button), so this single
     *  method correctly advances the flow whether a card was saved or not. */
    fun onCardStepReturned() = goToFinish()

    private fun setStep(step: OnboardingStep) {
        viewModelScope.launch { userPreferences.setOnboardingStep(step.name) }
    }

    /** "Começar a usar" on the final step, or the explicit "Encerrar" action
     *  available on every earlier step — both just mark the onboarding done.
     *  Never touches any cadastro already made during the flow. */
    fun finishOnboarding() {
        viewModelScope.launch { userPreferences.setOnboardingCompleted(true) }
    }
}
