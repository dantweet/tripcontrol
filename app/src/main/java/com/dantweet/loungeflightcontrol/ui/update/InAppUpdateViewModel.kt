package com.dantweet.loungeflightcontrol.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.update.InAppUpdateChecker
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.install.InstallStateUpdatedListener
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class InAppUpdateViewModel @Inject constructor(
    private val checker: InAppUpdateChecker
) : ViewModel() {

    val manager get() = checker.manager

    private val _updateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val updateInfo: StateFlow<AppUpdateInfo?> = _updateInfo.asStateFlow()

    private val _downloaded = MutableStateFlow(false)
    val downloaded: StateFlow<Boolean> = _downloaded.asStateFlow()

    private var listener: InstallStateUpdatedListener? = null

    init {
        // Non-blocking: the app finishes its normal startup/splash regardless
        // of how long this check takes or whether it fails.
        viewModelScope.launch {
            _updateInfo.value = checker.checkForUpdate()
        }
        listener = checker.addInstallListener { _downloaded.value = true }
    }

    fun dismiss() {
        _updateInfo.value = null
    }

    fun dismissReadyToInstall() {
        _downloaded.value = false
    }

    fun completeUpdate() {
        checker.completeUpdate()
    }

    override fun onCleared() {
        listener?.let { checker.removeInstallListener(it) }
        super.onCleared()
    }
}
