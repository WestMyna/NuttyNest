package com.nuttynest.storage

import android.app.Application
import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.video.VideoFrameDecoder
import com.nuttynest.storage.core.media.ApkIconFetcher
import com.nuttynest.storage.core.media.ApkIconKeyer
import com.nuttynest.storage.domain.usecase.ScheduleMaintenanceUseCase
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class NuttyNestApp : Application(), Configuration.Provider, SingletonImageLoader.Factory {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var scheduleMaintenance: ScheduleMaintenanceUseCase

    override fun onCreate() {
        super.onCreate()
        scheduleMaintenance()
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    /**
     * 所有文件列表共用一条媒体管线：图片走原图采样、视频抽取首帧、APK 按需解析真实图标。
     * Coil 负责尺寸采样和内存缓存，列表层不自行启动解码任务。
     */
    override fun newImageLoader(context: Context): ImageLoader = ImageLoader.Builder(context)
        .components {
            add(ApkIconKeyer())
            add(ApkIconFetcher.Factory(context))
            add(VideoFrameDecoder.Factory())
        }
        .build()
}
