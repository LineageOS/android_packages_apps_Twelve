/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.services.listener

import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.lineageos.twelve.repositories.ResumptionPlaylistRepository

class ResumptionPlaylistListener(
    private val repository: ResumptionPlaylistRepository,
    private val scope: CoroutineScope,
) : PlaybackListener() {
    override fun onEvents(player: Player, events: Player.Events) {
        if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            scope.launch {
                repository.onPlaybackPositionChanged(
                    player.currentMediaItemIndex,
                    player.currentPosition,
                )
            }
        }
    }
}
