/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.services.listener

import androidx.media3.common.Player

abstract class PlaybackListener : Player.Listener, AutoCloseable {
    override fun close() {}
}
