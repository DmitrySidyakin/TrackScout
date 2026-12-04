package flow.search.result.categories

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import flow.designsystem.component.CheckBox
import flow.designsystem.component.ExpandCollapseIcon
import flow.designsystem.component.Surface
import flow.designsystem.component.Text
import flow.designsystem.theme.AppTheme

@Composable
internal fun ExpandableCategoryListItem(
    modifier: Modifier = Modifier,
    text: String,
    expanded: Boolean,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = AppTheme.spaces.large),
    onExpand: () -> Unit,
) {
    val elevation by animateDpAsState(
        targetValue = if (expanded) {
            AppTheme.elevations.small
        } else {
            AppTheme.elevations.zero
        },
        label = "ExpandableCategoryListItem_Elevation",
    )
    Surface(
        onClick = onExpand,
        tonalElevation = elevation,
    ) {
        CategoryListItem(
            modifier = modifier,
            text = text,
            highlighted = highlighted,
            icons = { ExpandCollapseIcon(expanded = expanded) },
            contentPadding = contentPadding,
        )
    }
}

@Composable
internal fun SelectableCategoryListItem(
    modifier: Modifier = Modifier,
    text: String,
    contentPadding: PaddingValues = PaddingValues(
        start = AppTheme.spaces.large,
        end = AppTheme.spaces.small,
    ),
    selected: ToggleableState,
    onSelect: () -> Unit,
) = Surface(
    onClick = onSelect,
) {
    CategoryListItem(
        modifier = modifier,
        text = text,
        icons = { CheckBox(selectState = selected) },
        contentPadding = contentPadding,
    )
}

@Composable
internal fun ExpandableSelectableCategoryListItem(
    modifier: Modifier = Modifier,
    text: String,
    contentPadding: PaddingValues = PaddingValues(
        start = AppTheme.spaces.large,
        end = AppTheme.spaces.small,
    ),
    expanded: Boolean,
    selected: ToggleableState,
    onExpand: () -> Unit,
    onSelect: () -> Unit,
) {
    val elevation by animateDpAsState(
        targetValue = if (expanded) {
            AppTheme.elevations.small
        } else {
            AppTheme.elevations.zero
        },
        label = "ExpandableSelectableCategoryListItem_Elevation",
    )
    // Two surfaces side by side rather than a checkbox inside a clickable row:
    // a TV remote cannot focus a button nested in another clickable.
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Surface(
            modifier = Modifier.weight(1f),
            onClick = onExpand,
            tonalElevation = elevation,
        ) {
            CategoryListItem(
                text = text,
                highlighted = selected != ToggleableState.Off,
                icons = { ExpandCollapseIcon(expanded = expanded) },
                contentPadding = PaddingValues(start = contentPadding.calculateLeftPadding(LayoutDirection.Ltr)),
            )
        }
        Surface(
            onClick = onSelect,
            tonalElevation = elevation,
        ) {
            CheckBox(
                modifier = Modifier.padding(
                    start = AppTheme.spaces.small,
                    end = contentPadding.calculateRightPadding(LayoutDirection.Ltr),
                ),
                selectState = selected,
            )
        }
    }
}

@Composable
private fun CategoryListItem(
    modifier: Modifier = Modifier,
    text: String,
    highlighted: Boolean = false,
    icons: @Composable RowScope.() -> Unit,
    contentPadding: PaddingValues,
) = Row(
    modifier = modifier
        .fillMaxWidth()
        .padding(contentPadding)
        .defaultMinSize(minHeight = AppTheme.sizes.default),
    verticalAlignment = Alignment.CenterVertically,
) {
    // A section with picked forum sections inside stands out, so they can be
    // found again without opening every section.
    Text(
        modifier = Modifier
            .weight(1f)
            .padding(
                horizontal = AppTheme.spaces.medium,
                vertical = AppTheme.spaces.large,
            ),
        text = text,
        style = AppTheme.typography.bodyMedium,
        fontWeight = if (highlighted) FontWeight.SemiBold else null,
        color = if (highlighted) AppTheme.colors.primary else Color.Unspecified,
    )
    icons()
}
