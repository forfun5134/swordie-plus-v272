package net.swordie.webapi

import jakarta.ws.rs.ForbiddenException
import jakarta.ws.rs.NotFoundException
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException

/** The shared secret a service caller presents: compared in constant time, and answered the same either way. */
object ServiceKey {

    @JvmStatic
    fun check(configured: String?, given: String?) {
        if (configured == null || configured.isBlank()) {
            throw NotFoundException("Not found.")
        }
        if (given == null || given.isEmpty() || !matches(configured.trim(), given)) {
            throw ForbiddenException("Invalid service key.")
        }
    }

    @JvmStatic
    fun matches(configured: String, given: String): Boolean =
        MessageDigest.isEqual(digest(configured), digest(given))

    private fun digest(key: String): ByteArray =
        try {
            MessageDigest.getInstance("SHA-256").digest(key.toByteArray(StandardCharsets.UTF_8))
        } catch (e: NoSuchAlgorithmException) {
            throw IllegalStateException("SHA-256 is missing from this Java", e)
        }
}
