package com.soundscene.app.di

import com.soundscene.app.data.download.DownloadIntegrationManagerImpl
import com.soundscene.app.data.download.VidMateDownloadProvider
import com.soundscene.app.domain.download.DownloadIntegrationManager
import com.soundscene.app.domain.download.DownloadPlatformProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DownloadModule {

    @Binds
    @IntoSet
    abstract fun bindVidMateProvider(impl: VidMateDownloadProvider): DownloadPlatformProvider

    @Binds
    @Singleton
    abstract fun bindDownloadIntegrationManager(
        impl: DownloadIntegrationManagerImpl
    ): DownloadIntegrationManager
}
