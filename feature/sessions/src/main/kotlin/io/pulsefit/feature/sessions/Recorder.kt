package io.pulsefit.feature.sessions

/** Commands the persistent notification can send to the active session. */
enum class RecorderCommand { Pause, Resume, Stop }

/**
 * Port implemented by the running-session view model and consumed by the platform
 * (foreground service, notification actions). Keeping it here means the feature
 * module has no knowledge of Android services.
 */
interface Recorder {
    fun onLocation(latitude: Double, longitude: Double, altitude: Double?, accuracy: Float)
    fun togglePause()
    fun requestStop()
    fun elapsedLabel(): String
}

/** Holder that connects the platform service with the active recorder. */
interface RecorderHolder {
    fun attach(recorder: Recorder?)
    fun current(): Recorder?
}
