package flow.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import flow.database.entity.SectionEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO for the user's own sections ([SectionEntity]), oldest first so the
 * list keeps the order they were added in.
 */
@Dao
interface SectionDao {
    @Query("SELECT * FROM Section ORDER BY timestamp ASC")
    fun observeAll(): Flow<List<SectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SectionEntity): Long

    @Query("DELETE FROM Section WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM Section")
    suspend fun deleteAll()
}
