package com.dantweet.loungeflightcontrol.ui.navigation

import android.net.Uri

sealed class Screen(val route: String) {
    // AJUSTE (Onboarding Inicial): first-run full-screen setup — see
    // ui/screens/onboarding/OnboardingScreen.kt. Never a tab, never deep-linked.
    data object Onboarding : Screen("onboarding")
    data object Home : Screen("home")
    data object Lounges : Screen("lounges")
    data object Cards : Screen("cards")
    data object History : Screen("history")
    data object Settings : Screen("settings")
    data object Flights : Screen("flights")
    data object Travels : Screen("travels")

    data object LoungeDetail : Screen("loungeDetail/{loungeId}") {
        const val ARG = "loungeId"
        fun createRoute(loungeId: String) = "loungeDetail/$loungeId"
    }

    data object CardEdit : Screen("cardEdit?cardId={cardId}") {
        const val ARG = "cardId"
        fun createRoute(cardId: String? = null) =
            if (cardId == null) "cardEdit" else "cardEdit?cardId=$cardId"
    }

    data object Registrar : Screen("registrar?salaId={salaId}") {
        const val ARG = "salaId"
        fun createRoute(salaId: String? = null) =
            if (salaId == null) "registrar" else "registrar?salaId=$salaId"
    }

    data object SalaEdit : Screen("salaEdit?salaId={salaId}&focusRules={focusRules}&focusLocalizacao={focusLocalizacao}") {
        const val ARG = "salaId"
        // AJUSTE 2.2: true when opened from LoungeDetailScreen's "Anotações do
        // Usuário" card — SalaEditViewModel reads this to focus regrasAcesso.
        const val ARG_FOCUS_RULES = "focusRules"
        // AJUSTE 2 (Como Chegar): true when opened from LoungeDetailScreen's
        // "Como Chegar" card — SalaEditViewModel reads this to focus localizacao.
        const val ARG_FOCUS_LOCALIZACAO = "focusLocalizacao"
        fun createRoute(salaId: String? = null, focusRules: Boolean = false, focusLocalizacao: Boolean = false): String {
            val base = if (salaId == null) "salaEdit" else "salaEdit?salaId=$salaId"
            val params = buildList {
                if (focusRules) add("focusRules=true")
                if (focusLocalizacao) add("focusLocalizacao=true")
            }
            if (params.isEmpty()) return base
            val separator = if (salaId == null) "?" else "&"
            return base + separator + params.joinToString("&")
        }
    }

    data object Programs : Screen("programs")
    data object FlightSettings : Screen("flightSettings")

    // AJUSTE (Cadastro Global de Pessoas): Configurações -> Cadastros -> Pessoas.
    data object People : Screen("people")

    data object FlightForm : Screen("flightForm?flightId={flightId}&travelId={travelId}") {
        const val ARG_FLIGHT_ID = "flightId"
        const val ARG_TRAVEL_ID = "travelId"
        fun createRoute(flightId: String? = null, travelId: String? = null): String {
            val params = buildList {
                flightId?.let { add("flightId=$it") }
                travelId?.let { add("travelId=$it") }
            }
            return if (params.isEmpty()) "flightForm" else "flightForm?" + params.joinToString("&")
        }
    }

    // AJUSTE (visualização de voo separada da edição): tela somente leitura,
    // aberta pelo ícone de olho no card de "Voos Ativos" — nunca em modo de
    // edição direta.
    data object FlightView : Screen("flightView/{flightId}") {
        const val ARG = "flightId"
        fun createRoute(flightId: String) = "flightView/$flightId"
    }

    data object TravelDetail : Screen("travelDetail/{travelId}") {
        const val ARG = "travelId"
        fun createRoute(travelId: String) = "travelDetail/$travelId"
    }

    data object TravelEdit : Screen("travelEdit?travelId={travelId}&duplicateFrom={duplicateFrom}") {
        const val ARG = "travelId"
        // AJUSTE (Duplicar viagem): quando presente (e ARG ausente), a tela abre
        // como cadastro de uma viagem NOVA pré-preenchida a partir da viagem
        // original — nunca em modo de edição dela.
        const val ARG_DUPLICATE_FROM = "duplicateFrom"
        fun createRoute(travelId: String? = null, duplicateFromId: String? = null): String {
            val params = buildList {
                travelId?.let { add("travelId=$it") }
                duplicateFromId?.let { add("duplicateFrom=$it") }
            }
            return if (params.isEmpty()) "travelEdit" else "travelEdit?" + params.joinToString("&")
        }
    }

    data object TravelerProfile : Screen("travelerProfile")

    // AJUSTE (Retrospectiva do ano): tela imersiva do ano [ARG] (card da Home e notificação).
    data object Retrospective : Screen("retrospective/{year}") {
        const val ARG = "year"
        fun createRoute(year: Int) = "retrospective/$year"
    }

    data object Expenses : Screen("expenses/{travelId}") {
        const val ARG = "travelId"
        fun createRoute(travelId: String) = "expenses/$travelId"
    }

    data object ExpenseForm : Screen("expenseForm/{travelId}?expenseId={expenseId}") {
        const val ARG_TRAVEL_ID = "travelId"
        const val ARG_EXPENSE_ID = "expenseId"
        fun createRoute(travelId: String, expenseId: String? = null) =
            if (expenseId == null) "expenseForm/$travelId" else "expenseForm/$travelId?expenseId=$expenseId"
    }

    data object ExpenseDetail : Screen("expenseDetail/{travelId}/{expenseId}") {
        const val ARG_TRAVEL_ID = "travelId"
        const val ARG_EXPENSE_ID = "expenseId"
        fun createRoute(travelId: String, expenseId: String) = "expenseDetail/$travelId/$expenseId"
    }

    data object Settlements : Screen("settlements/{travelId}") {
        const val ARG = "travelId"
        fun createRoute(travelId: String) = "settlements/$travelId"
    }

    // AJUSTE (Quitar Despesas em Lote): visão agregada de parcelas pendentes,
    // rota independente da de Settlements/Resumo.
    data object BatchSettle : Screen("batch_settle/{travelId}") {
        const val ARG = "travelId"
        fun createRoute(travelId: String) = "batch_settle/$travelId"
    }

    // AJUSTE (Guia de Viagem por cidade): o Guia agora é identificado pela
    // cidade (city/state/country, os mesmos três campos estruturados já
    // usados em TravelEntity.destinationCity/State/CountryCode e no
    // CitySelector), nunca mais por travelId. Uri.encode/decode automático
    // do Navigation Compose permite nomes de cidade com espaço/acento como
    // segmento de rota, mesmo mecanismo de qualquer outro argumento String.
    data object TravelGuides : Screen("travelGuides")

    data object TravelGuide : Screen("travelGuide/{city}?state={state}&country={country}") {
        const val ARG_CITY = "city"
        const val ARG_STATE = "state"
        const val ARG_COUNTRY = "country"
        fun createRoute(city: String, state: String?, country: String?): String {
            val base = "travelGuide/${Uri.encode(city)}"
            val params = buildList {
                if (!state.isNullOrBlank()) add("state=${Uri.encode(state)}")
                if (!country.isNullOrBlank()) add("country=${Uri.encode(country)}")
            }
            return if (params.isEmpty()) base else base + "?" + params.joinToString("&")
        }
    }

    // AJUSTE (Guia contextual à viagem): a cidade nem sempre é conhecida de
    // antemão — ao adicionar um registro a partir da tela contextual de uma
    // viagem (TripGuide), o usuário ainda vai escolher entre as cidades
    // cadastradas naquela viagem, então só `travelId` é passado e `city` fica
    // vazio até a seleção (ver TravelGuideEntryFormViewModel). Editar um
    // registro existente (de onde quer que seja aberto) sempre usa
    // createRoute(...) normal — a cidade já é conhecida (denormalizada no
    // próprio registro).
    data object TravelGuideEntryForm : Screen("travelGuideEntryForm?city={city}&state={state}&country={country}&travelId={travelId}&entryId={entryId}") {
        const val ARG_CITY = "city"
        const val ARG_STATE = "state"
        const val ARG_COUNTRY = "country"
        const val ARG_TRAVEL_ID = "travelId"
        const val ARG_ENTRY_ID = "entryId"
        fun createRoute(city: String, state: String?, country: String?, entryId: String? = null): String {
            val params = buildList {
                add("city=${Uri.encode(city)}")
                if (!state.isNullOrBlank()) add("state=${Uri.encode(state)}")
                if (!country.isNullOrBlank()) add("country=${Uri.encode(country)}")
                entryId?.let { add("entryId=$it") }
            }
            return "travelGuideEntryForm?" + params.joinToString("&")
        }
        fun createRouteForTravel(travelId: String): String = "travelGuideEntryForm?travelId=${Uri.encode(travelId)}"
    }

    // AJUSTE (Guia contextual à viagem): tela que lista, dentro de UMA viagem,
    // os registros do Guia de todas as cidades cadastradas nela — reaproveita
    // o mesmo modelo de Guia compartilhado por cidade (TravelGuide/cityKey),
    // só junta os resultados de mais de uma cidade. Não substitui o acesso
    // global (TravelGuides -> TravelGuide), que continua existindo do mesmo jeito.
    data object TripGuide : Screen("tripGuide/{travelId}") {
        const val ARG_TRAVEL_ID = "travelId"
        fun createRoute(travelId: String) = "tripGuide/$travelId"
    }
    data object Licenses : Screen("licenses")
    data object NerdStats : Screen("nerdStats")
    data object OtherApps : Screen("otherApps")
    data object ManageCloudBackups : Screen("manageCloudBackups")
    data object LanguageRegion : Screen("languageRegion")
    data object BackupLocal : Screen("backupLocal")
    data object BackupCloud : Screen("backupCloud")

    companion object {
        // Settings stays here (bottom bar visibility only) even though it's no longer
        // a bottom nav tab — SettingsScreen has no back arrow, so the bar must remain
        // visible to let the user navigate away.
        val topLevelRoutes = setOf(
            Home.route, Lounges.route, Cards.route, Settings.route, Flights.route, Travels.route
        )
    }
}
