package com.nuttynest.storage.feature.burrow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.BuildConfig
import com.nuttynest.storage.capability.CapabilityFlags
import com.nuttynest.storage.capability.StorageAccessor
import com.nuttynest.storage.data.settings.SettingsRepository
import com.nuttynest.storage.data.settings.AppFontScale
import com.nuttynest.storage.data.settings.ThemeMode
import com.nuttynest.storage.data.settings.UserSettings
import com.nuttynest.storage.domain.model.AppLanguage
import com.nuttynest.storage.domain.usecase.ObserveAppLanguageUseCase
import com.nuttynest.storage.domain.usecase.ObserveHollowItemsUseCase
import com.nuttynest.storage.domain.usecase.RefreshAppLanguageUseCase
import com.nuttynest.storage.domain.usecase.SetAppLanguageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BurrowUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val fontScale: AppFontScale = AppFontScale.STANDARD,
    val reduceMotion: Boolean = false,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val hollowItemCount: Int = 0,
    val hollowBytes: Long = 0L,
    val versionName: String = BuildConfig.VERSION_NAME,
    val market: String = BuildConfig.FLAVOR,
    val capabilities: CapabilityFlags? = null,
)

/**
 * 骨架期的松鼠洞。目前只驱动自检面板：主题、语言、减弱动效、当前包的能力。
 * 正式的回收站、秘密树洞、趋势、设置落地后，这里会拆成各自的 ViewModel。
 */
@HiltViewModel
class BurrowViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val storageAccessor: StorageAccessor,
    observeAppLanguage: ObserveAppLanguageUseCase,
    observeHollowItems: ObserveHollowItemsUseCase,
    private val refreshAppLanguage: RefreshAppLanguageUseCase,
    private val setAppLanguage: SetAppLanguageUseCase,
) : ViewModel() {

    val uiState: StateFlow<BurrowUiState> = combine(
        settingsRepository.settings,
        observeAppLanguage(),
        observeHollowItems(),
    ) { settings, language, hollowItems ->
        settings.toUiState(
            language = language,
            hollowItemCount = hollowItems.size,
            hollowBytes = hollowItems.sumOf { it.sizeBytes },
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSettings().toUiState(),
        )

    private fun UserSettings.toUiState(
        language: AppLanguage = AppLanguage.SYSTEM,
        hollowItemCount: Int = 0,
        hollowBytes: Long = 0L,
    ) = BurrowUiState(
        themeMode = themeMode,
        fontScale = fontScale,
        reduceMotion = reduceMotion,
        language = language,
        hollowItemCount = hollowItemCount,
        hollowBytes = hollowBytes,
        market = BuildConfig.FLAVOR,
        // 权限可能在设置页被改，每次读实时值而不是缓存
        capabilities = storageAccessor.capabilities,
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setFontScale(scale: AppFontScale) {
        viewModelScope.launch { settingsRepository.setFontScale(scale) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setReduceMotion(enabled) }
    }

    fun refreshLanguage() = refreshAppLanguage()

    fun setLanguage(language: AppLanguage) = setAppLanguage(language)
}
