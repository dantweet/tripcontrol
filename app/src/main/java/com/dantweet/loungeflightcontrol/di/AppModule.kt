package com.dantweet.loungeflightcontrol.di

import android.content.Context
import androidx.room.Room
import com.dantweet.loungeflightcontrol.BuildConfig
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
import com.dantweet.loungeflightcontrol.data.local.db.AppDatabase
import com.dantweet.loungeflightcontrol.data.local.db.ALL_MIGRATIONS
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DB_NAME)
            .addMigrations(*ALL_MIGRATIONS)
            .apply {
                // Destructive fallback only in dev builds. In release, a missing migration
                // must crash on startup instead of silently wiping all user data —
                // this app is offline-first and Room is the single source of truth.
                if (BuildConfig.DEBUG) fallbackToDestructiveMigration()
            }
            .build()

    @Provides
    fun provideCardDao(db: AppDatabase): CardDao = db.cardDao()

    @Provides
    fun provideProgramDao(db: AppDatabase): ProgramDao = db.programDao()

    @Provides
    fun provideBeneficioDao(db: AppDatabase): BeneficioDao = db.beneficioDao()

    @Provides
    fun provideSalaVipDao(db: AppDatabase): SalaVipDao = db.salaVipDao()

    @Provides
    fun provideUtilizacaoDao(db: AppDatabase): UtilizacaoDao = db.utilizacaoDao()

    @Provides
    fun provideAirlineDao(db: AppDatabase): AirlineDao = db.airlineDao()

    @Provides
    fun provideFlightDao(db: AppDatabase): FlightDao = db.flightDao()

    @Provides
    fun provideTravelDao(db: AppDatabase): TravelDao = db.travelDao()

    @Provides
    fun provideTravelOtherTransportDao(db: AppDatabase): TravelOtherTransportDao = db.travelOtherTransportDao()

    @Provides
    fun provideTravelLodgingDao(db: AppDatabase): TravelLodgingDao = db.travelLodgingDao()

    @Provides
    fun provideTravelCarRentalDao(db: AppDatabase): TravelCarRentalDao = db.travelCarRentalDao()

    @Provides
    fun provideAutocompleteDao(db: AppDatabase): AutocompleteDao = db.autocompleteDao()

    @Provides
    fun provideTravelDestinationDao(db: AppDatabase): TravelDestinationDao = db.travelDestinationDao()

    @Provides
    fun provideCityDao(db: AppDatabase): CityDao = db.cityDao()

    @Provides
    fun provideTripParticipantDao(db: AppDatabase): TripParticipantDao = db.tripParticipantDao()

    @Provides
    fun provideExpenseDao(db: AppDatabase): ExpenseDao = db.expenseDao()

    @Provides
    fun provideExpenseShareDao(db: AppDatabase): ExpenseShareDao = db.expenseShareDao()

    @Provides
    fun provideSettlementDao(db: AppDatabase): SettlementDao = db.settlementDao()

    @Provides
    fun provideExpenseClosureDao(db: AppDatabase): ExpenseClosureDao = db.expenseClosureDao()

    @Provides
    fun provideTravelGuideDao(db: AppDatabase): TravelGuideDao = db.travelGuideDao()

    @Provides
    fun providePersonDao(db: AppDatabase): PersonDao = db.personDao()
}
