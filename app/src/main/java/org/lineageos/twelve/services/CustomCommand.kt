/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.services

import android.content.res.Resources
import android.os.Bundle
import androidx.media3.common.Player
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import kotlinx.coroutines.guava.await
import org.lineageos.twelve.R
import org.lineageos.twelve.ext.Bundle
import org.lineageos.twelve.ext.next
import org.lineageos.twelve.ext.typedRepeatMode
import org.lineageos.twelve.models.RepeatMode

enum class CustomCommand {
    /**
     * Toggles audio offload mode.
     *
     * Arguments:
     * - [CustomCommand.ARG_VALUE] ([Boolean]): Whether to enable or disable offload
     */
    TOGGLE_OFFLOAD,

    /**
     * Toggles skip silence.
     *
     * Arguments:
     * - [CustomCommand.ARG_VALUE] ([Boolean]): Whether to enable or disable skip silence
     */
    TOGGLE_SKIP_SILENCE,

    /**
     * Get the audio session ID.
     *
     * Response:
     * - [CustomCommand.RSP_VALUE] ([Int]): The audio session ID
     */
    GET_AUDIO_SESSION_ID,

    /**
     * Toggle shuffle mode.
     *
     * Arguments:
     * - [CustomCommand.ARG_VALUE] ([Boolean]): Whether to enable or disable shuffle mode
     */
    TOGGLE_SHUFFLE {
        override fun buildCommandButton(
            player: Player,
            resources: Resources,
        ) = player.shuffleModeEnabled.let { shuffleModeEnabled ->
            val (icon, titleStringResId) = when (shuffleModeEnabled) {
                true -> CommandButton.ICON_SHUFFLE_ON to R.string.shuffle_on
                false -> CommandButton.ICON_SHUFFLE_OFF to R.string.shuffle_off
            }

            CommandButton.Builder(icon)
                .setSlots(CommandButton.SLOT_OVERFLOW)
                .setDisplayName(resources.getString(titleStringResId))
                .setSessionCommand(
                    SessionCommand(
                        name,
                        Bundle {
                            putBoolean(ARG_VALUE, !shuffleModeEnabled)
                        },
                    )
                )
                .build()
        }
    },

    /**
     * Toggle repeat mode.
     *
     * Arguments:
     * - [CustomCommand.ARG_VALUE] ([String]): The repeat mode
     */
    TOGGLE_REPEAT {
        override fun buildCommandButton(
            player: Player,
            resources: Resources,
        ) = player.typedRepeatMode.let { repeatMode ->
            val (icon, titleStringResId) = when (repeatMode) {
                RepeatMode.NONE -> CommandButton.ICON_REPEAT_OFF to R.string.repeat_off
                RepeatMode.ALL -> CommandButton.ICON_REPEAT_ALL to R.string.repeat_all
                RepeatMode.ONE -> CommandButton.ICON_REPEAT_ONE to R.string.repeat_one
            }

            CommandButton.Builder(icon)
                .setSlots(CommandButton.SLOT_OVERFLOW)
                .setDisplayName(resources.getString(titleStringResId))
                .setSessionCommand(
                    SessionCommand(
                        name,
                        Bundle {
                            putString(ARG_VALUE, repeatMode.next().name)
                        },
                    )
                )
                .build()
        }
    };

    val sessionCommand = SessionCommand(name, Bundle.EMPTY)

    open fun buildCommandButton(player: Player, resources: Resources): CommandButton? = null

    companion object {
        const val ARG_VALUE = "value"
        const val RSP_VALUE = "value"

        fun fromCustomAction(
            customAction: String
        ) = entries.firstOrNull { it.name == customAction }

        suspend fun MediaController.sendCustomCommand(
            customCommand: CustomCommand,
            extras: Bundle
        ) = sendCustomCommand(customCommand.sessionCommand, extras).await()
    }
}
