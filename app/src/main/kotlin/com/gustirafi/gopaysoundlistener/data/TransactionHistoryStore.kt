package com.gustirafi.gopaysoundlistener.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.io.File
import java.util.Calendar

class TransactionHistoryStore(context: Context) {

    private val historyFile = File(context.filesDir, FILE_NAME)
    private val lock = Any()

    private val _events = MutableStateFlow(loadEvents())
    val events: StateFlow<List<PaymentEvent>> = _events.asStateFlow()

    fun add(event: PaymentEvent) {
        synchronized(lock) {
            val current = _events.value
            if (current.any { it.eventId == event.eventId }) return
            val updated = (listOf(event) + current).take(MAX_HISTORY)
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

    fun clear() {
        synchronized(lock) {
            _events.value = emptyList()
            if (historyFile.exists()) historyFile.delete()
        }
    }

    fun todayStats(events: List<PaymentEvent> = _events.value): Pair<Int, Long> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = cal.timeInMillis
        val today = events.filter { it.timestamp >= startOfDay && !it.isSimulation }
        val totalAmount = today.sumOf { it.amount ?: 0L }
        return today.size to totalAmount
    }

    private fun loadEvents(): List<PaymentEvent> {
        if (!historyFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(historyFile.readText())
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    add(PaymentEvent.fromJson(arr.getJSONObject(i)))
                }
            }
        }.getOrElse { emptyList() }
    }

    private fun persist(list: List<PaymentEvent>) {
        runCatching {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            historyFile.writeText(arr.toString())
        }
    }

    companion object {
        private const val FILE_NAME = "payment_history.json"
        private const val MAX_HISTORY = 200
    }
}
