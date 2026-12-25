package dev.dimension.flare.data.datasource.microblog.datasource

import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.UiTimelineV2
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.Flow

/** 博文编辑历史（微博「已编辑」）：按状态键拉取历次版本的正文与时间。 */
public interface EditHistoryDataSource {
    public fun statusEditHistory(statusKey: MicroBlogKey): Flow<UiState<ImmutableList<UiTimelineV2.EditHistoryEntry>>>
}
