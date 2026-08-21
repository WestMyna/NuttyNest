# Samsung 真机双主题页面截图

- 采集日期：2026-08-20
- 设备：Samsung Galaxy S23（SM-S911B）
- 分辨率：1080 × 2340
- 渠道：国内 `cn`
- 安装包：`app-cn-debug.apk`
- 应用包名：`com.nuttynest.storage`
- 语言：简体中文
- 数据：真机当前本地数据与权限状态

## 页面索引

| 页面 | 浅色模式 | 深色模式 |
| --- | --- | --- |
| P-01 小窝 | [查看](light/P-01_nest.png) | [查看](dark/P-01_nest.png) |
| P-02 扫描中 | [查看](light/P-02_scanning.png) | [查看](dark/P-02_scanning.png) |
| P-03 扫描结果 | [查看](light/P-03_result.png) | [查看](dark/P-03_result.png) |
| P-04 粮仓 | [查看](light/P-04_granary.png) | [查看](dark/P-04_granary.png) |
| P-05 巨型松果 | [查看](light/P-05_big-files.png) | [查看](dark/P-05_big-files.png) |
| P-06 分类详情 | [查看](light/P-06_category.png) | [查看](dark/P-06_category.png) |
| P-07 文件浏览 | [查看](light/P-07_browse.png) | [查看](dark/P-07_browse.png) |
| P-08 搜索 | [查看](light/P-08_search.png) | [查看](dark/P-08_search.png) |
| P-09 移动目标 | [查看](light/P-09_move-target.png) | [查看](dark/P-09_move-target.png) |
| P-10 待拆的礼物盒 | [查看](light/P-10_apk.png) | [查看](dark/P-10_apk.png) |
| P-11 冬眠伙伴 | [查看](light/P-11_hibernate.png) | [查看](dark/P-11_hibernate.png) |
| P-12 双胞胎松果 | [查看](light/P-12_duplicates.png) | [查看](dark/P-12_duplicates.png) |
| P-13 长得像的照片 | [查看](light/P-13_similar.png) | [查看](dark/P-13_similar.png) |
| P-14 空壳松果 | [查看](light/P-14_empty-items.png) | [查看](dark/P-14_empty-items.png) |
| P-15 快递箱 | [查看](light/P-15_downloads.png) | [查看](dark/P-15_downloads.png) |
| P-16 树洞 | [查看](light/P-16_hollow.png) | [查看](dark/P-16_hollow.png) |
| P-17 小松的建议 | [查看](light/P-17_picks.png) | [查看](dark/P-17_picks.png) |
| P-18 小窝的变化 | [查看](light/P-18_trend.png) | [查看](dark/P-18_trend.png) |
| P-19 谁占得最多 | [查看](light/P-19_app-usage.png) | [查看](dark/P-19_app-usage.png) |
| P-20 打包好的松果袋 | [查看](light/P-20_archives.png) | [查看](dark/P-20_archives.png) |
| P-21 秘密树洞 | [查看](light/P-21_secret.png) | [查看](dark/P-21_secret.png) |
| P-22 权限说明 | [查看](light/P-22_permission.png) | [查看](dark/P-22_permission.png) |
| P-23 首次引导 | [查看](light/P-23_onboarding.png) | [查看](dark/P-23_onboarding.png) |
| P-24 整理 | [查看](light/P-24_tidy.png) | [查看](dark/P-24_tidy.png) |
| P-25 储藏室 | [查看](light/P-25_pantry.png) | [查看](dark/P-25_pantry.png) |
| P-26 松鼠洞 | [查看](light/P-26_burrow.png) | [查看](dark/P-26_burrow.png) |

## 验收结果

- 浅色模式 26 张，深色模式 26 张，共 52 张。
- 52 张截图均为 1080 × 2340，包含 Samsung 真机状态栏与系统导航栏。
- 同一页面的浅色、深色文件均不相同，52 张截图之间没有重复文件。
- 截图时前台应用为国内渠道包 `com.nuttynest.storage`；Google 渠道进程未运行。
- 文件、安装包、应用占用等页面保留国内渠道在真机上读取到的实际数据，没有注入模拟数据。

## 目录

- `light/`：国内渠道浅色模式 P-01～P-26。
- `dark/`：国内渠道深色模式 P-01～P-26。
- 之前误用 Google 渠道采集的深色截图已移出本目录，保存在 `../screenshot_legacy/gp-dark-20260820/`，需要时仍可恢复。

## 重新采集

截图脚本固定启动国内 `cn` 包：

```shell
NUTTY_THEME=light ./tools/capture_samsung_pages.sh
NUTTY_THEME=dark ./tools/capture_samsung_pages.sh
```

也可以在命令末尾指定页面编号，只重新采集部分页面。
