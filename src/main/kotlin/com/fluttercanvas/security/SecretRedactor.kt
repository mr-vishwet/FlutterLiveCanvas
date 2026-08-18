package com.fluttercanvas.security

object SecretRedactor {

    private val SECRET_PATTERNS = listOf(
        Regex("""(?i)(api[_-]?key|apikey)\s*[:=]\s*['"]([^'"]+)['"]"""),
        Regex("""(?i)(secret|secret[_-]?key|client[_-]?secret)\s*[:=]\s*['"]([^'"]+)['"]"""),
        Regex("""(?i)(password|passwd|pwd)\s*[:=]\s*['"]([^'"]+)['"]"""),
        Regex("""(?i)(token|access[_-]?token|auth[_-]?token|bearer)\s*[:=]\s*['"]([^'"]+)['"]"""),
        Regex("""(?i)(aws[_-]?access[_-]?key[_-]?id)\s*[:=]\s*['"]([^'"]+)['"]"""),
        Regex("""(?i)(aws[_-]?secret[_-]?access[_-]?key)\s*[:=]\s*['"]([^'"]+)['"]"""),
        Regex("""sk_live_[a-zA-Z0-9]{20,}"""),
        Regex("""sk_test_[a-zA-Z0-9]{20,}"""),
        Regex("""ghp_[a-zA-Z0-9]{36}"""),
        Regex("""gho_[a-zA-Z0-9]{36}"""),
        Regex("""AIza[0-9A-Za-z_-]{35}"""),
        Regex("""(?i)firebase[_-]?key\s*[:=]\s*['"]([^'"]+)['"]"""),
        Regex("""(?i)private[_-]?key\s*[:=]\s*['"]([^'"]+)['"]"""),
        Regex("""-----BEGIN (RSA |EC )?PRIVATE KEY-----[\s\S]*?-----END (RSA |EC )?PRIVATE KEY-----"""),
        Regex("""(?i)connection[_-]?string\s*[:=]\s*['"]([^'"]+)['"]"""),
        Regex("""(?i)DATABASE_URL\s*[:=]\s*['"]([^'"]+)['"]"""),
        Regex("""(?i)REDIS_URL\s*[:=]\s*['"]([^'"]+)['"]"""),
    )

    private val REDACTED = "[REDACTED]"

    fun redact(input: String): String {
        var result = input
        for (pattern in SECRET_PATTERNS) {
            result = pattern.replace(result) { match ->
                if (match.groupValues.size > 2 && match.groupValues[2].isNotBlank()) {
                    match.value.replace(match.groupValues[2], REDACTED)
                } else {
                    REDACTED
                }
            }
        }
        return result
    }

    fun redactMap(map: Map<String, String>): Map<String, String> {
        return map.mapValues { (_, value) -> redact(value) }
    }

    fun containsSecret(input: String): Boolean {
        return SECRET_PATTERNS.any { it.containsMatchIn(input) }
    }

    fun findSecrets(input: String): List<String> {
        val secrets = mutableListOf<String>()
        for (pattern in SECRET_PATTERNS) {
            val matches = pattern.findAll(input)
            for (match in matches) {
                if (match.groupValues.size > 2 && match.groupValues[2].isNotBlank()) {
                    secrets.add(match.groupValues[2])
                } else {
                    secrets.add(match.value)
                }
            }
        }
        return secrets.distinct()
    }
}
