# MD3E 可维护性整改计划（2026-12-17）

[English](md3e-maintainability-plan.md) | 简体中文

## 当前状态与基线

- 分支：`docs/review-md3e-maintainability`，基于 `main` 的 `4a74325b`。
- 审查记录：[md3e-maintainability-review_ZH.md](md3e-maintainability-review_ZH.md)。
- 待处理发现：H1（导航权威分裂）、H2（两个文件超过 1,000 行）、H3（两套外壳导航宿主重复）、M1–M6（scaffold/对话框/profile/管理器重复、状态策略内嵌、分组 item 无 key、导航测试缺口、冗余的 `updateStateIfChanged`）。
- MD3E 前端视觉已完成并通过计划内验证；本次只调整结构，保持行为不变。

## 目标与约束

- 实现 H1–H3 与 M1–M6，不引入预期视觉或行为变化。
- `LSPrivilegeUiState` 与显式页面栈是唯一导航权威。保留降低 tap→转场延迟的 back stack 即时同步，但改为在 action 执行后由当前状态推导，不再维护逐 action 的祖先链字面量。
- 为 MD3E 与 Miuix 外壳提供同一导航宿主。外壳继续保留各自的转场、effects、容器与页面内容。
- 本次整改的两个 MD3E god file 与所有新增文件保持在 1,000 行以下；既有 `LSPrivilegeUI.kt` 与 `LSPrivilegeViewModel.kt` 不属于 H2 拆分范围。
- 不改变 Miuix 视觉、预测式返回几何、MD3E 动效、字符串、profile 格式与 native 代码。
- 不新增依赖。未修改 native 源码，因此不适用 `cmp_disasm` 与攻击真机门禁；但仓库要求的常规 native 主机测试、NDK 零警告构建与 clang-tidy 仍需执行。

## 改动清单

| 文件 | 改动 | 原因 |
|---|---|---|
| `ui/LSPrivilegeNavigation.kt`（新） | 类型化页面栈 helper（`navigationPath`、`closePath`、`open...`）、`syncNavigationPath`、action 执行后同步的 `NavigationActions` 包装。 | H1 单一权威；M5 测试面。 |
| `ui/LSPrivilegeUI.kt` | 用 `navigation: List<LSPrivilegeScreen>` 取代导航布尔字段与详情字段；移除已迁出的路径/同步 helper；接入共享宿主。 | H1、H3。 |
| `ui/LSPrivilegeViewModel.kt` | 所有打开/关闭/重命名/删除流程改用页面栈操作；移除 `updateStateIfChanged`。 | H1、M6。 |
| `ui/LSPrivilegeNavHost.kt`（新） | 共享 `NavDisplay` 宿主：状态同步、全部 entry、返回处理与即时 action 同步。 | H3。 |
| `ui/Md3eApp.kt` | 只保留外壳、内容映射与根组合；接入共享宿主。 | H2。 |
| `ui/Md3eMainScreen.kt`（新） | 主页、后处理卡片、激活状态模型/卡片、设备卡、控制面板、运行按钮。 | H2、M3。 |
| `ui/Md3eExecutionSheet.kt`（新） | 执行 sheet 与终端日志面板。 | H2。 |
| `ui/Md3eManagerPickerSheet.kt`（新） | 管理器选择器 sheet/行及分组列表 helper。 | H2、M2。 |
| `ui/Md3eGenericDialogs.kt`（新） | 通用对话框与列表对话框。 | H2。 |
| `ui/Md3eConfirmDialogs.kt`（新） | 覆盖确认与后处理对话框。 | H2。 |
| `ui/Md3eComponents.kt` | 新增 `Md3eAlertDialog`；`Md3eGroup` 支持 key；保留共享原语。 | M2、M4。 |
| `ui/Md3eScaffolds.kt`（新） | 可配置 IME/padding 的共享子页面 scaffold。 | H2、M1。 |
| `ui/Md3eAdvancedScreen.kt`（新） | Advanced 设置页。 | H2。 |
| `ui/Md3eParametersScreens.kt`（新） | Parameters、LoadConfig、用户 profile 卡/详情、builtin 选择页。 | H2。 |
| `ui/Md3eProfileOverrideScreens.kt`（新） | 执行编辑、profile override、advanced override、profile 树、共享来源摘要。 | H2、M2。 |
| `ui/Md3eAboutScreen.kt`（新） | 使用共享 scaffold 的 About 页。 | H2、M1。 |
| `ui/Md3eSettingsScreens.kt` | 函数迁移完成后删除。 | H2。 |
| `app/src/test/.../ui/LSPrivilegeNavigationTest.kt`（新） | 覆盖路径、关闭路径、栈同步、有变化/无变化/异步导航 action 的测试。 | M5。 |
| `app/src/test/.../ui/Md3eActivationStatusTest.kt`（新） | 激活状态 tone/title/summary/action 的纯测试。 | M3。 |
| `docs/analysis/md3e-ui-plan.md`、`_ZH.md` | 更新层级/导航/状态说明，删除 `updateStateIfChanged` 声明并记录验证。 | 文档同步。 |
| `docs/analysis/md3e-maintainability-review*.md` | 添加指向本计划的处理状态与最终验证。 | 可追溯性。 |

## 数据流/控制流差异

改动前：

```mermaid
flowchart LR
  VM[ViewModel booleans] --> P[navigationPath]
  P --> H1[Miuix host]
  P --> H2[MD3E host]
  H2 --> D[Immediate action decorator\nhard-coded ancestors]
  D --> A[ViewModel actions]
  A --> VM
```

改动后：

```mermaid
flowchart LR
  A[UI action] --> W[NavigationActions wrapper]
  W --> VM[ViewModel typed screen stack]
  VM --> N[LSPrivilegeNavHost]
  W -->|post-action sync from current state| N
  N --> H[Miuix / MD3E visuals]
```

不变量：

- `LSPrivilegeUiState.navigation` 是唯一页面路径权威。
- 原本同步更新状态的导航 action 仍同步更新；包装器随后读取当前状态，通过 `syncNavigationPath` 同步 back stack。异步或被拒绝的 action 不改变栈，等状态同步收敛。
- 初次/外部同步仍由 `SideEffect` 负责，因此异步状态变化仍能收敛。
- 两套外壳共用一份 entry 列表与返回/关闭流程。

## 兼容性与回滚

- 仅内部 Kotlin API；不改变资源、持久化偏好、profile、wire 或 native 契约。
- 每个 ViewModel 流程产生的页面路径必须与旧布尔推导一致；导航测试固定这些路径。
- 回滚本分支/提交即可恢复旧结构；不需要数据迁移。

## 验证矩阵

| 范围 | 命令/操作 | 预期 |
|---|---|---|
| 单元测试 | `gradlew.bat :app:testDebugUnitTest` | 成功；导航与激活策略测试通过。 |
| Debug 构建 | `gradlew.bat :app:assembleDebug` | 成功，无新增警告。 |
| Lint | `gradlew.bat :app:lintDebug` | 仅既有 7 条基线发现；改动文件无 findings。 |
| Native 主机测试 | WSL Ubuntu `make -C src native-host-tests` | 25/26 通过；`tcp_zerocopy_route_test` 仍是已记录的 x86_64 内联 ARM 指令限制，与本次 UI 改动无关。 |
| NDK 构建 | `make -C src lsprivilege` | 成功，零警告。 |
| Native lint | WSL/MSYS `make -C src lint-tidy` | 0 findings。 |
| Material 冒烟（`00020159N000284`，API 37） | 安装构建；打开 Advanced → Parameters → LoadConfig → Builtin → 返回；Parameters → About → 返回；如存在用户 profile 打开详情。 | 无崩溃；路径/返回行为不变。 |
| Miuix 冒烟（`82c9e320`，API 30） | 切换到 Miuix；重复 Advanced → Parameters → About 与返回。 | 无崩溃；Material 动效与 helper 不改变 Miuix 视觉。 |
| 文档 | 检查双语文件、链接、行尾空白。 | 两种语言一致。 |

## 明确保留

- `src/core/**`、`tools/**`、`profile-core/**`、`kernelsnitch/**`、`LegacyProfileConverter.kt`、攻击/资源生命周期。
- Miuix 视觉样式与系统栏；MD3E 主题、形状、字符串与转场曲线。
- 既有设置默认值与持久化格式。
- 未获要求不提交或推送。

## 进度

- [x] 计划已创建并对照审查发现核对
- [x] H1 类型化导航 + 同步包装
- [x] H3 共享导航宿主
- [x] M6 移除冗余状态包装
- [x] H2 文件拆分
- [x] M1 共享 scaffold
- [x] M2 对话框/profile/管理器 helper
- [x] M3 激活状态模型
- [x] M4 分组 key
- [x] M5 导航/激活测试
- [x] 单元测试、assembleDebug、lint
- [x] 设备冒烟（Material + Miuix）
- [x] 文档/状态更新

## 验证结果（2026-12-17）

- `gradlew.bat :app:testDebugUnitTest :app:assembleDebug`：BUILD SUCCESSFUL；包含 `LSPrivilegeNavigationTest` 与 `Md3eActivationStatusTest`。
- `gradlew.bat :app:lintDebug`：仍仅因既有基线失败；共 7 条 `Error:`/`Warning:`，改动范围无 findings。
- WSL `make -C src native-host-tests`：目标在编译已记录的 x86_64 `tcp_zerocopy_route_test` 时失败（`core/route/tcp_zerocopy_route.cpp:47` 使用 ARM `yield`），未生成 tcp 测试二进制。其余 26 个现有 host-test 二进制 26/26 通过；这不代表 tcp 测试在当前源码下通过。
- `make -C src lsprivilege`：已是最新。
- `make -C src NDK_ROOT=<Android SDK>/ndk/28.2.13676358 lint-tidy`：退出码 0，0 findings。NDK 27 不是项目目标版本，会报已知的 `PAGE_SIZE` 头文件宏冲突。
- A17 `00020159N000284`（Material）：Advanced → Parameters → LoadConfig（可见 `导入 offsets.conf（v2）`）→ 返回 Parameters/Advanced；About（可见 `LSPrivilege`、版本与链接）→ 返回；Main（可见 `受支持`）。
- API 30 `82c9e320`（Miuix）：Advanced → Parameters → LoadConfig（可见 `导入 offsets.conf（v2）`）→ 返回 Parameters/Advanced；About（可见 `项目来源` 与 `LSPrivilege`）→ 返回；Main（可见 `受支持`）。
- 实施期间未提交或推送。