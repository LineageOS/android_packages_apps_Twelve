/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.database.entities

import android.net.Uri
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Database entity for a playlist that is available offline.
 *
 * @param playlistUri The [Uri] of the playlist
 */
@Entity
data class OfflinePlaylist(
    @PrimaryKey @ColumnInfo(name = "playlist_uri") val playlistUri: Uri,
)
