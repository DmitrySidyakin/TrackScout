package flow.network.impl

import android.content.Context
import android.content.pm.ApplicationInfo
import android.webkit.CookieManager
import android.webkit.WebSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import flow.logger.api.LoggerFactory
import flow.network.api.CloudflareChallengeException
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import javax.inject.Inject

/**
 * Lets rutracker.org requests reuse a Cloudflare check passed by the user in a WebView.
 *
 * Cloudflare binds its clearance cookies to the browser's User-Agent, so requests are sent
 * with the WebView's User-Agent and the Cloudflare cookies stored by the WebView
 * [CookieManager]. When a response is still a Cloudflare check, it is reported to
 * [CloudflareChallengeController] and the request fails with [CloudflareChallengeException].
 */
internal class CloudflareInterceptor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val challengeController: CloudflareChallengeController,
    loggerFactory: LoggerFactory,
) : Interceptor {
    private val logger = loggerFactory.get("FlowAuth")

    /** Debuggable builds log rutracker responses and the app's address, to diagnose sign in. */
    private val diagnostics: Boolean by lazy {
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    }

    private val userAgent: String? by lazy {
        runCatching { WebSettings.getDefaultUserAgent(context) }.getOrNull()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!request.url.isRutracker()) {
            return chain.proceed(request)
        }
        val builder = request.newBuilder()
        userAgent?.let { builder.header(UserAgentHeader, it) }
        cloudflareCookies(request.url)?.let { cloudflareCookies ->
            val cookies = request.header(CookieHeader)?.takeIf(String::isNotBlank)
            val merged = listOfNotNull(cookies, cloudflareCookies).joinToString("; ")
            builder.header(CookieHeader, merged)
        }
        if (diagnostics && request.isLogin()) {
            logAddress(chain)
        }
        val response = chain.proceed(builder.build())
        if (diagnostics) {
            logResponse(request, response)
        }
        if (response.isCloudflareChallenge()) {
            response.close()
            // A blocked login is retried by signing in on the site's login page in a WebView
            // (see WebLoginService), so it doesn't need a separate check page.
            if (!request.isLogin()) {
                // The WebView can only repeat a GET; other requests open the forum index.
                val challengeUrl = if (request.method == "GET") request.url.toString() else IndexUrl
                challengeController.onChallenge(challengeUrl)
            }
            throw CloudflareChallengeException(request.url.toString())
        }
        return response
    }

    /** Logs the address Cloudflare sees the app's requests come from. */
    private fun logAddress(chain: Interceptor.Chain) {
        runCatching {
            val trace = Request.Builder().url(TraceUrl).build()
            chain.proceed(trace).use { response ->
                val ip = response.body.string().lineSequence().firstOrNull { it.startsWith("ip=") }
                logger.d { "app request address: $ip" }
            }
        }.onFailure { error -> logger.d(error) { "app request address: unknown" } }
    }

    private fun logResponse(request: Request, response: Response) {
        logger.d {
            val page = if (request.isLogin() || response.code != 200) {
                runCatching { response.peekBody(PeekBytes).string() }.getOrDefault("")
                    .replace(Regex("<script[\\s\\S]*?</script>|<style[\\s\\S]*?</style>"), " ")
                    .replace(Regex("<[^>]+>"), " ")
                    .replace(Regex("\\s+"), " ")
                    .take(LoggedPageChars)
            } else {
                ""
            }
            "app ${request.method} ${request.url.encodedPath}: ${response.code}" +
                " cf-mitigated=${response.header(CloudflareMitigatedHeader)}" +
                " cf-ray=${response.header("cf-ray")}" +
                " challenge=${response.isCloudflareChallenge()} $page"
        }
    }

    private fun Request.isLogin(): Boolean {
        return method == "POST" && url.encodedPath.endsWith(LoginPath)
    }

    private fun HttpUrl.isRutracker(): Boolean {
        return host == RutrackerHost || host.endsWith(".$RutrackerHost")
    }

    private fun cloudflareCookies(url: HttpUrl): String? {
        return runCatching { CookieManager.getInstance().getCookie(url.toString()) }
            .getOrNull()
            ?.split(';')
            ?.map(String::trim)
            ?.filter { cookie -> CloudflareCookiePrefixes.any(cookie::startsWith) }
            ?.takeIf(List<String>::isNotEmpty)
            ?.joinToString("; ")
    }

    private fun Response.isCloudflareChallenge(): Boolean {
        if (header(CloudflareMitigatedHeader) == "challenge") {
            return true
        }
        return code in ChallengeStatusCodes &&
            header("Server").orEmpty().contains("cloudflare", ignoreCase = true) &&
            peekBody(ChallengeBodyPeekBytes).string().contains(ChallengeBodyMarker)
    }

    private companion object {
        const val RutrackerHost = "rutracker.org"
        const val IndexUrl = "https://rutracker.org/forum/index.php"
        const val LoginPath = "/login.php"
        const val UserAgentHeader = "User-Agent"
        const val CookieHeader = "Cookie"
        const val CloudflareMitigatedHeader = "cf-mitigated"
        const val ChallengeBodyMarker = "_cf_chl_opt"
        const val ChallengeBodyPeekBytes = 64L * 1024
        const val TraceUrl = "https://rutracker.org/cdn-cgi/trace"
        const val PeekBytes = 256L * 1024
        const val LoggedPageChars = 400
        val ChallengeStatusCodes = setOf(403, 503)
        val CloudflareCookiePrefixes = listOf("cf_", "__cf")
    }
}
