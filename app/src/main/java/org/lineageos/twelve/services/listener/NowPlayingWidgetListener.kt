/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.services.listener

import android.content.Context
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.lineageos.twelve.ui.widgets.NowPlayingAppWidgetProvider

class NowPlayingWidgetListener(
    private val context: Context,
    private val scope: CoroutineScope,
) : PlaybackListener() {
    override fun onEvents(player: Player, events: Player.Events) {
        if (events.containsAny(
                Player.EVENT_MEDIA_METADATA_CHANGED,
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
            )
        ) {
            scope.launch {
                NowPlayingAppWidgetProvider.update(context)
            }
        }
    }
}
