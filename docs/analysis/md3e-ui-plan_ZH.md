# Material 3 Expressive UI 计划（2026-12-16）

[English](md3e-ui-plan.md) | 简体中文

## 当前状态与基线

- 分支 `feat/md3e-ui`，基于 `main` 的 `6026536b`（`fix(app): keep session scripts LF across checkouts`）。
- Android 应用当前只有一套 Miuix Compose UI。`LSPrivilegeViewModel` 持有全部页面状态与业务动作；`LSPrivilegeApp` 通过 `miuix-nav` 渲染导航与页面。
- 外观不可选择。`MiuixTheme` 跟随 `isSystemInDarkTheme()`；没有动态取色设置。
- 验证设备：`82c9e320`（OnePlus 7 Pro，Android 11 / API 30，验证动态取色回退）与 `2af1d94db21c7ece`（Pixel 10 Pro，Android 16 / API 36，验证壁纸动态取色）。

## 目标与约束

- 使用 `androidx.compose.material3` 增加第二套 Material 3 Expressive UI，完整使用其色彩、形状、排版、组件与动效体系。
- 初版保持 Miuix 为默认，除新增外观设置外不改变既有视觉与交互；最终默认已改为 Material（见下方“Material 成为默认 UI 风格”）。
- 共享业务逻辑、`LSPrivilegeUiState`、`LSPrivilegeActions`、导航路径推导、字符串资源、格式化、管理器筛选与关于页元数据；两套设计体系之间不共享视觉组件。
- 在 `lsprivilege_prefs` 中持久化 UI 风格（Miuix / Material 3 Expressive）、主题模式（跟随系统 / 浅色 / 深色，默认跟随系统）与动态取色（默认开启）。
- 动态取色在 API 31+ 且开启时使用 `dynamicLightColorScheme` / `dynamicDarkColorScheme`；API 30 或关闭时回退到以现有品牌蓝生成的静态 TonalSpot 配色。
- UI 风格运行时切换，不重建 Activity；两套 UI 从同一状态路径推导当前页面。

非目标：

- 不修改 native/C++、profile 格式、攻击 route 或攻击关键路径。
- 不引入导航库或取色库。导航继续由状态驱动；静态回退色为编译期常量。
- 不做主题商店、自定义种子色或 AMOLED 独立开关。

## 改动清单

| 文件 | 改动 | 原因 |
|---|---|---|
| `app/build.gradle.kts` | 增加 `androidx.compose.material3:material3:1.5.0` | Compose Material 3 Expressive API |
| `domain/model/AppearanceSettings.kt`（新） | `UiStyle`、`ThemeMode`、`AppearanceSettings` | UI 与数据层共享的类型化设置 |
| `data/AppearanceSettingsStore.kt`（新） | SharedPreferences 读写与安全默认值 | 持久化唯一权威且可测试 |
| `domain/repository/LSPrivilegeRepository.kt` | 外观设置读写方法 | Repository 边界 |
| `data/AndroidLSPrivilegeRepository.kt` | 接入 `AppearanceSettingsStore` | 写入既有 prefs 文件 |
| `ui/LSPrivilegeViewModel.kt` | 外观状态与处理函数；首帧前加载 | 运行时切换与持久化 |
| `ui/LSPrivilegeUI.kt` | 顶层风格分支、抽取 Miuix App、共享返回处理、Miuix 状态色传入深色值、共享选择器分组 | 保持 Miuix 同时接入第二套外壳 |
| `ui/MainActivity.kt` | 接入外观动作；移除静态系统栏设置，改用主题感知效果 | 运行时设置与系统栏正确性 |
| `ui/SystemBars.kt`（新） | 主题感知 edge-to-edge / 系统栏效果 | 深色/跟随系统与 MD3E edge-to-edge |
| `ui/SharedUiSupport.kt`（新） | 关于页链接、管理器分组/图标、profile 格式化/文档 URL、共享返回处理 | 避免重复非视觉逻辑 |
| `ui/AdvancedUI.kt` | 增加外观卡片；使用共享格式化/关于助手 | Miuix 设置入口 |
| `ui/AboutUI.kt` | 使用共享关于链接数据 | 两套 UI 关于内容等价 |
| `ui/Md3eTheme.kt`（新） | Expressive 主题、形状、间距、动态/静态配色 | MD3E 设计 token |
| `ui/Md3eComponents.kt`（新） | MD3E 列表/卡片/开关/下拉/提示/编辑器/弹窗原语 | 原生 MD3E 构件 |
| `ui/Md3eApp.kt`（新） | MD3E 外壳、导航动画、主页面、弹层与弹窗 | 主流程功能等价 |
| `ui/Md3eSettingsScreens.kt`（新） | MD3E Advanced、Parameters、LoadConfig、Builtin、profile 详情/覆盖、高级覆盖、About | 完整页面覆盖 |
| `res/values*/strings.xml` | 外观相关字符串与标签 | 覆盖全部已支持语言 |
| `app/src/test/.../AppearanceSettingsTest.kt`（新） | 默认值、持久化、未知值回退 | 保护持久化契约 |

## 数据流/控制流差异

之前：

```
LSPrivilegeViewModel.state -> LSPrivilegeApp -> MiuixTheme -> NavDisplay -> Miuix screens/overlays
```

之后：

```
AppearanceSettingsStore <-> AndroidLSPrivilegeRepository <-> LSPrivilegeViewModel.state
                                                                    |
                                                                    v
LSPrivilegeApp（主题 + 系统栏）
  ├─ UiStyle.MIUIX              -> MiuixTheme -> LSPrivilegeNavHost（Miuix 转场）/ Miuix screens / overlays
  └─ UiStyle.MATERIAL_EXPRESSIVE -> MaterialExpressiveTheme -> LSPrivilegeNavHost（MD3E 转场）/ MD3E screens / overlays
```

不变量：

- `LSPrivilegeUiState.navigation`（`navigationPath(state)`）是唯一导航权威。
- 切换 UI 风格保留当前页面路径与全部 ViewModel 状态。
- 初版默认值为 `UiStyle.MIUIX`、`ThemeMode.SYSTEM`、`dynamicColorEnabled = true`；最终规则为缺失/未知 `ui_style` → `MATERIAL_EXPRESSIVE`，显式保存的 `miuix` → `MIUIX`，`ThemeMode.SYSTEM`，`dynamicColorEnabled = true`。
- API < 31 或关闭动态取色时，MD3E 使用编译期静态配色；不得崩溃或出现缺色。
- Miuix 页面 key、动作与弹层顺序保持不变。

## 兼容与回滚

- 初版行为：没有新 preference key 的既有安装加载 Miuix；当前行为：缺失或未知 key 加载 Material，显式保存过 `miuix` 的既有安装继续使用 Miuix。
- 未知持久化值回退到 Material、跟随系统、动态取色开启。
- 回滚即回退本分支；不触及 profile、native 或 wire 格式。

## 验证矩阵

| 范围 | 命令 / 操作 | 预期 |
|---|---|---|
| 构建 | `gradlew.bat :app:assembleDebug` | 成功且无新增告警 |
| 单元测试 | `gradlew.bat :app:testDebugUnitTest` | 全部通过，含外观默认/持久化测试 |
| 静态检查 | `gradlew.bat :app:lintDebug` | 无新增错误 |
| 全新安装（`82c9e320`） | `pm clear` 后启动 | 初版为默认 Miuix（历史；当前默认为 Material） |
| 热切换与持久化 | Advanced -> Material 3 Expressive -> 切页 -> 强停重启 | 立即切换，重启后保持 MD3E |
| 动态取色回退 | API 30 设备 | 使用静态 TonalSpot，设置说明回退行为 |
| 动态取色支持 | API 36 设备 | 开启时使用壁纸配色；关闭时静态配色 |
| 主题模式 | 跟随系统/浅色/深色 + `cmd uimode night` | 两套 UI 均正确跟随并支持手动覆盖，系统栏可读 |
| 页面/弹窗覆盖 | 遍历全部页面、管理器弹层、解析弹窗、删除/覆盖路径 | 与 Miuix 控件和动作等价 |

## 明确保留

- `src/core/**`、`tools/**`、`profile-core/**`、`kernelsnitch/**`、`LegacyProfileConverter.kt`。
- 既有 Miuix 页面布局、导航转场、弹窗与视觉，仅增加外观卡片与按主题模式选择深浅色。
- 未经要求不 commit、不 push。

## 进度

- [x] 调研应用 UI、状态、持久化、依赖、规范与参考项目
- [x] 设计计划
- [x] 外观模型/存储/Repository/ViewModel 接入与测试
- [x] MD3E 主题/组件/外壳/页面
- [x] Miuix 外观设置与共享助手
- [x] 构建、测试、lint
- [x] API 30（`82c9e320`）真机验证；第二台连接设备报告 SDK 29，因此 API 31+ 动态取色分支由 SDK 35 Robolectric 策略测试覆盖
- [x] 全量 diff 审查

## 验证结果

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`：成功；`AppearanceSettingsTest` 与 `Md3eThemePolicyTest` 通过。
- `gradlew.bat :app:lintDebug`：仅剩既有的 `QueryAllPackagesPermission` manifest 错误与既有的依赖/拼写/未使用字符串警告；改动文件无 lint 发现。
- 初版设备结果（历史；当前默认值由 `AppearanceSettingsTest` 断言为 Material）：设备 `82c9e320`（Android 11 / API 30）：全新安装默认 Miuix 且无外观 preference；Miuix ↔ MD3E 运行时切换保留当前页面；UI 风格、主题模式与动态取色开关在强停重启后保持；MD3E 动态取色显示不支持回退并使用静态 TonalSpot 配色；系统/浅色/深色主题与系统栏渲染正常；MD3E 全部页面、列表/输入/提示/删除弹窗、管理器选择弹层、CPU 菜单、开关、树展开与返回导航均已验证；Miuix 页面、共享管理器选择器、关于页链接及深浅色主题无布局回归；截图视觉审查在修复横幅与列表弹窗后未再发现缺陷。
- 未修改 native 代码。已复核宿主工具链：WSL Ubuntu 提供 `make`/`cc`/`c++`，26 个 native host tests 在其上通过；`tcp_zerocopy_route_test` 因 `src/core/route/tcp_zerocopy_route.cpp:47` 使用 ARM64 `yield` 内联汇编而无法在 x86_64 上汇编（既有宿主机架构限制，不是缺少工具链）。NDK `make -C src lint-tidy` 通过且 0 findings，NDK native 产物已是最新。

## 设备复查后的视觉微调（2026-12-17）

动机：第一版 MD3E 功能完整，但在 Android 17 设备上视觉偏平：卡片与页面背景过于接近，Advanced 只有一个分组标题。KernelSU、SukiSU、BakaSU 的 Material3E 界面使用大标题设置页、更明显的 tonal 卡片层次、前置图标和分组标题。

范围与行为：

- `Md3eComponents.kt`：分组卡片改用 `surfaceBright`，加强标题层级；列表/开关/下拉行使用 24dp 主色前置图标；下拉行的当前值单独显示；提示横幅改用 `surfaceContainerHighest`。
- `Md3eApp.kt` / `Md3eSettingsScreens.kt`：页面背景改为 `surfaceContainer`；主页与 Advanced 顶栏使用匹配的容器色；Advanced 使用大标题顶栏，并增加“测试”“配置”“调试”“外观”分组标题；外观（UI 风格、主题模式、动态取色）移动到“关于”正上方；主页控件补齐一致的前置图标。
- `AdvancedUI.kt`：Miuix 的外观卡片也移动到“关于”上方，使两套 UI 的设置位置一致。
- `values*/strings.xml`：界面风格选项显示为“Material”；补充本地化的“测试”“配置”“调试”分组标题。
- 不改变数据流、持久化、导航、profile 或攻击行为。

验证：

- 重新运行 `assembleDebug`、完整单元测试与 `lintDebug`，要求无新增 lint 发现。
- Android 17 `00020159N000284`：在浅色/深色动态取色下截取主页、Advanced、About，确认主题位于“关于”上方、分组标题、卡片层次、图标与大标题顶栏。
- API 30 `82c9e320`：确认 Miuix 设置顺序与 MD3E 回退渲染无回归。
- 最终完成前对更新后的截图做视觉复查。

视觉微调结果：

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`：成功。`gradlew.bat :app:lintDebug`：仅剩同一批既有 `QueryAllPackagesPermission` manifest 错误与依赖/拼写/未使用字符串警告；微调文件无 lint 发现。
- Android 17 `00020159N000284`（SDK 37，动态取色开启）：验证了浅色/深色动态配色下 `surfaceContainer` 页面背景与 `surfaceBright` 卡片的对比、Advanced 大标题顶栏、四个分组标题、主色当前值、统一前置图标、“Material”风格名称、外观/主题位于“关于”上方、动态取色关闭/开启的配色切换，以及强停重启后风格和主题的持久化。
- API 30 `82c9e320`：验证 Miuix 外观卡片位于“关于”上方、微调后的 MD3E 使用静态回退配色、动态取色开关禁用及回退说明、分组标题与“Material”名称；既有 Miuix 页面无回归。
- Android 17 浅色/深色最终截图视觉签收：无高/中等级视觉缺陷。大标题顶栏下方露出的半行内容是正常滚动效果，不是布局故障。

## 后续打磨：精简外观行与预测式返回（2026-12-17）

动机：外观卡片下界面风格、主题与动态取色仍各有一行说明小字；MD3E 页面也只使用 `BackHandler` 拦截返回，系统预测式返回手势在页内没有进度反馈。

涉及文件与行为：

- `Md3eSettingsScreens.kt`、`AdvancedUI.kt`、`Md3eComponents.kt`：两套 UI 都移除界面风格、主题与动态取色行下的说明小字；保留标题、当前值、分段按钮和开关。`Md3eSwitchRow` 的 summary 改为可选，无小字的行不再预留空白。
- `values*/strings.xml`：从五种语言中删除四个不再使用的说明字符串。
- `AndroidManifest.xml`：在 application 上显式设置 `android:enableOnBackInvokedCallback="true"`；应用目标已经是 API 37。
- `Md3eApp.kt`：将子页面 `BackHandler` 替换为 `PredictiveBackHandler`。返回手势进行中时，当前子页面按手势进度略微缩放、向滑动边缘平移并淡出；手势完成时调用既有 `handleAppBack` → `closeScreen` 路径；取消手势则重置变换。主页不启用该处理器，仍交给系统返回桌面；API 30 以零进度收到普通返回回调。
- Miuix 本身已使用自身的预测式滑动导航，保持原行为。不改变持久化、profile 或攻击逻辑。

验证计划：

- 重新运行 `assembleDebug`、单元测试与 `lintDebug`，要求无新增 lint 发现。
- Android 17 `00020159N000284`：确认外观三行不再有小字；截取子页面返回手势进行中的画面；确认手势完成返回上一页、短距离取消后停留当前页、普通返回仍正常。
- API 30 `82c9e320`：确认通过 `PredictiveBackHandler` 回退路径普通返回导航仍正常且无视觉回归。

本批次结果：

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`：成功。`gradlew.bat :app:lintDebug`：仅剩同一批 7 个既有发现；改动文件无 findings（`tools:targetApi="33"` 消除了 manifest 的 API 33 属性告警，`Md3eSwitchRow` 保持 `modifier` 为第一个可选参数）。
- Android 17 `00020159N000284`：外观中界面风格、主题、动态取色三行均已无说明小字；构建 APK 的 manifest 包含 `enableOnBackInvokedCallback=true`。在 Advanced 页面执行完整左边缘滑动并截取到手势中间帧，页面明显平移/缩放（卡片 x 范围从 `48..1211` 变为 `91..1222`，并带透明度混合），松手后返回主页；合成的拖出再拖回事件后页面保持不变（取消路径在 `finally` 中复位）；普通返回也正常回到主页。
- API 30 `82c9e320`：MD3E 外观三行无说明小字；Advanced 普通返回通过 `PredictiveBackHandler` 回退路径回到主页。Miuix 使用同一批无 summary 的组件调用，既有滑动导航未改动。
- 两台可安装设备均已安装重新构建的 APK；Pixel 10 Pro 仍报告 SDK 29，低于 `minSdk 30`。

## 预测式返回露出上一级页面（2026-12-17）

> 历史实现步骤；已由下文的 NavDisplay 统一转场所取代。

动机：上一版预测式返回只变换顶层 MD3E 页面，缩小/平移后露出的只是 `surfaceContainer` 背景。BakaSU 将下层导航条目保留在 `NavDisplay` 栈中，让顶层页面在上一级页面之上动画。MD3E 需要在手势过程中同样显示上一级页面。

涉及文件与行为：

- `Md3eApp.kt`：将按页面分发渲染的 `when` 提取为 `Md3eScreenContent`。
- 预测式返回手势进行中（`backProgress > 0`）且没有弹层时，在 `AnimatedContent` 下层全屏渲染直接父页面（`path.dropLast(1).lastOrNull()`），并叠加随进度从 32% 淡出到 0 的 Material 遮罩。
- 参考 BakaSU 默认 Scale 转场：顶层页面保持不透明，缩小至 0.85，变换原点偏向对侧（左边缘滑动为 0.8，右边缘滑动为 0.2），并向滑动边缘增加最多 4% 的跟随位移，同时随进度增加圆角裁切。这样手势中能真实看到周围露出的上一级页面，而不是纯色背景。
- 手势完成仍调用 `handleAppBack` → `closeScreen`；取消时隐藏父页面并重置进度。弹层与主页行为不变。Miuix `NavDisplay` 本身已保留下层条目，不改动。
- 不改变数据流、持久化、profile 或攻击逻辑。

验证计划：

- 重新运行 `assembleDebug`、单元测试与 `lintDebug`，要求无新增 lint 发现。
- Android 17 `00020159N000284`：打开二级页面（`Main → Advanced → Parameters`），截取手势中间帧，确认缩放/平移的 Parameters 页面下方能看到 Advanced 页面；再从 Advanced 返回确认下方能看到 Main。确认提交只返回一级、取消回到当前页面。
- API 30 `82c9e320`：确认普通返回无回归。

结果：

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`：成功。`gradlew.bat :app:lintDebug`：仅剩同一批 7 个既有发现；改动文件无 findings。
- Android 17 `00020159N000284`：在 `Advanced` 之上打开 `Parameters` 并截取滑动中间帧。露出的左侧区域与 `Advanced` 父页面像素一致（背景及 `surfaceBright` 卡片被遮罩轻微压暗），同时 `Parameters` 页面按圆角缩放/平移。松手后只返回一级到 `Advanced`（未回到 `Main`）；`Advanced` 再滑动返回 `Main`。
- API 30 `82c9e320`：普通返回回退路径继续使用既有 `handleAppBack`；父页面预览依赖预测式进度，API 30 没有该进度。
- 最终 APK 已安装到两台可安装设备；Pixel 10 Pro 仍低于 `minSdk 30`。

## 用 NavDisplay 统一 MD3E 预测式返回动画收尾（2026-12-17）

动机：手动 `PredictiveBackHandler` + 父页面 underlay + `AnimatedContent` 存在两套驱动。松手时 `finally` 把 `backProgress` 清零，随后 `AnimatedContent` 从头播放自己的 pop 动画，导致预览位置跳变。BakaSU 将返回栈交给 `NavDisplay`，由同一个 `NavTransition`（`predictivePop`）连续驱动手势、confirm 与 cancel 的收尾；本项目 Miuix 端也已经使用同一导航运行时。

涉及文件与行为：

- `Md3eApp.kt`：移除手动 `PredictiveBackHandler`、父页面 underlay 与 `AnimatedContent`，改用由 `navigationPath` 同步的 `NavDisplay` backStack，保留 Material 页面内容，`onBack` 走 `handleAppBack` → `closeScreen`。主页禁用滑动关闭，子页面沿用现有滑动方向。
- 新增 `Md3eNavTransition.kt`：为共享的 Miuix 导航运行时独立实现 Material `NavTransition`。push 沿用原有滑入/淡出（进入 `width / 3`、退出 `-width / 6`）；pop 与 `predictivePop` 共用同一深度驱动转场：拖动阶段顶层页面随手指/深度从 scale 1 连续缩小到 0.85，左边缘 pivot 0.8、右边缘 0.2，向滑动方向最多位移 4%，保持不透明。commit 时同一转场把离场页面从松手位置继续滑到完全移出屏幕后再由 NavDisplay 移除（首版 30 fps 复核发现页面在仍可见时被移除）；程序化 pop 同样滑出完整宽度。圆角裁切、Material 背景与父页面遮罩由 NavDisplay effects 提供。
- 由于拖动、commit、程序化 pop 和取消都由同一 `NavDisplay` 转场连续驱动，父页面是 backStack 中真实存在的条目，松手动画从当前手势位置继续，而不是重新播放 pop。
- `README.md` / `README_ZH.md`：在 Credits/来源与许可证中鸣谢 BakaSU 作为预测式返回交互参考；不复制 BakaSU 的 GPL 实现。
- 弹层、数据流、持久化、profile 与攻击行为不变。

验证计划：

- 重新运行 `assembleDebug`、单元测试与 `lintDebug`，要求无新增 lint 发现。
- Android 17 `00020159N000284`：在 `Advanced` 之上打开 `Parameters`，截取滑动手势中与松手后的画面；确认拖动时能看到父页面，松手/commit 从当前手势位置连续完成而不是重新开始；验证取消与只返回一级；同时确认前进导航与顶栏返回动画正常。
- API 30 `82c9e320`：确认通过 `NavDisplay` 的普通返回回退仍正常。
- 将最终 APK 重新安装到两台可安装设备。

结果：

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`：成功；`gradlew.bat :app:lintDebug`：仅剩同一批 7 个既有发现，改动范围无 findings。README.md / README_ZH.md 将 BakaSU 列在单独的“交互与动画参考”下，明确不是“基于”，且未复制 GPL 实现。
- Android 17 `00020159N000284`：NavDisplay 版本 10 fps 录屏确认离场的 `Parameters` 页面逐渐缩放/右移，被压暗的 `Advanced` 位于下层，松手继续且无回跳，commit 只返回一级。随后 30 fps 复核发现 220 ms commit 末尾离场条目在仍可见时被移除；已修改 `Md3eNavTransition.kt` 让 commit 与程序化 pop 在移除前把离场页面完整滑出屏幕。最终 APK 已重新安装到 A17；事故后未再向 A17 发送模拟 UI 输入，因此最终收尾在同转场的 OnePlus 上验证。
- API 30 `82c9e320`：已安装最终重建 APK；`Main → Advanced → Parameters` 前进导航、普通返回和手势滑动关闭均通过 `NavDisplay` 正常工作。最终转场的手势滑动 30 fps 录屏显示离场页面右移/缩小、松手继续收尾、移除前只剩窄条，没有末帧跳变或白闪。
- 验证事故：预测返回检查完成后，在已滚动的主页列表上执行固定坐标自动化点击时，落入了全宽“执行”按钮范围。该次 native 运行走 Shizuku 路径，因 KernelSU 已具备 root 而跳过利用（各阶段均为 `not_start`，native 退出码 0），仅生成调试日志目录 `20261217-032912` 并更新时间戳；只读确认后已立即停止自动化输入。

## 更大幅度的预测式滑动与组件现代化（2026-12-17）

> 历史步骤：下文的全宽滑动已被下一节的 BakaSU 风格缩放转场取代；组件现代化保留。

动机：0.85 缩放 + 4% 位移的预测式转场露出的上一级内容偏少。SukiSU Nova 使用 Miuix 默认的全宽跟手滑动、下层 25% 反向视差与压暗/圆角裁切。同时前端的顶栏返回箭头、16dp 分组卡片、默认缺角菜单、无圆角输入框和普通圆形进度条看起来偏旧。

涉及文件与行为：

- `Md3eNavTransition.kt`：pop / predictivePop 改为顶层页面随拖动移动整屏宽度，下层被覆盖页面应用 25% 反向视差与 0.9→1 透明度，匹配 SukiSU Nova 交互。commit 仍从松手位置继续滑到完全移出屏幕后再移除；保留遮罩与 28dp 圆角裁切。push 保持滑入/淡出。
- `Md3eComponents.kt`：顶栏返回按钮改为填充 tonal 圆形按钮；分组卡片使用 28dp `extraLarge` 形状；Switch 使用 expressive 图标与配色；下拉菜单使用大圆角与 `surfaceContainerHigh`；输入框使用 16dp 圆角；可点击的 chevron / 下拉行加入 SukiSU 风格 spring 按压缩放与触觉反馈；箭头改为 rounded `ChevronRight`；移除旧式普通 `TopAppBar` 辅助函数。
- `Md3eSettingsScreens.kt`：全部 MD3E 子页面统一使用 `LargeFlexibleTopAppBar` 与共享填充返回按钮（Advanced/About 已有大标题，现在全站一致）。
- `Md3eApp.kt`：运行中状态改用 Material 3 Expressive `LoadingIndicator`；弹窗内输入框同步使用新圆角。
- `README.md` / `README_ZH.md`：在独立的“交互与动画参考”中补充 SukiSU Ultra / Nova。
- 不改变数据流、持久化、profile 或攻击逻辑。

验证计划：

- 运行 `assembleDebug`、单元测试与 `lintDebug`，要求无新增 finding。
- Android 17 `00020159N000284`：验证预测式拖动露出明显更多上一级页面、松手连续收尾、组件刷新显示正常；仅使用经层级校验的目标，不点击“执行”。
- API 30 `82c9e320`：确认导航/返回与刷新后的组件无回归。
- 重新安装最终 APK 到两台可用设备。

结果：

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`：成功；`gradlew.bat :app:lintDebug`：仅剩同一批 7 个既有发现，改动范围无 findings。
- Android 17 `00020159N000284`：新版转场的 `Parameters → Advanced` 30 fps 录屏显示拖动过程中上一级 `Advanced` 页面露出约 82–86%；松手后连续收尾，离场页面剩余约 3%、1% 后消失，没有重启、跳变或白闪。Main/Advanced/Parameters 视觉复核确认新卡片、填充 tonal 返回按钮、大标题顶栏与开关观感统一，无高/中等级缺陷。
- API 30 `82c9e320`：已安装最新 APK；经层级校验的导航可正常打开 `Advanced` 与 `Parameters`，刷新后的组件无回归。API 30 的 `wide2` swipeDismiss 30fps 录屏由 `WideSettleReviewer` 指出直接切到 `Advanced`、没有中间 settle 帧；API 30 没有系统预测式返回，因此平滑 commit 的结论仅基于 Android 17 的系统预测手势录屏。
- `README.md` / `README_ZH.md`：在独立的交互与动画参考列表中补充 SukiSU Ultra / Nova（仅行为参考，未复制 GPL 实现）。
- 本轮无新事故：A17 的所有导航均使用排除“执行”按钮的层级校验目标。

## BakaSU 风格缩放预测返回与先快后慢缓动（2026-12-17）

动机：用户认为全宽滑动太像单纯翻页，希望改成类似 BakaSU 默认值的缩放动画，并使用优雅的先快后慢曲线。

涉及文件与行为：

- `Md3eNavTransition.kt`：预测手势进行中顶层页面不再横向移动，而是围绕 pivot（左边缘滑动 0.8、右边缘滑动 0.2，Y 跟随触摸高度并限制在 10%–90%）从 1 缩放到 0.85；缩放进度使用 `LinearOutSlowInEasing`，先快后慢。
- commit 时同一转场从松手缩放值继续缩放到 0.85，同时把离场页面滑出屏幕后再由 NavDisplay 移除；commit 与程序化 pop 使用 300 ms 的 `CubicBezierEasing(0.2, 0, 0, 1)` 减速曲线，取消仍使用弹簧。拖动过程中不做水平位移；被覆盖的父页面保持原位，由 NavDisplay 遮罩与圆角裁切压暗。
- push 导航保持不变；上一节组件现代化保持。
- 不改变数据流、持久化、profile 或攻击逻辑。

验证计划：

- 运行 `assembleDebug`、单元测试与 `lintDebug`，要求无新增 finding。
- Android 17 `00020159N000284`：30fps 录制 `Parameters → Advanced`，确认顶层页面围绕 pivot 缩放而非滑动、父页面在缩放卡片四周可见、缩小为先快后慢、松手平滑收尾且无末帧跳变、commit 只退一级；导航仅使用排除“执行”按钮的层级校验目标。
- API 30 `82c9e320`：安装最终 APK，仅验证普通导航/返回，不宣称该系统上交互式预测返回平滑收尾。

结果：

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`：成功；`gradlew.bat :app:lintDebug`：仅剩同一批 7 个既有发现，改动范围无 findings。
- Android 17 `00020159N000284`：`Parameters → Advanced` 的 30fps 帧复核确认页面围绕偏右 pivot 缩放而非横向滑动，父页面在卡片四周露出；缩小过程明显先快后慢；300 ms 松手收尾从当前缩放继续，无复位/跳变，仅剩窄条后自然移除。独立视觉复核未发现 glitch。Main/Advanced/Parameters 的组件截图也通过，无高/中等级缺陷。
- API 30 `82c9e320`：已安装最终 APK 并可正常启动；结合先前 `wide2` 观察，不将 API 30 视为系统预测式平滑收尾的验证。
- `README.md` / `README_ZH.md` 保留 BakaSU 与 SukiSU Ultra / Nova 在独立交互与动画参考列表。本轮 A17 无新事故；所有导航均使用排除“执行”的层级校验目标。

## Material 成为默认 UI 风格（2026-12-17）

- `UiStyle.fromPreference`、`AppearanceSettings.uiStyle` 与 `LSPrivilegeUiState.uiStyle` 现默认 `MATERIAL_EXPRESSIVE`；显式保存过 `miuix` 的既有安装仍保留 Miuix。
- `AppearanceSettingsTest` 断言全新默认值与未知值回退均为 Material、跟随系统、动态取色开启。
- 本节取代早期“Miuix 保持默认”的计划说明；两台可用设备升级后会保留已保存的 Material 选择。

## MD3E 视觉层级与组件细化（2026-12-17）

动机：对当前 MD3E 页面做完整审查后发现：首页顶栏重复显示设备信息卡片里已有的内核版本；长内核版本被放进了单行副标题；设置分组是带传统分隔线、圆角几乎相同的大卡片；分组标题与内容的距离偏松；多行说明旁的前置/尾部控件与标题垂直居中对齐；禁用的动态取色开关几乎不可读；设备信息与控制行的文字列未对齐；加载配置页“已保存的配置”标题误盖在内置配置行上方；关于页头部留白过大且链接层级偏弱；参数页多个独立导航卡片形状重复。

涉及文件与行为：

- `Md3eTheme.kt`：新增共享的胶囊形按钮形状 token 与固定终端日志颜色 token（共享日志行颜色在明暗主题下都需要深色终端背景）。
- `Md3eComponents.kt`：新增 `Md3eSection`（标题 + 8dp 内容间距）与 Expressive 分段分组（`Md3eGroup` 输出相连的独立行表面，外层 20dp / 内层 8dp 圆角，行间 2dp 间距；移除分隔线）。行标题使用强调字体，说明使用 22sp 行高的 `bodyMedium`；多行行将前置/尾部控件顶部对齐；统一 12dp 图标/文字间距；禁用 Switch 使用清晰但不过度叠灰的配色；按压 spring 改为无回弹且移除触觉反馈。分组圆角由 28dp 降为 20dp；横幅 12dp；输入框 12dp。移除 `Md3eGroupDivider`。
- `Md3eApp.kt`：删除首页顶栏重复的内核副标题；完整内核版本保留在可选中的 Device info 行内，以等宽次要字号自然换行，并与控制行对齐。后处理卡片使用 28dp；日志面板使用共享终端 token；列表弹窗标题使用强调字体；管理器图标裁切使用形状 token。
- `Md3eSettingsScreens.kt`：Advanced、LoadConfig 已保存配置、Builtin 模板/内核、About 均使用 `Md3eSection` 包裹标题；将“已保存的配置”标题移到内置配置组之后；参数页导航行合并为一个分组列表；收紧关于页头部与链接层级；profile、override、about 与弹窗表面统一使用共享按钮/行/形状。不修改字符串、状态、action、导航、持久化或功能逻辑。
- Miuix 文件、`src/core/**`、`tools/**`、`profile-core/**`、`kernelsnitch/**`、`LegacyProfileConverter.kt` 保持不变。

明确保留（范围外）：全部数据流、持久化、profile 解析/覆盖逻辑、导航栈语义、预测式返回转场几何、Miuix 视觉/交互、字符串与 native 代码。

验证计划：

- 运行 `gradlew.bat :app:assembleDebug :app:testDebugUnitTest` 与 `:app:lintDebug`，要求除已知基线外无新增 finding。
- API 30 `82c9e320`：截取 Main、Advanced、Appearance、Parameters、LoadConfig、About 的深色与浅色界面；验证重复内核已移除、长内核完整换行且可选中、分段分组形状与间距形成连贯列表、标题与内容关联更紧凑、禁用动态取色开关可读；在字体缩放 1.3 与横屏下无裁切/重叠；热切换到 Miuix 确认未改动且无回归。
- 若 Android 17 `00020159N000284` 已连接，复测关键页面与层级校验的预测式返回手势；绝不使用“执行”区域的固定坐标点击。
- 对最终截图做独立视觉审查；汇报实际检查与限制。

结果：

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`：成功。`gradlew.bat :app:lintDebug`：仍仅剩同一批 7 个既有发现，改动范围无 findings。
- API 30 `82c9e320`（深色与浅色静态回退配色）：首页仅在 Device info 中显示一次内核版本（顶栏副标题已移除）；该值可选中且不限制单行。20dp/8dp 圆角、2dp 间距的连通分组取代带分隔线的大卡片；Parameters 导航行合并为一个分组；LoadConfig 将内置配置行排在“已保存的配置”之前；About 头部更紧凑、链接摘要层级更弱；分组标题与内容间距 8dp；多行设置控件与标题对齐；禁用动态取色开关仍保持可读对比。
- 独立视觉审查未发现高/中等级缺陷；针对首页/About/字体缩放/横屏截图的补充复核同样未发现高/中等级缺陷。审查指出禁用开关勾选略淡，随后已加强。
- 字体缩放 1.3 与横屏截图无裁切或重叠；设备字体缩放、旋转与主题模式已恢复（`theme_mode=system`、`ui_style=material_expressive`）。最终 APK 已安装到 `82c9e320` 并停留在首页。
- 本轮 Android 17 `00020159N000284` 未连接，因此未重复验证 API 31+ 动态取色与预测式返回。未修改任何 Miuix 源文件。
- API 30 分支页面补充覆盖：通过层级校验入口打开了 Builtin、ProfileOverride（顶部与底部）、AdvancedOverride、管理器底部弹层，以及最终深/浅色 Appearance 截图。视觉复核未发现高/中等级缺陷，并确认禁用的动态取色开关可区分但对用户呈现为非激活状态。
- 原生范围的仓库门槛（未修改任何 native 源码）：WSL Ubuntu 可构建除 `tcp_zerocopy_route_test` 外的全部 host tests，25 个可用测试全部通过；`tcp_zerocopy_route_test` 仍因 `core/route/tcp_zerocopy_route.cpp:47` 使用 ARM `yield` 指令而无法在 x86_64 编译。`make -C src lsprivilege` 报告 native 产物已是最新；`make -C src NDK_ROOT=.../ndk/28.2.13676358 lint-tidy` 退出码 0、无 findings。

## MD3E 自有前进导航动效（2026-12-17）

动机：打开 MD3E 二级页面时仍有轻微不顺。BakaSU 默认 Scale 动画对 push 使用 `NavTransitions.MiuixDefault`；SukiSU Nova 也对 push 使用 Miuix 默认转场，并用 `rememberContentReady` 延迟重列表正文。MD3E 不应依赖 Miuix 的视觉动效，因此 push 改为自有实现。

涉及文件与行为：

- `Md3eNavTransition.kt`：push 不再调用 `NavTransitions.MiuixDefault`，改为在 MD3E 内本地实现，仅使用 NavDisplay 运行时。本地 push 使用整屏滑入、被覆盖页面 25% 视差、轻微降透明，并新增 `Md3ePushMotion`，采用 Material 3 进入屏幕规范：400 ms 强调减速（`CubicBezierEasing(0.05, 0.7, 0.1, 1)`）。保留现有 `Md3ePopTransition` 缩放/预测返回实现、遮罩与 effects 不变。
- `Md3eComponents.kt`：移除所有分组的通用 `animateContentSize()`，避免进入页面首帧额外调度尺寸动画；列表行继续使用 2dp 间距与首尾形状变化。
- `LSPrivilegeNavigation.kt` 与 `LSPrivilegeNavHost.kt`：`LSPrivilegeUiState.navigation` 是类型化页面栈；`LSPrivilegeNavigationActions` 执行每个导航 action 后从结果状态同步 back stack，在不重复父级路径字面量的前提下减少一次 composition/effect 跳转。共享的 `LSPrivilegeNavHost` 为两套外壳统一拥有 entry 列表与返回流程。延迟二级页面正文的 `rememberContentReady` 方案已原型验证并放弃：抽帧显示正文在滑动期间明显空白，随后再淡入。交付实现保持正文全程可见，与 BakaSU 较轻的 entry 一致。
- `LSPrivilegeViewModel.kt`：异步 profile/debug 刷新直接使用 `MutableStateFlow.update`；StateFlow 已按相等性合并值。冗余的 `updateStateIfChanged` helper 已在可维护性整改中删除。
- 不改变导航语义、持久化、字符串、Miuix 视觉组件或 native。

明确保留：预测式返回缩放几何、pop/commit 收尾与 Miuix 导航保持不变。

验证计划：

- 运行 `gradlew.bat :app:assembleDebug :app:testDebugUnitTest` 与 `:app:lintDebug`（预期仍为同一基线发现）。
- 在 Android 17 上以层级校验入口录制并检查 `Main → Advanced → Parameters` 前进导航（API 30 验证普通导航）；确认整屏滑动/视差顺畅、正文全程可见且不点击“执行”。
- 最终 APK 重新安装到两台设备并停留在首页。

结果：

- `gradlew.bat :app:assembleRelease :app:testDebugUnitTest`：成功；`:app:lintDebug`：仍为同一批 7 个既有发现，改动范围无 findings。
- 同一操作在 debug 构建下有多个 janky 帧，95/99 分位可达 150 ms。Android 17 `00020159N000284` 的 release（R8 优化）构建多次采样在 1 个 janky 帧（1.28%，50 分位 9 ms / 90 分位 12 ms / 95 分位 14 ms / 99 分位 25 ms）到 3 个 janky 帧（3.95%，99 分位 101 ms）之间波动；release 下 `Advanced → About` 对照为 3 个 janky 帧、99 分位 65 ms，说明状态更新守卫可减少冗余异步刷新，但不能完全消除首帧组合长尾。录屏显示整屏滑动连续、正文全程可见，无空白正文、跳变、停顿或白闪。400 ms 强调减速 push 被视觉复核判定为比先前 300 ms 滑动更平滑。录屏为可变帧率，未宣称子帧级平滑度。
- API 30 `82c9e320`：release APK 可正常打开 Advanced 并返回；使用同一套与平台无关的 NavDisplay 转场。
- 最终 release APK `versionCode=701` 已安装到两台设备（`lastUpdateTime` 2026-12-17 12:58）；两台均停留在首页、Material/跟随系统主题，既有设置保留。预测式返回几何、pop 收尾、遮罩与 effects 均未改动。

## 后处理底部弹层与卡片配色（2026-12-17）

**动机与范围（M 级）：** MD3E 后处理倒计时/确认此前使用居中 `AlertDialog`，与期望的底部弹层交互不一致；同时 `tertiaryContainer` 卡片与默认 `primary` 填充按钮配色冲突。影响文件：`ui/Md3eConfirmDialogs.kt` 与 `ui/Md3eMainScreen.kt`；不修改状态、action、字符串、导航、持久化或 native 代码。

- **行为差异：** `Md3ePostProcessCountdownDialog` 与 `Md3ePostProcessConfirmDialog` 共用 `Md3ePostProcessSheet`：带拖动条的 `ModalBottomSheet`，采用 `extraLarge` 形状、`surfaceContainerHigh`、标题/正文、取消文字按钮与填充确认按钮；关闭/确认回调、文案与倒计时更新保持不变。`Md3eOverwriteDialog` 仍为 `AlertDialog`。
- `Md3ePostProcessCard` 由 `tertiaryContainer` 改为 `primaryContainer` / `onPrimaryContainer`，使填充主按钮与卡片表面属于同一色系。
- **验证计划：** 运行 `gradlew.bat :app:testDebugUnitTest :app:assembleDebug` 与 `:app:lintDebug`；后处理弹窗需触发攻击流程才能打开，不在设备上实际弹出。结果：测试/构建成功；lint 仍为既有 7 条基线发现，改动范围无 findings。

## 通用对话框统一为底部弹层（2026-12-17）

**动机与范围（M 级）：** Miuix 基于 `OverlayDialog` 的解析/输入/提示/列表、覆盖确认、profile 删除与后处理弹窗在手机上呈现为底部弹窗；MD3E 多数仍使用居中 `AlertDialog`/`Dialog`。影响文件：`ui/Md3eComponents.kt`、`ui/Md3eGenericDialogs.kt`、`ui/Md3eConfirmDialogs.kt`、`ui/Md3eParametersScreens.kt`。不修改状态、action、字符串、导航、持久化或 native 代码。

- **行为差异：** 共享 `Md3eDialogSheet`（带拖动条、`extraLarge` 形状、`surfaceContainerHigh`、标题与 IME padding 的 `ModalBottomSheet`）取代 `Md3eAlertDialog` 与自定义列表 `Dialog`，用于通用 LIST/INPUT/CONFIRM/NOTICE 弹窗（含 OTA 链接与本地镜像解析）、覆盖确认、profile 删除确认以及后处理倒计时/确认。`Md3eSheetButtons` 统一取消 + 填充确认按钮；NOTICE 保留可选指南按钮与关闭；profile 删除保留红色破坏性文字操作。执行日志与管理器选择器原本已是底部弹层。
- **验证：** `gradlew.bat :app:testDebugUnitTest :app:assembleRelease` 成功；`:app:lintDebug` 仍为既有 7 条基线发现，改动范围无 findings。A17 release 冒烟打开 LoadConfig → `解析完整包链接`，确认底部弹层显示标题 `完整包链接`、输入提示、取消与 `开始解析`。两台设备已安装 release `versionCode=702`；后处理、覆盖确认与 profile 删除弹层需触发攻击/写入/删除流程，未在设备上实际弹出验证。
