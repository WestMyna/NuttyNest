package com.nuttynest.storage.domain.repository

import com.nuttynest.storage.domain.model.AppUsageSnapshot

interface AppUsageRepository {
    suspend fun loadSnapshot(): AppUsageSnapshot
}
