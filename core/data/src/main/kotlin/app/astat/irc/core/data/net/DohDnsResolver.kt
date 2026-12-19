package app.astat.irc.core.data.net

import app.astat.irc.core.database.prefs.PreferencesStorage
import app.astat.irc.core.irc.net.HostAddressResolver
import app.astat.irc.core.model.DnsResolverMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Pure-Kotlin RFC 8484 DNS-over-HTTPS racing resolver modeled after NagramX's `DnsFactory`:
 * - Races built-in or user-specified DoH endpoints concurrently via `suspendCancellableCoroutine`
 * - Cancels slower in-flight OkHttp calls immediately once the first conclusive response wins
 * - Honors IPv4/IPv6 preference & active network interface capabilities with automatic fallback
 * - Caches resolved records respecting TTL (clamped 30s..600s)
 * - Falls back cleanly to system DNS if DoH times out or all endpoints fail
 */
@Singleton
class DohDnsResolver @Inject constructor(
    preferencesStorage: PreferencesStorage,
) : HostAddressResolver, Dns {

    private data class DnsConfig(
        val mode: DnsResolverMode = DnsResolverMode.SYSTEM,
        val customUrls: String = "",
        val preferIpv6: Boolean = false,
    )

    private data class CacheEntry(
        val addresses: List<InetAddress>,
        val expiresAtMs: Long,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefsFlow = preferencesStorage.preferences
        .stateIn(scope, SharingStarted.Eagerly, app.astat.irc.core.model.AppPreferences())

    private val dohHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.SECONDS)
        .build()

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    override fun clearCache() {
        cache.clear()
    }

    override fun lookup(hostname: String): List<InetAddress> {
        val result = runBlocking(Dispatchers.IO) { resolve(hostname) }
        if (result.isEmpty()) {
            throw UnknownHostException("Unable to resolve host: $hostname")
        }
        return result
    }

    override suspend fun resolve(host: String): List<InetAddress> {
        val cleanHost = host.trim().trimEnd('.')
        if (cleanHost.isEmpty()) return emptyList()
        if (isIpLiteral(cleanHost)) {
            return runCatching { listOf(InetAddress.getByName(cleanHost)) }.getOrDefault(emptyList())
        }

        val prefs = prefsFlow.value
        val config = DnsConfig(
            mode = prefs.dnsResolverMode,
            customUrls = prefs.customDohUrls,
            preferIpv6 = prefs.preferIpv6,
        )

        if (config.mode != DnsResolverMode.SYSTEM) {
            val dohAddresses = resolveViaDoh(cleanHost, config, depth = 0)
            if (dohAddresses.isNotEmpty()) {
                return orderByPreference(dohAddresses, config.preferIpv6)
            }
        }

        return runCatching {
            orderByPreference(InetAddress.getAllByName(cleanHost).toList(), config.preferIpv6)
        }.getOrDefault(emptyList())
    }

    private suspend fun resolveViaDoh(
        host: String,
        config: DnsConfig,
        depth: Int,
    ): List<InetAddress> {
        if (depth > MAX_CNAME_DEPTH) return emptyList()
        val (hasV4, hasV6) = detectInterfaceCapabilities()
        val primaryType = when {
            config.preferIpv6 && hasV6 -> TYPE_AAAA
            hasV4 -> TYPE_A
            hasV6 -> TYPE_AAAA
            else -> TYPE_A
        }
        val secondaryType = if (primaryType == TYPE_AAAA) TYPE_A else TYPE_AAAA

        val primary = queryDohType(host, primaryType, config, depth)
        if (primary.isNotEmpty()) return primary

        val canTrySecondary = (secondaryType == TYPE_AAAA && hasV6) || (secondaryType == TYPE_A && hasV4)
        if (canTrySecondary) {
            return queryDohType(host, secondaryType, config, depth)
        }
        return emptyList()
    }

    private suspend fun queryDohType(
        host: String,
        qType: Int,
        config: DnsConfig,
        depth: Int,
    ): List<InetAddress> {
        val cacheKey = "${host.lowercase()}|$qType|${config.mode.name}|${config.customUrls}"
        val now = System.currentTimeMillis()
        cache[cacheKey]?.let { entry ->
            if (entry.expiresAtMs > now) return entry.addresses
            cache.remove(cacheKey)
        }

        val endpoints = resolveEndpoints(config)
        if (endpoints.isEmpty()) return emptyList()

        val wireQuery = DnsWireCodec.encodeQuery(host, qType)
        val parsed = raceEndpoints(host, wireQuery, endpoints) ?: return emptyList()

        if (parsed.addresses.isNotEmpty()) {
            val ttlMs = parsed.minTtlSeconds.coerceIn(30L, 600L) * 1_000L
            cache[cacheKey] = CacheEntry(parsed.addresses, now + ttlMs)
            return parsed.addresses
        }
        val cnameTarget = parsed.cnameTarget
        if (!cnameTarget.isNullOrBlank() && !cnameTarget.equals(host, ignoreCase = true)) {
            return resolveViaDoh(cnameTarget, config, depth + 1)
        }
        return emptyList()
    }

    private suspend fun raceEndpoints(
        host: String,
        wireQuery: ByteArray,
        endpoints: List<String>,
    ): DnsWireCodec.DnsAnswer? = withTimeoutOrNull(DOH_TIMEOUT_MS) {
        suspendCancellableCoroutine { cont ->
            val callTag = "astat-doh-$host-${System.nanoTime()}"
            val completed = AtomicInteger(0)
            val winners = AtomicInteger(0)

            fun cancelTaggedCalls() {
                for (call in dohHttpClient.dispatcher.runningCalls()) {
                    if (call.request().tag() == callTag) call.cancel()
                }
                for (call in dohHttpClient.dispatcher.queuedCalls()) {
                    if (call.request().tag() == callTag) call.cancel()
                }
            }

            cont.invokeOnCancellation { cancelTaggedCalls() }

            for (endpoint in endpoints) {
                scope.launch {
                    if (!cont.isActive) return@launch
                    try {
                        val request = Request.Builder()
                            .url(endpoint)
                            .tag(callTag)
                            .header("Accept", DNS_MESSAGE_MIME)
                            .post(wireQuery.toRequestBody(DNS_MESSAGE_MEDIA_TYPE))
                            .build()
                        dohHttpClient.newCall(request).execute().use { resp ->
                            if (!resp.isSuccessful) return@use
                            val bytes = resp.body?.bytes() ?: return@use
                            val answer = DnsWireCodec.decodeResponse(bytes) ?: return@use
                            if (answer.addresses.isNotEmpty() || !answer.cnameTarget.isNullOrBlank()) {
                                if (cont.isActive && winners.incrementAndGet() == 1) {
                                    cancelTaggedCalls()
                                    cont.resume(answer)
                                }
                            }
                        }
                    } catch (_: Throwable) {
                        // Individual endpoint failure ignored while racing peers
                    } finally {
                        if (completed.incrementAndGet() == endpoints.size && winners.get() == 0 && cont.isActive) {
                            cont.resume(null)
                        }
                    }
                }
            }
        }
    }

    private fun resolveEndpoints(config: DnsConfig): List<String> {
        if (config.mode == DnsResolverMode.CUSTOM_DOH) {
            val custom = parseCustomDohUrls(config.customUrls)
            if (custom.isNotEmpty()) return custom
        }
        return DEFAULT_DOH_ENDPOINTS
    }

    private fun detectInterfaceCapabilities(): Pair<Boolean, Boolean> {
        var hasV4 = false
        var hasV6 = false
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return true to false
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.interfaceAddresses) {
                    val inet = addr.address ?: continue
                    if (inet.isLoopbackAddress || inet.isLinkLocalAddress || inet.isMulticastAddress) continue
                    when (inet) {
                        is Inet4Address -> hasV4 = true
                        is Inet6Address -> hasV6 = true
                    }
                }
            }
        }
        return if (!hasV4 && !hasV6) true to false else hasV4 to hasV6
    }

    private fun orderByPreference(addresses: List<InetAddress>, preferIpv6: Boolean): List<InetAddress> =
        addresses.sortedBy { addr ->
            when {
                preferIpv6 && addr is Inet6Address -> 0
                !preferIpv6 && addr is Inet4Address -> 0
                else -> 1
            }
        }

    private fun isIpLiteral(host: String): Boolean {
        if (host.contains(':')) return true
        val parts = host.split('.')
        return parts.size == 4 && parts.all { p -> p.toIntOrNull()?.let { it in 0..255 } == true }
    }

    companion object {
        const val TYPE_A = 1
        const val TYPE_CNAME = 5
        const val TYPE_AAAA = 28
        private const val DOH_TIMEOUT_MS = 5_000L
        private const val MAX_CNAME_DEPTH = 4
        private const val DNS_MESSAGE_MIME = "application/dns-message"
        private val DNS_MESSAGE_MEDIA_TYPE = DNS_MESSAGE_MIME.toMediaType()

        val DEFAULT_DOH_ENDPOINTS: List<String> = listOf(
            "https://1.1.1.1/dns-query",
            "https://1.0.0.1/dns-query",
            "https://8.8.8.8/dns-query",
            "https://8.8.4.4/dns-query",
        )

        fun parseCustomDohUrls(raw: String): List<String> =
            raw.split(',', '\n')
                .map { it.trim() }
                .filter { url -> url.toHttpUrlOrNull()?.isHttps == true }
                .distinct()
    }
}

/**
 * Minimal, pure-Kotlin RFC 1035 DNS wire codec for DoH (A, AAAA, CNAME).
 */
internal object DnsWireCodec {

    data class DnsAnswer(
        val rcode: Int,
        val addresses: List<InetAddress>,
        val cnameTarget: String?,
        val minTtlSeconds: Long,
    )

    fun encodeQuery(domain: String, qType: Int): ByteArray {
        val out = ByteArrayOutputStream(64)
        // Header: ID=0 (recommended for DoH caching), Flags=0x0100 (RD=1), QDCOUNT=1
        out.write(0x00)
        out.write(0x00)
        out.write(0x01)
        out.write(0x00)
        out.write(0x00)
        out.write(0x01)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)

        for (label in domain.trim().trimEnd('.').split('.')) {
            if (label.isEmpty()) continue
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size and 0x3F)
            out.write(bytes)
        }
        out.write(0x00) // Root terminator
        out.write((qType shr 8) and 0xFF)
        out.write(qType and 0xFF)
        // QCLASS = IN (1)
        out.write(0x00)
        out.write(0x01)
        return out.toByteArray()
    }

    fun decodeResponse(packet: ByteArray): DnsAnswer? {
        if (packet.size < 12) return null
        val rcode = packet[3].toInt() and 0x0F
        if (rcode != 0) return null // Only NOERROR yields addresses

        val qdCount = readU16(packet, 4)
        val anCount = readU16(packet, 6)
        var offset = 12

        // Skip questions
        repeat(qdCount) {
            offset = skipName(packet, offset)
            if (offset < 0 || offset + 4 > packet.size) return null
            offset += 4 // QTYPE + QCLASS
        }

        val addresses = mutableListOf<InetAddress>()
        var cname: String? = null
        var minTtl = Long.MAX_VALUE

        repeat(anCount) {
            offset = skipName(packet, offset)
            if (offset < 0 || offset + 10 > packet.size) return@repeat
            val type = readU16(packet, offset)
            val rrClass = readU16(packet, offset + 2)
            val ttl = readU32(packet, offset + 4)
            val rdLength = readU16(packet, offset + 8)
            offset += 10
            if (offset + rdLength > packet.size) return@repeat

            if (rrClass == 1) {
                when (type) {
                    DohDnsResolver.TYPE_A -> if (rdLength == 4) {
                        val raw = packet.copyOfRange(offset, offset + 4)
                        runCatching { InetAddress.getByAddress(raw) }.getOrNull()?.let {
                            addresses += it
                            if (ttl < minTtl) minTtl = ttl
                        }
                    }
                    DohDnsResolver.TYPE_AAAA -> if (rdLength == 16) {
                        val raw = packet.copyOfRange(offset, offset + 16)
                        runCatching { InetAddress.getByAddress(raw) }.getOrNull()?.let {
                            addresses += it
                            if (ttl < minTtl) minTtl = ttl
                        }
                    }
                    DohDnsResolver.TYPE_CNAME -> if (cname == null) {
                        cname = readName(packet, offset)
                    }
                }
            }
            offset += rdLength
        }

        return DnsAnswer(
            rcode = rcode,
            addresses = addresses,
            cnameTarget = cname,
            minTtlSeconds = if (minTtl == Long.MAX_VALUE) 60L else minTtl,
        )
    }

    private fun readU16(buf: ByteArray, pos: Int): Int =
        ((buf[pos].toInt() and 0xFF) shl 8) or (buf[pos + 1].toInt() and 0xFF)

    private fun readU32(buf: ByteArray, pos: Int): Long =
        ((buf[pos].toLong() and 0xFFL) shl 24) or
            ((buf[pos + 1].toLong() and 0xFFL) shl 16) or
            ((buf[pos + 2].toLong() and 0xFFL) shl 8) or
            (buf[pos + 3].toLong() and 0xFFL)

    private fun skipName(buf: ByteArray, start: Int): Int {
        var pos = start
        var steps = 0
        while (pos < buf.size && steps++ < 128) {
            val len = buf[pos].toInt() and 0xFF
            if (len == 0) return pos + 1
            if ((len and 0xC0) == 0xC0) return pos + 2
            pos += 1 + len
        }
        return -1
    }

    private fun readName(buf: ByteArray, start: Int): String? {
        val sb = StringBuilder()
        var pos = start
        var jumps = 0
        while (pos < buf.size && jumps++ < 32) {
            val len = buf[pos].toInt() and 0xFF
            if (len == 0) break
            if ((len and 0xC0) == 0xC0) {
                if (pos + 1 >= buf.size) return null
                pos = ((len and 0x3F) shl 8) or (buf[pos + 1].toInt() and 0xFF)
                continue
            }
            pos++
            if (pos + len > buf.size) return null
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(String(buf, pos, len, Charsets.US_ASCII))
            pos += len
        }
        return sb.toString().takeIf { it.isNotEmpty() }
    }
}
