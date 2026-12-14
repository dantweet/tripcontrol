package com.dantweet.loungeflightcontrol.data.retrospective

import android.content.Context
import com.dantweet.loungeflightcontrol.data.local.dao.AirlineDao
import com.dantweet.loungeflightcontrol.data.local.dao.FlightDao
import com.dantweet.loungeflightcontrol.data.local.dao.PersonDao
import com.dantweet.loungeflightcontrol.data.local.dao.ProgramDao
import com.dantweet.loungeflightcontrol.data.local.dao.SalaVipDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelDestinationDao
import com.dantweet.loungeflightcontrol.data.local.dao.TripParticipantDao
import com.dantweet.loungeflightcontrol.data.local.dao.UtilizacaoDao
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.preferences.UserPreferences
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroInput
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroInputSource
import com.dantweet.loungeflightcontrol.domain.util.findAirportByIata
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * AJUSTE (Retrospectiva do ano): lê o histórico COMPLETO do Room (todos os anos — o
 * "país inédito" compara com anos anteriores) e entrega à calculadora do pacote de
 * design. Toda a conversão de entidade → registro fica em [RetroInputMapper] (pura,
 * testada sem Android); aqui só se busca os dados.
 */
class RoomRetroInputSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val travelDao: TravelDao,
    private val destinationDao: TravelDestinationDao,
    private val flightDao: FlightDao,
    private val airlineDao: AirlineDao,
    private val utilizacaoDao: UtilizacaoDao,
    private val salaVipDao: SalaVipDao,
    private val programDao: ProgramDao,
    private val participantDao: TripParticipantDao,
    private val personDao: PersonDao,
    private val userPreferences: UserPreferences
) : RetroInputSource {

    override suspend fun load(): RetroInput = withContext(Dispatchers.IO) {
        val people = personDao.getAllList()
        val ownerName = people.firstOrNull { it.id == PersonEntity.OWNER_ID || it.isOwner }?.name
        RetroInputMapper.map(
            userName = userPreferences.nomeUsuario.first().ifBlank { ownerName.orEmpty() },
            travels = travelDao.getAllList(),
            destinations = destinationDao.getAllList(),
            flights = flightDao.getAllList(),
            airlines = airlineDao.getAllList(),
            visits = utilizacaoDao.getAllList(),
            lounges = salaVipDao.getAllList(),
            programs = programDao.getAllList(),
            participants = participantDao.getAllList(),
            people = people,
            airportCity = { iata -> findAirportByIata(context, iata)?.city?.takeIf { it.isNotBlank() } }
        )
    }
}
