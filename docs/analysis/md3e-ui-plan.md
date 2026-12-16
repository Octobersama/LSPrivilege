# Material 3 Expressive UI plan (2026-12-16)

English | [简体中文](md3e-ui-plan_ZH.md)

## Current state and baseline

- Branch `feat/md3e-ui`, based on `main` at `6026536b` (`fix(app): keep session scripts LF across checkouts`).
- The Android app has one Miuix Compose UI. `LSPrivilegeViewModel` owns all screen state and business actions; `LSPrivilegeApp` renders navigation and screens through `miuix-nav`.
- Appearance is not user-selectable. `MiuixTheme` follows `isSystemInDarkTheme()`; no dynamic color setting exists.
- Device targets for verification: `82c9e320` (OnePlus 7 Pro, Android 11 / API 30, exercises the dynamic-color fallback) and `2af1d94db21c7ece` (Pixel 10 Pro, Android 16 / API 36, exercises wallpaper dynamic color).

## Goals and constraints

- Add a second Rocket/Compose UI built with `androidx.compose.material3` Material 3 Expressive tokens, components, shapes, typography, and motion.
- Keep Miuix as the default and preserve its existing visuals and interaction, except for the additive appearance settings.
- Share business logic, `LSPrivilegeUiState`, `LSPrivilegeActions`, navigation path derivation, string resources, formatting, manager-picker filtering, and about metadata. Do not share visual components between design systems.
- Persist UI style (Miuix / Material 3 Expressive), theme mode (System / Light / Dark, default System), and dynamic color (default on) in `lsprivilege_prefs`.
- Dynamic color uses `dynamicLightColorScheme` / `dynamicDarkColorScheme` on API 31+ when enabled. On API 30 or when disabled, fall back to a static TonalSpot scheme seeded from the existing brand blue.
- Switch UI style at runtime without activity recreation; both UIs derive the screen from the same state path.

Non-goals:

- No native/C++ changes, profile schema changes, new routes, or attack-path changes.
- No new navigation or color-generator dependency. Navigation stays state-driven; static fallback colors are compiled constants.
- No theme store, custom seed-color picker, or AMOLED toggle.

## Change list

| File | Change | Reason |
|---|---|---|
| `app/build.gradle.kts` | Add `androidx.compose.material3:material3:1.5.0` | Compose Material 3 Expressive APIs |
| `domain/model/AppearanceSettings.kt` (new) | `UiStyle`, `ThemeMode`, `AppearanceSettings` | Typed persisted settings shared by UI and data |
| `data/AppearanceSettingsStore.kt` (new) | SharedPreferences load/save with safe defaults | One authority for persistence and testable parsing |
| `domain/repository/LSPrivilegeRepository.kt` | Appearance read/write methods | Repository boundary for settings |
| `data/AndroidLSPrivilegeRepository.kt` | Wire `AppearanceSettingsStore` | Persist settings in existing prefs file |
| `ui/LSPrivilegeViewModel.kt` | Appearance state + handlers; load before first frame | Runtime switching and persistence |
| `ui/LSPrivilegeUI.kt` | Root UI-style branch, Miuix app extraction, shared back helper, dark-theme input to Miuix status colors, shared picker sections | Keep Miuix intact while adding the second shell |
| `ui/MainActivity.kt` | Wire appearance actions; remove static system-bar setup in favor of theme-aware effect | Runtime settings and correct system bars |
| `ui/SystemBars.kt` (new) | Theme-aware edge-to-edge/system-bar effect | Correct dark/system-follow rendering and MD3E edge-to-edge |
| `ui/SharedUiSupport.kt` (new) | About links, manager picker grouping/icon, profile formatting/docs URL, shared back handling | Avoid duplicated non-visual logic |
| `ui/AdvancedUI.kt` | Add Appearance card; use shared formatting/about helpers | Settings entry point in Miuix |
| `ui/AboutUI.kt` | Use shared about link metadata | Equivalent About content in both UIs |
| `ui/Md3eTheme.kt` (new) | Expressive theme, shapes, spacing, dynamic/static schemes | MD3E design tokens |
| `ui/Md3eComponents.kt` (new) | MD3E list/card/switch/dropdown/banner/editor/dialog primitives | Native MD3E building blocks |
| `ui/Md3eApp.kt` (new) | MD3E shell, animated navigation, main screen, sheets/dialogs | Feature-equivalent main flow |
| `ui/Md3eSettingsScreens.kt` (new) | MD3E Advanced, Parameters, LoadConfig, Builtin, profile detail/override, advanced override, About | Full page coverage |
| `res/values*/strings.xml` | Appearance strings and labels | Localized strings for all supported locales |
| `app/src/test/.../AppearanceSettingsTest.kt` (new) | Defaults, persistence, unknown-value fallback | Protect the persisted contract |

## Data-flow/control-flow differences

Before:

```
LSPrivilegeViewModel.state -> LSPrivilegeApp -> MiuixTheme -> NavDisplay -> Miuix screens/overlays
```

After:

```
AppearanceSettingsStore <-> AndroidLSPrivilegeRepository <-> LSPrivilegeViewModel.state
                                                                    |
                                                                    v
LSPrivilegeApp (theme + system bars)
  ├─ UiStyle.MIUIX              -> MiuixTheme -> Miuix NavDisplay / screens / overlays
  └─ UiStyle.MATERIAL_EXPRESSIVE -> MaterialExpressiveTheme -> AnimatedContent(path) / MD3E screens / overlays
```

Invariants:

- `LSPrivilegeUiState` and `navigationPath(state)` remain the only navigation authority.
- Changing UI style preserves the current screen path and all ViewModel state.
- Defaults are `UiStyle.MIUIX`, `ThemeMode.SYSTEM`, `dynamicColorEnabled = true`.
- On API < 31 or when dynamic color is disabled, MD3E selects the compiled static scheme; no crash or missing-color path.
- Miuix screen keys, actions, and overlay ordering stay unchanged.

## Compatibility and rollback

- Existing installs have no new preference keys; they load the defaults (Miuix, system theme, dynamic color on), so upgrades stay on Miuix.
- Unknown persisted values fall back to defaults.
- Rollback is reverting this branch; no profile, native, or wire format is touched.

## Verification matrix

| Scope | Command / action | Expected |
|---|---|---|
| Build | `gradlew.bat :app:assembleDebug` | Success, no new warnings |
| Unit tests | `gradlew.bat :app:testDebugUnitTest` | All pass, including appearance defaults/persistence |
| Static checks | `gradlew.bat :app:lintDebug` | No new errors |
| Fresh install (`82c9e320`) | `pm clear`, launch | Miuix default |
| Hot switch & persistence | Advanced -> Material 3 Expressive -> switch screens -> force-stop/relaunch | Immediate switch, MD3E remains after relaunch |
| Dynamic color fallback | API 30 device | Static TonalSpot colors, setting reflects unsupported fallback |
| Dynamic color supported | API 36 device | Wallpaper scheme used when enabled; static when disabled |
| Theme modes | System/light/dark + `cmd uimode night` | Both UIs follow system and manual overrides; bars legible |
| Page/dialog coverage | Navigate every screen, manager sheet, parse dialogs, delete/overwrite paths | Same controls and actions as Miuix |

## Explicit preservation

- `src/core/**`, `tools/**`, `profile-core/**`, `kernelsnitch/**`, `LegacyProfileConverter.kt`.
- Existing Miuix screen layout, navigation transitions, dialogs, and visual styling except the additive Appearance card and theme-mode-aware dark selection.
- No commit or push unless requested.

## Progress

- [x] Explore app UI, state, persistence, dependencies, standards, references
- [x] Plan
- [x] Add appearance model/store/repository/ViewModel wiring and tests
- [x] Add MD3E theme/components/app/screens
- [x] Add Miuix Appearance settings and shared helpers
- [x] Build, tests, lint
- [x] Device verification on API 30 (`82c9e320`); API 31+ dynamic-color branch covered by the SDK 35 Robolectric policy test because the second attached device reports SDK 29
- [x] Full diff review

## Verification results

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`: success; `AppearanceSettingsTest` and `Md3eThemePolicyTest` pass.
- `gradlew.bat :app:lintDebug`: only the pre-existing `QueryAllPackagesPermission` manifest error and pre-existing dependency/typo/unused-string warnings; no findings in changed files.
- Device `82c9e320` (Android 11 / API 30): fresh install defaults to Miuix with no appearance prefs; runtime switch Miuix ↔ MD3E preserves the current screen; UI style, theme mode, and dynamic-color preference persist across force-stop; MD3E dynamic color shows the unsupported fallback and uses the static TonalSpot scheme; system/light/dark themes and system bars render correctly; all MD3E pages, list/input/notice/delete dialogs, manager picker sheet, CPU menu, switches, tree expansion, and back navigation were exercised; Miuix pages, shared manager picker, About links, and light/dark themes showed no layout regression; a visual audit of MD3E and Miuix screenshots found no remaining defects after the banner and list-dialog adjustments.
- Native code was not touched. Native host tests could not run because `make`/`cc`/`c++` are not installed in this workstation environment.
