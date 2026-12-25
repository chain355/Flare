package dev.dimension.flare.ui.screen.settings

import dev.dimension.flare.ui.component.FlareMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.SegmentedListItem
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.itos.coui.menu.couiMenuAnchor
import dev.dimension.flare.data.model.appearance.AppearanceKey
import dev.dimension.flare.data.model.appearance.AppearancePatch
import dev.dimension.flare.data.model.appearance.PostLineSpacing
import dev.dimension.flare.data.repository.SettingsRepository
import dev.dimension.flare.ui.component.FlareDropdownMenu
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.collectAsUiState
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.settings.AppearancePresenter
import dev.dimension.flare.ui.presenter.settings.AppearanceState
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** 设置页统一条目底色：选项行与开关行都用同一层半透明 surface，透出页面材质。 */
@Composable
internal fun settingsRowColors(): androidx.compose.material3.ListItemColors =
    androidx.compose.material3.ListItemDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun <T> SingleChoiceSettingsItem(
    headline: @Composable () -> Unit,
    supporting: @Composable () -> Unit,
    items: ImmutableMap<T, String>,
    selected: T,
    onSelected: (T) -> Unit,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    /** 行尾展示的文本兜底（selected 不在 items 里时，如「请选择」/加载中）。 */
    selectedLabel: String? = null,
    /** 可选项为空（如模型列表仍在加载）时置灰整行。 */
    enabled: Boolean = true,
) {
    var showMenu by remember { mutableStateOf(false) }
    val menuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
    // 在点击回调里同步打开：clickable 的 Main 阶段早于 anchor 的 Final 清理，
    // 此时 touch 坐标仍然有效，菜单才能落在手指的 x/y 上。
    Box(modifier = modifier.fillMaxWidth()) {
        SegmentedListItem(
            modifier =
                Modifier
                    .fillMaxWidth()
                    // 锚点必须挂在整行：触点的 x/y 都相对整行记录，
                    // 只挂行尾或 1dp 小盒会拿不到手指位置，菜单退回右侧。
                    .couiMenuAnchor(menuAnchor),
            checked = showMenu,
            onCheckedChange = {
                if (enabled) {
                    menuAnchor.open { showMenu = true }
                }
            },
            colors =
                androidx.compose.material3.ListItemDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                ),
            shapes = shapes,
            content = headline,
            supportingContent = supporting,
            trailingContent = {
                Row(
                    modifier =
                        Modifier
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                            .clickable(enabled = enabled) {
                                if (enabled) {
                                    menuAnchor.open { showMenu = true }
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = selectedLabel ?: items[selected] ?: "",
                        color =
                            if (enabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    )
                    dev.dimension.flare.ui.component.FAIcon(
                        imageVector = dev.dimension.flare.ui.component.CouiSelectArrowIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(width = 12.dp, height = 20.dp),
                    )
                }
                dev.dimension.flare.ui.component.CouiChoiceMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    items = items.map { (value, label) -> value to label },
                    selectedKey = selected,
                    onSelect = { onSelected(it) },
                    anchor = menuAnchor,
                )
            },
        )
    }
}

internal interface AppearanceSettingsUpdater : AppearanceState {
    val appearance: UiState<AppearancePatch>

    fun <T : Any> update(
        key: AppearanceKey<T>,
        value: T,
    )

    fun clear(key: AppearanceKey<*>)

    fun updateFontScale(fontSizeDiff: Float)

    fun updatePostLineSpacing(value: PostLineSpacing)
}

@Composable
internal fun appearancePresenter(): AppearanceSettingsUpdater =
    run {
        val scope = rememberCoroutineScope()
        val settingsRepository = koinInject<SettingsRepository>()
        val appearanceState = remember { AppearancePresenter() }.invoke()
        val appearance by settingsRepository.appearancePatch.collectAsUiState()

        object : AppearanceSettingsUpdater, AppearanceState by appearanceState {
            override val appearance: UiState<AppearancePatch> = appearance

            override fun <T : Any> update(
                key: AppearanceKey<T>,
                value: T,
            ) {
                scope.launch {
                    settingsRepository.updateAppearance(key, value)
                }
            }

            override fun clear(key: AppearanceKey<*>) {
                scope.launch {
                    settingsRepository.clearAppearance(key)
                }
            }

            override fun updateFontScale(fontSizeDiff: Float) {
                scope.launch {
                    settingsRepository.updateAppearance {
                        set(dev.dimension.flare.data.model.appearance.AppearanceKeys.FontSizeDiff, fontSizeDiff)
                            .set(dev.dimension.flare.data.model.appearance.AppearanceKeys.LineHeightDiff, fontSizeDiff * 2)
                    }
                }
            }

            override fun updatePostLineSpacing(value: PostLineSpacing) = settingsRepository.savePostLineSpacing(value)
        }
    }
