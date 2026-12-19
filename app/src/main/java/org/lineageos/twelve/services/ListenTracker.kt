/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.services

import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tells when the current media item has been listened to long enough to count as played.
 *
 * It follows the common scrobbling rule, used by Last.fm and ListenBrainz: an item longer than 30
 * seconds counts as played once it has been listened to for half of its duration or for 4
 * minutes, whichever comes first. Only the time actually spent playing counts, so seeking forward
 * doesn't make an item count as played.
 *
 * [onListened] is called at most once per playback of an item. An item played again, for example
 * when repeating it, can count again.
 *
 * @param player The player to follow, its callbacks are expected on the main thread
 * @param scope The scope used to wait until an item counts as played
 * @param onListened Called with the media ID of the item and the time at which its playback
 *   started, in milliseconds since the epoch
 */
class ListenTracker(
    private val player: Player,
    private val scope: CoroutineScope,
    private val onListened: (mediaId: String, startedAtMs: Long) -> Unit,
) : Player.Listener {
    // The item being tracked
    private var mediaId: String? = null
    private var startedAtMs = 0L
    private var hasBeenReported = false

    // Time spent playing the item before the current playback session
    private var listenedMs = 0L

    // When the current playback session started, as given by SystemClock.elapsedRealtime(),
    // which isn't affected by changes of the wall clock. Null while not playing.
    private var playingSinceMs: Long? = null

    // Reports the item once it counts as played, only exists while playing
    private var reportJob: Job? = null

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        pauseTracking()

        mediaId = mediaItem?.mediaId
        startedAtMs = System.currentTimeMillis()
        hasBeenReported = false
        listenedMs = 0L

        if (player.isPlaying) {
            resumeTracking()
        }
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        when (isPlaying) {
            true -> resumeTracking()
            false -> pauseTracking()
        }
    }

    override fun onEvents(player: Player, events: Player.Events) {
        // The duration is often only known once the item has been prepared, try again then
        val durationMayHaveChanged = events.containsAny(
            Player.EVENT_TIMELINE_CHANGED,
            Player.EVENT_MEDIA_METADATA_CHANGED,
        )

        if (durationMayHaveChanged && playingSinceMs != null) {
            scheduleReport()
        }
    }

    private fun resumeTracking() {
        if (mediaId == null || hasBeenReported) {
            return
        }

        if (playingSinceMs == null) {
            playingSinceMs = SystemClock.elapsedRealtime()
        }

        scheduleReport()
    }

    private fun pauseTracking() {
        listenedMs = getListenedMs()
        playingSinceMs = null

        reportJob?.cancel()
        reportJob = null
    }

    private fun scheduleReport() {
        reportJob?.cancel()
        reportJob = null

        if (hasBeenReported) {
            return
        }

        val thresholdMs = getThresholdMs() ?: return
        val remainingMs = (thresholdMs - getListenedMs()).coerceAtLeast(0L)

        reportJob = scope.launch {
            delay(remainingMs)

            hasBeenReported = true
            mediaId?.let { onListened(it, startedAtMs) }
        }
    }

    /**
     * @return The time spent playing the current item so far
     */
    private fun getListenedMs() = listenedMs + (playingSinceMs?.let {
        SystemClock.elapsedRealtime() - it
    } ?: 0L)

    /**
     * @return How long the current item has to be listened to for it to count as played, or null
     *   if its duration isn't known yet or if it's too short to count
     */
    private fun getThresholdMs(): Long? {
        val durationMs = player.duration.takeIf { it != C.TIME_UNSET }
            ?: player.mediaMetadata.durationMs
            ?: return null

        if (durationMs <= MIN_DURATION_MS) {
            return null
        }

        return minOf(durationMs / 2, MAX_THRESHOLD_MS)
    }

    companion object {
        private const val MIN_DURATION_MS = 30_000L
        private const val MAX_THRESHOLD_MS = 240_000L
    }
}
