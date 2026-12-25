package dev.dimension.flare.ui.screen.home

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.switch.Switch
import com.itos.coui.theme.LocalCouiDarkTheme
import dev.dimension.flare.ui.component.CouiInputField
import dev.dimension.flare.ui.component.CouiPrimaryCapsuleButton
import dev.dimension.flare.ui.component.flareGlassSurface
import dev.dimension.flare.ui.model.UiKeywordFilter
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.settings.LocalFilterPresenter
import kotlin.math.abs

/**
 * 长按帖子 →「添加本地过滤词」弹出的半屏面板。
 *
 * 结构对齐「设置 › 本地过滤器 › 添加过滤器」：COUI 下划线输入框 + 四个作用范围开关；
 * 顶部「正文选词」直接展示完整正文：横向划过按**单字**选中（不锁定词组），
 * 单击按**完整词语**切换选中/取消，竖向滑动只滚动、不选词。
 *
 * 布局刻意不做整页滚动：面板外层固定，正文区与开关区各自滚动，
 * 避免在正文区滑动时把整个面板一起推走。
 *
 * 入场：遮罩 200ms 淡入 + 面板 spring 上滑（约 360ms）；
 * 退场：面板 220ms 下滑、遮罩淡出，动画播完由调用方移除组合。
 */
@Composable
internal fun LocalFilterQuickSheet(
    text: String?,
    onDismiss: () -> Unit,
    backdrop: CouiBackdrop? = null,
) {
    val visible = text != null
    // 面板是页面内浮层，不是 Dialog：不接管返回键时系统返回会直接退出 APP。
    androidx.activity.compose.BackHandler(enabled = visible) { onDismiss() }
    // 退场动画期间 text 已置空，用最后一份内容撑住面板，避免闪成空白。
    var lastText by remember { mutableStateOf("") }
    val context = LocalContext.current
    val filterPresenter = remember { LocalFilterPresenter() }.invoke()
    val isDark = LocalCouiDarkTheme.current == true

    val input = rememberTextFieldState("")
    // 选中的是**字符下标**，不是词：横划经过哪个字就选哪个字，所以可以只选半个词。
    var selectedChars by remember { mutableStateOf<Set<Int>>(emptySet()) }
    // 换了帖子就重置：上一条帖子没确认的选词不能带进来。
    LaunchedEffect(text) {
        if (text != null) {
            lastText = text
            selectedChars = emptySet()
            input.edit { replace(0, length, "") }
        }
    }
    var forTimeline by remember { mutableStateOf(true) }
    var forNotification by remember { mutableStateOf(true) }
    var forSearch by remember { mutableStateOf(false) }
    var isRegex by remember { mutableStateOf(false) }

    // 连续选中的字合并成一个关键词；被空格/标点打断就各算一个。
    val selectedTokens =
        remember(selectedChars, lastText) { tokensOf(lastText, selectedChars) }

    val wordRanges = remember(lastText) { LocalFilterWords.wordRanges(lastText) }

    // 单击选中/取消：按完整词语切换，比单字更好用；横划仍然是逐字。
    fun toggleWord(range: IntRange) {
        val isOn = range.first in selectedChars
        selectedChars =
            if (isOn) {
                selectedChars - range.toSet()
            } else {
                selectedChars + range.toSet()
            }
    }

    fun toggleChar(index: Int, select: Boolean) {
        selectedChars =
            if (select) {
                selectedChars + index
            } else {
                selectedChars - index
            }
    }

    // 选中态是唯一真源：每次变化就把输入框重写成「关键词 关键词」。
    LaunchedEffect(selectedTokens) {
        val value = selectedTokens.joinToString(" ")
        if (input.text.toString() != value) {
            input.edit { replace(0, length, value) }
        }
    }

    // 面板每次打开都从干净状态开始：上一次没确认的选词绝不能带进下一条帖子。
    LaunchedEffect(visible) {
        if (visible) {
            selectedChars = emptySet()
            input.edit { replace(0, length, "") }
        }
    }

    Box(modifier = Modifier.fillMaxSize().zIndex(10f)) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(durationMillis = 200)),
            exit = fadeOut(tween(durationMillis = 220)),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ),
            )
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter =
                slideInVertically(
                    initialOffsetY = { it },
                    animationSpec =
                        spring(
                            dampingRatio = 0.86f,
                            stiffness = Spring.StiffnessMediumLow * 3.5f,
                        ),
                ),
            exit =
                slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(durationMillis = 220),
                ),
        ) {
            val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            // Surface 而不是裸 Column：HomeScreen 的 Box 不在任何 Surface 的内容作用域里，
            // LocalContentColor 默认是黑色，裸 Column 里的标题/开关文字会变成「深色模式下的黑字」。
            Surface(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.78f)
                        // 凝光玻璃：对时间线实时取景 + 30dp 模糊，罩一层半透明表面色。
                        .flareGlassSurface(
                            backdrop = backdrop,
                            isDark = isDark,
                            shape = shape,
                            blur = 30.dp,
                            tintColor = if (isDark) Color(0xE0141418) else Color(0xEFFFFFFF),
                        ),
                shape = shape,
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 拖拽条
                    Box(
                        modifier =
                            Modifier
                                .padding(top = 10.dp, bottom = 6.dp)
                                .size(width = 40.dp, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f))
                                .align(Alignment.CenterHorizontally),
                    )
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 2.dp),
                    ) {
                        Text(
                            text = "添加过滤词",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "单击词语即可选中/取消，横向划过可选任意单字",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }

                    SectionLabel(
                        title = "正文选词",
                        hint = if (selectedTokens.isEmpty()) "横划选字" else "${selectedTokens.size} 个关键词",
                        modifier =
                            Modifier
                                .padding(horizontal = 20.dp)
                                .padding(top = 12.dp),
                    )
                    SwipeTextPicker(
                        text = lastText,
                        ranges = wordRanges,
                        selectedChars = selectedChars,
                        onToggleChar = ::toggleChar,
                        onToggleWord = ::toggleWord,
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 8.dp),
                    )

                    CouiInputField(
                        state = input,
                        label = "关键词",
                        placeholder = "输入关键词",
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 12.dp),
                    )

                    // 开关区限定最大高度并内部滚动：面板外层不滚动，正文区滑动不会连带整页位移。
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 8.dp),
                    ) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 232.dp)
                                    .verticalScroll(rememberScrollState())
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f)),
                        ) {
                            ScopeRow("仅时间线", forTimeline) { forTimeline = it }
                            ScopeRow("仅通知", forNotification) { forNotification = it }
                            ScopeRow("仅搜索", forSearch) { forSearch = it }
                            ScopeRow("使用正则表达式", isRegex) { isRegex = it }
                        }
                    }
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(top = 2.dp, bottom = 16.dp)
                                .navigationBarsPadding(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // 面板内不再自绘：直接用 COUI 17 原生一级/次级胶囊按钮。
                        // 采样源在弹层内会取到「弹窗背后的帖子内容」，表现为按钮里透出帖子文字，
                        // 因此这里关闭实时模糊材质，只保留原生填色 + 凝光 + 轮廓光 + 跟手形变。
                        val buttonBackdrop: com.itos.coui.backdrop.CouiBackdrop? = null
                        val buttonTint = MaterialTheme.colorScheme.primary
                        com.itos.coui.button.Button(
                            modifier = Modifier.weight(1f),
                            onClick = onDismiss,
                            dark = isDark,
                            style = com.itos.coui.button.CouiButtonStyle.Secondary,
                            themeTint = buttonTint,
                            backdrop = buttonBackdrop,
                        ) {
                            Text(
                                text = "取消",
                                color = com.itos.coui.theme.LocalCouiContentColor.current,
                                maxLines = 1,
                            )
                        }
                        com.itos.coui.button.Button(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val keyword = input.text.toString().trim()
                                if (keyword.isEmpty()) return@Button
                                filterPresenter.add(
                                    UiKeywordFilter(
                                        keyword = keyword,
                                        forTimeline = forTimeline,
                                        forNotification = forNotification,
                                        forSearch = forSearch,
                                        expiredAt = null,
                                        isRegex = isRegex,
                                    ),
                                )
                                Toast.makeText(context, "已添加过滤词：$keyword", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            },
                            enabled = input.text.isNotBlank(),
                            dark = isDark,
                            style = com.itos.coui.button.CouiButtonStyle.Primary,
                            colors = com.itos.coui.button.CouiButtonDefaults.primaryColors(buttonTint),
                            themeTint = buttonTint,
                            backdrop = buttonBackdrop,
                        ) {
                            Text(
                                text = "确认",
                                color = com.itos.coui.theme.LocalCouiContentColor.current,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 连续选中的字符合并成关键词，空格/标点处断开。 */
private fun tokensOf(
    text: String,
    chars: Set<Int>,
): List<String> {
    val sorted = chars.filter { it in text.indices }.sorted()
    if (sorted.isEmpty()) return emptyList()
    val result = mutableListOf<String>()
    var runStart = sorted.first()
    var runEnd = runStart
    fun flush() {
        val token = text.substring(runStart, runEnd + 1)
        if (token.isNotBlank()) result += token
    }
    for (index in sorted.drop(1)) {
        if (index == runEnd + 1) {
            runEnd = index
        } else {
            flush()
            runStart = index
            runEnd = index
        }
    }
    flush()
    return result
}

/** 把选中的字符合并成连续区间，减少高亮 span 数量。 */
private fun selectedRanges(chars: Set<Int>): List<IntRange> {
    val sorted = chars.sorted()
    if (sorted.isEmpty()) return emptyList()
    val ranges = mutableListOf<IntRange>()
    var start = sorted.first()
    var end = start
    for (index in sorted.drop(1)) {
        if (index == end + 1) {
            end = index
        } else {
            ranges += start..end
            start = index
            end = index
        }
    }
    ranges += start..end
    return ranges
}

/**
 * 正文选字区：展示完整正文，手指横向划过的**每个字**都会切换选中态（主题色底色）。
 *
 * 约束：
 * - 竖向滑动不消费事件，交给外层滚动；只有判定为横向后才开始选字并吞掉事件。
 * - 一次划动只作用于**起手那一行**，斜着滑到别的行不会影响别行的已选内容，
 *   这样多行多选不会再互相取消。
 * - 起手字已选中时整次划动都是「擦除」，否则整次都是「涂抹」。
 * - 未超过触摸阈值就抬手视为单击，按词区间整体切换选中态。
 */
@Composable
private fun SwipeTextPicker(
    text: String,
    ranges: List<WordRange>,
    selectedChars: Set<Int>,
    onToggleChar: (Int, Boolean) -> Unit,
    onToggleWord: (IntRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentSelected by rememberUpdatedState(selectedChars)
    val currentToggle by rememberUpdatedState(onToggleChar)
    val currentWordToggle by rememberUpdatedState(onToggleWord)
    val currentRanges by rememberUpdatedState(ranges)
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val primary = MaterialTheme.colorScheme.primary

    val annotated =
        remember(text, selectedChars, primary) {
            buildAnnotatedString {
                append(text)
                selectedRanges(selectedChars).forEach { range ->
                    addStyle(
                        style =
                            SpanStyle(
                                color = primary,
                                background = primary.copy(alpha = 0.26f),
                            ),
                        start = range.first,
                        end = range.last + 1,
                    )
                }
            }
        }

    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f)),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
        ) {
            Text(
                text = annotated,
                // 与帖子详情页正文同款字号（PlatformTypography.postBody 在 Android 上就是 bodyLarge）。
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                onTextLayout = { layout = it },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .pointerInput(text) {
                            // key 只能是 text：选中态变化不能重启 pointerInput，
                            // 否则一次划动手势会被中途取消。
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val result = layout
                                var anchorLine = -1
                                var erasing = false
                                if (result != null && text.isNotEmpty()) {
                                    val offset =
                                        result
                                            .getOffsetForPosition(down.position)
                                            .coerceIn(0, text.length - 1)
                                    anchorLine = result.getLineForOffset(offset)
                                    erasing = currentSelected.contains(offset)
                                }
                                var total = Offset.Zero
                                var decided = false
                                var horizontal = false

                                fun paint(position: Offset) {
                                    val textLayout = layout ?: return
                                    if (text.isEmpty()) return
                                    val offset =
                                        textLayout
                                            .getOffsetForPosition(position)
                                            .coerceIn(0, text.length - 1)
                                    if (text[offset].isWhitespace()) return
                                    // 只涂起手那一行，避免斜划扫到别行把已选内容擦掉。
                                    if (textLayout.getLineForOffset(offset) != anchorLine) return
                                    currentToggle(offset, !erasing)
                                }

                                fun tapWord(position: Offset) {
                                    val textLayout = layout ?: return
                                    if (text.isEmpty()) return
                                    val offset =
                                        textLayout
                                            .getOffsetForPosition(position)
                                            .coerceIn(0, text.length - 1)
                                    currentWordToggle(LocalFilterWords.rangeAt(text, currentRanges, offset))
                                }

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    total += change.position - change.previousPosition
                                    if (!decided) {
                                        if (total.getDistance() > viewConfiguration.touchSlop) {
                                            decided = true
                                            // 以起手方向判定：竖向交给滚动，横向才选字。
                                            horizontal = abs(total.x) > abs(total.y)
                                            if (!horizontal) break
                                            paint(down.position)
                                            paint(change.position)
                                        }
                                    } else if (horizontal) {
                                        change.consume()
                                        paint(change.position)
                                    }
                                    if (!change.pressed) {
                                        // 没超过触摸阈值就抬手 = 单击，按词切换选中。
                                        if (!decided) tapWord(down.position)
                                        break
                                    }
                                }
                            }
                        },
            )
        }
    }
}

@Composable
private fun SectionLabel(
    title: String,
    hint: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(width = 3.dp, height = 14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 8.dp).weight(1f),
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ScopeRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
