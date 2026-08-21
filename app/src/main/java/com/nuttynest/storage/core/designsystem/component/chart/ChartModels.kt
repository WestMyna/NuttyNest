package com.nuttynest.storage.core.designsystem.component.chart

import androidx.compose.runtime.Immutable
import com.nuttynest.storage.core.designsystem.theme.CategoryKey

/** Storage chart presentation model shared by the ring, stacked bar and feature screens. */
@Immutable
data class StorageSegment(
    val category: CategoryKey,
    val bytes: Long,
    val count: Int = 0,
)
