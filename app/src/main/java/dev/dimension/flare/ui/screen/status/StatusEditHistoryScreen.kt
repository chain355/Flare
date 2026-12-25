package dev.dimension.flare.ui.screen.status

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import coil3.network.httpHeaders
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.ClockRotateLeft
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.route.Route
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.FlareTopAppBar
import dev.dimension.flare.ui.component.status.ListEmptyView
import dev.dimension.flare.ui.model.toUiImage
import dev.dimension.flare.ui.component.DateTimeText
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.onError
import dev.dimension.flare.ui.model.onLoading
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.status.StatusEditHistoryPresenter
import moe.tlaster.precompose.molecule.producePresenter

/**
 * 博文编辑历史页（微博「已编辑」）：以帖子列表形式展示该博文的历次版本。
 * 数据来自 weibo.com 桌面端 editHistory 接口（参考 COBO），而非缓存的博文渲染结果。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatusEditHistoryScreen(
    statusKey: MicroBlogKey,
    accountType: AccountType,
    onBack: () -> Unit,
    navigate: (Route) -> Unit,
) {
    val state by producePresenter("edit_history:$accountType:$statusKey") {
        StatusEditHistoryPresenter(
            accountType = accountType,
            statusKey = statusKey,
        ).invoke()
    }
    FlareScaffold(
        topBar = {
            FlareTopAppBar(
                title = {
                    Text(text = "编辑历史")
                },
                navigationIcon = {
                    BackButton(onBack = onBack)
                },
            )
        },
    ) { padding ->
        state
            .onLoading {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(padding),
                ) {
                    ListEmptyView(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        text = "加载中…",
                        icon = FontAwesomeIcons.Solid.ClockRotateLeft,
                    )
                }
            }.onError {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(padding),
                ) {
                    ListEmptyView(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        text = "无法加载编辑记录：${it.message ?: it.cause?.message ?: "未知错误"}",
                        icon = FontAwesomeIcons.Solid.ClockRotateLeft,
                    )
                }
            }.onSuccess { entries ->
                if (entries.isEmpty()) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(padding),
                    ) {
                        ListEmptyView(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            text = "暂无编辑记录",
                            icon = FontAwesomeIcons.Solid.ClockRotateLeft,
                        )
                    }
                } else {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(1),
                        contentPadding = padding,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(entries.size) { index ->
                            val entry = entries[index]
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                entry.editedAt?.let {
                                    DateTimeText(
                                        it,
                                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                                    )
                                }
                                androidx.compose.material3.Card(
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        androidx.compose.material3.Text(
                                            text = entry.content.original.innerText,
                                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        // 该次编辑版本的附图：走宿主统一的媒体加载链路（图片代理 + 自定义头），
                                        // 之前直接用 coil AsyncImage，代理设置和 mime/测高都没参与，部分图会永远 0 高。
                                        val imageHeaders =
                                            kotlinx.collections.immutable.persistentMapOf(
                                                "Referer" to "https://weibo.com/",
                                                "User-Agent" to
                                                    "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 " +
                                                    "(KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36",
                                            )
                                        // 微博同一张图会同时给出 large/orj960 两个不同域名的 URL，
                                        // 只按文件 ID 去重，避免同一条编辑历史里重复展示。
                                        val uniqueImages =
                                            entry.images.distinctBy { url ->
                                                url.substringAfterLast('/').substringBefore('?')
                                            }
                                        uniqueImages.forEach { url ->
                                            dev.dimension.flare.ui.component.NetworkImage(
                                                model =
                                                    url.toUiImage(
                                                        customHeaders = imageHeaders,
                                                        proxy = dev.dimension.flare.data.model.ProxyRef.Global,
                                                    ),
                                                contentDescription = null,
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(4f / 3f)
                                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            navigate(
                                                                Route.Media.Image(
                                                                    uri = url,
                                                                    previewUrl = url,
                                                                    customHeaders = imageHeaders,
                                                                    proxy = dev.dimension.flare.data.model.ProxyRef.Global,
                                                                ),
                                                            )
                                                        },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
    }
}
