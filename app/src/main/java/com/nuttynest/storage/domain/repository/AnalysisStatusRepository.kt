package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.AnalysisKind
import com.nuttynest.storage.domain.model.AnalysisSummary
import kotlinx.coroutines.flow.Flow

interface AnalysisStatusRepository {
    fun observe(kind: AnalysisKind): Flow<AnalysisSummary?>
}
