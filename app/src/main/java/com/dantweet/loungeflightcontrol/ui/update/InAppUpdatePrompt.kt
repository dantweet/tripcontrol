package com.dantweet.loungeflightcontrol.ui.update

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dantweet.loungeflightcontrol.R
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType

/**
 * Non-blocking "new version available" prompt using Google Play's official
 * In-App Update API (Flexible flow). Added as a sibling overlay to the main
 * navigation graph — it never gates or delays app startup/splash, and "Depois"
 * always leaves the app fully usable.
 */
@Composable
fun InAppUpdatePrompt(viewModel: InAppUpdateViewModel = hiltViewModel()) {
    val updateInfo by viewModel.updateInfo.collectAsStateWithLifecycle()
    val downloaded by viewModel.downloaded.collectAsStateWithLifecycle()

    val updateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { /* Cancelling the Play update sheet is a no-op: no crash, flexible flow simply doesn't start. */ }

    val info = updateInfo
    if (info != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismiss() },
            title = { Text(stringResource(R.string.update_available_title)) },
            text = { Text(stringResource(R.string.update_available_message)) },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        viewModel.manager.startUpdateFlowForResult(
                            info,
                            updateLauncher,
                            AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
                        )
                    }
                    viewModel.dismiss()
                }) { Text(stringResource(R.string.update_now)) }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismiss() }) {
                    Text(stringResource(R.string.update_later))
                }
            }
        )
    }

    if (downloaded) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissReadyToInstall() },
            title = { Text(stringResource(R.string.update_ready_title)) },
            text = { Text(stringResource(R.string.update_ready_message)) },
            confirmButton = {
                TextButton(onClick = { viewModel.completeUpdate() }) {
                    Text(stringResource(R.string.update_restart))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissReadyToInstall() }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
