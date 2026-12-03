package net.swordie.webapi

import net.swordie.ms.ServerConstants
import org.apache.logging.log4j.LogManager
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.regex.Pattern

/** The addresses and ranges in web.trustedProxies: websites and proxies that forward their visitors' requests. */
class TrustedProxies(list: String) {

    private val log = LogManager.getLogger()

    private class Range(private val network: ByteArray, private val prefixBits: Int) {

        fun contains(address: ByteArray): Boolean {
            if (address.size != network.size) {
                return false
            }
            val fullBytes = prefixBits / BITS_PER_BYTE
            for (i in 0 until fullBytes) {
                if (address[i] != network[i]) {
                    return false
                }
            }
            val rest = prefixBits % BITS_PER_BYTE
            if (rest == 0) {
                return true
            }
            val mask = (0xFF shl (BITS_PER_BYTE - rest)) and 0xFF
            return (address[fullBytes].toInt() and mask) == (network[fullBytes].toInt() and mask)
        }
    }

    private val ranges: MutableList<Range> = ArrayList()

    init {
        for (part in list.split(",")) {
            val entry = part.trim()
            if (entry.isNotEmpty()) {
                add(entry)
            }
        }
    }

    private fun add(entry: String) {
        var host = entry
        var bits: Int? = null
        val slash = entry.indexOf('/')
        if (slash >= 0) {
            host = entry.substring(0, slash).trim()
            try {
                bits = entry.substring(slash + 1).trim().toInt()
            } catch (e: NumberFormatException) {
                log.error("web.trustedProxies: '$entry' has no valid prefix length, skipped")
                return
            }
        }
        val network = literal(host)
        if (network == null) {
            log.error("web.trustedProxies: '$entry' is not an IP address or CIDR range, skipped")
            return
        }
        val max = network.size * BITS_PER_BYTE
        val prefix = bits ?: max
        if (prefix < 0 || prefix > max) {
            log.error("web.trustedProxies: '$entry' has a prefix length outside 0-$max, skipped")
            return
        }
        ranges.add(Range(network, prefix))
    }

    fun isEmpty(): Boolean = ranges.isEmpty()

    fun contains(address: InetAddress?): Boolean = address != null && contains(address.address)

    /** @param text an address as written in X-Forwarded-For; anything that isn't an IP is not trusted */
    fun contains(text: String): Boolean {
        val bytes = literal(text.trim()) ?: return false
        return contains(bytes)
    }

    private fun contains(address: ByteArray): Boolean {
        var address = address
        if (address.size == 16 && isMappedV4(address)) {
            address = address.copyOfRange(12, 16)
        }
        for (range in ranges) {
            if (range.contains(address)) {
                return true
            }
        }
        return false
    }

    companion object {
        private const val BITS_PER_BYTE = 8

        private val LITERAL: Pattern = Pattern.compile("[0-9a-fA-F:.]+")

        private val SETTING: TrustedProxies by lazy { TrustedProxies(ServerConstants.WEB_TRUSTED_PROXIES) }

        @JvmStatic
        fun fromSettings(): TrustedProxies = SETTING

        private fun literal(text: String): ByteArray? {
            if (!LITERAL.matcher(text).matches()) {
                return null
            }
            return try {
                InetAddress.getByName(text).address
            } catch (e: UnknownHostException) {
                null
            }
        }

        private fun isMappedV4(address: ByteArray): Boolean {
            for (i in 0 until 10) {
                if (address[i].toInt() != 0) {
                    return false
                }
            }
            return address[10].toInt() == 0xFF && address[11].toInt() == 0xFF
        }
    }
}
