package com.gustirafi.dentiq.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object HistoryExporter {

    fun toCsv(events: List<PaymentEvent>): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.append("event_id,timestamp,datetime,merchant_id,merchant_name,sender_name,amount,formatted_amount,package_name,delivery_status,source_device\n")
        events.forEach { ev ->
            val dt = dateFmt.format(Date(ev.timestamp))
            sb.append(csvCell(ev.eventId)).append(',')
            sb.append(ev.timestamp).append(',')
            sb.append(csvCell(dt)).append(',')
            sb.append(csvCell(ev.merchantId)).append(',')
            sb.append(csvCell(ev.merchantName)).append(',')
            sb.append(csvCell(ev.senderName)).append(',')
            sb.append(ev.amount?.toString() ?: "").append(',')
            sb.append(csvCell(ev.formattedAmount)).append(',')
            sb.append(csvCell(ev.packageName)).append(',')
            sb.append(csvCell(ev.deliveryStatus.name)).append(',')
            sb.append(csvCell(ev.sourceDeviceName)).append('\n')
        }
        return sb.toString()
    }

    fun toJson(events: List<PaymentEvent>): String {
        val root = JSONObject().apply {
            put("exportedAt", System.currentTimeMillis())
            put("count", events.size)
            put("totalAmount", events.filter { !it.isSimulation }.sumOf { it.amount ?: 0L })
            put("transactions", JSONArray().apply {
                events.forEach { put(it.toJson()) }
            })
        }
        return root.toString(2)
    }

    private fun csvCell(raw: String): String {
        val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        if (!needsQuotes) return raw
        return "\"${raw.replace("\"", "\"\"")}\""
    }
}
