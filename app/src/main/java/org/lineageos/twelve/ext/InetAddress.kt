/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.twelve.ext

import java.net.InetAddress

/**
 * Whether this address belongs to a local network.
 */
val InetAddress.isLocalNetworkAddress: Boolean
    get() = isSiteLocalAddress || isLinkLocalAddress || isUniqueLocalAddress

/**
 * Whether this is an IPv6 unique local address (fc00::/7).
 */
private val InetAddress.isUniqueLocalAddress: Boolean
    get() = address.size == 16 && (address[0].toInt() and 0xfe) == 0xfc
