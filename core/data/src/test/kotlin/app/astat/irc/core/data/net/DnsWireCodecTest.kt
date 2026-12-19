package app.astat.irc.core.data.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.Inet6Address

class DnsWireCodecTest {

    @Test
    fun `encodes standard RFC 1035 query with RD flag and IN class`() {
        val packet = DnsWireCodec.encodeQuery("irc.libera.chat", DohDnsResolver.TYPE_A)
        // Header: 12 bytes, Flags = 0x0100, QDCOUNT = 1
        assertEquals(0x01.toByte(), packet[2])
        assertEquals(0x00.toByte(), packet[3])
        assertEquals(0x01.toByte(), packet[5])
        // Question labels: 3 "irc" 6 "libera" 4 "chat" 0
        assertEquals(3.toByte(), packet[12])
        // Trailing QTYPE=1 (A) and QCLASS=1 (IN)
        assertEquals(0x00.toByte(), packet[packet.size - 4])
        assertEquals(0x01.toByte(), packet[packet.size - 3])
        assertEquals(0x00.toByte(), packet[packet.size - 2])
        assertEquals(0x01.toByte(), packet[packet.size - 1])
    }

    @Test
    fun `decodes A, AAAA, and CNAME records with DNS compression pointers`() {
        val out = ByteArrayOutputStream()
        // Header: ID=0, Flags=0x8180 (QR=1, RD=1, RA=1, RCODE=0), QD=1, AN=3, NS=0, AR=0
        out.write(byteArrayOf(0x00, 0x00, 0x81.toByte(), 0x80.toByte(), 0x00, 0x01, 0x00, 0x03, 0x00, 0x00, 0x00, 0x00))
        // Question at offset 12: 7 "example" 3 "org" 0, QTYPE=1, QCLASS=1
        out.write(byteArrayOf(7))
        out.write("example".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(3))
        out.write("org".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0, 0, 1, 0, 1))

        // Answer 1: pointer to offset 12 (0xC0 0x0C), TYPE=A (1), CLASS=IN (1), TTL=120, RDLEN=4, 93.184.216.34
        out.write(byteArrayOf(0xC0.toByte(), 0x0C, 0, 1, 0, 1, 0, 0, 0, 120, 0, 4, 93, 184.toByte(), 216.toByte(), 34))

        // Answer 2: pointer to offset 12, TYPE=AAAA (28), CLASS=IN (1), TTL=60, RDLEN=16, 2606:2800:220:1::1
        out.write(byteArrayOf(0xC0.toByte(), 0x0C, 0, 28, 0, 1, 0, 0, 0, 60, 0, 16))
        out.write(
            byteArrayOf(
                0x26, 0x06, 0x28, 0x00, 0x02, 0x20, 0x00, 0x01,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01,
            ),
        )

        // Answer 3: pointer to offset 12, TYPE=CNAME (5), CLASS=IN (1), TTL=300, RDLEN=7, 3 "irc" + ptr 12
        out.write(byteArrayOf(0xC0.toByte(), 0x0C, 0, 5, 0, 1, 0, 0, 1, 44, 0, 6, 3))
        out.write("irc".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0xC0.toByte(), 0x0C))

        val decoded = DnsWireCodec.decodeResponse(out.toByteArray())
        assertNotNull(decoded)
        assertEquals(0, decoded!!.rcode)
        assertEquals(2, decoded.addresses.size)
        assertTrue(decoded.addresses[0] is Inet4Address)
        assertEquals("93.184.216.34", decoded.addresses[0].hostAddress)
        assertTrue(decoded.addresses[1] is Inet6Address)
        assertEquals("irc.example.org", decoded.cnameTarget)
        assertEquals(60L, decoded.minTtlSeconds)
    }

    @Test
    fun `parses only valid HTTPS custom DoH endpoints`() {
        val urls = DohDnsResolver.parseCustomDohUrls(
            """
            https://dns.quad9.net/dns-query, http://insecure.example/dns-query
            https://1.1.1.1/dns-query
            not-a-url
            https://dns.quad9.net/dns-query
            """.trimIndent(),
        )
        assertEquals(
            listOf("https://dns.quad9.net/dns-query", "https://1.1.1.1/dns-query"),
            urls,
        )
    }
}
