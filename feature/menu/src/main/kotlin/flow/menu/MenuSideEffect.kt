package flow.menu

import androidx.annotation.StringRes
import java.io.File

internal sealed interface MenuSideEffect {
    data object OpenLogin : MenuSideEffect
    data class OpenLink(val link: String) : MenuSideEffect
    data object ShowAbout : MenuSideEffect
    data class ShareLog(val file: File) : MenuSideEffect
    data class ShowConfirmation(
        @StringRes val title: Int,
        @StringRes val confirmationMessage: Int,
        val action: () -> Unit,
    ) : MenuSideEffect
}
