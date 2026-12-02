package flow.data.api.repository

import flow.models.search.Filter
import flow.models.search.Section
import kotlinx.coroutines.flow.Flow

interface SectionsRepository {
    fun observeAll(): Flow<List<Section>>
    suspend fun add(title: String, filter: Filter): Long
    suspend fun update(id: Long, title: String, query: String?)
    suspend fun remove(id: Long)
    suspend fun clear()
}
