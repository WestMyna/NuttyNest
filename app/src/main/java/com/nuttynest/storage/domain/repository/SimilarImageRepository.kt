package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.AnalysisProgress
import com.nuttynest.storage.domain.model.SimilarGroup
import com.nuttynest.storage.domain.model.SimilarityLevel

interface SimilarImageRepository {
    suspend fun analyze(
        level: SimilarityLevel,
        onProgress: (AnalysisProgress) -> Unit = {},
    ): List<SimilarGroup>
}
