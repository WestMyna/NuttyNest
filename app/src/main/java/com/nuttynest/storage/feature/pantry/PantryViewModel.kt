package com.nuttynest.storage.feature.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.StorageSummary
import com.nuttynest.storage.domain.usecase.ObserveStorageSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class PantryViewModel @Inject constructor(
    observeStorageSummary: ObserveStorageSummaryUseCase,
) : ViewModel() {
    val storage: StateFlow<StorageSummary> = observeStorageSummary()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StorageSummary(0, 0, 0, 0, 0, emptyList()),
        )
}
