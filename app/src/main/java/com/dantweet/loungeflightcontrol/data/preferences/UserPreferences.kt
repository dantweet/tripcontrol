package com.dantweet.loungeflightcontrol.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_DARK = booleanPreferencesKey("theme_dark")
        val THEME_PREFERENCE_SET = booleanPreferencesKey("theme_preference_set")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val NOME_USUARIO = stringPreferencesKey("nome_usuario")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val SALAS_SEED_VERSION = intPreferencesKey("salas_seed_version")
        val BATTERY_OPT_REQUESTED = booleanPreferencesKey("battery_opt_requested")
        // AJUSTE (Retrospectiva do ano): último ano agendado / já notificado (evita duplicatas).
        val RETRO_SCHEDULED_YEAR = intPreferencesKey("retro_scheduled_year")
        val RETRO_NOTIFIED_YEAR = intPreferencesKey("retro_notified_year")
        val LOUNGES_FILTER = stringPreferencesKey("lounges_filter")
        val LOUNGES_CLASSIFICATION_FILTER = stringPreferencesKey("lounges_classification_filter")
        val LOUNGES_ORIGIN_FILTER = stringPreferencesKey("lounges_origin_filter")
        val LOUNGE_ORIGIN_BACKFILLED = booleanPreferencesKey("lounge_origin_backfilled")
        val CITIES_SEED_VERSION = intPreferencesKey("cities_seed_version")
        val LEGACY_LOCATION_MIGRATION_DONE = booleanPreferencesKey("legacy_location_migration_done")
        val LODGING_CITY_DUPLICATION_FIXED = booleanPreferencesKey("lodging_city_duplication_fixed")
        val TRAVEL_STATE_COUNTRY_DUPLICATION_FIXED = booleanPreferencesKey("travel_state_country_duplication_fixed")
        val AIRLINES_SEED_VERSION = intPreferencesKey("airlines_seed_version")
        val AIRLINES_ORDER_CUSTOMIZED = booleanPreferencesKey("airlines_order_customized")
        val PROGRAMS_SEED_VERSION = intPreferencesKey("programs_seed_version")
        val SALA_CIDADE_ESTADO_MIGRATED = booleanPreferencesKey("sala_cidade_estado_migrated")
        // Deliberately a separate key from SALA_CIDADE_ESTADO_MIGRATED (a DataStore key's
        // type can't change from Boolean to Int in place) — see salaCidadeEstadoLoungeSeedVersionProcessed kdoc.
        val SALA_CIDADE_ESTADO_LOUNGE_SEED_VERSION_PROCESSED = intPreferencesKey("sala_cidade_estado_lounge_seed_version_processed")
        // AJUSTE 5: default (no key yet) means hidden — values start masked on
        // Despesas until the user explicitly reveals them.
        val EXPENSE_VALUES_HIDDEN = booleanPreferencesKey("expense_values_hidden")
        // AJUSTE (Onboarding Inicial): deliberately separate from ONBOARDED
        // above — ONBOARDED is an internal, permanent DB-seed gate (never
        // shown to the user, never reset), while these three control the new
        // first-run full-screen onboarding experience itself. See
        // DatabaseSeeder.migrateInitialOnboardingIfNeeded() for how an
        // install that already existed before this ajuste shipped is kept
        // from ever seeing it.
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val ONBOARDING_STEP = stringPreferencesKey("onboarding_step")
        val ONBOARDING_TRAVEL_ID = stringPreferencesKey("onboarding_travel_id")
    }

    // null = segue o tema do sistema; true = escuro forçado; false = claro forçado.
    // Só tem significado quando [themePreferenceSet] é true — ver esse flow para o
    // valor efetivo (1ª execução força escuro, independente do que estiver aqui).
    val themeDark: Flow<Boolean?> = context.dataStore.data.map { it[Keys.THEME_DARK] }

    // false até o usuário escolher algo em Configurações -> Aparência -> Tema (mesmo
    // que a escolha seja "Seguir o sistema") — distingue "nunca escolhido" (1ª execução,
    // deve iniciar escuro) de "escolheu Seguir o sistema" (ambos guardam THEME_DARK nulo).
    val themePreferenceSet: Flow<Boolean> = context.dataStore.data.map { it[Keys.THEME_PREFERENCE_SET] ?: false }

    val onboarded: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDED] ?: false }

    // AJUSTE (Onboarding Inicial): false until the user finishes or cancels the
    // new first-run onboarding — see DatabaseSeeder.migrateInitialOnboardingIfNeeded()
    // for why an upgrading (non-fresh) install never actually sees it despite this
    // defaulting to false here.
    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDING_COMPLETED] ?: false }

    // Which onboarding step to resume on if the app is closed mid-flow — an
    // OnboardingStep enum name; an unrecognized/missing value safely falls
    // back to the first step (see OnboardingViewModel).
    val onboardingStep: Flow<String> = context.dataStore.data.map { it[Keys.ONBOARDING_STEP] ?: "" }

    // The travel created during onboarding's own Viagem step, if any — kept so the
    // Voo step can auto-link to it even if the app was closed and reopened in
    // between. Blank = no travel was created (step skipped).
    val onboardingTravelId: Flow<String> = context.dataStore.data.map { it[Keys.ONBOARDING_TRAVEL_ID] ?: "" }

    suspend fun setOnboardingCompleted(value: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = value }
    }

    suspend fun setOnboardingStep(step: String) {
        context.dataStore.edit { it[Keys.ONBOARDING_STEP] = step }
    }

    suspend fun setOnboardingTravelId(travelId: String) {
        context.dataStore.edit { it[Keys.ONBOARDING_TRAVEL_ID] = travelId }
    }

    // AJUSTE (reformulação da paleta de cores): ponto único de validação, reutilizado
    // tanto pela leitura normal (pós-atualização do app) quanto pela restauração de
    // backup (BackupManager chama setAccentColor com o valor bruto do arquivo; é esta
    // leitura que corrige o valor na prática). Um hex salvo que não pertence mais à
    // paleta vigente (ex.: um dos 3 esquemas descontinuados) cai automaticamente no
    // padrão, sem apagar nenhuma outra preferência.
    val accentColor: Flow<String> = context.dataStore.data.map {
        val stored = it[Keys.ACCENT_COLOR] ?: DEFAULT_ACCENT
        if (VALID_ACCENT_HEXES.any { hex -> hex.equals(stored, ignoreCase = true) }) stored else DEFAULT_ACCENT
    }

    val nomeUsuario: Flow<String> = context.dataStore.data.map { it[Keys.NOME_USUARIO] ?: "" }

    val appLanguage: Flow<String> = context.dataStore.data.map {
        it[Keys.APP_LANGUAGE] ?: DEFAULT_LANGUAGE
    }

    // AJUSTE (Idioma e Região): "AUTOMATIC" | "DMY" | "MDY" — any other/unknown
    // value (e.g. from a corrupted preference) safely falls back to "AUTOMATIC",
    // never propagating an invalid format downstream.
    val dateFormat: Flow<String> = context.dataStore.data.map {
        it[Keys.DATE_FORMAT]?.takeIf { v -> v in VALID_DATE_FORMATS } ?: DEFAULT_DATE_FORMAT
    }

    // AJUSTE (Idioma e Região): "AUTOMATIC" | "H24" | "H12" — same safe fallback
    // as [dateFormat] for unknown values.
    val timeFormat: Flow<String> = context.dataStore.data.map {
        it[Keys.TIME_FORMAT]?.takeIf { v -> v in VALID_TIME_FORMATS } ?: DEFAULT_TIME_FORMAT
    }

    // 0 = no lounge seed applied; 1 = seed v1 (45 lounges); 2 = seed v2; …
    val salasSeedVersion: Flow<Int> = context.dataStore.data.map {
        it[Keys.SALAS_SEED_VERSION] ?: 0
    }

    // true once the battery-optimization-exemption dialog has been shown, regardless of
    // the user's answer — the system dialog has no "don't ask again", so the app must
    // remember on its own not to re-prompt on every launch.
    val batteryOptRequested: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.BATTERY_OPT_REQUESTED] ?: false
    }

    // AJUSTE 5: "ocultar valores" em Despesas — hidden by default (no saved
    // preference yet = first time opening the screen), persisted across app
    // restarts once the user toggles it, same DataStore already used for every
    // other persisted screen preference above.
    val expenseValuesHidden: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.EXPENSE_VALUES_HIDDEN] ?: true
    }

    // Serialized LoungeFilter selection ("ALL", "FAVORITES", "PROGRAM:<id>") — survives
    // navigation away from and back to the Salas VIP screen (ViewModel is recreated).
    val loungesFilter: Flow<String> = context.dataStore.data.map { it[Keys.LOUNGES_FILTER] ?: "ALL" }

    // "ALL" | "NACIONAL" | "INTERNACIONAL" — independent second filter dimension, same
    // persistence need as [loungesFilter].
    val loungesClassificationFilter: Flow<String> = context.dataStore.data.map {
        it[Keys.LOUNGES_CLASSIFICATION_FILTER] ?: "ALL"
    }

    // "ALL" | "MINE" — third independent filter dimension (origin), same
    // persistence need as [loungesFilter]/[loungesClassificationFilter].
    val loungesOriginFilter: Flow<String> = context.dataStore.data.map {
        it[Keys.LOUNGES_ORIGIN_FILTER] ?: "ALL"
    }

    // One-time backfill gate: true once existing salas_vip rows have been
    // reconciled against the seed catalog to set isCustom correctly (see
    // MIGRATION_27_28, which can't know this without the seed JSON at hand).
    val loungeOriginBackfilled: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.LOUNGE_ORIGIN_BACKFILLED] ?: false
    }

    // 0 = no cities seed applied; 1 = seed v1 (~26,829 cities), …
    val citiesSeedVersion: Flow<Int> = context.dataStore.data.map {
        it[Keys.CITIES_SEED_VERSION] ?: 0
    }

    // One-time gate: true once existing free-text travel/destination/lodging
    // locations have been matched (where unambiguous) against the new cities
    // table — see DatabaseSeeder.migrateLegacyTravelLocationsIfNeeded().
    val legacyLocationMigrationDone: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.LEGACY_LOCATION_MIGRATION_DONE] ?: false
    }

    // AJUSTE 3: one-time gate — true once existing Sala VIP cidade/país have been
    // matched (where unambiguous) against the cities table to backfill estado —
    // see DatabaseSeeder.migrateSalaCidadeEstadoIfNeeded().
    val salaCidadeEstadoMigrated: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.SALA_CIDADE_ESTADO_MIGRATED] ?: false
    }

    suspend fun setSalaCidadeEstadoMigrated(done: Boolean) {
        context.dataStore.edit { it[Keys.SALA_CIDADE_ESTADO_MIGRATED] = done }
    }

    // Version-gated (like salasSeedVersion), NOT a one-time boolean: the original
    // salaCidadeEstadoMigrated flag only covered backfilling `estado` for salas
    // that existed before the column did — but the same backfill also needs to
    // reach a standard lounge added LATER by a lounge-seed-version bump (e.g.
    // "BRT Lounge Porto Seguro" in v7), on installs that already ran the
    // one-time backfill and would otherwise never revisit it. Storing "which
    // lounge seed version this backfill last ran against" and re-running
    // whenever SeedData.CURRENT_LOUNGE_SEED_VERSION advances reuses the exact
    // pattern already used by salasSeedVersion/programsSeedVersion/
    // airlinesSeedVersion — the backfill loop itself is unchanged and already
    // idempotent (only touches salas whose estado is still blank), so re-running
    // it for already-resolved lounges is a cheap no-op.
    val salaCidadeEstadoLoungeSeedVersionProcessed: Flow<Int> = context.dataStore.data.map {
        it[Keys.SALA_CIDADE_ESTADO_LOUNGE_SEED_VERSION_PROCESSED] ?: 0
    }

    suspend fun setSalaCidadeEstadoLoungeSeedVersionProcessed(version: Int) {
        context.dataStore.edit { it[Keys.SALA_CIDADE_ESTADO_LOUNGE_SEED_VERSION_PROCESSED] = version }
    }

    suspend fun setCitiesSeedVersion(version: Int) {
        context.dataStore.edit { it[Keys.CITIES_SEED_VERSION] = version }
    }

    // 0 = no airline seed applied; 1 = original 7 airlines; 2 = expanded to 31 (Cias
    // Aereas.xlsx) — see DatabaseSeeder.seedAirlinesIfNeeded().
    val airlinesSeedVersion: Flow<Int> = context.dataStore.data.map {
        it[Keys.AIRLINES_SEED_VERSION] ?: 0
    }

    suspend fun setAirlinesSeedVersion(version: Int) {
        context.dataStore.edit { it[Keys.AIRLINES_SEED_VERSION] = version }
    }

    // 0 = no program seed sync applied yet; 1 = AGL renamed to Amex Lounge/AMX —
    // see DatabaseSeeder.seedProgramsIfNeeded().
    val programsSeedVersion: Flow<Int> = context.dataStore.data.map {
        it[Keys.PROGRAMS_SEED_VERSION] ?: 0
    }

    suspend fun setProgramsSeedVersion(version: Int) {
        context.dataStore.edit { it[Keys.PROGRAMS_SEED_VERSION] = version }
    }

    // AJUSTE 2: false = airlines display alphabetically (the new default); true once
    // the user has manually reordered them at least once (moveAirlineUp/Down) — from
    // then on their persisted sortOrder is used instead. Also set true for installs
    // that already had airlines before this flag existed, so their existing order is
    // never silently replaced — see DatabaseSeeder.seedAirlinesIfNeeded().
    val airlinesOrderCustomized: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.AIRLINES_ORDER_CUSTOMIZED] ?: false
    }

    suspend fun setAirlinesOrderCustomized(value: Boolean) {
        context.dataStore.edit { it[Keys.AIRLINES_ORDER_CUSTOMIZED] = value }
    }

    suspend fun setLegacyLocationMigrationDone(value: Boolean) {
        context.dataStore.edit { it[Keys.LEGACY_LOCATION_MIGRATION_DONE] = value }
    }

    // One-time gate: true once existing lodging `city` values had a redundant
    // "Cidade, UF" suffix stripped — see DatabaseSeeder.fixLodgingCityStateDuplicationIfNeeded().
    val lodgingCityDuplicationFixed: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.LODGING_CITY_DUPLICATION_FIXED] ?: false
    }

    suspend fun setLodgingCityDuplicationFixed(value: Boolean) {
        context.dataStore.edit { it[Keys.LODGING_CITY_DUPLICATION_FIXED] = value }
    }

    // One-time gate: true once existing travel/destination `stateCountry` values had a
    // redundant UF prefix stripped — see DatabaseSeeder.fixTravelStateCountryDuplicationIfNeeded().
    val travelStateCountryDuplicationFixed: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.TRAVEL_STATE_COUNTRY_DUPLICATION_FIXED] ?: false
    }

    suspend fun setTravelStateCountryDuplicationFixed(value: Boolean) {
        context.dataStore.edit { it[Keys.TRAVEL_STATE_COUNTRY_DUPLICATION_FIXED] = value }
    }

    suspend fun setThemeDark(value: Boolean?) {
        context.dataStore.edit {
            if (value == null) it.remove(Keys.THEME_DARK) else it[Keys.THEME_DARK] = value
            it[Keys.THEME_PREFERENCE_SET] = true
        }
    }

    suspend fun setAccentColor(hex: String) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR] = hex }
    }

    suspend fun setNomeUsuario(name: String) {
        context.dataStore.edit { it[Keys.NOME_USUARIO] = name }
    }

    suspend fun setOnboarded(value: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDED] = value }
    }

    suspend fun setAppLanguage(language: String) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = language }
        AppLocaleManager.cacheLanguage(context, language)
    }

    suspend fun setDateFormat(value: String) {
        context.dataStore.edit { it[Keys.DATE_FORMAT] = value }
    }

    suspend fun setTimeFormat(value: String) {
        context.dataStore.edit { it[Keys.TIME_FORMAT] = value }
    }

    suspend fun setSalasSeedVersion(version: Int) {
        context.dataStore.edit { it[Keys.SALAS_SEED_VERSION] = version }
    }

    // AJUSTE (Retrospectiva do ano): estado do agendamento anual — ver RetrospectiveAlarmScheduler.
    val retroScheduledYear: Flow<Int?> = context.dataStore.data.map { it[Keys.RETRO_SCHEDULED_YEAR] }
    val retroNotifiedYear: Flow<Int?> = context.dataStore.data.map { it[Keys.RETRO_NOTIFIED_YEAR] }

    suspend fun setRetroScheduledYear(year: Int) {
        context.dataStore.edit { it[Keys.RETRO_SCHEDULED_YEAR] = year }
    }

    suspend fun setRetroNotifiedYear(year: Int) {
        context.dataStore.edit { it[Keys.RETRO_NOTIFIED_YEAR] = year }
    }

    suspend fun setBatteryOptRequested(value: Boolean) {
        context.dataStore.edit { it[Keys.BATTERY_OPT_REQUESTED] = value }
    }

    suspend fun setExpenseValuesHidden(value: Boolean) {
        context.dataStore.edit { it[Keys.EXPENSE_VALUES_HIDDEN] = value }
    }

    suspend fun setLoungesFilter(value: String) {
        context.dataStore.edit { it[Keys.LOUNGES_FILTER] = value }
    }

    suspend fun setLoungesClassificationFilter(value: String) {
        context.dataStore.edit { it[Keys.LOUNGES_CLASSIFICATION_FILTER] = value }
    }

    suspend fun setLoungesOriginFilter(value: String) {
        context.dataStore.edit { it[Keys.LOUNGES_ORIGIN_FILTER] = value }
    }

    suspend fun setLoungeOriginBackfilled(value: Boolean) {
        context.dataStore.edit { it[Keys.LOUNGE_ORIGIN_BACKFILLED] = value }
    }

    companion object {
        const val DEFAULT_ACCENT = "#4A94D0"
        const val DEFAULT_LANGUAGE = "system"
        const val DEFAULT_DATE_FORMAT = "AUTOMATIC"
        const val DEFAULT_TIME_FORMAT = "AUTOMATIC"
        val VALID_DATE_FORMATS = setOf("AUTOMATIC", "DMY", "MDY")
        val VALID_TIME_FORMATS = setOf("AUTOMATIC", "H24", "H12")
        // AJUSTE (reformulação da paleta de cores): deve espelhar exatamente os hexes de
        // domain.model.AccentOption — duplicado aqui (em vez de referenciado) para não
        // criar uma dependência inversa de data/preferences sobre domain/model.
        val VALID_ACCENT_HEXES = setOf(
            "#FD7A22", "#DE0000", "#4A94D0", "#046A38", "#820AD1", "#C0C0C0", "#C4974A", "#B9F2FF"
        )
    }
}
