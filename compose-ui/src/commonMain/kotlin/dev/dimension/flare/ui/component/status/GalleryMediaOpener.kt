package dev.dimension.flare.ui.component.status

import androidx.compose.runtime.staticCompositionLocalOf
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiMedia
import dev.dimension.flare.ui.model.UiTimelineV2

/** 当前查看器页面图片所属的原始帖子。 */
public data class GalleryMediaPostRef(
    public val statusKey: MicroBlogKey,
    public val accountType: AccountType,
)

/** 画廊布局下打开图片查看器：传入当前画廊中已加载的全部图片、对应原帖，以及被点击图片的全局下标。 */
public fun interface GalleryMediaOpener {
    public fun open(
        medias: List<UiMedia>,
        postRefs: List<GalleryMediaPostRef>,
        index: Int,
        preview: String?,
    ): Boolean
}

public val LocalGalleryMediaOpener: androidx.compose.runtime.ProvidableCompositionLocal<GalleryMediaOpener?> =
    staticCompositionLocalOf { null }

/** 单个画廊卡片对应的全局图片范围。 */
public class GalleryMediaContext(
    public val medias: List<UiMedia>,
    public val postRefs: List<GalleryMediaPostRef>,
    public val startIndex: Int,
    public val opener: GalleryMediaOpener,
) {
    public fun open(
        post: UiTimelineV2.Post,
        localIndex: Int,
    ): Boolean {
        val media = post.images.getOrNull(localIndex) ?: return false
        val globalIndex = startIndex + localIndex
        val target = medias.getOrNull(globalIndex) ?: return false
        if (target.url != media.url) return false
        val preview = media.preview?.url ?: post.user?.avatar?.url
        return opener.open(medias, postRefs, globalIndex, preview)
    }
}
