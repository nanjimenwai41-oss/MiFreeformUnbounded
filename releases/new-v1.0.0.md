# MiFreeformUnbounded v1.0.0

2026-12-16 · 正式版 / Stable · versionCode `1`

## 安装与迁移

新用户安装 **MiFreeformUnbounded-v1.0.0.apk**，在 LSPosed 启用模块。新包名为 `io.github.nanjimenwai41_oss.mifreeformunbounded`。

旧包名用户请先保留旧应用和数据。

1. 在[项目发布页](https://github.com/nanjimenwai41-oss/MiFreeformUnbounded/releases/tag/new-v1.0.0)下载 **MiFreeformUnbounded-migration-v1.0.0.apk**，覆盖安装到同签名的旧版。若提示签名冲突，请保留旧应用，手动记录原配置。
2. 在旧应用的“设置”中选择“备份配置”，保存 JSON 文件。随后在 LSPosed 停用旧模块。
3. 安装并启用新版，在“设置”中选择“导入配置”，按提示重启相关作用域。确认配置生效后再卸载旧版。

## 更新

- 新增息屏通知动画、临时与智能样式时长、充电常显、普通省电模式显示控制。
- 新增动态壁纸视频静音、循环和缩放方式，可关闭局部取色、横向视差或暗化。增加壁纸缩放转场与息屏样式兼容选项。
- 支持 OS3、OS4、液态玻璃三种悬浮底栏样式，关闭悬浮底栏后收起样式选项。

新选项尚待 HyperOS 实机验证。景深强开仅支持雪山超级壁纸。息屏转入锁屏时遮罩可能短暂错位，冷启动后及首次解锁前的恢复仍待验证。

## English

Install **MiFreeformUnbounded-v1.0.0.apk** and enable it in LSPosed. This release uses a new application ID.

For an older installation, install the matching **migration** APK from the [project release](https://github.com/nanjimenwai41-oss/MiFreeformUnbounded/releases/tag/new-v1.0.0) over the old app. Export a JSON backup in Settings, disable the old module, then install and enable the new one. Import the backup and restart the affected scopes. Keep the old app until you verify the settings. If signatures differ, record your settings manually before switching.

New options cover AOD notification animation, temporary and smart display durations, charging, regular battery saver, wallpaper video audio, looping, scaling, local colors, parallax and dimming. Wallpaper zoom and AOD style compatibility depend on the engine. Floating navigation offers OS3, OS4 and liquid glass.

The new hooks await HyperOS device testing. Forced depth supports Snowmountain only. Brief mask misalignment may occur during AOD transitions. Cold-boot and pre-unlock recovery remain unverified.
