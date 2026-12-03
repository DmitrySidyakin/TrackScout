package flow.designsystem.component

import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.staticCompositionLocalOf

interface SnackbarHostState {
    suspend fun clear()

    /** Returns true when the user pressed the action. */
    suspend fun showSnackbar(
        message: String,
        actionLabel: String? = null,
    ): Boolean

    companion object {
        object Stub : SnackbarHostState {
            override suspend fun clear() = Unit
            override suspend fun showSnackbar(message: String, actionLabel: String?) = false
        }
    }
}

internal class DelegateSnackbarHostState(
    private val realSnackbarHostState: androidx.compose.material3.SnackbarHostState,
) : SnackbarHostState {
    override suspend fun clear() {
        realSnackbarHostState.currentSnackbarData?.dismiss()
    }

    override suspend fun showSnackbar(message: String, actionLabel: String?): Boolean =
        realSnackbarHostState.showSnackbar(message, actionLabel) == SnackbarResult.ActionPerformed
}

val LocalSnackbarHostState = staticCompositionLocalOf<SnackbarHostState> {
    error("LocalSnackbarHostState not present")
}
