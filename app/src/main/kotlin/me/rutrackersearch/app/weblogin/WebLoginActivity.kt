package me.rutrackersearch.app.weblogin

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.rutrackersearch.app.R
import javax.inject.Inject

/**
 * Shows the [WebLoginServiceImpl] login page while Cloudflare checks the browser, so the user
 * can pass the check, or while the user signs in on the page itself (see
 * [WebLoginServiceImpl.manualSignIn]). Closes as soon as the page no longer has to be shown.
 */
@AndroidEntryPoint
class WebLoginActivity : ComponentActivity() {

    @Inject
    lateinit var webLoginService: WebLoginServiceImpl

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val webView = webLoginService.attach(this)
        if (webView == null || !webLoginService.showPage.value) {
            finish()
            return
        }
        ViewCompat.setOnApplyWindowInsetsListener(webView) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setContentView(webView)
        lifecycleScope.launch {
            webLoginService.manualSignIn.first { manualSignIn -> manualSignIn }
            Toast.makeText(this@WebLoginActivity, R.string.web_login_manual_hint, Toast.LENGTH_LONG)
                .show()
        }
        lifecycleScope.launch {
            webLoginService.showPage.first { showPage -> !showPage }
            finish()
        }
    }

    override fun onDestroy() {
        webLoginService.detach()
        if (isFinishing) {
            webLoginService.onPageClosed()
        }
        super.onDestroy()
    }
}
