package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.model.HollowItem
import com.nuttynest.storage.domain.repository.HollowRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveHollowItemsUseCase @Inject constructor(
    private val repository: HollowRepository,
) {
    operator fun invoke(): Flow<List<HollowItem>> = repository.observeItems()
}

class MoveToHollowUseCase @Inject constructor(
    private val repository: HollowRepository,
) {
    suspend operator fun invoke(ids: Collection<String>, sourceFeature: String): FileOperationResult =
        repository.moveToHollow(ids, sourceFeature)
}

class ResolveHollowConfirmationUseCase @Inject constructor(
    private val repository: HollowRepository,
) {
    suspend operator fun invoke(operationId: String, approved: Boolean): FileOperationResult =
        repository.resolveConfirmation(operationId, approved)
}

class RestoreHollowItemsUseCase @Inject constructor(
    private val repository: HollowRepository,
) {
    suspend operator fun invoke(ids: Collection<String>): FileOperationResult = repository.restore(ids)
}

class PurgeHollowItemsUseCase @Inject constructor(
    private val repository: HollowRepository,
) {
    suspend operator fun invoke(ids: Collection<String>): FileOperationResult = repository.purge(ids)
    suspend fun all(): FileOperationResult = repository.purgeAll()
}
