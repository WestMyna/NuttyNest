package com.nuttynest.storage.data.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.nuttynest.storage.domain.model.AppLanguage
import com.nuttynest.storage.domain.repository.AppLanguageRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** AndroidX 负责跨版本持久化；仓库只维护供界面观察的当前选择。 */
@Singleton
class AppCompatLanguageRepository @Inject constructor() : AppLanguageRepository {
    private val mutableLanguage = MutableStateFlow(readCurrentLanguage())

    override val language: StateFlow<AppLanguage> = mutableLanguage.asStateFlow()

    override fun refresh() {
        mutableLanguage.value = readCurrentLanguage()
    }

    override fun setLanguage(language: AppLanguage) {
        if (language == readCurrentLanguage()) return
        mutableLanguage.value = language
        AppCompatDelegate.setApplicationLocales(
            when (language) {
                AppLanguage.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
                AppLanguage.ZH_CN -> LocaleListCompat.forLanguageTags("zh-CN")
                AppLanguage.EN -> LocaleListCompat.forLanguageTags("en")
            },
        )
    }

    private fun readCurrentLanguage(): AppLanguage {
        val tags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        return when {
            tags.isEmpty() -> AppLanguage.SYSTEM
            tags.startsWith("zh", ignoreCase = true) -> AppLanguage.ZH_CN
            tags.startsWith("en", ignoreCase = true) -> AppLanguage.EN
            else -> AppLanguage.SYSTEM
        }
    }
}
