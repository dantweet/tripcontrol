package com.dantweet.loungeflightcontrol.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.dantweet.loungeflightcontrol.data.local.dao.AirlineDao
import com.dantweet.loungeflightcontrol.data.local.dao.AutocompleteDao
import com.dantweet.loungeflightcontrol.data.local.dao.BeneficioDao
import com.dantweet.loungeflightcontrol.data.local.dao.CardDao
import com.dantweet.loungeflightcontrol.data.local.dao.CityDao
import com.dantweet.loungeflightcontrol.data.local.dao.ExpenseClosureDao
import com.dantweet.loungeflightcontrol.data.local.dao.ExpenseDao
import com.dantweet.loungeflightcontrol.data.local.dao.ExpenseShareDao
import com.dantweet.loungeflightcontrol.data.local.dao.FlightDao
import com.dantweet.loungeflightcontrol.data.local.dao.PersonDao
import com.dantweet.loungeflightcontrol.data.local.dao.ProgramDao
import com.dantweet.loungeflightcontrol.data.local.dao.SalaVipDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelCarRentalDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelDestinationDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelGuideDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelLodgingDao
import com.dantweet.loungeflightcontrol.data.local.dao.TravelOtherTransportDao
import com.dantweet.loungeflightcontrol.data.local.dao.TripParticipantDao
import com.dantweet.loungeflightcontrol.data.local.dao.SettlementDao
import com.dantweet.loungeflightcontrol.data.local.dao.UtilizacaoDao
import com.dantweet.loungeflightcontrol.data.local.entity.AirlineEntity
import com.dantweet.loungeflightcontrol.data.local.entity.AmenityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.AutocompleteEntryEntity
import com.dantweet.loungeflightcontrol.data.local.entity.BeneficioEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CardEntity
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseClosureEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ExpenseShareEntity
import com.dantweet.loungeflightcontrol.data.local.entity.FlightEntity
import com.dantweet.loungeflightcontrol.data.local.entity.PersonEntity
import com.dantweet.loungeflightcontrol.data.local.entity.ProgramEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SalaVipProgramaCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TravelCarRentalEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelDestinationEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelFlightCrossRef
import com.dantweet.loungeflightcontrol.data.local.entity.TravelGuideEntryEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelLodgingEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TravelOtherTransportEntity
import com.dantweet.loungeflightcontrol.data.local.entity.TripParticipantEntity
import com.dantweet.loungeflightcontrol.data.local.entity.SettlementEntity
import com.dantweet.loungeflightcontrol.data.local.entity.UtilizacaoEntity

@Database(
    entities = [
        CardEntity::class,
        ProgramEntity::class,
        BeneficioEntity::class,
        SalaVipEntity::class,
        SalaVipProgramaCrossRef::class,
        AmenityEntity::class,
        UtilizacaoEntity::class,
        AirlineEntity::class,
        FlightEntity::class,
        TravelEntity::class,
        TravelFlightCrossRef::class,
        TravelOtherTransportEntity::class,
        TravelLodgingEntity::class,
        TravelCarRentalEntity::class,
        AutocompleteEntryEntity::class,
        TravelDestinationEntity::class,
        CityEntity::class,
        TripParticipantEntity::class,
        ExpenseEntity::class,
        ExpenseShareEntity::class,
        SettlementEntity::class,
        ExpenseClosureEntity::class,
        TravelGuideEntryEntity::class,
        PersonEntity::class,
    ],
    version = 44,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao
    abstract fun programDao(): ProgramDao
    abstract fun beneficioDao(): BeneficioDao
    abstract fun salaVipDao(): SalaVipDao
    abstract fun utilizacaoDao(): UtilizacaoDao
    abstract fun airlineDao(): AirlineDao
    abstract fun flightDao(): FlightDao
    abstract fun travelDao(): TravelDao
    abstract fun travelOtherTransportDao(): TravelOtherTransportDao
    abstract fun travelLodgingDao(): TravelLodgingDao
    abstract fun travelCarRentalDao(): TravelCarRentalDao
    abstract fun autocompleteDao(): AutocompleteDao
    abstract fun travelDestinationDao(): TravelDestinationDao
    abstract fun cityDao(): CityDao
    abstract fun tripParticipantDao(): TripParticipantDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun expenseShareDao(): ExpenseShareDao
    abstract fun settlementDao(): SettlementDao
    abstract fun expenseClosureDao(): ExpenseClosureDao
    abstract fun travelGuideDao(): TravelGuideDao
    abstract fun personDao(): PersonDao

    companion object {
        const val DB_NAME = "salas_vip.db"

        // AJUSTE (Estatísticas para nerds — correção do Force Close): a anotação
        // @Database tem retenção CLASS (confirmado via bytecode), então
        // `entities.size` NUNCA pode ser lido por reflexão em runtime —
        // `getAnnotation(Database::class.java)` sempre retorna null e um `!!`
        // nela lança NullPointerException. Mantenha este número em sincronia
        // manual com o tamanho da lista `entities = [...]` acima.
        const val ENTITY_COUNT = 24
    }
}
