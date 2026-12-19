/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.repositories

import android.net.Uri
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.lineageos.twelve.database.TwelveDatabase
import org.lineageos.twelve.database.entities.PendingListen
import org.lineageos.twelve.models.Error
import org.lineageos.twelve.models.Result
import kotlin.time.Duration.Companion.days

/**
 * Reports the listens to the sources of the audios, even when the device is offline.
 *
 * Every listen is first saved in the database, then reported, and only removed from the database
 * once it has been reported. A listen that can't be reported yet stays in the database, and is
 * reported later, with the time at which it really happened, the next time [reportPendingListens]
 * is called.
 */
class ListensRepository(
    private val mediaRepository: MediaRepository,
    database: TwelveDatabase,
) {
    private val pendingListenDao = database.getPendingListenDao()

    // Prevents the same listen from being reported twice by concurrent calls
    private val reportMutex = Mutex()

    /**
     * Report a listen, now if possible, or else later.
     *
     * @param audioUri The [Uri] of the audio
     * @param startedAtMs The time at which the playback of the audio started, in milliseconds
     *   since the epoch
     */
    suspend fun onAudioListened(audioUri: Uri, startedAtMs: Long) {
        pendingListenDao.insert(
            PendingListen(audioUri = audioUri, startedAtMs = startedAtMs)
        )

        reportPendingListens()
    }

    /**
     * Report the listens waiting in the database, oldest first.
     */
    suspend fun reportPendingListens() = reportMutex.withLock {
        // A listen that couldn't be reported for that long most likely never will be, for example
        // because its source has been removed
        pendingListenDao.deleteStartedBefore(
            System.currentTimeMillis() - MAX_PENDING_TIME.inWholeMilliseconds
        )

        for (pendingListen in pendingListenDao.getAll()) {
            val result = mediaRepository.onAudioListened(
                pendingListen.audioUri,
                pendingListen.startedAtMs,
            )

            when (result) {
                is Result.Success -> pendingListenDao.delete(pendingListen)

                is Result.Failure -> when (result.error) {
                    // The source can't be reached, the device is most likely offline: keep this
                    // listen and the following ones for the next call
                    Error.IO -> return@withLock

                    // Keep this listen for the next call, the source may for example not be
                    // loaded yet when the app starts
                    else -> continue
                }
            }
        }
    }

    companion object {
        private val MAX_PENDING_TIME = 30.days
    }
}
