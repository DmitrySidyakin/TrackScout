package me.rutrackersearch.app.weblogin

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.MutableContextWrapper
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import dagger.hilt.android.qualifiers.ApplicationContext
import flow.auth.api.WebLoginResult
import flow.auth.api.WebLoginService
import flow.logger.api.LoggerFactory
import flow.models.auth.Captcha
import flow.models.auth.SignInPageException
import flow.models.auth.SignInPageException.Reason.Closed
import flow.models.auth.SignInPageException.Reason.Timeout
import flow.models.auth.SignInPageException.Reason.UnexpectedPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import me.rutrackersearch.app.webview.WebViewProxy
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Signs in on the rutracker.org login page in an off-screen WebView.
 *
 * The credentials entered in the app are filled into the site's form and submitted, so the user
 * enters them once. The page is only shown, in [WebLoginActivity], while Cloudflare checks the
 * browser. The page stays loaded after a captcha is reported, so its answer is submitted on the
 * same page. The session cookie is read from the WebView [CookieManager].
 */
@Singleton
class WebLoginServiceImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val webViewProxy: WebViewProxy,
    loggerFactory: LoggerFactory,
) : WebLoginService {
    private val logger = loggerFactory.get("FlowAuth")
    private val mutex = Mutex()
    private val pageEvents = Channel<PageEvent>(Channel.CONFLATED)
    private val mutableShowPage = MutableStateFlow(false)
    private val webViewContext = MutableContextWrapper(context)
    private var webView: WebView? = null
    private val mutableManualSignIn = MutableStateFlow(false)
    private var lastPage: PageState? = null
    private var lastLoadChecked = false
    private var interruptedSubmits = 0
    private var rejectedCaptchaAnswers = 0

    /** Whether the page has to be shown to the user: a Cloudflare check or a manual sign in. */
    val showPage: StateFlow<Boolean> = mutableShowPage.asStateFlow()

    /** Whether the user is asked to sign in on the shown page, see [manualSignIn]. */
    val manualSignIn: StateFlow<Boolean> = mutableManualSignIn.asStateFlow()

    override suspend fun login(
        username: String,
        password: String,
        captchaCode: String?,
        captchaValue: String?,
    ): WebLoginResult = withContext(Dispatchers.Main.immediate) {
        mutex.withLock {
            try {
                webViewProxy.awaitApplied()
                withTimeoutOrNull(LoginTimeoutMillis) {
                    signIn(username, password, captchaCode, captchaValue)
                } ?: throw SignInPageException(Timeout, "Signing in on the site timed out")
            } finally {
                mutableShowPage.value = false
            }
        }
    }

    private suspend fun signIn(
        username: String,
        password: String,
        captchaCode: String?,
        captchaValue: String?,
    ): WebLoginResult {
        val webView = webView()
        val lastPage = lastPage
        val isCaptchaAnswer = captchaValue != null && lastPage?.captcha?.code == captchaCode
        if (!isCaptchaAnswer) rejectedCaptchaAnswers = 0
        var loginPage = if (isCaptchaAnswer && lastPage != null) {
            lastPage
        } else {
            loadPage { webView.loadUrl(LoginUrl) }
        }
        if (loginPage.userId != null) {
            // The WebView still has a session from an earlier sign in.
            if (loginPage.username.equals(username, ignoreCase = true)) {
                return success(loginPage)
            }
            ExpiredSessionCookies.forEach { CookieManager.getInstance().setCookie(ForumUrl, it) }
            loginPage = loadPage { webView.loadUrl(LoginUrl) }
            if (loginPage.userId != null) {
                throw SignInPageException(UnexpectedPage, "Could not sign out the site's previous user")
            }
        }
        if (!loginPage.hasLoginForm) {
            throw SignInPageException(UnexpectedPage, "No login form on the site's login page")
        }
        var submitScript = submitScript(username, password, captchaCode, captchaValue)
        var page = loadPage { webView.evaluateJavascript(submitScript, null) }
        if (lastLoadChecked && page.userId == null && page.hasLoginForm && !page.wrongCredentials) {
            // Cloudflare checked the browser on submitting the form, and the site's login page
            // was loaded again after the check instead of the form's result, so the credentials
            // and the captcha answer never reached the site.
            if (page.captcha == null) {
                // Nothing to ask the user for: submit again now that the check is passed.
                submitScript = submitScript(username, password, null, null)
                page = loadPage { webView.evaluateJavascript(submitScript, null) }
            } else if (++interruptedSubmits >= ManualSignInAfterInterruptions) {
                // The check keeps eating the form, and with it every captcha answer the user
                // enters in the app. Let the user finish signing in on the page itself.
                return manualSignIn(username, password)
            }
        }
        val captcha = page.captcha
        if (isCaptchaAnswer && page.userId == null && captcha != null && !page.wrongCredentials) {
            // The site asked for another captcha after an answer: the answer was wrong, or it
            // never reached the site in a way not recognised above. Don't keep the user answering
            // captchas in a loop, let them finish signing in on the page itself.
            logger.d { "WebView login: captcha answer rejected (${rejectedCaptchaAnswers + 1})" }
            if (++rejectedCaptchaAnswers >= ManualSignInAfterRejectedCaptchas) {
                return manualSignIn(username, password)
            }
        }
        return when {
            page.userId != null -> success(page)
            page.wrongCredentials -> WebLoginResult.WrongCredits(captcha)
            captcha != null -> WebLoginResult.CaptchaRequired(captcha)
            else -> throw SignInPageException(UnexpectedPage, "Unexpected page after submitting the login form")
        }
    }

    /**
     * Shows the login page with the credentials filled in and waits until the user signs in on
     * it, passing Cloudflare checks and answering the captcha on the page itself.
     */
    private suspend fun manualSignIn(username: String, password: String): WebLoginResult {
        val webView = webView()
        val fillScript = fillScript(username, password)
        logger.d { "WebView login: switching to manual sign in on the page" }
        mutableManualSignIn.value = true
        try {
            showPage()
            webView.evaluateJavascript(fillScript, null)
            while (true) {
                when (val event = pageEvents.receive()) {
                    is PageEvent.Closed -> throw SignInPageException(Closed, "Sign-in page was closed")
                    is PageEvent.Loaded -> {
                        val page = event.page
                        lastPage = page
                        when {
                            page.userId != null -> return success(page)
                            page.hasLoginForm -> webView.evaluateJavascript(fillScript, null)
                        }
                    }
                }
            }
        } finally {
            mutableManualSignIn.value = false
        }
    }

    private fun success(page: PageState): WebLoginResult.Success {
        val userId = requireNotNull(page.userId)
        val token = sessionCookie() ?: throw SignInPageException(UnexpectedPage, "No session cookie after sign in")
        lastPage = null
        interruptedSubmits = 0
        rejectedCaptchaAnswers = 0
        return WebLoginResult.Success(userId, token)
    }

    /**
     * Runs [load] and waits for the resulting page, showing it while it is a Cloudflare check.
     * [lastLoadChecked] tells whether a check was shown on the way.
     */
    private suspend fun loadPage(load: () -> Unit): PageState {
        while (pageEvents.tryReceive().isSuccess) Unit
        lastLoadChecked = false
        load()
        while (true) {
            when (val event = pageEvents.receive()) {
                is PageEvent.Closed -> throw SignInPageException(Closed, "Site check was closed")
                is PageEvent.Loaded -> if (event.page.challenge) {
                    lastLoadChecked = true
                    showPage()
                } else {
                    mutableShowPage.value = false
                    lastPage = event.page
                    return event.page
                }
            }
        }
    }

    private fun showPage() {
        if (!mutableShowPage.value) {
            mutableShowPage.value = true
            val intent = Intent(context, WebLoginActivity::class.java)
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Moves the WebView into [activity] while the page is shown. */
    internal fun attach(activity: Activity): WebView? {
        val webView = webView ?: return null
        webViewContext.baseContext = activity
        (webView.parent as? ViewGroup)?.removeView(webView)
        return webView
    }

    internal fun detach() {
        webView?.let { (it.parent as? ViewGroup)?.removeView(it) }
        webViewContext.baseContext = context
    }

    /** The user left the shown page before Cloudflare let the browser through. */
    internal fun onPageClosed() {
        if (mutableShowPage.value) {
            pageEvents.trySend(PageEvent.Closed)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun webView(): WebView = webView ?: WebView(webViewContext).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        CookieManager.getInstance().setAcceptCookie(true)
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
                view.evaluateJavascript(PageStateScript) { result ->
                    val page = parsePageState(result)
                    logger.d { "WebView page $url: $page" }
                    page ?: return@evaluateJavascript
                    pageEvents.trySend(PageEvent.Loaded(page))
                }
                view.evaluateJavascript(DiagnosticsScript, null)
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                if (request.isForMainFrame) {
                    logger.d { "WebView error ${request.url}: ${error.errorCode} ${error.description}" }
                }
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                errorResponse: WebResourceResponse,
            ) {
                if (request.isForMainFrame) {
                    logger.d { "WebView HTTP ${errorResponse.statusCode} ${request.url}" }
                }
            }
        }
        webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(message: ConsoleMessage): Boolean {
                // Only DiagnosticsScript's lines: the check page's scripts log a lot.
                val text = message.message()
                if (DiagnosticsPrefixes.any(text::startsWith)) {
                    logger.d { "WebView $text" }
                }
                return true
            }
        }
    }.also { webView = it }

    private fun sessionCookie(): String? {
        CookieManager.getInstance().flush()
        return CookieManager.getInstance().getCookie(ForumUrl)
            ?.split(';')
            ?.map(String::trim)
            ?.firstOrNull { it.startsWith("$SessionCookie=") }
    }

    private fun parsePageState(result: String?): PageState? {
        val json = runCatching { JSONObject(result.orEmpty()) }.getOrNull() ?: return null
        fun string(name: String): String? {
            return json.optString(name).takeUnless { json.isNull(name) || it.isBlank() }
        }
        val captchaSid = string("captchaSid")
        val captchaCode = string("captchaCode")
        val captchaUrl = string("captchaUrl")
        return PageState(
            challenge = json.optBoolean("challenge"),
            userId = string("userId"),
            username = string("username"),
            hasLoginForm = json.optBoolean("hasLoginForm"),
            captcha = if (captchaSid != null && captchaCode != null && captchaUrl != null) {
                Captcha(captchaSid, captchaCode, captchaUrl)
            } else {
                null
            },
            wrongCredentials = json.optBoolean("wrongCredentials"),
        )
    }

    private fun submitScript(
        username: String,
        password: String,
        captchaCode: String?,
        captchaValue: String?,
    ): String {
        val arguments = listOf(username, password, captchaCode, captchaValue)
            .joinToString(transform = JSONObject::quote)
        return "$SubmitFunction($arguments)"
    }

    private fun fillScript(username: String, password: String): String {
        val arguments = listOf(username, password).joinToString(transform = JSONObject::quote)
        return "$FillFunction($arguments)"
    }

    private data class PageState(
        val challenge: Boolean,
        val userId: String?,
        val username: String?,
        val hasLoginForm: Boolean,
        val captcha: Captcha?,
        val wrongCredentials: Boolean,
    )

    private sealed interface PageEvent {
        data class Loaded(val page: PageState) : PageEvent
        data object Closed : PageEvent
    }

    private companion object {
        const val LoginTimeoutMillis = 5 * 60 * 1000L
        const val ManualSignInAfterInterruptions = 2
        const val ManualSignInAfterRejectedCaptchas = 2
        const val ForumUrl = "https://rutracker.org/forum/"
        const val LoginUrl = "https://rutracker.org/forum/login.php"
        const val SessionCookie = "bb_session"
        val ExpiredSessionCookies = listOf("/forum/", "/").map { path ->
            "$SessionCookie=; Max-Age=0; Domain=.rutracker.org; Path=$path"
        }

        /** Logs the page's text and the address Cloudflare sees the WebView come from. */
        const val DiagnosticsScript = """(function() {
            var text = (document.body ? document.body.innerText : '').replace(/\s+/g, ' ');
            console.log('page "' + document.title + '": ' + text.substring(0, 400));
            fetch('/cdn-cgi/trace').then(function(r) { return r.text(); }).then(function(t) {
                var ip = /ip=.*/.exec(t);
                console.log('WebView address: ' + (ip ? ip[0] : t.substring(0, 100)));
            }).catch(function(e) { console.log('WebView address: unknown ' + e); });
        })()"""

        val DiagnosticsPrefixes = listOf("page \"", "WebView address")

        const val PageStateScript = """(function() {
            var user = document.getElementById('logged-in-username');
            var id = user && /[?&]u=(\d+)/.exec(user.getAttribute('href') || '');
            var username = user ? user.textContent.trim() : null;
            var captchaImage = document.querySelector('img[src*="/captcha/"]');
            var captchaSid = document.querySelector('input[name="cap_sid"]');
            var captchaCode = document.querySelector('input[name^="cap_code_"]');
            return {
                challenge: !!window._cf_chl_opt || !!document.getElementById('challenge-form'),
                userId: id ? id[1] : null,
                username: username,
                hasLoginForm: !!document.querySelector('input[name="login_username"]'),
                captchaUrl: captchaImage ? captchaImage.src : null,
                captchaSid: captchaSid ? captchaSid.value : null,
                captchaCode: captchaCode ? captchaCode.name : null,
                wrongCredentials: document.documentElement.innerHTML.indexOf('неверный пароль') >= 0
            };
        })()"""

        const val SubmitFunction = """(function(username, password, captchaCode, captchaValue) {
            var usernameInput = document.querySelector('input[name="login_username"]');
            if (!usernameInput) return false;
            var form = usernameInput.form;
            usernameInput.value = username;
            form.querySelector('input[name="login_password"]').value = password;
            if (captchaCode && captchaValue) {
                var captchaInput = form.querySelector('input[name="' + captchaCode + '"]');
                if (captchaInput) captchaInput.value = captchaValue;
            }
            var submit = form.querySelector('[name="login"]');
            if (submit) submit.click(); else form.submit();
            return true;
        })"""

        const val FillFunction = """(function(username, password) {
            var usernameInput = document.querySelector('input[name="login_username"]');
            if (!usernameInput) return false;
            var form = usernameInput.form;
            usernameInput.value = username;
            form.querySelector('input[name="login_password"]').value = password;
            var captchaInput = form.querySelector('input[name^="cap_code_"]');
            if (captchaInput) {
                captchaInput.scrollIntoView({ block: 'center' });
                captchaInput.focus();
            }
            return true;
        })"""
    }
}
