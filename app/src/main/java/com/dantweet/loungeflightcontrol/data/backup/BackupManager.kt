package com.dantweet.loungeflightcontrol.data.backup

import android.content.Context
import android.util.Log
import com.dantweet.loungeflightcontrol.data.flight.FlightApiPreferences
import com.dantweet.loungeflightcontrol.data.local.dao.AirlineDao
import com.dantweet.loungeflightcontrol.data.local.dao.BeneficioDao
import com.dantweet.loungeflightcontrol.data.local.dao.CardDao
import com.dantweet.loungeflightcontrol.data.local.dao.CityDao
import com.dantweet.loungeflightcontrol.data.local.dao.FlightDao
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
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TravelFlightCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.domain.util.findUniqueCityMatch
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
    private val expenseDao: ExpenseDao,
    private val expenseShareDao: ExpenseShareDao,
    private val settlementDao: SettlementDao,
    private val expenseClosureDao: ExpenseClosureDao,
    private val travelGuideDao: TravelGuideDao,
    private val loungeSeedLoader: LoungeSeedLoader,
    private val flightApiPreferences: FlightApiPreferences,
    private val userPreferences: UserPreferences,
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
        cardDao.getAllList().isNotEmpty() ||
            flightDao.getAllList().isNotEmpty() ||
            utilizacaoDao.getAllList().isNotEmpty() ||
            travelDao.getAllList().isNotEmpty() ||
            userPreferences.nomeUsuario.first().isNotBlank() ||
            hasCustomProgram ||
            hasCustomLounge
    }

    suspend fun exportToJson(
        sections: Set<BackupSection> = BackupSection.entries.toSet()
    ): String = withContext(Dispatchers.IO) {
        val allSelected = BackupSection.entries.all { it in sections }
        val salasData = if (BackupSection.SALAS in sections) salaVipDao.getAllList() else emptyList()
        val salaProgramasData = if (BackupSection.SALAS in sections) salaVipDao.getAllCrossRefs() else emptyList()
        val amenitiesData = if (BackupSection.SALAS in sections) salaVipDao.getAllAmenities() else emptyList()
        // Um benefício é um par cartão↔programa — pertence igualmente às duas
        // seções. Exportar sempre que qualquer uma das duas for selecionada
        // (em vez de só PROGRAMS) evita que uma restauração futura de CARDS
        // sozinho encontre o campo vazio no arquivo.
        val includeBenefits = BackupSection.CARDS in sections || BackupSection.PROGRAMS in sections
        val data = BackupData(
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
            // AJUSTE (Despesas): nenhuma seção nova no backup — despesas são dados
            // de viagem, seguem exatamente a mesma seção TRAVELS.
            expenses = if (BackupSection.TRAVELS in sections) expenseDao.getAllList() else emptyList(),
            expenseShares = if (BackupSection.TRAVELS in sections) expenseShareDao.getAllList() else emptyList(),
            settlements = if (BackupSection.TRAVELS in sections) settlementDao.getAllList() else emptyList(),
            expenseClosures = if (BackupSection.TRAVELS in sections) expenseClosureDao.getAllList() else emptyList(),
            // AJUSTE (Guia de viagem): nenhuma seção nova no backup — registros do
            // guia são dados de viagem, seguem exatamente a mesma seção TRAVELS.
            travelGuideEntries = if (BackupSection.TRAVELS in sections) travelGuideDao.getAllList() else emptyList(),
            // AJUSTE 3 (minigame FlightRunner): único dado do jogo que participa do
            // backup — o recorde salvo em SharedPreferences("game")/"hi". Segue a
            // seção Configurações, como todo outro dado sem seção própria.
            flightRunnerHighScore = if (BackupSection.SETTINGS in sections) {
                context.getSharedPreferences("game", Context.MODE_PRIVATE).getInt("hi", 0)
            } else {
                null
            }
        )
        json.encodeToString(data.copy(contentChecksum = sha256Hex(json.encodeToString(data))))
    }

    suspend fun importFromJson(
        content: String,
        sections: Set<BackupSection> = BackupSection.entries.toSet()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val data = json.decodeFromString<BackupData>(content)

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

            // version is informational metadata, never gated on — but a file from
            // a newer app version than this one understands is worth a log entry,
            // since ignoreUnknownKeys will silently drop any field this version
            // doesn't know about yet.
            if (data.version > CURRENT_VERSION) {
                Log.w(TAG, "importFromJson: backup version ${data.version} is newer than this app's ($CURRENT_VERSION) — unknown fields will be ignored")
            }

            // Determine which sections are actually present in the file.
            // includedSections empty = v1-v3 backup or v4 full backup → treat all as present.
            val presentInFile: Set<BackupSection> = if (data.includedSections.isEmpty()) {
                BackupSection.entries.toSet()
            } else {
                BackupSection.entries.filter { it.key in data.includedSections }.toSet()
            }

            // Process a section only if the user requested it AND the file contains it.
            fun active(s: BackupSection) = s in sections && s in presentInFile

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
                if (active(BackupSection.TRAVELS)) {
                    travelOtherTransportDao.clear()
                    travelLodgingDao.clear()
                    travelCarRentalDao.clear()
                    travelDestinationDao.clear()
                    // AJUSTE (Viajantes/Despesas): FK CASCADE de travels já apagaria estas
                    // linhas ao limpar travelDao.clear() abaixo, mas explícito aqui para
                    // seguir o mesmo padrão das demais tabelas de viagem nesta lista.
                    tripParticipantDao.clear()
                    expenseClosureDao.clear()
                    settlementDao.clear()
                    expenseShareDao.clear()
                    expenseDao.clear()
                    travelGuideDao.clear()
                    travelDao.clearCrossRefs()
                    travelDao.clear()
                }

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
                        // AJUSTE 2: a seleção de Programas de Acesso de uma Sala VIP
                        // padrão passa a ser uma personalização do usuário, como
                        // localizacao/regrasAcesso/isFavorita/avaliacao acima —
                        // aplicada aqui em vez de deixada para o snapshot pré-clear
                        // (que só reflete o estado LOCAL anterior a este restore, não
                        // o que o backup efetivamente carrega). null distingue "backup
                        // antigo sem essa informação" (não mexe, mantém a definição
                        // padrão/local) de uma seleção explícita — inclusive vazia.
                        // Salas customizadas já recebem seus próprios programas via
                        // data.salaProgramas mais acima; este bloco é só para padrão.
                        if (override.programaIds != null && override.salaId in seedLoungeIds) {
                            val validProgramIds = programDao.getAllList().map { it.id }.toSet()
                            salaVipDao.deleteCrossRefsBySala(override.salaId)
                            val toInsert = override.programaIds.filter { it in validProgramIds }
                            if (toInsert.isNotEmpty()) {
                                salaVipDao.insertCrossRefs(toInsert.map { SalaVipProgramaCrossRef(override.salaId, it) })
                            }
                        }
                    }
                }
                if (active(BackupSection.HISTORY)) {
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
                    val restoredUtilizacoes = utilizacoesSnapshot
                        .filter { it.beneficioId in validBeneficioIds }
                        .map { u -> if (u.salaVipId != null && u.salaVipId !in validSalaIds) u.copy(salaVipId = null) else u }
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
                    // AJUSTE (Viajantes): restaura os viajantes que o backup trouxer —
                    // backups antigos (sem esse campo) chegam aqui como lista vazia — e
                    // então garante o proprietário em CADA viagem restaurada, sem
                    // duplicar se o backup já o incluía (getOwner antes de inserir).
                    // Demais viajantes restaurados nunca são tocados por esta garantia.
                    tripParticipantDao.insertAll(data.travelParticipants)
                    // Prefer o nome que nomeUsuario terá QUANDO esta restauração terminar
                    // (SETTINGS é aplicado logo abaixo, fora da transação) — nunca o valor
                    // pré-restauração, que ficaria inconsistente assim que SETTINGS aplicar.
                    val ownerName = if (active(BackupSection.SETTINGS) && data.nomeUsuario.isNotBlank()) {
                        data.nomeUsuario
                    } else {
                        userPreferences.nomeUsuario.first()
                    }
                    data.travels.forEach { restoredTravel ->
                        if (tripParticipantDao.getOwner(restoredTravel.id) == null) {
                            tripParticipantDao.insertAll(
                                listOf(TripParticipantEntity(id = UUID.randomUUID().toString(), tripId = restoredTravel.id, name = ownerName, isOwner = true))
                            )
                        }
                    }
                    // AJUSTE (Despesas): restaura integralmente despesas, rateios, acertos
                    // e estado aberto/fechado — todos FK CASCADE em travels (já inseridas
                    // acima), então nenhuma linha aqui pode referenciar uma viagem
                    // inexistente. Backup antigo sem despesas chega aqui como listas
                    // vazias — não cria nada fictício.
                    expenseDao.insertAll(data.expenses)
                    expenseShareDao.insertAll(data.expenseShares)
                    settlementDao.insertAll(data.settlements)
                    expenseClosureDao.insertAll(data.expenseClosures)
                    // AJUSTE (Guia de Viagem por cidade): o Guia não depende mais de uma
                    // viagem (sem FK) — pertence a um registro de cidade (cityKey). Um
                    // backup de antes dessa mudança de modelo não carrega cityKey (decodifica
                    // como "" via default, ver TravelGuideEntryEntity) — esses registros são
                    // descartados aqui em vez de restaurados órfãos de cidade, por instrução
                    // explícita do produto (recurso ainda não lançado em produção).
                    travelGuideDao.insertAll(data.travelGuideEntries.filter { it.cityKey.isNotBlank() })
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
            }

            // ── Non-Room side effects (DataStore): applied only after the DB
            // transaction committed successfully. DataStore is not transactional,
            // so keeping these outside avoids prefs pointing at a rolled-back DB.
            if (active(BackupSection.SALAS)) {
                // Prevent the DatabaseSeeder from re-adding lounges the user may have deleted
                userPreferences.setSalasSeedVersion(SeedData.CURRENT_LOUNGE_SEED_VERSION)
            }
            if (active(BackupSection.FLIGHTS)) {
                data.flightSettings?.let { settings ->
                    flightApiPreferences.setProvider(settings.provider)
                }
            }
            if (active(BackupSection.SETTINGS)) {
                if (data.nomeUsuario.isNotBlank()) userPreferences.setNomeUsuario(data.nomeUsuario)
                if (data.accentColor.isNotBlank()) userPreferences.setAccentColor(data.accentColor)
                data.themeDark?.let { userPreferences.setThemeDark(it) }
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
            }
            if (active(BackupSection.AIRLINES)) {
                // AJUSTE 2: absent/false on older backups correctly restores to
                // "not customized" (alphabetical), never inventing a custom order.
                userPreferences.setAirlinesOrderCustomized(data.airlinesOrderCustomized)
            }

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

    // AJUSTE (Estatísticas para nerds): expõe a constante já existente para a
    // nova tela técnica, sem duplicá-la como um número separado em outro lugar.
    fun currentBackupFormatVersion(): Int = CURRENT_VERSION

    private companion object {
        const val TAG = "BackupManager"
        const val CURRENT_VERSION = 10
    }
}

/** SHA-256 do [input] em hexadecimal minúsculo — ver [BackupData.contentChecksum]. */
private fun sha256Hex(input: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(input.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
