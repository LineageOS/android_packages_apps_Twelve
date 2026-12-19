/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.repositories

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Requirements
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.lineageos.twelve.database.TwelveDatabase
import org.lineageos.twelve.ext.conflatedCallbackFlow
import org.lineageos.twelve.models.Audio
import org.lineageos.twelve.models.OfflinePlaylistStatus
import org.lineageos.twelve.services.AudioDownloadService

/**
 * Manages the playlists that are available offline.
 *
 * The audios of these playlists are downloaded, so that the player can play them without a
 * network connection and without buffering, and the downloads follow the changes of the
 * playlists: added audios are downloaded, and removed audios are deleted, unless another offline
 * playlist still contains them.
 *
 * A downloaded audio is identified by the [Uri] of the audio, which is also the cache key used
 * by the player to find it.
 */
@OptIn(UnstableApi::class)
class OfflinePlaylistsRepository(
    private val context: Context,
    private val downloadManager: DownloadManager,
    database: TwelveDatabase,
) {
    private val offlinePlaylistDao = database.getOfflinePlaylistDao()

    /**
     * Emits every time a download or the network state changes.
     */
    private val downloadChanges = conflatedCallbackFlow {
        val listener = object : DownloadManager.Listener {
            override fun onDownloadChanged(
                downloadManager: DownloadManager,
                download: Download,
                finalException: Exception?,
            ) {
                trySend(Unit)
            }

            override fun onDownloadRemoved(downloadManager: DownloadManager, download: Download) {
                trySend(Unit)
            }

            override fun onRequirementsStateChanged(
                downloadManager: DownloadManager,
                requirements: Requirements,
                notMetRequirements: Int,
            ) {
                trySend(Unit)
            }
        }

        downloadManager.addListener(listener)
        trySend(Unit)

        awaitClose {
            downloadManager.removeListener(listener)
        }
    }.flowOn(Dispatchers.Main)

    /**
     * Whether this playlist is available offline.
     */
    fun isAvailableOffline(playlistUri: Uri) = offlinePlaylistDao.containsFlow(playlistUri)

    /**
     * The download status of this playlist, or null if it isn't available offline.
     */
    fun offlineStatus(playlistUri: Uri) = combine(
        offlinePlaylistDao.containsFlow(playlistUri),
        offlinePlaylistDao.getAudioUrisFlow(playlistUri),
        downloadChanges,
    ) { isAvailableOffline, audioUris, _ ->
        when (isAvailableOffline) {
            true -> OfflinePlaylistStatus(
                downloadedCount = audioUris.count { isDownloaded(it) },
                totalCount = audioUris.size,
                isWaitingForNetwork = downloadManager.notMetRequirements != 0,
            )

            false -> null
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Make this playlist available offline, or stop doing so and delete its downloaded audios.
     *
     * @param playlistUri The [Uri] of the playlist
     * @param audios The current audios of the playlist
     * @param availableOffline Whether the playlist should be available offline
     */
    suspend fun setAvailableOffline(
        playlistUri: Uri,
        audios: List<Audio>,
        availableOffline: Boolean,
    ) {
        when (availableOffline) {
            true -> {
                offlinePlaylistDao.insert(playlistUri)
                syncPlaylist(playlistUri, audios)
            }

            false -> {
                val audioUris = offlinePlaylistDao.getAudioUris(playlistUri)
                offlinePlaylistDao.delete(playlistUri)
                removeUnusedDownloads(audioUris)
            }
        }
    }

    /**
     * Make the downloads of this playlist match its audios. Does nothing if the playlist isn't
     * available offline.
     *
     * @param playlistUri The [Uri] of the playlist
     * @param audios The current audios of the playlist
     */
    suspend fun syncPlaylist(playlistUri: Uri, audios: List<Audio>) {
        if (!offlinePlaylistDao.contains(playlistUri)) {
            return
        }

        // An audio without playback URI can't be played, so neither downloaded
        val downloadableAudios = audios.filter { it.playbackUri != null }
        val audioUris = downloadableAudios.map { it.uri }

        val previousAudioUris = offlinePlaylistDao.getAudioUris(playlistUri)
        offlinePlaylistDao.setAudioUris(playlistUri, audioUris)

        downloadableAudios
            .filterNot { isDownloadedOrPending(it.uri) }
            .forEach { download(it) }

        removeUnusedDownloads(previousAudioUris - audioUris.toSet())
    }

    private fun download(audio: Audio) {
        val audioId = audio.uri.toString()
        val playbackUri = audio.playbackUri ?: return

        val downloadRequest = DownloadRequest.Builder(audioId, playbackUri)
            .setCustomCacheKey(audioId)
            .build()

        DownloadService.sendAddDownload(
            context, AudioDownloadService::class.java, downloadRequest, false
        )
    }

    /**
     * Delete the downloads of the audios that don't belong to any offline playlist anymore.
     */
    private suspend fun removeUnusedDownloads(audioUris: Collection<Uri>) {
        audioUris
            .filterNot { offlinePlaylistDao.isInAnyPlaylist(it) }
            .forEach {
                DownloadService.sendRemoveDownload(
                    context, AudioDownloadService::class.java, it.toString(), false
                )
            }
    }

    private fun isDownloaded(audioUri: Uri) =
        downloadManager.downloadIndex.getDownload(audioUri.toString())?.state ==
                Download.STATE_COMPLETED

    private suspend fun isDownloadedOrPending(audioUri: Uri) = withContext(Dispatchers.IO) {
        downloadManager.downloadIndex.getDownload(audioUri.toString())?.state in setOf(
            Download.STATE_COMPLETED,
            Download.STATE_DOWNLOADING,
            Download.STATE_QUEUED,
            Download.STATE_RESTARTING,
            Download.STATE_STOPPED,
        )
    }
}
