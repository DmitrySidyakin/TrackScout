package flow.forum

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import flow.designsystem.component.Body
import flow.designsystem.component.BodyLarge
import flow.designsystem.component.Divider
import flow.designsystem.component.Error
import flow.designsystem.component.ExpandCollapseIcon
import flow.designsystem.component.Icon
import flow.designsystem.component.LazyList
import flow.designsystem.component.Scaffold
import flow.designsystem.component.Surface
import flow.designsystem.component.ThemePreviews
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.platform.LocalPlatformType
import flow.designsystem.platform.PlatformType
import flow.designsystem.theme.AppTheme
import flow.designsystem.theme.FlowTheme
import flow.forum.ForumAction.CategoryClick
import flow.forum.ForumAction.ExpandClick
import flow.forum.ForumAction.RetryClick
import flow.models.forum.ForumCategory
import flow.navigation.viewModel
import flow.ui.component.getErrorTitleRes
import flow.ui.component.getIllRes
import flow.ui.component.getStringRes
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun ForumScreen(
    openCategory: (String) -> Unit,
) = ForumScreen(
    viewModel = viewModel(),
    openCategory = openCategory,
)

@Composable
private fun ForumScreen(
    viewModel: ForumViewModel,
    openCategory: (String) -> Unit,
) {
    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is ForumSideEffect.OpenCategory -> openCategory(sideEffect.categoryId)
        }
    }
    val state by viewModel.collectAsState()
    ForumScreen(state, viewModel::perform)
}

@Composable
private fun ForumScreen(
    state: ForumState,
    onAction: (ForumAction) -> Unit,
) {
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    // Root categories are dragged by their handles, or after a long press anywhere on
    // them; the order is saved when one is dropped.
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromId = from.key as? String ?: return@rememberReorderableLazyListState
        val toId = to.key as? String ?: return@rememberReorderableLazyListState
        onAction(ForumAction.Move(fromId, toId))
    }
    ForumList(state, listState, reorderState, haptics, onAction)
}

@Composable
private fun ForumList(
    state: ForumState,
    listState: LazyListState,
    reorderState: ReorderableLazyListState,
    haptics: HapticFeedback,
    onAction: (ForumAction) -> Unit,
    isTv: Boolean = LocalPlatformType.current == PlatformType.TV,
) = LazyList(
    modifier = Modifier.fillMaxSize(),
    state = listState,
    contentPadding = PaddingValues(vertical = AppTheme.spaces.large),
) {
    when (state) {
        is ForumState.ForumLoadingState -> item {
            Crossfade(
                targetState = state,
                label = "ForumScreen_Crossfade",
            ) { targetState ->
                when (targetState) {
                    is ForumState.Error -> Error(
                        titleRes = targetState.error.getErrorTitleRes(),
                        subtitleRes = targetState.error.getStringRes(),
                        imageRes = targetState.error.getIllRes(),
                        onRetryClick = { onAction(RetryClick) },
                    )

                    is ForumState.Loading -> LoadingItem()
                }
            }
        }

        // Each subcategory is a list item of its own: inside one big item a TV remote's focus
        // skipped subcategories that were off screen.
        is ForumState.Loaded -> state.forum.forEach { item ->
            val rootCategory = item.item
            item(key = rootCategory.id) {
                ReorderableItem(reorderState, key = rootCategory.id) { isDragging ->
                    val onDragStarted: (Offset) -> Unit = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAction(ForumAction.DragStarted)
                    }
                    val onDragStopped = { onAction(ForumAction.DragStopped) }
                    RootCategory(
                        modifier = Modifier.longPressDraggableHandle(
                            onDragStarted = onDragStarted,
                            onDragStopped = onDragStopped,
                        ),
                        // A remote cannot drag, so a TV shows no handle.
                        handleModifier = if (isTv) {
                            null
                        } else {
                            Modifier.draggableHandle(onDragStarted = onDragStarted, onDragStopped = onDragStopped)
                        },
                        rootCategory = rootCategory,
                        isExpanded = item.expanded,
                        isDragging = isDragging,
                        onExpandClick = { onAction(ExpandClick(item)) },
                    )
                }
            }
            if (item.expanded) {
                itemsIndexed(
                    items = rootCategory.children,
                    key = { _, category -> "${rootCategory.id}/${category.id}" },
                ) { index, category ->
                    Category(
                        modifier = Modifier.animateItem(),
                        category = category,
                        isLast = index == rootCategory.children.lastIndex,
                        onClick = { onAction(CategoryClick(category)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RootCategory(
    rootCategory: ForumCategory,
    isExpanded: Boolean,
    onExpandClick: () -> Unit,
    modifier: Modifier = Modifier,
    handleModifier: Modifier? = null,
    isDragging: Boolean = false,
) {
    val elevation by animateDpAsState(
        targetValue = when {
            isDragging -> AppTheme.elevations.large
            isExpanded -> AppTheme.elevations.medium
            else -> AppTheme.elevations.small
        },
        label = "RootCategory_Elevation",
    )
    Surface(
        modifier = modifier.padding(
            start = AppTheme.spaces.large,
            end = AppTheme.spaces.large,
            top = AppTheme.spaces.mediumSmall,
            bottom = if (isExpanded) AppTheme.spaces.zero else AppTheme.spaces.mediumSmall,
        ),
        onClick = onExpandClick,
        shape = if (isExpanded) AppTheme.shapes.large.top() else AppTheme.shapes.large,
        tonalElevation = elevation,
        shadowElevation = if (isDragging) AppTheme.elevations.large else AppTheme.elevations.zero,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.spaces.large)
                .defaultMinSize(minHeight = AppTheme.sizes.default),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // "≡" says the card can be dragged: at once by it, or after a long press anywhere.
            if (handleModifier != null) {
                Icon(
                    modifier = handleModifier,
                    icon = FlowIcons.DragHandle,
                    tint = if (isDragging) AppTheme.colors.primary else AppTheme.colors.outline,
                    contentDescription = null,
                )
            }
            BodyLarge(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        horizontal = AppTheme.spaces.medium,
                        vertical = AppTheme.spaces.large,
                    ),
                text = rootCategory.name,
            )
            ExpandCollapseIcon(expanded = isExpanded)
        }
    }
}

/** A subcategory of an expanded root category, drawn as the continuation of its card. */
@Composable
private fun Category(
    category: ForumCategory,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.padding(
            start = AppTheme.spaces.large,
            end = AppTheme.spaces.large,
            bottom = if (isLast) AppTheme.spaces.mediumSmall else AppTheme.spaces.zero,
        ),
        onClick = onClick,
        shape = if (isLast) AppTheme.shapes.large.bottom() else AppTheme.shapes.rectangle,
        tonalElevation = AppTheme.elevations.medium,
    ) {
        Column {
            Divider(modifier = Modifier.padding(horizontal = AppTheme.spaces.large))
            Box(
                modifier = Modifier
                    .padding(horizontal = AppTheme.spaces.extraLarge)
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = AppTheme.sizes.default),
                contentAlignment = Alignment.CenterStart,
            ) {
                Body(
                    modifier = Modifier.padding(
                        horizontal = AppTheme.spaces.medium,
                        vertical = AppTheme.spaces.large,
                    ),
                    text = category.name,
                )
            }
            if (isLast) {
                Spacer(modifier = Modifier.height(AppTheme.spaces.large))
            }
        }
    }
}

private fun CornerBasedShape.top() = copy(bottomStart = CornerSize(0), bottomEnd = CornerSize(0))

private fun CornerBasedShape.bottom() = copy(topStart = CornerSize(0), topEnd = CornerSize(0))

@Composable
private fun LoadingItem() {
    Column(modifier = Modifier.fillMaxSize()) {
        val transition = rememberInfiniteTransition(label = "RootCategoryStub_Shimmer")
        repeat(10) { index ->
            val scale by transition.animateFloat(
                initialValue = 0.99f,
                targetValue = 1.0f,
                animationSpec = InfiniteRepeatableSpec(
                    animation = tween(500),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(index * 100),
                ),
                label = "RootCategoryStub_Scale",
            )
            val alpha by transition.animateFloat(
                initialValue = 0.5f,
                targetValue = 1f,
                animationSpec = InfiniteRepeatableSpec(
                    animation = tween(500),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(index * 100),
                ),
                label = "RootCategoryStub_Alpha",
            )
            RootCategoryStub(
                modifier = Modifier
                    .scale(scale)
                    .alpha(alpha),
            )
        }
    }
}

@Composable
private fun RootCategoryStub(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .padding(
                horizontal = AppTheme.spaces.large,
                vertical = AppTheme.spaces.mediumSmall,
            )
            .fillMaxWidth()
            .defaultMinSize(minHeight = AppTheme.sizes.default),
        shape = AppTheme.shapes.large,
        tonalElevation = AppTheme.elevations.large,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.spaces.large)
                .defaultMinSize(minHeight = AppTheme.sizes.default),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BodyLarge(
                modifier = Modifier
                    .padding(
                        horizontal = AppTheme.spaces.medium,
                        vertical = AppTheme.spaces.large,
                    )
                    .weight(1f)
                    .background(
                        color = AppTheme.colors.outlineVariant,
                        shape = AppTheme.shapes.small,
                    ),
                text = "",
            )
            Icon(
                icon = FlowIcons.Expand,
                contentDescription = null,
                tint = AppTheme.colors.outlineVariant,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun ForumScreen_Preview() {
    FlowTheme {
        Scaffold {
            ForumScreen(state = ForumState.Loading) {}
        }
    }
}
