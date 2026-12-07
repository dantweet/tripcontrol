package com.dantweet.loungeflightcontrol.domain.usecase

import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class Split2UExportBuilderTest {

    private val travel = TravelEntity(
        id = "trip1", name = "Férias em São Paulo", destinationCity = "São Paulo",
        startDate = "2026-01-10", endDate = "2026-01-20", createdAt = 1L
    )
    private val owner = TripParticipantEntity("p_owner", "trip1", "", isOwner = true, createdAt = 1, personId = PersonEntity.OWNER_ID)
    private val ana = TripParticipantEntity("p_ana", "trip1", "Ana", createdAt = 2, personId = "person_ana")
    private val people = mapOf(
        PersonEntity.OWNER_ID to PersonEntity(PersonEntity.OWNER_ID, "Daniel", isOwner = true),
        "person_ana" to PersonEntity("person_ana", "Ana Paula")
    )

    private fun expense(id: String, amount: Long, currency: String = "BRL", date: String = "2026-01-11", paidBy: String = "p_owner", category: String? = null) =
        ExpenseEntity(id, "trip1", "Desc $id", amount, currency, date, paidBy, "Nome $paidBy", createdAt = 1, category = category)

    private fun share(expenseId: String, participant: String, amount: Long, paid: Boolean = false) =
        ExpenseShareEntity("$expenseId-$participant", expenseId, participant, "Nome $participant", amount, paid)

    private fun build(
        expenses: List<ExpenseEntity>,
        shares: List<ExpenseShareEntity>,
        participants: List<TripParticipantEntity> = listOf(owner, ana),
        peopleById: Map<String, PersonEntity> = people
    ) = Split2UExportBuilder.build(
        travel, participants, peopleById, expenses, shares,
        exportedAt = 1_700_000_000_000, ownerFallbackName = "Você",
        categoryLabel = { if (it == "FOOD") "Alimentação" else null }
    )

    private fun success(result: Split2UExportResult) = result as Split2UExportResult.Success

    @Test
    fun `gera arquivo valido com cabecalho, viagem, pessoas e despesas`() {
        val result = success(
            build(
                listOf(expense("e1", 10000, category = "FOOD"), expense("e2", 3001, date = "2026-01-12", paidBy = "p_ana")),
                listOf(share("e1", "p_owner", 5000, true), share("e1", "p_ana", 5000), share("e2", "p_owner", 1500), share("e2", "p_ana", 1501))
            )
        )
        val root = Json.parseToJsonElement(result.json).jsonObject
        assertEquals("split2u-trip-import", root["format"]!!.jsonPrimitive.content)
        assertEquals(1, root["version"]!!.jsonPrimitive.content.toInt())
        assertEquals("tripcontrol", root["source"]!!.jsonPrimitive.content)
        assertEquals(1_700_000_000_000, root["exportedAt"]!!.jsonPrimitive.long)
        assertFalse("acertos nunca são enviados", root.containsKey("settlements"))

        val trip = root["trip"]!!.jsonObject
        assertEquals("trip1", trip["id"]!!.jsonPrimitive.content)
        assertEquals("Férias em São Paulo", trip["name"]!!.jsonPrimitive.content)
        assertEquals("BRL", trip["currency"]!!.jsonPrimitive.content)
        assertEquals("2026-01-10", trip["startDate"]!!.jsonPrimitive.content)
        assertEquals("2026-01-20", trip["endDate"]!!.jsonPrimitive.content)

        val e1 = root["expenses"]!!.jsonArray[0].jsonObject
        assertEquals(10000, e1["amountMinor"]!!.jsonPrimitive.long)
        assertEquals("BRL", e1["currency"]!!.jsonPrimitive.content)
        assertEquals("2026-01-11", e1["date"]!!.jsonPrimitive.content)
        assertEquals("p_owner", e1["paidById"]!!.jsonPrimitive.content)
        assertEquals("Alimentação", e1["category"]!!.jsonPrimitive.content)
        assertEquals(true, e1["shares"]!!.jsonArray[0].jsonObject["isPaid"]!!.jsonPrimitive.content.toBoolean())

        val e2 = root["expenses"]!!.jsonArray[1].jsonObject
        assertEquals("categoria ausente sai como null explícito", JsonNull, e2["category"])

        // Toda parte soma exatamente o valor da despesa.
        result.export.expenses.forEach { exp -> assertEquals(exp.amountMinor, exp.shares.sumOf { it.amountMinor }) }
    }

    @Test
    fun `pessoas usam nome global, um unico proprietario e todos os ids referenciados existem`() {
        val owner2 = TripParticipantEntity("p_owner2", "trip1", "Outro dono", isOwner = true, createdAt = 5)
        val result = success(
            build(
                listOf(expense("e1", 900, paidBy = "p_removed")),
                listOf(share("e1", "p_owner", 300), share("e1", "p_ana", 300), share("e1", "p_removed", 300)),
                participants = listOf(ana, owner, owner2)
            )
        )
        val people = result.export.people
        assertEquals(listOf("p_owner", "p_owner2", "p_ana", "p_removed"), people.map { it.id })
        assertEquals("Daniel", people[0].name)
        assertEquals("Ana Paula", people[2].name)
        assertEquals(1, people.count { it.isOwner })
        assertTrue(people[0].isOwner)
        assertEquals("Nome p_removed", people[3].name)
        val ids = people.map { it.id }.toSet()
        result.export.expenses.forEach { exp ->
            assertTrue(exp.paidById in ids)
            exp.shares.forEach { assertTrue(it.personId in ids) }
        }
    }

    @Test
    fun `proprietario sem nome usa o nome padrao`() {
        val result = success(
            build(listOf(expense("e1", 100)), listOf(share("e1", "p_owner", 100)), peopleById = emptyMap())
        )
        assertEquals("Você", result.export.people.first { it.isOwner }.name)
    }

    @Test
    fun `bloqueia viagem sem despesas`() {
        assertEquals(Split2UExportError.NO_EXPENSES, (build(emptyList(), emptyList()) as Split2UExportResult.Failure).error)
    }

    @Test
    fun `bloqueia moedas misturadas`() {
        val r = build(listOf(expense("e1", 100), expense("e2", 100, currency = "USD")), listOf(share("e1", "p_owner", 100), share("e2", "p_owner", 100)))
        assertEquals(Split2UExportError.MIXED_CURRENCIES, (r as Split2UExportResult.Failure).error)
    }

    @Test
    fun `bloqueia Peso sem codigo ISO`() {
        val r = build(listOf(expense("e1", 100, currency = "PESO")), listOf(share("e1", "p_owner", 100)))
        assertEquals(Split2UExportError.CURRENCY_WITHOUT_ISO_CODE, (r as Split2UExportResult.Failure).error)
    }

    @Test
    fun `bloqueia valor zero ou negativo`() {
        val r = build(listOf(expense("e1", 0)), listOf(share("e1", "p_owner", 0)))
        assertEquals(Split2UExportError.INVALID_AMOUNT, (r as Split2UExportResult.Failure).error)
    }

    @Test
    fun `bloqueia partes que nao somam o valor ou despesa sem partes`() {
        val r1 = build(listOf(expense("e1", 100)), listOf(share("e1", "p_owner", 60), share("e1", "p_ana", 30)))
        assertEquals(Split2UExportError.SHARES_MISMATCH, (r1 as Split2UExportResult.Failure).error)
        val r2 = build(listOf(expense("e1", 100)), emptyList())
        assertEquals(Split2UExportError.SHARES_MISMATCH, (r2 as Split2UExportResult.Failure).error)
    }

    @Test
    fun `codigos ISO`() {
        assertEquals("BRL", Split2UExportBuilder.isoCode("BRL"))
        assertEquals("USD", Split2UExportBuilder.isoCode("USD"))
        assertEquals("EUR", Split2UExportBuilder.isoCode("EUR"))
        assertEquals(null, Split2UExportBuilder.isoCode("PESO"))
    }

    @Test
    fun `nome do arquivo sem acentos nem espacos`() {
        val default = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            assertEquals(
                "tripcontrol-split2u-ferias-em-sao-paulo-20231114-221320.json",
                Split2UExportBuilder.fileName("Férias em São Paulo!", 1_700_000_000_000)
            )
            assertEquals(
                "tripcontrol-split2u-viagem-20231114-221320.json",
                Split2UExportBuilder.fileName("???", 1_700_000_000_000)
            )
        } finally {
            TimeZone.setDefault(default)
        }
    }
}
