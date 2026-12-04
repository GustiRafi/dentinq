package com.gustirafi.dentiq.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class AppBackupManagerTest {

    @Test
    fun encodeAndParseBackup_roundTripsAllFieldsWithGzip() {
        val customRule = MerchantRule(
            id = "custom_1234",
            displayName = "Toko Saya",
            category = MerchantCategory.CUSTOM,
            packageNames = listOf("com.example.toko"),
            positiveKeywords = listOf("masuk", "berhasil"),
            negativeKeywords = listOf("keluar"),
            filterMode = FilterMode.STRICT_INCOMING,
            enabled = true,
            isCustom = true
        )
        val relay = RelayConfig(
            roomId = "PS-ABC123",
            pin = "87654321",
            deviceName = "Kasir Utama",
            useCustomBroker = true,
            brokerHost = "broker.example.com",
            brokerPort = 8883,
            useTls = true,
            username = "u1",
            password = "p1",
            playLocalSoundInListenerMode = true
        )
        val audio = AudioConfig(
            chimeEnabled = true,
            chimeSound = ChimeSoundOption.COIN,
            customChimeUri = null,
            ttsEnabled = true,
            selectedVoiceName = "id-id-x-idd-local",
            speechTemplate = "Masuk {amount}",
            speechRate = 1.15f,
            pitch = 0.95f,
            overrideVolume = true,
            targetVolumePercent = 90,
            pauseOtherMedia = false,
            repeatCount = 2,
            quietHoursEnabled = true,
            quietStartHour = 22,
            quietStartMinute = 30,
            quietEndHour = 6,
            quietEndMinute = 15,
            quietDaysOfWeek = setOf(java.util.Calendar.SUNDAY, java.util.Calendar.SATURDAY)
        )
        val filter = FilterConfig(
            minAmountRupiah = 5000L,
            dedupWindowSeconds = 10,
            ignoreOngoingNotifications = false
        )
        val event = PaymentEvent(
            eventId = "ev-1",
            merchantId = "gopay_merchant",
            merchantName = "GoPay Merchant",
            packageName = "com.gojek.merchant",
            amount = 25000L,
            formattedAmount = "Rp 25.000",
            rawTitle = "Pembayaran Diterima",
            rawText = "Rp25.000",
            timestamp = 1_764_800_000_000L,
            senderName = "Budi",
            isSimulation = false
        )
        val payload = BackupPayload(
            schemaVersion = AppBackupManager.SCHEMA_VERSION,
            exportedAt = 1_764_800_123_000L,
            appMode = AppMode.LISTENER_ONLY,
            themeMode = ThemeMode.DARK,
            appLanguage = AppLanguage.INDONESIAN,
            onboardingCompleted = true,
            merchantRules = listOf(customRule),
            relayConfig = relay,
            audioConfig = audio,
            filterConfig = filter,
            historyEvents = listOf(event),
            branchChannels = listOf(
                BranchChannel(
                    id = "br-1",
                    name = "Cabang Sudirman",
                    roomId = "PS-SUD123",
                    pin = "12345678",
                    keywords = listOf("Sudirman"),
                    merchantRuleIds = listOf("gopay_merchant")
                )
            )
        )

        val bytes = AppBackupManager.encodeBackupBytes(payload)
        assertTrue(bytes.size >= 2)
        assertEquals(0x1f.toByte(), bytes[0])
        assertEquals(0x8b.toByte(), bytes[1])

        val parsed = AppBackupManager.parseBackupBytes(bytes).getOrThrow()
        assertEquals(AppMode.LISTENER_ONLY, parsed.appMode)
        assertEquals(ThemeMode.DARK, parsed.themeMode)
        assertEquals(AppLanguage.INDONESIAN, parsed.appLanguage)
        assertTrue(parsed.onboardingCompleted)
        assertEquals(1, parsed.merchantRules.size)
        assertEquals("Toko Saya", parsed.merchantRules.first().displayName)
        assertEquals(relay, parsed.relayConfig)
        assertEquals(audio, parsed.audioConfig)
        assertEquals(filter, parsed.filterConfig)
        assertEquals(1, parsed.historyEvents.size)
        assertEquals(25000L, parsed.historyEvents.first().amount)
        assertEquals(1, parsed.branchChannels.size)
        assertEquals("Cabang Sudirman", parsed.branchChannels.first().name)
    }

    @Test
    fun parseBackupBytes_rejectsInvalidOrUnsupportedVersion() {
        assertTrue(AppBackupManager.parseBackupBytes(ByteArray(0)).isFailure)
        assertTrue(
            AppBackupManager.parseBackupBytes("not-json".toByteArray(StandardCharsets.UTF_8)).isFailure
        )
        assertTrue(
            AppBackupManager.parseBackupBytes(
                """{"schemaVersion":99}""".toByteArray(StandardCharsets.UTF_8)
            ).isFailure
        )
    }
}
