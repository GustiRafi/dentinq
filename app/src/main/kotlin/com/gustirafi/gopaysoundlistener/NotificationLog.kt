package com.gustirafi.gopaysoundlistener

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationLog {

    private const val MAX_ENTRIES = 200
    private val lock = Any()

    data class Entry(
        val pkg: String,
        val title: String?,
        val text: String?,
        val bigText: String?,
        val subText: String?,
        val extras: String,
        val timestamp: Long,
        val matchedMerchant: String? = null
    )

    private val _entries = ArrayDeque<Entry>()
    private val _entriesFlow = MutableStateFlow<List<Entry>>(emptyList())
    val entriesFlow: StateFlow<List<Entry>> = _entriesFlow.asStateFlow()

    val entries: List<Entry>
        get() = synchronized(lock) { _entries.toList() }

    fun add(entry: Entry) {
        synchronized(lock) {
            if (_entries.size >= MAX_ENTRIES) _entries.removeLast()
            _entries.addFirst(entry)
            _entriesFlow.value = _entries.toList()
        }
    }

    fun clear() {
        synchronized(lock) {
            _entries.clear()
            _entriesFlow.value = emptyList()
        }
    }
}
