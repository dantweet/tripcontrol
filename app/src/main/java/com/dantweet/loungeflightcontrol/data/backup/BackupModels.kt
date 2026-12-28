package com.dantweet.loungeflightcontrol.data.backup

import androidx.annotation.StringRes
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.AmenityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseClosureEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SettlementEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TravelCarRentalEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelFlightCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideEntryEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelLodgingEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelOtherTransportEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import kotlinx.serialization.Serializable

/**
 * Categorias de backup. As [key]s já gravadas em `includedSections` são estáveis (nunca renomear);
 * só o rótulo exibido pode mudar.
 *
 * [sinceVersion]: versão do formato (`BackupData.version`) em que a categoria passou a existir como
 * categoria PRÓPRIA. Em arquivos mais antigos os dados de Pessoas, Despesas e Guia vinham agrupados
 * na categoria Viagens — ver [availableSections].
 */
enum class BackupSection(val key: String, @StringRes val labelResId: Int, val sinceVersion: Int = 1) {
    SETTINGS("settings", R.string.backup_section_settings),
    SALAS("lounges", R.string.backup_section_lounges),
    CARDS("cards", R.string.backup_section_cards),
    PROGRAMS("programs", R.string.backup_section_programs),
    HISTORY("history", R.string.backup_section_history),
    FLIGHTS("flights", R.string.backup_section_flights),
    AIRLINES("airlines", R.string.backup_section_airlines),
    TRAVELS("travels", R.string.backup_section_travels),
    PEOPLE("people", R.string.backup_section_people, sinceVersion = 12),
    EXPENSES("expenses", R.string.backup_section_expenses, sinceVersion = 12),
    GUIDE("guide", R.string.backup_section_guide, sinceVersion = 12);

    /** Categorias sem as quais esta não pode ser restaurada de forma consistente (FKs). */
    val requires: Set<BackupSection>
        get() = when (this) {
            // utilizacoes -> beneficios (cartão + programa) e -> salas_vip (salas criadas pelo usuário)
            HISTORY -> setOf(CARDS, PROGRAMS, SALAS)
            // expenses -> travels (tripId, FK CASCADE)
            EXPENSES -> setOf(TRAVELS)
            else -> emptySet()
        }

    companion object {
        /** Versão do formato de backup gravada por esta versão do app. */
        const val FORMAT_VERSION = 12

        /**
         * Alterna [section] na seleção respeitando as dependências: marcar traz as categorias que ela
         * exige (as disponíveis no arquivo); desmarcar uma categoria também desmarca as que dependem dela.
         */
        fun toggled(selected: Set<BackupSection>, section: BackupSection, available: Set<BackupSection>): Set<BackupSection> =
            if (section in selected) {
                (selected - section).filterNot { section in it.requires }.toSet()
            } else {
                selected + section + section.requires.filter { it in available }
            }
    }
}

/** A restauração pedida deixaria dados inconsistentes (FK) — nada é gravado. */
class BackupDependencyException(val required: Set<BackupSection>) :
    IllegalStateException("restauração exige também: ${required.joinToString { it.key }}")

/** AJUSTE (Rodada 12, auditoria B01): o arquivo não é um backup do app — nada é gravado. */
class InvalidBackupException(reason: String) : IllegalArgumentException("backup inválido: $reason")

/** AJUSTE (Rodada 12, auditoria B01): backup de um formato mais novo que este app — nada é gravado. */
class NewerBackupVersionException(val fileVersion: Int) :
    IllegalStateException("backup de versão mais nova: $fileVersion")

/** AJUSTE (Rodada 12, auditoria B03): viagem do aparelho que não está no arquivo e seria apagada. */
data class TripRemovedByRestore(val tripId: String, val label: String, val expenseCount: Int)

/**
 * AJUSTE (Rodada 12, auditoria B03): restaurar Viagens apagaria as [trips] do aparelho que não
 * estão no arquivo (e as despesas delas). Nada é gravado até o usuário confirmar.
 */
class TripRemovalNotConfirmedException(val trips: List<TripRemovedByRestore>) :
    IllegalStateException("restauração apagaria ${trips.size} viagem(ns) sem confirmação")

/**
 * AJUSTE (Rodada 12, auditoria B06): o banco foi restaurado, mas [failedSteps] (preferências,
 * nomes, etc.) não puderam ser aplicados. Diferente de uma falha antes da troca do banco.
 */
class BackupPartiallyRestoredException(val failedSteps: List<String>) :
    IllegalStateException("dados restaurados, mas falharam: ${failedSteps.joinToString()}")

/**
 * AJUSTE (Rodada 12, auditoria B01): chaves do arquivo que carregam os dados de cada categoria.
 * Uma categoria sem nenhuma dessas chaves no arquivo não está no arquivo — nunca é tratada como
 * "lista vazia para substituir".
 */
internal val BackupSection.fileKeys: Set<String>
    get() = when (this) {
        BackupSection.SETTINGS -> setOf("nomeUsuario", "accentColor", "themeDark", "appLanguage")
        BackupSection.SALAS -> setOf("salas", "loungeOverrides")
        BackupSection.CARDS -> setOf("cards")
        BackupSection.PROGRAMS -> setOf("programs")
        BackupSection.HISTORY -> setOf("utilizacoes")
        BackupSection.FLIGHTS -> setOf("flights")
        BackupSection.AIRLINES -> setOf("airlines")
        BackupSection.TRAVELS -> setOf("travels")
        BackupSection.PEOPLE -> setOf("people")
        BackupSection.EXPENSES -> setOf("expenses")
        BackupSection.GUIDE -> setOf("travelGuideEntries")
    }

// Only the fields that are genuinely the user's own personalization of a
// standard (seed) lounge. Everything structural — name, IATA, terminal,
// localizacaoFisica, amenidades, etc. — belongs to the bundled base padrão
// and is never read from a backup; ignoreUnknownKeys (see provideJson())
// makes old backups that still carry those structural fields decode fine,
// silently dropping them.
//
// programaIds is the one exception to "structural": which programs a lounge
// (standard OR custom) currently accepts is itself a personalizable
// selection (see BackupManager AJUSTE 2). null vs emptyList() is meaningful
// here and must never be collapsed together:
//   - null: this backup predates program personalization, or was exported
//     with encodeDefaults and genuinely carries no info for this lounge —
//     restore must NOT touch this lounge's programs at all.
//   - emptyList(): the user explicitly deselected every program for this
//     lounge — restore must apply that empty selection.
@Serializable
data class LoungeOverride(
    val salaId: String,
    val localizacao: String = "",
    val regrasAcesso: String = "",
    val isFavorita: Boolean = false,
    val avaliacao: Float = 0f,
    val programaIds: List<String>? = null,
    // AJUSTE (auditoria de backup — Problema 1): 3 colunas legadas de
    // personalização (ver DatabaseSeeder.kt) que não tinham representação
    // aqui — sem nenhuma tela hoje editando-as, mas precisam sobreviver a um
    // backup/restauração de sala padrão, já que não são estruturais.
    val observacoes: String = "",
    val politicaAcompanhantes: String = "",
    val proximoPortao: String = ""
)

@Serializable
data class BackupData(
    val version: Int = 9,
    val exportedAt: Long = 0L,
    // Empty list = all sections present (backward compat with v1–v3)
    val includedSections: List<String> = emptyList(),
    // Configurações Gerais
    val nomeUsuario: String = "",
    val accentColor: String = "",
    val themeDark: Boolean? = null,
    val appLanguage: String = "",
    // AJUSTE (Idioma e Região): "" (absent, e.g. older backups) means Automático
    // on restore — see BackupManager.
    val dateFormat: String = "",
    val timeFormat: String = "",
    // AJUSTE (Configurações e Preferências): todos opcionais — null = backup anterior (ou categoria não
    // selecionada), e nesse caso a restauração NUNCA toca a preferência atual do aparelho.
    // `themePreferenceSet` distingue "Seguir o sistema" (themeDark nulo + true) de "nunca escolhido".
    val themePreferenceSet: Boolean? = null,
    val autoBackupEnabled: Boolean? = null,
    val travelModeBackupEnabled: Boolean? = null,
    val loungesFilter: String? = null,
    val loungesClassificationFilter: String? = null,
    val loungesOriginFilter: String? = null,
    val expenseValuesHidden: Boolean? = null,
    // Programas de Acesso
    val programs: List<ProgramEntity> = emptyList(),
    val beneficios: List<BeneficioEntity> = emptyList(),
    // Cartões
    val cards: List<CardEntity> = emptyList(),
    // Salas VIP
    val salas: List<SalaVipEntity> = emptyList(),
    val salaProgramas: List<SalaVipProgramaCrossRef> = emptyList(),
    val amenities: List<AmenityEntity> = emptyList(),
    val loungeOverrides: List<LoungeOverride> = emptyList(),
    // Histórico
    val utilizacoes: List<UtilizacaoEntity> = emptyList(),
    // Voos
    val flights: List<FlightEntity> = emptyList(),
    val flightSettings: FlightSettingsBackup? = null,
    // Companhias Aéreas
    val airlines: List<AirlineEntity> = emptyList(),
    // AJUSTE 2: true once the user has manually reordered airlines at least once
    // (see UserPreferences.airlinesOrderCustomized) — absent/false on older
    // backups, which correctly fall back to alphabetical ordering on restore.
    val airlinesOrderCustomized: Boolean = false,
    // Minhas Viagens
    val travels: List<TravelEntity> = emptyList(),
    val travelFlightCrossRefs: List<TravelFlightCrossRef> = emptyList(),
    val travelOtherTransports: List<TravelOtherTransportEntity> = emptyList(),
    val travelLodgings: List<TravelLodgingEntity> = emptyList(),
    val travelCarRentals: List<TravelCarRentalEntity> = emptyList(),
    val travelDestinations: List<TravelDestinationEntity> = emptyList(),
    // AJUSTE (Viajantes): ausente em backups antigos (decodifica como lista vazia
    // via ignoreUnknownKeys/default) — BackupManager garante o proprietário em
    // cada viagem restaurada mesmo quando este campo vem vazio.
    val travelParticipants: List<TripParticipantEntity> = emptyList(),
    // AJUSTE (Cadastro Global de Pessoas): ausente em backups anteriores (decodifica como
    // lista vazia) — a restauração então reconstrói as pessoas a partir dos viajantes de
    // cada viagem (mesma regra da migration 40→41). Segue a seção TRAVELS, como os
    // próprios viajantes; `travelParticipants[].personId` liga cada viajante à pessoa.
    val people: List<PersonEntity>? = null,
    // AJUSTE (Despesas): também ausentes/vazios em backups anteriores a este
    // módulo — restauração não cria despesas fictícias nesse caso.
    // AJUSTE (categorias próprias — v12): null = o arquivo NÃO traz o módulo (backup de uma versão que
    // ainda não o tinha, ou categoria não exportada); lista vazia = o módulo existia e estava vazio.
    // Essa diferença impede que um backup antigo apague dados locais de um módulo que ele nem conhecia.
    val expenses: List<ExpenseEntity>? = null,
    val expenseShares: List<ExpenseShareEntity>? = null,
    val settlements: List<SettlementEntity>? = null,
    val expenseClosures: List<ExpenseClosureEntity>? = null,
    // AJUSTE (Guia de viagem): ausente/vazio em backups anteriores a este
    // módulo — restauração não cria registros fictícios nesse caso.
    val travelGuideEntries: List<TravelGuideEntryEntity>? = null,
    // AJUSTE 3 (minigame FlightRunner): único dado do minigame que participa
    // do backup — o recorde (High Score), lido/gravado em
    // SharedPreferences("game"), chave "hi" (Int). Nenhum outro dado do jogo
    // (progresso de partida, configurações, etc.) é incluído. Segue a seção
    // Configurações (BackupSection.SETTINGS), como todo outro dado sem seção
    // própria — null quando Configurações não está selecionada, ou em
    // backups antigos; null nunca sobrescreve o recorde atual do aparelho na
    // restauração (ver BackupManager).
    val flightRunnerHighScore: Int? = null,
    // AJUSTE (auditoria de segurança — integridade do backup): SHA-256 de toda
    // a serialização deste objeto com este próprio campo nulo — calculado em
    // BackupManager.exportToJson() e reconferido em importFromJson(). Detecta
    // corrupção/edição acidental ou grosseira do arquivo; não é uma assinatura
    // criptográfica (sem chave secreta — qualquer um pode recalcular o mesmo
    // hash), então não impede um atacante que recalcule o checksum de
    // propósito. null em qualquer backup anterior a esta versão — nesse caso a
    // verificação é pulada (sem bloquear a restauração de backups antigos).
    val contentChecksum: String? = null
)

@Serializable
data class FlightSettingsBackup(
    val provider: String = "AERODATABOX"
    // autoLookupEnabled and customApiKey (auditoria de backup — Problema 3)
    // removed — neither is used anymore. Old backups still carrying either
    // key are still readable: Json uses ignoreUnknownKeys = true.
)

/**
 * Categorias que este arquivo realmente contém (e que podem ser oferecidas na importação).
 *
 * - Formato com categorias próprias (`version >= sinceVersion`): vale `includedSections`
 *   (vazio = backup completo).
 * - Formato anterior: Pessoas, Despesas e Guia vinham AGRUPADOS em Viagens — cada uma só existe se
 *   Viagens está no arquivo E o campo do módulo estava presente (ausente != lista vazia).
 * - Em qualquer versão, uma categoria cujo campo de dados é nulo nunca é considerada presente.
 */
fun BackupData.availableSections(presentKeys: Set<String>? = null): Set<BackupSection> {
    fun listed(section: BackupSection) = includedSections.isEmpty() || section.key in includedSections
    fun hasModuleData(section: BackupSection): Boolean = when (section) {
        BackupSection.PEOPLE -> people != null
        BackupSection.EXPENSES -> expenses != null && expenseShares != null && settlements != null && expenseClosures != null
        BackupSection.GUIDE -> travelGuideEntries != null
        else -> true
    }
    return BackupSection.entries.filter { section ->
        val carried = if (section.sinceVersion > version) listed(BackupSection.TRAVELS) else listed(section)
        // [presentKeys] nulo = chamada sem o JSON original (só o modelo): sem a checagem de chaves.
        val inFile = presentKeys == null || section.fileKeys.any { it in presentKeys }
        carried && inFile && hasModuleData(section)
    }.toSet()
}
