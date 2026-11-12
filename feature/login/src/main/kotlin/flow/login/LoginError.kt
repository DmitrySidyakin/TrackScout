package flow.login

import androidx.annotation.StringRes
import flow.models.auth.SignInPageException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** Why signing in failed, in terms the user can act on. */
internal enum class LoginError(@StringRes val messageRes: Int) {
    NoInternet(R.string.login_error_no_internet),
    SiteBlocked(R.string.login_error_site_blocked),
    SiteNotResponding(R.string.login_error_site_not_responding),
    CheckClosed(R.string.login_error_check_closed),
    Timeout(R.string.login_error_timeout),
    UnexpectedPage(R.string.login_error_unexpected_page),
    Unknown(R.string.login_error_unknown),
}

/**
 * Maps a sign-in failure to a [LoginError]. [isOnline] tells whether the device has a network at
 * all: without one, every connection error just means there is no internet.
 */
internal fun Throwable.toLoginError(isOnline: Boolean): LoginError {
    val causes = generateSequence(this) { error -> error.cause?.takeUnless { it === error } }
        .take(MaxCauses)
        .toList()
    causes.firstNotNullOfOrNull { it as? SignInPageException }?.let { error ->
        return when (error.reason) {
            SignInPageException.Reason.Closed -> LoginError.CheckClosed
            SignInPageException.Reason.Timeout -> LoginError.Timeout
            SignInPageException.Reason.UnexpectedPage -> LoginError.UnexpectedPage
        }
    }
    return when {
        causes.any { it.isConnectionError() || it is InterruptedIOException } && !isOnline -> {
            LoginError.NoInternet
        }
        // The site's address is not resolved, the connection is refused or reset, or something
        // other than the site answers it: the usual ways networks block rutracker.org.
        causes.any { it.isConnectionError() } -> LoginError.SiteBlocked
        causes.any { it is InterruptedIOException } -> LoginError.SiteNotResponding
        else -> LoginError.Unknown
    }
}

private fun Throwable.isConnectionError(): Boolean {
    return this is UnknownHostException ||
        this is SSLException ||
        this is ConnectException ||
        this is NoRouteToHostException ||
        this is SocketException
}

private const val MaxCauses = 10
