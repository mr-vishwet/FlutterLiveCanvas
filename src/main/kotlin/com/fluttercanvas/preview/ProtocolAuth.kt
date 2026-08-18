package com.fluttercanvas.preview

import com.fluttercanvas.core.Logging
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class ProtocolAuth(private val sessionId: String) {

    data class SessionToken(
        val token: String,
        val createdAt: Long = System.currentTimeMillis(),
        val expiresAt: Long = System.currentTimeMillis() + 30 * 60 * 1000L, // 30 minutes
        val scope: Set<String> = setOf("preview", "matrix", "a11y"),
    ) {
        fun isExpired(): Boolean = System.currentTimeMillis() > expiresAt
        fun isValid(): Boolean = !isExpired() && token.isNotBlank()
    }

    private val activeSessions = ConcurrentHashMap<String, SessionToken>()
    private val signingKey: SecretKeySpec
    private val secureRandom = SecureRandom()

    init {
        val keyGenerator = KeyGenerator.getInstance("HmacSHA256")
        keyGenerator.init(256)
        val key = keyGenerator.generateKey()
        signingKey = SecretKeySpec(key.encoded, "HmacSHA256")
    }

    fun generateToken(scope: Set<String> = setOf("preview", "matrix", "a11y")): SessionToken {
        val tokenBytes = ByteArray(32)
        secureRandom.nextBytes(tokenBytes)
        val token = tokenBytes.joinToString("") { "%02x".format(it) }

        val sessionToken = SessionToken(
            token = token,
            scope = scope,
        )
        activeSessions[token] = sessionToken
        Logging.debug("ProtocolAuth: generated token ${token.take(8)}... (scope: $scope)")
        return sessionToken
    }

    fun validateToken(token: String): Boolean {
        val sessionToken = activeSessions[token] ?: return false
        if (sessionToken.isExpired()) {
            activeSessions.remove(token)
            Logging.debug("ProtocolAuth: token expired ${token.take(8)}...")
            return false
        }
        return true
    }

    fun revokeToken(token: String) {
        activeSessions.remove(token)
        Logging.debug("ProtocolAuth: revoked token ${token.take(8)}...")
    }

    fun revokeAllTokens() {
        val count = activeSessions.size
        activeSessions.clear()
        Logging.info("ProtocolAuth: revoked all $count active tokens")
    }

    fun getActiveTokenCount(): Int = activeSessions.size

    fun hasScope(token: String, scope: String): Boolean {
        val sessionToken = activeSessions[token] ?: return false
        return sessionToken.scope.contains(scope) && sessionToken.isValid()
    }

    fun signMessage(message: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(signingKey)
        val signature = mac.doFinal(message.toByteArray())
        return signature.joinToString("") { "%02x".format(it) }
    }

    fun verifySignature(message: String, signature: String): Boolean {
        val expectedSignature = signMessage(message)
        return expectedSignature == signature
    }

    fun cleanExpiredSessions() {
        val expired = activeSessions.filter { it.value.isExpired() }
        expired.keys.forEach { activeSessions.remove(it) }
        if (expired.isNotEmpty()) {
            Logging.debug("ProtocolAuth: cleaned ${expired.size} expired sessions")
        }
    }
}
