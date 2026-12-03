package flow.search.result.section

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import flow.models.search.Filter
import flow.navigation.viewModel
import kotlinx.serialization.Serializable

/** A user's section put together from scratch: forum sections from the map and what to look for. */
@Serializable
data object NewSectionRoute : NavKey

fun EntryProviderScope<NavKey>.addNewSection(
    back: () -> Unit,
    openSearchResult: (filter: Filter) -> Unit,
) {
    entry<NewSectionRoute> {
        NewSectionScreen(
            viewModel = viewModel(),
            back = back,
            openSearchResult = openSearchResult,
        )
    }
}
