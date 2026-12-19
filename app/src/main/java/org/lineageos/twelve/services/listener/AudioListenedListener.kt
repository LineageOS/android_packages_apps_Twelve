/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.services.listener

import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.lineageos.twelve.repositories.MediaRepository
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Reports an item once per playback after half its duration or four minutes of listening.
 * Items lasting 30 seconds or less are ignored.
 */
class AudioListenedListener(
    private val repository: MediaRepository,
    private val scope: CoroutineScope,
) : PlaybackListener() {
    private var startedAtMs: Long? = null
    private var hasBeenReported = false

    private var listened = Duration.ZERO
    private var playingSince: TimeMark? = null
    private var reportJob: Job? = null

    override fun onEvents(player: Player, events: Player.Events) {
        if (!events.containsAny(
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_MEDIA_METADATA_CHANGED,
            )
        ) {
            return
        }

        if (!hasBeenReported) {
            reportJob?.cancel()
            reportJob = null
        }

        playingSince?.let {
            listened += it.elapsedNow()
        }
        playingSince = null

        if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            hasBeenReported = false
            listened = Duration.ZERO
            startedAtMs = null
        }

        if (hasBeenReported || !player.isPlaying) {
            return
        }

        val startedAt = startedAtMs ?: System.currentTimeMillis().also { startedAtMs = it }
        playingSince = TimeSource.Monotonic.markNow()

        val mediaId = player.currentMediaItem?.mediaId ?: return
        val duration =
            (player.duration.takeIf { it != C.TIME_UNSET } ?: player.mediaMetadata.durationMs
            ?: return).milliseconds

        if (duration <= 30.seconds) {
            return
        }

        val threshold = minOf(duration / 2, 4.minutes)
        val remaining = (threshold - listened).coerceAtLeast(Duration.ZERO)

        reportJob = scope.launch {
            delay(remaining)

            hasBeenReported = true
            playingSince = null
            repository.onAudioListened(mediaId.toUri(), startedAt)
        }
    }

    override fun close() {
        reportJob?.cancel()
        reportJob = null
    }
}
