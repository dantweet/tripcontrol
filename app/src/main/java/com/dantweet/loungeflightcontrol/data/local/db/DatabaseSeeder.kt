package com.dantweet.loungeflightcontrol.data.local.db

import com.dantweet.loungeflightcontrol.data.local.dao.AirlineDao
import com.dantweet.loungeflightcontrol.data.local.dao.CityDao
import com.dantweet.loungeflightcontrol.data.local.dao.ProgramDao
import com.dantweet.loungeflightcontrol.data.local.dao.SalaVipDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelDestinationDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelLodgingDao
import com.dantweet.loungeflightcontrol.data.local.dao.TripParticipantDao
import com.dantweet.loungeflightcontrol.data.local.entity.AmenityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.data.repository.PersonRepository
import com.dantweet.loungeflightcontrol.domain.util.BRAZIL_UF_TO_STATE
import com.dantweet.loungeflightcontrol.domain.util.findUniqueCityMatch
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import com.dantweet.loungeflightcontrol.domain.util.normalizeStateCountry
import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseSeeder @Inject constructor(
    private val programDao: ProgramDao,
    private val salaVipDao: SalaVipDao,
    private val airlineDao: AirlineDao,
    private val loungeLoader: LoungeSeedLoader,
    private val userPreferences: UserPreferences,
    private val cityDao: CityDao,
    private val travelDao: TravelDao,
    private val travelDestinationDao: TravelDestinationDao,
    private val travelLodgingDao: TravelLodgingDao,
    private val tripParticipantDao: TripParticipantDao,
    private val appDatabase: AppDatabase,
    private val personRepository: PersonRepository
) {
    suspend fun seedIfNeeded() {
        migrateInitialOnboardingIfNeeded()
        seedAirlinesIfNeeded()
        seedProgramsIfNeeded()
        seedLoungesIfNeeded()
        backfillLoungeOriginIfNeeded()
        seedCitiesIfNeeded()
        migrateLegacyTravelLocationsIfNeeded()
        fixLodgingCityStateDuplicationIfNeeded()
        fixTravelStateCountryDuplicationIfNeeded()
        migrateSalaCidadeEstadoIfNeeded()
        ensureTripOwnersIfNeeded()
    }

    /**
     * AJUSTE 1: append-only, version-gated (same shape as [seedCitiesIfNeeded] /
     * [seedLoungesIfNeeded]) so growing SeedData.airlines (7 -> 31) reaches
     * existing installs too, not just fresh ones. [AirlineDao.insertDefaults]
     * uses IGNORE on conflict (iata) so an already-existing row's sortOrder,
     * check-in hours and check-in URL — the fields a user can actually edit —
     * are never touched, whether or not the user personalized them. `name` is
     * the one exception: it's locked for default airlines (never user-editable),
     * so an already-existing default airline's name is brought in line with the
     * spreadsheet's definitive naming; custom (isCustom = true) airlines are
     * never touched at all.
     */
    private suspend fun seedAirlinesIfNeeded() {
        val currentVersion = userPreferences.airlinesSeedVersion.first()
        if (currentVersion >= SeedData.CURRENT_AIRLINE_SEED_VERSION) return

        // AJUSTE 2: installs that already had airlines before the alphabetical-by-
        // default rule existed keep whatever order they were already showing —
        // never silently switched to alphabetical. Must be checked before
        // insertDefaults() below, which is what would make count() > 0 on a
        // genuinely fresh install.
        if (airlineDao.count() > 0 && !userPreferences.airlinesOrderCustomized.first()) {
            userPreferences.setAirlinesOrderCustomized(true)
        }

        airlineDao.insertDefaults(SeedData.airlines)

        SeedData.airlines.forEach { seed ->
            val existing = airlineDao.getByIata(seed.iata)
            if (existing != null && !existing.isCustom && existing.name != seed.name) {
                airlineDao.update(existing.copy(name = seed.name))
            }
        }

        userPreferences.setAirlinesSeedVersion(SeedData.CURRENT_AIRLINE_SEED_VERSION)
    }

    /**
     * AJUSTE (Onboarding Inicial): the new first-run full-screen onboarding must
     * never show for an install that already existed before this ajuste shipped
     * — only for a genuinely fresh install (or one whose app data was cleared,
     * which wipes this same DataStore). [UserPreferences.onboarded] is the
     * existing permanent flag already set true on an install's very first-ever
     * seed run (see [seedProgramsIfNeeded], unchanged) — checked HERE, before
     * that happens, it tells apart "this is an upgrade of an existing install"
     * (already true) from "this is a fresh install" (still false) without
     * introducing a second signal. A fresh install leaves
     * [UserPreferences.onboardingCompleted] false (the onboarding flow itself
     * sets it true once finished/skipped); an upgrading install is marked
     * complete here so the new onboarding is never shown to it.
     *
     * Deliberately callable on its own (not only as part of [seedIfNeeded]'s
     * sequential pipeline) — see [com.dantweet.loungeflightcontrol.LoungeFlightControlApp.onCreate],
     * which also fires it in its own coroutine so it lands well before the
     * (potentially slower, version-gated) rest of the seeder, racing against
     * the UI's one-time startDestination decision as little as possible.
     * Idempotent either way (bails out once already true), so calling it from
     * both places is harmless.
     */
    suspend fun migrateInitialOnboardingIfNeeded() {
        if (userPreferences.onboarded.first() && !userPreferences.onboardingCompleted.first()) {
            userPreferences.setOnboardingCompleted(true)
        }
    }

    private suspend fun seedProgramsIfNeeded() {
        if (!userPreferences.onboarded.first()) {
            programDao.insertAll(SeedData.programs)
            userPreferences.setOnboarded(true)
        }
        syncDefaultProgramNamesIfNeeded()
    }

    /**
     * AJUSTE (Amex Lounge rename): the block above only runs once, on first-ever
     * onboarding — an already-onboarded install never re-reads SeedData.programs,
     * so a rename to a default program (e.g. "American Express Global Lounge
     * Collection"/AGL -> "Amex Lounge"/AMX, same id
     * `amex_global_lounge_collection`) would otherwise never reach existing
     * users. Same version-gated sync shape as [seedAirlinesIfNeeded]: only
     * name/shortName of a program whose id is in SeedData.DEFAULT_PROGRAM_IDS
     * is brought in line with the seed's current definition — id and colorHex
     * are never touched, and a program not (or no longer) part of the default
     * set is left completely alone. Rodada 04: a default program whose id is
     * missing from the install is inserted (append-only).
     */
    private suspend fun syncDefaultProgramNamesIfNeeded() {
        val current = userPreferences.programsSeedVersion.first()
        if (current >= SeedData.CURRENT_PROGRAM_SEED_VERSION) return

        SeedData.programs.forEach { seed ->
            val existing = programDao.getById(seed.id)
            if (existing == null) {
                // Rodada 04: a default program added after this install was onboarded
                // (Nubank Lounge, Inter, Banco do Brasil, Itaú) is inserted here — the
                // lounge sync below cross-refs standard lounges to it (FK), so it must
                // exist first. Only missing ids are inserted; existing rows untouched.
                programDao.insert(seed)
            } else if (existing.name != seed.name || existing.shortName != seed.shortName) {
                // update(), never insert()/REPLACE: REPLACE is DELETE+INSERT under
                // SQLite, which would cascade-delete this program's sala_programa
                // (and reject via FK if any benefício references it) — see
                // ProgramDao.update() kdoc.
                programDao.update(existing.copy(name = seed.name, shortName = seed.shortName))
            }
        }

        userPreferences.setProgramsSeedVersion(SeedData.CURRENT_PROGRAM_SEED_VERSION)
    }

    /**
     * AJUSTE (Dados/Salas_VIP_Atualizadas.xlsx sync): full sync of the standard
     * lounge catalog against the bundled seed JSON, not just insert-if-missing —
     * a lounge already present (isCustom = false) has its base fields brought in
     * line with the seed, and its program/amenity cross-refs fully replaced
     * (deleted then re-inserted) to match exactly, so a program the audit removed
     * is actually removed, not just left because insertIfMissing never touches
     * existing rows. A brand-new lounge (id not yet present) is inserted fresh.
     * User-created lounges (isCustom = true) — and every field on a standard
     * lounge that isn't part of [LoungeSeedDto] (isFavorita, avaliacao,
     * observacoes, regrasAcesso, politicaAcompanhantes, proximoPortao,
     * localizacao) — are never touched.
     *
     * Wrapped in a single DB transaction (bug found post-v2.8.7: a lounge could
     * end up inserted with correct base fields but zero program/amenity cross-refs
     * if the process died between the insert loop and the cross-ref re-insert —
     * setSalasSeedVersion only runs after everything below succeeds, so a plain
     * sequence of separate writes could leave that partial state permanently,
     * since the version guard would then skip retrying it on the next launch).
     * Now either the whole sync lands atomically or nothing does, and if
     * anything throws, the version isn't bumped and the whole thing retries
     * cleanly on the next app start.
     */
    private suspend fun seedLoungesIfNeeded() {
        val current = userPreferences.salasSeedVersion.first()
        if (current >= SeedData.CURRENT_LOUNGE_SEED_VERSION) return

        val lounges = loungeLoader.loadLounges()
        if (lounges.isEmpty()) return  // JSON not yet deployed; retry on next launch

        val programs = loungeLoader.loadLoungePrograms()
        val amenities = loungeLoader.loadLoungeAmenities()

        appDatabase.withTransaction {
            val existingById = salaVipDao.getAllList().associateBy { it.id }
            lounges.forEach { dto ->
                val existing = existingById[dto.id]
                if (existing == null) {
                    salaVipDao.insertSala(dto.toEntity())
                } else if (!existing.isCustom) {
                    salaVipDao.updateSala(
                        existing.copy(
                            nome = dto.name,
                            codigoIATA = dto.airportCode,
                            cidade = dto.city,
                            pais = dto.country,
                            terminal = dto.terminal,
                            horarios = dto.horarios,
                            localizacaoFisica = dto.localizacaoFisica,
                            classificacao = dto.classification
                        )
                    )
                }
                // existing != null && existing.isCustom: user-created lounge that
                // happens to share the seed id (shouldn't normally occur) — untouched.
            }

            val standardIds = lounges.map { it.id }.filter { id -> existingById[id]?.isCustom != true }.toSet()
            standardIds.forEach { id ->
                salaVipDao.deleteCrossRefsBySala(id)
                salaVipDao.deleteAmenitiesBySala(id)
            }
            salaVipDao.insertCrossRefs(
                programs.filter { it.loungeId in standardIds }.map { SalaVipProgramaCrossRef(it.loungeId, it.programId) }
            )
            salaVipDao.insertAmenities(
                amenities.filter { it.loungeId in standardIds }.map { AmenityEntity(salaVipId = it.loungeId, tipo = it.amenityType) }
            )
        }

        userPreferences.setSalasSeedVersion(SeedData.CURRENT_LOUNGE_SEED_VERSION)
    }

    // One-time backfill for MIGRATION_27_28's new `isCustom` column: raw SQL can't
    // know which pre-existing rows are seed vs user-created, so every row defaulted
    // to false (STANDARD) — here we correct any row that isn't part of the bundled
    // seed catalog to true (USER), exactly once.
    private suspend fun backfillLoungeOriginIfNeeded() {
        if (userPreferences.loungeOriginBackfilled.first()) return

        val seedIds = loungeLoader.loadLounges().map { it.id }.toSet()
        salaVipDao.getAllList()
            .filter { !it.isCustom && it.id !in seedIds }
            .forEach { salaVipDao.updateSala(it.copy(isCustom = true)) }

        userPreferences.setLoungeOriginBackfilled(true)
    }

    // Closed-set city reference table (IBGE + GeoNames — see cities.json header
    // comment / app credits). A future bump of CURRENT_CITIES_SEED_VERSION must
    // only insert the rows that are genuinely new — see the AJUSTE note on
    // CityDao.insertAll()/getAllIdentityKeys() for why IGNORE alone can't do
    // this (id is autoGenerate, so it never actually conflicts): already-present
    // (city, state, countryCode) tuples are filtered out here first, so an
    // existing install's rows (and their autoGenerate id) are never duplicated.
    private suspend fun seedCitiesIfNeeded() {
        val current = userPreferences.citiesSeedVersion.first()
        if (current >= SeedData.CURRENT_CITIES_SEED_VERSION) return

        val cities = loungeLoader.loadCities()
        if (cities.isEmpty()) return  // JSON not yet deployed; retry on next launch

        val existingKeys = cityDao.getAllIdentityKeys().toHashSet()
        val newCities = cities.filter { "${it.city}|${it.state}|${it.countryCode}" !in existingKeys }
        if (newCities.isNotEmpty()) {
            cityDao.insertAll(newCities.map { it.toEntity() })
        }
        userPreferences.setCitiesSeedVersion(SeedData.CURRENT_CITIES_SEED_VERSION)
    }

    // One-time, conservative pass: for every existing travel/destination/lodging
    // row whose location is still free text (destinationCountryCode/countryCode
    // null), try to find a SINGLE unambiguous exact match in the cities table.
    // Legacy text (destinationCity/city, stateCountry) is never touched — only
    // the new state/countryCode columns are populated, and only when safe. No
    // free-text entry point exists anymore for *new* records; this only backfills
    // structure onto data that predates the city picker.
    private suspend fun migrateLegacyTravelLocationsIfNeeded() {
        if (userPreferences.legacyLocationMigrationDone.first()) return

        travelDao.getAllList().forEach { travel ->
            if (travel.destinationCountryCode == null && travel.destinationCity.isNotBlank()) {
                findUniqueCityMatch(travel.destinationCity, travel.stateCountry)?.let { match ->
                    travelDao.update(
                        travel.copy(destinationState = match.state, destinationCountryCode = match.countryCode)
                    )
                }
            }
        }

        travelDestinationDao.getAllList().forEach { destination ->
            if (destination.countryCode == null && destination.city.isNotBlank()) {
                findUniqueCityMatch(destination.city, destination.stateCountry)?.let { match ->
                    travelDestinationDao.insertAll(
                        listOf(destination.copy(state = match.state, countryCode = match.countryCode))
                    )
                }
            }
        }

        travelLodgingDao.getAllList().forEach { lodging ->
            val city = lodging.city
            if (lodging.countryCode == null && !city.isNullOrBlank()) {
                findUniqueCityMatch(city, lodging.stateCountry)?.let { match ->
                    travelLodgingDao.update(
                        lodging.copy(state = match.state, countryCode = match.countryCode)
                    )
                }
            }
        }

        userPreferences.setLegacyLocationMigrationDone(true)
    }

    /**
     * AJUSTE (Viajantes): toda viagem deve ter o proprietário do app (nomeUsuario)
     * como viajante — inclusive viagens criadas antes desta funcionalidade existir.
     * Roda em todo start (não é gated por uma flag one-time): idempotente via
     * checagem "já existe um viajante-proprietário nesta viagem?" antes de
     * inserir, então nunca duplica, e o custo é desprezível (poucas viagens por
     * usuário). Nunca mexe nos demais viajantes de nenhuma viagem.
     */
    private suspend fun ensureTripOwnersIfNeeded() {
        // AJUSTE (Cadastro Global de Pessoas): o proprietário também existe como pessoa
        // global (id fixo) e seu nome acompanha o de Configurações — syncOwnerName é
        // idempotente e também vincula as linhas-proprietário que ainda não tinham pessoa.
        val owner = personRepository.syncOwnerName(userPreferences.nomeUsuario.first())
        personRepository.normalizeStoredNames()
        travelDao.getAllList().forEach { travel ->
            if (tripParticipantDao.getOwner(travel.id) == null) {
                tripParticipantDao.insertAll(
                    listOf(
                        TripParticipantEntity(
                            id = UUID.randomUUID().toString(),
                            tripId = travel.id,
                            name = owner.name,
                            isOwner = true,
                            personId = owner.id
                        )
                    )
                )
            }
        }
    }

    /**
     * One-time fix for lodgings whose free-text `city` still carries a "Cidade, UF"
     * (or "Cidade/UF") suffix from before the city picker existed, now that the
     * legacy-match migration (above) also filled in the structured `state` field —
     * e.g. city="Salvador, BA" + state="Bahia" displayed together as "Salvador, BA,
     * Bahia, Brasil". Only strips the suffix when it's a real Brazilian UF code whose
     * full name matches `state` exactly (case/accent-insensitive) — anything else
     * (a note, an address detail, an unrelated comma) is left untouched. Never
     * touches `stateCountry`, `type`, `name`, dates, or any other lodging field.
     */
    private suspend fun fixLodgingCityStateDuplicationIfNeeded() {
        if (userPreferences.lodgingCityDuplicationFixed.first()) return

        travelLodgingDao.getAllList().forEach { lodging ->
            val city = lodging.city
            val state = lodging.state
            if (city.isNullOrBlank() || state.isNullOrBlank()) return@forEach

            val separatorIndex = city.indexOfFirst { it == '/' || it == ',' }
            if (separatorIndex < 0) return@forEach

            val cityPart = city.substring(0, separatorIndex).trim()
            val suffix = city.substring(separatorIndex + 1).trim().uppercase()
            if (cityPart.isBlank()) return@forEach

            val suffixStateName = BRAZIL_UF_TO_STATE[suffix] ?: return@forEach
            if (suffixStateName.normalizeForSearch() != state.normalizeForSearch()) return@forEach

            travelLodgingDao.update(lodging.copy(city = cityPart))
        }

        userPreferences.setLodgingCityDuplicationFixed(true)
    }

    /**
     * One-time retroactive fix for travels/destinations already sitting in the
     * database with a duplicated UF (e.g. "Curitiba, PR, PR, Brasil") — the
     * same [normalizeStateCountry] rule already applied to backups on restore,
     * now also applied once to existing local rows so trips that were never
     * re-imported since that fix get corrected too. Only touches `stateCountry`;
     * everything else about the trip/destination is preserved untouched.
     */
    private suspend fun fixTravelStateCountryDuplicationIfNeeded() {
        if (userPreferences.travelStateCountryDuplicationFixed.first()) return

        val travels = travelDao.getAllList()
        travels.forEach { travel ->
            val normalized = normalizeStateCountry(travel.stateCountry, travel.destinationState)
            if (normalized != travel.stateCountry) {
                travelDao.update(travel.copy(stateCountry = normalized))
            }
        }

        val destinations = travelDestinationDao.getAllList()
        val fixedDestinations = destinations.mapNotNull { destination ->
            val normalized = normalizeStateCountry(destination.stateCountry, destination.state)
            if (normalized != destination.stateCountry) destination.copy(stateCountry = normalized) else null
        }
        if (fixedDestinations.isNotEmpty()) {
            travelDestinationDao.insertAll(fixedDestinations)
        }

        userPreferences.setTravelStateCountryDuplicationFixed(true)
    }

    private suspend fun findUniqueCityMatch(rawCity: String, rawCountry: String?): CityEntity? =
        findUniqueCityMatch(cityDao, rawCity, rawCountry)

    /**
     * AJUSTE 3: Sala VIP's old separate cidade/país fields are unified into a
     * single "Cidade, Estado, País" selection backed by the same cities table —
     * this backfills the new `estado` column (added by MIGRATION_29_30) for
     * every Sala VIP (padrão AND custom) that doesn't have it yet, by looking up
     * its current cidade+pais against the cities table via the same
     * unique-match rule already used for travel/lodging (see
     * [findUniqueCityMatch]). Runs after [seedCitiesIfNeeded] so the cities
     * table is populated, and after [seedLoungesIfNeeded] so the full standard
     * catalog already exists to migrate.
     *
     * A Sala whose cidade+pais can't be matched unambiguously is left exactly
     * as it was — old cidade/pais preserved, estado stays blank — never a
     * guessed/similar city, per the explicit "não perder dados" requirement.
     *
     * Gated by [UserPreferences.salaCidadeEstadoLoungeSeedVersionProcessed]
     * against [SeedData.CURRENT_LOUNGE_SEED_VERSION] rather than a one-time
     * flag: a standard lounge added by a LATER lounge-seed-version bump (e.g.
     * "BRT Lounge Porto Seguro" in v7) also needs its `estado` backfilled on
     * installs that already ran this backfill for the previous catalog — the
     * loop below is already idempotent (only touches blank-estado salas), so
     * re-running it for an already-resolved lounge is a cheap no-op.
     */
    private suspend fun migrateSalaCidadeEstadoIfNeeded() {
        val current = userPreferences.salaCidadeEstadoLoungeSeedVersionProcessed.first()
        if (current >= SeedData.CURRENT_LOUNGE_SEED_VERSION) return

        salaVipDao.getAllList()
            .filter { it.estado.isBlank() && it.cidade.isNotBlank() }
            .forEach { sala ->
                findUniqueCityMatch(sala.cidade, sala.pais)?.let { match ->
                    salaVipDao.updateSala(sala.copy(cidade = match.city, estado = match.state, pais = match.country))
                }
            }

        userPreferences.setSalaCidadeEstadoLoungeSeedVersionProcessed(SeedData.CURRENT_LOUNGE_SEED_VERSION)
    }
}
