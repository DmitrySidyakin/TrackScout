package flow.designsystem.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import flow.designsystem.platform.LocalPlatformType
import flow.designsystem.platform.PlatformType

/**
 * A text field a TV remote can pass through. On TV a focused field pops the
 * keyboard at once and the arrows then move the cursor, so the remote got stuck
 * in the first field of a form. With this the field stays read-only until OK is
 * pressed on it, and again once the keyboard is closed; meanwhile the arrows
 * move between fields. A tap or a mouse click (air mice on TV boxes) starts
 * editing at once. Pass [readOnly] to the field and [modifier] to its modifier.
 */
@Stable
class TvTextFieldState internal constructor(
    private val isTv: Boolean,
    private val focusManager: FocusManager,
) {
    var editing by mutableStateOf(!isTv)
        internal set
    private var okPressed = false

    val readOnly: Boolean get() = !editing

    val modifier: Modifier
        get() = if (!isTv) {
            Modifier
        } else {
            Modifier.pointerInput(Unit) {
                // Seen before the field's own handling, so the click both focuses it and opens the keyboard.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    editing = true
                }
            }.onPreviewKeyEvent { event ->
                when {
                    !editing && event.key in OK_KEYS -> {
                        when (event.type) {
                            KeyEventType.KeyDown -> okPressed = true
                            KeyEventType.KeyUp -> if (okPressed) {
                                okPressed = false
                                editing = true
                            }
                        }
                        true
                    }
                    event.type != KeyEventType.KeyDown -> false
                    event.key == Key.DirectionDown -> focusManager.moveFocus(FocusDirection.Down)
                    event.key == Key.DirectionUp -> focusManager.moveFocus(FocusDirection.Up)
                    !editing && event.key == Key.DirectionLeft -> focusManager.moveFocus(FocusDirection.Left)
                    !editing && event.key == Key.DirectionRight -> focusManager.moveFocus(FocusDirection.Right)
                    else -> false
                }
            }
        }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun rememberTvTextFieldState(): TvTextFieldState {
    val isTv = LocalPlatformType.current == PlatformType.TV
    val focusManager = LocalFocusManager.current
    val state = remember(isTv, focusManager) { TvTextFieldState(isTv, focusManager) }
    if (isTv) {
        val keyboardController = LocalSoftwareKeyboardController.current
        val imeVisible = WindowInsets.isImeVisible
        var imeWasVisible by remember { mutableStateOf(false) }
        LaunchedEffect(imeVisible) {
            when {
                imeVisible -> imeWasVisible = true
                imeWasVisible -> {
                    imeWasVisible = false
                    state.editing = false
                }
            }
        }
        LaunchedEffect(state.editing) {
            if (state.editing) keyboardController?.show()
        }
    }
    return state
}

private val OK_KEYS = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)
