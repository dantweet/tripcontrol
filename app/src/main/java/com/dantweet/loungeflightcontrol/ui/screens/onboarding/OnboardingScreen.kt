package com.dantweet.loungeflightcontrol.ui.screens.onboarding

import com.dantweet.loungeflightcontrol.ui.screens.backup_local.TripRemovalConfirmDialog
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.ui.components.AppIcons
import com.dantweet.loungeflightcontrol.ui.components.PrimaryButton
import com.dantweet.loungeflightcontrol.ui.components.SecondaryButton
import com.dantweet.loungeflightcontrol.ui.screens.cards.CardEditScreen
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightFormScreen
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightsViewModel
import com.dantweet.loungeflightcontrol.ui.screens.manage_cloud_backups.ManageCloudBackupsViewModel
import com.dantweet.loungeflightcontrol.ui.screens.settings.SettingsViewModel
import com.dantweet.loungeflightcontrol.ui.screens.travel_edit.TravelEditScreen
import com.dantweet.loungeflightcontrol.ui.theme.AppTextStyles
import com.dantweet.loungeflightcontrol.ui.theme.OnboardingDotGap
import com.dantweet.loungeflightcontrol.ui.theme.OnboardingDotSize
import com.dantweet.loungeflightcontrol.ui.theme.OnboardingHeroCircle
import com.dantweet.loungeflightcontrol.ui.theme.OnboardingHeroIcon
import com.dantweet.loungeflightcontrol.ui.theme.ShapeFull
import com.dantweet.loungeflightcontrol.ui.theme.Space12
import com.dantweet.loungeflightcontrol.ui.theme.Space16
import com.dantweet.loungeflightcontrol.ui.theme.Space24
import com.dantweet.loungeflightcontrol.ui.theme.Space32
import com.dantweet.loungeflightcontrol.ui.theme.Space8
import kotlinx.coroutines.launch

/**
 * AJUSTE (Onboarding Inicial): dedicated full-screen first-run experience —
 * Google -> Viagem -> Voo -> Cartão -> Tudo pronto -> Home. Every cadastro step
 * composes the EXACT existing screen (TravelEditScreen/FlightFormScreen/
 * CardEditScreen, same ViewModels) directly — no nested NavHost/new routes —
 * with its onBack/onSaved callbacks pointed at [OnboardingViewModel] instead of
 * the normal in-app navigation, which both this screen and [FlightFormScreen]'s
 * [FlightsViewModel] get via plain `hiltViewModel()` (Activity-scoped, since
 * onboarding itself sits outside any NavBackStackEntry).
 */
@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (!state.loaded) return

    // Reacts to EVERY path that marks onboarding done — "Começar a usar" on the
    // final step, or the "Encerrar configuração" action available on every
    // earlier step — so a single completion signal always leaves this screen,
    // instead of each call site having to separately remember to navigate.
    LaunchedEffect(state.completed) {
        if (state.completed) onFinished()
    }
    if (state.completed) return

    // showForm resets automatically whenever the step changes (e.g. after a save
    // advances to the next step) so the next step always starts on its intro pane.
    var showForm by remember(state.step) { mutableStateOf(false) }

    // AJUSTE (voltar durante um formulário reaproveitado): TravelEditScreen/
    // FlightFormScreen/CardEditScreen are composed directly here, never pushed
    // as their own NavBackStackEntry — so without this, system Back while one
    // is open would fall through to AppNavGraph's own root "press back again to
    // exit" handler (this screen IS the nav graph's root whenever onboarding is
    // the start destination) instead of returning to the step's intro pane.
    // Registered OUTSIDE the `when` below so it stays a single call site; each
    // reused screen's OWN BackHandler (e.g. CardEditScreen's unsaved-changes
    // exit dialog) is registered deeper in composition and still wins first
    // while it's enabled — this only fires once that inner handler, if any, is
    // disabled or absent.
    val onFormBack: () -> Unit = when (state.step) {
        OnboardingStep.TRAVEL -> viewModel::onTravelStepReturnedWithoutSaving
        OnboardingStep.FLIGHT -> viewModel::onFlightStepReturned
        OnboardingStep.CARD -> viewModel::onCardStepReturned
        else -> viewModel::finishOnboarding
    }
    BackHandler(enabled = showForm, onBack = onFormBack)

    // AJUSTE (verificação de backup em todos os pontos de primeiro login):
    // this overlay can be triggered either from the Google step itself or
    // from the "Tudo pronto" step's own "Conectar com Google" button — kept
    // as a single rendering site, above the per-step `when` below, so both
    // entry points share the exact same check/prompt/restore experience
    // regardless of which step is otherwise active.
    val backupCheck = state.backupCheck
    if (backupCheck != BackupCheckState.Idle) {
        when (backupCheck) {
            // AJUSTE (Verificação e restauração de backup no onboarding): listing
            // reuses ManageCloudBackupsViewModel exactly as "Gerenciar Backups em
            // Nuvem" already does (same CloudBackupManager.listAvailableBackups())
            // — never a parallel Drive query.
            BackupCheckState.Checking -> {
                val manageCloudBackupsViewModel: ManageCloudBackupsViewModel = hiltViewModel()
                BackupCheckLoading(manageCloudBackupsViewModel, viewModel)
            }
            is BackupCheckState.Found -> {
                OnboardingScaffold(
                    step = state.step,
                    icon = AppIcons.Restore,
                    title = stringResource(R.string.onboarding_backup_found_title),
                    description = stringResource(R.string.onboarding_backup_found_message),
                    primaryText = stringResource(R.string.action_yes),
                    onPrimary = viewModel::confirmRestore,
                    onFinishEarly = viewModel::finishOnboarding,
                    secondaryText = stringResource(R.string.action_no),
                    onSecondary = viewModel::declineRestore
                )
            }
            // AJUSTE (Verificação e restauração de backup no onboarding): restoring
            // reuses SettingsViewModel.restoreSelectedBackup() — the exact same
            // mechanism "Gerenciar Backups em Nuvem" already uses — never a new
            // restore implementation.
            is BackupCheckState.Restoring -> {
                val settingsViewModel: SettingsViewModel = hiltViewModel()
                BackupRestoring(backupCheck.fileId, settingsViewModel, viewModel)
            }
            BackupCheckState.Idle -> Unit
        }
        return
    }

    when (state.step) {
        OnboardingStep.GOOGLE -> GoogleStep(state, viewModel)
        OnboardingStep.TRAVEL -> if (showForm) {
            TravelEditScreen(
                onBack = viewModel::onTravelStepReturnedWithoutSaving,
                onSaved = { id -> viewModel.onTravelCreated(id) }
            )
        } else {
            TravelStep(onCreate = { showForm = true }, onSkip = viewModel::skipTravel, viewModel = viewModel)
        }
        OnboardingStep.FLIGHT -> {
            val flightsViewModel: FlightsViewModel = hiltViewModel()
            val scope = rememberCoroutineScope()
            if (showForm) {
                FlightFormScreen(
                    viewModel = flightsViewModel,
                    onBack = viewModel::onFlightStepReturned,
                    onSaved = { id, exit ->
                        viewModel.linkFlightToOnboardingTravel(id)
                        if (exit) viewModel.onFlightStepReturned()
                    }
                )
            } else {
                FlightStep(
                    hasTravel = state.travelId != null,
                    onAddFlight = {
                        scope.launch {
                            // AJUSTE (voo com contexto da viagem): mesmo pré-preenchimento de
                            // datas que TravelDetailScreen's "Novo voo" já usa — o formulário
                            // de Voo em si não muda, só ganha o mesmo contexto que já recebe
                            // quando aberto a partir de uma viagem existente.
                            val travel = viewModel.currentOnboardingTravel()
                            flightsViewModel.openAddForm(travelStartDate = travel?.startDate, travelEndDate = travel?.endDate)
                            showForm = true
                        }
                    },
                    onSkip = viewModel::skipFlight,
                    viewModel = viewModel
                )
            }
        }
        OnboardingStep.CARD -> if (showForm) {
            CardEditScreen(onBack = viewModel::onCardStepReturned)
        } else {
            CardStep(onCreate = { showForm = true }, onSkip = viewModel::skipCard, viewModel = viewModel)
        }
        OnboardingStep.FINISH -> FinishStep(state, viewModel)
    }
}

private val StepOrder = listOf(OnboardingStep.GOOGLE, OnboardingStep.TRAVEL, OnboardingStep.FLIGHT, OnboardingStep.CARD)

@Composable
private fun OnboardingScaffold(
    step: OnboardingStep,
    icon: ImageVector,
    title: String,
    description: String,
    primaryText: String,
    onPrimary: () -> Unit,
    onFinishEarly: () -> Unit,
    secondaryText: String? = null,
    onSecondary: (() -> Unit)? = null,
    extraContent: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space16, vertical = Space12),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = stringResource(R.string.onboarding_end_setup),
                style = AppTextStyles.linkAction,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFinishEarly
                )
            )
        }

        StepDots(current = step)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = Space32),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(OnboardingHeroCircle)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(OnboardingHeroIcon)
                )
            }
            Spacer(Modifier.height(Space24))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(Space8))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (extraContent != null) {
                Spacer(Modifier.height(Space16))
                extraContent()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space24, vertical = Space16),
            verticalArrangement = Arrangement.spacedBy(Space12)
        ) {
            PrimaryButton(text = primaryText, onClick = onPrimary)
            if (secondaryText != null && onSecondary != null) {
                SecondaryButton(text = secondaryText, onClick = onSecondary)
            }
        }
    }
}

@Composable
private fun StepDots(current: OnboardingStep) {
    val currentIndex = StepOrder.indexOf(current).let { if (it < 0) StepOrder.size else it }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = Space16),
        horizontalArrangement = Arrangement.Center
    ) {
        StepOrder.forEachIndexed { index, _ ->
            val active = index <= currentIndex
            Box(
                modifier = Modifier
                    .padding(horizontal = OnboardingDotGap / 2)
                    .size(OnboardingDotSize)
                    .clip(ShapeFull)
                    .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}

@Composable
private fun GoogleStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    // The backupCheck != Idle overlay (Checking/Found/Restoring) is rendered
    // above this, at the top of OnboardingScreen — this composable only ever
    // runs for the plain Idle state (not yet connected, or already connected).
    val context = LocalContext.current
    if (state.isSignedIn) {
        OnboardingScaffold(
            step = OnboardingStep.GOOGLE,
            icon = AppIcons.CheckCircle,
            title = stringResource(R.string.onboarding_google_connected_title),
            description = stringResource(R.string.onboarding_google_connected_description, state.signedInEmail),
            primaryText = stringResource(R.string.onboarding_continue),
            onPrimary = viewModel::skipGoogle,
            onFinishEarly = viewModel::finishOnboarding
        )
    } else {
        OnboardingScaffold(
            step = OnboardingStep.GOOGLE,
            icon = AppIcons.CloudUpload,
            title = stringResource(R.string.onboarding_google_title),
            description = stringResource(R.string.onboarding_google_description),
            primaryText = stringResource(R.string.onboarding_google_connect),
            onPrimary = { viewModel.connectGoogle(context) },
            onFinishEarly = viewModel::finishOnboarding,
            secondaryText = stringResource(R.string.onboarding_skip_for_now),
            onSecondary = viewModel::skipGoogle,
            extraContent = if (state.signInFailed) {
                { Text(
                    text = stringResource(
                        if (state.signInNoAccount) R.string.google_no_account else R.string.onboarding_google_error
                    ),
                    style = AppTextStyles.linkAction,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                ) }
            } else null
        )
    }
}

/**
 * AJUSTE (Verificação e restauração de backup no onboarding): a brief, silent
 * loading state while [manageCloudBackupsViewModel] lists the just-connected
 * account's cloud backups — same spinner idiom already used by
 * ManageCloudBackupsScreen's own loading state. Resolves to
 * [OnboardingViewModel.onBackupCheckResolved] with the most recent backup's
 * id (the list already comes sorted newest-first), or null for "nothing to
 * offer" (no backups, or the listing failed/was declined) — section 7/8 of
 * the prompt: either case simply continues the onboarding, never an error
 * message here.
 */
@Composable
private fun BackupCheckLoading(manageCloudBackupsViewModel: ManageCloudBackupsViewModel, viewModel: OnboardingViewModel) {
    val state by manageCloudBackupsViewModel.uiState.collectAsStateWithLifecycle()
    var consentPending by remember { mutableStateOf(false) }
    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        consentPending = false
        if (result.resultCode == Activity.RESULT_OK) {
            manageCloudBackupsViewModel.onConsentGranted()
        } else {
            viewModel.onBackupCheckResolved(null)
        }
    }
    LaunchedEffect(manageCloudBackupsViewModel) {
        manageCloudBackupsViewModel.consentEvent.collect { pendingIntent ->
            consentPending = true
            consentLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }
    }
    LaunchedEffect(state.loading, state.backups, consentPending) {
        if (!state.loading && !consentPending) {
            viewModel.onBackupCheckResolved(state.backups.firstOrNull()?.fileId)
        }
    }
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

/**
 * AJUSTE (Verificação e restauração de backup no onboarding): drives the
 * existing [SettingsViewModel.restoreSelectedBackup] (default = every
 * section, same as any other full cloud restore) exactly once for [fileId],
 * then resolves to [OnboardingViewModel.onBackupRestored]/[OnboardingViewModel.onBackupRestoreFailed]
 * from the same success/error signal "Gerenciar Backups em Nuvem" already
 * reacts to (`cloudMessage`) — no new restore logic, no new error handling.
 */
@Composable
private fun BackupRestoring(fileId: String, settingsViewModel: SettingsViewModel, viewModel: OnboardingViewModel) {
    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            settingsViewModel.onConsentGranted()
        } else {
            viewModel.onBackupRestoreFailed()
        }
    }
    LaunchedEffect(settingsViewModel) {
        settingsViewModel.consentEvent.collect { pendingIntent ->
            consentLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }
    }
    LaunchedEffect(settingsViewModel) {
        settingsViewModel.cloudMessage.collect { resId ->
            // AJUSTE (Rodada 12, auditoria B06): restauração parcial também já trocou os dados.
            if (resId == R.string.cloud_restore_success || resId == R.string.backup_restore_partial) {
                viewModel.onBackupRestored()
            } else {
                viewModel.onBackupRestoreFailed()
            }
        }
    }
    LaunchedEffect(fileId) {
        settingsViewModel.restoreSelectedBackup(fileId)
    }
    // AJUSTE (Rodada 12, auditoria B03): restaurar apagaria viagens do aparelho — pede confirmação.
    val tripRemovalPrompt by settingsViewModel.tripRemovalPrompt.collectAsStateWithLifecycle()
    tripRemovalPrompt?.let { pending ->
        TripRemovalConfirmDialog(
            trips = pending.trips,
            onConfirm = settingsViewModel::confirmTripRemoval,
            onDismiss = settingsViewModel::declineTripRemoval
        )
    }

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun TravelStep(onCreate: () -> Unit, onSkip: () -> Unit, viewModel: OnboardingViewModel) {
    OnboardingScaffold(
        step = OnboardingStep.TRAVEL,
        icon = AppIcons.Route,
        title = stringResource(R.string.onboarding_travel_title),
        description = stringResource(R.string.onboarding_travel_description),
        primaryText = stringResource(R.string.onboarding_travel_create),
        onPrimary = onCreate,
        onFinishEarly = viewModel::finishOnboarding,
        secondaryText = stringResource(R.string.onboarding_skip),
        onSecondary = onSkip
    )
}

@Composable
private fun FlightStep(
    hasTravel: Boolean,
    onAddFlight: () -> Unit,
    onSkip: () -> Unit,
    viewModel: OnboardingViewModel
) {
    OnboardingScaffold(
        step = OnboardingStep.FLIGHT,
        icon = AppIcons.Flight,
        title = stringResource(R.string.onboarding_flight_title),
        description = stringResource(R.string.onboarding_flight_description),
        primaryText = stringResource(
            if (hasTravel) R.string.onboarding_flight_add_to_travel else R.string.onboarding_flight_create
        ),
        onPrimary = onAddFlight,
        onFinishEarly = viewModel::finishOnboarding,
        secondaryText = stringResource(R.string.onboarding_skip),
        onSecondary = onSkip
    )
}

@Composable
private fun CardStep(onCreate: () -> Unit, onSkip: () -> Unit, viewModel: OnboardingViewModel) {
    OnboardingScaffold(
        step = OnboardingStep.CARD,
        icon = AppIcons.CreditCard,
        title = stringResource(R.string.onboarding_card_title),
        description = stringResource(R.string.onboarding_card_description),
        primaryText = stringResource(R.string.onboarding_card_create),
        onPrimary = onCreate,
        onFinishEarly = viewModel::finishOnboarding,
        secondaryText = stringResource(R.string.onboarding_skip),
        onSecondary = onSkip
    )
}

@Composable
private fun FinishStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = Space32),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(OnboardingHeroCircle)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(OnboardingHeroIcon)
                )
            }
            Spacer(Modifier.height(Space24))
            Text(
                text = stringResource(R.string.onboarding_finish_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(Space8))
            Text(
                text = stringResource(R.string.onboarding_finish_description),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space24, vertical = Space16),
            verticalArrangement = Arrangement.spacedBy(Space12)
        ) {
            if (!state.isSignedIn) {
                SecondaryButton(
                    text = stringResource(R.string.onboarding_google_connect),
                    icon = AppIcons.CloudUpload,
                    onClick = { viewModel.connectGoogle(context) }
                )
            }
            PrimaryButton(
                text = stringResource(R.string.onboarding_finish_start),
                onClick = viewModel::finishOnboarding
            )
        }
    }
}
