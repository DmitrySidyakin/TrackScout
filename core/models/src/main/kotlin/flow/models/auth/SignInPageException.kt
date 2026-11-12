package flow.models.auth

import java.io.IOException

/** Signing in on the site's login page in a browser failed for [reason]. */
class SignInPageException(val reason: Reason, message: String) : IOException(message) {
    enum class Reason {
        /** The user closed the shown page: a Cloudflare check or the manual sign in. */
        Closed,

        /** Signing in did not finish in time. */
        Timeout,

        /** The site answered with a page that is not its login page or its result. */
        UnexpectedPage,
    }
}
