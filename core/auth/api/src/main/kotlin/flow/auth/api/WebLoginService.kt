package flow.auth.api

import flow.models.auth.Captcha

/**
 * Signs in by filling in and submitting the rutracker.org login page in a browser.
 *
 * Used when Cloudflare blocks the app's own login request but lets a browser through. The
 * site's captcha is reported back as [WebLoginResult.CaptchaRequired] so it can be shown in the
 * app; its answer is passed to the next [login] call, which submits it on the same page.
 */
interface WebLoginService {
    suspend fun login(
        username: String,
        password: String,
        captchaCode: String?,
        captchaValue: String?,
    ): WebLoginResult
}

sealed interface WebLoginResult {
    /** [token] is the session cookie, sent as the `Cookie` header of authorized requests. */
    data class Success(val userId: String, val token: String) : WebLoginResult
    data class CaptchaRequired(val captcha: Captcha) : WebLoginResult
    data class WrongCredits(val captcha: Captcha?) : WebLoginResult
}
