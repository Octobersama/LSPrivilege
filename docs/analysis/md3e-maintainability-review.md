# MD3E maintainability review (2026-12-17)

English | [简体中文](md3e-maintainability-review_ZH.md)

> **Resolution (2026-12-17):** H1–H3 and M1–M6 are implemented in [md3e-maintainability-plan.md](md3e-maintainability-plan.md). The findings below remain as the review snapshot; see the plan's verification results for the current evidence.

## Scope and baseline

- Review branch: `docs/review-md3e-maintainability`, created from `main` at `4a74325b`.
- Commit range: `6026536b..4a74325b`.
  - `d99dba25` `feat(app): add Material 3 Expressive UI alongside Miuix`
  - `90f7444f` `feat(app): polish Material 3 Expressive UI and predictive back`
  - `1739a82a` `feat(app): make Material the default UI style`
  - `c4c0aac1` `docs(app): align plan with Material default`
  - `4a74325b` `feat(app): refine Material 3 Expressive hierarchy and motion`
- Scope: all MD3E source and documentation changes, including the appearance settings needed by the shell. Native code, profile formats, and the attack path are out of scope and were not modified.
- Method: read every changed source file, inspect the full 4,773-line diff, compare MD3E with the existing Miuix implementation, measure file sizes, and run the project's unit tests and lint baseline.
- Reference plan: [md3e-ui-plan.md](md3e-ui-plan.md).

## Verdict

No functional failure was found in the inspected navigation, theme, or settings flows. The implementation does not meet the maintenance bar for a new frontend family:

- Navigation authority is duplicated between state, the MD3E back-stack decorator, and both navigation hosts.
- Two new files exceed 1,000 lines without a decomposition boundary.
- The two shells duplicate the entire entry/back graph.

These are structural findings, not cosmetic nits. Fix H1–H3 before adding more screens or motion.

## Findings

### H1. Navigation authority is split and documented as if it were single

**Severity: high (structural blocker).**

**Evidence**

- `LSPrivilegeUI.kt:282-305` derives the path from seven boolean flags (`advancedScreenVisible`, `aboutVisible`, `parametersVisible`, `loadConfigVisible`, `builtinScreenVisible`, `profileOverrideVisible`, `advancedOverrideVisible`) plus the nullable `userProfileDetail`.
- `Md3eApp.kt:101-147` re-encodes the parent chains imperatively:
  - `onOpenParameters` appends `Advanced` then `Parameters`.
  - `onOpenLoadConfig` appends `Advanced`, `Parameters`, then `LoadConfig`.
  - `onShowAbout` appends `Advanced` then `About`.
- `Md3eApp.kt:150-155` implements append-only `ensure` and top-only `popIfTop`; it is not a general navigate-to operation. If a descendant is already present, the decorator does not truncate or reorder it, and the `SideEffect` at `Md3eApp.kt:172` repairs the stack on a later frame.
- Only eight actions are overridden. `onOpenBuiltinProfiles`, `onOpenUserProfileDetail`, `onOpenProfileOverrides`, `onOpenAdvancedOverrides`, and their close actions keep the slower state-only path. The latency optimization is therefore partial and invisible from the `LSPrivilegeActions` contract.
- `docs/analysis/md3e-ui-plan.md:71` still says `navigationPath(state)` is the only navigation authority. The decorator contradicts that invariant.
- No test covers `navigationPath`, `syncNavigationPath`, `ensure`, `popIfTop`, or the decorator. The new tests cover only appearance persistence and color-scheme policy.

**Why it matters**

Adding or moving one screen now requires coordinated edits in the ViewModel flags, `navigationPath`, `closeScreen`, the decorator, and both shell entry graphs. A mismatch produces a transient invalid stack and a visible transition to the wrong destination; the state sync hides the mistake only after another composition.

**Recommendation**

Make navigation a typed, single-source decision:

- Prefer a typed navigation stack in `LSPrivilegeUiState` (for example `List<LSPrivilegeScreen>` or a sealed `NavigationState`) instead of the boolean flags and nullable name. `navigationPath` then returns that value directly.
- If the boolean state must stay for compatibility, add one pure `pathTo(screen, state)`/`navigationTarget(action)` reducer and use it from both `navigationPath` and the shell. Remove the per-action ancestry literals.
- Replace the action decorator with a single `navigateTo(screen)` primitive that truncates to the common ancestor and appends the target path. Wrap all navigation actions, or wrap none; a partially wrapped interface is harder to reason about than either choice.
- Add pure unit tests for the reducer, stack synchronization, and stale-descendant truncation.

The latency reason for mutating the UI stack before state dispatch is valid. The problem is the duplicated navigation model, not the intent to update early.

### H2. Two new files exceed 1,000 lines

**Severity: high (decomposition blocker).**

| File | Lines at `4a74325b` | Content |
|---|---:|---|
| `Md3eApp.kt` | 1,253 | shell, main screen, status card, device card, control panel, run button, log panel, execution sheet, manager picker, six dialogs |
| `Md3eSettingsScreens.kt` | 1,138 | scaffold, Advanced, Parameters, LoadConfig, user profile detail, builtin picker, profile override, advanced override, About, profile tree, about links |

Both files start at zero lines in this change, so this is not an inherited size problem. `Md3eSubpageScaffold` is `private` at `Md3eSettingsScreens.kt:83`, which prevents the obvious extraction of the About page or a shared settings scaffold.

**Recommendation**

Decompose before adding features:

- `Md3eApp.kt`: keep the shell and navigation host; move the main screen (`Md3eMainScreen` through `Md3eRunButton`) and the overlays (`Md3eExecutionSheet`, `Md3eLogPanel`, manager picker, dialogs) into separate files. A file per overlay family is acceptable; one file for all six dialogs is not.
- `Md3eSettingsScreens.kt`: extract `Md3eSubpageScaffold` into `Md3eComponents.kt` or a small `Md3eScaffolds.kt`; split Advanced, profile screens, and About into focused files. Keep the package flat if that matches the existing `ui` package, but do not keep the god-file.
- Make the scaffold `internal` so the split does not require duplication.

Target: no new file above roughly 500–700 lines unless it has a single cohesive responsibility.

### H3. Both shells duplicate the entry graph, back handling, and sync mechanism

**Severity: high (drift risk).**

**Evidence**

- MD3E entries: `Md3eApp.kt:159-240`; Miuix entries: `LSPrivilegeUI.kt:358-418`. Both enumerate the same nine screens in the same order.
- Both duplicate the `onBack` closure: resolve the top screen, call `closeScreen`, then remove it.
- The path synchronization differs by shell: Miuix uses `LaunchedEffect(desiredPath)` (`LSPrivilegeUI.kt:362`); MD3E uses `SideEffect` plus the decorator (`Md3eApp.kt:169-172`). The two shells therefore have different timing and back-stack semantics for the same state.
- Any new screen or changed back rule must be added twice. The MD3E-specific latency work cannot be reused by Miuix, and a future fix in one shell can silently miss the other.

**Recommendation**

Extract a shared `LSPrivilegeNavHost` (or a `NavDisplay` wrapper) that owns:

- the entry list and `swipeDismiss` policy,
- the top-screen/back/close flow,
- the state-to-stack synchronization primitive.

The shell supplies only visual parameters: `NavTransition`, `NavDisplayEffects`, theme/container, and a `@Composable (LSPrivilegeScreen) -> Unit` content mapper. Keep `Md3eScreenContent` and the Miuix screen switch separate, because the visual components are intentionally different.

### M1. About duplicates the subpage scaffold

**Severity: medium.**

`Md3eSettingsScreens.kt:1021-1049` repeats `Md3eSubpageScaffold` (`Md3eSettingsScreens.kt:83-115`): same `Scaffold`, `LargeFlexibleTopAppBar`, back button, colors, scroll behavior, `LazyColumn`, and padding. The only difference is `top = 0.dp, bottom = 0.dp` and the omission of `imePadding()`.

**Recommendation**

Add optional content-padding and IME parameters to `Md3eSubpageScaffold`, then implement About as its content. This removes roughly 40 duplicated lines and ensures the next top-bar/padding change reaches both pages. If About genuinely needs a different scroll container, make that an explicit parameter rather than a copied scaffold.

### M2. Dialog chrome and profile summaries are copied at each call site

**Severity: medium.**

- The same `AlertDialog` chrome is repeated in `Md3eApp.kt` at `991-993`, `1020-1022`, `1157-1168`, `1200-1211`, `1241-1252`, and in `Md3eSettingsScreens.kt:651-664`: `extraLarge` shape, `surfaceContainerHigh`, `tonalElevation = 0.dp`, and the same cancel/confirm button pattern.
- `Md3eSettingsScreens.kt:774-792` and `882-897` build the same “loaded profile / target kernel / active user profile” summary with slightly different release fields. The editing-profile line exists only in the first copy.
- `Md3eApp.kt:819-864` renders four manager groups with the same row construction; only the subtitle, muted flag, enabled flag, and selected expression differ.

**Recommendation**

- Add one `Md3eAlertDialog` wrapper with defaults for shape, container, elevation, cancel button, and optional destructive confirm. Keep `Md3eTextButton` as the button primitive.
- Add a pure `profileSourceSummary(state, release)` returning the lines, then use it in both override screens. This is also easier to test than two composable `buildList` blocks.
- Add a `managerPickerGroup(items, ...)` helper so each group is one call. This is not only cosmetic: muted/enabled/selection rules currently have to be kept aligned by hand.

### M3. Activation status derivation is embedded in a large composable

**Severity: medium.**

`Md3eApp.kt:380-478` computes five derived conditions, then mutates `container` and `content` inside an `icon` `when`, then independently derives `titleRes`, `summaryRes`, and the click action. The relationships (`ready`, `missing`, permission-required, invalid paths) are the core status policy, but they are trapped in a composable and cannot be unit-tested without Compose.

**Recommendation**

Extract a pure `activationStatus(state): Md3eActivationStatus` presentation model containing the color role, icon, title/summary resources, and action type. The composable then renders one value. This is the “code judo” move for this card: it removes the parallel condition chains instead of moving them into helpers.

### M4. The group DSL has no item identity

**Severity: low–medium (latent state bug surface).**

`Md3eGroupScope` (`Md3eComponents.kt:130-136`) collects composable lambdas, and `Md3eGroup` (`Md3eComponents.kt:169-187`) invokes them with `forEachIndexed` and no `key`. The group intentionally composes eagerly to assign connected corner shapes. That is a reasonable visual abstraction, but interactive rows with `remember` (for example `Md3eDropdownRow`) have positional state. Inserting or removing a conditional item before such a row can move that state to a different row.

**Recommendation**

Either:

- give `item` an explicit key and wrap the rendered row in `key(itemKey)`, or
- document that group items must be stateless and keep remembered state outside `Md3eGroup`.

The first option preserves the connected-list look without making correctness depend on stable item order.

### M5. Navigation has no unit-test boundary

**Severity: medium (verification gap).**

The only new tests are `AppearanceSettingsTest` and `Md3eThemePolicyTest`. They cover persistence and color selection, not the new control flow. The highest-risk code is the state-to-stack translation and the immediate action decorator; neither has a test, and the decorator is `private` and coupled to Miuix's `NavBackStack`, so it is difficult to test as written.

**Recommendation**

After H1, test the pure reducer and synchronization logic:

- initial path for each state flag combination,
- push from every entry point,
- truncation when an older descendant is present,
- top-only pop vs stale-descendant pop,
- every action’s target path.

This does not require device instrumentation.

### M6. `updateStateIfChanged` duplicates `MutableStateFlow` equality coalescing

**Severity: low–medium.**

**Evidence**

- `LSPrivilegeViewModel.kt:70` declares `private val mutableState = MutableStateFlow(LSPrivilegeUiState())`.
- `LSPrivilegeViewModel.kt:178-182` wraps `mutableState.update` and manually compares `next == current`.
- The helper is used at `LSPrivilegeViewModel.kt:186`, `273`, and `829`.
- `MutableStateFlow.update` already assigns through the `StateFlow` value setter, which compares the new value with the current value using equality and does not emit for an equal value. For an equal result the helper returns the current reference and duplicates the comparison StateFlow would already perform; for a changed state it compares new-to-current, then the setter compares old-to-new again. It avoids no emission and gives readers the false impression that the wrapper is what prevents one.
- The plan's `updateStateIfChanged` description (`docs/analysis/md3e-ui-plan.md:325`) makes the same overstatement. It is not evidence of frame-time improvement.

**Recommendation**

Remove `updateStateIfChanged` and use `mutableState.update` directly. If the intent is merely to document the equality rule, a comment on the call site is enough; do not keep a wrapper that duplicates framework behavior.

## Supporting changes reviewed

The review also covered the supporting changes outside the `Md3e*` files:

- `AppearanceSettings.kt`, `AppearanceSettingsStore.kt`, repository methods, and ViewModel wiring: typed model, one persistence authority, defaults/fallback covered by `AppearanceSettingsTest`. No structural blocker.
- `SharedUiSupport.kt`: centralizes about metadata, manager grouping/icons, profile formatting, docs URL, and back dispatch. The extracted helpers are used by both frontends; no duplicate UI logic was introduced.
- `SystemBars.kt`: small, isolated theme-aware window effect; no feature logic leak.
- `LSPrivilegeUI.kt` and `MainActivity.kt`: appearance branch and action wiring are straightforward; the navigation-host duplication is covered by H3.
- `AdvancedUI.kt` and `AboutUI.kt`: additive appearance card and shared helper use; no new design-system mixing.

## Accepted choices

These choices are consistent with the stated constraints and should not be re-litigated during cleanup:

- MD3E owns the push/pop visuals; Miuix supplies only the `NavDisplay` runtime. `Md3eNavTransition.kt` is a cohesive, isolated motion module.
- `AppearanceSettingsStore` is a small, typed persistence authority with tested fallback values.
- `MutableStateFlow.update` already coalesces equal values; `updateStateIfChanged` is redundant (see M6) and should not be credited with suppressing emissions.
- Deferred page bodies were rejected for a visible blank/fade artifact. Do not reintroduce them as part of this cleanup.

## Verification and limits

- `gradlew.bat :app:testDebugUnitTest`: BUILD SUCCESSFUL (28 s).
- `gradlew.bat :app:lintDebug`: FAILED only on the existing lint baseline; the report contains seven `Error:`/`Warning:` lines and no findings in changed files (`Md3e*`, `AppearanceSettings*`, `SharedUiSupport`, `SystemBars`, `LSPrivilegeUI`, `LSPrivilegeViewModel`).
- `git diff --stat 6026536b..4a74325b`: 29 files, 4,773 insertions, 163 deletions.
- File sizes and duplicate sites were measured with `wc -l`, `nl`, and `rg`.
- No device re-run was performed for this review; device evidence in the plan was not treated as proof of the structural findings.
- No source code was changed in this review branch.

## Recommended order

1. Freeze new MD3E screens.
2. Fix H1 and H3 together: one navigation model, one host, both shells.
3. Split H2 files using the new host boundary; make the scaffold reusable.
4. Apply M1–M3 while splitting.
5. Add the M5 pure tests.
6. Re-run unit tests, lint, and one device smoke pass before merging the cleanup.
