package flow.login

import androidx.compose.ui.text.input.TextFieldValue

internal sealed interface LoginAction {
    data class CaptchaChanged(val value: TextFieldValue) : LoginAction
    // Actions are logged, and the log is kept in a file users send: keep credentials out of it.
    data class PasswordChanged(val value: TextFieldValue) : LoginAction {
        override fun toString() = "PasswordChanged(value=***)"
    }
    data class UsernameChanged(val value: TextFieldValue) : LoginAction {
        override fun toString() = "UsernameChanged(value=***)"
    }
    data object ReloadCaptchaClick : LoginAction
    data object SubmitClick : LoginAction
}
