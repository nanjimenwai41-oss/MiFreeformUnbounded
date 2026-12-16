package com.freeform.unbounded.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.freeform.unbounded.AppSettingsRepository
import com.freeform.unbounded.AppSettingsRestoreResult
import com.freeform.unbounded.BuildConfig
import com.freeform.unbounded.ConfigRepository
import com.freeform.unbounded.ConfigRestoreResult
import com.freeform.unbounded.InvalidSettingsBackupException
import com.freeform.unbounded.SettingsBackupCodec
import com.freeform.unbounded.SettingsBackupPayload
import com.freeform.unbounded.SettingsBackupTooLargeException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/** 第三个一级页面仅保留入口；所有外观控件在二级页面中调整。 */
@Composable
internal fun SettingsScreen(
    enableBlur: Boolean,
    contentBottomPadding: Dp,
    onOpenAppearance: () -> Unit,
    onOpenModuleInfo: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberBlurBackdrop(enableBlur)
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val createBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            val snapshot = SettingsBackupPayload(
                appearance = AppSettingsRepository.snapshot(),
                module = ConfigRepository.snapshot(),
            )
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val content = SettingsBackupCodec.encode(snapshot, BuildConfig.APPLICATION_ID)
                        val bytes = content.toByteArray(Charsets.UTF_8)
                        if (bytes.size > SettingsBackupCodec.MAX_BACKUP_BYTES) {
                            throw SettingsBackupTooLargeException()
                        }
                        context.contentResolver.openOutputStream(uri, "wt")
                            ?.use { it.write(bytes) }
                            ?: error("Unable to open backup destination")
                    }
                }
                Toast.makeText(
                    context,
                    if (result.isSuccess) "配置备份成功" else "配置备份失败",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    val openBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val defaults = SettingsBackupPayload(
                appearance = AppSettingsRepository.snapshot(),
                module = ConfigRepository.snapshot(),
            )
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)
                            ?.use { SettingsBackupCodec.decode(it, defaults) }
                            ?: error("Unable to open settings backup")
                    }
                }
                result.onSuccess { payload ->
                    val previousAppearance = AppSettingsRepository.snapshot()
                    val appearanceResult = runCatching {
                        AppSettingsRepository.restore(payload.appearance)
                    }.getOrDefault(AppSettingsRestoreResult.FAILED_PARTIAL)
                    if (appearanceResult != AppSettingsRestoreResult.SAVED) {
                        val message = if (appearanceResult == AppSettingsRestoreResult.FAILED) {
                            "配置导入失败，外观设置未能保存"
                        } else {
                            "配置导入失败，部分外观设置可能已保存"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        return@onSuccess
                    }
                    val configResult = runCatching {
                        ConfigRepository.restore(payload.module)
                    }.getOrDefault(ConfigRestoreResult.FAILED_PARTIAL)
                    when (configResult) {
                        ConfigRestoreResult.SAVED -> {
                            Toast.makeText(context, "配置导入成功", Toast.LENGTH_SHORT).show()
                        }
                        ConfigRestoreResult.SYNC_PENDING -> {
                            Toast.makeText(
                                context,
                                "外观已保存，模块配置等待 LSPosed 同步",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                        ConfigRestoreResult.FAILED,
                        ConfigRestoreResult.FAILED_PARTIAL -> {
                            val rollbackResult = runCatching {
                                AppSettingsRepository.restore(previousAppearance)
                            }.getOrDefault(AppSettingsRestoreResult.FAILED_PARTIAL)
                            val rollbackFailed = rollbackResult != AppSettingsRestoreResult.SAVED
                            val message = when {
                                configResult == ConfigRestoreResult.FAILED_PARTIAL || rollbackFailed ->
                                    "配置导入失败，部分设置可能已保存"
                                else -> "配置导入失败，设置未能保存"
                            }
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                }.onFailure { error ->
                    val message = when (error) {
                        is SettingsBackupTooLargeException -> "配置文件过大"
                        is InvalidSettingsBackupException -> "配置文件格式或版本无效"
                        else -> "配置导入失败"
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    Os4Surface(backdrop) {
    Scaffold(topBar = {
        BlurredBar(backdrop) {
            TopAppBar(title = "设置", largeTitle = "设置", scrollBehavior = scrollBehavior,
                color = if (backdrop != null) Color.Transparent else colors.surface)
        }
    }) { padding ->
        Box(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection)
                    .scrollEndHaptic().overScrollVertical(),
                contentPadding = PaddingValues(12.dp, padding.calculateTopPadding() + 8.dp, 12.dp, contentBottomPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                overscrollEffect = null,
            ) {
                item { Os4SectionHeader("模块") }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Os4ArrowPreference(title = "外观", summary = "主题、颜色、模糊、导航与手势",
                            startAction = { Icon(Icons.Rounded.Palette, null, Modifier.padding(end = 16.dp), tint = colors.primary) },
                            onClick = onOpenAppearance)
                        Os4ArrowPreference(title = "模块说明", summary = "功能介绍与使用说明",
                            startAction = { Icon(Icons.Rounded.Description, null, Modifier.padding(end = 16.dp), tint = colors.primary) },
                            onClick = onOpenModuleInfo)
                        Os4ArrowPreference(title = "关于", summary = "版本信息与开源项目",
                            startAction = { Icon(Icons.Rounded.Info, null, Modifier.padding(end = 16.dp), tint = colors.primary) },
                            onClick = onOpenAbout)
                    }
                }
                item { Os4SectionHeader("数据迁移") }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Os4ArrowPreference(
                            title = "备份配置",
                            summary = "保存外观与模块功能设置",
                            startAction = {
                                Icon(Icons.Rounded.FileDownload, null, Modifier.padding(end = 16.dp), tint = colors.primary)
                            },
                            onClick = { createBackup.launch("mifreeform-settings.json") },
                        )
                        Os4ArrowPreference(
                            title = "导入配置",
                            summary = "从备份文件恢复，包括其他包名的备份",
                            startAction = {
                                Icon(Icons.Rounded.FileUpload, null, Modifier.padding(end = 16.dp), tint = colors.primary)
                            },
                            onClick = { openBackup.launch(arrayOf("application/json", "text/*")) },
                        )
                    }
                }
            }
        }
    }
    }
}
