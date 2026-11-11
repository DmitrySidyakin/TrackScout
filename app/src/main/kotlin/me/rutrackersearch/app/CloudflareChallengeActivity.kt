package me.rutrackersearch.app

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import flow.network.impl.CloudflareChallengeController
import kotlinx.coroutines.launch
import me.rutrackersearch.app.webview.WebViewProxy
import javax.inject.Inject

/**
 * Opens a rutracker.org page blocked by a Cloudflare check so the user can pass it.
 *
 * The WebView shares its [CookieManager] with the app's network requests, so the clearance
 * cookies Cloudflare sets here are reused by them. Closes once a loaded page is no longer
 * a Cloudflare check and reports to [CloudflareChallengeController] when finished.
 */
@AndroidEntryPoint
class CloudflareChallengeActivity : ComponentActivity() {

    @Inject
    lateinit var cloudflareChallengeController: CloudflareChallengeController

    @Inject
    lateinit var webViewProxy: WebViewProxy

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(ExtraUrl)
        if (url == null) {
            finish()
            return
        }
        setTitle(R.string.cloudflare_challenge_title)
        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webViewClient = object : WebViewClient() {
                private var proxyAuthAttempts = 0

                override fun onReceivedHttpAuthRequest(
                    view: WebView,
                    handler: HttpAuthHandler,
                    host: String?,
                    realm: String?,
                ) {
                    val attempt = proxyAuthAttempts++
                    if (!webViewProxy.onReceivedHttpAuthRequest(handler, host, attempt)) {
                        super.onReceivedHttpAuthRequest(view, handler, host, realm)
                    }
                }

                override fun onPageFinished(view: WebView, url: String?) {
                    proxyAuthAttempts = 0
                    view.evaluateJavascript(ChallengeCheckScript) { isChallenge ->
                        if (isChallenge == "false" && !isFinishing) {
                            onChallengePassed()
                        }
                    }
                }
            }
        }
        ViewCompat.setOnApplyWindowInsetsListener(webView) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setContentView(webView)
        if (savedInstanceState == null) {
            lifecycleScope.launch {
                // The check passed has to come from the proxy's address, as the app's requests do.
                webViewProxy.awaitApplied()
                webView.loadUrl(url)
            }
        } else {
            webView.restoreState(savedInstanceState)
        }
    }

    private fun onChallengePassed() {
        CookieManager.getInstance().flush()
        Toast.makeText(this, R.string.cloudflare_challenge_passed, Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.destroy()
        }
        if (isFinishing) {
            cloudflareChallengeController.onChallengeFinished()
        }
        super.onDestroy()
    }

    companion object {
        private const val ExtraUrl = "url"
        private const val ChallengeCheckScript = "(function() { " +
            "return !!window._cf_chl_opt || !!document.getElementById('challenge-form'); " +
            "})()"

        fun intent(context: Context, url: String): Intent {
            return Intent(context, CloudflareChallengeActivity::class.java).putExtra(ExtraUrl, url)
        }
    }
}
