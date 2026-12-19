/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.services

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Scheduler
import org.lineageos.twelve.R
import org.lineageos.twelve.TwelveApplication

/**
 * Downloads the audios of the playlists that are available offline, in the background.
 */
@OptIn(UnstableApi::class)
class AudioDownloadService : DownloadService(
    FOREGROUND_NOTIFICATION_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    NOTIFICATION_CHANNEL_ID,
    R.string.downloads_notification_channel_name,
    0,
) {
    private val notificationHelper by lazy {
        DownloadNotificationHelper(this, NOTIFICATION_CHANNEL_ID)
    }

    override fun getDownloadManager() = (application as TwelveApplication).downloadManager

    // Without a scheduler, the pending downloads resume the next time this service is started
    override fun getScheduler(): Scheduler? = null

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int,
    ) = notificationHelper.buildProgressNotification(
        this,
        R.drawable.ic_notification_small_icon,
        null,
        null,
        downloads,
        notMetRequirements,
    )

    companion object {
        private const val FOREGROUND_NOTIFICATION_ID = 2
        private const val NOTIFICATION_CHANNEL_ID = "downloads"
    }
}
