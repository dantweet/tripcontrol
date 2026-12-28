package com.dantweet.loungeflightcontrol.data.repository

/**
 * AJUSTE (Rodada 12, auditoria B18): registros de origem (voos, hospedagem,
 * aluguel de carro, outro transporte) que passam a apontar para uma despesa
 * nova. O vínculo só é gravado quando a despesa é salva, na mesma transação —
 * desistir do formulário não deixa vínculo para uma despesa que não existe.
 */
data class ExpenseLinkTarget(val kind: Kind, val ids: List<String>) {
    enum class Kind { FLIGHT, LODGING, CAR_RENTAL, TRANSPORT }
}
