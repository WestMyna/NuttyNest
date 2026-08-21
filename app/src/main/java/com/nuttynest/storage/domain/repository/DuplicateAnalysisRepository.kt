package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.AnalysisProgress
import com.nuttynest.storage.domain.model.DuplicateGroup
import com.nuttynest.storage.domain.model.FileCategory

interface DuplicateAnalysisRepository {
    suspend fun analyze(
        categories: Set<FileCategory>,
        onProgress: (AnalysisProgress) -> Unit = {},
    ): List<DuplicateGroup>
}
