package flow.designsystem.component

import android.view.View
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import flow.designsystem.platform.LocalPlatformType
import flow.designsystem.platform.PlatformType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Lets a TV remote read a long scrolling text, such as a topic's posts.
 *
 * A remote scrolls only by moving focus, and in text the focusable things (links,
 * spoilers, pictures) are few: Down jumped from one to the next over the text
 * between them, or got stuck where there were none, and the list never reached
 * posts without links. Here Up and Down scroll by a part of the screen whenever the
 * next focusable thing isn't in view yet, and focus moves to it only once it is.
 * Elsewhere than on TV this adds nothing.
 *
 * Pass the modifier [content] gets to the scrolling list driven by [state].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TvReadingScroll(
    state: ScrollableState,
    content: @Composable (Modifier) -> Unit,
) {
    if (LocalPlatformType.current != PlatformType.TV) {
        content(Modifier)
        return
    }
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val scroller = remember(state, view, focusManager) { ReadingScroller(state, view, focusManager, scope) }
    // The scroller brings focused things into view itself, by steps.
    CompositionLocalProvider(LocalBringIntoViewSpec provides NoBringIntoView) {
        content(scroller.modifier)
    }
}

@OptIn(ExperimentalFoundationApi::class)
private val NoBringIntoView = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float) = 0f
}

private class ReadingScroller(
    private val state: ScrollableState,
    private val view: View,
    private val focusManager: FocusManager,
    private val scope: CoroutineScope,
) {
    private var viewport = Rect.Zero

    /** Scroll asked for but not done yet: key repeats come faster than the animation. */
    private var pending = 0f
    private var job: Job? = null

    val modifier: Modifier = Modifier
        .onGloballyPositioned { viewport = it.boundsInRoot() }
        .focusProperties {
            // Focus leaves the list (for the app bar or the page bar) only at its ends.
            onExit = {
                val ahead = when (requestedFocusDirection) {
                    FocusDirection.Down -> state.canScrollForward
                    FocusDirection.Up -> state.canScrollBackward
                    else -> false
                }
                if (ahead) cancelFocusChange()
            }
        }
        .focusGroup()
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (event.key) {
                Key.DirectionDown -> step(down = true)
                Key.DirectionUp -> step(down = false)
                else -> false
            }
        }

    private fun step(down: Boolean): Boolean {
        if (viewport.height <= 0f) return false
        val stepSize = viewport.height * STEP_FRACTION
        val focused = focusedRect()
        val stillComing = focused != null && if (down) {
            focused.bottom > viewport.bottom + 1f
        } else {
            focused.top < viewport.top - 1f
        }
        val delta = if (stillComing) {
            reveal(focused, down, stepSize)
        } else if (focusManager.moveFocus(if (down) FocusDirection.Down else FocusDirection.Up)) {
            focusedRect()?.let { reveal(it, down, stepSize) } ?: 0f
        } else {
            if (down) stepSize else -stepSize
        }
        scrollBy(delta)
        return true
    }

    /** How far to scroll toward [target], at most [stepSize]. */
    private fun reveal(target: Rect, down: Boolean, stepSize: Float): Float = if (down) {
        when {
            // Left behind by scrolling past it: go on reading.
            target.bottom <= viewport.top -> stepSize
            // Taller than the screen: scroll through it.
            target.height > viewport.height -> min(stepSize, target.bottom - viewport.bottom)
            else -> (target.bottom - viewport.bottom).coerceIn(0f, stepSize)
        }
    } else {
        when {
            target.top >= viewport.bottom -> -stepSize
            target.height > viewport.height -> max(-stepSize, target.top - viewport.top)
            else -> (target.top - viewport.top).coerceIn(-stepSize, 0f)
        }
    }

    /** The focused thing's bounds as they will be once the [pending] scroll is done. */
    private fun focusedRect(): Rect? {
        if (!view.hasFocus()) return null
        val rect = android.graphics.Rect()
        view.getFocusedRect(rect)
        if (rect.isEmpty) return null
        return Rect(rect.left.toFloat(), rect.top - pending, rect.right.toFloat(), rect.bottom - pending)
    }

    private fun scrollBy(delta: Float) {
        if (delta == 0f) return
        pending += delta
        job?.cancel()
        job = scope.launch {
            state.scroll(MutatePriority.UserInput) {
                val total = pending
                var done = 0f
                animate(0f, total, animationSpec = tween(SCROLL_MILLIS)) { value, _ ->
                    val wanted = value - done
                    val consumed = scrollBy(wanted)
                    done = value
                    pending -= wanted
                    // At an end of the list: drop the rest.
                    if (abs(consumed) < abs(wanted) - 0.5f) pending = 0f
                }
                pending = 0f
            }
        }
    }

    private companion object {
        const val STEP_FRACTION = 0.4f
        const val SCROLL_MILLIS = 150
    }
}
