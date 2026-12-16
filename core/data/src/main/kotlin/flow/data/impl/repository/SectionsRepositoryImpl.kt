package flow.data.impl.repository

import flow.data.api.repository.SectionsRepository
import flow.database.dao.SectionDao
import flow.database.entity.SectionEntity
import flow.models.search.Filter
import flow.models.search.Section
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SectionsRepositoryImpl @Inject constructor(
    private val sectionDao: SectionDao,
) : SectionsRepository {
    override fun observeAll(): Flow<List<Section>> {
        return sectionDao.observeAll().map { entities -> entities.map(SectionEntity::toSection) }
    }

    override suspend fun add(title: String, filter: Filter): Long {
        return sectionDao.insert(
            SectionEntity(
                title = title,
                timestamp = System.currentTimeMillis(),
                query = filter.query,
                sort = filter.sort,
                order = filter.order,
                period = filter.period,
                author = filter.author,
                categories = filter.categories,
            ),
        )
    }

    override suspend fun update(id: Long, title: String, filter: Filter) {
        sectionDao.update(
            id = id,
            title = title,
            query = filter.query,
            sort = filter.sort,
            order = filter.order,
            period = filter.period,
            author = filter.author,
            categories = filter.categories,
        )
    }

    override suspend fun setOrder(ids: List<Long>) {
        sectionDao.setOrder(ids)
    }

    override suspend fun remove(id: Long) {
        sectionDao.delete(id)
    }

    override suspend fun clear() {
        sectionDao.deleteAll()
    }
}

private fun SectionEntity.toSection() = Section(
    id = id,
    title = title,
    filter = Filter(
        query = query,
        sort = sort,
        order = order,
        period = period,
        author = author,
        categories = categories,
    ),
)
