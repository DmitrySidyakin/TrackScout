package me.rutrackersearch.app.webview

import android.webkit.HttpAuthHandler
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import flow.domain.usecase.ObserveSettingsUseCase
import flow.logger.api.LoggerFactory
import flow.models.settings.Proxy
import flow.models.settings.ProxyType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Routes the app's WebViews (web login, Cloudflare check) through the proxy configured for the
 * app's own requests.
 *
 * Cloudflare binds a passed check to the IP address it was passed from, so a check passed in a
 * WebView that bypasses the proxy doesn't let the app's proxied requests through. Proxy
 * authentication is supported for HTTP proxies only: WebView has no SOCKS authentication.
 */
@Singleton
class WebViewProxy @Inject constructor(
    private val observeSettingsUseCase: ObserveSettingsUseCase,
    loggerFactory: LoggerFactory,
) {
    private val logger = loggerFactory.get("WebViewProxy")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val applied = MutableStateFlow(false)

    @Volatile
    private var proxy: Proxy? = null

    private val isSupported: Boolean by lazy {
        runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE) }
            .getOrDefault(false)
    }

    fun setup() {
        if (!isSupported) {
            logger.d { "WebView proxy override is not supported" }
            applied.value = true
            return
        }
        scope.launch {
            observeSettingsUseCase()
                .map { settings -> settings.proxy.takeIf(::isUsable) }
                .distinctUntilChanged()
                .collect(::apply)
        }
    }

    /** Waits until the current proxy settings are applied, so a page doesn't bypass them. */
    suspend fun awaitApplied() {
        withTimeoutOrNull(ApplyTimeoutMillis) { applied.first { it } }
    }

    /**
     * Answers a WebView's authentication request from the proxy with the configured credentials.
     * [attempt] counts the requests during the current page load: the credentials are offered
     * once, so wrong ones don't make the WebView ask again and again.
     */
    fun onReceivedHttpAuthRequest(handler: HttpAuthHandler, host: String?, attempt: Int): Boolean {
        val proxy = proxy ?: return false
        if (attempt > 0 || proxy.username.isBlank() || !host.equals(proxy.host, ignoreCase = true)) {
            return false
        }
        handler.proceed(proxy.username, proxy.password)
        return true
    }

    private fun apply(proxy: Proxy?) {
        applied.value = false
        this.proxy = proxy
        val controller = ProxyController.getInstance()
        val onApplied = Runnable {
            applied.value = true
            logger.d { if (proxy != null) "Proxy applied" else "Proxy cleared" }
        }
        runCatching {
            if (proxy != null) {
                val config = ProxyConfig.Builder()
                    .addProxyRule(proxyRule(proxy))
                    .build()
                controller.setProxyOverride(config, Runnable::run, onApplied)
            } else {
                controller.clearProxyOverride(Runnable::run, onApplied)
            }
        }.onFailure { error ->
            logger.e(error) { "Could not apply the proxy to WebView" }
            applied.value = true
        }
    }

    private fun proxyRule(proxy: Proxy): String {
        val host = if (':' in proxy.host) "[${proxy.host}]" else proxy.host
        return when (proxy.type) {
            ProxyType.HTTP -> "http://$host:${proxy.port}"
            // Chromium reads the socks:// scheme as SOCKS5.
            ProxyType.SOCKS -> "socks://$host:${proxy.port}"
        }
    }

    private fun isUsable(proxy: Proxy): Boolean {
        return proxy.enabled && proxy.host.isNotBlank() && proxy.port in 1..65535
    }

    private companion object {
        const val ApplyTimeoutMillis = 5_000L
    }
}
