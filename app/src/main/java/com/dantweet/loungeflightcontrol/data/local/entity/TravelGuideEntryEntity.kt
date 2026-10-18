package com.dantweet.loungeflightcontrol.data.local.entity

import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dantweet.loungeflightcontrol.R
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import kotlinx.serialization.Serializable

/**
 * AJUSTE (Guia de Viagem por cidade): um registro do Guia deixou de
 * pertencer a uma viagem (antigo `tripId`) e passou a pertencer a um
 * registro de cidade — o mesmo cadastro de cidades já usado em todo o app
 * via CitySelector/CityEntity (nunca uma base paralela). Toda viagem cujo
 * destino resolva para o mesmo [cityKey] (ver [travelGuideCityKey])
 * compartilha exatamente os mesmos registros, que sobrevivem
 * independentemente de qualquer viagem existir. [cityName]/[cityState]/
 * [cityCountryCode] ficam redundantes em cada linha só para exibição (sem
 * necessidade de join) — a identidade do grupo é sempre [cityKey]. Only
 * [name] é obrigatório; os demais campos são notas livres opcionais.
 * [category] guarda o nome de um [TravelGuideCategory] (ou null/valor não
 * reconhecido para "Outro"/dado legado).
 */
@Entity(
    tableName = "travel_guide_entries",
    indices = [Index("cityKey")]
)
@Serializable
data class TravelGuideEntryEntity(
    @PrimaryKey val id: String,
    // AJUSTE (compatibilidade de backup): default "" (nunca ausente/crash ao
    // decodificar um backup antigo, de antes desta mudança de modelo) — ver
    // BackupManager.importFromJson(), que descarta registros com cityKey em
    // branco em vez de restaurá-los órfãos de cidade.
    val cityKey: String = "",
    val cityName: String = "",
    val cityState: String? = null,
    val cityCountryCode: String? = null,
    val name: String,
    val category: String? = null,
    val address: String? = null,
    val contact: String? = null,
    val phone: String? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Identidade estável de um Guia de Viagem — mesma cidade (nome + UF/estado)
 * sempre resolve para a mesma chave, normalizada (minúsculas, sem acento)
 * para tolerar pequenas variações de grafia entre seleções. [countryCode]
 * propositalmente NÃO entra na chave: viagens antigas (antes da seleção
 * estruturada de cidade existir) têm countryCode nulo mesmo sendo o mesmo
 * destino de uma viagem mais nova com countryCode="BR" — incluí-lo
 * fragmentaria o mesmo Rio de Janeiro em dois Guias diferentes, violando a
 * garantia central deste ajuste ("mesma cidade = mesmo Guia").
 */
fun travelGuideCityKey(city: String, state: String?, countryCode: String?): String =
    listOf(city, state.orEmpty()).joinToString("|") { it.normalizeForSearch() }

/** Uma linha por cidade que possui ao menos um registro no Guia — usada pela
 *  tela geral de Guias de Viagem. */
data class TravelGuideCitySummary(
    val cityKey: String,
    val cityName: String,
    val cityState: String?,
    val cityCountryCode: String?,
    val entryCount: Int
)

/** Sugestão inicial de categorias — texto livre por baixo (String?), então uma
 *  categoria digitada por uma versão futura ou por um backup externo nunca
 *  quebra a exibição: fica apenas sem selo reconhecido. */
// AJUSTE (reorganização + Transporte): ordem alterada para bater exatamente
// com a especificação (Restaurante · Café · Bar · Hotel · Atração / Passeio ·
// Loja · Serviço · Transporte · Pessoa/Contato · Outro) — a ordem de
// declaração do enum é a mesma ordem de iteração usada nos chips de seleção.
enum class TravelGuideCategory(@StringRes val labelResId: Int) {
    RESTAURANT(R.string.travel_guide_category_restaurant),
    CAFE(R.string.travel_guide_category_cafe),
    BAR(R.string.travel_guide_category_bar),
    HOTEL(R.string.travel_guide_category_hotel),
    ATTRACTION(R.string.travel_guide_category_attraction),
    TOUR(R.string.travel_guide_category_tour),
    SHOP(R.string.travel_guide_category_shop),
    SERVICE(R.string.travel_guide_category_service),
    TRANSPORT(R.string.travel_guide_category_transport),
    CONTACT(R.string.travel_guide_category_contact),
    OTHER(R.string.travel_guide_category_other)
}
