# Material 3 Expressive UI plan (2026-12-16)

English | [简体中文](md3e-ui-plan_ZH.md)

## Current state and baseline

- Branch `feat/md3e-ui`, based on `main` at `6026536b` (`fix(app): keep session scripts LF across checkouts`).
- The Android app has one Miuix Compose UI. `LSPrivilegeViewModel` owns all screen state and business actions; `LSPrivilegeApp` renders navigation and screens through `miuix-nav`.
- Appearance is not user-selectable. `MiuixTheme` follows `isSystemInDarkTheme()`; no dynamic color setting exists.
- Device targets for verification: `82c9e320` (OnePlus 7 Pro, Android 11 / API 30, exercises the dynamic-color fallback) and `2af1d94db21c7ece` (Pixel 10 Pro, Android 16 / API 36, exercises wallpaper dynamic color).

## Goals and constraints

- Add a second Rocket/Compose UI built with `androidx.compose.material3` Material 3 Expressive tokens, components, shapes, typography, and motion.
- Initial pass: keep Miuix as the default and preserve its existing visuals and interaction, except for the additive appearance settings. The final default is Material (see “Material becomes the default UI style” below).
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
  ├─ UiStyle.MIUIX              -> MiuixTheme -> LSPrivilegeNavHost (Miuix transition) / Miuix screens / overlays
  └─ UiStyle.MATERIAL_EXPRESSIVE -> MaterialExpressiveTheme -> LSPrivilegeNavHost (MD3E transition) / MD3E screens / overlays
```

Invariants:

- `LSPrivilegeUiState.navigation` (`navigationPath(state)`) is the only navigation authority.
- Changing UI style preserves the current screen path and all ViewModel state.
- Initial-pass defaults were `UiStyle.MIUIX`, `ThemeMode.SYSTEM`, `dynamicColorEnabled = true`; the final rule is missing/unknown `ui_style` → `MATERIAL_EXPRESSIVE`, explicit persisted `miuix` → `MIUIX`, `ThemeMode.SYSTEM`, `dynamicColorEnabled = true`.
- On API < 31 or when dynamic color is disabled, MD3E selects the compiled static scheme; no crash or missing-color path.
- Miuix screen keys, actions, and overlay ordering stay unchanged.

## Compatibility and rollback

- Initial-pass behavior: existing installs with no new preference keys loaded Miuix. Current behavior: missing or unknown keys load Material; existing installs that explicitly saved `miuix` stay on Miuix.
- Unknown persisted values fall back to Material, system theme, and dynamic color on.
- Rollback is reverting this branch; no profile, native, or wire format is touched.

## Verification matrix

| Scope | Command / action | Expected |
|---|---|---|
| Build | `gradlew.bat :app:assembleDebug` | Success, no new warnings |
| Unit tests | `gradlew.bat :app:testDebugUnitTest` | All pass, including appearance defaults/persistence |
| Static checks | `gradlew.bat :app:lintDebug` | No new errors |
| Fresh install (`82c9e320`) | `pm clear`, launch | Initial pass: Miuix default (historical; current default is Material) |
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
- Initial-pass device result (historical; current defaults assert Material in `AppearanceSettingsTest`): device `82c9e320` (Android 11 / API 30): fresh install defaulted to Miuix with no appearance prefs; runtime switch Miuix ↔ MD3E preserves the current screen; UI style, theme mode, and dynamic-color preference persist across force-stop; MD3E dynamic color shows the unsupported fallback and uses the static TonalSpot scheme; system/light/dark themes and system bars render correctly; all MD3E pages, list/input/notice/delete dialogs, manager picker sheet, CPU menu, switches, tree expansion, and back navigation were exercised; Miuix pages, shared manager picker, About links, and light/dark themes showed no layout regression; a visual audit of MD3E and Miuix screenshots found no remaining defects after the banner and list-dialog adjustments.
- Native code was not touched. The host toolchain was rechecked: WSL Ubuntu provides `make`/`cc`/`c++`; 26 native host tests pass there. `tcp_zerocopy_route_test` cannot assemble on x86_64 because `src/core/route/tcp_zerocopy_route.cpp:47` uses ARM64 `yield` inline asm (an existing host-architecture limitation, not a missing toolchain). NDK `make -C src lint-tidy` passes with 0 findings, and the NDK native build is up to date.

## Refinement after device review (2026-12-17)

Motivation: the first MD3E pass was functional but visually flat on the Android 17 device; card containers sat too close to the page background and Advanced had only one section label. KernelSU, SukiSU, and BakaSU Material3E screens use large flexible settings headers, stronger tonal card separation, leading icons, and grouped section labels.

Scope and behavior:

- `Md3eComponents.kt`: use `surfaceBright` for grouped cards, stronger title hierarchy, a 24dp primary-tinted leading icon for list/switch/dropdown rows, contained selected-value text in dropdown rows, and `surfaceContainerHighest` for banners.
- `Md3eApp.kt` / `Md3eSettingsScreens.kt`: page background moves to `surfaceContainer`; main and Advanced top bars use matching container colors; Advanced gets a large flexible top bar and section labels for Testing, Configuration, Debugging, and Appearance; Appearance (including UI style, theme mode, dynamic color) moves directly above About; main controls receive consistent leading icons.
- `AdvancedUI.kt`: move the Miuix Appearance card above About as well, so the setting location is consistent across both front ends.
- `values*/strings.xml`: UI-style label becomes “Material”; add localized Testing, Configuration, and Debugging section labels.
- No data flow, persistence, navigation, profile, or attack behavior changes.

Verification:

- Re-run `assembleDebug`, full unit tests, and `lintDebug`; expect no new lint findings.
- Android 17 `00020159N000284`: capture main/Advanced/About in light and dark dynamic color, confirm theme placement above About, section labels, card contrast, icons, and large settings header.
- API 30 `82c9e320`: confirm Miuix ordering and MD3E fallback still render without regression.
- Visual review of the updated screenshots before finalizing.

Refinement results:

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`: success. `gradlew.bat :app:lintDebug`: only the same pre-existing `QueryAllPackagesPermission` manifest error and dependency/typo/unused-string warnings; no findings in the refined files.
- Android 17 `00020159N000284` (SDK 37, dynamic color on): verified the `surfaceContainer` page background against `surfaceBright` cards in light and dark dynamic palettes, the large flexible Advanced header, all four section labels, primary selected values, consistent leading icons, the “Material” style label, Appearance/theme directly above About, dynamic-color off/on changing the palette, and style/theme persistence across force-stop.
- API 30 `82c9e320`: verified Miuix Appearance above About, refined MD3E with static fallback colors, the disabled dynamic-color row and fallback copy, section labels, and the “Material” label; no regression on the existing Miuix screens.
- Final visual signoff on the refreshed Android 17 light/dark screenshots: no high- or medium-severity defects. The partially visible row beneath the large app bar is normal content scrolling, not a layout malfunction.

## Follow-up polish: cleaner Appearance rows and predictive back (2026-12-17)

Motivation: the Appearance card still had explanatory small print under UI style, theme, and dynamic color; the MD3E front end also only intercepted back with `BackHandler`, so the system predictive back gesture had no in-app progress feedback.

Affected files and behavior:

- `Md3eSettingsScreens.kt`, `AdvancedUI.kt`, `Md3eComponents.kt`: remove the summary lines under UI style, theme, and dynamic color in both front ends. Keep the titles, selected values, segmented controls, and switches. `Md3eSwitchRow` accepts an optional summary so rows without small print do not reserve blank space.
- `values*/strings.xml`: remove the four now-unused appearance summary strings from all five locales.
- `AndroidManifest.xml`: explicitly set `android:enableOnBackInvokedCallback="true"` on the application; the app already targets API 37.
- `Md3eApp.kt`: replace the subpage `BackHandler` with `PredictiveBackHandler`. While a back gesture is in progress, the current subpage scales, shifts toward the swipe edge, and fades slightly. Completing the gesture invokes the existing `handleAppBack` → `closeScreen` path; cancellation resets the transform. Main remains outside the handler so the system home gesture still applies. API 30 receives the normal back callback with zero progress.
- Miuix already uses its own predictive swipable navigation; its behavior is preserved. No persistence, profile, or attack changes.

Verification plan:

- Re-run `assembleDebug`, unit tests, and `lintDebug`; expect no new lint findings.
- Android 17 `00020159N000284`: confirm Appearance has no summary lines, capture a mid-gesture predictive-back screenshot on a subpage, confirm gesture completion returns to the previous page, short-gesture cancellation keeps the page, and normal back still works.
- API 30 `82c9e320`: confirm normal back navigation still works through `PredictiveBackHandler` fallback and no visual regression.

Follow-up results:

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`: success. `gradlew.bat :app:lintDebug`: only the same 7 pre-existing findings; no findings in changed files (`tools:targetApi="33"` silences the manifest's API-33 attribute warning, and `Md3eSwitchRow` keeps `modifier` as the first optional parameter).
- Android 17 `00020159N000284`: Appearance shows the UI style, theme, and dynamic color rows without summary text. The built APK manifest contains `enableOnBackInvokedCallback=true`. A full left-edge swipe on Advanced produced a captured mid-gesture frame with the page shifted and scaled (card x-range changed from `48..1211` to `91..1222`, with alpha blending), returned to Main on completion; a synthetic drag-out-and-return injection left the page unchanged (the cancellation path resets in `finally`); normal back also returned to Main.
- API 30 `82c9e320`: MD3E Appearance shows no summary text under the three rows; normal back from Advanced returned to Main through the `PredictiveBackHandler` fallback. Miuix uses the same summary-free component calls and its existing swipe navigation was left unchanged.
- Both usable devices received the rebuilt APK; the Pixel 10 Pro still reports SDK 29 and remains below `minSdk 30`.

## Predictive back reveals the previous page (2026-12-17)

> Historical implementation step; superseded by the NavDisplay-based transition below.

Motivation: the previous predictive-back pass transformed only the top MD3E page, so shrinking/translating it exposed only the `surfaceContainer` backdrop. BakaSU keeps covered navigation entries in a `NavDisplay` stack and animates the top entry over the lower entry. The MD3E front end needs the same visible parent-page preview during the gesture.

Affected files and behavior:

- `Md3eApp.kt`: extract the per-screen `when` mapping into `Md3eScreenContent`.
- While a predictive-back gesture is active (`backProgress > 0`) and no overlay is open, compose the immediate parent screen (`path.dropLast(1).lastOrNull()`) full-screen underneath `AnimatedContent`, with a Material scrim that fades out as progress approaches 1.
- Following BakaSU's default Scale transition, the top page stays opaque, scales down to 0.85 with its origin toward the opposite side (0.8 for left-edge swipes, 0.2 for right-edge swipes), adds a small 4% follow-finger shift toward the swipe edge, and clips with rounded corners that grow with progress. The parent page is therefore genuinely visible around the top page instead of showing the plain backdrop.
- Gesture completion still calls `handleAppBack` → `closeScreen`; cancellation hides the parent layer and resets progress. Overlays and Main keep their existing behavior. Miuix `NavDisplay` already retains the covered entry and is unchanged.
- No data flow, persistence, profile, or attack changes.

Verification plan:

- Re-run `assembleDebug`, unit tests, and `lintDebug`; expect no new lint findings.
- Android 17 `00020159N000284`: open a second-level page (`Main → Advanced → Parameters`), capture a mid-gesture frame, and confirm the Advanced page is visible beneath the scaled/translated Parameters page; repeat from Advanced to confirm Main is visible beneath it. Confirm commit returns one level and cancellation returns to the current page.
- API 30 `82c9e320`: confirm normal back still works without regression.

Results:

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`: success. `gradlew.bat :app:lintDebug`: only the same 7 pre-existing findings; no findings in changed files.
- Android 17 `00020159N000284`: opened `Parameters` above `Advanced` and captured a mid-swipe frame. The exposed left strip matches the `Advanced` parent pixels (background and `surfaceBright` cards dimmed by the scrim), while the `Parameters` page is scaled/translated with rounded corners. Releasing the gesture returned exactly one level to `Advanced` (not `Main`), and `Advanced` returned to `Main` on its own swipe.
- API 30 `82c9e320`: normal back fallback continues to use the existing `handleAppBack` path; the parent preview is driven by predictive progress, which is absent on API 30.
- The final APK is installed on both usable devices; the Pixel 10 Pro remains below `minSdk 30`.

## Unify MD3E predictive-back settling on NavDisplay (2026-12-17)

Motivation: the manual `PredictiveBackHandler` + parent underlay + `AnimatedContent` combination had two independent drivers. On release, `finally` reset `backProgress` to zero and `AnimatedContent` restarted its own pop transition, so the preview jumped instead of settling from the finger position. BakaSU avoids this by keeping the back stack in `NavDisplay` and driving gesture progress, commit, and cancel through one `NavTransition` (`predictivePop`). The Miuix front end in this app already uses that same runtime.

Affected files and behavior:

- `Md3eApp.kt`: replace the manual `PredictiveBackHandler`, parent underlay, and `AnimatedContent` with a `NavDisplay` back stack mirrored from `navigationPath`, using Material entry content and `onBack` → `handleAppBack` → `closeScreen`. Main keeps swipe dismissal disabled; subpages use the existing swipe direction.
- `Md3eNavTransition.kt`: an independently authored Material `NavTransition` for the shared Miuix navigation runtime. Push uses the existing slide/fade (`width / 3` incoming, `-width / 6` outgoing). Pop and `predictivePop` share one depth-driven transition: the top entry follows gesture/depth continuously from scale 1 to 0.85, pivots at 0.8 (left edge) or 0.2 (right edge), shifts up to 4% toward the swipe edge, and stays opaque during dragging. On commit, the same transition slides the outgoing entry from its release position to fully offscreen before NavDisplay removes it (a 30 fps review of the first pass caught the entry being removed while still visible at scale ~0.85); programmatic pops also slide out to the full width. NavDisplay's effects provide rounded corner clipping, Material backdrop, and a scrim over the covered parent while dragging.
- Because the same `NavDisplay` transition runs during drag, commit, programmatic pop, and cancellation, the covered parent is a real entry in the stack and the release animation starts at the current depth instead of restarting.
- `README.md` / `README_ZH.md`: add a BakaSU credit in the Credits/license section as the predictive-back interaction reference. No BakaSU GPL implementation is copied.
- Overlays, data flow, persistence, profile, and attack behavior are unchanged.

Verification plan:

- Re-run `assembleDebug`, unit tests, and `lintDebug`; expect no new lint findings.
- Android 17 `00020159N000284`: open `Parameters` above `Advanced`, capture mid-swipe and post-release frames; confirm the parent is visible during the drag and the release/commit continues from the gesture without restarting; verify cancellation and one-level pop; also verify forward navigation and top-bar back still animate normally.
- API 30 `82c9e320`: confirm normal back fallback still works through `NavDisplay`.
- Reinstall the final APK on both usable devices.

Results:

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`: success; `gradlew.bat :app:lintDebug`: only the same 7 pre-existing findings, no changed-scope findings. README.md / README_ZH.md Credits list BakaSU under a separate “Interaction and animation reference” heading, explicitly not “based on” and without copying GPL code.
- Android 17 `00020159N000284`: the NavDisplay build's 10 fps recording confirmed the outgoing `Parameters` page progressively scales/shifts with the dimmed `Advanced` entry underneath, release continues without snapback, and commit returns one level. A subsequent 30 fps inspection caught the outgoing entry being removed while still visible at the end of the 220 ms commit; `Md3eNavTransition.kt` was fixed so commit and programmatic pop slide the outgoing entry fully offscreen before removal. The final APK was reinstalled on A17; no further simulated UI input was sent to A17 after the incident below, so the final tail was verified on OnePlus via the same `NavDisplay` transition.
- API 30 `82c9e320`: final rebuilt APK installed; `Main → Advanced → Parameters` forward navigation, normal back, and gesture swipe-dismiss all work through `NavDisplay`. 30 fps recording of a gesture swipe with the final transition shows the outgoing page sliding right/scaling down, release continuing into the settle, only a narrow sliver remaining before removal, and no final-frame jump or blank flash.
- Verification incident: after the predictive-back check, a fixed-coordinate automation tap on the scrolled `Main` list landed inside the full-width Execute button. The native run used the Shizuku path, skipped the exploit because KernelSU already had root (`stages` all `not_start`, native exit code 0), and wrote only the debug log directory `20261217-032912` and run-state timestamp. Automated input was stopped immediately after read-only confirmation.

## Wider predictive slide and expressive component refresh (2026-12-17)

> Historical step: the full-width slide below was replaced by the BakaSU-style scale transition in the next section. The component refresh remains.

Motivation: the 0.85 scale / 4% shift predictive transition exposed too little of the parent page. SukiSU Nova uses the Miuix default full-width slide with a 25% opposing parallax and dimmed/corner-clipped lower entry. The front end also had older-looking controls: bare top-bar arrows, 16dp group cards, default menu corners, unrounded text fields, and a plain circular spinner.

Affected files and behavior:

- `Md3eNavTransition.kt`: pop/predictivePop now slides the top entry the full screen width with the drag, while the covered entry applies a 25% opposing parallax and 0.9→1 alpha, matching the SukiSU Nova interaction. The release/commit branch continues from the finger position to fully offscreen before removal; scrim and 28dp corner clipping remain. Push keeps its slide/fade.
- `Md3eComponents.kt`: filled-tonal top-bar back button; group cards use the 28dp `extraLarge` shape; switches use expressive thumb icons/colors; dropdown menus use large rounded corners and `surfaceContainerHigh`; text fields use 16dp large shape; clickable chevron/dropdown rows gain the SukiSU-style spring press scale and haptic tick; chevrons use rounded `ChevronRight`; remove the old plain `TopAppBar` helper.
- `Md3eSettingsScreens.kt`: every MD3E subpage uses `LargeFlexibleTopAppBar` with the shared filled back button (Advanced/About behavior already existed and is now consistent).
- `Md3eApp.kt`: running state uses the Material 3 Expressive `LoadingIndicator`; dialog text field uses the updated rounded shape.
- `README.md` / `README_ZH.md`: add SukiSU Ultra / Nova to the separate interaction/animation reference list.
- No data flow, persistence, profile, or attack changes.

Verification plan:

- Run `assembleDebug`, unit tests, and `lintDebug`; expect no new findings.
- Android 17 `00020159N000284`: verify a wider predictive drag shows substantially more of the parent page, release settles continuously, and component refresh renders correctly. Use hierarchy-validated targets only; do not tap Execute.
- API 30 `82c9e320`: confirm navigation/back and refreshed components render without regression.
- Reinstall the final APK on both usable devices.

Results:

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`: success; `gradlew.bat :app:lintDebug`: only the same 7 pre-existing findings, no changed-scope findings.
- Android 17 `00020159N000284`: 30 fps recording of `Parameters → Advanced` with the new transition shows the parent `Advanced` page across roughly 82–86% of the screen during the drag; release continues smoothly, leaving ~3% then ~1% before the outgoing entry disappears, with no restart, jump, or blank flash. Visual review of Main/Advanced/Parameters confirmed refreshed cards, filled tonal back buttons, large top bars, and switches are cohesive with no high/medium defects.
- API 30 `82c9e320`: latest APK installed; hierarchy-validated navigation opened `Advanced` and `Parameters` and refreshed components render without regression. The 30fps `wide2` swipeDismiss recording on API 30 showed a direct switch to `Advanced` without intermediate settle frames (`WideSettleReviewer`); API 30 has no system predictive back, so smooth-commit conclusions apply only to the Android 17 predictive gesture recording.
- `README.md` / `README_ZH.md`: SukiSU Ultra / Nova added under the separate interaction/animation reference list (behavior reference only; no GPL implementation copied).
- No new incident: all A17 navigation used hierarchy-validated targets that excluded the Execute button.

## BakaSU-style scale predictive back with decelerating easing (2026-12-17)

Motivation: the user rejected the full-page slide as too much like a plain page flip and asked for the BakaSU default scale animation with an elegant fast-then-slow curved motion.

Affected files and behavior:

- `Md3eNavTransition.kt`: while the predictive gesture is active, the top page stays in place horizontally and scales from 1 down to 0.85 around pivot `0.8` for a left-edge swipe or `0.2` for a right-edge swipe, with pivot Y following the touch height clamped to 10–90%. Scale progress uses `LinearOutSlowInEasing` so it moves quickly at first and decelerates toward the end.
- On commit the same transition continues from the release scale to 0.85 while sliding the outgoing entry fully offscreen before NavDisplay removes it; commit and programmatic pop use a 300 ms `CubicBezierEasing(0.2, 0, 0, 1)` decelerating curve, and cancellation uses the existing spring. During the drag no horizontal translation is applied; the covered parent stays still and is dimmed by the NavDisplay scrim and rounded corner clip.
- Push navigation is unchanged. Component modernization from the previous section remains.
- No data flow, persistence, profile, or attack changes.

Verification plan:

- Run `assembleDebug`, unit tests, and `lintDebug`; expect no new findings.
- Android 17 `00020159N000284`: record `Parameters → Advanced` at 30 fps; confirm the top page scales around the pivot rather than sliding, the parent is visible around the scaled card, the shrink is fast-then-slow, release settles smoothly without a final-frame jump, and commit returns one level. Navigate only through hierarchy-validated targets that exclude Execute.
- API 30 `82c9e320`: install the final APK and verify normal navigation/back only; do not claim smooth interactive predictive settling on this API.

Results:

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`: success; `gradlew.bat :app:lintDebug`: only the same 7 pre-existing findings, no changed-scope findings.
- Android 17 `00020159N000284`: 30 fps frame review of `Parameters → Advanced` confirms the page scales around a right-biased pivot without horizontal sliding, the `Advanced` parent is revealed around the card, the shrink is visibly faster initially and slows toward the end, and the 300 ms release continues from the current scale with no reset/snap; only a narrow strip remains before a natural removal. Independent visual review found no glitches. The refreshed component screenshots (Main/Advanced/Parameters) also passed with no high/medium defects.
- API 30 `82c9e320`: final APK installed and Main launches normally; per the earlier `wide2` observation, API 30 is not claimed as a system-predictive smooth-settle verification.
- `README.md` / `README_ZH.md` retain BakaSU and SukiSU Ultra / Nova under the separate interaction/animation reference list. No new A17 incident occurred; all navigation used hierarchy-validated targets excluding Execute.

## Material becomes the default UI style (2026-12-17)

- `UiStyle.fromPreference`, `AppearanceSettings.uiStyle`, and `LSPrivilegeUiState.uiStyle` now default to `MATERIAL_EXPRESSIVE`; existing installs that explicitly stored `miuix` keep Miuix.
- `AppearanceSettingsTest` now asserts Material, system theme, and dynamic color on fresh defaults and unknown-value fallback.
- This supersedes the earlier “Miuix remains default” plan statements. Both usable devices keep their persisted Material selection after upgrade.

## MD3E visual hierarchy and component refinement (2026-12-17)

Motivation: a full audit of the current MD3E screens found the home top bar repeating the kernel release already shown in Device info, long kernel values sharing a single-line subtitle, divider-based settings slabs with nearly uniform large radii, loose section-heading spacing, multiline row controls centered beside long descriptions, a barely legible disabled dynamic-color switch, misaligned Device info/control text columns, a misleading “saved configs” heading above the built-in row, an oversized About hero, weak About link hierarchy, and overly repetitive standalone nav cards in Parameters.

Affected files and behavior:

- `Md3eTheme.kt`: add a shared full/pill shape token and fixed terminal log color tokens (the shared log line palette needs a dark terminal surface in both themes).
- `Md3eComponents.kt`: introduce `Md3eSection` (title + 8dp group gap) and an Expressive segmented group (`Md3eGroup` emits connected item surfaces with 20dp outer / 8dp inner corners and 2dp tonal gaps; dividers are removed). Rows use emphasized titles, `bodyMedium` summaries with 22sp line height, top-aligned leading/trailing controls for multiline rows, unified 12dp icon/text spacing, readable disabled switch colors without double opacity, and a quieter no-bounce press spring without haptics. Group shape reduces from 28dp to 20dp; banners use 12dp; fields use 12dp. Remove `Md3eGroupDivider`.
- `Md3eApp.kt`: remove the duplicate home top-bar kernel subtitle; keep the full kernel release in the selectable, wrapping Device info row (monospace secondary value) and align it with the control rows. Post-process card uses 28dp; the log panel uses the shared terminal tokens; list-dialog title uses emphasized type; manager icon clipping uses the shape token.
- `Md3eSettingsScreens.kt`: wrap section headings with `Md3eSection` (Advanced, LoadConfig saved configs, Builtin templates/kernels, About); move “saved configs” heading below the built-in group; merge Parameters navigation rows into one grouped list; tighten the About hero and link hierarchy; use the shared button/row/shape styles consistently across profile, override, about, and dialog surfaces. No strings, state, actions, navigation, persistence, or feature logic change.
- Miuix files, `src/core/**`, `tools/**`, `profile-core/**`, `kernelsnitch/**`, and `LegacyProfileConverter.kt` remain untouched.

Explicit preservation: out of scope are all data flows, persistence, profile parsing/override logic, navigation stack semantics, predictive-back transition geometry, Miuix visuals/interaction, strings, and native code.

Verification plan:

- Run `gradlew.bat :app:assembleDebug :app:testDebugUnitTest` and `:app:lintDebug`; expect no new findings beyond the known baseline.
- API 30 `82c9e320`: capture Main, Advanced, Appearance, Parameters, LoadConfig, About in dark and light; verify duplicate kernel removed, long kernel wraps fully and remains selectable, segmented group shapes/gaps read as one connected list, section association is tighter, disabled dynamic-color switch is readable, and no clipping/overlap at font scale 1.3 or landscape; check Miuix still renders unchanged after a hot switch (no code touched).
- If Android 17 `00020159N000284` is connected, repeat the key screens and a hierarchy-validated predictive-back gesture; never use fixed Execute-area taps.
- Independent visual review of final screenshots; report checks and any caveats.

Results:

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`: success. `gradlew.bat :app:lintDebug`: only the same 7 pre-existing findings; no changed-scope findings.
- API 30 `82c9e320` (dark and light, static fallback palette): home shows one kernel entry only in Device info (the top-bar subtitle is gone); the value is selectable and has no single-line cap. Connected 20/8dp groups with 2dp gaps replace divider slabs; Parameters merges its nav rows into one group; LoadConfig places the built-in row before “saved configs”; About has a compact hero and softer link summaries; section headings sit 8dp above their groups; multiline row controls align to the title; the disabled dynamic-color switch keeps readable contrast.
- Independent visual review reported no high/medium defects; a follow-up review of home/About/font-scale/landscape captures also reported no high/medium defects. The disabled switch checkmark remained slightly faint and was strengthened after review.
- Font scale 1.3 and landscape captures showed no clipping or overlap; device font scale, rotation, and theme mode were restored afterwards (`theme_mode=system`, `ui_style=material_expressive`). The final APK was installed on `82c9e320` and Main was left in the foreground.
- Android 17 `00020159N000284` was disconnected during this iteration, so API 31+ dynamic-color and predictive-back re-checks were not repeated. No Miuix source files were touched.
- Additional branch coverage on API 30: Builtin, ProfileOverride (top and bottom), AdvancedOverride, the manager bottom sheet, and final dark/light Appearance captures were opened through hierarchy-validated targets. Visual review found no high/medium defects and confirmed the disabled dynamic-color switch is distinguishable but reads inactive.
- Repository gates for the native scope (no native source was changed): WSL Ubuntu built all host tests except `tcp_zerocopy_route_test`; the 25 available tests pass. `tcp_zerocopy_route_test` still cannot compile on x86_64 because `core/route/tcp_zerocopy_route.cpp:47` uses the ARM `yield` instruction. `make -C src lsprivilege` reports the native binary up to date; `make -C src NDK_ROOT=.../ndk/28.2.13676358 lint-tidy` exits 0 with no findings.

## MD3E-owned forward navigation motion (2026-12-17)

Motivation: opening a secondary MD3E page still felt slightly uneven. BakaSU's default Scale animation uses `NavTransitions.MiuixDefault` for push; SukiSU Nova also uses the Miuix default for push and defers heavy list bodies with `rememberContentReady`. MD3E should not depend on Miuix visual motion, so the push is now local.

Affected files and behavior:

- `Md3eNavTransition.kt`: implement the push locally instead of calling `NavTransitions.MiuixDefault`, keeping only the NavDisplay runtime. The local push uses a full-width incoming slide, 25% covered-page parallax, slight covered-page alpha, and a dedicated `Md3ePushMotion` with the Material 3 enter-screen spec: 400 ms emphasized-decelerate (`CubicBezierEasing(0.05, 0.7, 0.1, 1)`). Keep the existing `Md3ePopTransition` scale/predictive-back implementation, scrim, and effects unchanged.
- `Md3eComponents.kt`: remove the generic `animateContentSize()` from all groups so the first layout of the incoming page does not schedule extra size animations; list rows keep their direct 2dp gaps and shape transitions.
- `LSPrivilegeNavigation.kt` and `LSPrivilegeNavHost.kt`: `LSPrivilegeUiState.navigation` is the typed screen stack; `LSPrivilegeNavigationActions` runs each navigation action and then synchronizes the back stack from the resulting state, removing one composition/effect hop without duplicating parent-path literals. One shared `LSPrivilegeNavHost` owns the entry list and back flow for both shells. Deferred secondary-page bodies with `rememberContentReady` were prototyped and rejected: frame inspection showed the page body visibly blank during the slide, followed by a second content fade. The shipping implementation keeps content visible throughout the slide, matching BakaSU's lighter entries.
- `LSPrivilegeViewModel.kt`: asynchronous profile/debug refreshes use `MutableStateFlow.update` directly; StateFlow already coalesces equal values. The redundant `updateStateIfChanged` helper was removed in the maintainability remediation.
- No navigation semantics, persistence, strings, Miuix visual components, or native changes.

Explicit preservation: predictive-back scale geometry, pop/commit settling, and Miuix navigation remain untouched.

Verification plan:

- `gradlew.bat :app:assembleDebug :app:testDebugUnitTest` and `:app:lintDebug` (same baseline findings expected).
- Record and inspect a hierarchy-validated `Main → Advanced → Parameters` forward navigation on Android 17 (and normal navigation on API 30); confirm smooth full-width slide/parallax, content visible throughout, and no new Execute tap.
- Reinstall the final APK on both devices and leave Main in the foreground.

Results:

- `gradlew.bat :app:assembleRelease :app:testDebugUnitTest`: success; `:app:lintDebug`: same 7 pre-existing findings, no changed-scope findings.
- Debug-build frame stats for the same tap showed several janky frames and 95th/99th percentiles up to 150 ms. Release (R8-optimized) runs on Android 17 varied between 1 janky frame (1.28%, 50th 9 ms / 90th 12 ms / 95th 14 ms / 99th 25 ms) and 3 janky frames (3.95%, 99th 101 ms). A release `Advanced → About` comparison measured 3 janky frames with 99th 65 ms, so the equality guard helps avoid redundant async refreshes but does not remove the first-composition tail entirely. The recording shows a continuous full-width slide with the incoming content visible and no blank body, jump, stall, or white flash. The 400 ms emphasized-decelerate push was judged smoother than the earlier 300 ms slide. Recording is variable-rate, so sub-frame smoothness is not claimed.
- API 30 `82c9e320`: the release APK opened Advanced and returned normally; the same platform-independent NavDisplay transition is used.
- Final release APK `versionCode=701` is installed on both devices (`lastUpdateTime` 2026-12-17 12:58); both are left in Main, Material/system theme, with existing settings preserved. Predictive-back geometry, pop settling, scrim, and effects were not changed.

## Post-process bottom sheet and card palette (2026-12-17)

**Motivation and scope (M-level):** the MD3E post-process countdown/confirm actions used centered `AlertDialog`s unlike the requested bottom-sheet interaction, and the `tertiaryContainer` card clashed with its `primary` filled button. Affected files: `ui/Md3eConfirmDialogs.kt` and `ui/Md3eMainScreen.kt`; no state, actions, strings, navigation, persistence, or native code changes.

- **Behavior difference:** `Md3ePostProcessCountdownDialog` and `Md3ePostProcessConfirmDialog` now share `Md3ePostProcessSheet`: a `ModalBottomSheet` with drag handle, `extraLarge` shape, `surfaceContainerHigh`, title/body, cancel text button, and filled confirm button. Dismiss/confirm callbacks, labels, and countdown updates are unchanged. `Md3eOverwriteDialog` remains an `AlertDialog`.
- `Md3ePostProcessCard` uses `primaryContainer` / `onPrimaryContainer` instead of `tertiaryContainer`, so its filled primary button and surface share the same color family.
- **Verification plan:** run `gradlew.bat :app:testDebugUnitTest :app:assembleDebug` and `:app:lintDebug`; post-process dialogs require an exploit run to trigger and are not opened on a device. Result: tests/build succeed; lint keeps the 7 pre-existing baseline findings with no changed-scope findings.

## Bottom dialog sheets for generic dialogs (2026-12-17)

**Motivation and scope (M-level):** Miuix presents its `OverlayDialog`-based parse/input/notice/list, overwrite, profile-delete, and post-process dialogs as phone bottom dialogs. MD3E still used centered `AlertDialog`/`Dialog` shells for most of them. Affected files: `ui/Md3eComponents.kt`, `ui/Md3eGenericDialogs.kt`, `ui/Md3eConfirmDialogs.kt`, `ui/Md3eParametersScreens.kt`. No state, actions, strings, navigation, persistence, or native changes.

- **Behavior difference:** `Md3eDialogSheet` (shared `ModalBottomSheet` with drag handle, `extraLarge` shape, `surfaceContainerHigh`, title, IME padding) replaces `Md3eAlertDialog` and the custom list `Dialog`. It is used by generic LIST/INPUT/CONFIRM/NOTICE dialogs (including OTA URL and local-image parsing), overwrite confirmation, profile-delete confirmation, and post-process countdown/confirm. `Md3eSheetButtons` standardizes cancel + filled confirm; NOTICE keeps the optional guide action and dismiss; profile delete keeps its destructive text action. Execution log and manager picker already used bottom sheets.
- **Verification:** `gradlew.bat :app:testDebugUnitTest :app:assembleRelease` succeeds; `:app:lintDebug` retains the 7 pre-existing baseline findings with no changed-scope findings. A17 release smoke opened LoadConfig -> `解析完整包链接` and confirmed the bottom sheet shows title `完整包链接`, input hint, cancel, and `开始解析`. Release `versionCode=702` is installed on both devices; post-process, overwrite, and profile-delete sheets require triggering exploit/write/delete flows and were not opened on device.
