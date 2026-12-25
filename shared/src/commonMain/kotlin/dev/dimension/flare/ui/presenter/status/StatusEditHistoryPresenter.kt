package dev.dimension.flare.ui.presenter.status

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import dev.dimension.flare.data.datasource.microblog.datasource.EditHistoryDataSource
import dev.dimension.flare.data.repository.AccountRepository
import dev.dimension.flare.data.repository.accountServiceFlow
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.presenter.PresenterBase
import dev.dimension.flare.web.shared.WebPresenter
import kotlinx.collections.immutable.ImmutableList

/**
 * 博文编辑历史（微博「已编辑」）：从支持 [EditHistoryDataSource] 的平台拉取该博文的历次版本。
 */
@WebPresenter("statusEditHistory")
public class StatusEditHistoryPresenter(
    private val accountType: AccountType,
    private val statusKey: MicroBlogKey,
) : PresenterBase<UiState<ImmutableList<UiTimelineV2.EditHistoryEntry>>>() {
    private val accountRepository: AccountRepository by koinInject()
    private val sourceFlow by lazy { accountServiceFlow(accountType, accountRepository) }

    @Composable
    override fun body(): UiState<ImmutableList<UiTimelineV2.EditHistoryEntry>> {
        val sourceState = sourceFlow.collectAsState(null)
        val service = sourceState.value
        // 账号数据源还未就绪：保持 Loading（首帧的正常状态）。
        if (service == null) return UiState.Loading()
        // 数据源已就绪但不支持编辑历史：直接报错，不要继续挂在 Loading 上。
        val dataSource =
            service as? EditHistoryDataSource
                ?: return UiState.Error(IllegalStateException("当前平台不支持查看编辑记录"))
        // 关键：Flow 实例必须 remember 住。statusEditHistory(...) 每次都新建一个冷流对象，
        // 直接交给 collectAsState 会让 produceState 的 key 每帧变化 → 反复重启收集，
        // 状态永远停在初始的 Loading（表现为「一直加载中」）。
        val historyFlow =
            remember(dataSource, statusKey) {
                dataSource.statusEditHistory(statusKey)
            }
        val entriesState = historyFlow.collectAsState(null)
        return entriesState.value ?: UiState.Loading()
    }
}
