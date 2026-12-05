package io.pulsefit.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import javax.inject.Qualifier
import javax.inject.Singleton

/** Named Ktor engine so tests can inject a MockEngine instead of real sockets. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class HttpEngine

@Module
@InstallIn(SingletonComponent::class)
object DispatcherModule {

    @Provides
    @Singleton
    @HttpEngine
    fun provideHttpEngine(): HttpClientEngine = OkHttp.create()
}
