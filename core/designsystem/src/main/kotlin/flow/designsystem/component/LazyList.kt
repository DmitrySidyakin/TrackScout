package flow.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import flow.designsystem.theme.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

@Composable
fun LazyList(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(AppTheme.spaces.zero),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    onFirstItemVisible: () -> Unit = {},
    onLastItemVisible: () -> Unit = {},
    onLastVisibleIndexChanged: (Int) -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val isFirstItemVisible by remember { derivedStateOf { state.isFirstItemVisible() } }
    LaunchedEffect(isFirstItemVisible) {
        if (isFirstItemVisible) {
            onFirstItemVisible()
        }
    }
    val isLastItemVisible by remember { derivedStateOf { state.isLastItemVisible() } }
    LaunchedEffect(isLastItemVisible) {
        if (isLastItemVisible) {
            onLastItemVisible()
        }
    }
    val lastVisibleItemIndex by remember { derivedStateOf { state.lastVisibleItemIndex() } }
    LaunchedEffect(lastVisibleItemIndex) {
        onLastVisibleIndexChanged(lastVisibleItemIndex)
    }
    val scrollState = LocalScrollState.current
    LaunchedEffect(state.canScrollBackward) {
        scrollState.canScrollUp = state.canScrollBackward
    }
    LaunchedEffect(state.canScrollForward) {
        scrollState.canScrollDown = state.canScrollForward
    }
    LaunchedEffect(state.isScrollInProgress) {
        scrollState.isScrolling = state.isScrollInProgress
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            scrollState.scrollEvents.collect { target ->
                when (target) {
                    ScrollTarget.Top -> state.scrollToItem(0)
                    // The offset is clamped, so this lands at the very end of the last item.
                    ScrollTarget.Bottom -> state.scrollToItem(
                        index = (state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0),
                        scrollOffset = Int.MAX_VALUE,
                    )
                }
            }
        }
    }
    LazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = contentPadding,
        horizontalAlignment = horizontalAlignment,
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

private fun LazyListState.isFirstItemVisible(): Boolean {
    val visibleItemsInfo = layoutInfo.visibleItemsInfo
    val firstVisibleIndex = visibleItemsInfo.firstOrNull()?.index
    return visibleItemsInfo.size > 1 && firstVisibleIndex == 0
}

private fun LazyListState.isLastItemVisible(): Boolean {
    val visibleItemsInfo = layoutInfo.visibleItemsInfo
    val lastVisibleIndex = visibleItemsInfo.lastOrNull()?.index
    val lastIndex = layoutInfo.totalItemsCount - 1
    return visibleItemsInfo.size > 1 && lastVisibleIndex == lastIndex
}

private fun LazyListState.lastVisibleItemIndex(): Int {
    val visibleItemsInfo = layoutInfo.visibleItemsInfo
    return visibleItemsInfo.lastOrNull()?.index ?: 0
}

internal enum class ScrollTarget { Top, Bottom }

@Stable
internal class ScrollState {
    // No replay: a replayed event scrolled the list again whenever its screen was shown again,
    // e.g. back to the top when returning from a topic.
    private val mutableScrollEvents = MutableSharedFlow<ScrollTarget>(extraBufferCapacity = 1)

    var canScrollUp by mutableStateOf(false)
    var canScrollDown by mutableStateOf(false)
    var isScrolling by mutableStateOf(false)

    val scrollEvents: Flow<ScrollTarget> = mutableScrollEvents.asSharedFlow()

    fun scrollUp() {
        mutableScrollEvents.tryEmit(ScrollTarget.Top)
    }

    fun scrollDown() {
        mutableScrollEvents.tryEmit(ScrollTarget.Bottom)
    }
}

internal val LocalScrollState = staticCompositionLocalOf { ScrollState() }

@Composable
internal fun rememberScrollState() = remember { ScrollState() }
