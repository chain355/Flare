package dev.dimension.flare.data.database.app.model

import kotlinx.serialization.Serializable

@Serializable
internal data class AppDatabaseExport(
    val accounts: List<DbAccount> = emptyList(),
    val keywordFilters: List<DbKeywordFilter> = emptyList(),
    val searchHistories: List<DbSearchHistory> = emptyList(),
    val rssSources: List<DbRssSources> = emptyList(),
    val gallerySeenImages: List<GallerySeenImageBackup> = emptyList(),
    val gallerySeenStatuses: List<GallerySeenStatusBackup> = emptyList(),
)

@Serializable
internal data class GallerySeenImageBackup(
    val url: String,
    val firstSeenAt: Long,
    val ownerStatusKey: String? = null,
    val recordedAt: Long = 0L,
)

@Serializable
internal data class GallerySeenStatusBackup(
    val statusKey: String,
    val firstSeenAt: Long,
)
