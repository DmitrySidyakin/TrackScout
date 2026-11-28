package flow.domain.model

import flow.models.LoadState
import flow.models.Page
import flow.testing.logger.TestLoggerFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PagingDataLoaderTest {

    @Test
    fun `reaching the list's end while it refreshes does not cancel the refresh`() = runTest {
        val actions = Channel<PagingAction>(Channel.UNLIMITED)
        val firstPage = CompletableDeferred<Page<String>>()
        val fetched = mutableListOf<Int>()
        val job = Job()
        val loader = PagingDataLoader(
            fetchData = { page -> fetched += page; if (page == 1) firstPage.await() else Page(listOf("b"), page, 2) },
            transform = { items -> flowOf(items) },
            actions = actions.receiveAsFlow(),
            // Unconfined: each action is handled as soon as it is sent, as on the main thread.
            scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + job),
            logger = TestLoggerFactory().get("test"),
        )
        testScheduler.advanceUntilIdle()

        actions.send(PagingAction.Refresh())
        testScheduler.advanceUntilIdle()
        // After a filter change the list holds only a loading item, which reports its end.
        actions.send(PagingAction.Append)
        testScheduler.advanceUntilIdle()
        firstPage.complete(Page(listOf("a"), 1, 2))
        testScheduler.advanceUntilIdle()

        val data = loader.flow.first()
        job.cancel()
        assertEquals(listOf(1), fetched)
        assertEquals(LoadState.NotLoading, data.loadStates.refresh)
        assertEquals(listOf("a"), data.data)
    }
}
