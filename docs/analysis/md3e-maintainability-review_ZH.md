# MD3E 可维护性审查（2026-12-17）

[English](md3e-maintainability-review.md) | 简体中文

> **处理状态（2026-12-17）：** H1–H3 与 M1–M6 已在 [md3e-maintainability-plan_ZH.md](md3e-maintainability-plan_ZH.md) 中实施。下方发现保留为审查快照；当前证据见计划文档的验证结果。

## 审查范围与基线

- 审查分支：`docs/review-md3e-maintainability`，基于 `main` 的 `4a74325b` 创建。
- 提交范围：`6026536b..4a74325b`。
  - `d99dba25` `feat(app): add Material 3 Expressive UI alongside Miuix`
  - `90f7444f` `feat(app): polish Material 3 Expressive UI and predictive back`
  - `1739a82a` `feat(app): make Material the default UI style`
  - `c4c0aac1` `docs(app): align plan with Material default`
  - `4a74325b` `feat(app): refine Material 3 Expressive hierarchy and motion`
- 范围：MD3E 的全部源码与文档改动，以及外壳依赖的外观设置。native 代码、profile 格式与攻击路径不在范围内，也未改动。
- 方法：通读所有改动源码，检查完整 4,773 行 diff，对照现有 Miuix 实现，统计文件规模，并运行项目单元测试与 lint 基线。
- 参考计划：[md3e-ui-plan_ZH.md](md3e-ui-plan_ZH.md)。

## 结论

已检查的导航、主题与设置流程未发现功能性失败。当前实现未达到新前端体系的可维护性门槛：

- 导航权威分散在状态、MD3E back stack 装饰器和两套导航宿主之间。
- 两个新文件超过 1,000 行，没有拆分边界。
- 两套外壳重复了完整的 entry/back 图。

这些是结构性问题，不是外观小修。新增页面或动效前应先修复 H1–H3。

## 发现

### H1. 导航权威被拆散，但文档仍声明只有单一权威

**严重度：高（结构性阻塞）。**

**证据**

- `LSPrivilegeUI.kt:282-305` 从七个布尔字段（`advancedScreenVisible`、`aboutVisible`、`parametersVisible`、`loadConfigVisible`、`builtinScreenVisible`、`profileOverrideVisible`、`advancedOverrideVisible`）与可空 `userProfileDetail` 推导路径。
- `Md3eApp.kt:101-147` 又用命令式代码重写父级链：
  - `onOpenParameters` 追加 `Advanced` 再追加 `Parameters`。
  - `onOpenLoadConfig` 追加 `Advanced`、`Parameters`、`LoadConfig`。
  - `onShowAbout` 追加 `Advanced`、`About`。
- `Md3eApp.kt:150-155` 的 `ensure` 只做追加，`popIfTop` 只在栈顶匹配时弹出；它们不是通用的 navigate-to 操作。如果后代页面已存在，装饰器不会截断或重排，最终由 `Md3eApp.kt:172` 的 `SideEffect` 在后续帧修复。
- 只包装了八个 action。`onOpenBuiltinProfiles`、`onOpenUserProfileDetail`、`onOpenProfileOverrides`、`onOpenAdvancedOverrides` 及其关闭 action 仍走较慢的状态同步路径。延迟优化因此只覆盖一部分，且在 `LSPrivilegeActions` 契约上不可见。
- `docs/analysis/md3e-ui-plan.md:71` 仍称 `navigationPath(state)` 是唯一导航权威，与装饰器矛盾。
- 没有测试覆盖 `navigationPath`、`syncNavigationPath`、`ensure`、`popIfTop` 或装饰器。新增测试只覆盖外观持久化和配色策略。

**影响**

现在新增或移动一个页面，需要同时修改 ViewModel 布尔字段、`navigationPath`、`closeScreen`、装饰器和两套外壳的 entry 图。任一处不一致都会产生临时的非法栈，并让转场进入错误目标；状态同步只会在下一次组合后掩盖问题。

**建议**

把导航收敛为一个类型化的单一决策源：

- 优先在 `LSPrivilegeUiState` 中保存类型化导航栈（例如 `List<LSPrivilegeScreen>` 或 sealed `NavigationState`），取代布尔字段与可空名称。`navigationPath` 直接返回该值。
- 若布尔状态必须保留，则增加一个纯函数 `pathTo(screen, state)` / `navigationTarget(action)`，让 `navigationPath` 与外壳共用它，删除各 action 中写死的祖先链。
- 用单一的 `navigateTo(screen)` 原语取代 action 装饰器：截断到最近公共祖先，再追加目标路径。要么包装全部导航 action，要么全部不包装；半包装接口比任一选择都更难推理。
- 为 reducer、栈同步和旧后代截断补充纯单元测试。

在状态派发前先更新 UI 栈以降低延迟的动机合理。问题在重复的导航模型，不在提前更新的意图。

### H2. 两个新文件超过 1,000 行

**严重度：高（拆分阻塞）。**

| 文件 | `4a74325b` 行数 | 内容 |
|---|---:|---|
| `Md3eApp.kt` | 1,253 | 外壳、主页、状态卡、设备卡、控制面板、运行按钮、日志面板、执行 sheet、管理器选择器、六个对话框 |
| `Md3eSettingsScreens.kt` | 1,138 | scaffold、Advanced、Parameters、LoadConfig、用户 profile 详情、内置 profile 选择器、profile override、advanced override、About、profile 树、关于链接 |

两个文件在本次改动中都是从零新增，因此不是继承的历史问题。`Md3eSubpageScaffold` 在 `Md3eSettingsScreens.kt:83` 是 `private`，直接阻断了 About 页面抽取或共享设置 scaffold。

**建议**

新增功能前先拆分：

- `Md3eApp.kt`：保留外壳与导航宿主；把主页（`Md3eMainScreen` 至 `Md3eRunButton`）和浮层（`Md3eExecutionSheet`、`Md3eLogPanel`、管理器选择器、对话框）移到独立文件。按浮层族拆文件可以接受；把六个对话框放在一个文件里不行。
- `Md3eSettingsScreens.kt`：把 `Md3eSubpageScaffold` 抽到 `Md3eComponents.kt` 或独立的 `Md3eScaffolds.kt`；拆分 Advanced、profile 相关页面和 About。若符合现有 `ui` 包结构，可以保持扁平包，但不要保留 god-file。
- 将 scaffold 改为 `internal`，避免拆分时复制。

目标：除非职责单一，否则新文件不要超过约 500–700 行。

### H3. 两套外壳重复 entry 图、返回处理和同步机制

**严重度：高（漂移风险）。**

**证据**

- MD3E entry：`Md3eApp.kt:159-240`；Miuix entry：`LSPrivilegeUI.kt:358-418`。两者以相同顺序枚举同一组九个页面。
- 两边都重复 `onBack` 闭包：读取栈顶页面、调用 `closeScreen`、再移除栈顶。
- 路径同步机制不同：Miuix 使用 `LaunchedEffect(desiredPath)`（`LSPrivilegeUI.kt:362`）；MD3E 使用 `SideEffect` 加装饰器（`Md3eApp.kt:169-172`）。两套外壳对同一状态拥有不同的时机与 back-stack 语义。
- 每个新页面或返回规则都要改两处。MD3E 的延迟优化无法被 Miuix 复用，未来只修一套外壳的改动会静默遗漏另一套。

**建议**

抽取共享的 `LSPrivilegeNavHost`（或 `NavDisplay` 包装器），统一持有：

- entry 列表和 `swipeDismiss` 策略；
- 栈顶页面、返回与关闭流程；
- 状态到栈的同步原语。

外壳只提供视觉参数：`NavTransition`、`NavDisplayEffects`、主题/容器，以及 `@Composable (LSPrivilegeScreen) -> Unit` 内容映射。`Md3eScreenContent` 与 Miuix 页面 switch 仍保持独立，因为视觉组件按约束必须不同。

### M1. About 重复实现子页面 scaffold

**严重度：中。**

`Md3eSettingsScreens.kt:1021-1049` 重复了 `Md3eSubpageScaffold`（`Md3eSettingsScreens.kt:83-115`）：相同的 `Scaffold`、`LargeFlexibleTopAppBar`、返回按钮、颜色、滚动行为、`LazyColumn` 和 padding。唯一差异是 `top = 0.dp, bottom = 0.dp` 以及省略 `imePadding()`。

**建议**

给 `Md3eSubpageScaffold` 增加可选的 content padding 与 IME 参数，然后让 About 作为其内容实现。这样可删除约 40 行重复代码，并保证下一次顶栏/padding 调整同时覆盖两个页面。如果 About 确实需要不同滚动容器，应显式参数化，而不是复制 scaffold。

### M2. 对话框外壳与 profile 摘要按调用点复制

**严重度：中。**

- 相同的 `AlertDialog` 外壳在 `Md3eApp.kt:991-993`、`1020-1022`、`1157-1168`、`1200-1211`、`1241-1252` 以及 `Md3eSettingsScreens.kt:651-664` 重复：`extraLarge` 形状、`surfaceContainerHigh`、`tonalElevation = 0.dp` 与相同的取消/确认按钮模式。
- `Md3eSettingsScreens.kt:774-792` 与 `882-897` 构造相同的“已加载 profile / 目标内核 / 当前用户 profile”摘要，只是 release 字段略有差异；编辑中 profile 行只存在于第一份。
- `Md3eApp.kt:819-864` 用相同行结构渲染四个管理器分组；只有副标题、muted、enabled 与选中表达式不同。

**建议**

- 增加一个默认处理形状、容器、elevation、取消按钮和可选 destructive 确认的 `Md3eAlertDialog` 包装；按钮继续使用 `Md3eTextButton`。
- 增加纯函数 `profileSourceSummary(state, release)` 返回文案行，在两个 override 页面复用。纯函数也比两段 composable `buildList` 更容易测试。
- 增加 `managerPickerGroup(items, ...)` 辅助函数，让每个分组只调用一次。这不只是外观问题：muted/enabled/选中规则目前需要手工保持同步。

### M3. 激活状态推导嵌在大 composable 中

**严重度：中。**

`Md3eApp.kt:380-478` 计算五个派生条件，随后在 `icon` 的 `when` 中修改 `container` 与 `content`，又分别推导 `titleRes`、`summaryRes` 与点击 action。`ready`、`missing`、权限不足、无效路径之间的关系是核心状态策略，却被困在 composable 中，不借助 Compose 无法单测。

**建议**

抽取纯函数 `activationStatus(state): Md3eActivationStatus` 展示模型，包含颜色角色、图标、标题/摘要资源与 action 类型。composable 只渲染一个值。这是该卡片真正的“结构柔道”：删除平行的条件链，而不是把条件移进更多辅助函数。

### M4. 分组 DSL 没有 item 标识

**严重度：低–中（潜在状态错误面）。**

`Md3eGroupScope`（`Md3eComponents.kt:130-136`）收集 composable lambda，`Md3eGroup`（`Md3eComponents.kt:169-187`）用没有 `key` 的 `forEachIndexed` 调用它们。该分组为了分配连接式圆角而有意外观上全量组合，这是合理的视觉抽象；但带 `remember` 的交互行（例如 `Md3eDropdownRow`）状态按位置保存。若在该行前插入或移除条件 item，状态可能移动到另一行。

**建议**

二选一：

- 给 `item` 增加显式 key，并用 `key(itemKey)` 包裹渲染行；或
- 明确记录分组 item 必须无状态，把 remembered 状态移出 `Md3eGroup`。

第一种选择能保留连接式列表外观，同时不依赖 item 顺序稳定来保证正确性。

### M5. 导航没有单元测试边界

**严重度：中（验证缺口）。**

新增测试只有 `AppearanceSettingsTest` 与 `Md3eThemePolicyTest`，覆盖持久化与配色选择，不覆盖新控制流。风险最高的是状态到栈的转换和即时 action 装饰器；两者都没有测试，且装饰器是 `private` 并耦合 Miuix `NavBackStack`，按当前写法难以测试。

**建议**

在 H1 之后测试纯 reducer 与同步逻辑：

- 每种状态标记组合的初始路径；
- 每个入口的 push；
- 旧后代存在时的截断；
- 仅栈顶弹出与过期后代弹出；
- 每个 action 的目标路径。

这些测试不需要设备插桩。

### M6. `updateStateIfChanged` 重复实现 `MutableStateFlow` 的相等值合并

**严重度：低–中。**

**证据**

- `LSPrivilegeViewModel.kt:70` 声明 `private val mutableState = MutableStateFlow(LSPrivilegeUiState())`。
- `LSPrivilegeViewModel.kt:178-182` 包装 `mutableState.update` 并手工比较 `next == current`。
- 该 helper 在 `LSPrivilegeViewModel.kt:186`、`273`、`829` 被调用。
- `MutableStateFlow.update` 最终通过 `StateFlow` 的 value setter 赋值，setter 会用相等性比较新值与当前值，相等时不会发射。结果相等时，helper 返回当前引用，只是重复执行一次 StateFlow 本来就会做的比较；结果变化时，它先比较新值与原值，setter 再比较一次旧值与新值。它没有避免任何发射，却让读者误以为抑制发射来自这个包装。
- 计划文档中的 `updateStateIfChanged` 描述（`docs/analysis/md3e-ui-plan.md:325`）也有同样夸大；它不能作为帧耗时改善的证据。

**建议**

删除 `updateStateIfChanged`，直接使用 `mutableState.update`。如果只是想记录相等性规则，在调用点加注释即可；不要保留重复框架行为的包装。

## 支撑改动审查

本次也审查了 `Md3e*` 文件之外的支撑改动：

- `AppearanceSettings.kt`、`AppearanceSettingsStore.kt`、repository 方法与 ViewModel 接线：类型化模型、单一持久化权威，默认值与回退由 `AppearanceSettingsTest` 覆盖，无结构性阻塞。
- `SharedUiSupport.kt`：集中关于页元数据、管理器分组/图标、profile 格式化、文档 URL 与返回分发；两套前端复用这些 helper，未引入重复 UI 逻辑。
- `SystemBars.kt`：小型、隔离的主题感知窗口效果，没有业务逻辑泄漏。
- `LSPrivilegeUI.kt` 与 `MainActivity.kt`：外观分支与 action 接线直接；导航宿主重复由 H3 覆盖。
- `AdvancedUI.kt` 与 `AboutUI.kt`：仅增加外观卡片并使用共享 helper，未混用设计体系。

## 已接受的选择

以下选择符合已声明约束，清理时不应重新争论：

- MD3E 自有 push/pop 视觉；Miuix 只提供 `NavDisplay` 运行时。`Md3eNavTransition.kt` 是内聚且隔离的动效模块。
- `AppearanceSettingsStore` 是小型、类型化的持久化权威，带测试覆盖的回退值。
- `MutableStateFlow.update` 已按相等性合并值；`updateStateIfChanged` 是冗余包装（见 M6），不应归功于它抑制了状态发射。
- 延迟页面正文的方案此前因空白/淡入伪影被否决。清理时不要重新引入。

## 验证与限制

- `gradlew.bat :app:testDebugUnitTest`：BUILD SUCCESSFUL（28 s）。
- `gradlew.bat :app:lintDebug`：仅因既有基线失败；报告共 7 条 `Error:`/`Warning:`，改动文件（`Md3e*`、`AppearanceSettings*`、`SharedUiSupport`、`SystemBars`、`LSPrivilegeUI`、`LSPrivilegeViewModel`）无 findings。
- `git diff --stat 6026536b..4a74325b`：29 个文件，4,773 行新增，163 行删除。
- 文件规模与重复位置通过 `wc -l`、`nl`、`rg` 统计。
- 本审查未重跑设备；计划中的设备证据不作为结构性发现的证明。
- 本审查分支未修改源码。

## 建议顺序

1. 冻结新的 MD3E 页面。
2. 一起修复 H1 与 H3：一个导航模型、一个宿主、两套外壳共用。
3. 利用新的宿主边界拆分 H2 文件；让 scaffold 可复用。
4. 在拆分过程中处理 M1–M3。
5. 补充 M5 的纯单元测试。
6. 合并清理前重跑单元测试、lint 与一次设备冒烟验证。
