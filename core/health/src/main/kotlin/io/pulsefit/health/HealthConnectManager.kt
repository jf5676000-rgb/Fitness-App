package io.pulsefit.health

import android.content.Context
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.PermissionController
import dagger.hilt.android.qualifiers.ApplicationContext
import io.pulsefit.domain.repository.HealthAvailability
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thin adapter that feature modules may depend on directly (they do not depend on
 * the data module). The data module builds its HealthRepository on top of this.
 */
@Singleton
class HealthConnectManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val source = HealthConnectDataSource(context)

    val availability: HealthAvailability
        get() = when (source.availability) {
            Availability.Available -> HealthAvailability.Available
            Availability.UpdateRequired -> HealthAvailability.UpdateRequired
            Availability.NotInstalled -> HealthAvailability.NotInstalled
        }

    val permissions: Set<String> get() = HealthConnectDataSource.PERMISSIONS

    /** Contract used by the onboarding to request read permissions. */
    fun permissionContract(): ActivityResultContract<Set<String>, Set<String>> =
        PermissionController.createRequestPermissionResultContract()

    suspend fun grantedPermissions(): Set<String> = source.grantedPermissions()

    suspend fun hasAllPermissions(): Boolean = source.hasAllPermissions()
}
