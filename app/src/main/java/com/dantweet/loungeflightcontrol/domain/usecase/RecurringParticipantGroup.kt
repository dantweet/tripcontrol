package com.dantweet.loungeflightcontrol.domain.usecase

/**
 * Grupo recorrente de "Dividir entre" numa viagem (v3.3.72).
 *
 * Regra: se as [REQUIRED_CONSECUTIVE] despesas registradas mais recentemente da viagem foram
 * divididas exatamente entre o mesmo conjunto de pessoas, esse conjunto é o grupo recorrente e
 * vira a seleção inicial da próxima despesa nova dessa viagem.
 *
 * Para evitar falsos positivos:
 * - só conta igualdade exata de conjunto (ordem não importa; um participante a mais ou a menos
 *   quebra o padrão);
 * - a sequência é a das últimas despesas — qualquer despesa com outro grupo entre elas zera o
 *   padrão até que ele se repita de novo [REQUIRED_CONSECUTIVE] vezes;
 * - grupos vazios e grupos de uma pessoa só não contam (uma pessoa só já é o padrão inicial do
 *   formulário — o proprietário — e não reduz trabalho nenhum);
 * - se alguém do grupo já não é viajante da viagem, não há sugestão.
 *
 * Função pura: quem chama decide a ordem (mais recente primeiro) e de qual viagem vêm os grupos,
 * então padrões de uma viagem nunca influenciam outra.
 */
object RecurringParticipantGroup {

    const val REQUIRED_CONSECUTIVE = 3

    /**
     * @param recentGroupsNewestFirst participantes de cada despesa da viagem, da mais recente para a
     *   mais antiga.
     * @param currentParticipantIds viajantes atuais da viagem.
     */
    fun find(recentGroupsNewestFirst: List<Set<String>>, currentParticipantIds: Set<String>): Set<String>? {
        if (recentGroupsNewestFirst.size < REQUIRED_CONSECUTIVE) return null
        val window = recentGroupsNewestFirst.take(REQUIRED_CONSECUTIVE)
        val group = window.first()
        if (group.size < 2) return null
        if (window.any { it != group }) return null
        if (!currentParticipantIds.containsAll(group)) return null
        return group
    }
}
