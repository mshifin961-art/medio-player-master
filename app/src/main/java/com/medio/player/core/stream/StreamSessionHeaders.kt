package com.medio.player.core.stream

import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory ephemeral store for optional stream request headers so sensitive header values
 * (e.g., User-Agent, Referer, Authorization) are never placed into Navigation route URIs or logs.
 */
object StreamSessionHeaders {
    private val headersByUrl = ConcurrentHashMap<String, Map<String, String>>()

    fun put(url: String, headers: Map<String, String>) {
        if (headers.isEmpty()) {
            headersByUrl.remove(url)
        } else {
            headersByUrl[url] = headers.toMap()
        }
    }

    fun get(url: String): Map<String, String> = headersByUrl[url].orEmpty()

    fun clear(url: String) {
        headersByUrl.remove(url)
    }
}
