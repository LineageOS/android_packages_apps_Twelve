/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.services.listener

import android.content.res.Resources
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import org.lineageos.twelve.services.CustomCommand

class MediaButtonPreferencesListener(
    private val resources: Resources,
    private val mediaSession: MediaSession,
) : PlaybackListener() {
    init {
        updatePreferences(mediaSession.player)
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.containsAny(
                Player.EVENT_REPEAT_MODE_CHANGED,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
            )
        ) {
            updatePreferences(player)
        }
    }

    private fun updatePreferences(player: Player) {
        mediaSession.setMediaButtonPreferences(CustomCommand.entries.mapNotNull {
            it.buildCommandButton(player, resources)
        })
    }
}
