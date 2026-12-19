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
 * Database entity for a listen that hasn't been reported to the source of the audio yet.
 *
 * @param id The auto-generated ID, which also keeps the order in which the listens happened
 * @param audioUri The [Uri] of the audio
 * @param startedAtMs The time at which the playback of the audio started, in milliseconds since
 *   the epoch
 */
@Entity
data class PendingListen(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "audio_uri") val audioUri: Uri,
    @ColumnInfo(name = "started_at_ms") val startedAtMs: Long,
)
