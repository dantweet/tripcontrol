package com.dantweet.loungeflightcontrol.notifications

/**
 * AJUSTE (Portão de embarque): chave única da funcionalidade.
 *
 * Inativada na v3.3.76 porque a AeroDataBox não informa o portão de voos que saem do
 * Brasil. Religada na v4.0.0 (Rodada 07): o servidor consulta a FlightAware AeroAPI só
 * quando o app pede o portão (`/flight?withGate=1`), o que acontece 1 minuto antes de
 * "Hora de ir para o aeroporto" e de "Embarque aberto" (ver [GateRefresher]). A busca do
 * cadastro não pede portão; o campo Portão é só leitura e fica em branco até uma dessas
 * consultas trazer o dado. "Embarque encerrando" usa o portão salvo.
 *
 * Com [ENABLED] = false: o campo Portão some do cadastro e dos Detalhes, as consultas
 * não são agendadas e os alertas saem sem número de portão.
 */
object GateFeature {
    const val ENABLED = true
}
