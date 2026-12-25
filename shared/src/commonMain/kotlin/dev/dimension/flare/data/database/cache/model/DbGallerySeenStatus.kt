package dev.dimension.flare.data.database.cache.model

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * 画廊布局去重用的「已见帖子」台账。
 *
 * 底座键是 `host/id`。用途只有一个：平台原生转发（boost）拿到的是同一条 status、
 * 时间仍是原帖时间，靠图片链接 + 时间比不出重复；只要这条 status 以前出现过，
 * 就认定内容已经刷过。
 */
@Entity(tableName = "DbGallerySeenStatus")
internal data class DbGallerySeenStatus(
    @PrimaryKey val statusKey: String,
    val firstSeenAt: Long,
)
