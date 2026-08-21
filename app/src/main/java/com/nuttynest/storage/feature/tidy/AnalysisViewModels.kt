package com.nuttynest.storage.feature.tidy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.AnalysisProgress
import com.nuttynest.storage.domain.model.DuplicateGroup
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.SimilarGroup
import com.nuttynest.storage.domain.model.SimilarityLevel
import com.nuttynest.storage.domain.usecase.AnalyzeDuplicatesUseCase
import com.nuttynest.storage.domain.usecase.AnalyzeSimilarImagesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class DuplicateKind { IMAGE, VIDEO, FILE }

data class DuplicateAnalysisState(
    val kind: DuplicateKind = DuplicateKind.IMAGE,
    val loading: Boolean = true,
    val progress: AnalysisProgress = AnalysisProgress(0, 0),
    val groups: List<DuplicateGroup> = emptyList(),
    val failed: Boolean = false,
)

@HiltViewModel
class DuplicateAnalysisViewModel @Inject constructor(
    private val analyzeDuplicates: AnalyzeDuplicatesUseCase,
) : ViewModel() {
    private val stateMutable = MutableStateFlow(DuplicateAnalysisState())
    val state: StateFlow<DuplicateAnalysisState> = stateMutable.asStateFlow()
    private var analysisJob: Job? = null

    init { analyze(DuplicateKind.IMAGE) }

    fun analyze(kind: DuplicateKind, force: Boolean = false) {
        if (!force && stateMutable.value.kind == kind && !stateMutable.value.failed &&
            (!stateMutable.value.loading || stateMutable.value.groups.isNotEmpty())
        ) return
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            stateMutable.value = DuplicateAnalysisState(kind = kind, loading = true)
            runCatching {
                analyzeDuplicates(kind.categories) { progress ->
                    stateMutable.value = stateMutable.value.copy(progress = progress)
                }
            }.onSuccess { groups ->
                stateMutable.value = stateMutable.value.copy(loading = false, groups = groups, failed = false)
            }.onFailure { error ->
                if (error is CancellationException) throw error
                stateMutable.value = stateMutable.value.copy(loading = false, failed = true)
            }
        }
    }

    private val DuplicateKind.categories: Set<FileCategory>
        get() = when (this) {
            DuplicateKind.IMAGE -> setOf(FileCategory.IMAGE)
            DuplicateKind.VIDEO -> setOf(FileCategory.VIDEO)
            DuplicateKind.FILE -> FileCategory.entries.toSet() - FileCategory.IMAGE - FileCategory.VIDEO
        }
}

data class SimilarAnalysisState(
    val level: SimilarityLevel = SimilarityLevel.NORMAL,
    val loading: Boolean = true,
    val progress: AnalysisProgress = AnalysisProgress(0, 0),
    val groups: List<SimilarGroup> = emptyList(),
    val failed: Boolean = false,
)

@HiltViewModel
class SimilarAnalysisViewModel @Inject constructor(
    private val analyzeSimilarImages: AnalyzeSimilarImagesUseCase,
) : ViewModel() {
    private val stateMutable = MutableStateFlow(SimilarAnalysisState())
    val state: StateFlow<SimilarAnalysisState> = stateMutable.asStateFlow()
    private var analysisJob: Job? = null

    init { analyze(SimilarityLevel.NORMAL) }

    fun analyze(level: SimilarityLevel, force: Boolean = false) {
        if (!force && stateMutable.value.level == level && !stateMutable.value.failed &&
            (!stateMutable.value.loading || stateMutable.value.groups.isNotEmpty())
        ) return
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            stateMutable.value = SimilarAnalysisState(level = level, loading = true)
            runCatching {
                analyzeSimilarImages(level) { progress ->
                    stateMutable.value = stateMutable.value.copy(progress = progress)
                }
            }.onSuccess { groups ->
                stateMutable.value = stateMutable.value.copy(loading = false, groups = groups, failed = false)
            }.onFailure { error ->
                if (error is CancellationException) throw error
                stateMutable.value = stateMutable.value.copy(loading = false, failed = true)
            }
        }
    }
}
