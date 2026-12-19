/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve

import android.app.Application
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.scheduler.Requirements
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.google.android.material.color.DynamicColors
import kotlinx.coroutines.MainScope
import org.lineageos.twelve.database.TwelveDatabase
import org.lineageos.twelve.repositories.ListensRepository
import org.lineageos.twelve.repositories.MediaRepository
import org.lineageos.twelve.repositories.OfflinePlaylistsRepository
import org.lineageos.twelve.repositories.OutputConfigurationRepository
import org.lineageos.twelve.repositories.ProvidersRepository
import org.lineageos.twelve.repositories.ResumptionPlaylistRepository
import org.lineageos.twelve.ui.coil.ThumbnailMapper
import java.io.File
import java.util.concurrent.Executors

@androidx.annotation.OptIn(UnstableApi::class)
class TwelveApplication : Application(), SingletonImageLoader.Factory {
    private val coroutineScope = MainScope()
    private val database by lazy { TwelveDatabase.get(applicationContext) }
    val providersRepository by lazy {
        ProvidersRepository(applicationContext, coroutineScope, database)
    }
    val mediaRepository by lazy {
        MediaRepository(applicationContext, coroutineScope, providersRepository, database)
    }
    val resumptionPlaylistRepository by lazy { ResumptionPlaylistRepository(database) }
    val listensRepository by lazy { ListensRepository(mediaRepository, database) }
    val outputConfigurationRepository by lazy { OutputConfigurationRepository() }

    private val media3DatabaseProvider by lazy { StandaloneDatabaseProvider(applicationContext) }

    /**
     * The downloaded audios, see [OfflinePlaylistsRepository].
     */
    val downloadCache by lazy {
        SimpleCache(
            File(filesDir, "downloads"),
            NoOpCacheEvictor(),
            media3DatabaseProvider,
        )
    }

    val downloadManager by lazy {
        DownloadManager(
            applicationContext,
            media3DatabaseProvider,
            downloadCache,
            DefaultHttpDataSource.Factory(),
            Executors.newFixedThreadPool(MAX_PARALLEL_DOWNLOADS),
        ).apply {
            maxParallelDownloads = MAX_PARALLEL_DOWNLOADS

            // Only download on unmetered networks, usually Wi-Fi
            requirements = Requirements(Requirements.NETWORK_UNMETERED)
        }
    }

    val offlinePlaylistsRepository by lazy {
        OfflinePlaylistsRepository(applicationContext, downloadManager, database)
    }

    override fun onCreate() {
        super.onCreate()

        // Observe dynamic colors changes
        DynamicColors.applyToActivitiesIfAvailable(this)
    }

    override fun newImageLoader(context: PlatformContext) = ImageLoader.Builder(this)
        .components {
            add(ThumbnailMapper)
        }
        .build()

    companion object {
        private const val MAX_PARALLEL_DOWNLOADS = 3
    }
}
