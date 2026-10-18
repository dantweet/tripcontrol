package com.dantweet.loungeflightcontrol.data.update

import android.content.Context
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Wraps Google Play's official In-App Update API (Flexible flow only — never
 * blocks or forces an update). Checking runs off the main flow; the actual
 * download/install UI is launched from Compose via [manager] plus an
 * ActivityResultLauncher, mirroring the Drive consent pattern already used
 * for cloud backup (see SettingsScreen's consentLauncher).
 */
@Singleton
class InAppUpdateChecker @Inject constructor(
    @ApplicationContext context: Context
) {
    val manager: AppUpdateManager = AppUpdateManagerFactory.create(context)

    /** Returns update info when a flexible update is available, otherwise null. Never throws. */
    suspend fun checkForUpdate(): AppUpdateInfo? = suspendCancellableCoroutine { cont ->
        runCatching {
            manager.appUpdateInfo
                .addOnSuccessListener { info ->
                    val available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                        info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                    if (cont.isActive) cont.resume(if (available) info else null)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }

    /** Registers a listener fired once a flexible update has finished downloading. */
    fun addInstallListener(onDownloaded: () -> Unit): InstallStateUpdatedListener {
        val listener = InstallStateUpdatedListener { state ->
            if (state.installStatus() == InstallStatus.DOWNLOADED) onDownloaded()
        }
        manager.registerListener(listener)
        return listener
    }

    fun removeInstallListener(listener: InstallStateUpdatedListener) {
        runCatching { manager.unregisterListener(listener) }
    }

    /** Applies the downloaded update (restarts the app). No-op if nothing is downloaded. */
    fun completeUpdate() {
        runCatching { manager.completeUpdate() }
    }
}
