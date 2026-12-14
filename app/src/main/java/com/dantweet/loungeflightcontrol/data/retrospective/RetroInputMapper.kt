package com.dantweet.loungeflightcontrol.data.retrospective

import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroCompanion
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroFlightRecord
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroInput
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroLoungeVisitRecord
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroPlace
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroTripRecord
import com.dantweet.loungeflightcontrol.domain.util.normalizeForSearch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * AJUSTE (Retrospectiva do ano): conversão pura entidade (Room) → registro da
 * retrospectiva, seguindo a tabela "Mapeamento dos dados" de docs/IMPLEMENTACAO.md
 * do pacote de design, com as mesmas regras já usadas no Perfil do Viajante:
 *
 * - Viagem: destino principal + destinos adicionais (ordem do cadastro), datas ISO.
 *   Viagem com data inválida é ignorada (nunca derruba a retrospectiva).
 * - País: `countryCode` quando existe; senão o nome salvo em `stateCountry` é
 *   convertido pelo próprio catálogo de países da plataforma (pt/en/es); vazio
 *   significa viagem nacional (o app é brasileiro: [HOME_COUNTRY]); nome que não
 *   se resolve deixa o lugar de fora (sem inventar país).
 * - Companhia: mesma regra do Perfil do Viajante (buildCompanionStats) — só pessoas
 *   globais vinculadas, nunca o proprietário; o nome vem do cadastro de Pessoas.
 * - Voo: cidades pelo catálogo de aeroportos embarcado; companhia pelo nome cadastrado.
 * - Salas VIP: cada utilização registrada é uma visita (data no fuso local).
 */
object RetroInputMapper {

    const val HOME_COUNTRY = "BR"

    fun map(
        userName: String,
        travels: List<TravelEntity>,
        destinations: List<TravelDestinationEntity>,
        flights: List<FlightEntity>,
        airlines: List<AirlineEntity>,
        visits: List<UtilizacaoEntity>,
        lounges: List<SalaVipEntity>,
        programs: List<ProgramEntity>,
        participants: List<TripParticipantEntity>,
        people: List<PersonEntity>,
        airportCity: (String) -> String?,
        zone: ZoneId = ZoneId.systemDefault()
    ): RetroInput {
        val peopleById = people.associateBy { it.id }
        val ownerIds = people.filter { it.isOwner }.map { it.id }.toSet() + PersonEntity.OWNER_ID
        val companionIdsByTrip = participants
            .filter { !it.isOwner && it.personId != null && it.personId !in ownerIds && it.personId in peopleById }
            .groupBy({ it.tripId }, { it.personId.orEmpty() })
            .mapValues { (_, ids) -> ids.distinct() }
        val destinationsByTrip = destinations.groupBy { it.travelId }

        val trips = travels.mapNotNull { t ->
            val start = parseDate(t.startDate) ?: return@mapNotNull null
            val end = parseDate(t.endDate) ?: return@mapNotNull null
            val main = place(t.destinationCity, t.destinationCountryCode, t.stateCountry)
            val extra = destinationsByTrip[t.id].orEmpty().sortedBy { it.order }
                .mapNotNull { place(it.city, it.countryCode, it.stateCountry) }
            RetroTripRecord(
                id = t.id,
                startDate = start,
                endDate = maxOf(start, end),
                primaryDestination = main,
                places = (listOfNotNull(main) + extra).distinctBy { it.city.normalizeForSearch() to it.countryCode },
                companionIds = companionIdsByTrip[t.id].orEmpty()
            )
        }

        val airlineNames = airlines.associate { it.iata.uppercase() to it.name }
        val retroFlights = flights.mapNotNull { f ->
            val date = parseDate(f.date) ?: return@mapNotNull null
            RetroFlightRecord(
                id = f.id,
                date = date,
                originIata = f.originIata.trim().uppercase(),
                destinationIata = f.destinationIata.trim().uppercase(),
                originCity = airportCity(f.originIata),
                destinationCity = airportCity(f.destinationIata),
                airlineName = airlineNames[f.airlineIata.uppercase()]?.takeIf { it.isNotBlank() }
            )
        }

        val loungesById = lounges.associateBy { it.id }
        val programsById = programs.associateBy { it.id }
        val retroVisits = visits.mapNotNull { v ->
            val sala = v.salaVipId?.let { loungesById[it] } ?: return@mapNotNull null
            RetroLoungeVisitRecord(
                id = v.id,
                date = Instant.ofEpochMilli(v.dataHora).atZone(zone).toLocalDate(),
                loungeId = sala.id,
                loungeName = sala.nome,
                airportIata = sala.codigoIATA.trim().uppercase(),
                programName = (programsById[v.programaId]?.name ?: v.programaNome)?.takeIf { it.isNotBlank() }
            )
        }

        val usedCompanionIds = companionIdsByTrip.values.flatten().toSet()
        return RetroInput(
            userFirstName = userName.trim().substringBefore(' '),
            homeCountryCode = HOME_COUNTRY,
            homeAirportIata = null,
            trips = trips,
            flights = retroFlights,
            loungeVisits = retroVisits,
            companions = usedCompanionIds.mapNotNull { id ->
                peopleById[id]?.let { RetroCompanion(id, it.name.trim().substringBefore(' ')) }
            }
        )
    }

    internal fun place(city: String?, countryCode: String?, countryName: String?): RetroPlace? {
        val name = city?.trim().orEmpty()
        if (name.isEmpty()) return null
        val code = countryCode?.trim()?.uppercase()?.takeIf { it.length == 2 }
            ?: countryName?.takeIf { it.isNotBlank() }?.let(::countryCodeForName)
            ?: if (countryName.isNullOrBlank()) HOME_COUNTRY else return null
        return RetroPlace(name, code)
    }

    private val countryIndex: Map<String, String> by lazy {
        val languages = listOf(Locale("pt", "BR"), Locale.ENGLISH, Locale("es"))
        buildMap {
            Locale.getISOCountries().forEach { iso ->
                val l = Locale("", iso)
                languages.forEach { lang -> put(l.getDisplayCountry(lang).normalizeForSearch(), iso) }
                put(iso.lowercase(), iso)
            }
            put("eua", "US"); put("usa", "US"); put("estados unidos da america", "US")
            put("inglaterra", "GB"); put("reino unido", "GB"); put("escocia", "GB")
            put("holanda", "NL")
        }
    }

    /** Nome do país em pt/en/es (sem acento/caixa) → ISO-3166 alfa-2; null se não reconhecer. */
    internal fun countryCodeForName(name: String): String? = countryIndex[name.normalizeForSearch()]

    private fun parseDate(value: String): LocalDate? = runCatching { LocalDate.parse(value.trim().take(10)) }.getOrNull()
}
