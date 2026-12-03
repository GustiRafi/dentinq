package com.gustirafi.gopaysoundlistener.relay

import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object PayloadCrypto {

    private const val VERSION = 1
    private const val IV_SIZE_BYTES = 12
    private const val TAG_SIZE_BITS = 128
    private val secureRandom = SecureRandom()

    fun encrypt(plainJson: String, roomId: String, pin: String): String {
        val key = deriveKey(roomId, pin)
        val iv = ByteArray(IV_SIZE_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_SIZE_BITS, iv))
        val cipherBytes = cipher.doFinal(plainJson.toByteArray(StandardCharsets.UTF_8))

        val encoder = Base64.getEncoder()
        return JSONObject().apply {
            put("v", VERSION)
            put("iv", encoder.encodeToString(iv))
            put("ct", encoder.encodeToString(cipherBytes))
        }.toString()
    }

    fun decrypt(envelopeJson: String, roomId: String, pin: String): String {
        val obj = JSONObject(envelopeJson)
        val version = obj.optInt("v", -1)
        require(version == VERSION) { "Unsupported payload version: $version" }

        val decoder = Base64.getDecoder()
        val iv = decoder.decode(obj.getString("iv"))
        val cipherBytes = decoder.decode(obj.getString("ct"))

        val key = deriveKey(roomId, pin)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_SIZE_BITS, iv))
        val plainBytes = cipher.doFinal(cipherBytes)
        return String(plainBytes, StandardCharsets.UTF_8)
    }

    private fun deriveKey(roomId: String, pin: String): SecretKeySpec {
        val material = "paysound-v1:${roomId.trim().uppercase()}:${pin.trim()}"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(material.toByteArray(StandardCharsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }
}
