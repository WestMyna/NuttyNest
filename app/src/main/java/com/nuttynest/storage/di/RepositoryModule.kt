package com.nuttynest.storage.di

import com.nuttynest.storage.data.repository.DefaultFileIndexRepository
import com.nuttynest.storage.data.repository.DefaultApkRepository
import com.nuttynest.storage.data.repository.AndroidAppUsageRepository
import com.nuttynest.storage.data.repository.RoomCleanupRepository
import com.nuttynest.storage.data.repository.DefaultStorageStatsRepository
import com.nuttynest.storage.data.repository.WorkScanControlRepository
import com.nuttynest.storage.data.repository.DefaultHollowRepository
import com.nuttynest.storage.data.repository.DefaultFileOperationsRepository
import com.nuttynest.storage.data.repository.DefaultDuplicateAnalysisRepository
import com.nuttynest.storage.data.repository.DefaultSimilarImageRepository
import com.nuttynest.storage.data.repository.RoomAnalysisStatusRepository
import com.nuttynest.storage.data.repository.RoomInsightsRepository
import com.nuttynest.storage.data.repository.DefaultArchiveRepository
import com.nuttynest.storage.data.repository.DefaultSecretRepository
import com.nuttynest.storage.data.worker.WorkMaintenanceScheduler
import com.nuttynest.storage.data.settings.AppCompatLanguageRepository
import com.nuttynest.storage.data.settings.SettingsRepository
import com.nuttynest.storage.domain.repository.FileIndexRepository
import com.nuttynest.storage.domain.repository.ApkRepository
import com.nuttynest.storage.domain.repository.AppUsageRepository
import com.nuttynest.storage.domain.repository.CleanupRepository
import com.nuttynest.storage.domain.repository.ScanControlRepository
import com.nuttynest.storage.domain.repository.HollowRepository
import com.nuttynest.storage.domain.repository.FileOperationsRepository
import com.nuttynest.storage.domain.repository.DuplicateAnalysisRepository
import com.nuttynest.storage.domain.repository.SimilarImageRepository
import com.nuttynest.storage.domain.repository.AnalysisStatusRepository
import com.nuttynest.storage.domain.repository.MaintenanceScheduler
import com.nuttynest.storage.domain.repository.StorageStatsRepository
import com.nuttynest.storage.domain.repository.InsightsRepository
import com.nuttynest.storage.domain.repository.AppLanguageRepository
import com.nuttynest.storage.domain.repository.OnboardingRepository
import com.nuttynest.storage.domain.repository.ArchiveRepository
import com.nuttynest.storage.domain.repository.SecretRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindAnalysisStatusRepository(
        implementation: RoomAnalysisStatusRepository,
    ): AnalysisStatusRepository

    @Binds
    abstract fun bindSecretRepository(
        implementation: DefaultSecretRepository,
    ): SecretRepository

    @Binds
    abstract fun bindArchiveRepository(
        implementation: DefaultArchiveRepository,
    ): ArchiveRepository

    @Binds
    abstract fun bindInsightsRepository(
        implementation: RoomInsightsRepository,
    ): InsightsRepository

    @Binds
    abstract fun bindOnboardingRepository(
        implementation: SettingsRepository,
    ): OnboardingRepository

    @Binds
    abstract fun bindAppLanguageRepository(
        implementation: AppCompatLanguageRepository,
    ): AppLanguageRepository

    @Binds
    abstract fun bindCleanupRepository(
        implementation: RoomCleanupRepository,
    ): CleanupRepository

    @Binds
    abstract fun bindAppUsageRepository(
        implementation: AndroidAppUsageRepository,
    ): AppUsageRepository

    @Binds
    abstract fun bindApkRepository(
        implementation: DefaultApkRepository,
    ): ApkRepository

    @Binds
    abstract fun bindMaintenanceScheduler(
        implementation: WorkMaintenanceScheduler,
    ): MaintenanceScheduler

    @Binds
    abstract fun bindFileIndexRepository(
        implementation: DefaultFileIndexRepository,
    ): FileIndexRepository

    @Binds
    abstract fun bindStorageStatsRepository(
        implementation: DefaultStorageStatsRepository,
    ): StorageStatsRepository

    @Binds
    abstract fun bindScanControlRepository(
        implementation: WorkScanControlRepository,
    ): ScanControlRepository

    @Binds
    abstract fun bindHollowRepository(
        implementation: DefaultHollowRepository,
    ): HollowRepository

    @Binds
    abstract fun bindFileOperationsRepository(
        implementation: DefaultFileOperationsRepository,
    ): FileOperationsRepository

    @Binds
    abstract fun bindDuplicateAnalysisRepository(
        implementation: DefaultDuplicateAnalysisRepository,
    ): DuplicateAnalysisRepository

    @Binds
    abstract fun bindSimilarImageRepository(
        implementation: DefaultSimilarImageRepository,
    ): SimilarImageRepository
}
