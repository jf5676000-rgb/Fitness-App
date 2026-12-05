package io.pulsefit.network

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.pulsefit.network.auth.AuthApi
import io.pulsefit.network.auth.AuthTokenStore
import io.pulsefit.network.storage.StorageApi
import javax.inject.Singleton

/** Hilt bindings for the network layer; the token store is provided by the app. */
@Module
@InstallIn(SingletonComponent::class)
object NetworkBindings {

    @Provides
    @Singleton
    fun provideAuthApi(config: SupabaseConfig, tokenStore: AuthTokenStore): AuthApi =
        AuthApi(config = config, tokenStore = tokenStore)

    @Provides
    @Singleton
    fun provideStorageApi(config: SupabaseConfig): StorageApi = StorageApi(config)
}
