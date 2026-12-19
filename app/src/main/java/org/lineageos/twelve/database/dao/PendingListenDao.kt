/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import org.lineageos.twelve.database.entities.PendingListen

@Dao
interface PendingListenDao {
    /**
     * Add a listen at the end of the queue.
     */
    @Insert
    suspend fun insert(pendingListen: PendingListen)

    /**
     * Get all the listens, oldest first.
     */
    @Query(
        """
            SELECT *
            FROM PendingListen
            ORDER BY id ASC
        """
    )
    suspend fun getAll(): List<PendingListen>

    /**
     * Remove a listen from the queue.
     */
    @Delete
    suspend fun delete(pendingListen: PendingListen)

    /**
     * Remove the listens whose playback started before the given time.
     */
    @Query(
        """
            DELETE
            FROM PendingListen
            WHERE started_at_ms < :timeMs
        """
    )
    suspend fun deleteStartedBefore(timeMs: Long)
}
