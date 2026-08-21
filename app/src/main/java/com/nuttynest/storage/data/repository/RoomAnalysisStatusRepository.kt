package com.nuttynest.storage.data.repository

import com.nuttynest.storage.data.local.dao.AnalysisDao
import com.nuttynest.storage.domain.model.AnalysisKind
import com.nuttynest.storage.domain.model.AnalysisSummary
import com.nuttynest.storage.domain.repository.AnalysisStatusRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomAnalysisStatusRepository @Inject constructor(
    private val analysisDao: AnalysisDao,
) : AnalysisStatusRepository {
    override fun observe(kind: AnalysisKind): Flow<AnalysisSummary?> =
        analysisDao.observeRun(kind.name).map { run ->
            run?.let {
                AnalysisSummary(
                    kind = kind,
                    completedAtMillis = it.completedAtMillis,
                    sourceItemCount = it.sourceItemCount,
                    groupCount = it.groupCount,
                    reclaimableBytes = it.reclaimableBytes,
                )
            }
        }
}
