package com.schoolhelp.app.feature.about.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schoolhelp.app.core.update.ChangelogEntry
import com.schoolhelp.app.core.update.UpdateChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.schoolhelp.app.core.update.Changelog

sealed interface UpdateCheckUiState {
    data object Idle : UpdateCheckUiState
    data object Checking : UpdateCheckUiState
    data object UpToDate : UpdateCheckUiState
    data object NoReleaseYet : UpdateCheckUiState
    data class UpdateAvailable(val latestVersion: String, val releaseUrl: String) : UpdateCheckUiState
    data class Error(val message: String) : UpdateCheckUiState
}

/**
 * 关于页 ViewModel——版本号由调用方（Compose 侧用 BuildConfig 或 packageInfo）传入，
 * 这个 ViewModel 本身不碰 Android Context，保持和项目其他 ViewModel 一致的轻量风格。
 */
class AboutViewModel(private val updateChecker: UpdateChecker) : ViewModel() {

    private val _updateCheckState = MutableStateFlow<UpdateCheckUiState>(UpdateCheckUiState.Idle)
    val updateCheckState: StateFlow<UpdateCheckUiState> = _updateCheckState.asStateFlow()

    val changelog: List<ChangelogEntry> = Changelog.entries

    fun checkForUpdate(currentVersion: String) {
        viewModelScope.launch {
            _updateCheckState.value = UpdateCheckUiState.Checking
            _updateCheckState.value = when (val result = updateChecker.checkForUpdate(currentVersion)) {
                is UpdateChecker.Result.UpdateAvailable ->
                    UpdateCheckUiState.UpdateAvailable(result.latestVersion, result.releaseUrl)
                UpdateChecker.Result.UpToDate -> UpdateCheckUiState.UpToDate
                UpdateChecker.Result.NoReleaseYet -> UpdateCheckUiState.NoReleaseYet
                is UpdateChecker.Result.Error -> UpdateCheckUiState.Error(result.message)
            }
        }
    }
}
