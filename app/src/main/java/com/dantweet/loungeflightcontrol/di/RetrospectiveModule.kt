package com.dantweet.loungeflightcontrol.di

import com.dantweet.loungeflightcontrol.data.retrospective.RoomRetroInputSource
import com.dantweet.loungeflightcontrol.domain.retrospective.RetroInputSource
import com.dantweet.loungeflightcontrol.domain.retrospective.RetrospectiveRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** AJUSTE (Retrospectiva do ano): liga a calculadora do pacote de design ao Room. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RetrospectiveModule {

    @Binds
    abstract fun bindInputSource(impl: RoomRetroInputSource): RetroInputSource

    companion object {
        @Provides
        @Singleton
        fun provideRepository(source: RetroInputSource): RetrospectiveRepository = RetrospectiveRepository(source)
    }
}
