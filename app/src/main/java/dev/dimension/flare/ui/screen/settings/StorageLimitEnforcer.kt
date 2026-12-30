package dev.dimension.flare.ui.screen.settings

import android.content.Context
import coil3.imageLoader
import dev.dimension.flare.ui.presenter.settings.StoragePresenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 应用存储上限设置与自动清理。
 *
 * 存储上限选项：100 MB / 200 MB / 300 MB / 500 MB / 1 GB。
 * 达到上限后按「图片缓存 ＞ 帖子缓存 ＞ 浏览记录」的优先级逐级清理，
 * 直到占用回落到上限以下。统计口径与设置-存储页一致：
 * 帖子缓存（cache.db + WAL/SHM）+ 图片缓存（Coil 磁盘缓存 + 翻译/逐帧图缓存）。
 * 浏览记录本身存放在 cache.db 中，不单独计入字节数，只在最后一级清理。
 */
internal object StorageLimitEnforcer {
    const val PREFS_NAME = "flare_storage_settings"
    const val LIMIT_KEY = "limit_mb"
    const val DEFAULT_LIMIT_MB = 100L
    val LIMIT_OPTIONS_MB = listOf(100L, 200L, 300L, 500L, 1024L)

    private val mutex = Mutex()

    fun normalizeLimitMb(value: Long): Long =
        LIMIT_OPTIONS_MB.firstOrNull { it >= value } ?: LIMIT_OPTIONS_MB.last()

    fun limitMb(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getLong(LIMIT_KEY, DEFAULT_LIMIT_MB)
        return normalizeLimitMb(stored.takeIf { it > 0L } ?: DEFAULT_LIMIT_MB)
    }

    fun limitBytes(context: Context): Long = limitMb(context) * 1024L * 1024L

    fun setLimitMb(
        context: Context,
        valueMb: Long,
    ) {
        val normalized = normalizeLimitMb(valueMb)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putLong(LIMIT_KEY, normalized).apply()
    }

    suspend fun enforceIfNeeded(context: Context): Boolean =
        mutex.withLock {
            val limit = limitBytes(context)
            val presenter = StoragePresenter()
            var used = currentUsageBytes(context, presenter)
            if (used < limit) return@withLock false
            var cleared = false

            // 1. 图片缓存（Coil 磁盘缓存 + 图片翻译/逐帧缓存）
            withContext(Dispatchers.IO) {
                runCatching { context.imageLoader.diskCache?.clear() }
                runCatching { presenter.clearMediaCache() }
            }
            cleared = true
            used = currentUsageBytes(context, presenter)

            // 2. 帖子缓存（保留浏览记录）
            if (used >= limit) {
                runCatching { presenter.clearPostCacheSuspend() }
                used = currentUsageBytes(context, presenter)
            }

            // 3. 浏览记录
            if (used >= limit) {
                runCatching { presenter.clearHistorySuspend() }
                used = currentUsageBytes(context, presenter)
            }

            // 兜底：极端情况下（如数据库未即时收紧）再清一次全部缓存。
            if (used >= limit) {
                runCatching { presenter.clearCacheSuspend() }
            }
            cleared
        }

    suspend fun currentUsageBytes(
        context: Context,
        presenter: StoragePresenter = StoragePresenter(),
    ): Long =
        withContext(Dispatchers.IO) {
            val dbBytes =
                listOf(
                    File(context.cacheDir, "cache.db"),
                    File(context.cacheDir, "cache.db-wal"),
                    File(context.cacheDir, "cache.db-shm"),
                ).sumOf { if (it.exists()) it.length() else 0L }
            val diskImageBytes = runCatching { context.imageLoader.diskCache?.size ?: 0L }.getOrDefault(0L)
            val mediaBytes = runCatching { presenter.mediaCacheSize() }.getOrDefault(0L)
            dbBytes + diskImageBytes + mediaBytes
        }
}
