package flow.login

import flow.models.auth.SignInPageException
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

class LoginErrorTest {
    @Test
    fun `unresolved site is blocked`() {
        val error = UnknownHostException("Unable to resolve host \"rutracker.org\"")
        assertEquals(LoginError.SiteBlocked, error.toLoginError(isOnline = true))
    }

    @Test
    fun `broken tls is blocked`() {
        val error = SSLException("Unable to parse TLS packet header")
        assertEquals(LoginError.SiteBlocked, error.toLoginError(isOnline = true))
    }

    @Test
    fun `wrapped connection error is blocked`() {
        val error = IOException("Request failed", UnknownHostException())
        assertEquals(LoginError.SiteBlocked, error.toLoginError(isOnline = true))
    }

    @Test
    fun `connection error without network is no internet`() {
        assertEquals(LoginError.NoInternet, UnknownHostException().toLoginError(isOnline = false))
        assertEquals(LoginError.NoInternet, SocketTimeoutException().toLoginError(isOnline = false))
    }

    @Test
    fun `timeout is site not responding`() {
        assertEquals(
            LoginError.SiteNotResponding,
            SocketTimeoutException().toLoginError(isOnline = true),
        )
    }

    @Test
    fun `sign in page failures`() {
        fun error(reason: SignInPageException.Reason) = SignInPageException(reason, "")
        assertEquals(
            LoginError.CheckClosed,
            error(SignInPageException.Reason.Closed).toLoginError(isOnline = true),
        )
        assertEquals(
            LoginError.Timeout,
            error(SignInPageException.Reason.Timeout).toLoginError(isOnline = false),
        )
        assertEquals(
            LoginError.UnexpectedPage,
            error(SignInPageException.Reason.UnexpectedPage).toLoginError(isOnline = true),
        )
    }

    @Test
    fun `other errors are unknown`() {
        assertEquals(LoginError.Unknown, IllegalStateException().toLoginError(isOnline = true))
    }
}
