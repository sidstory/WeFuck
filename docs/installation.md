# 安装指南

## 下载

从 [GitHub Releases](https://github.com/SymonChu/WeKite/releases) 下载 `WeFuck-<构建号>-<版本号>-release.zip`。仅发布 Zygisk ZIP，无需单独安装 APK 或 LSPosed。

- [GitHub Releases](https://github.com/SymonChu/WeKite/releases)
- [GitHub Actions](https://github.com/SymonChu/WeKite/actions/workflows/ci.yml) — 每夜构建产物, 不保证稳定

## 安装

### Root + Zygisk

1. 下载 `wefuck-zygisk` ZIP
2. 确保你的 Root 管理器中已启用任意 Zygisk 实现

    对于非 Magisk 用户, 请确保安装了任意 Zygisk 模块

    对于 Magisk 用户, 请确保在 Magisk 设置中启用了 `Zygisk`, *或* 安装了任意 Zygisk 模块

    如未安装 Zygisk 模块, 请安装以下三个中任意一个: [Zygisk Next](https://github.com/Dr-TSNG/ZygiskNext), [ReZygisk](https://github.com/PerformanC/ReZygisk/), [NeoZygisk](https://github.com/JingMatrix/NeoZygisk)

3. 在 Root 管理器中刷入模块 ZIP
4. 重启设备
5. 打开模块 WebUI, 为对应微信实例打开开关

    对于 Magisk 用户, 请使用第三方 WebUI 实现, 例如 [KsuWebUIStandalone](https://github.com/KOWX712/KsuWebUIStandalone)

6. 完全结束并重新启动微信
7. 打开微信「我 → 设置 → WeFuck 设置」配置功能，WebUI 只管理注入目标

详细操作和常见问题见 [Zygisk 模式](zygisk.md)。

## 从旧版迁移

先导出功能配置，在 LSPosed 中停用旧版 WeFuck，避免重复注入，再安装新版 ZIP。
不再支持 Xposed / 免 Root 加载。若加载失败，先检查 Zygisk、对应用户的注入开关和日志，参见 [Zygisk 模式](zygisk.md)。

## 下一步

- [配置指南](configuration.md) — 了解如何使用和配置功能
