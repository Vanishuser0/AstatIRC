package app.astat.irc.core.irc.auth

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ScramSha256AuthenticatorTest {

    @Test
    fun `builds client first and processes server challenge cleanly`() {
        val client = ScramSha256Authenticator(
            username = "astat=user,1",
            password = "pencil-password",
            clientNonce = "rOprNGfwEbeRWgbNEkqO",
        )
        assertThat(client.buildClientFirstMessage())
            .isEqualTo("n,,n=astat=3Duser=2C1,r=rOprNGfwEbeRWgbNEkqO")

        val serverFirst = "r=rOprNGfwEbeRWgbNEkqO%hvYDpWUa2RaTCAfuxFIlj)hNlF\$k0,s=W22ZaJ0SNY7soEsUEjb6gQ==,i=4096"
        val clientFinal = client.processServerFirstAndBuildClientFinal(serverFirst)

        assertThat(clientFinal).startsWith("c=biws,r=rOprNGfwEbeRWgbNEkqO%hvYDpWUa2RaTCAfuxFIlj)hNlF\$k0,p=")
        assertThat(client.verifyServerFinal("e=invalid")).isFalse()
    }
}
