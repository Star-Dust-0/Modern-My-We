<div align="center">

<img src="docs/screenshots/icon.png" alt="My WE icon" width="96" height="96">

# My WE

**Your WE line, in a clean native app.**

![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-green)
![Version](https://img.shields.io/badge/version-1.3.0-orange)
![License](https://img.shields.io/badge/license-MIT-blue)

[Download](https://github.com/Star-Dust-0/Modern-My-We/releases/latest) · [Features](#features) · [Screenshots](#screenshots) · [Install](#download-and-install)

</div>

My WE is a native Android app for a WE (Telecom Egypt) line. It signs in to the portal the same way the website does, reads what the portal itself sends back, and draws it in a fast, quiet interface with the WE purple identity, an OLED dark theme and full Arabic support. Your password never leaves the phone except to WE, and it is stored encrypted behind your fingerprint only if you ask it to be.

## Features

| Feature | What it does |
| --- | --- |
| **Everything at a glance** | Your plan, the remaining amount with a progress bar, the renewal date, the balance and the quick services on one home screen. |
| **Plan and usage** | Every consumption tab the portal reports, with what is left, what is used and when it expires, plus the active add-ons. |
| **Recharges** | The full recharge history with its total, the number of recharges and the date of the last one. |
| **Your lines** | Every line on the account, with a switch that opens the portal's own line picker. |
| **Fingerprint lock** | The saved sign-in is sealed with an Android Keystore key that needs your fingerprint and is dropped when your fingerprints change. |
| **Light, dark and Arabic** | The WE purple design in a light theme and an OLED black dark theme, in Arabic and English, right to left and left to right. |
| **Private by design** | Only WE's own addresses are loaded, third-party cookies are off, and the app reads the account without changing anything in it. |

## Screenshots

<div align="center">

| Home | Home, dark | Plan |
| --- | --- | --- |
| <img src="docs/screenshots/home.png" width="220"> | <img src="docs/screenshots/home_dark.png" width="220"> | <img src="docs/screenshots/usage.png" width="220"> |
| **Recharges** | **Account** | **Sign in (Arabic)** |
| <img src="docs/screenshots/recharges.png" width="220"> | <img src="docs/screenshots/account.png" width="220"> | <img src="docs/screenshots/login_ar.png" width="220"> |
| **Verification** | **Verification, dark** | |
| <img src="docs/screenshots/verification.png" width="220"> | <img src="docs/screenshots/verification_dark.png" width="220"> | |

</div>

## Download and install

The current version is **1.3.0**. Get the signed APK from the [latest release](https://github.com/Star-Dust-0/Modern-My-We/releases/latest):

1. Download the APK.
2. Open it on the phone.
3. Allow installing from that source when Android asks.

## Requirements

- Android 8.0 or newer.
- An internet connection.
- A WE (Telecom Egypt) line. Your sign-in goes to WE's own website, and everything the app shows is what that website already shows you.

## Project structure

```
Modern-My-We/
├── app/
│   ├── build.gradle.kts          app module, SDK levels and signing
│   ├── proguard-rules.pro        release shrinking rules
│   └── src/main/
│       ├── java/com/stardust/    app code
│       └── res/                  layouts, drawables, launcher icon layers
├── docs/screenshots/             the screenshots above, and the icon
├── gradle/                       version catalog and wrapper
├── tools/                        capture and comparison scripts
├── build.gradle.kts              root build file
└── settings.gradle.kts           module list
```

## Branches and releases

`main` is the only branch, and every change lands on it. Releases are cut from `main` as signed APKs published on the [releases page](https://github.com/Star-Dust-0/Modern-My-We/releases), and the notes for each one live in `RELEASE_NOTES.md`, not in this file.

## License

MIT. See [LICENSE](LICENSE).

<div align="center">

*My WE is an unofficial client. It is not affiliated with, endorsed by, or supported by Telecom Egypt.*

**brought to you by [Instinct](https://instinct.com)**

</div>
