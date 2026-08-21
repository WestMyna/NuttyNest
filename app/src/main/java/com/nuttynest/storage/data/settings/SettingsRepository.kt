package com.nuttynest.storage.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import com.nuttynest.storage.domain.repository.OnboardingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nutty_settings",
)

/**
 * 用户偏好。目前只有主题与减弱动效两项，扫描相关的偏好后面会加进来。
 */
@Singleton
class SettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : OnboardingRepository {
    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val fontScale = stringPreferencesKey("font_scale")
        val reduceMotion = booleanPreferencesKey("reduce_motion")
        val onboardingCompleted = booleanPreferencesKey("onboarding_completed")
    }

    val settings: Flow<UserSettings> = context.settingsDataStore.data
        // 读盘出错时退回默认值，不能让设置读取把整个首页拖崩
        .catch { cause -> if (cause is IOException) emit(emptyPreferences()) else throw cause }
        .map { prefs ->
            UserSettings(
                themeMode = ThemeMode.fromName(prefs[Keys.themeMode]),
                fontScale = AppFontScale.fromName(prefs[Keys.fontScale]),
                reduceMotion = prefs[Keys.reduceMotion] == true,
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.themeMode] = mode.name }
    }

    suspend fun setFontScale(scale: AppFontScale) {
        context.settingsDataStore.edit { it[Keys.fontScale] = scale.name }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.reduceMotion] = enabled }
    }

    override val onboardingCompleted: Flow<Boolean> = context.settingsDataStore.data
        .catch { cause -> if (cause is IOException) emit(emptyPreferences()) else throw cause }
        .map { preferences -> preferences[Keys.onboardingCompleted] == true }

    override suspend fun completeOnboarding() {
        context.settingsDataStore.edit { it[Keys.onboardingCompleted] = true }
    }
}
