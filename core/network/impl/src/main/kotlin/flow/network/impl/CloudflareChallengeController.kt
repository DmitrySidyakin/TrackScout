package flow.network.impl

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tracks Cloudflare browser checks that block rutracker.org requests.
 *
 * [CloudflareInterceptor] reports a check via [onChallenge]; the UI observes [pendingChallenge],
 * opens the page in a WebView for the user to pass the check and reports back via
 * [onChallengeShown] and [onChallengeFinished]. While a check is shown, further reports are
 * ignored so parallel requests don't open several WebViews.
 */
@Singleton
class CloudflareChallengeController @Inject constructor() {
    private val pending = MutableStateFlow<String?>(null)

    @Volatile
    private var inProgress = false

    /** URL of the page that triggered the check, or null when nothing is waiting to be shown. */
    val pendingChallenge: StateFlow<String?> = pending.asStateFlow()

    internal fun onChallenge(url: String) {
        if (!inProgress) {
            pending.compareAndSet(null, url)
        }
    }

    fun onChallengeShown() {
        inProgress = true
        pending.value = null
    }

    fun onChallengeFinished() {
        inProgress = false
    }
}
