package com.dantweet.loungeflightcontrol.ui.navigation

import androidx.navigation.NavHostController
import androidx.navigation.NavBackStackEntry
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.dantweet.loungeflightcontrol.ui.retrospective.RetrospectiveRoute
import com.dantweet.loungeflightcontrol.ui.screens.splash.SplashScreen
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.util.Consumer
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import kotlinx.coroutines.launch
import com.dantweet.minigameflight.GameScreen
import com.dantweet.minigameflight.ui.theme.SalasVipTheme as FlightRunnerTheme
import com.dantweet.loungeflightcontrol.ui.screens.backup_cloud.BackupCloudScreen
import com.dantweet.loungeflightcontrol.ui.screens.backup_local.BackupLocalScreen
import com.dantweet.loungeflightcontrol.ui.screens.language_region.LanguageRegionScreen
import com.dantweet.loungeflightcontrol.ui.screens.cards.CardEditScreen
import com.dantweet.loungeflightcontrol.ui.screens.cards.CardsScreen
import com.dantweet.loungeflightcontrol.ui.screens.flight_settings.FlightSettingsScreen
import com.dantweet.loungeflightcontrol.ui.screens.people.PeopleScreen
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightFormScreen
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightViewScreen
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightsScreen
import com.dantweet.loungeflightcontrol.ui.screens.flights.FlightsViewModel
import com.dantweet.loungeflightcontrol.ui.screens.history.HistoryScreen
import com.dantweet.loungeflightcontrol.ui.screens.home.HomeScreen
import com.dantweet.loungeflightcontrol.ui.screens.lounge_detail.LoungeDetailScreen
import com.dantweet.loungeflightcontrol.ui.screens.lounges.LoungesScreen
import com.dantweet.loungeflightcontrol.ui.screens.programs.ProgramsScreen
import com.dantweet.loungeflightcontrol.ui.screens.registrar.RegistrarUtilizacaoScreen
import com.dantweet.loungeflightcontrol.ui.screens.sala_edit.SalaEditScreen
import com.dantweet.loungeflightcontrol.ui.screens.licenses.LicensesScreen
import com.dantweet.loungeflightcontrol.ui.screens.nerd_stats.NerdStatsScreen
import com.dantweet.loungeflightcontrol.ui.screens.other_apps.OtherAppsScreen
import com.dantweet.loungeflightcontrol.ui.screens.expenses.ExpensesScreen
import com.dantweet.loungeflightcontrol.ui.screens.expense_form.ExpenseFormScreen
import com.dantweet.loungeflightcontrol.ui.screens.expense_detail.ExpenseDetailScreen
import com.dantweet.loungeflightcontrol.ui.screens.settlements.SettlementsScreen
import com.dantweet.loungeflightcontrol.ui.screens.batch_settle.BatchSettleScreen
import com.dantweet.loungeflightcontrol.ui.screens.travel_guide.TravelGuideEntryFormScreen
import com.dantweet.loungeflightcontrol.ui.screens.travel_guide.TravelGuideScreen
import com.dantweet.loungeflightcontrol.ui.screens.travel_guide.TravelGuidesScreen
import com.dantweet.loungeflightcontrol.ui.screens.travel_guide.TripGuideScreen
import com.dantweet.loungeflightcontrol.ui.screens.manage_cloud_backups.ManageCloudBackupsScreen
import com.dantweet.loungeflightcontrol.ui.screens.onboarding.OnboardingScreen
import com.dantweet.loungeflightcontrol.ui.screens.onboarding.OnboardingViewModel
import com.dantweet.loungeflightcontrol.ui.screens.settings.SettingsScreen
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.PendingExpenseActionDialogs
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.TravelDetailScreen
import com.dantweet.loungeflightcontrol.ui.screens.travel_detail.TravelDetailViewModel
import com.dantweet.loungeflightcontrol.ui.screens.travel_edit.TravelEditScreen
import com.dantweet.loungeflightcontrol.ui.screens.traveler_profile.TravelerProfileScreen
import com.dantweet.loungeflightcontrol.ui.screens.travels.TravelsScreen

private const val SLIDE_DURATION = 250

@Composable
fun AppNavGraph() {
    var showSplash by remember { mutableStateOf(true) }
    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
        return
    }

    // AJUSTE (Onboarding Inicial): decides the NavHost's start destination exactly
    // once, right after the splash animation — long enough in practice for
    // UserPreferences.onboardingCompleted's first DataStore value to have already
    // loaded (same tolerance the rest of the app already has for this kind of
    // first-read timing). onboardingViewModel is deliberately un-keyed (plain
    // hiltViewModel(), Activity-scoped) so OnboardingScreen below reuses this
    // exact same instance/state instead of a second one.
    val onboardingViewModel: OnboardingViewModel = hiltViewModel()
    val onboardingGateState by onboardingViewModel.uiState.collectAsStateWithLifecycle()
    if (!onboardingGateState.loaded) return
    val startDestination = remember { if (onboardingGateState.completed) Screen.Home.route else Screen.Onboarding.route }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in Screen.topLevelRoutes
    var autoOpenFlightForm by remember { mutableStateOf(false) }
    // AJUSTE 7.2: only the Home quick-access "Adicionar Voo" entry point needs Back
    // to skip past the Flights tab (that it switched to under the hood) straight to
    // Home — every other way of opening FlightForm keeps popping one step, unchanged.
    var flightFormOpenedFromHome by remember { mutableStateOf(false) }

    // Easter egg: FlightRunner minigame (com.dantweet.minigameflight) triggered
    // by 7 consecutive taps on the Voos icon in BottomNavBar — rendered as an
    // overlay on top of the Scaffold below so it never interrupts normal
    // navigation/back-stack behavior. AJUSTE 3: previously PlaneLaunchAnimation
    // (see ui/components/PlaneLaunchAnimation.kt, kept in the project, inactive).
    var showFlightsEasterEgg by remember { mutableStateOf(false) }

    // Forward onNewIntent to the NavController so notification deep links work
    // even when the app is already open (foreground or background).
    val activity = LocalContext.current as? ComponentActivity
    DisposableEffect(navController) {
        val listener = Consumer<Intent> { navController.handleDeepLink(it) }
        activity?.addOnNewIntentListener(listener)
        onDispose { activity?.removeOnNewIntentListener(listener) }
    }

    // Official app-exit animation: the same splash screen (reused, reversed) plays
    // when the user backs all the way out — i.e. system Back with nothing left in the
    // nav back stack to pop. Any other exit path (Recents, swipe-up, task kill) never
    // goes through onBackPressed, so it's untouched.
    //
    // Three-press confirmation within ~2s of each other to avoid accidental exits:
    // 1st press — no visible effect, just starts the window. 2nd press inside the
    // window — shows a discreet Snackbar ("Pressione voltar novamente para sair") and
    // restarts the window. 3rd press inside the window — triggers the exit animation.
    // A press after the window elapsed is always treated as a fresh "1st press".
    var showExitAnimation by remember { mutableStateOf(false) }
    var exitTapCount by remember { mutableIntStateOf(0) }
    var lastExitTapAt by remember { mutableLongStateOf(0L) }
    val exitSnackbarHostState = remember { SnackbarHostState() }
    val exitScope = rememberCoroutineScope()
    val exitSnackbarMessage = stringResource(R.string.app_exit_confirm_message)
    BackHandler(enabled = navController.previousBackStackEntry == null && !showExitAnimation) {
        val now = System.currentTimeMillis()
        exitTapCount = if (now - lastExitTapAt <= 2_000L) exitTapCount + 1 else 1
        lastExitTapAt = now
        when (exitTapCount) {
            2 -> exitScope.launch { exitSnackbarHostState.showSnackbar(exitSnackbarMessage) }
            3 -> showExitAnimation = true
        }
    }
    if (showExitAnimation) {
        SplashScreen(reversed = true, onFinished = { activity?.finish() })
        return
    }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar) {
                    BottomNavBar(
                        currentRoute = currentRoute,
                        onNavigate = ::navigateTab,
                        onFlightsEasterEgg = { showFlightsEasterEgg = true }
                    )
                }
            },
            snackbarHost = { SnackbarHost(exitSnackbarHostState) }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None }
            ) {
                composable(route = Screen.Onboarding.route) {
                    OnboardingScreen(
                        onFinished = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Onboarding.route) { inclusive = true }
                            }
                        },
                        viewModel = onboardingViewModel
                    )
                }
                composable(
                    route = Screen.Home.route,
                    deepLinks = listOf(
                        navDeepLink { uriPattern = "loungeflightcontrol://home" }
                    )
                ) {
                    HomeScreen(
                        onOpenCards = { navigateTab(Screen.Cards.route) },
                        onOpenLounges = { navigateTab(Screen.Lounges.route) },
                        onOpenSettings = { navigateTab(Screen.Settings.route) },
                        onOpenFlights = { navigateTab(Screen.Flights.route) },
                        onOpenTravels = { navigateTab(Screen.Travels.route) },
                        onAddSala = { navController.navigate(Screen.SalaEdit.createRoute()) },
                        onAddCard = { navController.navigate(Screen.CardEdit.createRoute()) },
                        onAddFlight = {
                            autoOpenFlightForm = true
                            flightFormOpenedFromHome = true
                            navigateTab(Screen.Flights.route)
                        },
                        onAddTravel = { navigateTab(Screen.Travels.route) },
                        onManagePrograms = { navController.navigate(Screen.Programs.route) },
                        // AJUSTE (toques rápidos repetidos): launchSingleTop nos pontos abaixo
                        // segue o mesmo mecanismo já aplicado a onTravelClick (Travels) —
                        // evita empilhar uma nova instância do mesmo destino quando ele já
                        // está no topo da pilha, sem alterar o restante da navegação.
                        onLoungeClick = { navController.navigate(Screen.LoungeDetail.createRoute(it)) { launchSingleTop = true } },
                        onOpenTravel = { navController.navigate(Screen.TravelDetail.createRoute(it)) { launchSingleTop = true } },
                        // AJUSTE (Card de curiosidades do Perfil do Viajante na Home):
                        // mesma rota já usada pela aba Viagens — nenhuma rota nova.
                        onOpenProfile = { navController.navigate(Screen.TravelerProfile.route) { launchSingleTop = true } },
                        onOpenRetrospective = { year -> navController.navigate(Screen.Retrospective.createRoute(year)) { launchSingleTop = true } }
                    )
                }
                composable(Screen.Lounges.route) {
                    LoungesScreen(
                        onLoungeClick = { navController.navigate(Screen.LoungeDetail.createRoute(it)) { launchSingleTop = true } },
                        onAddSala = { navController.navigate(Screen.SalaEdit.createRoute()) },
                        onOpenHistory = { navController.navigate(Screen.History.route) }
                    )
                }
                composable(Screen.Cards.route) {
                    CardsScreen(
                        onAddCard = { navController.navigate(Screen.CardEdit.createRoute()) },
                        onEditCard = { navController.navigate(Screen.CardEdit.createRoute(it)) { launchSingleTop = true } },
                        onLoungeClick = { navController.navigate(Screen.LoungeDetail.createRoute(it)) { launchSingleTop = true } }
                    )
                }
                composable(Screen.History.route) {
                    HistoryScreen(
                        onRegister = { navController.navigate(Screen.Registrar.createRoute()) },
                        onLoungeClick = { navController.navigate(Screen.LoungeDetail.createRoute(it)) { launchSingleTop = true } }
                    )
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        onManagePrograms = { navController.navigate(Screen.Programs.route) },
                        onFlightSettings = { navController.navigate(Screen.FlightSettings.route) },
                        onOpenPeople = { navController.navigate(Screen.People.route) { launchSingleTop = true } },
                        onOpenLicenses = { navController.navigate(Screen.Licenses.route) },
                        onOpenNerdStats = { navController.navigate(Screen.NerdStats.route) },
                        onOpenOtherApps = { navController.navigate(Screen.OtherApps.route) },
                        onOpenLanguageRegion = { navController.navigate(Screen.LanguageRegion.route) },
                        onOpenBackupLocal = { navController.navigate(Screen.BackupLocal.route) },
                        onOpenBackupCloud = { navController.navigate(Screen.BackupCloud.route) }
                    )
                }
                composable(
                    route = Screen.LanguageRegion.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    LanguageRegionScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = Screen.BackupLocal.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    BackupLocalScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = Screen.BackupCloud.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    BackupCloudScreen(
                        onBack = { navController.popBackStack() },
                        onManageCloudBackups = { navController.navigate(Screen.ManageCloudBackups.route) }
                    )
                }
                composable(
                    route = Screen.Licenses.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    LicensesScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = Screen.NerdStats.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    NerdStatsScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = Screen.OtherApps.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    OtherAppsScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = Screen.ManageCloudBackups.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    ManageCloudBackupsScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.Travels.route) {
                    TravelsScreen(
                        onAddTravel = { navController.navigate(Screen.TravelEdit.createRoute()) },
                        // AJUSTE (toques rápidos repetidos): launchSingleTop evita empilhar
                        // uma nova instância de TravelDetail quando o destino já está no
                        // topo da pilha — mesmo mecanismo de NavOptions já usado em outras
                        // navegações deste arquivo, sem alterar o restante da pilha.
                        onTravelClick = {
                            navController.navigate(Screen.TravelDetail.createRoute(it)) {
                                launchSingleTop = true
                            }
                        },
                        onOpenProfile = { navController.navigate(Screen.TravelerProfile.route) },
                        onOpenTravelGuides = { navController.navigate(Screen.TravelGuides.route) },
                        onDuplicateTravel = { id -> navController.navigate(Screen.TravelEdit.createRoute(duplicateFromId = id)) }
                    )
                }
                composable(
                    route = Screen.TravelGuides.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    TravelGuidesScreen(
                        onBack = { navController.popBackStack() },
                        onCityClick = { city, cityState, country ->
                            navController.navigate(Screen.TravelGuide.createRoute(city, cityState, country)) { launchSingleTop = true }
                        }
                    )
                }
                // AJUSTE (Retrospectiva do ano): tela cheia (fora das abas, sem barra inferior),
                // aberta pelo card da Home ou pelo deep link da notificação de 1º/jan.
                composable(
                    route = Screen.Retrospective.route,
                    arguments = listOf(navArgument(Screen.Retrospective.ARG) { type = NavType.StringType }),
                    deepLinks = listOf(navDeepLink { uriPattern = "loungeflightcontrol://retrospective/{${Screen.Retrospective.ARG}}" }),
                    enterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    RetrospectiveRoute(onClose = {
                        if (!navController.popBackStack()) {
                            navController.navigate(Screen.Home.route) { launchSingleTop = true }
                        }
                    })
                }
                composable(
                    route = Screen.TravelerProfile.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    TravelerProfileScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = Screen.TravelDetail.route,
                    arguments = listOf(navArgument(Screen.TravelDetail.ARG) { type = NavType.StringType }),
                    deepLinks = listOf(navDeepLink { uriPattern = "loungeflightcontrol://travel/{${Screen.TravelDetail.ARG}}" }),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) { backStackEntry ->
                    val travelId = backStackEntry.arguments?.getString(Screen.TravelDetail.ARG)
                    TravelDetailScreen(
                        onBack = { navController.popBackStack() },
                        onEdit = { id -> navController.navigate(Screen.TravelEdit.createRoute(id)) { launchSingleTop = true } },
                        onDeleted = {
                            navController.navigate(Screen.Travels.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = false }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToFlightForm = {
                            navController.navigate(Screen.FlightForm.createRoute(travelId = travelId)) { launchSingleTop = true }
                        },
                        onOpenExpenses = { id -> navController.navigate(Screen.Expenses.createRoute(id)) { launchSingleTop = true } },
                        // AJUSTE (Guia contextual à viagem): o botão "Guia de viagem" da
                        // tela da viagem abre a tela contextual (TripGuide) — junta os
                        // registros de TODAS as cidades cadastradas na viagem, não só a
                        // principal. O Guia global por cidade (TravelGuides -> TravelGuide)
                        // continua existindo e funcionando exatamente como antes.
                        onOpenTravelGuide = { id -> navController.navigate(Screen.TripGuide.createRoute(id)) { launchSingleTop = true } },
                        // AJUSTE (Valor Pago → Despesas + vínculo): abre "Adicionar
                        // despesa" (expenseId nulo) ou a edição de uma despesa já
                        // vinculada (expenseId não-nulo) — mesma rota já existente
                        // (Screen.ExpenseForm) nos dois casos.
                        onOpenExpenseForm = { id, expenseId ->
                            navController.navigate(Screen.ExpenseForm.createRoute(id, expenseId)) { launchSingleTop = true }
                        }
                    )
                }
                composable(
                    route = Screen.Expenses.route,
                    arguments = listOf(navArgument(Screen.Expenses.ARG) { type = NavType.StringType }),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) { backStackEntry ->
                    val travelId = backStackEntry.arguments?.getString(Screen.Expenses.ARG).orEmpty()
                    ExpensesScreen(
                        onBack = { navController.popBackStack() },
                        onAddExpense = { navController.navigate(Screen.ExpenseForm.createRoute(travelId)) },
                        onExpenseClick = { tripId, expenseId -> navController.navigate(Screen.ExpenseDetail.createRoute(tripId, expenseId)) { launchSingleTop = true } },
                        onOpenSettlements = {
                            navController.navigate(Screen.Settlements.createRoute(travelId)) {
                                popUpTo(Screen.Expenses.route)
                            }
                        },
                        onOpenBatchSettle = {
                            navController.navigate(Screen.BatchSettle.createRoute(travelId)) {
                                popUpTo(Screen.Expenses.route)
                            }
                        }
                    )
                }
                composable(
                    route = Screen.ExpenseForm.route,
                    arguments = listOf(
                        navArgument(Screen.ExpenseForm.ARG_TRAVEL_ID) { type = NavType.StringType },
                        navArgument(Screen.ExpenseForm.ARG_EXPENSE_ID) { type = NavType.StringType; nullable = true; defaultValue = null }
                    ),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    ExpenseFormScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Screen.ExpenseDetail.route,
                    arguments = listOf(
                        navArgument(Screen.ExpenseDetail.ARG_TRAVEL_ID) { type = NavType.StringType },
                        navArgument(Screen.ExpenseDetail.ARG_EXPENSE_ID) { type = NavType.StringType }
                    ),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    ExpenseDetailScreen(
                        onBack = { navController.popBackStack() },
                        onEdit = { travelId, expenseId -> navController.navigate(Screen.ExpenseForm.createRoute(travelId, expenseId)) { launchSingleTop = true } },
                        onDeleted = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Screen.Settlements.route,
                    arguments = listOf(navArgument(Screen.Settlements.ARG) { type = NavType.StringType }),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    SettlementsScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = Screen.BatchSettle.route,
                    arguments = listOf(navArgument(Screen.BatchSettle.ARG) { type = NavType.StringType }),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    BatchSettleScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = Screen.TravelGuide.route,
                    arguments = listOf(
                        navArgument(Screen.TravelGuide.ARG_CITY) { type = NavType.StringType },
                        navArgument(Screen.TravelGuide.ARG_STATE) { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument(Screen.TravelGuide.ARG_COUNTRY) { type = NavType.StringType; nullable = true; defaultValue = null }
                    ),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) { backStackEntry ->
                    val city = backStackEntry.arguments?.getString(Screen.TravelGuide.ARG_CITY).orEmpty()
                    val cityState = backStackEntry.arguments?.getString(Screen.TravelGuide.ARG_STATE)
                    val country = backStackEntry.arguments?.getString(Screen.TravelGuide.ARG_COUNTRY)
                    TravelGuideScreen(
                        onBack = { navController.popBackStack() },
                        onAddEntry = { navController.navigate(Screen.TravelGuideEntryForm.createRoute(city, cityState, country)) },
                        onEntryClick = { entryId ->
                            navController.navigate(Screen.TravelGuideEntryForm.createRoute(city, cityState, country, entryId)) { launchSingleTop = true }
                        }
                    )
                }
                composable(
                    route = Screen.TravelGuideEntryForm.route,
                    arguments = listOf(
                        // AJUSTE (Guia contextual à viagem): city agora é opcional — a rota
                        // "createRouteForTravel" (adicionar a partir de uma viagem) passa só
                        // travelId, e o próprio formulário pede a cidade (ver ViewModel).
                        navArgument(Screen.TravelGuideEntryForm.ARG_CITY) { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument(Screen.TravelGuideEntryForm.ARG_STATE) { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument(Screen.TravelGuideEntryForm.ARG_COUNTRY) { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument(Screen.TravelGuideEntryForm.ARG_TRAVEL_ID) { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument(Screen.TravelGuideEntryForm.ARG_ENTRY_ID) { type = NavType.StringType; nullable = true; defaultValue = null }
                    ),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    TravelGuideEntryFormScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() },
                        onDeleted = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Screen.TripGuide.route,
                    arguments = listOf(navArgument(Screen.TripGuide.ARG_TRAVEL_ID) { type = NavType.StringType }),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) { backStackEntry ->
                    val travelId = backStackEntry.arguments?.getString(Screen.TripGuide.ARG_TRAVEL_ID).orEmpty()
                    TripGuideScreen(
                        onBack = { navController.popBackStack() },
                        onAddEntry = { navController.navigate(Screen.TravelGuideEntryForm.createRouteForTravel(travelId)) },
                        onEntryClick = { city, cityState, country, entryId ->
                            navController.navigate(Screen.TravelGuideEntryForm.createRoute(city, cityState, country, entryId)) { launchSingleTop = true }
                        }
                    )
                }
                composable(
                    route = Screen.TravelEdit.route,
                    arguments = listOf(
                        navArgument(Screen.TravelEdit.ARG) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument(Screen.TravelEdit.ARG_DUPLICATE_FROM) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    ),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    TravelEditScreen(
                        onBack = { navController.popBackStack() },
                        // O rascunho da viagem vive no TravelEditViewModel (preso à entrada da
                        // pilha) — ir para Pessoas e voltar não perde nada do que foi digitado.
                        onManagePeople = { navController.navigate(Screen.People.route) { launchSingleTop = true } },
                        onSaved = { newTravelId ->
                            navController.navigate(Screen.TravelDetail.createRoute(newTravelId)) {
                                popUpTo(Screen.TravelEdit.route) { inclusive = true }
                            }
                        }
                    )
                }
                composable(
                    route = Screen.Flights.route,
                    deepLinks = listOf(navDeepLink { uriPattern = "loungeflightcontrol://flights" })
                ) {
                    FlightsScreen(
                        onOpenSettings = { navController.navigate(Screen.FlightSettings.route) },
                        onOpenFlightForm = { navController.navigate(Screen.FlightForm.createRoute()) },
                        onViewFlight = { flightId -> navController.navigate(Screen.FlightView.createRoute(flightId)) { launchSingleTop = true } },
                        autoOpenForm = autoOpenFlightForm,
                        onAutoFormHandled = { autoOpenFlightForm = false }
                    )
                }
                composable(
                    route = Screen.FlightView.route,
                    arguments = listOf(navArgument(Screen.FlightView.ARG) { type = NavType.StringType }),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) { backStackEntry ->
                    val flightId = backStackEntry.arguments?.getString(Screen.FlightView.ARG).orEmpty()
                    // AJUSTE (visualização de voo): mesma instância de FlightsViewModel
                    // já escopada à rota "flights" — reaproveita os dados já carregados
                    // ali (nenhuma nova consulta ao repositório), e é a mesma instância
                    // que FlightForm espera já ter recebido openEditForm() antes de abrir.
                    // AJUSTE (Rodada 12, auditoria Q07): entrada-pai lembrada; se não existir mais
                    // (ex.: processo recriado), volta em vez de fechar o app.
                    val flightsEntry = rememberParentEntry(navController, backStackEntry, Screen.Flights.route)
                        ?: return@composable
                    val flightsViewModel: FlightsViewModel = hiltViewModel(flightsEntry)
                    val flightsUiState by flightsViewModel.uiState.collectAsStateWithLifecycle()
                    val item = flightsUiState.flights.firstOrNull { it.flight.id == flightId }
                    FlightViewScreen(
                        item = item,
                        onBack = { navController.popBackStack() },
                        onEditFlight = {
                            item?.let { flightsViewModel.openEditForm(it.flight) }
                            navController.navigate(Screen.FlightForm.createRoute()) { launchSingleTop = true }
                        }
                    )
                }

                composable(
                    route = Screen.FlightForm.route,
                    arguments = listOf(
                        navArgument(Screen.FlightForm.ARG_FLIGHT_ID) { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument(Screen.FlightForm.ARG_TRAVEL_ID) { type = NavType.StringType; nullable = true; defaultValue = null }
                    ),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) { backStackEntry ->
                    val travelId = backStackEntry.arguments?.getString(Screen.FlightForm.ARG_TRAVEL_ID)
                    // Shared with the caller that opened this form (Flights tab or a
                    // trip's detail screen) so openAddForm/openEditForm called there
                    // before navigating populate exactly the state this screen reads.
                    val parentRoute = if (travelId != null) Screen.TravelDetail.createRoute(travelId) else Screen.Flights.route
                    // AJUSTE (Rodada 12, auditoria Q07): entrada-pai lembrada; sem ela, volta.
                    val parentEntry = rememberParentEntry(navController, backStackEntry, parentRoute)
                        ?: return@composable
                    val flightsViewModel: FlightsViewModel = hiltViewModel(parentEntry)
                    val travelDetailViewModel: TravelDetailViewModel? = travelId?.let {
                        hiltViewModel(parentEntry)
                    }
                    val flightsUiState by flightsViewModel.uiState.collectAsStateWithLifecycle()
                    val editingFlightId = flightsUiState.form.editingFlightId
                    val context = LocalContext.current
                    FlightFormScreen(
                        viewModel = flightsViewModel,
                        onBack = {
                            if (flightFormOpenedFromHome) {
                                flightFormOpenedFromHome = false
                                navController.popBackStack(Screen.Home.route, false)
                            } else {
                                navController.popBackStack()
                            }
                        },
                        onSaved = { id, exit ->
                            // AJUSTE (despesa única de voos): o vínculo do trecho com a
                            // viagem continua acontecendo a cada "Salvar" (ida, volta e
                            // conexões todas precisam ficar vinculadas) — só a pergunta
                            // sobre despesa (abaixo) é que foi adiada para "Salvar e sair".
                            travelDetailViewModel?.linkFlight(id)
                            if (exit) navController.popBackStack()
                        },
                        onRemoveFromTravel = if (travelDetailViewModel != null && editingFlightId != null) {
                            {
                                travelDetailViewModel.unlinkFlight(editingFlightId)
                                flightsViewModel.dismissForm()
                                navController.popBackStack()
                            }
                        } else null
                    )
                    // AJUSTE (despesa única de voos — momento da pergunta): só quando a
                    // operação de cadastro/edição é CONCLUÍDA via "Salvar e sair"
                    // (flightOperationFinishedEvents nunca emite em "Adicionar
                    // Volta"/"Adicionar Conexão") é que se decide se/como perguntar —
                    // nunca a cada trecho salvo individualmente.
                    LaunchedEffect(flightsViewModel, travelDetailViewModel) {
                        flightsViewModel.flightOperationFinishedEvents.collect { flights ->
                            travelDetailViewModel?.resolveFlightExpenseAction(context, flights)
                        }
                    }
                    // AJUSTE (vínculo Voo → Despesas): mesmo diálogo "Deseja
                    // registrar/atualizar..." já usado por Hospedagem/Aluguel de
                    // Carro/Outro Transporte (TravelDetailScreen.kt) — precisa também
                    // ser renderizado aqui, e não só em TravelDetailScreen, porque o
                    // usuário pode continuar em FlightFormScreen (ex. "Adicionar
                    // Volta") sem voltar imediatamente para a tela da viagem.
                    if (travelId != null && travelDetailViewModel != null) {
                        val pendingExpenseAction by travelDetailViewModel.pendingExpenseAction.collectAsStateWithLifecycle()
                        PendingExpenseActionDialogs(
                            pendingAction = pendingExpenseAction,
                            travelId = travelId,
                            onDismiss = { travelDetailViewModel.clearPendingExpenseAction() },
                            onOpenExpenseForm = { id, expenseId ->
                                navController.navigate(Screen.ExpenseForm.createRoute(id, expenseId)) { launchSingleTop = true }
                            }
                        )
                    }
                }

                composable(
                    route = Screen.LoungeDetail.route,
                    arguments = listOf(navArgument(Screen.LoungeDetail.ARG) { type = NavType.StringType }),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    LoungeDetailScreen(
                        onBack = { navController.popBackStack() },
                        onRegister = { salaId -> navController.navigate(Screen.Registrar.createRoute(salaId)) { launchSingleTop = true } },
                        onEdit = { salaId -> navController.navigate(Screen.SalaEdit.createRoute(salaId)) { launchSingleTop = true } },
                        onEditRules = { salaId -> navController.navigate(Screen.SalaEdit.createRoute(salaId, focusRules = true)) { launchSingleTop = true } },
                        onEditLocalizacao = { salaId -> navController.navigate(Screen.SalaEdit.createRoute(salaId, focusLocalizacao = true)) { launchSingleTop = true } },
                        onDeleted = {
                            navController.navigate(Screen.Lounges.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = false }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(
                    route = Screen.CardEdit.route,
                    arguments = listOf(navArgument(Screen.CardEdit.ARG) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    CardEditScreen(onBack = { navController.popBackStack() })
                }

                composable(
                    route = Screen.Registrar.route,
                    arguments = listOf(navArgument(Screen.Registrar.ARG) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    RegistrarUtilizacaoScreen(onClose = { navController.popBackStack() })
                }

                composable(
                    route = Screen.SalaEdit.route,
                    arguments = listOf(
                        navArgument(Screen.SalaEdit.ARG) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument(Screen.SalaEdit.ARG_FOCUS_RULES) {
                            type = NavType.BoolType
                            defaultValue = false
                        },
                        navArgument(Screen.SalaEdit.ARG_FOCUS_LOCALIZACAO) {
                            type = NavType.BoolType
                            defaultValue = false
                        }
                    ),
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    SalaEditScreen(
                        onBack = { navController.popBackStack() },
                        onDeleted = {
                            navController.navigate(Screen.Lounges.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = false }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(
                    route = Screen.Programs.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    ProgramsScreen(onBack = { navController.popBackStack() })
                }

                composable(
                    route = Screen.FlightSettings.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    FlightSettingsScreen(onBack = { navController.popBackStack() })
                }

                composable(
                    route = Screen.People.route,
                    enterTransition = { slideInHorizontally(tween(SLIDE_DURATION)) { it } + fadeIn(tween(SLIDE_DURATION)) },
                    exitTransition = { fadeOut(tween(SLIDE_DURATION)) },
                    popEnterTransition = { fadeIn(tween(SLIDE_DURATION)) },
                    popExitTransition = { slideOutHorizontally(tween(SLIDE_DURATION)) { it } + fadeOut(tween(SLIDE_DURATION)) }
                ) {
                    PeopleScreen(onBack = { navController.popBackStack() })
                }
            }
        }
        if (showFlightsEasterEgg) {
            // AJUSTE 3: minigame FlightRunner substitui o antigo
            // PlaneLaunchAnimation (arquivo preservado, mas não mais
            // referenciado a partir daqui) — mesmo gatilho de sempre (7
            // toques consecutivos no ícone de Voos). GameScreen.kt não tem
            // saída própria, então o BackHandler abaixo (código de
            // integração, fora do jogo) fecha o overlay no Voltar do sistema.
            val context = LocalContext.current
            val gamePrefs = remember { context.getSharedPreferences("game", Context.MODE_PRIVATE) }
            BackHandler { showFlightsEasterEgg = false }
            FlightRunnerTheme {
                GameScreen(prefs = gamePrefs)
            }
        }
    }
}

/**
 * AJUSTE (Rodada 12, auditoria Q07): busca a entrada-pai uma vez por entrada atual. Se ela não
 * estiver mais na pilha, devolve null e volta uma tela, em vez de lançar exceção.
 */
@Composable
private fun rememberParentEntry(
    navController: NavHostController,
    current: NavBackStackEntry,
    parentRoute: String
): NavBackStackEntry? {
    val parent = remember(current) {
        runCatching { navController.getBackStackEntry(parentRoute) }.getOrNull()
    }
    if (parent == null) {
        LaunchedEffect(current) { navController.popBackStack() }
    }
    return parent
}
