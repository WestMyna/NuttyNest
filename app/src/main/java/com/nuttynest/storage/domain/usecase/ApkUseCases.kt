package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.model.ApkCatalog
import com.nuttynest.storage.domain.repository.ApkRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveApkCatalogUseCase @Inject constructor(
    private val repository: ApkRepository,
) {
    operator fun invoke(): Flow<ApkCatalog> = repository.observeCatalog()
}

class PrepareApkInstallerUseCase @Inject constructor(
    private val repository: ApkRepository,
) {
    suspend operator fun invoke(fileId: String): String? = repository.prepareInstaller(fileId)
}
