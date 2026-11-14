package com.dantweet.loungeflightcontrol.domain.util

import java.util.UUID

/** Um viajante de viagem ainda sem vínculo com uma pessoa global (linha de `trip_participants`). */
data class LegacyParticipantRow(
    val id: String,
    val tripId: String,
    val name: String,
    val isOwner: Boolean,
    val createdAt: Long
)

data class PlannedPerson(
    val id: String,
    val name: String,
    val createdAt: Long
)

/**
 * [newPeople]: pessoas globais a criar (nunca inclui o proprietário — quem chama
 * garante a linha dele). [personIdByRowId]: pessoa global de cada linha; `null`
 * quando a linha não pode ser vinculada (nome em branco, ou a mesma pessoa já
 * ocupa a viagem por outra linha) — essas linhas continuam existindo, intactas,
 * só para preservar as referências históricas de Despesas.
 */
data class PersonLinkPlan(
    val newPeople: List<PlannedPerson>,
    val personIdByRowId: Map<String, String?>
)

/**
 * Regra de agrupamento da migração dos viajantes por viagem para o cadastro
 * global (usada pela migration 40→41 e pela restauração de backups antigos):
 *
 * - toda linha-proprietária vira a pessoa do proprietário [ownerPersonId];
 * - nomes iguais após [personNameKey] (sem acento removido, sem aproximação) são
 *   a mesma pessoa; um nome igual ao do proprietário também é o proprietário;
 * - o nome da pessoa criada passa por [formatPersonName];
 * - cada par (viagem, pessoa) é único: uma segunda linha da mesma pessoa na mesma
 *   viagem não recebe vínculo (`null`) e mantém seu id, sem alterar Despesas.
 *
 * [existingPersonIdByKey] e [occupiedTripPersons] permitem reaproveitar pessoas e
 * vínculos já existentes (backup que já traz parte do cadastro global).
 */
object PersonLinkPlanner {

    fun plan(
        rows: List<LegacyParticipantRow>,
        ownerPersonId: String,
        ownerName: String,
        existingPersonIdByKey: Map<String, String> = emptyMap(),
        occupiedTripPersons: Set<Pair<String, String>> = emptySet(),
        newPersonId: () -> String = { UUID.randomUUID().toString() }
    ): PersonLinkPlan {
        val ownerKey = personNameKey(ownerName)
        val keyToPersonId = existingPersonIdByKey.toMutableMap()
        val used = occupiedTripPersons.toMutableSet()
        val newPeople = mutableListOf<PlannedPerson>()
        val personIdByRowId = linkedMapOf<String, String?>()

        // Proprietários primeiro, depois os demais do mais antigo para o mais novo:
        // o vínculo "vencedor" de uma pessoa repetida na mesma viagem é sempre o
        // mais antigo (e o proprietário nunca perde a vaga para um homônimo).
        val ordered = rows.sortedWith(compareBy({ !it.isOwner }, { it.createdAt }, { it.id }))
        for (row in ordered) {
            val key = personNameKey(row.name)
            val personId: String? = when {
                row.isOwner -> ownerPersonId
                key.isNotEmpty() && key == ownerKey -> ownerPersonId
                key.isEmpty() -> null
                else -> keyToPersonId.getOrPut(key) {
                    val created = PlannedPerson(newPersonId(), formatPersonName(row.name), row.createdAt)
                    newPeople += created
                    created.id
                }
            }
            personIdByRowId[row.id] = when {
                personId == null -> null
                used.add(row.tripId to personId) -> personId
                else -> null
            }
        }
        return PersonLinkPlan(newPeople, personIdByRowId)
    }
}
