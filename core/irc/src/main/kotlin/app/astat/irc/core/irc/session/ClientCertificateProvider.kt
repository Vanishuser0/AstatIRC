package app.astat.irc.core.irc.session

import javax.net.ssl.KeyManager

/**
 * Abstraction for resolving TLS client certificates (e.g. Android KeyChain aliases)
 * without coupling :core:irc to Android framework classes.
 */
interface ClientCertificateProvider {
    fun keyManagersForAlias(alias: String): Array<KeyManager>?
}

object NoOpClientCertificateProvider : ClientCertificateProvider {
    override fun keyManagersForAlias(alias: String): Array<KeyManager>? = null
}
