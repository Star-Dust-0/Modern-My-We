# My We

A native, One UI style Android app for a WE (Telecom Egypt) line: balance, remaining units,
recharges and add-ons, read from the account's own `my.te.eg` pages.

The app does not talk to a private or reverse-engineered API. It opens the portal in a WebView,
signs in with the portal's own form, reads the responses the portal's own page receives, and draws
everything natively. The page keeps building and signing every request itself.

## Features

- Home: line, plan and renewal, one card per consumption tab with a remaining-share ring, balance
  and add-ons.
- Usage details: every tab with used, remaining and expiry, plus the recharge history.
- Recharges: the full recharge history with its total.
- Account: line details, the other lines on the account, the biometric lock state, sign out, and the
  app version.
- Fingerprint sign-in: the saved sign-in is sealed with an Android Keystore `AES-256-GCM` key that
  needs `BIOMETRIC_STRONG` for every use and is dropped when the enrolled fingerprints change.
- Offline: the last line the portal sent is kept in private storage, so opening the app without a
  connection shows the last data with the time it arrived.
- Light and dark theme, English and Arabic (RTL), pull to refresh, and layouts in dp/sp that follow
  the screen size and the system font scale.

## Architecture

```
app/src/main/java/com/stardust/modernmywe/
  MainActivity.kt              one activity, edge-to-edge bars that follow the theme
  data/                        models, the private offline cache
  demo/                        the debug-only demo seam (no demo data in a release build)
  portal/PortalWeb.kt          the WebView, its bridge, the HTTPS-only host allowlist
  portal/PortalController.kt   everything the app does with the portal page
  portal/Parse.kt              turns the page's own responses into LineData
  portal/LoginJs.kt            the snippets that type into and read the page
  security/Vault.kt            the keystore-sealed sign-in
  security/Unlock.kt           the biometric prompt
  ui/AppViewModel.kt           the sign-in state machine, one immutable AppUiState
  ui/App.kt                    layout and intents only
  ui/Theme.kt, Kit.kt, Cards.kt, Home.kt, Usage.kt, Recharges.kt, Account.kt, Login.kt, Nav.kt
app/src/debug/                 demo line and demo verification image, debug builds only
app/src/test/                  JVM unit tests for the parser and the URL allowlist
```

Every screen reads one `StateFlow<AppUiState>`. The WebView is created by the composition and handed
to `PortalController`; the controller waits on page and response events with one cancellable timeout
per step instead of sleeping in a fixed loop.

## Privacy and security

- Only HTTPS URLs on `my.te.eg` and `captcha.te.eg` are allowed, checked before any cookie is
  attached; look-alike hosts, plain HTTP, embedded credentials and non-default ports are refused.
- Third-party cookies are off, file and content access are off, mixed content is refused.
- The password is not stored in the app's preferences and is cleared from UI state once a sign-in
  completes. The saved sign-in is one AES-GCM blob under a keystore key that needs the owner's
  fingerprint; nothing is logged or exported.
- `allowBackup` is false. Release builds run R8 with resource shrinking.

## Build

Requires JDK 17 and the Android SDK (compileSdk 34).

```
./gradlew testDebugUnitTest   # unit tests
./gradlew lintDebug           # lint
./gradlew assembleDebug       # debug APK
./gradlew assembleRelease     # R8 release APK
```

A release build is signed only when the signing values are supplied, either as environment
variables or in an untracked `local.properties`:

```
MMW_KEYSTORE_FILE=/path/to/keystore.jks
MMW_KEYSTORE_PASSWORD=...
MMW_KEY_ALIAS=...
MMW_KEY_PASSWORD=...
```

Without them `assembleRelease` still builds, unsigned.

## Branch

`dev/v0.1` is the prototype the app grew from. `main` carries the production line; work in progress
lives on `dev/**` branches, which the workflow builds, tests and screenshots on every push.

## Licence

MIT, see [LICENSE](LICENSE).
