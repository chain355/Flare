package dev.dimension.flare.data.database.cache.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import dev.dimension.flare.data.database.cache.model.DbGallerySeenImage

/** 画廊布局跨会话去重的持久化台账，只做「按链接查最早出现时间」和「批量写入」。 */
@Dao
internal interface GallerySeenImageDao {
    @Query("SELECT * FROM DbGallerySeenImage")
    suspend fun selectAll(): List<DbGallerySeenImage>

    @Query("SELECT * FROM DbGallerySeenImage WHERE url IN (:urls)")
    suspend fun getFirstSeenAt(urls: List<String>): List<DbGallerySeenImage>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rows: List<DbGallerySeenImage>)

    @Query("SELECT COUNT(*) FROM DbGallerySeenImage")
    suspend fun count(): Long

    @Query("DELETE FROM DbGallerySeenImage")
    suspend fun clearAll()
}
