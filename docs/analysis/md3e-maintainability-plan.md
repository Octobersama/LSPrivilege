# MD3E maintainability remediation plan (2026-12-17)

English | [简体中文](md3e-maintainability-plan_ZH.md)

## Current state and baseline

- Branch: `docs/review-md3e-maintainability`, based on `main` at `4a74325b`.
- Review: [md3e-maintainability-review.md](md3e-maintainability-review.md).
- Open findings: H1 (split navigation authority), H2 (two files above 1,000 lines), H3 (duplicated shell navigation hosts), M1–M6 (duplicated scaffold/dialog/profile/manager logic, embedded activation policy, unkeyed group items, missing navigation tests, redundant `updateStateIfChanged`).
- The MD3E frontend is visually complete and verified in the plan; this work preserves behavior and changes structure only.

## Goals and constraints

- Implement H1–H3 and M1–M6 with no intended visual or behavioral change.
- Keep `LSPrivilegeUiState` and an explicit screen stack as the only navigation authority. Preserve the immediate back-stack synchronization that reduces tap-to-transition latency, but derive it from the post-action state instead of per-action ancestry literals.
- Provide one shared navigation host for the MD3E and Miuix shells. Shells retain separate visual transitions, effects, containers, and screen content.
- Keep the two MD3E god files and every file created by this remediation below 1,000 lines; existing `LSPrivilegeUI.kt` and `LSPrivilegeViewModel.kt` are outside H2's split scope.
- Keep Miuix visuals, predictive-back geometry, MD3E motion, strings, profile formats, and native code unchanged.
- No new dependencies. No native source changes, so `cmp_disasm` and the attack device gate do not apply; the repository's ordinary native host tests, warning-free NDK build, and clang-tidy gates remain required.

## Change list

| File | Change | Reason |
|---|---|---|
| `ui/LSPrivilegeNavigation.kt` (new) | Typed screen stack helpers (`navigationPath`, `closePath`, `open...`), `syncNavigationPath`, and the post-action `NavigationActions` wrapper. | H1 single authority; M5 test surface. |
| `ui/LSPrivilegeUI.kt` | Replace navigation booleans/detail field with `navigation: List<LSPrivilegeScreen>`; remove old path/sync helpers now in the navigation file; use shared host. | H1, H3. |
| `ui/LSPrivilegeViewModel.kt` | Use screen-stack operations for every open/close/rename/delete flow; remove `updateStateIfChanged`. | H1, M6. |
| `ui/LSPrivilegeNavHost.kt` (new) | Shared `NavDisplay` host with state sync, all entries, back handling, and immediate action synchronization. | H3. |
| `ui/Md3eApp.kt` | Keep only shell, content switch, and root composition; use shared host. | H2. |
| `ui/Md3eMainScreen.kt` (new) | Main screen, post-process card, activation status model/card, device card, control panel, run button. | H2, M3. |
| `ui/Md3eExecutionSheet.kt` (new) | Execution sheet and terminal log panel. | H2. |
| `ui/Md3eManagerPickerSheet.kt` (new) | Manager picker sheet/row and grouped list helpers. | H2, M2. |
| `ui/Md3eGenericDialogs.kt` (new) | Generic dialog/list dialog. | H2. |
| `ui/Md3eConfirmDialogs.kt` (new) | Overwrite and post-process dialogs. | H2. |
| `ui/Md3eComponents.kt` | Add `Md3eAlertDialog`; add key support to `Md3eGroup`; keep shared primitives. | M2, M4. |
| `ui/Md3eScaffolds.kt` (new) | Shared internal subpage scaffold with configurable IME/padding. | H2, M1. |
| `ui/Md3eAdvancedScreen.kt` (new) | Advanced settings screen. | H2. |
| `ui/Md3eParametersScreens.kt` (new) | Parameters, LoadConfig, user profile card/detail, builtin picker. | H2. |
| `ui/Md3eProfileOverrideScreens.kt` (new) | Execution editor, profile override, advanced override, profile tree, shared source summary. | H2, M2. |
| `ui/Md3eAboutScreen.kt` (new) | About screen using the shared scaffold. | H2, M1. |
| `ui/Md3eSettingsScreens.kt` | Delete after its functions move to focused files. | H2. |
| `app/src/test/.../ui/LSPrivilegeNavigationTest.kt` (new) | Tests for paths, close paths, stack sync, changed/unchanged navigation actions, and async/no-op actions. | M5. |
| `app/src/test/.../ui/Md3eActivationStatusTest.kt` (new) | Pure tests for activation tone/title/summary/action selection. | M3. |
| `docs/analysis/md3e-ui-plan.md`, `_ZH.md` | Update hierarchy/navigation/state notes and remove `updateStateIfChanged` claim; record verification. | Documentation sync. |
| `docs/analysis/md3e-maintainability-review*.md` | Add resolution status linking this plan and final verification. | Traceability. |

## Data-flow/control-flow differences

Before:

```mermaid
flowchart LR
  VM[ViewModel booleans] --> P[navigationPath]
  P --> H1[Miuix host]
  P --> H2[MD3E host]
  H2 --> D[Immediate action decorator\nhard-coded ancestors]
  D --> A[ViewModel actions]
  A --> VM
```

After:

```mermaid
flowchart LR
  A[UI action] --> W[NavigationActions wrapper]
  W --> VM[ViewModel typed screen stack]
  VM --> N[LSPrivilegeNavHost]
  W -->|post-action sync from current state| N
  N --> H[Miuix / MD3E visuals]
```

Invariants:

- `LSPrivilegeUiState.navigation` is the only screen-path authority.
- A navigation action updates the state synchronously where the ViewModel already did so; the wrapper then syncs the back stack from `navigationPath(state)` through `syncNavigationPath`. Async or rejected actions leave the stack unchanged until state sync.
- Initial/external sync remains in `SideEffect`, so async state changes still converge.
- Both shells use one entry list and one back/close flow.

## Compatibility and rollback

- Internal Kotlin API only; no resource, persisted preference, profile, wire, or native contract changes.
- The screen paths produced by every ViewModel flow must match the old boolean-derived paths; navigation tests encode this.
- Revert this branch/commit set to restore the previous structure. No data migration is needed.

## Verification matrix

| Scope | Command / action | Expected |
|---|---|---|
| Unit tests | `gradlew.bat :app:testDebugUnitTest` | Success; navigation and activation policy tests pass. |
| Debug build | `gradlew.bat :app:assembleDebug` | Success, no new warnings. |
| Lint | `gradlew.bat :app:lintDebug` | Only the existing 7 baseline findings; no changed-scope findings. |
| Native host tests | WSL Ubuntu `make -C src native-host-tests` | 25/26 pass; `tcp_zerocopy_route_test` remains the documented x86_64 ARM-inline-asm host limitation, not a UI change. |
| NDK build | `make -C src lsprivilege` | Success, zero warnings. |
| Native lint | WSL/MSYS `make -C src lint-tidy` | 0 findings. |
| Material smoke (`00020159N000284`, API 37) | Install build; open Advanced → Parameters → LoadConfig → Builtin → back; Parameters → About → back; user profile detail if present. | No crash; paths/back behavior unchanged. |
| Miuix smoke (`82c9e320`, API 30) | Switch to Miuix; repeat Advanced → Parameters → About and back. | No crash; Material motion and helpers do not alter Miuix visuals. |
| Docs | Check bilingual files, links, trailing whitespace. | Both language versions consistent. |

## Explicit preservation

- `src/core/**`, `tools/**`, `profile-core/**`, `kernelsnitch/**`, `LegacyProfileConverter.kt`, attack/resource lifecycle.
- Miuix visual styling and system bars; MD3E theme, shapes, strings, and transition curves.
- Existing settings defaults and persistence format.
- No commit or push unless requested.

## Progress

- [x] Plan created and reviewed against findings
- [x] H1 typed navigation + sync wrapper
- [x] H3 shared nav host
- [x] M6 remove redundant state wrapper
- [x] H2 file decomposition
- [x] M1 shared scaffold
- [x] M2 dialog/profile/manager helpers
- [x] M3 activation model
- [x] M4 group keys
- [x] M5 navigation/activation tests
- [x] Unit tests, assembleDebug, lint
- [x] Device smoke (Material + Miuix)
- [x] Documentation/status updated

## Verification results (2026-12-17)

- `gradlew.bat :app:testDebugUnitTest :app:assembleDebug`: BUILD SUCCESSFUL; includes `LSPrivilegeNavigationTest` and `Md3eActivationStatusTest`.
- `gradlew.bat :app:lintDebug`: still fails only on the existing baseline; 7 `Error:`/`Warning:` entries and no changed-scope findings.
- WSL `make -C src native-host-tests`: target fails building the documented x86_64 `tcp_zerocopy_route_test` (`core/route/tcp_zerocopy_route.cpp:47` uses ARM `yield`); no tcp test binary was produced. The other 26 existing host-test binaries pass 26/26; this is not a current-source pass of the tcp test.
- `make -C src lsprivilege`: up to date.
- `make -C src NDK_ROOT=<Android SDK>/ndk/28.2.13676358 lint-tidy`: exit 0, zero findings. NDK 27 is not the project target and reports the known `PAGE_SIZE` header macro conflict.
- A17 `00020159N000284` (Material): Advanced → Parameters → LoadConfig (`导入 offsets.conf（v2）` visible) → back to Parameters/Advanced; About (`LSPrivilege`, version, links visible) → back; Main (`受支持` visible).
- API 30 `82c9e320` (Miuix): Advanced → Parameters → LoadConfig (`导入 offsets.conf（v2）` visible) → back to Parameters/Advanced; About (`项目来源` and `LSPrivilege` visible) → back; Main (`受支持` visible).
- No commit or push was performed during implementation.