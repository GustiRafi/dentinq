package com.gustirafi.dentiq.relay

import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object PayloadCrypto {

    private const val VERSION_V1 = 1
    private const val VERSION_V2 = 2
    private const val IV_SIZE_BYTES = 12
    private const val TAG_SIZE_BITS = 128
    private const val PBKDF2_ITERATIONS = 60_000
    private const val KEY_LENGTH_BITS = 256
    private val secureRandom = SecureRandom()
    private val v2KeyCache = ConcurrentHashMap<String, SecretKeySpec>()

    /**
     * Derives an opaque, non-reversible topic token from Room ID + PIN so neither
     * the Room ID nor PIN is ever exposed in public MQTT broker topic names.
     */
    fun deriveTopicToken(roomId: String, pin: String): String {
        val material = "paysound-topic-v2:${roomId.trim().uppercase()}:${pin.trim()}"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(material.toByteArray(StandardCharsets.UTF_8))
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }

    fun encrypt(
        plainJson: String,
        roomId: String,
        pin: String,
        purpose: String = PURPOSE_PAYMENTS
    ): String {
        val key = deriveKeyV2(roomId, pin)
        val iv = ByteArray(IV_SIZE_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_SIZE_BITS, iv))
        cipher.updateAAD(buildAad(roomId, purpose))
        val cipherBytes = cipher.doFinal(plainJson.toByteArray(StandardCharsets.UTF_8))

        val encoder = Base64.getEncoder()
        return JSONObject().apply {
            put("v", VERSION_V2)
            put("iv", encoder.encodeToString(iv))
            put("ct", encoder.encodeToString(cipherBytes))
        }.toString()
    }

    fun decrypt(
        envelopeJson: String,
        roomId: String,
        pin: String,
        purpose: String = PURPOSE_PAYMENTS
    ): String {
        val obj = JSONObject(envelopeJson)
        val version = obj.optInt("v", -1)

        val decoder = Base64.getDecoder()
        val iv = decoder.decode(obj.getString("iv"))
        val cipherBytes = decoder.decode(obj.getString("ct"))

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        when (version) {
            VERSION_V2 -> {
                val key = deriveKeyV2(roomId, pin)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_SIZE_BITS, iv))
                cipher.updateAAD(buildAad(roomId, purpose))
            }
            VERSION_V1 -> {
                val key = deriveKeyV1(roomId, pin)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_SIZE_BITS, iv))
            }
            else -> throw IllegalArgumentException("Unsupported payload version: $version")
        }

        val plainBytes = cipher.doFinal(cipherBytes)
        return String(plainBytes, StandardCharsets.UTF_8)
    }

    private fun buildAad(roomId: String, purpose: String): ByteArray {
        return "paysound-v2:${roomId.trim().uppercase()}:$purpose"
            .toByteArray(StandardCharsets.UTF_8)
    }

    private fun deriveKeyV2(roomId: String, pin: String): SecretKeySpec {
        val normRoom = roomId.trim().uppercase()
        val normPin = pin.trim()
        val cacheKey = "$normRoom:$normPin"
        return v2KeyCache.computeIfAbsent(cacheKey) {
            val salt = "paysound-kdf-v2:$normRoom".toByteArray(StandardCharsets.UTF_8)
            val spec = PBEKeySpec(normPin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            try {
                val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
            } finally {
                spec.clearPassword()
            }
        }
    }

    private fun deriveKeyV1(roomId: String, pin: String): SecretKeySpec {
        val material = "paysound-v1:${roomId.trim().uppercase()}:${pin.trim()}"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(material.toByteArray(StandardCharsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    const val PURPOSE_PAYMENTS = "payments"
    const val PURPOSE_PRESENCE = "presence"
    const val PURPOSE_CONTROL = "control"
}
