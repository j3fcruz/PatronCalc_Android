# PatronCalc for Android

Standard, Scientific, Programmer and Engineering calculator. Native Android port (Kotlin, Jetpack Compose, Gradle) of the
[PatronCalc desktop app](https://github.com/j3fcruz/PatronCalc) v1.4.2.

- **Developer:** Marco Polo
- **Publisher:** PatronhubDevs IT Services — https://patronhubdevs.com
- **License:** MIT (see `LICENSE`)
- `applicationId`: `com.patronhubdevs.patroncalc` · minSdk 26 · targetSdk/compileSdk 36

## Engineering formulas (v1.5.0)
Engineering → **FORMULAS**: 25 equations in Electrical, Mechanical and Fluids & Thermal (Ohm's law, power, resistors in
series/parallel, voltage divider, RC, capacitor energy, reactance, F = ma, stress, torque, rotational power, kinetic
energy, Hooke's law, beam deflection, bending stress, rectangle inertia, hydrostatic pressure, ideal gas, Q = mcΔT, flow
rate, Reynolds number). Pick a formula, tap the circle beside the variable you want to **solve for**, tap the other rows and
type their values, choosing a unit for each (mA, kΩ, MPa, in, psi, °C ...). The answer appears in the display in your chosen
unit with its engineering notation. Every equation is rearranged for every variable and a round-trip test proves all 25
(`FormulasTest`). Full list: `docs/FORMULAS.md` (generated). Add a formula by adding one `f(...)` entry in
`engine/Formulas.kt` with its rearrangements; the round-trip test will check it automatically.

## Engineering mode (v1.1.0, converter expanded in v1.6.0)
- **Unit converter:** 37 categories in six groups, chosen from a grouped dropdown (selected one is checked):
  - *General:* length, area, volume, mass, time, speed, acceleration, angle, angular speed, angular acceleration, frequency
  - *Mechanics & energy:* force, torque, pressure, energy, power, density, volume flow, mass flow, dynamic viscosity,
    fuel consumption (km/L, L/100 km, mpg US/UK)
  - *Electrical & magnetic:* voltage, current, resistance, conductance, capacitance, inductance, charge (incl. Ah/mAh),
    resistivity, electric field, magnetic flux density / field strength / flux
  - *Light:* illuminance. *Thermal:* temperature (via kelvin, rejects below absolute zero)
  - *Computing:* **data storage** (bit, B, kB…PB decimal and KiB…PiB binary) and **data rate** (bit/s…Tbit/s, B/s…GiB/s),
    so "100 Mbit/s = 12.5 MB/s" and "1 TB drive = 931.3 GiB" work out of the box
  BigDecimal, 28 digits. Currency is intentionally absent: it needs live rates and this app is fully offline.
- **Adding a category:** append it to the end of `Engineering.categories` (never insert: the chosen category is saved by
  index), add its name to `categoryGroups`; `EngineeringTest` checks stability, base units and grouping.
- **Engineering notation:** every result also shows mantissa × 10^(multiple of 3), e.g. `470 × 10⁻⁶`.
- **Constants:** CODATA 2022 values (SI-defining constants exact); tap one to insert it into the Scientific expression.
  Verify against NIST for safety-critical work.
- Engine: `engine/Engineering.kt` (pure Kotlin, covered by `EngineeringTest`, including a round-trip test over every unit
  pair of every category).

## Themes (v1.3.0)
Menu (⋮) → **Theme**, or Settings → Theme. Eleven options, each shown as a live preview card:
System default, Material You (dynamic colour, Android 12+), Midnight, AMOLED Black, Ocean, Forest, Sunset, Aurora,
Light, Rosé, Sand. Every palette was checked against WCAG contrast (text and secondary text ≥ 4.5:1 on all surfaces).
Palettes live in `ui/Palette.kt`; the registry and Material You mapping are in `ui/Themes.kt`. To add a theme, add a
`Palette` and one `ThemeSpec` line. Existing installs keep their saved choice (`dark` = Midnight, `light` = Light).
The home-screen widget stays dark for now.

## Home-screen widget (v1.2.0, modes added in v1.4.0)
Long-press the home screen, choose **Widgets → PatronCalc**. Tap the **STD / PRG / ENG** chips in the display to switch
mode; the keypad is rebuilt for each mode and stretches to fill whatever size you resize the widget to
(default 4×5 cells; Programmer and Engineering are more comfortable a little taller).

- **STD:** all Standard keys plus a **SCI** toggle for the scientific keys (sin, cos, tan, log, ln, π, e, x², xʸ, n!,
  1/x, DEG/RAD).
- **PRG:** hex digits A–F, AND/OR/XOR/NOT, shifts, + − × ÷ %, ±, 00. The **base** key cycles HEX → DEC → OCT → BIN and
  the **bits** key cycles 8 → 16 → 32 → 64. All four bases are shown live under the entry.
- **ENG:** unit converter with the keypad and EXP key. A widget has no drop-downs, so ◀ / ▶ step through the 37
  categories, the **from** and **to** keys each cycle to the next unit on every tap, and ⇄ swaps the units. The result and its engineering
  notation are shown under the entry.
- Tap the display to open the app. Dark theme only; widget state is independent of the app (no shared history).
- Implemented with `RemoteViews` (no new dependencies); widgets cannot host Compose. Key logic lives in the pure-Kotlin,
  unit-tested `StandardCalculator`, `ProgrammerCalculator` and `EngineeringConverter`. The three layouts and
  `WidgetKeys.kt` are generated by `scripts/gen_widget_layouts.py`: edit the key tables there and re-run it.
- Launchers cap widgets to the home-screen grid; "full display" means resize it to the whole grid.

## Build

Requires JDK 17 and the Android SDK (Android Studio Ladybug or newer, or `ANDROID_HOME` set).

```bash
./gradlew testDebugUnitTest      # engine + programmer unit tests (pure JVM)
./gradlew assembleDebug          # app/build/outputs/apk/debug/
./gradlew bundleRelease          # app/build/outputs/bundle/release/ (AAB for Google Play)
```

### Release signing
Copy `keystore.properties.example` to `keystore.properties` (git-ignored), fill it in, and place the keystore next
to it. Without that file, release builds are produced unsigned. Enroll in Play App Signing and keep the upload key
backed up.

## Architecture

```
engine/   CalcEngine, Programmer, Engineering           pure Kotlin maths (no Android deps), unit-tested
          StandardCalculator, ProgrammerCalculator,
          EngineeringConverter                          pure key-press state machines, unit-tested; shared by
                                                        the app (CalcViewModel) and the home-screen widget
data/     SettingsStore.kt                              SharedPreferences + JSON (same schema as desktop settings.json)
ui/       CalcViewModel.kt                              thin state holder: delegates key logic to the engine classes
          CalcApp.kt, Components.kt, Themes.kt, ...     Compose UI
widget/   CalculatorWidgetProvider, WidgetState,        RemoteViews widget; layouts + WidgetKeys generated by
          WidgetKeys                                    scripts/gen_widget_layouts.py
```

- **No eval, no reflection.** Expressions go through a tokenizer plus a recursive-descent parser with the desktop
  limits: 160 chars, 80-digit literals, nesting depth 24, integer exponents in [-1000, 1000], 28 significant digits.
- **BigDecimal** arithmetic (`0.1 + 0.2 == 0.3`). `ln`/`log`/`sqrt` are arbitrary precision (45-digit working
  precision, rounded to 28). `sin`/`cos`/`tan` use double precision, same as the desktop app.
- **Programmer mode:** 8/16/32/64-bit two's complement on a masked `Long`; logical right shift; `/` truncates
  toward zero; `%` is the unsigned remainder (desktop behaviour).
- **No permissions, no network.** Backup and device transfer of preferences are disabled.

## Differences from the desktop app

| Desktop | Android |
|---|---|
| Always on top | "Keep screen on" |
| Ctrl+H / Ctrl+C | History button / long-press the display to copy (hardware keyboard: Enter, Esc, Backspace, Del and typed keys work) |
| Programmer-mode `C` key cleared instead of entering hex `C` | Fixed: Clear is a separate key id, hex `C` is enterable |
| Fixed window sizes | Responsive; scrolls on short screens/landscape |

## Release build
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\make-keystore.ps1   # one time; back up the .jks and passwords
.\gradlew bundleRelease     # app\build\outputs\bundle\release\app-release.aab
```
Store listing text, Data-safety answers and a privacy-policy template are in `docs/`.

## Play Console checklist
- AAB via `bundleRelease`; targetSdk 36 is already set (required for new apps and updates since 2026-08-31).
- Data safety: no data collected or shared; no permissions declared.
- Test predictive back (history panel handles it) and edge-to-edge on an Android 16 device or emulator.

## Troubleshooting (Windows)
- **SDK location not found:** create `local.properties` with the colon escaped:
  `sdk.dir=C\:/Users/<you>/AppData/Local/Android/Sdk`, or set `ANDROID_HOME`.
- **Lint keeps reporting an old error after you fixed the cause:** lint results are cached.
  Run `.\gradlew clean lintDebug`.
