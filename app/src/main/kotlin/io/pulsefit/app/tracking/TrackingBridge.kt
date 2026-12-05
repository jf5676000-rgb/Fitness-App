package io.pulsefit.app.tracking

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.pulsefit.feature.sessions.Recorder
import io.pulsefit.feature.sessions.RecorderCommand
import io.pulsefit.feature.sessions.RecorderHolder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single process-wide holder that lets the foreground service talk to the view
 * model that owns the tracker. Using a holder (instead of a bound service) keeps
 * the recording resilient: if the activity dies, the service keeps draining GPS
 * fixes into the persisted snapshot.
 */
@Singleton
class TrackingBridge @Inject constructor(
    @ApplicationContext private val context: Context,
) : RecorderHolder {

    @Volatile
    private var recorder: Recorder? = null

    override fun attach(recorder: Recorder?) {
        this.recorder = recorder
    }

    override fun current(): Recorder? = recorder

    fun startService() = WorkoutTrackingService.start(context)

    fun stopService() = WorkoutTrackingService.stop(context)

    fun dispatch(command: RecorderCommand) {
        when (command) {
            RecorderCommand.Pause, RecorderCommand.Resume -> recorder?.togglePause()
            RecorderCommand.Stop -> recorder?.requestStop()
        }
    }
}
