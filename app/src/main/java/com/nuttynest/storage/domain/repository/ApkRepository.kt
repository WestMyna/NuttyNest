package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.ApkCatalog
import kotlinx.coroutines.flow.Flow

interface ApkRepository {
    fun observeCatalog(): Flow<ApkCatalog>
    suspend fun prepareInstaller(fileId: String): String?
}
