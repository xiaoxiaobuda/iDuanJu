package app.iduanju.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.iduanju.IdjApp
import app.iduanju.data.BottomTabPrefs
import app.iduanju.ui.components.ButtonSize
import app.iduanju.ui.components.ButtonTone
import app.iduanju.ui.components.GlassButton
import app.iduanju.ui.components.GlassSwitch
import app.iduanju.ui.components.GlassToast
import app.iduanju.ui.theme.IdjThemeColors
import kotlin.math.roundToInt

private data class TabMeta(val key: String, val label: String, val sub: String, val icon: ImageVector)

private val TAB_META: List<TabMeta> = listOf(
    TabMeta(BottomTabPrefs.KEY_HOME, "首页", "推荐、频道与继续观看", Icons.Filled.Home),
    TabMeta(BottomTabPrefs.KEY_DISCOVER, "找剧", "分类浏览与筛选", Icons.Filled.Explore),
    TabMeta(BottomTabPrefs.KEY_MUSIC, "音乐", "歌单、排行与播放器", Icons.Filled.MusicNote),
    TabMeta(BottomTabPrefs.KEY_NOVEL, "小说", "书源、阅读与听书", Icons.Filled.MenuBook),
    TabMeta(BottomTabPrefs.KEY_RSS, "阅读", "RSS / Atom 订阅与阅读插件", Icons.Filled.RssFeed),
    TabMeta(BottomTabPrefs.KEY_TOOLS, "工具", "插件工具与工具市场", Icons.Filled.Build),
    TabMeta(BottomTabPrefs.KEY_PROFILE, "我的", "收藏、历史、备份与设置", Icons.Filled.Person),
)

private fun metaOf(key: String): TabMeta = TAB_META.firstOrNull { it.key == key }
    ?: TabMeta(key, BottomTabPrefs.DEFAULT_LABELS[key] ?: key, "", Icons.Filled.Person)

private data class TabPreset(val title: String, val sub: String, val keys: List<String>)

private val TAB_PRESETS: List<TabPreset> = listOf(
    TabPreset(
        "默认排序",
        "首页 · 找剧 · 音乐 · 小说 · 阅读 · 工具 · 我的（超过 4 个自动折叠）",
        BottomTabPrefs.DEFAULT_ORDER,
    ),
    TabPreset(
        "极简三栏",
        "首页 · 找剧 · 我的（不超过 4 个，不折叠）",
        listOf(BottomTabPrefs.KEY_HOME, BottomTabPrefs.KEY_DISCOVER, BottomTabPrefs.KEY_PROFILE),
    ),
    TabPreset(
        "影音优先",
        "首页 · 找剧 · 音乐 · 我的",
        listOf(BottomTabPrefs.KEY_HOME, BottomTabPrefs.KEY_DISCOVER, BottomTabPrefs.KEY_MUSIC, BottomTabPrefs.KEY_PROFILE),
    ),
    TabPreset(
        "阅读优先",
        "首页 · 找剧 · 小说 · 阅读 · 我的（折叠，滑动展开）",
        listOf(
            BottomTabPrefs.KEY_HOME,
            BottomTabPrefs.KEY_DISCOVER,
            BottomTabPrefs.KEY_NOVEL,
            BottomTabPrefs.KEY_RSS,
            BottomTabPrefs.KEY_PROFILE,
        ),
    ),
)

/**
 * 底部导航栏设置：功能增删开关、拖拽/上下移排序、快捷排序预设。
 * 可见功能超过 [BottomTabPrefs.MAX_COLLAPSED_TABS] 个时，底部栏折叠为 4 个槽位，左右滑动或点右上角箭头展开完整菜单。
 */
@Composable
fun BottomNavSettingsScreen(onBack: () -> Unit) {
    val c = IdjThemeColors
    val settings = IdjApp.instance.settings
    val density = LocalDensity.current
    val rowHeight = 60.dp
    val rowHeightPx = with(density) { rowHeight.toPx() }

    // 本地顺序副本：非拖拽时与设置保持同步；拖拽 / 上下移时即时更新。
    val localOrder = remember {
        mutableStateListOf<String>().apply { addAll(settings.allBottomTabKeys()) }
    }
    val savedOrder = settings.bottomTabOrder
    LaunchedEffect(savedOrder) {
        val fresh = settings.allBottomTabKeys()
        if (localOrder.toList() != fresh) {
            localOrder.clear()
            localOrder.addAll(fresh)
        }
    }

    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val visibleKeys = settings.orderedBottomTabKeys()
    val visibleCount = visibleKeys.size

    fun persist(next: List<String>) {
        localOrder.clear()
        localOrder.addAll(next)
        settings.setBottomTabOrder(next)
    }

    fun moveBy(from: Int, delta: Int) {
        val to = from + delta
        if (from !in localOrder.indices || to !in localOrder.indices) return
        val next = localOrder.toMutableList()
        val item = next.removeAt(from)
        next.add(to, item)
        persist(next)
    }

    fun finishDrag() {
        val key = dragKey ?: return
        val from = localOrder.indexOf(key)
        val offset = dragOffset
        dragKey = null
        dragOffset = 0f
        if (from < 0) return
        val target = (from + (offset / rowHeightPx).roundToInt()).coerceIn(0, localOrder.lastIndex)
        if (target != from) {
            val next = localOrder.toMutableList()
            next.removeAt(from)
            next.add(target, key)
            persist(next)
        }
    }

    SettingsPage(title = "底部导航栏", onBack = onBack) {
        Note("开启的功能会按下面的顺序显示在底部导航栏；可见功能超过 ${BottomTabPrefs.MAX_COLLAPSED_TABS} 个时自动折叠为 4 个槽位，左右滑动底部栏可直接快速切换相邻功能，点右上角箭头才展开完整功能菜单。")

        Group("快捷排序", footer = "一键套用常用布局，套用后仍可拖动或用 ↑ ↓ 微调。") {
            TAB_PRESETS.forEachIndexed { i, preset ->
                if (i > 0) RowDivider()
                val active = visibleKeys == preset.keys
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            settings.applyBottomTabPreset(preset.keys)
                            val fresh = settings.allBottomTabKeys()
                            localOrder.clear()
                            localOrder.addAll(fresh)
                            GlassToast.show("已套用「${preset.title}」", long = false)
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            preset.title,
                            color = if (active) c.accent else c.text,
                            fontSize = 16.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        Text(
                            preset.sub,
                            color = c.secondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (active) {
                        Spacer(Modifier.width(8.dp))
                        Text("当前", color = c.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Group("功能开关与排序", footer = "长按左侧 ≡ 拖动排序，或用 ↑ ↓ 微调；关闭开关即可从底部栏移除该功能（至少保留 1 个）。") {
            localOrder.forEachIndexed { index, key ->
                if (index > 0) RowDivider()
                val meta = metaOf(key)
                val visible = settings.bottomTabVisible(key)
                val dragging = dragKey == key
                val canHide = !visible || visibleCount > 1
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer { translationY = if (dragging) dragOffset else 0f }
                        .background(if (dragging) c.glass else Color.Transparent)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 拖动手柄：长按后上下拖动排序
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(key, localOrder.size) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        dragKey = key
                                        dragOffset = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffset += dragAmount.y
                                    },
                                    onDragEnd = { finishDrag() },
                                    onDragCancel = {
                                        dragKey = null
                                        dragOffset = 0f
                                    },
                                )
                            }
                            .semantics { contentDescription = "拖动排序 ${meta.label}" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.DragHandle, contentDescription = null, tint = c.secondary, modifier = Modifier.size(22.dp))
                    }
                    Icon(
                        meta.icon,
                        contentDescription = null,
                        tint = if (visible) c.text else c.text.copy(alpha = 0.4f),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f).padding(end = 4.dp)) {
                        Text(
                            meta.label,
                            color = c.text.copy(alpha = if (visible) 1f else 0.5f),
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (meta.sub.isNotEmpty()) {
                            Text(
                                meta.sub,
                                color = c.secondary.copy(alpha = if (visible) 1f else 0.5f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    val canUp = index > 0
                    val canDown = index < localOrder.lastIndex
                    Icon(
                        Icons.Filled.KeyboardArrowUp,
                        contentDescription = "上移 ${meta.label}",
                        tint = if (canUp) c.text.copy(alpha = 0.75f) else c.text.copy(alpha = 0.2f),
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canUp) { moveBy(index, -1) },
                    )
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "下移 ${meta.label}",
                        tint = if (canDown) c.text.copy(alpha = 0.75f) else c.text.copy(alpha = 0.2f),
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canDown) { moveBy(index, 1) },
                    )
                    Spacer(Modifier.width(4.dp))
                    GlassSwitch(
                        checked = visible,
                        onCheckedChange = { on ->
                            if (settings.setBottomTabVisible(key, on)) {
                                GlassToast.show(
                                    if (on) "已添加「${meta.label}」到底部导航" else "已从底部导航移除「${meta.label}」",
                                    long = false,
                                )
                            } else {
                                GlassToast.show("至少保留一个底部功能", long = false)
                            }
                        },
                        enabled = canHide,
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton(
                text = "恢复默认",
                modifier = Modifier.weight(1f),
                tone = ButtonTone.Glass,
                size = ButtonSize.Regular,
                onClick = {
                    settings.resetBottomNavToDefault()
                    val fresh = settings.allBottomTabKeys()
                    localOrder.clear()
                    localOrder.addAll(fresh)
                    GlassToast.show("已恢复默认底部导航", long = false)
                },
            )
            GlassButton(
                text = "全部开启",
                modifier = Modifier.weight(1f),
                tone = ButtonTone.Glass,
                size = ButtonSize.Regular,
                onClick = {
                    for (k in BottomTabPrefs.DEFAULT_ORDER) settings.setBottomTabVisible(k, true)
                    GlassToast.show("已开启全部底部功能", long = false)
                },
            )
        }
    }
}
