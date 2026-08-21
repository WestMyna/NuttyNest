package com.nuttynest.storage.feature.tidy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.FileFeatureSummary
import com.nuttynest.storage.domain.model.AnalysisKind
import com.nuttynest.storage.domain.model.AnalysisSummary
import com.nuttynest.storage.domain.model.StorageSummary
import com.nuttynest.storage.domain.usecase.ObserveFileFeatureSummaryUseCase
import com.nuttynest.storage.domain.usecase.ObserveStorageSummaryUseCase
import com.nuttynest.storage.domain.usecase.ObserveAnalysisSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TidyUiState(
    val storage: StorageSummary = StorageSummary(0, 0, 0, 0, 0, emptyList()),
    val features: FileFeatureSummary = FileFeatureSummary(),
    val duplicateAnalysis: AnalysisSummary? = null,
    val similarAnalysis: AnalysisSummary? = null,
)

@HiltViewModel
class TidyViewModel @Inject constructor(
    observeStorageSummary: ObserveStorageSummaryUseCase,
    observeFileFeatureSummary: ObserveFileFeatureSummaryUseCase,
    observeAnalysisSummary: ObserveAnalysisSummaryUseCase,
) : ViewModel() {
    val uiState: StateFlow<TidyUiState> = combine(
        observeStorageSummary(),
        observeFileFeatureSummary(),
        observeAnalysisSummary(AnalysisKind.DUPLICATE_IMAGE),
        observeAnalysisSummary(AnalysisKind.SIMILAR_IMAGE),
    ) { storage, features, duplicate, similar ->
        TidyUiState(storage, features, duplicate, similar)
    }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TidyUiState(),
    )
}
