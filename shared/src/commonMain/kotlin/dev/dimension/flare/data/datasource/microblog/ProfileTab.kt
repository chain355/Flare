package dev.dimension.flare.data.datasource.microblog

import androidx.compose.runtime.Immutable
import dev.dimension.flare.data.datasource.microblog.paging.CacheableRemoteLoader
import dev.dimension.flare.data.datasource.microblog.paging.RemoteLoader
import dev.dimension.flare.ui.model.UiStrings
import dev.dimension.flare.ui.model.UiText
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.asText
import dev.dimension.flare.ui.model.fallbackString
import kotlinx.serialization.Serializable
import kotlin.native.HiddenFromObjC

@HiddenFromObjC
@Immutable
public data class ProfileTab(
    public val name: UiText,
    public val displayType: DisplayType = DisplayType.Timeline,
    public val showAllImagesInGallery: Boolean = true,
    public val loader: RemoteLoader<UiTimelineV2>,
    public val id: String = profileTabId(name, displayType, showAllImagesInGallery, loader),
    public val parameters: Map<String, String> = emptyMap(),
) {
    public constructor(
        name: UiStrings,
        displayType: DisplayType = DisplayType.Timeline,
        showAllImagesInGallery: Boolean = true,
        loader: RemoteLoader<UiTimelineV2>,
        id: String = profileTabId(name.asText(), displayType, showAllImagesInGallery, loader),
        parameters: Map<String, String> = emptyMap(),
    ) : this(
        name = name.asText(),
        displayType = displayType,
        showAllImagesInGallery = showAllImagesInGallery,
        loader = loader,
        id = id,
        parameters = parameters,
    )

    public fun toCached(): CachedProfileTab =
        CachedProfileTab(
            id = id,
            name = name,
            displayType = displayType,
            showAllImagesInGallery = showAllImagesInGallery,
            // 保留原始文案（如 X 的"媒体 123"），离线恢复时仍可显示媒体总数。
            title =
                when (val text = name) {
                    is dev.dimension.flare.ui.model.UiText.Raw -> text.string
                    is dev.dimension.flare.ui.model.UiText.ExternalRef -> text.fallbackText()
                    else -> null
                },
            parameters = parameters,
        )

    @Serializable
    public enum class DisplayType {
        Timeline,
        Gallery,
    }
}

@HiddenFromObjC
@Serializable
public data class CachedProfileTab(
    public val id: String,
    public val name: UiText? = null,
    public val displayType: ProfileTab.DisplayType = ProfileTab.DisplayType.Timeline,
    public val showAllImagesInGallery: Boolean = true,
    /** 原始文案（本地化资源之外的动态标题，如"媒体 123"）；本地化 tab 为 null。 */
    public val title: String? = null,
    public val parameters: Map<String, String> = emptyMap(),
)

private fun profileTabId(
    name: UiText,
    displayType: ProfileTab.DisplayType,
    showAllImagesInGallery: Boolean,
    loader: RemoteLoader<UiTimelineV2>,
): String =
    (loader as? CacheableRemoteLoader<*>)?.pagingKey
        ?: "profile_tab_${displayType.name}_${name.fallbackString}_$showAllImagesInGallery"
