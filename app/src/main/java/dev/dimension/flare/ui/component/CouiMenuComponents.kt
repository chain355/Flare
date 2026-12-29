package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.drawCouiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import androidx.compose.ui.graphics.drawscope.translate
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Check
import kotlinx.coroutines.delay

/**
 * COUI 凝光玻璃表面：对 [backdrop] 采样并施加半径 [blur] 的背景模糊，
 * 表面为半透明玻璃底 + 细腻的轮廓高光（凝光边缘）。backdrop 为空时回退到普通圆角填色。
 */
@Composable
internal fun Modifier.flareGlassSurface(
    backdrop: CouiBackdrop?,
    isDark: Boolean,
    shape: Shape = RoundedCornerShape(28.dp),
    blur: Dp = 30.dp,
    /** 覆盖默认的表面罩色（不透明度即视觉「磨砂浓度」；越低越透出模糊内容）。 */
    tintColor: Color? = null,
    /** 覆盖默认的凝光边缘描光色。 */
    edgeColor: Color? = null,
): Modifier {
    val tint = tintColor ?: if (isDark) Color(0xB31E1E1E) else Color(0x99FFFFFF)
    val edge = edgeColor ?: if (isDark) Color(0x3FFFFFFF) else Color(0x59FFFFFF)
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return this.background(
            color = tint.copy(alpha = if (isDark) 0.94f else 0.98f),
            shape = shape,
        )
    }
    return this.then(
        Modifier.drawCouiBackdrop(
            backdrop,
            { shape },
            {
                blur(blur.toPx())
            },
            onDrawSurface = {
                val radius =
                    when (val outline = shape.createOutline(size, layoutDirection, this)) {
                        is Outline.Rounded -> outline.roundRect.topLeftCornerRadius
                        // 矩形表面：圆角必须为 0，否则会按半高绘制成胶囊，四周出现缺口。
                        is Outline.Rectangle -> CornerRadius.Zero
                        else -> CornerRadius(size.height / 2f)
                    }
                drawRoundRect(
                    color = tint,
                    cornerRadius = radius,
                )
                // 轮廓光：沿表面边缘描一圈高光，模拟 COUI 凝光边缘。
                drawRoundRect(
                    color = edge,
                    cornerRadius = radius,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            },
            // 边缘模糊修复：blur() 只把采样层扩了 padding，但 `backdrop.draw` 采样内容
            // 仍只覆盖表面自身 bounds，padding 外沿全是透明 → 大半径模糊下边缘大量依赖
            // Clamp 单像素延伸，观感为「左右两侧模糊几乎没有、能看清下方内容」（第 3 项）。
            // 这里把源内容四向平铺进 padding 外沿，让边缘模糊有真实相邻内容参与。
            onDrawBackdrop = { inner ->
                inner()
                val pad = kotlin.math.ceil(blur.toPx())
                if (pad > 0f) {
                    val w = size.width
                    val h = size.height
                    translate(-w, 0f) { inner() }
                    translate(w, 0f) { inner() }
                    translate(0f, -h) { inner() }
                    translate(0f, h) { inner() }
                }
            },
        ),
    )
}

/** [CouiAvatarMenu] 的条目模型：key 用于选中态与回调。 */
data class CouiAvatarMenuItem(
    val key: Any,
    val label: String,
    val avatar: dev.dimension.flare.ui.model.UiMedia.Image? = null,
    val avatarContentDescription: String? = null,
)

/**
 * COUI 凝光头像菜单：数据驱动弹层，条目左侧显示账号头像便于区分，
 * 选中条目带勾选标记；表面对页面正文施加半径 80 的背景模糊。
 * backdrop 为空时回退到 Material DropdownMenu 行为。
 */
@Composable
fun CouiAvatarMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<CouiAvatarMenuItem>,
    selectedItemKey: Any? = null,
    onItemClick: (Any) -> Unit,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.BottomStart,
) {
    val backdrop = LocalFlareCouiBackdrop.current
    val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    val canGlow = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    if (!canGlow) {
        if (!expanded) return
        // 回退：Material 下拉菜单（保留头像行）。
        androidx.compose.material3.DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
        ) {
            items.forEach { item ->
                dev.dimension.flare.ui.component.FlareMenuItem(
                    text = { Text(item.label) },
                    leadingIcon =
                        item.avatar?.let {
                            { AvatarComponent(data = it, size = 20.dp, contentDescription = null) }
                        },
                    colors =
                        androidx.compose.material3.MenuDefaults.itemColors(
                            textColor =
                                if (item.key == selectedItemKey) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                        ),
                    onClick = { onItemClick(item.key) },
                )
            }
        }
        return
    }
    // COUI 退场动画：与 FlareDropdownMenu 同款弹簧（库 CouiMenuMotion 的
    // OpenScaleSpring response=0.40/bounce=0.20 与 CloseScale/CloseOpacity response=0.21 临界阻尼），
    // expanded=false 后保持组合播完缩放淡出才移除 Popup（第 2 项）。
    var visible by remember { mutableStateOf(expanded) }
    val appear = remember { androidx.compose.animation.core.Animatable(if (expanded) 1f else 0f) }
    LaunchedEffect(expanded) {
        if (expanded) {
            visible = true
            appear.animateTo(
                1f,
                androidx.compose.animation.core.spring(
                    dampingRatio = 0.80f,
                    stiffness = (2f * Math.PI / 0.40f).let { (it * it).toFloat() },
                ),
            )
        } else {
            appear.animateTo(
                0f,
                androidx.compose.animation.core.spring(
                    dampingRatio = 1f,
                    stiffness = (2f * Math.PI / 0.21f).let { (it * it).toFloat() },
                ),
            )
            visible = false
        }
    }
    if (!visible) return
    Popup(
        alignment = alignment,
        offset =
            IntOffset(
                0,
                with(LocalDensity.current) { 8.dp.roundToPx() },
            ),
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            modifier =
                modifier
                    .widthIn(min = 200.dp, max = 320.dp)
                    .graphicsLayer { alpha = appear.value }
                    .flareGlassSurface(
                        backdrop = backdrop,
                        isDark = isDark,
                        shape = RoundedCornerShape(28.dp),
                        blur = 30.dp,
                    )
                    .padding(vertical = 12.dp),
        ) {
            items.forEach { item ->
                val selected = item.key == selectedItemKey
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { onItemClick(item.key) }
                            .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item.avatar?.let {
                        AvatarComponent(
                            data = it,
                            size = 24.dp,
                            contentDescription = item.avatarContentDescription,
                        )
                        Spacer(Modifier.size(12.dp))
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color =
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * 圆形凝光按钮：用于无 COUI 顶栏作用域的场景（图片查看器等悬浮 UI）。
 * 需要 [backdrop] 提供采样源（通过 [LocalFlareCouiBackdrop] 或宿主自行 ProvideCouiBackdrop）；
 * 为空时回退到 FilledTonalIconButton 视觉。
 *
 * 有采样源时使用 COUI 库的 TopAppBarButton 本体（任意页面左上角返回键同款），
 * 通过手动提供 LocalCouiToolbarBackdrop 使其在浮层中合法渲染凝光材质。
 */
@Composable
fun CouiGlowIconButton(
    onClick: () -> Unit,
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** 固定图标颜色（如图片查看器的白色）；为空时使用 COUI 主题强调色。 */
    iconTint: Color? = null,
    /** 黑白模式：图标固定黑（日间）/白（夜间），不随主题强调色。 */
    monochrome: Boolean = false,
) {
    val backdrop = LocalFlareCouiBackdrop.current
    val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    val tint =
        when {
            monochrome -> if (isDark) Color.White else Color.Black
            else -> iconTint ?: if (isDark) com.itos.coui.theme.CouiColor.Night.BLUE else com.itos.coui.theme.CouiColor.Day.BLUE
        }
    if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        // 与页面顶栏左上角返回键完全同款：COUI TopAppBarButton（圆形玻璃底 + 凝光轮廓光）。
        // TopAppBarButton 要求处于顶栏效果作用域（LocalCouiToolbarBackdrop 非空），
        // 此处用 TopAppBarSurface（透明背景）建立作用域，使其在查看器等独立窗口中合法渲染。
        com.itos.coui.topappbar.TopAppBarSurface(
            backdrop = backdrop,
            backgroundAlpha = 0f,
        ) {
            com.itos.coui.topappbar.TopAppBarButton(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier,
            ) {
                FAIcon(
                    imageVector = imageVector,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    } else {
        androidx.compose.material3.FilledTonalIconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
        ) {
            FAIcon(
                imageVector = imageVector,
                contentDescription = contentDescription,
            )
        }
    }
}

/**
 * COUI 凝光 FilledTonal 胶囊按钮：保留 Material3 FilledTonalButton 的形状与涟漪交互，
 * 叠加 COUI 凝光玻璃底（背景模糊）+ 白色轮廓光，用于分享面板的操作按钮行。
 * 弹窗/面板窗口内没有页面的 LocalFlareCouiBackdrop，改用窗口级 rememberCouiWindowBackdrop 采样。
 */
@Composable
fun CouiGlowFilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    // 采样源选择（native 栈溢出修复）：COUI BottomSheet 是独立 Dialog 窗口，库会在面板
    // 内容根上再建一个「menu-window」采样源并作为 LocalCouiMenuBackdrop 提供，该源录制
    // 的内容包含面板自身——面板内的玻璃表面若采样它，会在 layer 录制期间 drawLayer 同一
    // layer → 递归栈溢出（SIGSEGV，分享面板打开即闪退且 Java 日志抓不到）。
    // 此处改用 LocalFlareCouiBackdrop：sheet 内由 BottomSheetSceneStrategy 提供为宿主窗口
    // 源（面板在独立 Dialog 窗口中，不在该源内，采样安全，模糊内容与 sheet 表面一致）。
    val backdrop = LocalFlareCouiBackdrop.current
    val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    val canGlow = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val glowShape = androidx.compose.foundation.shape.RoundedCornerShape(50)
    androidx.compose.material3.FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            modifier.then(
                if (canGlow) {
                    Modifier.flareGlassSurface(
                        backdrop = backdrop,
                        isDark = isDark,
                        shape = glowShape,
                        blur = 30.dp,
                        tintColor =
                            if (isDark) Color(0xB33A3A3A) else Color(0xA6E8E8E8),
                        edgeColor = Color.White.copy(alpha = if (isDark) 0.30f else 0.55f),
                    )
                } else {
                    Modifier
                },
            ),
        shape = glowShape,
        colors =
            androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f),
            ),
        content = content,
    )
}

/**
 * COUI 半屏面板：签名对齐 Material3 `ModalBottomSheet`，内部使用 com.itos.coui.sheet.BottomSheet，
 * 获得凝光模糊材质、半屏动效与拖拽关闭；在 FlareScaffold/主 Shell 作用域内自动接入背景采样源。
 * 兼容接收 Material 的 sheetState/properties/shape/containerColor 参数（接受但以 COUI 样式渲染）。
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CouiBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: androidx.compose.material3.SheetState? = null,
    properties: androidx.compose.material3.ModalBottomSheetProperties? = null,
    shape: Shape? = null,
    containerColor: Color? = null,
    /** 自适应内容高度：先测量 [content] 的固有高度再交给 COUI BottomSheet（不再铺满全屏）。 */
    adaptiveContentHeight: Boolean = false,
    /**
     * 是否让 COUI BottomSheet 自己包一层纵向滚动。
     * Flare 的面板内容基本都自带 LazyColumn / verticalScroll，必须为 false，
     * 否则会形成嵌套可滚动组件，运行时抛
     * “Vertically scrollable component was measured with an infinity maximum height constraints”。
     */
    scrollableContent: Boolean = false,
    /** 宿主驱动的收起信号：置 true 时先播退场动画，动画结束再回调 [onDismissRequest]。 */
    dismissSignal: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val visible = remember { mutableStateOf(true) }
    var pendingDismiss by remember { mutableStateOf(false) }
    LaunchedEffect(dismissSignal) {
        if (dismissSignal) {
            visible.value = false
            pendingDismiss = true
        }
    }
    // 第 8 项：面板内的凝光模糊材质。窗口源必须在「面板自己的 Dialog 窗口」之外取，
    // 否则会把面板自身采样进去；这里在宿主窗口组合阶段先取一次再透传给面板。
    val sheetBackdrop =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            com.itos.coui.menu.rememberCouiWindowBackdrop()
        } else {
            null
        }
    val sheetDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    val sheetMaterial =
        if (sheetBackdrop != null) {
            com.itos.coui.sheet.CouiSheetDefaults.material(sheetDark)
        } else {
            null
        }
    if (adaptiveContentHeight) {
        // 先 subcompose 测量内容固有高度（组合两次仅用于无状态内容，如查看器操作菜单），
        // 再把高度交给库 BottomSheet 的 sheetHeight 参数实现「随内容撑开」。
        androidx.compose.ui.layout.SubcomposeLayout(
            modifier = modifier,
        ) { constraints ->
            val measureSlot =
                subcompose("coui-sheet-measure") {
                    androidx.compose.foundation.layout.Column { content() }
                }
            // 第 17 项：用真实测量（而不是 maxIntrinsicHeight）得到内容高度。
            // 之前的 intrinsic 结果在含图片/富文本时会被放大，面板被撑到接近全屏，
            // 内容却按底部对齐，于是抽屉下方出现大片空白。
            val contentHeight =
                measureSlot
                    .map {
                        it.measure(
                            androidx.compose.ui.unit.Constraints(
                                maxWidth = constraints.maxWidth,
                                maxHeight = constraints.maxHeight,
                            ),
                        ).height
                    }.maxOrNull()
                    ?.coerceAtMost(constraints.maxHeight - 32.dp.roundToPx())
                    ?: 0
            // sheetHeight = 内容高度 + 拖拽条/顶部留白（12dp），不再额外加底部安全区：
            // 需要时库内会按内容收缩，内容多时最多到「屏幕高度 - 32dp」。
            val sheetHeightDp =
                (contentHeight.toFloat().toDp() + 12.dp).coerceAtLeast(1.dp)
            // 第 9 项：SubcomposeLayout 的子槽在首帧 / 退场动画边界可能暂时没有可测量节点，
            // 直接 first() 会抛 NoSuchElementException（用户日志 CouiMenuComponents.kt:460 的根因）。
            // 空槽时按 0×0 布局，等下一帧重新测量，绝不崩溃。
            val placeable =
                subcompose("coui-sheet-content") {
                    com.itos.coui.sheet.BottomSheet(
                        modifier = Modifier,
                        visible = visible,
                        onDismissRequest = {
                            visible.value = false
                            pendingDismiss = true
                        },
                        nestedScrollEnabled = true,
                        scrollableContent = scrollableContent,
                        sheetHeight = sheetHeightDp,
                        backdrop = sheetBackdrop,
                        material = sheetMaterial,
                        content = content,
                    )
                }.firstOrNull()?.measure(constraints)
            if (placeable == null) {
                layout(0, 0) {}
            } else {
                layout(placeable.width, placeable.height) {
                    placeable.place(0, 0)
                }
            }
        }
    } else {
        com.itos.coui.sheet.BottomSheet(
            modifier = modifier,
            visible = visible,
            onDismissRequest = {
                visible.value = false
                pendingDismiss = true
            },
            nestedScrollEnabled = true,
            scrollableContent = scrollableContent,
            backdrop = sheetBackdrop,
            material = sheetMaterial,
            content = content,
        )
    }
    // 等待 COUI 退场动画结束后再通知宿主移除组合节点，避免面板瞬间消失。
    LaunchedEffect(pendingDismiss) {
        if (pendingDismiss) {
            delay(420)
            onDismissRequest()
        }
    }
}

/** 供图片查看器等独立窗口 UI 自建采样源使用（需配合 Modifier.couiBackdrop 挂到正文节点）。 */
@Composable
public fun rememberFlareCouiBackdrop(): CouiBackdrop = rememberCouiBackdrop()
