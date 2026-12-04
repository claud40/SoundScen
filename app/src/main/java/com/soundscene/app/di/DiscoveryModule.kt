package com.soundscene.app.di

import com.soundscene.app.data.discovery.ContentDiscoveryRepositoryImpl
import com.soundscene.app.domain.discovery.ContentDiscoveryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DiscoveryModule {

    @Binds
    @Singleton
    abstract fun bindContentDiscoveryRepository(
        impl: ContentDiscoveryRepositoryImpl
    ): ContentDiscoveryRepository
}
