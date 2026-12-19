package app.astat.irc.core.irc.net

import java.net.Inet4Address
import java.net.InetAddress

interface HostAddressResolver {
    suspend fun resolve(host: String): List<InetAddress>
    fun clearCache() = Unit
}

object SystemHostAddressResolver : HostAddressResolver {
    override suspend fun resolve(host: String): List<InetAddress> =
        InetAddress.getAllByName(host)
            .sortedBy { addr -> if (addr is Inet4Address) 0 else 1 }
}
