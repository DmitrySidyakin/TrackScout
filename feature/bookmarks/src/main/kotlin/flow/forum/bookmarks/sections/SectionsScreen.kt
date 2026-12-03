package flow.forum.bookmarks.sections

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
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
) = LazyList(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(vertical = AppTheme.spaces.large),
) {
    val sections = state.sections
    if (sections == null) {
        loadingItem()
        return@LazyList
    }
    items(items = sections, key = Section::id) { section ->
        SectionItem(
            section = section,
            onClick = { onAction(SectionsAction.SectionClick(section)) },
            onEditClick = { onAction(SectionsAction.EditClick(section)) },
            onRemoveClick = { onAction(SectionsAction.RemoveClick(section)) },
        )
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

// The edit and remove buttons sit beside the card, not inside it: a TV remote moves
// focus between neighbours and never into a child of a clickable card.
@Composable
private fun SectionItem(
    section: Section,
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
    Surface(
        modifier = Modifier.weight(1f),
        onClick = onClick,
        shape = AppTheme.shapes.large,
        tonalElevation = AppTheme.elevations.small,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.spaces.large)
                .defaultMinSize(minHeight = AppTheme.sizes.default),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon = FlowIcons.Bookmarks,
                tint = AppTheme.colors.primary,
                contentDescription = null,
            )
            Column(
                modifier = Modifier.padding(
                    horizontal = AppTheme.spaces.medium,
                    vertical = AppTheme.spaces.large,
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
