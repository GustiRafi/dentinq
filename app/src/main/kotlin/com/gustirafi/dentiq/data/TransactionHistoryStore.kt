package com.gustirafi.dentiq.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Calendar
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

enum class HistoryDateFilter {
    TODAY,
    LAST_7_DAYS,
    THIS_MONTH,
    LAST_MONTH,
    ALL
}

class TransactionHistoryStore(context: Context) {

    private val gzipHistoryFile = File(context.filesDir, GZIP_FILE_NAME)
    private val legacyHistoryFile = File(context.filesDir, LEGACY_FILE_NAME)
    private val lock = Any()

    private val _events = MutableStateFlow(loadEvents())
    val events: StateFlow<List<PaymentEvent>> = _events.asStateFlow()

    fun add(event: PaymentEvent) {
        synchronized(lock) {
            val current = _events.value
            if (current.any { it.eventId == event.eventId }) return
            val cutoff = System.currentTimeMillis() - RETENTION_DAYS * DAY_MS
            val updated = (listOf(event) + current)
                .filter { it.timestamp >= cutoff }
                .take(MAX_HISTORY)
            _events.value = updated
            persist(updated)
        }
    }

    fun updateDeliveryStatus(eventId: String, status: DeliveryStatus) {
        synchronized(lock) {
            val updated = _events.value.map {
                if (it.eventId == eventId) it.copy(deliveryStatus = status) else it
            }
            _events.value = updated
            persist(updated)
        }
    }

    fun mergeEvents(imported: List<PaymentEvent>): Int {
        synchronized(lock) {
            val cutoff = System.currentTimeMillis() - RETENTION_DAYS * DAY_MS
            val existingIds = _events.value.mapTo(HashSet()) { it.eventId }
            val newlyAddedCount = imported.count { it.timestamp >= cutoff && it.eventId !in existingIds }
            val merged = (imported + _events.value)
                .filter { it.timestamp >= cutoff }
                .distinctBy { it.eventId }
                .sortedByDescending { it.timestamp }
                .take(MAX_HISTORY)
            _events.value = merged
            persist(merged)
            return newlyAddedCount
        }
    }

    fun clear() {
        synchronized(lock) {
            _events.value = emptyList()
            if (gzipHistoryFile.exists()) gzipHistoryFile.delete()
            if (legacyHistoryFile.exists()) legacyHistoryFile.delete()
        }
    }

    fun todayStats(events: List<PaymentEvent> = _events.value): Pair<Int, Long> {
        val startOfDay = startOfTodayMillis()
        val today = events.filter { it.timestamp >= startOfDay && !it.isSimulation }
        val totalAmount = today.sumOf { it.amount ?: 0L }
        return today.size to totalAmount
    }

    private fun loadEvents(): List<PaymentEvent> {
        val cutoff = System.currentTimeMillis() - RETENTION_DAYS * DAY_MS
        val rawJson = when {
            gzipHistoryFile.exists() -> runCatching {
                GZIPInputStream(gzipHistoryFile.inputStream()).use { gis ->
                    gis.readBytes().toString(StandardCharsets.UTF_8)
                }
            }.getOrNull()
            legacyHistoryFile.exists() -> runCatching {
                legacyHistoryFile.readText(StandardCharsets.UTF_8)
            }.getOrNull()
            else -> null
        } ?: return emptyList()

        val loaded = runCatching {
            val arr = JSONArray(rawJson)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val ev = PaymentEvent.fromJson(arr.getJSONObject(i))
                    if (ev.timestamp >= cutoff) add(ev)
                }
            }.take(MAX_HISTORY)
        }.getOrElse { emptyList() }

        // Migrate legacy uncompressed file into GZIP automatically
        if (legacyHistoryFile.exists() && !gzipHistoryFile.exists() && loaded.isNotEmpty()) {
            persist(loaded)
            legacyHistoryFile.delete()
        }
        return loaded
    }

    private fun persist(list: List<PaymentEvent>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            val bytes = arr.toString().toByteArray(StandardCharsets.UTF_8)
            val compressed = ByteArrayOutputStream().use { bos ->
                GZIPOutputStream(bos).use { gos -> gos.write(bytes) }
                bos.toByteArray()
            }
            gzipHistoryFile.writeBytes(compressed)
            if (legacyHistoryFile.exists()) legacyHistoryFile.delete()
        }
    }

    companion object {
        private const val GZIP_FILE_NAME = "payment_history.json.gz"
        private const val LEGACY_FILE_NAME = "payment_history.json"
        private const val MAX_HISTORY = 3000
        private const val RETENTION_DAYS = 60L
        private const val DAY_MS = 24L * 60L * 60L * 1000L

        fun startOfTodayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        fun filterByDateRange(
            events: List<PaymentEvent>,
            filter: HistoryDateFilter,
            nowMillis: Long = System.currentTimeMillis()
        ): List<PaymentEvent> {
            return when (filter) {
                HistoryDateFilter.ALL -> events
                HistoryDateFilter.TODAY -> {
                    val start = startOfTodayMillis(nowMillis)
                    events.filter { it.timestamp >= start }
                }
                HistoryDateFilter.LAST_7_DAYS -> {
                    val start = startOfTodayMillis(nowMillis) - 6L * DAY_MS
                    events.filter { it.timestamp >= start }
                }
                HistoryDateFilter.THIS_MONTH -> {
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = nowMillis
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val start = cal.timeInMillis
                    events.filter { it.timestamp >= start }
                }
                HistoryDateFilter.LAST_MONTH -> {
                    val endCal = Calendar.getInstance().apply {
                        timeInMillis = nowMillis
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val end = endCal.timeInMillis
                    val startCal = (endCal.clone() as Calendar).apply {
                        add(Calendar.MONTH, -1)
                    }
                    val start = startCal.timeInMillis
                    events.filter { it.timestamp in start until end }
                }
            }
        }
    }
}
