package io.pulsefit.network

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SupabaseUrl

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SupabaseAnonKey

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @SupabaseUrl
    fun provideUrl(): String = BuildConfig.SUPABASE_URL

    @Provides
    @SupabaseAnonKey
    fun provideAnonKey(): String = BuildConfig.SUPABASE_ANON_KEY

    @Provides
    @Singleton
    fun provideConfig(
        @SupabaseUrl url: String,
        @SupabaseAnonKey anonKey: String,
    ): SupabaseConfig = SupabaseConfig(url = url, anonKey = anonKey)
}
