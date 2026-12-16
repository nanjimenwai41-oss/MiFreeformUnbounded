package com.freeform.unbounded.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.freeform.unbounded.ConfigRepository
import com.freeform.unbounded.SMART_AOD_DURATIONS
import com.freeform.unbounded.TEMPORARY_AOD_DURATIONS
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AodWallpaperOptionsScreen(
    onBack: () -> Unit,
    enableBlur: Boolean,
    contentBottomPadding: Dp,
) {
    val config by ConfigRepository.config.collectAsState()
    val scrollBehavior = top.yukonga.miuix.kmp.basic.MiuixScrollBehavior()
    val blurBackdrop = rememberBlurBackdrop(enableBlur)
    val barColor = if (blurBackdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface

    Os4Surface(blurBackdrop) {
        Scaffold(
            topBar = {
                BlurredBar(blurBackdrop) {
                    TopAppBar(
                        color = barColor,
                        title = "息屏与壁纸效果",
                        largeTitle = "息屏与壁纸效果",
                        navigationIcon = {
                            Os4IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "返回",
                                    tint = MiuixTheme.colorScheme.primary,
                                )
                            }
                        },
                        scrollBehavior = scrollBehavior,
                    )
                }
            },
        ) { padding ->
            Box(
                modifier = if (blurBackdrop != null) Modifier.layerBackdrop(blurBackdrop) else Modifier,
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    overscrollEffect = null,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        top = padding.calculateTopPadding() + 8.dp,
                        end = 12.dp,
                        bottom = contentBottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item { Os4SectionHeader("息屏显示") }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Os4SwitchPreference(
                                title = "通知出现动画",
                                summary = "控制息屏通知变化时的动画；关闭后直接更新内容。修改后重启息屏显示",
                                startAction = { FeatureIcon(Icons.Rounded.AccessTime) },
                                checked = config.aodNotificationAnimationsEnabled,
                                onCheckedChange = ConfigRepository::setAodNotificationAnimationsEnabled,
                            )
                            Os4DropdownPreference(
                                title = "临时样式显示时长",
                                summary = "重启息屏显示后生效",
                                items = durationItems(TEMPORARY_AOD_DURATIONS, "跟随系统"),
                                selectedIndex = TEMPORARY_AOD_DURATIONS.indexOf(config.aodTemporaryDurationMs)
                                    .let { if (config.aodTemporaryDurationMs == 0) 0 else it + 1 }
                                    .coerceIn(0, TEMPORARY_AOD_DURATIONS.size),
                                onSelectedIndexChange = { index ->
                                    ConfigRepository.setAodTemporaryDurationMs(
                                        TEMPORARY_AOD_DURATIONS.getOrNull(index - 1) ?: 0,
                                    )
                                },
                                startAction = { FeatureIcon(Icons.Rounded.AccessTime) },
                            )
                            Os4DropdownPreference(
                                title = "智能样式停留时长",
                                summary = "重启息屏显示后生效",
                                items = durationItems(SMART_AOD_DURATIONS, "跟随系统"),
                                selectedIndex = SMART_AOD_DURATIONS.indexOf(config.aodSmartDurationMs)
                                    .let { if (config.aodSmartDurationMs == 0) 0 else it + 1 }
                                    .coerceIn(0, SMART_AOD_DURATIONS.size),
                                onSelectedIndexChange = { index ->
                                    ConfigRepository.setAodSmartDurationMs(
                                        SMART_AOD_DURATIONS.getOrNull(index - 1) ?: 0,
                                    )
                                },
                                startAction = { FeatureIcon(Icons.Rounded.AccessTime) },
                            )
                            Os4SwitchPreference(
                                title = "充电时持续显示息屏内容",
                                summary = "充电期间保持息屏内容显示，可能增加耗电。修改后重启息屏显示",
                                startAction = { FeatureIcon(Icons.Rounded.AccessTime) },
                                checked = config.aodAlwaysWhileChargingEnabled,
                                onCheckedChange = ConfigRepository::setAodAlwaysWhileChargingEnabled,
                            )
                            Os4SwitchPreference(
                                title = "省电模式下允许息屏显示",
                                summary = "允许普通省电模式下继续显示息屏内容；超级省电仍由系统控制。修改后重启息屏显示",
                                startAction = { FeatureIcon(Icons.Rounded.AccessTime) },
                                checked = config.aodAllowPowerSaveEnabled,
                                onCheckedChange = ConfigRepository::setAodAllowPowerSaveEnabled,
                            )
                        }
                    }
                    item { Os4SectionHeader("动态壁纸") }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Os4SwitchPreference(
                                title = "静音壁纸视频",
                                summary = "将 MAML 壁纸视频音量设为零，避免壁纸运行时播放声音。修改后重启 MiWallpaper",
                                startAction = { FeatureIcon(Icons.Rounded.Wallpaper) },
                                checked = config.wallpaperVideoMuted,
                                onCheckedChange = ConfigRepository::setWallpaperVideoMuted,
                            )
                            Os4SwitchPreference(
                                title = "壁纸视频循环播放",
                                summary = "让 MAML 壁纸视频持续循环。修改后重启 MiWallpaper",
                                startAction = { FeatureIcon(Icons.Rounded.Wallpaper) },
                                checked = config.wallpaperVideoLoopEnabled,
                                onCheckedChange = ConfigRepository::setWallpaperVideoLoopEnabled,
                            )
                            Os4DropdownPreference(
                                title = "壁纸视频缩放方式",
                                summary = "重启 MiWallpaper 后生效",
                                items = listOf("跟随壁纸", "按比例适配", "按比例裁剪", "默认测量"),
                                selectedIndex = config.wallpaperVideoScaleMode,
                                onSelectedIndexChange = ConfigRepository::setWallpaperVideoScaleMode,
                                startAction = { FeatureIcon(Icons.Rounded.Wallpaper) },
                            )
                            Os4SwitchPreference(
                                title = "关闭动态壁纸局部取色",
                                summary = "停止报告支持壁纸局部取色，可能影响系统动态配色。修改后重启 MiWallpaper",
                                startAction = { FeatureIcon(Icons.Rounded.Wallpaper) },
                                checked = config.wallpaperColorExtractionDisabled,
                                onCheckedChange = ConfigRepository::setWallpaperColorExtractionDisabled,
                            )
                            Os4SwitchPreference(
                                title = "关闭壁纸横向视差",
                                summary = "固定壁纸水平位置，不再随桌面分页移动。修改后重启 MiWallpaper",
                                startAction = { FeatureIcon(Icons.Rounded.Wallpaper) },
                                checked = config.wallpaperParallaxDisabled,
                                onCheckedChange = ConfigRepository::setWallpaperParallaxDisabled,
                            )
                            Os4SwitchPreference(
                                title = "关闭锁屏壁纸暗化",
                                summary = "忽略系统传入的壁纸暗化值，锁屏背景可能更亮。修改后重启 MiWallpaper",
                                startAction = { FeatureIcon(Icons.Rounded.Wallpaper) },
                                checked = config.wallpaperDimDisabled,
                                onCheckedChange = ConfigRepository::setWallpaperDimDisabled,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Icon(
        icon,
        contentDescription = null,
        modifier = Modifier.padding(end = 16.dp),
        tint = MiuixTheme.colorScheme.primary,
    )
}

private fun durationItems(durations: List<Int>, defaultLabel: String): List<String> =
    listOf(defaultLabel) + durations.map { "${it / 1_000} 秒" }
