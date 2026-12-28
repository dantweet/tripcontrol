package com.dantweet.loungeflightcontrol.data.backup

import android.content.Context
import android.util.Log
import com.dantweet.loungeflightcontrol.data.cloud.CloudBackupPreferences
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.local.dao.AirlineDao
import com.dantweet.loungeflightcontrol.data.local.dao.BeneficioDao
import com.dantweet.loungeflightcontrol.data.local.dao.CardDao
import com.dantweet.loungeflightcontrol.data.local.dao.CityDao
import com.dantweet.loungeflightcontrol.data.local.dao.FlightDao
import com.dantweet.loungeflightcontrol.data.local.dao.PersonDao
import com.dantweet.loungeflightcontrol.data.local.dao.ProgramDao
import com.dantweet.loungeflightcontrol.data.local.dao.SalaVipDao
import androidx.room.withTransaction
import com.dantweet.loungeflightcontrol.data.local.dao.TravelCarRentalDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelDestinationDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelGuideDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelLodgingDao
import com.dantweet.loungeflightcontrol.data.local.dao.ExpenseClosureDao
import com.dantweet.loungeflightcontrol.data.local.dao.ExpenseDao
import com.dantweet.loungeflightcontrol.data.local.dao.ExpenseShareDao
import com.dantweet.loungeflightcontrol.data.local.dao.SettlementDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelOtherTransportDao
import com.dantweet.loungeflightcontrol.data.local.dao.TripParticipantDao
import com.dantweet.loungeflightcontrol.data.local.dao.UtilizacaoDao
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.db.LoungeSeedLoader
import com.dantweet.loungeflightcontrol.data.local.db.SeedData
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TravelFlightCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.domain.util.LegacyParticipantRow
import com.dantweet.loungeflightcontrol.domain.util.PersonLinkPlanner
import com.dantweet.loungeflightcontrol.domain.util.findUniqueCityMatch
import com.dantweet.loungeflightcontrol.domain.util.formatPersonName
import com.dantweet.loungeflightcontrol.domain.util.personNameKey
import com.dantweet.loungeflightcontrol.domain.util.normalizeStateCountry
import com.dantweet.loungeflightcontrol.domain.util.stripRedundantCityUfSuffix
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val programDao: ProgramDao,
    private val cardDao: CardDao,
    private val beneficioDao: BeneficioDao,
    private val salaVipDao: SalaVipDao,
    private val cityDao: CityDao,
    private val utilizacaoDao: UtilizacaoDao,
    private val flightDao: FlightDao,
    private val airlineDao: AirlineDao,
    private val travelDao: TravelDao,
    private val travelOtherTransportDao: TravelOtherTransportDao,
    private val travelLodgingDao: TravelLodgingDao,
    private val travelCarRentalDao: TravelCarRentalDao,
    private val travelDestinationDao: TravelDestinationDao,
    private val tripParticipantDao: TripParticipantDao,
    private val personDao: PersonDao,
    private val expenseDao: ExpenseDao,
    private val expenseShareDao: ExpenseShareDao,
    private val settlementDao: SettlementDao,
    private val expenseClosureDao: ExpenseClosureDao,
    private val travelGuideDao: TravelGuideDao,
    private val loungeSeedLoader: LoungeSeedLoader,
    private val flightApiPreferences: FlightApiPreferences,
    private val userPreferences: UserPreferences,
    private val cloudBackupPreferences: CloudBackupPreferences,
    private val json: Json
) {

    /**
     * True when the local database holds anything a user would consider "their
     * data" — cards, flights, visit history, a configured display name, or any
     * program/lounge that isn't part of the default seed. Used to guard cloud
     * backup uploads: an empty snapshot (e.g. right after a fresh install
     * re-seeds default lounges/programs/airlines) must never overwrite a
     * remote backup that already has real content.
     */
    suspend fun hasUserData(): Boolean = withContext(Dispatchers.IO) {
        val hasCustomProgram = programDao.getAllList().any { it.id !in SeedData.DEFAULT_PROGRAM_IDS }
        val hasCustomLounge = salaVipDao.getAllList().let { salas ->
            salas.isNotEmpty() && run {
                val seedLoungeIds = loungeSeedLoader.loadLounges().map { it.id }.toSet()
                salas.any { it.id !in seedLoungeIds }
            }
        }
        // AJUSTE (Rodada 12, auditoria B19): todas as categorias exportáveis contam — inclusive
        // pessoas cadastradas, guia de viagem e companhias aéreas próprias.
        val seedAirlineIatas = SeedData.airlines.map { it.iata }.toSet()
        cardDao.getAllList().isNotEmpty() ||
            flightDao.getAllList().isNotEmpty() ||
            utilizacaoDao.getAllList().isNotEmpty() ||
            travelDao.getAllList().isNotEmpty() ||
            personDao.getAllList().any { !it.isOwner } ||
            travelGuideDao.getAllList().isNotEmpty() ||
            airlineDao.getAllList().any { it.isCustom || it.iata !in seedAirlineIatas } ||
            userPreferences.nomeUsuario.first().isNotBlank() ||
            hasCustomProgram ||
            hasCustomLounge
    }

    suspend fun exportToJson(
        sections: Set<BackupSection> = BackupSection.entries.toSet()
    ): String = withContext(Dispatchers.IO) {
        // AJUSTE (Rodada 12, auditoria B05): toda a leitura numa única transação — despesas, rateios
        // e demais tabelas relacionadas saem do mesmo instante (nada intercalado com uma edição).
        val data = db.withTransaction { buildExportData(sections) }
        json.encodeToString(data.copy(contentChecksum = sha256Hex(json.encodeToString(data))))
    }

    private suspend fun buildExportData(sections: Set<BackupSection>): BackupData {
        val allSelected = BackupSection.entries.all { it in sections }
        val salasData = if (BackupSection.SALAS in sections) salaVipDao.getAllList() else emptyList()
        val salaProgramasData = if (BackupSection.SALAS in sections) salaVipDao.getAllCrossRefs() else emptyList()
        val amenitiesData = if (BackupSection.SALAS in sections) salaVipDao.getAllAmenities() else emptyList()
        // Um benefício é um par cartão↔programa — pertence igualmente às duas
        // seções. Exportar sempre que qualquer uma das duas for selecionada
        // (em vez de só PROGRAMS) evita que uma restauração futura de CARDS
        // sozinho encontre o campo vazio no arquivo.
        val includeBenefits = BackupSection.CARDS in sections || BackupSection.PROGRAMS in sections
        return BackupData(
            version = CURRENT_VERSION,
            exportedAt = System.currentTimeMillis(),
            // Only write includedSections when not a full export — keeps full backups
            // readable as "all present" by older logic and keeps the JSON clean.
            includedSections = if (allSelected) emptyList() else sections.map { it.key },
            nomeUsuario = if (BackupSection.SETTINGS in sections) userPreferences.nomeUsuario.first() else "",
            accentColor = if (BackupSection.SETTINGS in sections) userPreferences.accentColor.first() else "",
            themeDark = if (BackupSection.SETTINGS in sections) userPreferences.themeDark.first() else null,
            appLanguage = if (BackupSection.SETTINGS in sections) userPreferences.appLanguage.first() else "",
            dateFormat = if (BackupSection.SETTINGS in sections) userPreferences.dateFormat.first() else "",
            timeFormat = if (BackupSection.SETTINGS in sections) userPreferences.timeFormat.first() else "",
            // Preferências recuperáveis (null = fora desta exportação). Contas, e-mail, tokens, último
            // erro e marcadores internos de migração/seed NUNCA entram no arquivo.
            themePreferenceSet = if (BackupSection.SETTINGS in sections) userPreferences.themePreferenceSet.first() else null,
            autoBackupEnabled = if (BackupSection.SETTINGS in sections) cloudBackupPreferences.autoBackupEnabled.first() else null,
            travelModeBackupEnabled = if (BackupSection.SETTINGS in sections) cloudBackupPreferences.travelModeBackupEnabled.first() else null,
            loungesFilter = if (BackupSection.SETTINGS in sections) userPreferences.loungesFilter.first() else null,
            loungesClassificationFilter = if (BackupSection.SETTINGS in sections) userPreferences.loungesClassificationFilter.first() else null,
            loungesOriginFilter = if (BackupSection.SETTINGS in sections) userPreferences.loungesOriginFilter.first() else null,
            expenseValuesHidden = if (BackupSection.SETTINGS in sections) userPreferences.expenseValuesHidden.first() else null,
            programs = if (BackupSection.PROGRAMS in sections) programDao.getAllList() else emptyList(),
            beneficios = if (includeBenefits) beneficioDao.getAllList() else emptyList(),
            cards = if (BackupSection.CARDS in sections) cardDao.getAllList() else emptyList(),
            salas = salasData,
            salaProgramas = salaProgramasData,
            amenities = amenitiesData,
            loungeOverrides = run {
                // Groups current crossrefs per sala so every lounge's export always
                // carries its live program selection explicitly — including an
                // explicit emptyList() for a lounge with zero programs selected,
                // never left absent/null (see LoungeOverride kdoc).
                val programaIdsBySala = salaProgramasData.groupBy { it.salaVipId }
                salasData.map { sala ->
                    LoungeOverride(
                        salaId = sala.id,
                        localizacao = sala.localizacao,
                        regrasAcesso = sala.regrasAcesso,
                        isFavorita = sala.isFavorita,
                        avaliacao = sala.avaliacao,
                        programaIds = programaIdsBySala[sala.id]?.map { it.programaId } ?: emptyList(),
                        // AJUSTE (auditoria de backup — Problema 1)
                        observacoes = sala.observacoes,
                        politicaAcompanhantes = sala.politicaAcompanhantes,
                        proximoPortao = sala.proximoPortao
                    )
                }
            },
            utilizacoes = if (BackupSection.HISTORY in sections) utilizacaoDao.getAllList() else emptyList(),
            flights = if (BackupSection.FLIGHTS in sections) flightDao.getAllList() else emptyList(),
            flightSettings = if (BackupSection.FLIGHTS in sections) FlightSettingsBackup(
                provider = flightApiPreferences.provider.first()
            ) else null,
            airlines = if (BackupSection.AIRLINES in sections) airlineDao.getAllList() else emptyList(),
            airlinesOrderCustomized = if (BackupSection.AIRLINES in sections) userPreferences.airlinesOrderCustomized.first() else false,
            travels = if (BackupSection.TRAVELS in sections) travelDao.getAllList() else emptyList(),
            travelFlightCrossRefs = if (BackupSection.TRAVELS in sections) travelDao.getAllCrossRefs() else emptyList(),
            travelOtherTransports = if (BackupSection.TRAVELS in sections) travelOtherTransportDao.getAllList() else emptyList(),
            travelLodgings = if (BackupSection.TRAVELS in sections) travelLodgingDao.getAllList() else emptyList(),
            travelCarRentals = if (BackupSection.TRAVELS in sections) travelCarRentalDao.getAllList() else emptyList(),
            travelDestinations = if (BackupSection.TRAVELS in sections) travelDestinationDao.getAllList() else emptyList(),
            travelParticipants = if (BackupSection.TRAVELS in sections) tripParticipantDao.getAllList() else emptyList(),
            // Categorias próprias (v12): cada módulo só é gravado quando a sua categoria foi exportada
            // — fora dela o campo fica nulo ("o arquivo não traz o módulo"), nunca uma lista vazia.
            people = if (BackupSection.PEOPLE in sections) personDao.getAllList() else null,
            expenses = if (BackupSection.EXPENSES in sections) expenseDao.getAllList() else null,
            expenseShares = if (BackupSection.EXPENSES in sections) expenseShareDao.getAllList() else null,
            settlements = if (BackupSection.EXPENSES in sections) settlementDao.getAllList() else null,
            expenseClosures = if (BackupSection.EXPENSES in sections) expenseClosureDao.getAllList() else null,
            travelGuideEntries = if (BackupSection.GUIDE in sections) travelGuideDao.getAllList() else null,
            // AJUSTE 3 (minigame FlightRunner): único dado do jogo que participa do
            // backup — o recorde salvo em SharedPreferences("game")/"hi". Segue a
            // seção Configurações, como todo outro dado sem seção própria.
            flightRunnerHighScore = if (BackupSection.SETTINGS in sections) {
                context.getSharedPreferences("game", Context.MODE_PRIVATE).getInt("hi", 0)
            } else {
                null
            }
        )
    }

    /**
     * AJUSTE (Rodada 12, auditoria B03): [confirmedTripRemoval] = o usuário já viu e aceitou a lista
     * de viagens do aparelho que não estão no arquivo (ver [TripRemovalNotConfirmedException]). Sem
     * isso, uma restauração de Viagens que apagaria alguma viagem local não grava nada.
     *
     * AJUSTE (Rodada 12, auditoria B06): falha antes da troca do banco = nada foi alterado. Depois
     * da troca, as etapas restantes (preferências, nomes) rodam todas mesmo se uma falhar, e o
     * resultado é [BackupPartiallyRestoredException] listando as que falharam.
     */
    suspend fun importFromJson(
        content: String,
        sections: Set<BackupSection> = BackupSection.entries.toSet(),
        confirmedTripRemoval: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val (data, presentInFile) = parseBackup(content)

            // AJUSTE (auditoria de segurança — integridade do backup): verifica o
            // checksum ANTES de tocar no banco — qualquer divergência aborta a
            // importação inteira (nenhum dado chega a ser escrito, a transação
            // nem começa). Backups anteriores a esta versão (contentChecksum ==
            // null) são aceitos sem verificação — nunca bloqueados por isso.
            data.contentChecksum?.let { expected ->
                check(checksumMatches(content, data, expected)) {
                    "backup corrompido ou inválido: checksum de integridade não corresponde ao conteúdo"
                }
            }

            // Versão mais nova e categorias realmente presentes: ver parseBackup (AJUSTE Rodada 12, B01).

            // Process a section only if the user requested it AND the file contains it.
            fun active(s: BackupSection) = s in sections && s in presentInFile

            // AJUSTE (Rodada 12, auditoria B03): viagens locais fora do arquivo só são apagadas com
            // confirmação explícita — checado antes de qualquer gravação.
            if (active(BackupSection.TRAVELS) && !confirmedTripRemoval) {
                val removed = tripsRemovedBy(data)
                if (removed.isNotEmpty()) throw TripRemovalNotConfirmedException(removed)
            }

            // AJUSTE (Rodada 12, auditoria B06): valores das preferências conferidos ANTES da troca
            // do banco — um valor inválido aborta aqui, sem nada alterado.
            if (active(BackupSection.SETTINGS)) validateSettings(data)

            // Um benefício é um par cartão↔programa: precisa ser limpo e
            // reinserido sob a MESMA condição dos dois lados (clear e insert),
            // ou uma restauração isolada de apenas uma das duas seções perde
            // a configuração de benefícios permanentemente.
            val restoreBenefits = active(BackupSection.CARDS) || active(BackupSection.PROGRAMS)

            // ── All Room mutations run as a single atomic unit: any exception
            // rolls back every clear/insert, so the DB is never left half-imported.
            db.withTransaction {
                // ── Snapshots (taken before ANY clearing) ──────────────────
                // Utilização history rows reference sala VIP (FK SET_NULL) and
                // benefício (FK CASCADE). If HISTORY isn't being restored but
                // SALAS and/or CARDS/PROGRAMS are, those FKs would otherwise
                // orphan or hard-delete history rows the user never asked to
                // touch. A full-row snapshot lets every such row be reinserted
                // afterward, with any now-dangling reference corrected.
                val touchesHistoryIndirectly = !active(BackupSection.HISTORY) &&
                    (active(BackupSection.SALAS) || restoreBenefits)
                val utilizacoesSnapshot: List<UtilizacaoEntity> =
                    if (touchesHistoryIndirectly) utilizacaoDao.getAllList() else emptyList()

                // A flight's FK CASCADE on travel_flight means restoring FLIGHTS
                // alone (without TRAVELS) would silently sever every trip's
                // flight links, even trips this restore never touches.
                val touchesTravelFlightLinksIndirectly = active(BackupSection.FLIGHTS) && !active(BackupSection.TRAVELS)
                val travelFlightSnapshot: List<TravelFlightCrossRef> =
                    if (touchesTravelFlightLinksIndirectly) travelDao.getAllCrossRefs() else emptyList()

                // THE actual cause of every "restore apaga os programas" report:
                // sala_programa.programaId has FK CASCADE on programs.id, so
                // clearing PROGRAMS below (part of any full restore — SALAS'
                // own careful loungeOverrides/updatePersonalizacoes handling
                // never runs a single DELETE FROM programs) wipes EVERY lounge's
                // program associations, standard and custom alike — and nothing
                // else ever reinserts a standard lounge's, since those are
                // deliberately never sourced from a backup. Snapshot before the
                // clear, restore after PROGRAMS is reinserted, for any pair
                // whose sala and program both still exist.
                val touchesSalaProgramasIndirectly = active(BackupSection.PROGRAMS)
                val salaProgramasSnapshot: List<SalaVipProgramaCrossRef> =
                    if (touchesSalaProgramasIndirectly) salaVipDao.getAllCrossRefs() else emptyList()

                // Despesas, rateios, acertos e fechamentos são filhos de `travels` (FK CASCADE):
                // restaurar Viagens SEM Despesas apagaria todos eles junto com as viagens antigas. Guarda
                // os registros para reinserir os das viagens que continuarem existindo — restaurar uma
                // categoria nunca apaga outra que o usuário não escolheu.
                val keepExpenses = active(BackupSection.TRAVELS) && !active(BackupSection.EXPENSES)
                val expensesSnapshot = if (keepExpenses) expenseDao.getAllList() else emptyList()
                val expenseSharesSnapshot = if (keepExpenses) expenseShareDao.getAllList() else emptyList()
                val settlementsSnapshot = if (keepExpenses) settlementDao.getAllList() else emptyList()
                val closuresSnapshot = if (keepExpenses) expenseClosureDao.getAllList() else emptyList()

                // The 63-lounge default catalog (Nacional + Internacional) must survive
                // every restore, even a backup taken before some of these lounges
                // existed — only lounges the user created themselves (id outside the
                // bundled seed) are cleared/replaced wholesale below. Seed lounges are
                // reconciled non-destructively via loungeOverrides further down.
                val seedLoungeIds = if (active(BackupSection.SALAS)) {
                    loungeSeedLoader.loadLounges().map { it.id }.toSet()
                } else {
                    emptySet()
                }

                // ── Clear (FK-safe order) ──────────────────────────────────
                if (active(BackupSection.HISTORY)) utilizacaoDao.clear()
                if (active(BackupSection.SALAS)) {
                    val userCreatedSalas = salaVipDao.getAllList().filter { it.id !in seedLoungeIds }
                    userCreatedSalas.forEach { sala ->
                        salaVipDao.deleteAmenitiesBySala(sala.id)
                        salaVipDao.deleteCrossRefsBySala(sala.id)
                    }
                    salaVipDao.deleteSalas(userCreatedSalas)
                }
                if (restoreBenefits) beneficioDao.clear()
                if (active(BackupSection.CARDS)) cardDao.clear()
                if (active(BackupSection.PROGRAMS)) programDao.clear()
                if (active(BackupSection.FLIGHTS)) flightDao.clear()
                if (active(BackupSection.AIRLINES)) airlineDao.clear()
                if (active(BackupSection.EXPENSES)) {
                    expenseClosureDao.clear()
                    settlementDao.clear()
                    expenseShareDao.clear()
                    expenseDao.clear()
                }
                if (active(BackupSection.TRAVELS)) {
                    travelOtherTransportDao.clear()
                    travelLodgingDao.clear()
                    travelCarRentalDao.clear()
                    travelDestinationDao.clear()
                    tripParticipantDao.clear()
                    travelDao.clearCrossRefs()
                    // FK CASCADE leva junto o que dependia das viagens — Despesas é preservada pelo
                    // snapshot acima quando não está sendo restaurada.
                    travelDao.clear()
                }
                if (active(BackupSection.PEOPLE)) {
                    // Com Viagens junto os vínculos são substituídos pelos do arquivo; sozinha, a
                    // restauração mantém quem ainda está vinculado a alguma viagem local.
                    if (active(BackupSection.TRAVELS)) personDao.clear() else personDao.deleteUnreferencedNonOwner()
                }
                if (active(BackupSection.GUIDE)) travelGuideDao.clear()

                // ── Insert (FK-safe order) ─────────────────────────────────
                if (active(BackupSection.PROGRAMS)) {
                    programDao.insertAll(data.programs)
                    // AJUSTE 1: programas padrão são dados estruturais/chumbados no
                    // app — um backup antigo (criado antes de um programa padrão
                    // atual existir) nunca pode fazer esse programa desaparecer.
                    // Identificação via SeedData.DEFAULT_PROGRAM_IDS (o mesmo
                    // mecanismo usado em toda a base para distinguir padrão de
                    // customizado), nunca por id específico. Só preenche o que o
                    // backup não trouxe — dados de um programa padrão presente no
                    // backup não são tocados aqui.
                    val restoredProgramIds = data.programs.map { it.id }.toSet()
                    val missingDefaultPrograms = SeedData.programs.filter { it.id !in restoredProgramIds }
                    if (missingDefaultPrograms.isNotEmpty()) {
                        programDao.insertAll(missingDefaultPrograms)
                    }
                }
                if (salaProgramasSnapshot.isNotEmpty()) {
                    // Restore whatever sala↔programa associations existed right
                    // before this transaction touched PROGRAMS — standard
                    // lounges most of all, since nothing else here ever
                    // (re)inserts theirs. Any pair whose program no longer
                    // exists after this restore (a program genuinely removed
                    // in the backup) is correctly dropped, not resurrected;
                    // any pair whose sala was deleted in this same transaction
                    // (a custom lounge not part of this backup) is dropped too.
                    val validProgramIds = programDao.getAllList().map { it.id }.toSet()
                    val validSalaIdsForPrograms = salaVipDao.getAllList().map { it.id }.toSet()
                    salaVipDao.insertCrossRefs(
                        salaProgramasSnapshot.filter {
                            it.programaId in validProgramIds && it.salaVipId in validSalaIdsForPrograms
                        }
                    )
                }
                if (active(BackupSection.CARDS)) cardDao.insertAll(data.cards)
                if (restoreBenefits) {
                    // Defensive filter: a benefício whose card or program isn't
                    // part of this restore (e.g. only CARDS was selected and a
                    // program was since deleted locally) would otherwise violate
                    // the FK constraint and abort the whole transaction.
                    val validProgramIds = if (active(BackupSection.PROGRAMS)) {
                        data.programs.map { it.id }.toSet()
                    } else {
                        programDao.getAllList().map { it.id }.toSet()
                    }
                    val validCardIds = if (active(BackupSection.CARDS)) {
                        data.cards.map { it.id }.toSet()
                    } else {
                        cardDao.getAllList().map { it.id }.toSet()
                    }
                    val restorableBenefits = data.beneficios.filter { it.programId in validProgramIds && it.cardId in validCardIds }
                    if (restorableBenefits.size < data.beneficios.size) {
                        Log.w(TAG, "importFromJson: dropped ${data.beneficios.size - restorableBenefits.size} benefício(s) referencing a card or program not present in this restore")
                    }
                    beneficioDao.insertAll(restorableBenefits)
                }
                if (active(BackupSection.SALAS)) {
                    // Only ever (re)insert lounges the backup itself created — a seed
                    // lounge's base row (name, IATA, etc.) is never touched here, so it
                    // can't be lost even if this backup predates it.
                    // isCustom is forced to true here rather than trusting the backup's
                    // own value: a backup taken before this field existed (or before a
                    // prior restore's one-time origin backfill ran) serializes it as
                    // false, which would otherwise silently drop the lounge out of
                    // "Minhas Salas" on every future restore — the filter above already
                    // proves these rows are user-created.
                    val backupUserCreatedSalas = data.salas
                        .filter { it.id !in seedLoungeIds }
                        .map { sala ->
                            // AJUSTE 3: old backups (pre cidade/estado/país unification)
                            // carry estado blank. Resolve it against the CURRENT cities
                            // table via the same unique-match rule DatabaseSeeder uses
                            // for its own one-time migration — never a guessed/similar
                            // city. No unambiguous match => sala's original cidade/pais
                            // (and blank estado) is kept exactly as the backup had it,
                            // never discarded.
                            val resolved = if (sala.estado.isBlank() && sala.cidade.isNotBlank()) {
                                findUniqueCityMatch(cityDao, sala.cidade, sala.pais)?.let { match ->
                                    sala.copy(cidade = match.city, estado = match.state, pais = match.country)
                                } ?: sala
                            } else {
                                sala
                            }
                            resolved.copy(isCustom = true)
                        }
                    val backupUserCreatedIds = backupUserCreatedSalas.map { it.id }.toSet()
                    salaVipDao.insertSalas(backupUserCreatedSalas)
                    salaVipDao.insertCrossRefs(data.salaProgramas.filter { it.salaVipId in backupUserCreatedIds })
                    salaVipDao.insertAmenities(data.amenities.filter { it.salaVipId in backupUserCreatedIds })
                    // Apply only the user's own personalization (favorito, regras de
                    // acesso, como chegar, avaliação) on top of whatever sala already
                    // exists locally. Everything structural — name, IATA, terminal,
                    // localizacaoFisica, programas aceitos, amenidades, etc. — belongs
                    // to the base padrão and is never touched here, so a restore (even
                    // from an old backup predating a base padrão update, one that still
                    // carries structural fields in its loungeOverrides/salas JSON) can
                    // never revert or wipe it: updatePersonalizacoes is a raw, fixed-column
                    // SQL UPDATE that has no way to read or write anything else — no
                    // full-entity copy, no REPLACE, nothing that could cascade-delete
                    // sala_programa/amenities. A salaId with no matching row is simply
                    // a 0-row UPDATE, never an error.
                    data.loungeOverrides.forEach { override ->
                        salaVipDao.updatePersonalizacoes(
                            id = override.salaId,
                            regrasAcesso = override.regrasAcesso,
                            isFavorita = override.isFavorita,
                            localizacao = override.localizacao,
                            avaliacao = override.avaliacao,
                            observacoes = override.observacoes,
                            politicaAcompanhantes = override.politicaAcompanhantes,
                            proximoPortao = override.proximoPortao
                        )
                        // AJUSTE (Rodada 06): `override.programaIds` de uma sala PADRÃO não é
                        // mais aplicado. Os programas de uma sala padrão pertencem ao catálogo
                        // (não são editáveis no app — ver SalaEditUiState.structuralDataEditable),
                        // então a lista no backup é só uma foto do catálogo da época: aplicá-la
                        // devolvia, por exemplo, Priority Pass/LoungeKey às W Premium a partir
                        // de um backup anterior à 3.3.84. Salas criadas pelo usuário continuam
                        // recebendo seus programas via data.salaProgramas, mais acima.
                    }
                }
                if (active(BackupSection.HISTORY)) {
                    // utilizacoes referencia benefícios (cartão+programa) e salas criadas pelo usuário. Se alguma
                    // dessas referências não existir (categoria exigida fora desta restauração), falha com uma
                    // mensagem clara e desfaz tudo, em vez de estourar a FK — nenhum histórico é descartado.
                    val validSalaIds = salaVipDao.getAllList().map { it.id }.toSet()
                    val validBeneficioIds = beneficioDao.getAllList().map { it.id }.toSet()
                    if (data.utilizacoes.any { (it.beneficioId != null && it.beneficioId !in validBeneficioIds) || (it.salaVipId != null && it.salaVipId !in validSalaIds) }) {
                        throw BackupDependencyException(BackupSection.HISTORY.requires)
                    }
                    // P2: always insert (even empty list), so backup-with-no-history → app-with-no-history
                    utilizacaoDao.insertAll(data.utilizacoes)
                } else if (utilizacoesSnapshot.isNotEmpty()) {
                    // Restore whatever local history existed before this transaction,
                    // correcting any reference that no longer resolves after the
                    // clears above (sala nulled — matches its FK's own SET_NULL
                    // behavior; benefício dropped — it's a mandatory field, so a
                    // row whose benefit truly no longer exists can't be kept).
                    // Query the DB directly rather than data.salas — seed lounges are
                    // preserved regardless of whether this backup's file mentions them.
                    val validSalaIds = salaVipDao.getAllList().map { it.id }.toSet()
                    val validBeneficioIds = beneficioDao.getAllList().map { it.id }.toSet()
                    // AJUSTE (Rodada 12, auditoria B02): nenhuma visita é descartada. Benefício que não
                    // voltou fica nulo — a identificação do cartão/programa já está gravada no próprio
                    // registro (mesmo tratamento do cartão excluído e da sala VIP).
                    val restoredUtilizacoes = utilizacoesSnapshot
                        .map { u -> if (u.beneficioId != null && u.beneficioId !in validBeneficioIds) u.copy(beneficioId = null) else u }
                        .map { u -> if (u.salaVipId != null && u.salaVipId !in validSalaIds) u.copy(salaVipId = null) else u }
                    // A FK do benefício é SET_NULL desde a v42: as linhas já não somem sozinhas quando os
                    // benefícios são limpos acima, então a tabela é esvaziada antes de regravar o retrato.
                    utilizacaoDao.clear()
                    utilizacaoDao.insertAll(restoredUtilizacoes)
                }
                if (active(BackupSection.FLIGHTS)) {
                    // P2: always insert (even empty list), so backup-with-no-flights → app-with-no-flights
                    flightDao.insertAll(data.flights)
                }
                if (active(BackupSection.AIRLINES)) {
                    // P0: old backups (v1-v2) have no airlines data → restore seed so app is never empty
                    if (data.airlines.isEmpty()) {
                        airlineDao.insertAll(SeedData.airlines)
                    } else {
                        airlineDao.insertAll(data.airlines)
                    }
                }
                // AJUSTE (Cadastro Global de Pessoas): o proprietário é sempre a pessoa de id fixo, com o
                // nome de Configurações que valerá ao fim desta restauração (SETTINGS é aplicado logo
                // abaixo, fora da transação).
                val ownerName = if (active(BackupSection.SETTINGS) && data.nomeUsuario.isNotBlank()) {
                    data.nomeUsuario
                } else {
                    userPreferences.nomeUsuario.first()
                }
                val formattedOwnerName = formatPersonName(ownerName)
                if (active(BackupSection.PEOPLE)) {
                    personDao.insertAll(
                        data.people.orEmpty()
                            .filter { it.isOwner || it.id != PersonEntity.OWNER_ID }
                            .map { if (it.isOwner) it.copy(id = PersonEntity.OWNER_ID, name = formattedOwnerName, isActive = true) else it }
                    )
                }
                if ((active(BackupSection.PEOPLE) || active(BackupSection.TRAVELS)) && personDao.getOwner() == null) {
                    personDao.insertAll(
                        listOf(PersonEntity(PersonEntity.OWNER_ID, formattedOwnerName, isActive = true, isOwner = true))
                    )
                }
                if (active(BackupSection.TRAVELS)) {
                    // AJUSTE 2: old backups can carry a legacy free-text stateCountry
                    // (e.g. "BA, Brasil") alongside a structured `state`/`destinationState`
                    // that a later migration already backfilled from the same UF — displaying
                    // both together would duplicate it ("Cidade, BA, BA, Brasil"). Strip the
                    // redundant prefix before persisting, not just at display time.
                    //
                    // Separately, old backups can also carry the UF embedded directly in
                    // destinationCity itself (e.g. "Curitiba, PR") instead of stateCountry —
                    // same duplication symptom ("Curitiba, PR, PR, Brasil"), different field.
                    // Strip it the same way, using destinationState as the reference.
                    travelDao.insertAll(
                        data.travels.map {
                            it.copy(
                                stateCountry = normalizeStateCountry(it.stateCountry, it.destinationState),
                                destinationCity = stripRedundantCityUfSuffix(it.destinationCity, it.destinationState)
                            )
                        }
                    )
                    // AJUSTE (UF em hospedagens antigas restauradas): mesma regra já
                    // aplicada às Salas VIP acima — um backup anterior à unificação
                    // cidade/estado/país (ou de uma instalação onde a migração
                    // legada de DatabaseSeeder já rodou e não será refeita) carrega
                    // `state` em branco. Resolve contra a tabela de cidades atual via
                    // o mesmo match único de findUniqueCityMatch — nunca uma cidade
                    // parecida/adivinhada. Sem correspondência inequívoca, a
                    // hospedagem é restaurada exatamente como estava no backup.
                    // Apenas `state`/`countryCode` são preenchidos; city/stateCountry
                    // e todo o restante da hospedagem permanecem intocados.
                    travelLodgingDao.insertAll(
                        data.travelLodgings.map { lodging ->
                            val city = lodging.city
                            if (lodging.state.isNullOrBlank() && !city.isNullOrBlank()) {
                                findUniqueCityMatch(cityDao, city, lodging.stateCountry)?.let { match ->
                                    lodging.copy(state = match.state, countryCode = match.countryCode)
                                } ?: lodging
                            } else {
                                lodging
                            }
                        }
                    )
                    travelCarRentalDao.insertAll(data.travelCarRentals)
                    travelOtherTransportDao.insertAll(data.travelOtherTransports)
                    travelDestinationDao.insertAll(data.travelDestinations.map { it.copy(stateCountry = normalizeStateCountry(it.stateCountry, it.state)) })
                    // AJUSTE (Viajantes + Cadastro Global de Pessoas): restaura os viajantes (vínculos) que o
                    // backup trouxer. Vínculo cuja pessoa não existe localmente (Pessoas não restaurada, ou backup
                    // anterior ao cadastro global) é religado pelo NOME à pessoa já existente — ou cria a pessoa —
                    // pela mesma regra da migration 40→41 (PersonLinkPlanner). Os ids de viajante NUNCA mudam:
                    // Despesas continua apontando para eles.
                    val knownPersonIds = personDao.getAllList().map { it.id }.toSet()
                    val preparedParticipants = data.travelParticipants.map { row ->
                        when {
                            row.isOwner -> row.copy(personId = null)
                            row.personId != null && row.personId !in knownPersonIds -> row.copy(personId = null)
                            else -> row
                        }
                    }
                    val alreadyLinked = preparedParticipants.filter { it.personId != null }
                    val toLink = preparedParticipants.filter { it.personId == null }
                    val linkPlan = PersonLinkPlanner.plan(
                        rows = toLink.map { LegacyParticipantRow(it.id, it.tripId, it.name, it.isOwner, it.createdAt) },
                        ownerPersonId = PersonEntity.OWNER_ID,
                        ownerName = formattedOwnerName,
                        existingPersonIdByKey = personDao.getAllList()
                            .filter { !it.isOwner }
                            .associate { personNameKey(it.name) to it.id },
                        occupiedTripPersons = alreadyLinked.map { it.tripId to it.personId.orEmpty() }.toSet()
                    )
                    personDao.insertAll(
                        linkPlan.newPeople.map { PersonEntity(it.id, it.name, isActive = true, isOwner = false, createdAt = it.createdAt) }
                    )
                    val personNameById = personDao.getAllList().associate { it.id to it.name }
                    tripParticipantDao.insertAll(
                        preparedParticipants.map { row ->
                            val plannedPersonId = if (row.personId == null) linkPlan.personIdByRowId[row.id] else null
                            if (plannedPersonId != null) {
                                row.copy(personId = plannedPersonId, name = personNameById[plannedPersonId] ?: row.name)
                            } else {
                                row
                            }
                        }
                    )
                    // Garante o proprietário em CADA viagem restaurada, sem duplicar se o
                    // backup já o incluía (getOwner antes de inserir). Demais viajantes
                    // restaurados nunca são tocados por esta garantia.
                    data.travels.forEach { restoredTravel ->
                        if (tripParticipantDao.getOwner(restoredTravel.id) == null) {
                            tripParticipantDao.insertAll(
                                listOf(
                                    TripParticipantEntity(
                                        id = UUID.randomUUID().toString(),
                                        tripId = restoredTravel.id,
                                        name = formattedOwnerName,
                                        isOwner = true,
                                        personId = PersonEntity.OWNER_ID
                                    )
                                )
                            )
                        }
                    }
                    // Cross-ref FK needs both the travel and the flight rows to already
                    // exist. If FLIGHTS wasn't imported alongside, only relink to flights
                    // that already exist in this DB — avoids an FK violation.
                    if (active(BackupSection.FLIGHTS)) {
                        travelDao.insertCrossRefs(data.travelFlightCrossRefs)
                    } else {
                        val existingFlightIds = flightDao.getAllList().map { it.id }.toSet()
                        val restorableLinks = data.travelFlightCrossRefs.filter { it.flightId in existingFlightIds }
                        if (restorableLinks.size < data.travelFlightCrossRefs.size) {
                            Log.w(TAG, "importFromJson: dropped ${data.travelFlightCrossRefs.size - restorableLinks.size} travel-flight link(s) referencing flights not present in this restore")
                        }
                        travelDao.insertCrossRefs(restorableLinks)
                    }
                } else if (travelFlightSnapshot.isNotEmpty()) {
                    // FLIGHTS was restored without TRAVELS: flightDao.clear() above
                    // cascade-deleted every travel_flight row (flightId FK is
                    // CASCADE), even for trips this restore never touches. Reinsert
                    // the links that still resolve to a flight now present.
                    val restoredFlightIds = data.flights.map { it.id }.toSet()
                    val restorableLinks = travelFlightSnapshot.filter { it.flightId in restoredFlightIds }
                    if (restorableLinks.size < travelFlightSnapshot.size) {
                        Log.w(TAG, "importFromJson: dropped ${travelFlightSnapshot.size - restorableLinks.size} travel-flight link(s) whose flight wasn't part of this Voos-only restore")
                    }
                    travelDao.insertCrossRefs(restorableLinks)
                }

                // AJUSTE (Despesas e Acertos como categoria própria): todas FK CASCADE em travels, então só
                // entram as que apontam para viagem existente (agora que Viagens já foi restaurada, se escolhida).
                val existingTripIds = travelDao.getAllList().map { it.id }.toSet()
                if (active(BackupSection.EXPENSES)) {
                    val backupExpenses = data.expenses.orEmpty()
                    val backupSettlements = data.settlements.orEmpty()
                    val backupClosures = data.expenseClosures.orEmpty()
                    if (backupExpenses.any { it.tripId !in existingTripIds } ||
                        backupSettlements.any { it.tripId !in existingTripIds } ||
                        backupClosures.any { it.tripId !in existingTripIds }
                    ) {
                        throw BackupDependencyException(BackupSection.EXPENSES.requires)
                    }
                    expenseDao.insertAll(backupExpenses)
                    expenseShareDao.insertAll(data.expenseShares.orEmpty())
                    settlementDao.insertAll(backupSettlements)
                    expenseClosureDao.insertAll(backupClosures)
                } else if (keepExpenses) {
                    // Viagens foi substituída sem Despesas: devolve as despesas locais das viagens que
                    // continuam existindo (as de viagens que deixaram de existir não têm mais a quem pertencer).
                    val keptExpenses = expensesSnapshot.filter { it.tripId in existingTripIds }
                    val keptExpenseIds = keptExpenses.map { it.id }.toSet()
                    expenseDao.insertAll(keptExpenses)
                    expenseShareDao.insertAll(expenseSharesSnapshot.filter { it.expenseId in keptExpenseIds })
                    settlementDao.insertAll(settlementsSnapshot.filter { it.tripId in existingTripIds })
                    expenseClosureDao.insertAll(closuresSnapshot.filter { it.tripId in existingTripIds })
                }
                // AJUSTE (Guia de Viagem por cidade): o Guia não depende de viagem (sem FK) — pertence a um
                // registro de cidade (cityKey). Um backup de antes dessa mudança de modelo não carrega cityKey
                // (decodifica como "" via default, ver TravelGuideEntryEntity) — esses registros são
                // descartados aqui em vez de restaurados órfãos de cidade, por instrução explícita do produto.
                if (active(BackupSection.GUIDE)) {
                    travelGuideDao.insertAll(data.travelGuideEntries.orEmpty().filter { it.cityKey.isNotBlank() })
                }
            }

            // ── Non-Room side effects (DataStore): applied only after the DB
            // transaction committed successfully. DataStore is not transactional,
            // so keeping these outside avoids prefs pointing at a rolled-back DB.
            // AJUSTE (Rodada 12, auditoria B06): cada etapa roda mesmo se a anterior falhar; as que
            // falharem são informadas no fim (o banco já foi trocado — não é "nada foi alterado").
            val failedSteps = mutableListOf<String>()
            suspend fun step(name: String, block: suspend () -> Unit) {
                try {
                    block()
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "importFromJson: etapa '$name' falhou (${e.javaClass.simpleName})")
                    failedSteps += name
                }
            }
            if (active(BackupSection.SALAS)) step("salas") {
                // Prevent the DatabaseSeeder from re-adding lounges the user may have deleted
                userPreferences.setSalasSeedVersion(SeedData.CURRENT_LOUNGE_SEED_VERSION)
            }
            if (active(BackupSection.FLIGHTS)) step("flights") {
                data.flightSettings?.let { settings ->
                    flightApiPreferences.setProvider(settings.provider)
                }
            }
            if (active(BackupSection.SETTINGS)) step("settings") {
                if (data.nomeUsuario.isNotBlank()) userPreferences.setNomeUsuario(data.nomeUsuario)
                if (data.accentColor.isNotBlank()) userPreferences.setAccentColor(data.accentColor)
                // Tema: com `themePreferenceSet` o backup distingue Claro/Escuro/"Seguir o sistema" (themeDark
                // nulo + true) de "nunca escolhido" (false: não toca). Backup anterior (sem o campo) mantém a
                // regra antiga: só aplica um valor explícito.
                val themeChosen = data.themePreferenceSet
                if (themeChosen == null) {
                    data.themeDark?.let { userPreferences.setThemeDark(it) }
                } else if (themeChosen) {
                    userPreferences.setThemeDark(data.themeDark)
                }
                if (data.appLanguage.isNotBlank()) userPreferences.setAppLanguage(data.appLanguage)
                // AJUSTE (Idioma e Região): absent on older backups (blank) or an
                // invalid value both safely fall back to Automático — never an error,
                // never leaving the preference in an invalid state.
                if (data.dateFormat.isNotBlank()) userPreferences.setDateFormat(data.dateFormat)
                if (data.timeFormat.isNotBlank()) userPreferences.setTimeFormat(data.timeFormat)
                // AJUSTE 3 (minigame FlightRunner): recorde segue a seção Configurações,
                // como todo outro dado sem seção própria — null (backup antigo, ou
                // Configurações não selecionada nesta restauração) nunca sobrescreve o
                // recorde atual do aparelho.
                data.flightRunnerHighScore?.let { hi ->
                    context.getSharedPreferences("game", Context.MODE_PRIVATE).edit().putInt("hi", hi).apply()
                }
                // Preferências recuperáveis (nulas = backup anterior: nunca sobrescrevem as do aparelho).
                data.autoBackupEnabled?.let { cloudBackupPreferences.setAutoBackupEnabled(it) }
                data.travelModeBackupEnabled?.let { cloudBackupPreferences.setTravelModeBackupEnabled(it) }
                data.loungesFilter?.let { userPreferences.setLoungesFilter(it) }
                data.loungesClassificationFilter?.let { userPreferences.setLoungesClassificationFilter(it) }
                data.loungesOriginFilter?.let { userPreferences.setLoungesOriginFilter(it) }
                data.expenseValuesHidden?.let { userPreferences.setExpenseValuesHidden(it) }
            }
            if (active(BackupSection.TRAVELS) || active(BackupSection.SETTINGS) || active(BackupSection.PEOPLE)) step("people") {
                // O nome do proprietário vem SEMPRE de Configurações: depois de restaurar
                // viagens e/ou configurações, pessoa e vínculos do proprietário acompanham
                // o nome que ficou valendo (nunca cria outra pessoa nem muda o id).
                syncOwnerNames()
            }
            if (active(BackupSection.AIRLINES)) step("airlines") {
                // AJUSTE 2: absent/false on older backups correctly restores to
                // "not customized" (alphabetical), never inventing a custom order.
                userPreferences.setAirlinesOrderCustomized(data.airlinesOrderCustomized)
            }

            if (failedSteps.isNotEmpty()) throw BackupPartiallyRestoredException(failedSteps)

            Unit
        }
    }

    /**
     * O checksum gravado é o SHA-256 da serialização feita pela versão do app que
     * EXPORTOU o arquivo. Reserializar com o modelo desta versão (primeira
     * checagem) só reproduz esse texto enquanto nenhum campo for acrescentado a
     * [BackupData]/entidades — com `encodeDefaults`, um campo novo passaria a
     * entrar no texto recalculado e todo backup antigo com checksum seria
     * rejeitado como "corrompido". A segunda checagem recalcula sobre a árvore
     * JSON do próprio arquivo (só `contentChecksum` anulado), que não depende do
     * modelo atual. Qualquer alteração de conteúdo continua falhando nas duas.
     */
    private fun checksumMatches(content: String, data: BackupData, expected: String): Boolean {
        if (sha256Hex(json.encodeToString(data.copy(contentChecksum = null))) == expected) return true
        return runCatching {
            val tree = json.parseToJsonElement(content).jsonObject
            val withoutChecksum = JsonObject(tree.toMutableMap().apply { put("contentChecksum", JsonNull) })
            sha256Hex(json.encodeToString(JsonElement.serializer(), withoutChecksum)) == expected
        }.getOrDefault(false)
    }

    /**
     * Lê o arquivo SEM tocar no banco e informa a versão do formato e as categorias que ele de fato contém
     * — a importação só oferece essas (ver [availableSections]). Falha se o conteúdo não for um backup.
     */
    suspend fun inspect(content: String): Result<Set<BackupSection>> = withContext(Dispatchers.Default) {
        runCatching { parseBackup(content).second }
    }

    /**
     * AJUSTE (Rodada 12, auditoria B01): leitura única usada pela prévia e pela restauração.
     * Recusa: conteúdo que não é um objeto JSON, arquivo sem `version`, versão mais nova que a
     * deste app e arquivo sem nenhuma categoria presente. Categoria ausente no arquivo nunca vira
     * "lista vazia para substituir" (ver [fileKeys]). Backups antigos válidos continuam abrindo.
     */
    private fun parseBackup(content: String): Pair<BackupData, Set<BackupSection>> {
        val tree = runCatching { json.parseToJsonElement(content) }.getOrNull() as? JsonObject
            ?: throw InvalidBackupException("não é um objeto JSON")
        val versionField = tree["version"] as? JsonPrimitive
        val version = versionField?.takeIf { !it.isString }?.intOrNull
            ?: throw InvalidBackupException("sem versão do formato")
        if (version < 1) throw InvalidBackupException("versão do formato inválida")
        if (version > CURRENT_VERSION) throw NewerBackupVersionException(version)
        val data = runCatching { json.decodeFromString<BackupData>(content) }
            .getOrElse { throw InvalidBackupException("conteúdo ilegível") }
        val sections = data.availableSections(tree.keys)
        if (sections.isEmpty()) throw InvalidBackupException("nenhuma categoria no arquivo")
        return data to sections
    }

    /** AJUSTE (Rodada 12, auditoria B03): viagens locais que não estão no arquivo, com as despesas de cada uma. */
    private suspend fun tripsRemovedBy(data: BackupData): List<TripRemovedByRestore> {
        val fileTripIds = data.travels.map { it.id }.toSet()
        val removed = travelDao.getAllList().filter { it.id !in fileTripIds }
        if (removed.isEmpty()) return emptyList()
        val expensesByTrip = expenseDao.getAllList().groupingBy { it.tripId }.eachCount()
        return removed.map { travel ->
            TripRemovedByRestore(
                tripId = travel.id,
                label = travel.name?.takeIf { it.isNotBlank() } ?: travel.destinationCity,
                expenseCount = expensesByTrip[travel.id] ?: 0
            )
        }
    }

    /**
     * AJUSTE (Rodada 12, auditoria B06): confere os valores de Configurações antes de trocar o
     * banco. Só recusa o que o próprio app nunca gravaria (o arquivo foi editado ou corrompido).
     */
    private fun validateSettings(data: BackupData) {
        if (data.nomeUsuario.length > MAX_SETTING_LENGTH || data.accentColor.length > MAX_SETTING_LENGTH ||
            data.appLanguage.length > MAX_SETTING_LENGTH || data.dateFormat.length > MAX_SETTING_LENGTH ||
            data.timeFormat.length > MAX_SETTING_LENGTH
        ) throw InvalidBackupException("configuração com valor inválido")
        if ((data.flightRunnerHighScore ?: 0) < 0) throw InvalidBackupException("recorde inválido")
    }

    private suspend fun syncOwnerNames() {
        val formatted = formatPersonName(userPreferences.nomeUsuario.first())
        db.withTransaction {
            if (personDao.getOwner() == null) {
                personDao.insertIfAbsent(PersonEntity(PersonEntity.OWNER_ID, formatted, isActive = true, isOwner = true))
            } else {
                personDao.updateOwnerName(formatted)
            }
            tripParticipantDao.linkOwnerRows(PersonEntity.OWNER_ID)
            tripParticipantDao.renameAllOwners(formatted)
        }
    }

    // AJUSTE (Estatísticas para nerds): expõe a constante já existente para a
    // nova tela técnica, sem duplicá-la como um número separado em outro lugar.
    fun currentBackupFormatVersion(): Int = CURRENT_VERSION

    private companion object {
        const val TAG = "BackupManager"
        const val CURRENT_VERSION = BackupSection.FORMAT_VERSION
        const val MAX_SETTING_LENGTH = 200
    }
}

/** SHA-256 do [input] em hexadecimal minúsculo — ver [BackupData.contentChecksum]. */
private fun sha256Hex(input: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(input.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
