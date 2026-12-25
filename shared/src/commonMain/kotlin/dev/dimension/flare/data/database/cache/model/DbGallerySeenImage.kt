package dev.dimension.flare.data.database.cache.model

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * 画廊布局去重用的「已见图片链接」台账。
 *
 * 记四列：
 * - `url`：去掉查询参数（`?name=orig` 之类）后的图片链接，保证不同尺寸/参数变体算同一张图；
 * - `firstSeenAt`：这条链接**最早**一次出现时所在帖子的发布时间；
 * - `ownerStatusKey`：最早出现时那条帖子的 status（`host/id`），用来识别「同一张图被另一条帖子再次搬运」；
 * - `recordedAt`：落账时的机器时间，仅用于排查问题。
 */
@Entity(tableName = "DbGallerySeenImage")
internal data class DbGallerySeenImage(
    @PrimaryKey val url: String,
    val firstSeenAt: Long,
    val ownerStatusKey: String? = null,
    val recordedAt: Long = 0L,
)
