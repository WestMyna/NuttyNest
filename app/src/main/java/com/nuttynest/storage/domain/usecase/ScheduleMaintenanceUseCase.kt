package com.nuttynest.storage.domain.usecase

import com.nuttynest.storage.domain.repository.MaintenanceScheduler
import javax.inject.Inject

class ScheduleMaintenanceUseCase @Inject constructor(
    private val scheduler: MaintenanceScheduler,
) {
    operator fun invoke() = scheduler.scheduleDailyMaintenance()
}
