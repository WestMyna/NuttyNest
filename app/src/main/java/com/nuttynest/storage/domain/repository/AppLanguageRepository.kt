package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.AppLanguage
import kotlinx.coroutines.flow.StateFlow

interface AppLanguageRepository {
    val language: StateFlow<AppLanguage>

    fun refresh()

    fun setLanguage(language: AppLanguage)
}
