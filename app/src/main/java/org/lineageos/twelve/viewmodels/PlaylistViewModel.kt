/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.viewmodels

import android.app.Application
import android.net.Uri
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import org.lineageos.twelve.TwelveApplication
import org.lineageos.twelve.models.FlowResult
import org.lineageos.twelve.models.FlowResult.Companion.asFlowResult
import org.lineageos.twelve.models.FlowResult.Companion.foldLatest
import org.lineageos.twelve.models.FlowResult.Companion.getOrNull
import org.lineageos.twelve.models.Playlist
import org.lineageos.twelve.models.ProviderType
import org.lineageos.twelve.models.Result

class PlaylistViewModel(application: Application) : TwelveViewModel(application) {
    private val offlinePlaylistsRepository =
        getApplication<TwelveApplication>().offlinePlaylistsRepository

    private val playlistUri = MutableStateFlow<Uri?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val playlist = playlistUri
        .filterNotNull()
        .flatMapLatest {
            mediaRepository.playlist(it)
        }
        .asFlowResult()
        .flowOn(Dispatchers.IO)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            FlowResult.Loading
        )

    val playlistMetadataCanBeEdited = playlist
        .foldLatest(
            onSuccess = { it.first.type == Playlist.Type.PLAYLIST },
            onError = { _, _ -> false },
        )
        .flowOn(Dispatchers.IO)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            false
        )

    // Only the playlists of remote providers need their audios to be downloaded to play offline
    @OptIn(ExperimentalCoroutinesApi::class)
    val canBeMadeAvailableOffline = playlistUri
        .filterNotNull()
        .flatMapLatest { mediaRepository.providerOf(it) }
        .map { it is Result.Success && it.data.type != ProviderType.MEDIASTORE }
        .flowOn(Dispatchers.IO)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            false
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val isAvailableOffline = playlistUri
        .filterNotNull()
        .flatMapLatest { offlinePlaylistsRepository.isAvailableOffline(it) }
        .flowOn(Dispatchers.IO)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            false
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val offlineStatus = playlistUri
        .filterNotNull()
        .flatMapLatest { offlinePlaylistsRepository.offlineStatus(it) }
        .flowOn(Dispatchers.IO)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(),
            null
        )

    init {
        // Keep the downloads of an offline playlist in sync with its audios while it's displayed
        viewModelScope.launch(Dispatchers.IO) {
            playlist.collect { result ->
                val playlistUri = playlistUri.value ?: return@collect
                val audios = result.getOrNull()?.second ?: return@collect

                offlinePlaylistsRepository.syncPlaylist(playlistUri, audios)
            }
        }
    }

    fun loadPlaylist(playlistUri: Uri) {
        this.playlistUri.value = playlistUri
    }

    suspend fun renamePlaylist(name: String) {
        playlistUri.value?.let { playlistUri ->
            withContext(Dispatchers.IO) {
                mediaRepository.renamePlaylist(playlistUri, name)
            }
        }
    }

    suspend fun deletePlaylist() {
        playlistUri.value?.let { playlistUri ->
            withContext(Dispatchers.IO) {
                mediaRepository.deletePlaylist(playlistUri)
            }
        }
    }

    suspend fun setAvailableOffline(availableOffline: Boolean) {
        val playlistUri = playlistUri.value ?: return
        val audios = playlist.value.getOrNull()?.second ?: return

        withContext(Dispatchers.IO) {
            offlinePlaylistsRepository.setAvailableOffline(playlistUri, audios, availableOffline)
        }
    }

    fun playPlaylist(position: Int = 0) {
        playlist.value.getOrNull()?.second?.takeUnless {
            it.isEmpty()
        }?.let {
            playAudio(it, position)
        }
    }

    fun shufflePlayPlaylist() {
        playlist.value.getOrNull()?.second?.takeUnless {
            it.isEmpty()
        }?.let {
            playAudio(it.shuffled(), 0)
        }
    }

    fun addToQueue() {
        playlist.value.getOrNull()?.second?.takeUnless {
            it.isEmpty()
        }?.let {
            addToQueue(it)
        }
    }

    fun playNext() {
        playlist.value.getOrNull()?.second?.takeUnless {
            it.isEmpty()
        }?.let {
            playNext(it)
        }
    }
}
