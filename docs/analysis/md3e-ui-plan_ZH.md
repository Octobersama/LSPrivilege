# Material 3 Expressive UI 计划（2026-12-16）

[English](md3e-ui-plan.md) | 简体中文

## 当前状态与基线

- 分支 `feat/md3e-ui`，基于 `main` 的 `6026536b`（`fix(app): keep session scripts LF across checkouts`）。
- Android 应用当前只有一套 Miuix Compose UI。`LSPrivilegeViewModel` 持有全部页面状态与业务动作；`LSPrivilegeApp` 通过 `miuix-nav` 渲染导航与页面。
- 外观不可选择。`MiuixTheme` 跟随 `isSystemInDarkTheme()`；没有动态取色设置。
- 验证设备：`82c9e320`（OnePlus 7 Pro，Android 11 / API 30，验证动态取色回退）与 `2af1d94db21c7ece`（Pixel 10 Pro，Android 16 / API 36，验证壁纸动态取色）。

## 目标与约束

- 使用 `androidx.compose.material3` 增加第二套 Material 3 Expressive UI，完整使用其色彩、形状、排版、组件与动效体系。
- Miuix 保持默认，除新增外观设置外不改变既有视觉与交互。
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
  ├─ UiStyle.MIUIX              -> MiuixTheme -> Miuix NavDisplay / screens / overlays
  └─ UiStyle.MATERIAL_EXPRESSIVE -> MaterialExpressiveTheme -> AnimatedContent(path) / MD3E screens / overlays
```

不变量：

- `LSPrivilegeUiState` 与 `navigationPath(state)` 仍是唯一导航权威。
- 切换 UI 风格保留当前页面路径与全部 ViewModel 状态。
- 默认值为 `UiStyle.MIUIX`、`ThemeMode.SYSTEM`、`dynamicColorEnabled = true`。
- API < 31 或关闭动态取色时，MD3E 使用编译期静态配色；不得崩溃或出现缺色。
- Miuix 页面 key、动作与弹层顺序保持不变。

## 兼容与回滚

- 老版本没有新 preference key，加载默认值（Miuix、跟随系统、动态取色开启），升级后仍为 Miuix。
- 未知持久化值回退默认值。
- 回滚即回退本分支；不触及 profile、native 或 wire 格式。

## 验证矩阵

| 范围 | 命令 / 操作 | 预期 |
|---|---|---|
| 构建 | `gradlew.bat :app:assembleDebug` | 成功且无新增告警 |
| 单元测试 | `gradlew.bat :app:testDebugUnitTest` | 全部通过，含外观默认/持久化测试 |
| 静态检查 | `gradlew.bat :app:lintDebug` | 无新增错误 |
| 全新安装（`82c9e320`） | `pm clear` 后启动 | 默认 Miuix |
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
- 设备 `82c9e320`（Android 11 / API 30）：全新安装默认 Miuix 且无外观 preference；Miuix ↔ MD3E 运行时切换保留当前页面；UI 风格、主题模式与动态取色开关在强停重启后保持；MD3E 动态取色显示不支持回退并使用静态 TonalSpot 配色；系统/浅色/深色主题与系统栏渲染正常；MD3E 全部页面、列表/输入/提示/删除弹窗、管理器选择弹层、CPU 菜单、开关、树展开与返回导航均已验证；Miuix 页面、共享管理器选择器、关于页链接及深浅色主题无布局回归；截图视觉审查在修复横幅与列表弹窗后未再发现缺陷。
- 未修改 native 代码。本机环境缺少 `make`/`cc`/`c++`，因此未运行 native host tests。
