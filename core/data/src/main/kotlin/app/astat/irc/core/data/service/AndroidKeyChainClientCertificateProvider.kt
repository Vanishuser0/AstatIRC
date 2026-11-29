package app.astat.irc.core.data.service

import android.content.Context
import android.security.KeyChain
import app.astat.irc.core.irc.session.ClientCertificateProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.Socket
import java.security.Principal
import java.security.PrivateKey
import java.security.cert.X509Certificate
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.KeyManager
import javax.net.ssl.X509ExtendedKeyManager

@Singleton
class AndroidKeyChainClientCertificateProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ClientCertificateProvider {

    override fun keyManagersForAlias(alias: String): Array<KeyManager>? {
        val cleanAlias = alias.trim()
        if (cleanAlias.isEmpty()) return null

        val privateKey = KeyChain.getPrivateKey(context, cleanAlias) ?: return null
        val certChain = KeyChain.getCertificateChain(context, cleanAlias) ?: return null

        val keyManager = object : X509ExtendedKeyManager() {
            override fun getClientAliases(keyType: String?, issuers: Array<out Principal>?): Array<String> =
                arrayOf(cleanAlias)

            override fun chooseClientAlias(
                keyType: Array<out String>?,
                issuers: Array<out Principal>?,
                socket: Socket?,
            ): String = cleanAlias

            override fun getServerAliases(keyType: String?, issuers: Array<out Principal>?): Array<String>? = null

            override fun chooseServerAlias(
                keyType: String?,
                issuers: Array<out Principal>?,
                socket: Socket?,
            ): String? = null

            override fun getCertificateChain(requestedAlias: String?): Array<X509Certificate>? =
                if (requestedAlias == cleanAlias) certChain else null

            override fun getPrivateKey(requestedAlias: String?): PrivateKey? =
                if (requestedAlias == cleanAlias) privateKey else null
        }
        return arrayOf(keyManager)
    }
}
