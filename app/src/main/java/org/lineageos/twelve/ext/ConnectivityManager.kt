/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.ext

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Whether the device can reach the internet, as a flow.
 *
 * This is true while at least one network has been validated by the system, which means that the
 * system could reach the internet with it. VPNs aren't taken into account, only the networks they
 * go through, because a VPN can stay connected while these networks are gone.
 */
fun ConnectivityManager.hasInternetFlow() = conflatedCallbackFlow {
    // Only accessed from the thread of the callback
    val validatedNetworks = mutableSetOf<Network>()

    val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            validatedNetworks.add(network)
            trySend(true)
        }

        override fun onLost(network: Network) {
            validatedNetworks.remove(network)
            trySend(validatedNetworks.isNotEmpty())
        }
    }

    trySend(
        getNetworkCapabilities(activeNetwork)?.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        ) == true
    )

    registerNetworkCallback(
        NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            .build(),
        networkCallback,
    )

    awaitClose {
        unregisterNetworkCallback(networkCallback)
    }
}.distinctUntilChanged()
