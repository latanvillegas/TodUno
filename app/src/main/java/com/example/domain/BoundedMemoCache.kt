package com.example.domain

/**
 * Small process-local LRU for deterministic computations.
 * Serializes cache misses to avoid duplicate work; computation must be short,
 * non-blocking and must not acquire locks in the opposite order.
 * Null results are cached as well. Failures are never cached.
 */
internal class BoundedMemoCache<K, V>(private val capacity: Int) {
    init { require(capacity > 0) }

    private data class Entry<V>(val value: V)
    private val entries = LinkedHashMap<K, Entry<V>>(minOf(capacity, 64), 0.75f, true)

    @Synchronized
    fun getOrCompute(key: K, compute: () -> V): V {
        entries[key]?.let { return it.value }
        val value = compute()
        entries[key] = Entry(value)
        if (entries.size > capacity) {
            val iterator = entries.entries.iterator()
            iterator.next()
            iterator.remove()
        }
        return value
    }

    @Synchronized
    fun size(): Int = entries.size
}
