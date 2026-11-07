# PROJECT_STATE — PatronCalc Android

Developer: Marco Polo · Publisher: PatronhubDevs IT Services · https://patronhubdevs.com
Source of port: github.com/j3fcruz/PatronCalc (desktop v1.4.2) · App version: 1.0.0 · applicationId com.patronhubdevs.patroncalc

## Done
- Gradle project (AGP 8.10.1, Kotlin 2.1.21, Compose BOM 2025.05.01, Gradle 8.11.1 wrapper, compile/target SDK 36, minSdk 26)
- engine/: CalcEngine (BigDecimal, restricted parser) + Programmer (masked Long, 8/16/32/64-bit)
- data/SettingsStore, ui/CalcViewModel (full state-machine port), Compose UI, About with branding
- Hex-C/Clear key conflict from desktop fixed (Clear = "CLR")
- CI workflow, README, release-signing template, MIT LICENSE

## Verified (in sandbox, last run on packaged zip)
- 49/49 JUnit tests pass (engine + programmer compiled with kotlinc 2.1.21, JUnit 4.13.2)
- All XML resources well-formed; gradlew executable; wrapper jar contains GradleWrapperMain
- UI/ViewModel/SettingsStore: parse-clean only (kotlinc without SDK)

## Build log (user's machine)
- SDK installed (API 36, build-tools 35.0.0). First compile found JVM signature clashes in CalcViewModel (setTheme/setStartupMode/setKeepScreenOn vs property setters). Fixed by renaming to updateTheme/updateStartupMode/updateKeepScreenOn. Re-run build to find any next error.
- Build reached lintDebug: compile OK, unit tests + assembleDebug ran. Lint failed on PropertyEscape in machine-local local.properties (written unescaped by my setup script). Lint analysis is cached and does not track that file, so fixing/deleting it did not clear the error. Fix: lint { disable += "PropertyEscape" } in app/build.gradle.kts; user should run `gradlew clean lintDebug` once.

## NOT verified
- Gradle sync / assembleDebug / lint: no Android SDK or Google Maven reachable from sandbox
- Compose UI behaviour on device; version pins are from my knowledge, not checked against latest releases

## Phase 2 — release readiness (in progress)
- Added: monochrome themed icon, scripts/make-keystore.ps1, docs/PLAY_LISTING.md, docs/PRIVACY.md, README release section
- User confirmed: debug build installs and works; unit tests + assembleDebug + lintDebug pass on their machine
- Not yet run: bundleRelease (needs keystore), icon rendering check on Android 13+ themed icons

## Phase 3 — Engineering mode (v1.1.0, versionCode 2)
- Added engine/Engineering.kt (13 unit categories, engineering notation, 15 CODATA 2022 constants) + EngineeringTest
- ViewModel/UI: 4th mode "Engineering" (Convert / Constants tabs), persisted category+units, hardware-key support
- Constants insert into the Scientific expression (mode switches automatically)
- Verified in sandbox: 62/62 JVM tests (CalcEngine, Programmer, Engineering); UI files parse-clean
- NOT yet verified: Gradle compile of the new Compose code, on-device behaviour (user must run assembleDebug)
- Ideas not built: formula solvers (Ohm/power, beam), custom units, SI-prefix chips, material properties table

- Header fix (from device screenshot): settings/theme buttons were clipped off-screen. Now Mode, History, and a three-dot menu (theme toggle, Settings & About); title ellipsizes first. Files: ui/CalcApp.kt, ui/Components.kt (DotsButton)
- Observed on device: long converter results are ellipsized (e.g. 2.20462262184877580722…); candidate fix = show ~15 significant digits, keep full precision for COPY

## Phase 4 — Home-screen widget (v1.2.0, versionCode 3)
- Added engine/StandardCalculator.kt (pure key-press state machine) + StandardCalculatorTest; widget/ (provider, state, generated key tables); res/layout/widget_calculator.xml (generated), drawables, xml + xml-v31 provider info, manifest receiver
- Bug found by test and fixed in BOTH widget class and CalcViewModel: ± on empty display then a digit lost the minus sign (inherited from desktop)
- Verified in sandbox: 79/79 JVM tests; all XML well-formed; every R.id/R.drawable referenced exists; Kotlin parse-clean
- NOT verified: Gradle build, widget rendering/behaviour on a real launcher (autosize, resize, press latency)
- Tech debt: CalcViewModel still has its own copy of the key logic; could delegate to StandardCalculator (would remove duplication)
- Known limits: widget is dark-only; no history sync with app

- Menu polish: three-dot menu now = Light/Dark theme | divider | Settings | About. Settings dialog (appearance, startup mode, keep screen on) and a separate About dialog (logo, version + versionCode, developer, publisher, website link, MIT, offline/privacy note, Apache-2.0 credit). File: ui/CalcApp.kt

## Phase 5 — Themes (v1.3.0, versionCode 4)
- Added ui/Themes.kt (registry, resolve, Material You mapping), 9 palettes in ui/Palette.kt (+ onAccent, dark flag), ThemePickerDialog (live preview cards), subtle accent gradient on display
- Menu: Theme | divider | Settings | About. Settings has a Theme row that opens the picker. Header toggleTheme removed.
- Saved ids unchanged ("dark","light" still valid); new ids: system, dynamic, amoled, ocean, forest, sunset, aurora, rose, sand
- Verified: contrast script (all palettes pass except Midnight "=" label 4.21:1 on bold 20sp = large-text OK); parse-clean; no leftover old theme refs
- NOT verified: Gradle build; Material You on a real Android 12+ device; visual look of each theme
- Known: widget is dark only (RemoteViews drawables are static) -> candidate: per-theme widget drawables

## Phase 6 — Widget modes (v1.4.0, versionCode 5)
- Widget now has STD / PRG / ENG chips; one generated layout per mode (scripts/gen_widget_layouts.py -> res/layout/widget_calculator{,_prog,_eng}.xml + widget/WidgetKeys.kt)
- New pure classes + tests: engine/ProgrammerCalculator.kt, engine/EngineeringConverter.kt (BASE/BITS/CAT/FROM/TO/SWAP cycle keys for small surfaces)
- WidgetState persists all three modes with validation; provider renders per mode
- Verified in sandbox: 99/99 JVM tests; every R.id bound per layout exists in that layout (a missing id would crash RemoteViews); only RemoteViews-allowed classes (a bare <View> spacer was removed); XML well-formed; parse-clean
- Found by compiler: public var + same-named setter fun = JVM clash (happened twice; renamed to changeBase/changeBits)
- NOT verified: Gradle build; real-launcher rendering at small sizes (Programmer has 6 key rows + 4 value lines; may need a taller widget)
- (Tech debt below was resolved in Phase 7)

## Phase 7 — De-duplication refactor (v1.4.1, versionCode 6)
- CalcViewModel (454 -> 278 lines) now delegates all key logic to StandardCalculator / ProgrammerCalculator / EngineeringConverter; Compose observes the plain objects through a `rev` counter bumped by every mutating function. Public API unchanged (script-checked: every vm.* member used by the UI still exists; no JVM accessor clashes)
- Engine classes gained: StandardCalculator.fail/currentValue (public), ProgrammerCalculator "(" ")" message, EngineeringConverter.selectFrom/selectTo. 102/102 JVM tests
- Intentional behaviour tweaks: Programmer mode keeps its own detail line; recalling a history result while in Programmer/Engineering switches to Standard (previously nothing visibly happened)
- NOT verified: Gradle build and on-device behaviour of the refactored VM (key presses must still update the display; history must still record on "="; mode switching). VM is Android-bound so it has no JVM test; all logic it calls is covered
- A backup of the previous VM is NOT shipped; use git history if you track the project

## Phase 8 — Release preparation
- Added docs/store/feature-graphic-1024x500.png (rendered and visually checked; first render clipped text, fixed with measured wrapping) and docs/store/icon-512.png
- Added .github/workflows/release.yml (manual, signed AAB from repo secrets) and docs/RELEASE.md (build, test, listing, declarations, rollout checklist)
- Audited release-build risks (no reflection; ViewModel/receiver/resources are kept by consumer rules, manifest and R references). Still unverified until a release build is installed
- Still needs the owner: real screenshots, privacy-policy URL + support email, keystore creation, device test, Play account steps

## Phase 9 — Engineering formula solver (v1.5.0, versionCode 7)
- engine/Formulas.kt (25 formulas, each rearranged for every variable, BigDecimal; local cbrt; sqrt exposed from CalcEngine), engine/FormulaSession.kt (state machine + result/headline/subline), Engineering.formulaCategories + Engineering.quantity() (16 formula-only unit categories: Voltage, Current, Resistance, Capacitance, Inductance, Time, Acceleration, Angular speed, Density, Stiffness, Second moment of area, Amount, Temperature difference, Specific heat, Volume flow, Dynamic viscosity). Converter categories unchanged
- ViewModel: formula* accessors/actions; display/detail/flag show the solved result while on the FORMULAS tab; selected formula persisted (SavedState.formulaId); hardware keys route to the active tab
- UI: Engineering tabs CONVERT | FORMULAS | CONSTANTS; group chips, formula picker, equation card, variable rows (solve-for circle, per-variable unit picker), keypad
- Verified in sandbox: 121/121 JVM tests incl. a round-trip property test over all 25 formulas x every variable (catches algebra errors), known-value checks (Ohm, parallel R, divider, Xc, beam, Reynolds, ideal gas...), session tests (units, errors, exponent entry, °C via kelvin). docs/FORMULAS.md generated from source
- NOT verified: Gradle build; the FORMULAS screen on a device (row layout width at 360dp, scrolling with keypad, dropdowns)
- Not in widget (needs pickers); candidates next: more formulas (pipe pressure drop, AC impedance, gear ratios), save/recall of formula inputs, share result

## Phase 10 — Pre-build static audit (no feature change)
- Why: everything since v1.0 (Engineering, widget modes, themes, formulas, VM refactor) has never been through a real Gradle compile. Google Maven is unreachable from the sandbox, so a static audit was run instead
- Import audit (script over every Kotlin source, ~85 Compose/foundation/material3/runtime symbols): no missing imports; two genuinely unused imports removed
- Lint-error risk found and fixed: Themes.resolve guarded Material You with a property (`dynamicSupported`); lint NewApi only trusts a literal Build.VERSION.SDK_INT check, and NewApi is an ERROR (would fail lintDebug). Now a literal check
- Checked: no duplicate view ids per widget layout; every bound id exists per layout; only RemoteViews-allowed classes; no API>26 calls in Kotlin; PendingIntents immutable; super calls present
- 121/121 JVM tests; all sources parse-clean; all XML well-formed
- If the first build still fails, the most likely spots are (1) Compose API signature mismatches in ui/CalcApp.kt (e.g. DropdownMenu/AlertDialog params), (2) lint warnings-as-errors you may have enabled, (3) R8 on release. Paste the first `e:` / `Error:` block

## Phase 11 — Converter categories (v1.6.0, versionCode 8)
- Trigger: user screenshot of a category list (Windows-style unit converter); asked to adapt the important ones incl. Computer Data Rate / Storage
- Converter 13 -> 37 categories, appended (indices 0-12 unchanged so saved selections stay valid): Data storage (SI + binary), Data rate, Time, Voltage, Current, Resistance, Capacitance, Inductance, Charge, Conductance, Resistivity, Electric field, Magnetic flux density / field strength / flux, Acceleration, Angular speed, Angular acceleration, Density, Volume flow, Mass flow, Dynamic viscosity, Fuel consumption (L/100 km handled as a reciprocal unit), Illuminance
- Deliberately skipped: Currency (needs live data; app is offline), Roman numerals/Base (Programmer mode covers), niche radiation categories
- Formula-only quantities trimmed to Stiffness, Second moment of area, Amount, Temperature difference, Specific heat; formulas now draw Voltage/Current/etc. from the converter list (a test forbids duplicates)
- App UI: chip row replaced by a grouped dropdown (CategoryPicker, selected item checked). Widget: ◀ / label / ▶ category row + FROM/SWAP/TO row (generator updated, layouts + WidgetKeys regenerated, new keys CATPREV/CATLABEL)
- Verified: 131/131 JVM tests (new: data storage decimal vs binary, data rate, time, electrical, motion/flow, fuel incl. zero error, category stability/grouping invariants, CATPREV wrap); widget id/duplicate/class checks; import audit; parse-clean
- NOT verified: Gradle build; dropdown height/scroll with 37 items on device; widget ENG layout now has 6 rows (taller widget recommended)

## Next pending
1. Run `./gradlew testDebugUnitTest assembleDebug` and smoke-test Engineering mode on device (all 13 categories, EXP key, swap, constants → Scientific)
2. Smoke-test on device/emulator: all 3 modes, history recall, theme, back gesture, landscape scroll
3. Run make-keystore.ps1 then bundleRelease; host PRIVACY.md and add its URL + support email; make feature graphic + screenshots; upload to Play internal testing
