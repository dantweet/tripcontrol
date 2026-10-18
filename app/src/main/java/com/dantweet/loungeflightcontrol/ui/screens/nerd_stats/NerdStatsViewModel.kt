package com.dantweet.loungeflightcontrol.ui.screens.nerd_stats

import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.BuildConfig
import com.dantweet.loungeflightcontrol.data.repository.AppDiagnosticsRepository
import com.dantweet.loungeflightcontrol.data.repository.CityRepository
import com.dantweet.loungeflightcontrol.data.repository.SalaVipRepository
import com.dantweet.loungeflightcontrol.domain.util.airportsCatalogCount
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Tela "Estatísticas para nerds" — exclusivamente fatos técnicos sobre o
 * próprio app/infraestrutura local (ver [AppDiagnosticsRepository]). Nunca
 * lê [com.dantweet.loungeflightcontrol.data.local.dao.TravelDao]/FlightDao/
 * ExpenseDao/etc. — dados pessoais do usuário pertencem ao Perfil do
 * Viajante, não a esta tela (ver prompt desta ajuste, seção 4.1).
 */
data class NerdStatsUiState(
    val loaded: Boolean = false,
    val versionName: String = "",
    val versionCode: Int = 0,
    val minSdk: Int = 0,
    val targetSdk: Int = 0,
    val schemaVersion: Int = 0,
    val declaredEntityCount: Int = 0,
    val realTableCount: Int = 0,
    val databaseSizeBytes: Long = 0L,
    val appStorageBytes: Long = 0L,
    val definedMigrationsCount: Int = 0,
    val backupFormatVersion: Int = 0,
    val lastCloudBackupAtMillis: Long = 0L,
    val airportsCount: Int = 0,
    val citiesCount: Int = 0,
    val standardLoungesCount: Int = 0,
    val androidRelease: String = "",
    val androidApiLevel: Int = 0,
    val deviceManufacturer: String = "",
    val deviceModel: String = ""
)

@HiltViewModel
class NerdStatsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val diagnosticsRepository: AppDiagnosticsRepository,
    private val cityRepository: CityRepository,
    private val salaVipRepository: SalaVipRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NerdStatsUiState())
    val uiState: StateFlow<NerdStatsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val diagnostics = diagnosticsRepository.get()
            _uiState.value = NerdStatsUiState(
                loaded = true,
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                minSdk = diagnostics.minSdk,
                targetSdk = diagnostics.targetSdk,
                schemaVersion = diagnostics.schemaVersion,
                declaredEntityCount = diagnostics.declaredEntityCount,
                realTableCount = diagnostics.realTableCount,
                databaseSizeBytes = diagnostics.databaseSizeBytes,
                appStorageBytes = diagnostics.appStorageBytes,
                definedMigrationsCount = diagnostics.definedMigrationsCount,
                backupFormatVersion = diagnostics.backupFormatVersion,
                lastCloudBackupAtMillis = diagnostics.lastCloudBackupAtMillis,
                airportsCount = airportsCatalogCount(context),
                citiesCount = cityRepository.count(),
                standardLoungesCount = salaVipRepository.countStandard(),
                androidRelease = Build.VERSION.RELEASE.orEmpty(),
                androidApiLevel = Build.VERSION.SDK_INT,
                deviceManufacturer = Build.MANUFACTURER.orEmpty(),
                deviceModel = Build.MODEL.orEmpty()
            )
        }
    }
}
