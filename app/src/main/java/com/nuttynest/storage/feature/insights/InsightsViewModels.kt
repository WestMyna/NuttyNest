package com.nuttynest.storage.feature.insights

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.FileCategory
import com.nuttynest.storage.domain.model.IndexedFile
import com.nuttynest.storage.domain.model.ArchiveInspection
import com.nuttynest.storage.domain.model.ArchiveExtractionProgress
import com.nuttynest.storage.domain.model.ArchiveCompression
import com.nuttynest.storage.domain.model.ArchiveFormat
import com.nuttynest.storage.domain.model.ArchivePackingProgress
import com.nuttynest.storage.domain.model.FileOperationFailure
import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.model.StorageSnapshot
import com.nuttynest.storage.domain.model.StorageSummary
import com.nuttynest.storage.domain.model.SuggestionAction
import com.nuttynest.storage.domain.usecase.BuildStorageSuggestionsUseCase
import com.nuttynest.storage.domain.usecase.InspectArchiveUseCase
import com.nuttynest.storage.domain.usecase.ExtractArchiveUseCase
import com.nuttynest.storage.domain.usecase.PackArchiveUseCase
import com.nuttynest.storage.domain.usecase.ObserveApkCatalogUseCase
import com.nuttynest.storage.domain.usecase.ObserveCategoryFilesUseCase
import com.nuttynest.storage.domain.usecase.ObserveDownloadCandidatesUseCase
import com.nuttynest.storage.domain.usecase.ObserveEmptyDirectoriesUseCase
import com.nuttynest.storage.domain.usecase.ObserveEmptyFilesUseCase
import com.nuttynest.storage.domain.usecase.ObserveFileFeatureSummaryUseCase
import com.nuttynest.storage.domain.usecase.ObserveStorageSnapshotsUseCase
import com.nuttynest.storage.domain.usecase.ObserveStorageSummaryUseCase
import com.nuttynest.storage.domain.usecase.ObserveSuggestionStatsUseCase
import com.nuttynest.storage.domain.usecase.RecordSuggestionActionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PickKind(val detailScreen: String) {
    APK("P-10"),
    OLD_DOWNLOADS("P-15"),
    EMPTY_ITEMS("P-14"),
    BIG_FILES("P-05"),
}

@Immutable
data class PickCandidate(
    val kind: PickKind,
    val count: Int,
    val bytes: Long,
    val safety: Double,
    val score: Double,
    val fileIds: List<String>,
) {
    val canCleanDirectly: Boolean get() = safety >= 0.5 && fileIds.isNotEmpty()
}

sealed interface PicksUiState {
    data object Loading : PicksUiState
    data class Ready(val candidates: List<PickCandidate>) : PicksUiState
    data object Error : PicksUiState
}

@HiltViewModel
class PicksViewModel @Inject constructor(
    observeFeatures: ObserveFileFeatureSummaryUseCase,
    observeApks: ObserveApkCatalogUseCase,
    observeDownloads: ObserveDownloadCandidatesUseCase,
    observeEmptyFiles: ObserveEmptyFilesUseCase,
    observeEmptyDirectories: ObserveEmptyDirectoriesUseCase,
    observeStats: ObserveSuggestionStatsUseCase,
    buildSuggestions: BuildStorageSuggestionsUseCase,
    private val recordAction: RecordSuggestionActionUseCase,
) : ViewModel() {
    private val shownTypes = mutableSetOf<String>()

    private val sourceData = combine(
        observeFeatures(),
        observeApks(),
        observeDownloads(),
        observeEmptyFiles(),
        observeEmptyDirectories(),
    ) { features, apks, downloads, emptyFiles, emptyDirectories ->
        SourceData(features, apks.items, downloads, emptyFiles + emptyDirectories)
    }

    val state: StateFlow<PicksUiState> = combine(sourceData, observeStats()) { source, stats ->
        buildSuggestions(
            source.features,
            source.apks,
            source.downloads,
            source.emptyItems,
            stats,
        ).map { suggestion ->
            PickCandidate(
                kind = PickKind.valueOf(suggestion.type.name),
                count = suggestion.count,
                bytes = suggestion.bytes,
                safety = suggestion.safety,
                score = suggestion.score,
                fileIds = suggestion.fileIds,
            )
        }
    }.map<List<PickCandidate>, PicksUiState>(PicksUiState::Ready)
        .onEach { state ->
            if (state is PicksUiState.Ready) {
                val newTypes = state.candidates.map { it.kind.name }.filter(shownTypes::add)
                newTypes.forEach { type ->
                    viewModelScope.launch { recordAction(type, SuggestionAction.SHOWN) }
                }
            }
        }
        .catch { emit(PicksUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PicksUiState.Loading)

    fun ignore(kind: PickKind) {
        viewModelScope.launch { recordAction(kind.name, SuggestionAction.IGNORED) }
    }

    fun accepted(kind: PickKind) {
        viewModelScope.launch { recordAction(kind.name, SuggestionAction.ACCEPTED) }
    }

    private data class SourceData(
        val features: com.nuttynest.storage.domain.model.FileFeatureSummary,
        val apks: List<com.nuttynest.storage.domain.model.ApkArchive>,
        val downloads: List<IndexedFile>,
        val emptyItems: List<IndexedFile>,
    )
}

@Immutable
data class TrendUiState(
    val snapshots: List<StorageSnapshot> = emptyList(),
)

@HiltViewModel
class TrendViewModel @Inject constructor(
    observeSnapshots: ObserveStorageSnapshotsUseCase,
    observeSummary: ObserveStorageSummaryUseCase,
) : ViewModel() {
    val state: StateFlow<TrendUiState> = combine(
        observeSnapshots(365),
        observeSummary(),
    ) { snapshots, summary ->
        val today = LocalDate.now().toEpochDay()
        val current = summary.toSnapshot(today)
        TrendUiState(
            (snapshots.filterNot { it.epochDay == today } + current).sortedBy(StorageSnapshot::epochDay),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrendUiState())

    private fun StorageSummary.toSnapshot(epochDay: Long) = StorageSnapshot(
        epochDay = epochDay,
        totalBytes = totalBytes,
        usedBytes = usedBytes,
        categoryBytes = categories.associate { it.category to it.bytes },
        capturedAtMillis = System.currentTimeMillis(),
    )
}

sealed interface ArchiveUiState {
    data object Loading : ArchiveUiState
    data class Ready(val rows: List<ArchiveRow>) : ArchiveUiState
    data object Error : ArchiveUiState
}

@Immutable
data class ArchiveRow(
    val file: IndexedFile,
    val inspection: ArchiveInspection? = null,
)

sealed interface ArchiveExtractionUiState {
    data object Idle : ArchiveExtractionUiState
    data class Running(val progress: ArchiveExtractionProgress) : ArchiveExtractionUiState
    data class Completed(val count: Int) : ArchiveExtractionUiState
    data class Failed(val reason: FileOperationFailure) : ArchiveExtractionUiState
}

sealed interface ArchivePackingUiState {
    data object Idle : ArchivePackingUiState
    data class Running(val progress: ArchivePackingProgress) : ArchivePackingUiState
    data class Completed(val count: Int) : ArchivePackingUiState
    data class Failed(val reason: FileOperationFailure) : ArchivePackingUiState
}

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class ArchiveViewModel @Inject constructor(
    observeCategoryFiles: ObserveCategoryFilesUseCase,
    inspectArchive: InspectArchiveUseCase,
    private val extractArchive: ExtractArchiveUseCase,
    private val packArchive: PackArchiveUseCase,
) : ViewModel() {
    private val mutableExtraction = MutableStateFlow<ArchiveExtractionUiState>(ArchiveExtractionUiState.Idle)
    val extraction: StateFlow<ArchiveExtractionUiState> = mutableExtraction
    private var extractionJob: Job? = null
    private val mutablePacking = MutableStateFlow<ArchivePackingUiState>(ArchivePackingUiState.Idle)
    val packing: StateFlow<ArchivePackingUiState> = mutablePacking
    private var packingJob: Job? = null

    val state = observeCategoryFiles(FileCategory.ARCHIVE)
        .flatMapLatest { files ->
            flow<ArchiveUiState> {
                var rows = files.map(::ArchiveRow)
                emit(ArchiveUiState.Ready(rows))
                files.forEach { file ->
                    val inspection = inspectArchive(file.id)
                    rows = rows.map { row ->
                        if (row.file.id == file.id) row.copy(inspection = inspection) else row
                    }
                    emit(ArchiveUiState.Ready(rows))
                }
            }
        }
        .catch { emit(ArchiveUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArchiveUiState.Loading)

    fun extract(fileId: String, password: String? = null) {
        if (extractionJob?.isActive == true) return
        extractionJob = viewModelScope.launch {
            val passwordChars = password?.toCharArray()
            mutableExtraction.value = ArchiveExtractionUiState.Running(
                ArchiveExtractionProgress("", 0, 0, 0, 0),
            )
            try {
                mutableExtraction.value = when (val result = extractArchive(fileId, passwordChars) { progress ->
                    mutableExtraction.value = ArchiveExtractionUiState.Running(progress)
                }) {
                    is FileOperationResult.Completed -> ArchiveExtractionUiState.Completed(result.succeeded)
                    is FileOperationResult.NeedsConfirmation -> ArchiveExtractionUiState.Failed(FileOperationFailure.PERMISSION_REQUIRED)
                    is FileOperationResult.Rejected -> ArchiveExtractionUiState.Failed(result.reason)
                }
            } finally {
                passwordChars?.fill('\u0000')
            }
        }
    }

    fun cancelExtraction() {
        extractionJob?.cancel()
        extractionJob = null
        mutableExtraction.value = ArchiveExtractionUiState.Idle
    }

    fun dismissExtractionFeedback() {
        if (mutableExtraction.value !is ArchiveExtractionUiState.Running) {
            mutableExtraction.value = ArchiveExtractionUiState.Idle
        }
    }

    fun pack(
        sourceUris: List<String>,
        destinationUri: String,
        format: ArchiveFormat,
        compression: ArchiveCompression,
        password: String?,
    ) {
        if (packingJob?.isActive == true) return
        packingJob = viewModelScope.launch {
            val passwordChars = password?.takeIf(String::isNotEmpty)?.toCharArray()
            mutablePacking.value = ArchivePackingUiState.Running(
                ArchivePackingProgress("", 0, sourceUris.size, 0L, 0L),
            )
            try {
                mutablePacking.value = when (
                    val result = packArchive(
                        sourceUris,
                        destinationUri,
                        format,
                        compression,
                        passwordChars,
                    ) { progress -> mutablePacking.value = ArchivePackingUiState.Running(progress) }
                ) {
                    is FileOperationResult.Completed -> ArchivePackingUiState.Completed(result.succeeded)
                    is FileOperationResult.NeedsConfirmation -> ArchivePackingUiState.Failed(FileOperationFailure.PERMISSION_REQUIRED)
                    is FileOperationResult.Rejected -> ArchivePackingUiState.Failed(result.reason)
                }
            } finally {
                passwordChars?.fill('\u0000')
            }
        }
    }

    fun cancelPacking() {
        packingJob?.cancel()
        packingJob = null
        mutablePacking.value = ArchivePackingUiState.Idle
    }

    fun dismissPackingFeedback() {
        if (mutablePacking.value !is ArchivePackingUiState.Running) {
            mutablePacking.value = ArchivePackingUiState.Idle
        }
    }
}
