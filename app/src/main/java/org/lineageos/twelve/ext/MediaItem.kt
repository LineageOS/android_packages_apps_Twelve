/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.ext

import android.content.Context
import android.net.Uri
import androidx.media3.common.HeartRating
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi

@androidx.annotation.OptIn(UnstableApi::class)
fun buildMediaItem(
    title: String?,
    mediaId: String,
    isPlayable: Boolean,
    isBrowsable: Boolean,
    mediaType: @MediaMetadata.MediaType Int?,
    album: String? = null,
    artist: String? = null,
    genre: String? = null,
    sourceUri: Uri? = null,
    mimeType: String? = null,
    artworkData: ByteArray? = null,
    artworkType: @MediaMetadata.PictureType Int? = null,
    artworkUri: Uri? = null,
    discNumber: Int? = null,
    trackNumber: Int? = null,
    durationMs: Long? = null,
    subtitle: String? = null,
    isFavorite: Boolean? = null,
    playlistId: String? = null,
): MediaItem {
    val metadata =
        MediaMetadata.Builder()
            .setAlbumTitle(album)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setArtist(artist)
            .setGenre(genre)
            .setIsBrowsable(isBrowsable)
            .setIsPlayable(isPlayable)
            .setArtworkData(artworkData, artworkType)
            .setArtworkUri(artworkUri)
            .setMediaType(mediaType)
            .setPlaylistId(playlistId)
            .setDiscNumber(discNumber)
            .setTrackNumber(trackNumber)
            .setDurationMs(durationMs)
            .setUserRating(
                isFavorite?.let { HeartRating(it) }
            )
            .build()

    return MediaItem.Builder()
        .setMediaId(mediaId)
        .setMediaMetadata(metadata)
        .setUri(sourceUri)
        // Lets the player find the downloaded copy of the audio, if any, even though the source
        // URI may change between sessions, for example when it contains an authentication token
        .setCustomCacheKey(mediaId)
        .setMimeType(mimeType)
        .build()
}

suspend fun MediaItem.toThumbnail(context: Context) = mediaMetadata.toThumbnail(context)
