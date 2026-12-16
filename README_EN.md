# MiFreeformUnbounded

[中文](README.md) · [English](README_EN.md)

A freeform-window, lock-screen glass-clock, and Super-wallpaper depth module for HyperOS 3/4.

[Stable v1.0.0](https://github.com/nanjimenwai41-oss/MiFreeformUnbounded/releases/tag/new-v1.0.0) · [Changelog](CHANGELOG.md)

## Features

1. **Freeform-window boundary protection**: set the minimum window area kept visible at screen edges, from 8 to 2000px. The default is 196px.
2. **Lock-screen glass clock**: enable the glass clock in supported scenes where the system normally restricts it. It may increase power use, and some digit materials are unsupported.
3. **Super-wallpaper depth**: place wallpaper foreground objects in front of the lock-screen clock. Depth forcing currently supports only the Snowmountain Super wallpaper. The official style nearly hides the clock when depth is enabled, so other wallpapers may not be adapted later.

## Requirements

- HyperOS 3/4 on Android 12 or later.
- An installed and enabled framework supporting Modern LibXposed API 102.
- Compatibility depends on the system build; not every HyperOS device is supported.

## Installation and use

1. Install the APK and enable the module in LSPosed.
2. Open Configuration and enable the features you need.
3. Restart the relevant scopes from Home to apply the module and settings.

The static scope covers System UI, the AOD and lock-screen editor, MiWallpaper, and the Moon, Snowmountain, Geometry, Saturn, Earth, and Mars Super wallpapers. Missing wallpapers do not need to be installed.

## Upgrading from the old package

Version 1.0.0 starts a new version sequence under the new application ID. New users should install MiFreeformUnbounded-v1.0.0.apk.

1. Install MiFreeformUnbounded-migration-v1.0.0.apk over the old app if the signatures match. In Settings, export a JSON backup.
2. Disable the old module in LSPosed. Install and enable the new package, import your backup in Settings and restart the affected scopes.
3. Verify the settings before uninstalling the old app. If signatures differ, keep the old app and copy your settings manually.

## Known issues

- Brief foreground/clock-mask misalignment can occur during AOD-to-lock-screen transitions.
- Depth recovery after a full cold boot and before the first unlock has not completed device testing.

See the [release notes](releases/new-v1.0.0.md) for details.

## Reporting problems

Include the device model, HyperOS and Android versions, module and framework versions, and steps to reproduce. Include a transition recording for depth-related problems.

## License

[GNU Affero General Public License v3.0](LICENSE)
