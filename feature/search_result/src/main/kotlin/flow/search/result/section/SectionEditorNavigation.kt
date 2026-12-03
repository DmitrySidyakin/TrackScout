package flow.search.result.section

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import flow.models.search.Filter
import flow.navigation.viewModel
import kotlinx.serialization.Serializable

/** A user's section put together from scratch: forum sections from the map and what to look for. */
@Serializable
data object NewSectionRoute : NavKey

/** A user's section opened in the same editor to change its name, forum sections or query. */
@Serializable
data class EditSectionRoute(val id: Long) : NavKey

fun EntryProviderScope<NavKey>.addSectionEditor(
    back: () -> Unit,
    openSearchResult: (filter: Filter) -> Unit,
) {
    entry<NewSectionRoute> {
        SectionEditorScreen(
            viewModel = viewModel<SectionEditorViewModel, SectionEditorViewModel.Factory> { it.create(null) },
            back = back,
            openSearchResult = openSearchResult,
        )
    }
    entry<EditSectionRoute> { key ->
        SectionEditorScreen(
            viewModel = viewModel<SectionEditorViewModel, SectionEditorViewModel.Factory> { it.create(key.id) },
            back = back,
            openSearchResult = openSearchResult,
        )
    }
}
