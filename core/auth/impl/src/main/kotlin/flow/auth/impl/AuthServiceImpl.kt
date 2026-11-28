package flow.auth.impl

import flow.auth.api.AuthService
import flow.auth.api.TokenProvider
import flow.auth.api.WebLoginResult
import flow.auth.api.WebLoginService
import flow.common.SingleItemMutableSharedFlow
import flow.logger.api.LoggerFactory
import flow.models.auth.AuthResult
import flow.models.auth.AuthState
import flow.models.auth.Captcha
import flow.network.api.CloudflareChallengeException
import flow.network.api.NetworkApi
import flow.network.dto.auth.AuthResponseDto
import flow.network.dto.auth.CaptchaDto
import flow.securestorage.PreferencesStorage
import flow.securestorage.model.Account
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class AuthServiceImpl @Inject constructor(
    private val api: NetworkApi,
    private val webLoginService: WebLoginService,
    private val preferencesStorage: PreferencesStorage,
    loggerFactory: LoggerFactory,
) : AuthService, TokenProvider {
    private val logger = loggerFactory.get("FlowAuth")

    private val mutableAuthState = SingleItemMutableSharedFlow<AuthState>()

    /** Code of the captcha the web login is waiting for, see [login]. */
    @Volatile
    private var webCaptchaCode: String? = null

    /** Captcha answers in a row that the app's own login request got a new captcha for. */
    @Volatile
    private var rejectedCaptchaAnswers = 0

    override fun observeAuthState(): Flow<AuthState> = mutableAuthState
        .asSharedFlow()
        .onStart { emit(getAuthState()) }

    override suspend fun isAuthorized(): Boolean = getAuthState() is AuthState.Authorized

    override suspend fun getToken(): String = preferencesStorage.getAccount()?.token.orEmpty()

    override suspend fun login(
        username: String,
        password: String,
        captchaSid: String?,
        captchaCode: String?,
        captchaValue: String?,
    ): AuthResult {
        fun CaptchaDto?.toCaptcha(): Captcha? = this?.let { Captcha(id, code, url) }
        // A captcha shown by the web login belongs to the page loaded in its WebView, so its
        // answer has to be submitted there. Sending it with the app's own request (which may
        // pass Cloudflare now that the WebView holds clearance cookies) gets a new captcha back,
        // and the user is asked for captchas in a loop.
        logger.d { "login: captcha=$captchaCode webCaptcha=$webCaptchaCode" }
        if (captchaValue != null && captchaCode != null && captchaCode == webCaptchaCode) {
            logger.d { "login: answering the web login's captcha in the WebView" }
            return webLogin(username, password, captchaCode, captchaValue)
        }
        webCaptchaCode = null
        val dto = try {
            api.login(
                username = username,
                password = password,
                captchaSid = captchaSid,
                captchaCode = captchaCode,
                captchaValue = captchaValue,
            )
        } catch (e: CloudflareChallengeException) {
            logger.d { "login: app request blocked by Cloudflare, signing in in the WebView" }
            return webLogin(username, password, captchaCode, captchaValue)
        }
        logger.d { "login: app request result ${dto::class.simpleName}" }
        if (captchaValue == null || dto !is AuthResponseDto.CaptchaRequired) {
            rejectedCaptchaAnswers = 0
        }
        return when (dto) {
            is AuthResponseDto.CaptchaRequired -> {
                if (captchaValue != null && ++rejectedCaptchaAnswers >= WebLoginAfterRejectedCaptchas) {
                    // The site keeps asking the app for captchas: sign in on the site's page instead.
                    logger.d { "login: captcha answers rejected $rejectedCaptchaAnswers times, signing in in the WebView" }
                    rejectedCaptchaAnswers = 0
                    return webLogin(username, password, null, null)
                }
                AuthResult.CaptchaRequired(requireNotNull(dto.captcha.toCaptcha()))
            }

            is AuthResponseDto.Success -> {
                val (id, token, avatarUrl) = dto.user
                saveAccount(Account(id, username, password, token, avatarUrl))
                AuthResult.Success
            }

            is AuthResponseDto.WrongCredits -> {
                AuthResult.WrongCredits(dto.captcha.toCaptcha())
            }
        }
    }

    /** Signs in on the site's login page when Cloudflare blocks the app's own login request. */
    private suspend fun webLogin(
        username: String,
        password: String,
        captchaCode: String?,
        captchaValue: String?,
    ): AuthResult {
        val result = webLoginService.login(username, password, captchaCode, captchaValue)
        logger.d { "login: WebView result ${result::class.simpleName}" }
        webCaptchaCode = when (result) {
            is WebLoginResult.Success -> null
            is WebLoginResult.CaptchaRequired -> result.captcha.code
            is WebLoginResult.WrongCredits -> result.captcha?.code
        }
        return when (result) {
            is WebLoginResult.Success -> {
                val (userId, token) = result
                saveAccount(Account(userId, username, password, token, avatarUrl = null))
                AuthResult.Success
            }

            is WebLoginResult.CaptchaRequired -> AuthResult.CaptchaRequired(result.captcha)
            is WebLoginResult.WrongCredits -> AuthResult.WrongCredits(result.captcha)
        }
    }

    override suspend fun refreshToken(): Boolean {
        val account = preferencesStorage.getAccount()
        if (account != null) {
            val token = try {
                val dto = api.login(account.name, account.password, null, null, null)
                (dto as? AuthResponseDto.Success)?.user?.token
            } catch (e: CloudflareChallengeException) {
                val result = webLoginService.login(account.name, account.password, null, null)
                (result as? WebLoginResult.Success)?.token
            }
            if (token != null) {
                saveAccount(account.copy(token = token))
                return true
            }
        }
        logout()
        return false
    }

    override suspend fun logout() {
        preferencesStorage.clearAccount()
        mutableAuthState.emit(AuthState.Unauthorized)
    }

    private suspend fun saveAccount(account: Account) {
        preferencesStorage.saveAccount(account)
        mutableAuthState.emit(AuthState.Authorized(account.name, account.avatarUrl))
    }

    private companion object {
        const val WebLoginAfterRejectedCaptchas = 2
    }

    private suspend fun getAuthState(): AuthState {
        val account = preferencesStorage.getAccount()
        return if (account != null) {
            AuthState.Authorized(account.name, account.avatarUrl)
        } else {
            AuthState.Unauthorized
        }
    }
}
