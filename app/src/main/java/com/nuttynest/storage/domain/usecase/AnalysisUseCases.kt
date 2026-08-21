package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.model.AnalysisProgress
import com.nuttynest.storage.domain.model.AnalysisKind
import com.nuttynest.storage.domain.model.DuplicateGroup
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.SimilarGroup
import com.nuttynest.storage.domain.model.SimilarityLevel
import com.nuttynest.storage.domain.repository.DuplicateAnalysisRepository
import com.nuttynest.storage.domain.repository.AnalysisStatusRepository
import com.nuttynest.storage.domain.repository.SimilarImageRepository
import javax.inject.Inject

class AnalyzeDuplicatesUseCase @Inject constructor(
    private val repository: DuplicateAnalysisRepository,
) {
    suspend operator fun invoke(
        categories: Set<FileCategory>,
        onProgress: (AnalysisProgress) -> Unit,
    ): List<DuplicateGroup> = repository.analyze(categories, onProgress)
}

class AnalyzeSimilarImagesUseCase @Inject constructor(
    private val repository: SimilarImageRepository,
) {
    suspend operator fun invoke(
        level: SimilarityLevel,
        onProgress: (AnalysisProgress) -> Unit,
    ): List<SimilarGroup> = repository.analyze(level, onProgress)
}

class ObserveAnalysisSummaryUseCase @Inject constructor(
    private val repository: AnalysisStatusRepository,
) {
    operator fun invoke(kind: AnalysisKind) = repository.observe(kind)
}
