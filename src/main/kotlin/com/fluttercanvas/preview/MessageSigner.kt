package com.fluttercanvas.preview

import com.fluttercanvas.core.Logging
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import java.security.SecureRandom
import java.util.Base64

class MessageSigner {

    private val signingKey: SecretKeySpec
    private val secureRandom = SecureRandom()

    init {
        val keyBytes = ByteArray(32)
        secureRandom.nextBytes(keyBytes)
        signingKey = SecretKeySpec(keyBytes, "HmacSHA256")
    }

    fun sign(message: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(signingKey)
        val signature = mac.doFinal(message.toByteArray())
        return Base64.getEncoder().encodeToString(signature)
    }

    fun verify(message: String, signature: String): Boolean {
        val expectedSignature = sign(message)
        return expectedSignature == signature
    }

    fun generateNonce(): String {
        val nonceBytes = ByteArray(16)
        secureRandom.nextBytes(nonceBytes)
        return Base64.getEncoder().encodeToString(nonceBytes)
    }

    fun signWithNonce(message: String, nonce: String): String {
        val payload = "$message:$nonce"
        return sign(payload)
    }

    fun verifyWithNonce(message: String, nonce: String, signature: String): Boolean {
        val payload = "$message:$nonce"
        return verify(payload, signature)
    }
}
