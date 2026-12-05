package io.pulsefit.domain.tracking

import java.util.UUID

/**
 * Persistence port for the running session snapshot (implemented on top of
 * DataStore in the app module). Kept in the domain so the tracking state machine,
 * the app service and the feature screen all share one contract.
 */
interface TrackerSnapshotStore {
    suspend fun save(snapshot: TrackerSnapshot)
    suspend fun load(): TrackerSnapshot?
    suspend fun clear()
}

/** Session ids are UUIDs so they are collision-free across devices before sync. */
interface SessionIdProvider {
    fun newId(): String
}

class UuidSessionIdProvider : SessionIdProvider {
    override fun newId(): String = UUID.randomUUID().toString()
}
