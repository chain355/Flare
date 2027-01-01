package dev.dimension.flare.data.database.cache.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import dev.dimension.flare.data.database.cache.model.DbGallerySeenStatus

/** 画廊布局原生转发去重的「已见帖子」台账。 */
@Dao
internal interface GallerySeenStatusDao {
    @Query("SELECT * FROM DbGallerySeenStatus")
    suspend fun selectAll(): List<DbGallerySeenStatus>

    @Query("SELECT statusKey, firstSeenAt FROM DbGallerySeenStatus WHERE statusKey IN (:keys)")
    suspend fun getFirstSeenAt(keys: List<String>): List<DbGallerySeenStatus>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rows: List<DbGallerySeenStatus>)

    @Query("SELECT COUNT(*) FROM DbGallerySeenStatus")
    suspend fun count(): Long

    @Query("DELETE FROM DbGallerySeenStatus")
    suspend fun clearAll()
}
