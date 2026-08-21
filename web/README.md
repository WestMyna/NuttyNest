# NuttyNest 松果小窝 · HTML 高保真原型

这份原型的唯一读者是 Android 开发者，目标是让 Compose 端能 1:1 还原。所以它优先保证**尺寸精确**和**结构可对照**，而不是 Web 工程最佳实践。

设计依据全部来自仓库根目录的三份文档，本原型不新增任何设计决策：

- [`docs/UI_DESIGN.md`](../docs/UI_DESIGN.md) — 色彩、字阶、间距、组件、页面线框、动效、多语言
- [`docs/PRD.md`](../docs/PRD.md) — 功能范围与页面清单
- [`docs/ASSET_SPEC.md`](../docs/ASSET_SPEC.md) — 图片资产规格

## 运行

```bash
cd web
npm install
npm run dev      # http://localhost:5273
npm run typecheck
npm run build
```

## 三条硬约束

1. **1dp = 1px**。视口固定 360×800，所有尺寸直接抄 UI_DESIGN 的 dp 数值，没有 rem、没有响应式断点。你在浏览器里量到多少 px，Compose 里就写多少 dp。
2. **DOM 结构对齐 Compose 组件树**。一个 Vue 组件对应一个未来的 Composable，命名一一映射，见下方映射表。
3. **不引入 UI 框架**。Ant Design Vue / Vant 的内置 DOM 与默认样式会污染对照关系，§6 的组件全部手写。

## 全局开关

顶部工具条的按钮，也可以直接写进 URL，方便截图和分享特定组合：

| 开关 | URL 参数 | 取值 |
| --- | --- | --- |
| 深浅色 | `theme` | `light` / `dark` |
| 语言 | `lang` | `zh-CN` / `en` |
| 标注模式 | `spec` | `on` / `off` |
| 减少动效 | `motion` | `reduce` |
| 字号档位 | `fs` | `small` / `standard` / `large`（0.9 / 1.0 / 1.15，见 UI_DESIGN §4.3） |

深浅色、语言、减少动效、字号档位在原型里也有页面入口：P-26 松鼠洞首页的「小窝设置」四行。

滚动与手势这几种状态平时要用手才能进，为了能截图复现，另给三个只读 flag（没有工具条按钮，只能写 URL）：

| flag | 作用 | 例子 |
| --- | --- | --- |
| `sy` | 挂载后把滚动容器预设到指定位置（px），用来复现折叠态与吸顶态 | `#/p/P-24?sy=240` |
| `sel` | 直接进入多选态，并预选前两项（顶栏切「已选 N 项」、批量栏升起、导航下沉） | `#/p/P-05?sel=1` |
| `swipe` | 把第一行的左滑快捷块预先划开；P-06 会同时切到列表态，否则宫格里没有行可划 | `#/p/P-16?swipe=1` |

例如 `#/p/P-12?theme=dark&lang=en&spec=on`。页面自身的形态切换用 `?v=`：

| 变体 | 页面 |
| --- | --- |
| `filled` / `empty` | P-03 / P-05 / P-06 / P-07 / P-09 / P-10 / P-12 / P-13 / P-14 / P-15 / P-16 / P-17 / P-19 / P-20 |
| `error` | P-06（通用加载失败态的样板，其余列表页照抄这一套） |
| `granted` / `denied` | P-11 |
| `locked` / `unlocked` | P-21 |
| `cn` / `play` | P-22 |

**标注模式**是这份原型相对静态设计稿的核心价值：开启后每个组件叠加虚线描边和组件名角标（如 `NutListItem 80dp`），可以直接量取 dp 值。

## 目录结构

```
src/
  design/tokens.ts        唯一事实来源：色板 / 间距 / 圆角 / 阴影 / 字阶 / 动效
  styles/tokens.css       对应的 CSS 变量，:root 与 [data-theme=dark] 两套
  styles/typography.css   .t-d1 … .t-c2，字号一律 calc(标准值 * var(--fs))
  i18n/                   zh-CN / en 文案，键名遵循 §12.7 的 {page}_{element}_{semantic}
  stores/                 theme / locale / fontScale / spec / selection / urlFlag
  composables/            滚动状态 / 多选 / 长按 / 左滑 / 变体 / Tab 导航
  mock/                   假数据，数值取自 UI_DESIGN 线框里的示例
  components/shell/       设备外壳
  components/asset/       图标与插画的注册表 + 三级回落
  components/base/        §6 基础组件库
  components/nav/         顶栏与底部导航
  components/chart/       四个图表
  components/biz/         业务组合组件
  pages/                  26 个页面 + registry.ts 登记表
  gallery/                总览页与单屏查看器
```

## Vue → Compose 映射表

### 外壳

| Vue 组件 | Compose 对应 | 说明 |
| --- | --- | --- |
| `shell/DeviceFrame.vue` | 无 | 仅 Web，模拟 360×800 机身 |
| `shell/StatusBar.vue` | 系统状态栏 | 仅 Web，对应 24dp 的 `statusBars` inset |
| `shell/AppScaffold.vue` | `Scaffold` | `topBar` → `topBar`，`bottom` → `bottomBar`，`bottomNav` → `NavigationBar` |

`AppScaffold` 里底部导航是绝对定位的浮层，不占流式高度，列表靠 `contentPadding` 避让 — 对应 Compose 里 `Scaffold` 的 `PaddingValues` + `LazyColumn(contentPadding = ...)`。批量操作栏升起时直接盖住导航栏，不会在下方留空隙。

`AppScaffold` 同时是全应用唯一的滚动状态源：它记 `scrollTop` / 方向 / 是否正在滚，用 `provide` 下发（`composables/useScrollState.ts`），并通过插槽参数把 `collapsed`（顶栏是否该折叠）、`shrunk`（悬浮按钮是否该收缩）交给页面。对应 Compose 里把一个 `LazyListState` 同时喂给 `TopAppBar` 的 `scrollBehavior` 和 FAB。

### 基础组件（UI_DESIGN §6）

| Vue 组件 | Compose 对应 | 关键规格 |
| --- | --- | --- |
| `base/NutButton.vue` | `Button` / `OutlinedButton` / `TextButton` / `FloatingActionButton` | 七型：primary 52dp、secondary 48dp、text、danger、icon 44dp、fab 56dp、pill 32dp（`tone` 选 outline / filled / tonal，触控区补到 44dp）；全部胶囊圆角 |
| `base/NutCard.vue` | `Card` / `Surface` | 五型：granary / entry / suggest / group / plain；除 group 外都带 16dp 内边距，高度一律最小高度；深色模式无阴影、改 1dp 描边 |
| `base/NutChip.vue` | `FilterChip` | 32dp 高，选中态换底色 + 描边 + 文字色 |
| `base/NutCheckbox.vue` | `Checkbox` | 圆形，24dp，勾选走弹性缩放 |
| `base/NutListItem.vue` | `ListItem` + `combinedClickable` | 三档高度：single 56dp / double 72dp / thumb 80dp；`select-mode` 决定复选框是常驻还是长按才出（§6.4 两类选择模型） |
| `base/NutDialog.vue` | `AlertDialog` | 顶部带 88dp 插画 |
| `base/NutSheet.vue` | `ModalBottomSheet` | 顶部 32×4dp 抓手 |
| `base/NutSnackbar.vue` | `Snackbar` | 带倒计时进度条 |
| `base/NutEmpty.vue` | 自定义 `Column` | 200dp 插画 + 标题 + 说明 + 可选按钮，`anim` 选 breathe / leaf / sway / sparkle 四种之一（§6.12），装饰粒子在组件内画 SVG，Android 侧对应 Canvas |
| `base/NutBadge.vue` | `AssistChip` / `Badge` | §10.2 要求状态不只靠颜色，所以恒带文字 |
| `base/NutProgressBar.vue` | `LinearProgressIndicator` | 胶囊，可选跟随进度的松果头 |
| `nav/TopBar.vue` | `TopAppBar` + `exitUntilCollapsedScrollBehavior` | 固定 56dp；滚过 8dp 出分割线，滚过 24dp 淡入紧凑标题、点它回顶 |
| `nav/LargeTitle.vue` | `LargeTopAppBar` 的标题区 | 48dp 大标题块，排在滚动内容首位，跟着列表滚走（§6.6） |
| `nav/SelectTopBar.vue` | `TopAppBar` | 多选态顶栏：✕ + 已选 N 项 + 全选 |
| `nav/BackToTop.vue` | `FloatingActionButton(small)` + `animateScrollTo(0)` | 40dp，滚过 1200dp 弹入，批量态隐藏 |
| `nav/BottomNav.vue` | `NavigationBar` | 4 个 Tab，选中切 filled 图标并弹跳；不随滚动隐藏，只在多选态下沉 |

### 图表

| Vue 组件 | Compose 对应 | 关键规格 |
| --- | --- | --- |
| `chart/GranaryRing.vue` | `Canvas` + `drawArc` | 外径 160dp、环宽 18dp、分段间隙 2dp、超 90% 整环转蜂蜜黄 |
| `chart/StackedBar.vue` | `Canvas` / `Row` | 分段间 1dp 间隙 |
| `chart/TrendChart.vue` | `Canvas` + `Path.cubicTo` | 平滑曲线 + 渐变填充 |
| `chart/DonutChart.vue` | `Canvas` + `drawArc` | 与 GranaryRing 同一套视觉语言，无中心文字 |

Web 端用 SVG 是因为写起来直观，Compose 端一律用 `Canvas`，不要引第三方图表库。

### 业务组件

| Vue 组件 | Compose 对应 | 用在哪 |
| --- | --- | --- |
| `biz/FeatureCard.vue` | `NutCard` + `Row` | P-01 / P-24 / P-25 功能入口 |
| `biz/SuggestCard.vue` | `NutCard` + `Column` | P-01 / P-17 / P-24 建议卡 |
| `biz/GroupCard.vue` | `NutCard` + `Row` | P-03 / P-10 / P-15 分组 |
| `biz/FileRow.vue` | `NutListItem` | 所有文件列表；文件名中间省略 |
| `biz/AppRow.vue` | `NutListItem` | P-11 / P-19 |
| `biz/PhotoGrid.vue` | `LazyVerticalGrid` + `pointerInput` | P-06 / P-13 / P-21；多选态下手指划过连续选中 |
| `biz/SectionHeader.vue` | `LazyListScope.stickyHeader` | 40dp 吸顶分组头，`--stick-y` 决定贴在筛选行下沿还是容器顶部 |
| `biz/DateHeader.vue` | 同上 | P-06 日期分组，是 `SectionHeader` 的一种用法 |
| `biz/SwipeRow.vue` | `SwipeToDismissBox` / `anchoredDraggable` | 左滑露出 72dp 快捷块，阈值 36dp、单行互斥 |
| `biz/RowMoreSheet.vue` | `ModalBottomSheet` | 行尾 `⋯` 的四项操作 |
| `biz/BulkActionBar.vue` | `Scaffold.bottomBar` | 批量选择时升起 |
| `biz/PathBreadcrumb.vue` | `LazyRow` | P-07 / P-09 |
| `biz/PageIntro.vue` | `Row` | 各功能页顶部的插画 + 一句话 |
| `biz/ChipRow.vue` | `LazyRow` + `FilterChip` | 各页筛选条 |
| `biz/NutThumb.vue` | `AsyncImage` | 原型用色块占位，真机走 Coil |

### 页面

26 个页面按 `P-xx` 编号与 PRD §3 的页面清单对应，见 `src/pages/registry.ts`。Compose 端建议同名：`P01HomeScreen`、`P02ScanningScreen`……

四个 Tab 的落地页是 P-01 小窝 / P-24 整理 / P-25 储藏室 / P-26 松鼠洞，排在登记表最前面。这四屏的底部导航是真接线的（`composables/useTabNav.ts`），可以直接在原型里切 Tab；其余页面的底部导航只呈现选中态。

## 需要注意的几件事

### 资产还没生成，走的是三级回落

74 个图片资产（40 图标 + 34 插画）尚未产出。`NutIcon` / `NutIllus` 按注册表回落：

1. `src/assets/icon/{name}.webp` 或 `src/assets/illus/{name}.webp` 存在 → 直接渲染，深色模式自动切 `night/` 目录
2. 图标缺失 → 渲染内联 SVG 临时替身，保证导航栏、顶栏不残缺
3. 插画缺失 → 渲染带资产名标签的松鼠剪影占位块，尺寸与分类色是准的

真图产出后丢进对应目录即可全量替换，无需改代码。总览页顶部会实时显示已接入的资产数量。

**内联 SVG 只是 Web 临时替身。Android 端一律用 WebP 位图**，ASSET_SPEC §4 已明确禁用 Vector Drawable。

### 横向边距与小胶囊（UI_DESIGN §5.4 / §6.1）

Compose 侧对照时有三条约定容易踩：

1. **两列卡片不写死宽度。**`FeatureCard` 只管高度，宽度由外层 `repeat(2, 1fr)` 等分（Compose 用两个 `Modifier.weight(1f)`）。写死 152dp 再居中，多出来的 12dp 会摊到两侧，卡片就比同屏其它内容窄一圈 —— 这是这一轮修掉的原始 bug。
2. **一块内容的横向 16dp 只由一处给。**卡片用 `margin`，列表行与分组头用组件内部 `padding`，滚动容器不加 `padding`。例外只有四条，见 §5.4 的表。
3. **行内小按钮统一走 `NutButton variant="pill"`**，纯文字按钮挂全局 `.tap44`（`styles/reset.css`）把热区撑到 44dp，对应 `Modifier.minimumInteractiveComponentSize()`。两者都不改变视觉尺寸。

`NutCard` 不带 `variant` 时是 `plain`，有 16dp 内边距；需要内容贴边的行列表用 `variant="group"`。

### 6 个页面没有线框，是推导出来的

P-14 / P-15 / P-17 / P-18 / P-19 / P-20 在 UI_DESIGN §7 中没有线框，布局依据 PRD 对应功能条目 + §6 组件规范推导。这几个文件头部有注释标明，总览页和单屏页也会打「推导」标记。**不要当成既定规范**，需要设计确认。

### mock 里的文件名不翻译

切到英文时，文件名、文件夹名、应用名仍然是中文。这是有意的：它们是用户数据，真机上也不会随语言切换。UI 文案（按钮、标题、状态）才走 i18n。

### 动效清单（UI_DESIGN §9.2）

已落地：环形进度增长（`useCountUp`）、导航图标弹跳、复选框弹性缩放、扫描页 8 字轨迹与贴纸弹入、批量栏升起、页面转场、空态四种动画（breathe / leaf / sway / sparkle）、非法选择抖动、顶栏标题交叉淡入、吸顶头切换、复选框滑入、左滑吸附与回弹、悬浮按钮收缩、回到顶部弹入与箭头弹跳。全部尊重 `prefers-reduced-motion`，对应 Compose 里读 `Settings.Global.ANIMATOR_DURATION_SCALE`。

滚动期间（`AppScaffold` 挂 `data-scrolling="1"`，末次滚动 120ms 后摘掉）带 `.anim-loop` 的循环动画一律暂停，兑现 UI_DESIGN §9.3。

### composables

| 文件 | 作用 |
| --- | --- |
| `useScrollState.ts` | 从 `AppScaffold` 取 `offset` / `direction` / `scrolling` / `scrollToTop`，对应 Compose 的 `LazyListState` |
| `useSelectMode.ts` | 多选态：进入 / 退出 / 单选 / 批量加 / 全选，读 `sel` flag |
| `useLongPress.ts` | 长按 500ms、位移 10dp 取消，触发时 `navigator.vibrate(10)` 模拟 `LONG_PRESS` 触感 |
| `useSwipeRow.ts` | 左滑位移夹在 `[-72, 0]`，8dp 处锁定方向，36dp 吸附，模块内单例保证同时只有一行是开的 |
