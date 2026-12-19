/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.database.entities

import android.net.Uri
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

/**
 * Database entity for an audio of a playlist that is available offline, as of the last time the
 * playlist was synced.
 *
 * @param playlistUri The [Uri] of the playlist
 * @param audioUri The [Uri] of the audio
 */
@Entity(
    primaryKeys = ["playlist_uri", "audio_uri"],
    indices = [
        Index(value = ["audio_uri"]),
    ],
)
data class OfflinePlaylistAudio(
    @ColumnInfo(name = "playlist_uri") val playlistUri: Uri,
    @ColumnInfo(name = "audio_uri") val audioUri: Uri,
)
