package flow.network.impl

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebSettings
import dagger.hilt.android.qualifiers.ApplicationContext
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
) : Interceptor {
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
        val response = chain.proceed(builder.build())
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
        val ChallengeStatusCodes = setOf(403, 503)
        val CloudflareCookiePrefixes = listOf("cf_", "__cf")
    }
}
