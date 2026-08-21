package com.nuttynest.storage.feature.burrow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuttynest.storage.domain.model.FileOperationResult
import com.nuttynest.storage.domain.model.HollowItem
import com.nuttynest.storage.domain.usecase.ObserveHollowItemsUseCase
import com.nuttynest.storage.domain.usecase.PurgeHollowItemsUseCase
import com.nuttynest.storage.domain.usecase.RestoreHollowItemsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HollowEvent {
    data class Restored(val count: Int) : HollowEvent
    data class Purged(val count: Int) : HollowEvent
    data object Failed : HollowEvent
}

@HiltViewModel
class HollowViewModel @Inject constructor(
    observeItems: ObserveHollowItemsUseCase,
    private val restoreItems: RestoreHollowItemsUseCase,
    private val purgeItems: PurgeHollowItemsUseCase,
) : ViewModel() {
    val items: StateFlow<List<HollowItem>> = observeItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val eventsMutable = MutableSharedFlow<HollowEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<HollowEvent> = eventsMutable.asSharedFlow()

    fun restore(ids: Collection<String>) {
        viewModelScope.launch {
            when (val result = restoreItems(ids)) {
                is FileOperationResult.Completed -> eventsMutable.emit(HollowEvent.Restored(result.succeeded))
                else -> eventsMutable.emit(HollowEvent.Failed)
            }
        }
    }

    fun purge(ids: Collection<String>) {
        viewModelScope.launch {
            when (val result = purgeItems(ids)) {
                is FileOperationResult.Completed -> eventsMutable.emit(HollowEvent.Purged(result.succeeded))
                else -> eventsMutable.emit(HollowEvent.Failed)
            }
        }
    }

    fun purgeAll() {
        viewModelScope.launch {
            when (val result = purgeItems.all()) {
                is FileOperationResult.Completed -> eventsMutable.emit(HollowEvent.Purged(result.succeeded))
                else -> eventsMutable.emit(HollowEvent.Failed)
            }
        }
    }
}
