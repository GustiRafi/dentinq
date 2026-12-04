package com.gustirafi.dentiq.data

import com.gustirafi.dentiq.audio.PaymentAnnouncer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class HistoryAndQuietHoursTest {

    @Test
    fun exportsCsvWithProperEscapingAndJsonStructure() {
        val events = listOf(
            PaymentEvent(
                eventId = "ev-1",
                merchantId = "gopay",
                merchantName = "GoPay, Merchant",
                packageName = "com.gojek.app",
                amount = 25_000L,
                formattedAmount = "Rp 25.000",
                rawTitle = "GoPay",
                rawText = "Uang masuk",
                timestamp = 1_700_000_000_000L,
                senderName = "Budi"
            )
        )

        val csv = HistoryExporter.toCsv(events)
        assertTrue(csv.contains("\"GoPay, Merchant\""))
        assertTrue(csv.contains(",Budi,25000,"))

        val json = HistoryExporter.toJson(events)
        val obj = JSONObject(json)
        assertEquals(1, obj.getInt("count"))
        assertEquals(25_000L, obj.getLong("totalAmount"))
        assertEquals("ev-1", obj.getJSONArray("transactions").getJSONObject(0).getString("eventId"))
    }

    @Test
    fun filtersEventsByDateRange() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 15, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = nowCal.timeInMillis
        val todayEv = PaymentEvent("1", "a", "A", "p", 1000L, "Rp 1.000", "", "", now - 3600_000L)
        val threeDaysAgoEv = PaymentEvent("2", "a", "A", "p", 2000L, "Rp 2.000", "", "", now - 3L * 24 * 3600_000L)
        val lastMonthEv = PaymentEvent(
            "3", "a", "A", "p", 3000L, "Rp 3.000", "", "",
            Calendar.getInstance().apply {
                set(2026, Calendar.NOVEMBER, 20, 10, 0, 0)
            }.timeInMillis
        )
        val all = listOf(todayEv, threeDaysAgoEv, lastMonthEv)

        assertEquals(listOf(todayEv), TransactionHistoryStore.filterByDateRange(all, HistoryDateFilter.TODAY, now))
        assertEquals(listOf(todayEv, threeDaysAgoEv), TransactionHistoryStore.filterByDateRange(all, HistoryDateFilter.LAST_7_DAYS, now))
        assertEquals(listOf(todayEv, threeDaysAgoEv), TransactionHistoryStore.filterByDateRange(all, HistoryDateFilter.THIS_MONTH, now))
        assertEquals(listOf(lastMonthEv), TransactionHistoryStore.filterByDateRange(all, HistoryDateFilter.LAST_MONTH, now))
        assertEquals(all, TransactionHistoryStore.filterByDateRange(all, HistoryDateFilter.ALL, now))
    }

    @Test
    fun evaluatesQuietHoursIncludingOvernightSpans() {
        val overnight = AudioConfig(
            quietHoursEnabled = true,
            quietStartHour = 22,
            quietStartMinute = 0,
            quietEndHour = 6,
            quietEndMinute = 0
        )
        assertTrue(PaymentAnnouncer.isWithinQuietHours(overnight, 23, 30))
        assertTrue(PaymentAnnouncer.isWithinQuietHours(overnight, 2, 15))
        assertFalse(PaymentAnnouncer.isWithinQuietHours(overnight, 6, 0))
        assertFalse(PaymentAnnouncer.isWithinQuietHours(overnight, 14, 0))

        val disabled = overnight.copy(quietHoursEnabled = false)
        assertFalse(PaymentAnnouncer.isWithinQuietHours(disabled, 23, 30))

        val daysOffOnly = AudioConfig(
            quietHoursEnabled = false,
            quietDaysOfWeek = setOf(Calendar.SUNDAY, Calendar.SATURDAY)
        )
        assertTrue(PaymentAnnouncer.isWithinQuietHours(daysOffOnly, 12, 0, Calendar.SUNDAY))
        assertTrue(PaymentAnnouncer.isWithinQuietHours(daysOffOnly, 9, 0, Calendar.SATURDAY))
        assertFalse(PaymentAnnouncer.isWithinQuietHours(daysOffOnly, 12, 0, Calendar.MONDAY))
    }
}
