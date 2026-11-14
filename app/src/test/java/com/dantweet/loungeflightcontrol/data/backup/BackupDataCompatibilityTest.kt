package com.dantweet.loungeflightcontrol.data.backup

import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseClosureEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SettlementEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideEntryEntity
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies that decoding an old backup file — one still carrying structural
 * lounge fields (localizacaoFisica, programaIds) that were removed from
 * [LoungeOverride] — never throws and never surfaces those fields anywhere
 * a restore could read them. Does not exercise the Room/DAO restore path
 * itself (no Robolectric/instrumented setup in this module); see
 * BackupManager.importFromJson for that logic, verified by code review.
 */
class BackupDataCompatibilityTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `old loungeOverride JSON with structural fields decodes without throwing, and those fields are unreachable`() {
        val oldBackupJson = """
            {
              "version": 6,
              "loungeOverrides": [
                {
                  "salaId": "seed_bsb_vip_club_dom",
                  "localizacaoFisica": "Pós-embarque, 2º andar",
                  "localizacao": "Escada rolante em frente a Dufry",
                  "regrasAcesso": "Não escaneia o cartão de embarque pra Bradesco.",
                  "programaIds": ["bradesco_lounge", "priority_pass"],
                  "isFavorita": true,
                  "avaliacao": 4.5
                }
              ]
            }
        """.trimIndent()

        val data = json.decodeFromString<BackupData>(oldBackupJson)

        assertEquals(1, data.loungeOverrides.size)
        val override = data.loungeOverrides.first()
        assertEquals("seed_bsb_vip_club_dom", override.salaId)
        assertEquals("Escada rolante em frente a Dufry", override.localizacao)
        assertEquals("Não escaneia o cartão de embarque pra Bradesco.", override.regrasAcesso)
        assertTrue(override.isFavorita)
        assertEquals(4.5f, override.avaliacao)
        // LoungeOverride has no localizacaoFisica/programaIds property at all —
        // the old JSON's structural values simply have nowhere to land.
    }

    @Test
    fun `backup with no loungeOverrides field at all (pre-v5 format) decodes to an empty list, not a crash`() {
        val veryOldBackupJson = """{ "version": 3 }"""

        val data = json.decodeFromString<BackupData>(veryOldBackupJson)

        assertTrue(data.loungeOverrides.isEmpty())
    }

    @Test
    fun `AJUSTE Idioma e Regiao — old backup without dateFormat or timeFormat decodes to blank, never an error`() {
        val oldBackupJson = """
            {
              "version": 6,
              "nomeUsuario": "Ana",
              "appLanguage": "pt-BR"
            }
        """.trimIndent()

        val data = json.decodeFromString<BackupData>(oldBackupJson)

        // Blank means "absent in this backup" — BackupManager.importFromJson only
        // calls setDateFormat/setTimeFormat when non-blank, so restoring this
        // leaves the preference at its own default (Automático), never an error,
        // and never touches unrelated preferences like nomeUsuario/appLanguage.
        assertEquals("", data.dateFormat)
        assertEquals("", data.timeFormat)
        assertEquals("Ana", data.nomeUsuario)
        assertEquals("pt-BR", data.appLanguage)
    }

    @Test
    fun `AJUSTE Idioma e Regiao — a backup with the new fields round-trips them`() {
        val encoded = json.encodeToString(BackupData.serializer(), BackupData(dateFormat = "MDY", timeFormat = "H12"))
        val data = json.decodeFromString<BackupData>(encoded)

        assertEquals("MDY", data.dateFormat)
        assertEquals("H12", data.timeFormat)
    }

    @Test
    fun `AJUSTE Despesas — old backup without any expense field decodes to absent (null), never a crash`() {
        val oldBackupJson = """
            {
              "version": 6,
              "travels": [
                { "id": "t1", "destinationCity": "Curitiba", "startDate": "2026-01-01", "endDate": "2026-01-05", "createdAt": 0 }
              ]
            }
        """.trimIndent()

        val data = json.decodeFromString<BackupData>(oldBackupJson)

        assertNull(data.expenses)
        assertNull(data.expenseShares)
        assertNull(data.settlements)
        assertNull(data.expenseClosures)
        assertEquals(1, data.travels.size)
    }

    @Test
    fun `AJUSTE Despesas — a backup with expenses and settlements round-trips them`() {
        val original = BackupData(
            expenses = listOf(
                ExpenseEntity(
                    id = "e1", tripId = "t1", description = "Jantar", amountMinor = 10_000L,
                    currency = "BRL", date = "2026-09-04", paidByParticipantId = "p1", paidByName = "Daniel Fernandes"
                )
            ),
            expenseShares = listOf(
                ExpenseShareEntity(id = "s1", expenseId = "e1", participantId = "p1", participantName = "Daniel Fernandes", amountMinor = 10_000L)
            ),
            settlements = listOf(
                SettlementEntity(
                    id = "st1", tripId = "t1", currency = "BRL",
                    fromParticipantId = "p2", fromName = "Igor Loran", toParticipantId = "p1", toName = "Daniel Fernandes",
                    amountMinor = 5_000L
                )
            ),
            expenseClosures = listOf(ExpenseClosureEntity(tripId = "t1", isClosed = true, closedAt = 123L))
        )
        val encoded = json.encodeToString(BackupData.serializer(), original)
        val data = json.decodeFromString<BackupData>(encoded)

        assertEquals(1, data.expenses!!.size)
        assertEquals("Jantar", data.expenses!!.first().description)
        assertEquals(1, data.expenseShares!!.size)
        assertEquals(1, data.settlements!!.size)
        assertEquals(5_000L, data.settlements!!.first().amountMinor)
        assertEquals(1, data.expenseClosures!!.size)
        assertTrue(data.expenseClosures!!.first().isClosed)
    }

    @Test
    fun `AJUSTE Guia de viagem — old backup without the field decodes to absent (null), never a crash`() {
        val oldBackupJson = """
            {
              "version": 9,
              "travels": [
                { "id": "t1", "destinationCity": "Curitiba", "startDate": "2026-01-01", "endDate": "2026-01-05", "createdAt": 0 }
              ]
            }
        """.trimIndent()

        val data = json.decodeFromString<BackupData>(oldBackupJson)

        assertNull(data.travelGuideEntries)
        assertEquals(1, data.travels.size)
    }

    @Test
    fun `AJUSTE Guia de viagem — a backup with entries round-trips name, category, address, contact and notes`() {
        // AJUSTE (correção de compilação): portado de `tripId` (modelo antigo)
        // para `cityKey`/`cityName` (modelo atual, por cidade) — mesma intenção
        // original, nenhuma cobertura nova.
        val original = BackupData(
            travelGuideEntries = listOf(
                TravelGuideEntryEntity(
                    id = "g1", cityKey = "gramado", cityName = "Gramado", name = "Restaurante X",
                    category = "RESTAURANT", address = "Rua das Flores, 123", contact = "(11) 99999-0000",
                    notes = "Pedir o risoto de camarão"
                ),
                // Only the required field filled in — every optional one null.
                TravelGuideEntryEntity(id = "g2", cityKey = "gramado", cityName = "Gramado", name = "Guia turístico Z")
            )
        )
        val encoded = json.encodeToString(BackupData.serializer(), original)
        val data = json.decodeFromString<BackupData>(encoded)

        assertEquals(2, data.travelGuideEntries!!.size)
        val full = data.travelGuideEntries!!.first { it.id == "g1" }
        assertEquals("Restaurante X", full.name)
        assertEquals("gramado", full.cityKey)
        assertEquals("RESTAURANT", full.category)
        assertEquals("Rua das Flores, 123", full.address)
        assertEquals("(11) 99999-0000", full.contact)
        assertEquals("Pedir o risoto de camarão", full.notes)

        val minimal = data.travelGuideEntries!!.first { it.id == "g2" }
        assertEquals("Guia turístico Z", minimal.name)
        assertEquals(null, minimal.category)
        assertEquals(null, minimal.address)
        assertEquals(null, minimal.contact)
        assertEquals(null, minimal.notes)
    }
}
