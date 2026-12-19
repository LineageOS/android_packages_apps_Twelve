/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.models

/**
 * The download status of a playlist that is available offline.
 *
 * @param downloadedCount The number of audios of the playlist that are downloaded
 * @param totalCount The number of audios of the playlist
 * @param isWaitingForNetwork Whether the downloads are waiting for a suitable network
 */
data class OfflinePlaylistStatus(
    val downloadedCount: Int,
    val totalCount: Int,
    val isWaitingForNetwork: Boolean,
) {
    val isComplete = downloadedCount == totalCount
}
