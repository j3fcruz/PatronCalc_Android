# PatronCalc — release checklist

Publisher: PatronhubDevs IT Services · Developer: Marco Polo · https://patronhubdevs.com

## 1. Before building
- [ ] Debug build tested on a real device: all 4 modes, History, 11 themes (incl. Material You on Android 12+),
      widget in STD / PRG / ENG at default and resized, back gesture, landscape, large system font.
- [ ] `.\gradlew testDebugUnitTest lintDebug` passes. Triage lint warnings (`app\build\reports\lint-results-debug.html`).
- [ ] Bump `versionCode` (must increase on every Play upload) and `versionName` in `app/build.gradle.kts`.

## 2. Signing (one time)
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\make-keystore.ps1
```
Back up `patroncalc-release.jks` and both passwords OFFLINE (two places). Never commit them (already git-ignored).
Enrol in **Play App Signing** at first upload; this key then acts as the *upload* key, which Google can reset.

## 3. Build and test the release variant
```powershell
.\gradlew bundleRelease                    # app\build\outputs\bundle\release\app-release.aab
```
R8 shrinking is enabled for release and has not been exercised yet, so install a release build and repeat the device
checks above (`bundletool build-apks --mode=universal`, or upload to Internal testing and install from Play).
Things R8/resource shrinking could break: widget (receiver + layouts + drawables), Material You, About-dialog logo.

**CI alternative:** GitHub → Actions → "Release bundle" → Run workflow. Needs repository secrets
`KEYSTORE_BASE64` (`[Convert]::ToBase64String([IO.File]::ReadAllBytes("patroncalc-release.jks"))`), `KEYSTORE_PASSWORD`,
`KEY_ALIAS` (patroncalc), `KEY_PASSWORD`.

## 4. Play Console — store listing (`docs/PLAY_LISTING.md`, graphics in `docs/store/`)
- [ ] App name, short + full description (copy from PLAY_LISTING.md)
- [ ] Icon 512×512: `docs/store/icon-512.png`
- [ ] Feature graphic 1024×500: `docs/store/feature-graphic-1024x500.png`
- [ ] Phone screenshots (2–8, **real captures from your device**): Standard, Scientific, Programmer, Engineering
      converter, History, a dark and a light theme, the widget on a home screen. 16:9 or 9:16, 320–3840 px per side.
- [ ] Category: Tools. Contact email + website (https://patronhubdevs.com)
- [ ] **Privacy policy URL**: host `docs/PRIVACY.md` (fill in the contact email) on patronhubdevs.com, paste the URL here.

## 5. Play Console — app content declarations
- [ ] Data safety: no data collected or shared (matches the app: no INTERNET permission, no SDKs)
- [ ] Ads: contains no ads
- [ ] Content rating questionnaire: utility app → expected Everyone
- [ ] Target audience: 13+ / general (not designed for children)
- [ ] App access: no login, all functionality available
- [ ] Government / financial / health declarations: not applicable

## 6. Rollout
- [ ] Check Play's current testing requirements for your developer-account type (new personal accounts have had to run
      a closed test with a minimum number of testers for a minimum period before production access). Plan for it.
- [ ] Internal testing → Closed testing (if required) → Production (staged rollout, e.g. 20% → 100%).
- [ ] Keep `PROJECT_STATE.md` updated with the released versionCode.

## 7. After release
- Watch Play Console → Android vitals (crashes/ANRs) and reviews for the first week.
- Crash traces are readable: R8 mapping file is uploaded automatically with the bundle; line numbers are kept.
