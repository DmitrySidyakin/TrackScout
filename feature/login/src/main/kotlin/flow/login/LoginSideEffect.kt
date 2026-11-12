package flow.login

sealed interface LoginSideEffect {
    data object HideKeyboard : LoginSideEffect
    data object Success : LoginSideEffect
}
