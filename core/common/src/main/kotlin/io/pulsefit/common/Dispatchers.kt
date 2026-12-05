package io.pulsefit.common

import javax.inject.Qualifier

/** Injected dispatchers so view-model tests stay deterministic (no real IO). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class MainDispatcher
