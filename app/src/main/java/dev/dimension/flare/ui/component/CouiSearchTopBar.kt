package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import dev.dimension.flare.R

/**
 * COUI 搜索页顶栏（首页搜索页 / 本地历史 / 插件市场同款）：
 *
 * - [com.itos.coui.topappbar.TopAppBarSurface] 提供「顶栏渐变模糊」效果作用域；
 * - 左侧独立于搜索栏外的凝光圆形返回键（[com.itos.coui.topappbar.TopAppBarButton]）；
 * - 右侧 COUI 库 [com.itos.coui.search.SearchBar]（凝光胶囊、展开后内置「取消」胶囊）。
 */
@Composable
fun CouiSearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSearch: () -> Unit,
    onBack: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    /** 顶栏左右屏幕边距（默认跟全局，专题页可显式传 16dp）。 */
    horizontalPadding: androidx.compose.ui.unit.Dp = dev.dimension.flare.ui.theme.screenHorizontalPadding,
) {
    val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    val backdrop = LocalFlareCouiBackdrop.current
    val canCoui =
        backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    @Composable
    fun rowContent() {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = horizontalPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 独立于搜索栏外的凝光圆形返回键（与各页面顶栏左上角同款）。
            com.itos.coui.topappbar.TopAppBarButton(
                // 第 3 项：返回键与外层屏幕边距分开，固定保留 16dp（搜索栏贴边时也不会贴到返回键）。
                modifier = Modifier.padding(start = 16.dp),
                onClick = onBack,
                enabled = true,
                text = false,
                renderer = com.itos.coui.effect.CouiFloatingRenderer.standalone(),
                style =
                    com.itos.coui.topappbar.CouiTopAppBarButtonDefaults.style(
                        dark = isDark,
                        search = false,
                        themeTint = Color.Unspecified,
                    ),
                themeTint = Color.Unspecified,
            ) {
                FAIcon(
                    imageVector = FontAwesomeIcons.BackArrow,
                    contentDescription = null,
                )
            }
            val couiState =
                com.itos.coui.search.rememberCouiSearchBarState(expanded = expanded)
            com.itos.coui.search.SearchBar(
                state = couiState,
                query = query,
                onQueryChange = onQueryChange,
                onExpandedChange = onExpandedChange,
                placeholder = placeholder,
                cancelText = stringResource(R.string.agent_ui_cancel),
                clearDescription = stringResource(R.string.delete),
                dark = isDark,
                onSearch = { onSearch() },
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
            )
        }
    }
    if (canCoui) {
        // 渐变模糊作用域：TopAppBarSurface 建立库要求的「顶栏效果作用域」，
        // 返回键与搜索栏获得凝光材质与正文渐进模糊（首页搜索页同款）。
        com.itos.coui.topappbar.TopAppBarSurface(
            backdrop = backdrop,
            backgroundAlpha = 1f,
            dark = isDark,
        ) {
            rowContent()
        }
    } else {
        // 低版本兜底：COUI 顶栏组件要求 API 34+ 的顶栏效果作用域，
        // 缺失时直接调用会抛「顶栏按钮必须位于顶栏效果作用域内」，用 Material 组件兜底。
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = horizontalPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                FAIcon(
                    imageVector = FontAwesomeIcons.BackArrow,
                    contentDescription = null,
                )
            }
            CouiInputField(
                value = query,
                onValueChange = onQueryChange,
                enabled = true,
                singleLine = true,
                placeholder = { androidx.compose.material3.Text(text = placeholder) },
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
            )
        }
    }
}
