package flow.forum.bookmarks.sections

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import flow.designsystem.platform.LocalPlatformType
import flow.designsystem.platform.PlatformType
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import flow.designsystem.component.Body
import flow.designsystem.component.BodyLarge
import flow.designsystem.component.Dialog
import flow.designsystem.component.Icon
import flow.designsystem.component.IconButton
import flow.designsystem.component.LazyList
import flow.designsystem.component.Surface
import flow.designsystem.component.Text
import flow.designsystem.component.TextButton
import flow.designsystem.drawables.FlowIcons
import flow.designsystem.drawables.Icon
import flow.designsystem.theme.AppTheme
import flow.forum.bookmarks.R
import flow.models.forum.Category
import flow.models.search.Filter
import flow.models.search.QueryParts
import flow.models.search.Section
import flow.navigation.viewModel
import flow.ui.component.SectionDialog
import flow.ui.component.loadingItem
import flow.ui.component.summary
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

/** The user's own sections: named tracker searches, e.g. several forum sections and a query. */
@Composable
fun SectionsScreen(
    openSearch: (filter: Filter, sectionId: Long) -> Unit,
    openNewSection: () -> Unit,
    openEditor: (sectionId: Long) -> Unit,
) = SectionsScreen(
    viewModel = viewModel(),
    openSearch = openSearch,
    openNewSection = openNewSection,
    openEditor = openEditor,
)

@Composable
private fun SectionsScreen(
    viewModel: SectionsViewModel,
    openSearch: (filter: Filter, sectionId: Long) -> Unit,
    openNewSection: () -> Unit,
    openEditor: (sectionId: Long) -> Unit,
) {
    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is SectionsSideEffect.OpenSearch -> openSearch(sideEffect.filter, sideEffect.sectionId)
            is SectionsSideEffect.OpenEditor -> openEditor(sideEffect.sectionId)
            is SectionsSideEffect.OpenNewSection -> openNewSection()
        }
    }
    val state by viewModel.collectAsState()
    SectionsList(state, viewModel::perform)
    if (state.addDialog) {
        SectionDialog(
            initialTitle = "",
            askLink = true,
            isLinkValid = viewModel::isLinkValid,
            onSave = { title, link -> viewModel.perform(SectionsAction.AddByLink(title, link)) },
            onDismiss = { viewModel.perform(SectionsAction.DismissDialog) },
        )
    }
    state.removeConfirmation?.let { section ->
        Dialog(
            onDismissRequest = { viewModel.perform(SectionsAction.DismissDialog) },
            title = { Text(stringResource(R.string.sections_remove_title)) },
            text = { Text(section.title) },
            confirmButton = {
                TextButton(
                    text = stringResource(R.string.sections_remove_confirm),
                    onClick = { viewModel.perform(SectionsAction.ConfirmRemove) },
                )
            },
            dismissButton = {
                TextButton(
                    text = stringResource(flow.ui.R.string.section_dialog_cancel),
                    onClick = { viewModel.perform(SectionsAction.DismissDialog) },
                )
            },
        )
    }
}

@Composable
private fun SectionsList(
    state: SectionsState,
    onAction: (SectionsAction) -> Unit,
) {
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val isTv = LocalPlatformType.current == PlatformType.TV
    // Sections are dragged by their handles; the order is saved when one is dropped.
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromId = from.key as? Long ?: return@rememberReorderableLazyListState
        val toId = to.key as? Long ?: return@rememberReorderableLazyListState
        onAction(SectionsAction.Move(fromId, toId))
    }
    // Not every TV has a mouse: there OK on a handle also picks its section up,
    // Up and Down carry it, and OK, Back or leaving the handle put it down.
    var movingId by remember { mutableStateOf<Long?>(null) }
    fun finishMoving() {
        if (movingId != null) {
            movingId = null
            onAction(SectionsAction.MoveFinished)
        }
    }
    BackHandler(enabled = movingId != null) { finishMoving() }
    LazyList(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(vertical = AppTheme.spaces.large),
    ) {
        val sections = state.sections
        if (sections == null) {
            loadingItem()
            return@LazyList
        }
        itemsIndexed(items = sections, key = { _, section -> section.id }) { index, section ->
            ReorderableItem(reorderState, key = section.id) { isDragging ->
                val moving = movingId == section.id
                val drag = Modifier.draggableHandle(
                    onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                    onDragStopped = { onAction(SectionsAction.MoveFinished) },
                )
                SectionItem(
                    section = section,
                    lifted = isDragging || moving,
                    moving = moving,
                    handleModifier = if (isTv) {
                        Modifier
                            .moveByKeys(
                                moving = moving,
                                index = index,
                                onMove = { step ->
                                    sections.getOrNull(index + step)?.let { neighbour ->
                                        onAction(SectionsAction.Move(section.id, neighbour.id))
                                    }
                                },
                                onFinish = ::finishMoving,
                            )
                            .then(drag)
                    } else {
                        drag
                    },
                    onHandleClick = if (isTv) {
                        { if (moving) finishMoving() else movingId = section.id }
                    } else {
                        null
                    },
                    onClick = { onAction(SectionsAction.SectionClick(section)) },
                    onEditClick = { onAction(SectionsAction.EditClick(section)) },
                    onRemoveClick = { onAction(SectionsAction.RemoveClick(section)) },
                )
            }
        }
        // With nothing saved yet, what a section is comes first, then the ways to make one.
        if (sections.isEmpty()) {
            item(key = "hint") {
                Body(
                    modifier = Modifier.padding(
                        horizontal = AppTheme.spaces.extraLarge,
                        vertical = AppTheme.spaces.large,
                    ),
                    text = stringResource(R.string.sections_empty_hint),
                    color = AppTheme.colors.outline,
                )
            }
        }
        item(key = "new") {
            ActionItem(
                icon = FlowIcons.Add,
                text = stringResource(R.string.sections_new),
                onClick = { onAction(SectionsAction.NewClick) },
            )
        }
        item(key = "add") {
            ActionItem(
                icon = FlowIcons.Connected,
                text = stringResource(R.string.sections_add_by_link),
                onClick = { onAction(SectionsAction.AddClick) },
            )
        }
    }
}

/**
 * While [moving], Up and Down move the section a place ([onMove] with -1 or 1)
 * and keep it on screen; focus leaving the handle puts the section down.
 */
@Composable
private fun Modifier.moveByKeys(
    moving: Boolean,
    index: Int,
    onMove: (step: Int) -> Unit,
    onFinish: () -> Unit,
): Modifier {
    val bringIntoView = remember { BringIntoViewRequester() }
    LaunchedEffect(moving, index) {
        if (moving) bringIntoView.bringIntoView()
    }
    return this
        .bringIntoViewRequester(bringIntoView)
        .onFocusChanged { if (moving && !it.isFocused) onFinish() }
        .onPreviewKeyEvent { event ->
            val step = when (event.key) {
                Key.DirectionUp -> -1
                Key.DirectionDown -> 1
                else -> return@onPreviewKeyEvent false
            }
            if (!moving) return@onPreviewKeyEvent false
            if (event.type == KeyEventType.KeyDown) onMove(step)
            true
        }
}

// The handle, the card and the edit and remove buttons are neighbours, not one
// inside another: a TV remote moves focus between neighbours and never into a
// child of a clickable card. The handle and the card share one tile.
@Composable
private fun SectionItem(
    section: Section,
    lifted: Boolean,
    moving: Boolean,
    handleModifier: Modifier,
    onHandleClick: (() -> Unit)?,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onRemoveClick: () -> Unit,
) = Row(
    modifier = Modifier.padding(
        start = AppTheme.spaces.mediumLarge,
        end = AppTheme.spaces.mediumSmall,
        top = AppTheme.spaces.mediumSmall,
        bottom = AppTheme.spaces.mediumSmall,
    ),
    verticalAlignment = Alignment.CenterVertically,
) {
    val elevation by animateDpAsState(
        targetValue = if (lifted) AppTheme.elevations.large else AppTheme.elevations.small,
        label = "SectionItem_Elevation",
    )
    Surface(
        modifier = Modifier.weight(1f),
        shape = AppTheme.shapes.large,
        tonalElevation = elevation,
        shadowElevation = if (lifted) AppTheme.elevations.large else AppTheme.elevations.zero,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DragHandle(
                modifier = handleModifier,
                lifted = lifted,
                moving = moving,
                onClick = onHandleClick,
            )
            Surface(
                modifier = Modifier.weight(1f),
                onClick = onClick,
                shape = AppTheme.shapes.large,
                color = Color.Transparent,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = AppTheme.sizes.default)
                        .padding(
                            start = AppTheme.spaces.small,
                            end = AppTheme.spaces.large,
                            top = AppTheme.spaces.large,
                            bottom = AppTheme.spaces.large,
                        ),
                ) {
                    BodyLarge(
                        text = section.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    section.description()?.let { description ->
                        Text(
                            text = description,
                            color = AppTheme.colors.outline,
                            style = AppTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
    IconButton(onClick = onEditClick) {
        Icon(
            icon = FlowIcons.Edit,
            contentDescription = stringResource(R.string.sections_edit_title),
        )
    }
    IconButton(onClick = onRemoveClick) {
        Icon(
            icon = FlowIcons.Delete,
            contentDescription = stringResource(R.string.sections_remove_title),
        )
    }
}

/**
 * "≡" at the start of a tile, dragged by a finger or a mouse; on a TV also
 * clicked to pick the section up, and then "↕" for the arrows that move it.
 */
@Composable
private fun DragHandle(
    modifier: Modifier,
    lifted: Boolean,
    moving: Boolean,
    onClick: (() -> Unit)?,
) {
    val content: @Composable BoxScope.() -> Unit = {
        Box(
            modifier = Modifier.size(AppTheme.sizes.default),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon = if (moving) FlowIcons.Reorder else FlowIcons.DragHandle,
                tint = if (lifted) AppTheme.colors.primary else AppTheme.colors.outline,
                contentDescription = stringResource(R.string.sections_move),
            )
        }
    }
    if (onClick != null) {
        Surface(
            modifier = modifier.padding(start = AppTheme.spaces.small),
            onClick = onClick,
            shape = AppTheme.shapes.circle,
            color = if (lifted) AppTheme.colors.primaryContainer else Color.Transparent,
            content = content,
        )
    } else {
        Box(modifier = modifier.padding(start = AppTheme.spaces.small), content = content)
    }
}

@Composable
private fun ActionItem(
    icon: Icon,
    text: String,
    onClick: () -> Unit,
) = Surface(
    modifier = Modifier.padding(
        horizontal = AppTheme.spaces.mediumLarge,
        vertical = AppTheme.spaces.mediumSmall,
    ),
    onClick = onClick,
    shape = AppTheme.shapes.large,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppTheme.spaces.large)
            .defaultMinSize(minHeight = AppTheme.sizes.default),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon = icon, tint = AppTheme.colors.primary, contentDescription = null)
        BodyLarge(
            modifier = Modifier.padding(
                horizontal = AppTheme.spaces.medium,
                vertical = AppTheme.spaces.large,
            ),
            text = text,
            color = AppTheme.colors.primary,
        )
    }
}

/**
 * "1960–1969 · драма · 6 разделов форума: Арт-хаус, Короткий метр…" — what the
 * section searches for. The count goes first so a long forum name cannot cut it
 * off, and a summary the title already repeats is left out.
 */
@Composable
private fun Section.description(): String? {
    val summary = QueryParts.parse(filter.query).summary()?.takeIf { it != title.trim() }
    val names = filter.categories?.map(Category::name)?.filter(String::isNotBlank).orEmpty()
    val forums = when (names.size) {
        0 -> null
        1 -> names.single()
        else -> pluralStringResource(R.plurals.sections_forums, names.size, names.size, names.joinToString(", "))
    }
    return listOfNotNull(summary, forums).takeIf(List<String>::isNotEmpty)?.joinToString(" · ")
}
