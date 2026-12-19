/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.services.listener

import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi

@UnstableApi
class AudioEffectSessionListener(
    private val context: Context,
) : PlaybackListener() {
    private var audioSessionId: Int? = null

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.contains(Player.EVENT_AUDIO_SESSION_ID)) {
            audioSessionId = player.audioSessionId
            sendSessionIntent(
                AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION,
                player.audioSessionId
            )
        }
    }

    override fun close() {
        audioSessionId?.let {
            sendSessionIntent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION, it)
        }
    }

    private fun sendSessionIntent(action: String, audioSessionId: Int) {
        context.sendBroadcast(Intent(action).apply {
            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
            putExtra(AudioEffect.EXTRA_AUDIO_SESSION, audioSessionId)
            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
        })
    }
}
