package flow.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import flow.database.entity.SectionEntity
import flow.models.forum.Category
import flow.models.search.Order
import flow.models.search.Period
import flow.models.search.Sort
import flow.models.topic.Author
import kotlinx.coroutines.flow.Flow

/**
 * DAO for the user's own sections ([SectionEntity]) in the order of their
 * timestamps: the order they were added in, until the user drags them about
 * and [setOrder] hands the timestamps out anew.
 */
@Dao
interface SectionDao {
    @Query("SELECT * FROM Section ORDER BY timestamp ASC")
    fun observeAll(): Flow<List<SectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SectionEntity): Long

    /** Renames a section and changes what it searches for, keeping its place in the list. */
    @Query(
        "UPDATE Section SET title = :title, `query` = :query, sort = :sort, `order` = :order, " +
            "period = :period, author = :author, categories = :categories WHERE id = :id",
    )
    suspend fun update(
        id: Long,
        title: String,
        query: String?,
        sort: Sort,
        order: Order,
        period: Period,
        author: Author?,
        categories: List<Category>?,
    )

    @Query("UPDATE Section SET timestamp = :timestamp WHERE id = :id")
    suspend fun setTimestamp(id: Long, timestamp: Long)

    @Query("SELECT MIN(timestamp) FROM Section")
    suspend fun firstTimestamp(): Long?

    /**
     * Puts the sections in the order of [ids]: they get timestamps one apart
     * from the oldest one up, so a section added later still comes last.
     */
    @Transaction
    suspend fun setOrder(ids: List<Long>) {
        val first = firstTimestamp() ?: return
        ids.forEachIndexed { index, id -> setTimestamp(id, first + index) }
    }

    @Query("DELETE FROM Section WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM Section")
    suspend fun deleteAll()
}
