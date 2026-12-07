package com.dantweet.loungeflightcontrol.notifications

/**
 * AJUSTE (Portão de embarque — inativado na v3.3.76): a AeroDataBox não informa o
 * portão de voos que saem do Brasil, então a funcionalidade fica desligada até haver
 * uma fonte de dados que tenha esse dado. Com [ENABLED] = false:
 * - o campo Portão não aparece no cadastro/edição nem em Detalhes do Voo (layout
 *   anterior à v3.3.75);
 * - as consultas de 1 minuto antes dos alertas de embarque não são agendadas, e uma
 *   que já estivesse agendada (instalação da v3.3.75) não faz nada ao disparar;
 * - os alertas de embarque usam o texto novo, sempre sem número de portão.
 * Continua ativo (inofensivo e pronto para religar): a coluna `flights.gate`, a leitura
 * de `originGate` na busca e a gravação no cadastro.
 *
 * Para religar: trocar para `true` (e ajustar os testes que conferem o estado desligado).
 */
object GateFeature {
    const val ENABLED = false
}
