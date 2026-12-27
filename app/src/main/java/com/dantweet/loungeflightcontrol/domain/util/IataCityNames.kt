package com.dantweet.loungeflightcontrol.domain.util

import android.content.Context

/**
 * Nome curto de cidade por código IATA, com acentos — usado na frente do card
 * "Próximo Voo" (movido de FlightCards.kt na Rodada 10, sem mudar o conteúdo).
 * Alguns valores trazem o aeroporto entre parênteses, ex.: "São Paulo (Congonhas)".
 */
val IATA_CITY_MAP: Map<String, String> = mapOf(
    // Brasil
    "AAX" to "Araxá", "AFL" to "Alta Floresta", "AIR" to "Aripuanã", "AJU" to "Aracaju",
    "AQA" to "Araraquara", "ARU" to "Araçatuba", "ATM" to "Altamira", "AUX" to "Araguaína",
    "BAT" to "Barretos", "BAZ" to "Barcelos", "BEL" to "Belém", "BPG" to "Barra do Garças",
    "BPS" to "Porto Seguro", "BRA" to "Barreiras", "BSB" to "Brasília", "BVB" to "Boa Vista",
    "BVS" to "Breves", "BYO" to "Bonito", "CAC" to "Cascavel", "CAU" to "Caruaru",
    "CGB" to "Cuiabá", "CGH" to "São Paulo (Congonhas)", "CGR" to "Campo Grande", "CIZ" to "Coari",
    "CJZ" to "Cajazeiras", "CKS" to "Parauapebas (Carajás)", "CLV" to "Caldas Novas", "CMG" to "Corumbá",
    "CNF" to "Belo Horizonte (Confins)", "CPV" to "Campina Grande", "CWB" to "Curitiba", "CXJ" to "Caxias do Sul",
    "CZS" to "Cruzeiro do Sul", "DIQ" to "Divinópolis", "DOU" to "Dourados", "DTI" to "Diamantina",
    "EEA" to "Correia Pinto (Planalto Serrano)", "ERN" to "Eirunepé", "FEN" to "Fernando de Noronha", "FLN" to "Florianópolis",
    "FOR" to "Fortaleza", "FRC" to "Franca", "GEL" to "Santo Ângelo", "GIG" to "Rio de Janeiro (Galeão)",
    "GNM" to "Guanambi", "GRU" to "São Paulo (Guarulhos)", "GVR" to "Governador Valadares", "GYN" to "Goiânia",
    "IAL" to "Salinas", "IGU" to "Foz do Iguaçu", "IMP" to "Imperatriz", "IOS" to "Ilhéus",
    "IPN" to "Ipatinga", "ITB" to "Itaituba", "IZA" to "Juiz de Fora", "JAW" to "Araripina",
    "JDO" to "Juazeiro do Norte", "JDR" to "São João del-Rei", "JJD" to "Jericoacoara", "JJG" to "Jaguaruna",
    "JMA" to "Manhuaçu", "JOI" to "Joinville", "JPA" to "João Pessoa", "JPE" to "Paragominas",
    "JPO" to "Patos", "JPR" to "Ji-Paraná", "JTC" to "Bauru", "LBR" to "Lábrea",
    "LDB" to "Londrina", "LEC" to "Lençóis (Chapada Diamantina)", "MAB" to "Marabá", "MAO" to "Manaus",
    "MBZ" to "Maués", "MCP" to "Macapá", "MCZ" to "Maceió", "MEU" to "Almeirim (Monte Dourado)",
    "MGF" to "Maringá", "MII" to "Marília", "MNX" to "Manicoré", "MOC" to "Montes Claros",
    "MVF" to "Mossoró", "MXQ" to "Morro de São Paulo (Cairu)", "NAT" to "Natal", "NVT" to "Navegantes",
    "OAL" to "Cacoal", "OIA" to "Ourilândia do Norte", "OPP" to "Salinópolis", "OPS" to "Sinop",
    "PBA" to "Boipeba / Cairu", "PET" to "Pelotas", "PFB" to "Passo Fundo", "PHB" to "Parnaíba",
    "PLU" to "Belo Horizonte (Pampulha)", "PMG" to "Ponta Porã", "PMW" to "Palmas", "PNZ" to "Petrolina",
    "POA" to "Porto Alegre", "POJ" to "Patos de Minas", "PPB" to "Presidente Prudente", "PTO" to "Pato Branco",
    "PTQ" to "Porto de Moz", "PVH" to "Porto Velho", "RAO" to "Ribeirão Preto", "RBB" to "Borba",
    "RBR" to "Rio Branco", "REC" to "Recife", "REZ" to "Resende", "RIA" to "Santa Maria",
    "ROO" to "Rondonópolis", "RRJ" to "Rio de Janeiro (Jacarepaguá)", "SDU" to "Rio de Janeiro (Santos Dumont)", "SJK" to "São José dos Campos",
    "SJL" to "São Gabriel da Cachoeira", "SJP" to "São José do Rio Preto", "SLZ" to "São Luís", "SSA" to "Salvador",
    "STM" to "Santarém", "TFF" to "Tefé", "THE" to "Teresina", "TMT" to "Porto Trombetas",
    "UDI" to "Uberlândia", "VCP" to "Campinas (Viracopos)", "VDC" to "Vitória da Conquista", "VIX" to "Vitória",
    "XAP" to "Chapecó",
    // Internacional
    "MIA" to "Miami", "JFK" to "New York", "LAX" to "Los Angeles",
    "ORD" to "Chicago", "DFW" to "Dallas", "ATL" to "Atlanta",
    "LHR" to "London", "CDG" to "Paris", "FCO" to "Rome",
    "MAD" to "Madrid", "LIS" to "Lisbon", "AMS" to "Amsterdam",
    "FRA" to "Frankfurt", "ZUR" to "Zurich", "BCN" to "Barcelona",
    "EZE" to "Buenos Aires", "BOG" to "Bogotá", "PTY" to "Panama City",
    "SCL" to "Santiago", "LIM" to "Lima",
    "MVD" to "Montevideo", "ASU" to "Asunción",
    "NRT" to "Tokyo", "HND" to "Tokyo", "PEK" to "Beijing",
    "DXB" to "Dubai", "DOH" to "Doha", "SIN" to "Singapore",
    "SYD" to "Sydney", "YYZ" to "Toronto", "MEX" to "Mexico City",
    "FLL" to "Fort Lauderdale", "MCO" to "Orlando", "BOS" to "Boston"
)

/**
 * AJUSTE (Rodada 10): nome da cidade de um aeroporto para o verso do card e as
 * notificações. Ordem: [IATA_CITY_MAP] (com acentos); senão a cidade da base de
 * aeroportos do app (`airports_tripcontrol.json`, em inglês e sem acentos);
 * senão `null` — quem chama decide mostrar só a sigla.
 *
 * [keepAirportDetail] = false tira o complemento entre parênteses do valor da
 * tabela ("São Paulo (Congonhas)" → "São Paulo").
 */
fun cityNameForIata(context: Context, iata: String, keepAirportDetail: Boolean): String? {
    val code = iata.trim().uppercase()
    if (code.isEmpty()) return null
    IATA_CITY_MAP[code]?.let { name ->
        return if (keepAirportDetail) name else name.substringBefore(" (").trim()
    }
    return findAirportByIata(context, code)?.city?.trim()?.takeIf { it.isNotEmpty() }
}
