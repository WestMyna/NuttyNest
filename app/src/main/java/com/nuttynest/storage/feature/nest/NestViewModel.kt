package com.nuttynest.storage.feature.nest

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.core.designsystem.component.chart.StorageSegment
import com.nuttynest.storage.capability.StorageAccessor
import com.nuttynest.storage.core.designsystem.theme.CategoryKey
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.AnalysisKind
import com.nuttynest.storage.domain.model.AnalysisSummary
import com.nuttynest.storage.domain.model.FileFeatureSummary
import com.nuttynest.storage.domain.model.ScanSession
import com.nuttynest.storage.domain.model.StorageSummary
import com.nuttynest.storage.domain.usecase.ObserveFileFeatureSummaryUseCase
import com.nuttynest.storage.domain.usecase.ObserveLatestScanUseCase
import com.nuttynest.storage.domain.usecase.ObserveStorageSummaryUseCase
import com.nuttynest.storage.domain.usecase.ObserveAnalysisSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@Immutable
data class CategoryStat(
    val category: CategoryKey,
    val bytes: Long,
    val count: Int,
    val drillable: Boolean,
    val unreachable: Boolean = false,
)

@Immutable
data class NestUiState(
    val storage: StorageSummary = EMPTY_STORAGE,
    val features: FileFeatureSummary = FileFeatureSummary(),
    val latestScan: ScanSession? = null,
    val categories: List<CategoryStat> = emptyList(),
    val segments: List<StorageSegment> = emptyList(),
    val storageAccessGranted: Boolean = false,
    val duplicateAnalysis: AnalysisSummary? = null,
    val similarAnalysis: AnalysisSummary? = null,
) {
    val hasIndex: Boolean get() = storage.indexedBytes > 0L
}

@HiltViewModel
class NestViewModel @Inject constructor(
    observeStorageSummary: ObserveStorageSummaryUseCase,
    observeFileFeatureSummary: ObserveFileFeatureSummaryUseCase,
    observeLatestScan: ObserveLatestScanUseCase,
    observeAnalysisSummary: ObserveAnalysisSummaryUseCase,
    private val storageAccessor: StorageAccessor,
) : ViewModel() {

    private val storageAccessGranted = MutableStateFlow(storageAccessor.hasExtendedAccess)
    private val analysisState = combine(
        observeAnalysisSummary(AnalysisKind.DUPLICATE_IMAGE),
        observeAnalysisSummary(AnalysisKind.SIMILAR_IMAGE),
    ) { duplicate, similar -> duplicate to similar }

    val uiState: StateFlow<NestUiState> = combine(
        observeStorageSummary(),
        observeFileFeatureSummary(),
        observeLatestScan(),
        storageAccessGranted,
        analysisState,
    ) { storage, features, scan, accessGranted, analysis ->
        val categories = storage.toCategoryStats()
        NestUiState(
            storage = storage,
            features = features,
            latestScan = scan,
            categories = categories,
            segments = categories.map { StorageSegment(it.category, it.bytes, it.count) },
            storageAccessGranted = accessGranted,
            duplicateAnalysis = analysis.first,
            similarAnalysis = analysis.second,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NestUiState(),
    )

    fun refreshStorageAccess() {
        storageAccessGranted.value = storageAccessor.hasExtendedAccess
    }
}

private fun StorageSummary.toCategoryStats(): List<CategoryStat> = buildList {
    categories.forEach { total ->
        add(
            CategoryStat(
                category = total.category.toCategoryKey(),
                bytes = total.bytes,
                count = total.itemCount,
                drillable = true,
            ),
        )
    }
    if (unreachableBytes > 0L) {
        add(
            CategoryStat(
                category = CategoryKey.OTHER,
                bytes = unreachableBytes,
                count = 0,
                drillable = false,
                unreachable = true,
            ),
        )
    }
}

private fun FileCategory.toCategoryKey(): CategoryKey = when (this) {
    FileCategory.IMAGE -> CategoryKey.IMAGE
    FileCategory.VIDEO -> CategoryKey.VIDEO
    FileCategory.AUDIO -> CategoryKey.AUDIO
    FileCategory.DOCUMENT -> CategoryKey.DOC
    FileCategory.APK -> CategoryKey.APK
    FileCategory.ARCHIVE -> CategoryKey.ARCHIVE
    FileCategory.APP -> CategoryKey.APP
    FileCategory.OTHER -> CategoryKey.OTHER
}

private val EMPTY_STORAGE = StorageSummary(
    totalBytes = 0,
    usedBytes = 0,
    availableBytes = 0,
    indexedBytes = 0,
    unreachableBytes = 0,
    categories = emptyList(),
)
