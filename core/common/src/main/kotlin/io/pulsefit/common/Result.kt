package io.pulsefit.common

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/**
 * Screens consume a single UI state object that always carries its load status,
 * so loading / empty / error / permission states are part of the contract rather
 * than an afterthought.
 */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Ready<T>(val data: T) : LoadState<T>
    data class Empty(val reason: EmptyReason = EmptyReason.NoData) : LoadState<Nothing>
    data class Error(val kind: ErrorKind, val retryable: Boolean = true) : LoadState<Nothing>
}

enum class EmptyReason { NoData, NoSessions, NoResults, NotConnected }

enum class ErrorKind {
    Network,
    HealthConnectUnavailable,
    HealthConnectPermissionDenied,
    LocationPermissionDenied,
    NotificationPermissionDenied,
    Unknown,
}

/** Android-free result type with a domain error. */
sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>
    data class Failure(val error: DomainError) : Outcome<Nothing>
}

data class DomainError(val kind: ErrorKind, val message: String? = null, val cause: Throwable? = null)

fun <T> Result<T>.toOutcome(): Outcome<T> = fold(
    onSuccess = { Outcome.Success(it) },
    onFailure = { Outcome.Failure(DomainError(ErrorKind.Unknown, it.message, it)) },
)

fun <T> Flow<T>.asLoadState(onEmpty: T.() -> Boolean = { false }): Flow<LoadState<T>> =
    map<T, LoadState<T>> { if (it.onEmpty()) LoadState.Empty() else LoadState.Ready(it) }
        .onStart { emit(LoadState.Loading) }
        .catch { emit(LoadState.Error(ErrorKind.Unknown)) }
