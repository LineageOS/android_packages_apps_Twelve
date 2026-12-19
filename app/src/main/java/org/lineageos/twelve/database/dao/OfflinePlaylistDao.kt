/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.database.dao

import android.net.Uri
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import org.lineageos.twelve.database.entities.OfflinePlaylistAudio

@Dao
interface OfflinePlaylistDao {
    /**
     * Add a playlist to the offline playlists.
     */
    @Query(
        """
            INSERT OR IGNORE
            INTO OfflinePlaylist (playlist_uri)
            VALUES (:playlistUri)
        """
    )
    suspend fun insert(playlistUri: Uri)

    /**
     * Remove a playlist and its audios from the offline playlists.
     */
    @Transaction
    suspend fun delete(playlistUri: Uri) {
        deleteAudios(playlistUri)
        deletePlaylist(playlistUri)
    }

    /**
     * Check whether this playlist is available offline.
     */
    @Query(
        """
            SELECT COUNT(*) > 0
            FROM OfflinePlaylist
            WHERE playlist_uri = :playlistUri
        """
    )
    suspend fun contains(playlistUri: Uri): Boolean

    /**
     * Check whether this playlist is available offline, as a flow.
     */
    @Query(
        """
            SELECT COUNT(*) > 0
            FROM OfflinePlaylist
            WHERE playlist_uri = :playlistUri
        """
    )
    fun containsFlow(playlistUri: Uri): Flow<Boolean>

    /**
     * Get the audios of an offline playlist.
     */
    @Query(
        """
            SELECT audio_uri
            FROM OfflinePlaylistAudio
            WHERE playlist_uri = :playlistUri
        """
    )
    suspend fun getAudioUris(playlistUri: Uri): List<Uri>

    /**
     * Get the audios of an offline playlist, as a flow.
     */
    @Query(
        """
            SELECT audio_uri
            FROM OfflinePlaylistAudio
            WHERE playlist_uri = :playlistUri
        """
    )
    fun getAudioUrisFlow(playlistUri: Uri): Flow<List<Uri>>

    /**
     * Replace the audios of an offline playlist.
     */
    @Transaction
    suspend fun setAudioUris(playlistUri: Uri, audioUris: List<Uri>) {
        deleteAudios(playlistUri)
        insertAudios(
            audioUris.distinct().map { OfflinePlaylistAudio(playlistUri, it) }
        )
    }

    /**
     * Check whether this audio belongs to any offline playlist.
     */
    @Query(
        """
            SELECT COUNT(*) > 0
            FROM OfflinePlaylistAudio
            WHERE audio_uri = :audioUri
        """
    )
    suspend fun isInAnyPlaylist(audioUri: Uri): Boolean

    @Query("DELETE FROM OfflinePlaylist WHERE playlist_uri = :playlistUri")
    suspend fun deletePlaylist(playlistUri: Uri)

    @Query("DELETE FROM OfflinePlaylistAudio WHERE playlist_uri = :playlistUri")
    suspend fun deleteAudios(playlistUri: Uri)

    @Insert
    suspend fun insertAudios(audios: List<OfflinePlaylistAudio>)
}
