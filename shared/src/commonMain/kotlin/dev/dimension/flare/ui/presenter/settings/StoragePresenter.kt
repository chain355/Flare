package dev.dimension.flare.ui.presenter.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.room3.RoomDatabase
import androidx.room3.useWriterConnection
import androidx.sqlite.SQLiteException
import androidx.sqlite.async.step
import dev.dimension.flare.data.database.app.AppDatabase
import dev.dimension.flare.data.database.cache.CacheDatabase
import dev.dimension.flare.data.database.cache.connect
import dev.dimension.flare.data.plugin.timelineProcessorServiceOrNull
import dev.dimension.flare.data.repository.STATUS_HISTORY_PAGING_KEY
import dev.dimension.flare.data.repository.UgoiraRepository
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@WebPresenter("storage")
public class StoragePresenter : PresenterBase<StorageState>() {
    private val appDataStore by koinInject<dev.dimension.flare.data.datastore.AppDataStore>()
    private val appDatabase by koinInject<AppDatabase>()
    private val cacheDatabase by koinInject<CacheDatabase>()
    private val ugoiraRepository by koinInject<UgoiraRepository>()
    private val imageTranslationRepository by koinInject<dev.dimension.flare.data.translation.image.ImageTranslationRepository>()

    @Throws(Exception::class)
    public suspend fun clearMediaCache() {
        imageTranslationRepository.clear()
        ugoiraRepository.clear()
    }

    @Throws(Exception::class)
    public suspend fun mediaCacheSize(): Long = imageTranslationRepository.size() + ugoiraRepository.size()

    @Throws(Exception::class)
    public suspend fun clearUgoiraCache(): Unit = ugoiraRepository.clear()

    @Throws(Exception::class)
    public suspend fun ugoiraCacheSize(): Long = ugoiraRepository.size()

    /** 清除帖子/时间线缓存，但保留浏览记录；用于自动清理与设置页“帖子缓存”。 */
    @Throws(Exception::class)
    public suspend fun clearPostCacheSuspend(): Boolean {
        val dao = cacheDatabase.pagingTimelineDao()
        cacheDatabase.connect {
            dao.deletePresentationReferencesExceptPagingKey(STATUS_HISTORY_PAGING_KEY)
            dao.deleteAllExceptPagingKey(STATUS_HISTORY_PAGING_KEY)
            dao.clearPagingKeysExcept(STATUS_HISTORY_PAGING_KEY)
            dao.deleteUnreferencedStatuses()
            dao.deleteOrphanedStatusSearch()
        }
        cacheDatabase.timelineResets.value += 1
        appDataStore.homeTimelinePreferences.updateData {
            dev.dimension.flare.data.datastore.model
                .HomeTimelinePreferences()
        }
        var walCleared = cacheDatabase.truncateWal()
        if (walCleared && cacheDatabase.vacuumQuietly()) {
            walCleared = cacheDatabase.truncateWal()
        }
        val appWalCleared = appDatabase.truncateWal()
        return walCleared && appWalCleared
    }

    @Throws(Exception::class)
    public suspend fun clearHistorySuspend() {
        cacheDatabase.pagingTimelineDao().deleteByPagingKey(STATUS_HISTORY_PAGING_KEY)
        cacheDatabase.pagingTimelineDao().deleteUnreferencedStatuses()
        cacheDatabase.pagingTimelineDao().deleteOrphanedStatusSearch()
        cacheDatabase.truncateWal()
        cacheDatabase.vacuumQuietly()
        cacheDatabase.truncateWal()
    }

    /** Returns false if a database is still in use and its WAL could not be truncated. */
    @Throws(Exception::class)
    public suspend fun clearCacheSuspend(): Boolean {
        cacheDatabase.clearAllTables()
        cacheDatabase.emojiHistoryCache.clearAll()
        timelineProcessorServiceOrNull()?.clearAll()
        cacheDatabase.timelineResets.value += 1
        appDataStore.homeTimelinePreferences.updateData {
            dev.dimension.flare.data.datastore.model
                .HomeTimelinePreferences()
        }
        var cacheWalCleared = cacheDatabase.truncateWal()
        if (cacheWalCleared && cacheDatabase.vacuumQuietly()) {
            cacheWalCleared = cacheDatabase.truncateWal()
        }
        val appWalCleared = appDatabase.truncateWal()
        return cacheWalCleared && appWalCleared
    }

    @Composable
    override fun body(): StorageState {
        val scope = rememberCoroutineScope()
        val statusCount by remember {
            cacheDatabase
                .statusDao()
                .count()
        }.collectAsState(0L)
        val userCount by remember {
            cacheDatabase
                .userDao()
                .count()
        }.collectAsState(0L)
        val historyCount by remember {
            cacheDatabase
                .pagingTimelineDao()
                .countByPagingKey(STATUS_HISTORY_PAGING_KEY)
        }.collectAsState(0L)
        return object : StorageState {
            override val userCount: Long = userCount
            override val statusCount: Long = statusCount
            override val historyCount: Long = historyCount

            override fun clearCache() {
                scope.launch {
                    clearCacheSuspend()
                }
            }

            override fun clearHistory() {
                scope.launch {
                    clearHistorySuspend()
                }
            }
        }
    }
}

private suspend fun RoomDatabase.truncateWal(): Boolean =
    useWriterConnection { writer ->
        writer.usePrepared("PRAGMA wal_checkpoint(TRUNCATE)") { result ->
            result.step() && result.getLong(0) == 0L
        }
    }

private suspend fun RoomDatabase.vacuumQuietly(): Boolean =
    try {
        useWriterConnection { writer ->
            writer.usePrepared("VACUUM") { result ->
                result.step()
            }
        }
        true
    } catch (error: CancellationException) {
        throw error
    } catch (_: SQLiteException) {
        // Ignore transient busy/locked or disk-full failures after tables were already cleared.
        false
    }

@Immutable
public interface StorageState {
    public val userCount: Long
    public val statusCount: Long
    public val historyCount: Long

    public fun clearCache()

    public fun clearHistory()
}
