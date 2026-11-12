package flow.domain.usecase

import flow.auth.api.AuthService
import flow.dispatchers.api.Dispatchers
import flow.logger.api.LoggerFactory
import flow.models.auth.AuthResult
import flow.models.auth.Captcha
import flow.network.data.NetworkApiRepository
import flow.work.api.BackgroundService
import kotlinx.coroutines.withContext
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authService: AuthService,
    private val backgroundService: BackgroundService,
    private val networkApiRepository: NetworkApiRepository,
    private val dispatchers: Dispatchers,
    loggerFactory: LoggerFactory,
) {
    private val logger = loggerFactory.get("FlowAuth")

    suspend operator fun invoke(
        username: String,
        password: String,
        captchaSid: String?,
        captchaCode: String?,
        captchaValue: String?,
    ): AuthResult {
        return withContext(dispatchers.default) {
            runCatching {
                authService.login(
                    username,
                    password,
                    captchaSid,
                    captchaCode,
                    captchaValue,
                )
            }
                .mapCatching { result ->
                    when (result) {
                        is AuthResult.CaptchaRequired -> result.copy(
                            captcha = result.captcha.enrich(),
                        )
                        is AuthResult.Error -> result
                        is AuthResult.Success -> result
                        is AuthResult.WrongCredits -> result.copy(
                            captcha = result.captcha?.enrich(),
                        )
                    }
                }
                .onSuccess { result ->
                    if (result == AuthResult.Success) {
                        backgroundService.loadFavorites()
                    }
                }
                .onFailure { error -> logger.e(error) { "Login failed with an error" } }
                .getOrElse(AuthResult::Error)
        }
    }

    private suspend fun Captcha.enrich(): Captcha {
        return copy(url = networkApiRepository.getCaptchaUrl(url))
    }
}
