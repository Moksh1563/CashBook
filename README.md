# Cash Book

A simple Android app for keeping track of cash expenses. Record the cash you spend and the cash you receive, see how much cash you have in hand, and see how your spending compares day by day, week by week and month by month.

Everything is stored on the phone. No account, no internet needed.

## Download

**Latest version: v1.3** · [Download CashBook-v1.3.apk](https://github.com/Moksh1563/CashBook/releases/download/v1.3/CashBook-v1.3.apk) · [Release notes](https://github.com/Moksh1563/CashBook/releases/tag/v1.3) · [All releases](https://github.com/Moksh1563/CashBook/releases)

Open the link on your phone (Android 8.0 or newer), download the APK and open it to install. You may need to allow installing apps from your browser or file manager. It installs over v1.1 or v1.2 and keeps your entries; if you have v1.0, uninstall it first (this deletes its entries).

This repository is private, so the links only work while you're signed in to GitHub with access to it.

## Features

- **Cash in hand**: your running balance (cash in minus cash spent) across all entries.
- **Add entries**: mark each one as *Spent* or *Cash in*, with an amount, category, optional note and date.
- **Day view**: one day at a time, split into **Expenses** and **Income**, each with its total. Move between days with the arrows, tap the date to jump to any day, and tap an entry to edit or delete it.
- **Search**: the search icon finds entries by note, category or exact amount, across all dates.
- **Summary**: switch between **Day**, **Week** and **Month** to see cash in, spent and net, your average spending per day compared with the previous period, and a daily spending chart.
- **App lock** (optional, off by default): turn it on under **Settings** (gear icon). The app then asks for your fingerprint, face unlock or screen lock (PIN, pattern or password) when you open it, and again after you've been away for more than 30 seconds. It uses the phone's own unlock prompt, so it works on phones without a built-in app locker. While the lock is on, the app is hidden in the recent-apps screen and screenshots are blocked.
- **Local currency**: amounts are shown in your phone's currency (for example ₹ on an Indian locale).
- Light and dark theme, with Material You colours on Android 12+.

### Voice entry

Tap the **mic button** (above Add) and say a sentence such as:

- "500 rupees expense for lunch"
- "spent 120 on auto"
- "received 2000 salary" / "withdrew 3000 from ATM"

The entry is saved straight away, with **Undo** in the confirmation. The amount, Spent/Cash in and category are worked out from the words; the rest becomes the note. If it can't tell which number is the amount (e.g. "paid for 2 samosas 200"), it asks you to try again instead of guessing.

With Bixby: say "Hi Bixby, open Cash Book", then tap the mic. For a single sentence ("Hi Bixby, in Cash Book, spent 120 on auto"), see the optional private Bixby capsule in [`bixby-capsule/`](bixby-capsule/README.md). It opens `cashbook://add?text=<sentence>`, which any automation tool can also use.

### Categories

| Spent | Cash in |
|-------|---------|
| Food, Groceries, Transport, Shopping, Bills, Health, Entertainment, Education, Other | ATM withdrawal, Salary, Gift, Refund, Other |

Categories are defined in [`Entry.kt`](app/src/main/java/app/cashbook/data/Entry.kt).

## Requirements

- Android 8.0 (API 26) or newer to run
- JDK 17 and the Android SDK (platform 35) to build, or just Android Studio

## Build and install

With Android Studio: open this folder, let Gradle sync, and press **Run**.

From the command line (Windows):

```powershell
.\gradlew.bat assembleDebug
```

macOS / Linux:

```sh
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Copy it to your phone and open it to install, or install over USB with:

```sh
adb install app/build/outputs/apk/debug/app-debug.apk
```

If Gradle can't find the SDK, create `local.properties` in this folder with `sdk.dir=<path to your Android SDK>`.

### Signed release build

Release builds are signed with a private key that is **not** in this repo. To sign one, create `keystore.properties` in this folder (it's git-ignored):

```properties
storeFile=C:/path/to/cashbook-release.jks
storePassword=...
keyAlias=cashbook
keyPassword=...
```

Then run `.\gradlew.bat assembleRelease`; the APK is written to `app/build/outputs/apk/release/app-release.apk`. Without `keystore.properties`, release builds are produced unsigned.

Keep a backup of the keystore and its password. Android only installs an update when it's signed with the same key, so if the key is lost, users have to uninstall (and lose their data) to get new versions.

## Tests

```sh
./gradlew testDebugUnitTest
```

Unit tests cover amount parsing and formatting, voice phrase parsing, day/week/month periods and summary calculations, search patterns, and the app-lock timeout.

## Tech stack

- Kotlin, Jetpack Compose, Material 3
- Room (SQLite) for storage
- ViewModel + Kotlin Flow for state

## Project structure

```
app/src/main/java/app/cashbook/
├── MainActivity.kt          # entry point and app lock
├── VoiceEntryActivity.kt    # mic / voice entry
├── data/                    # Room entity, DAO, database, settings
├── domain/                  # money, periods, summary stats, search, voice parsing
├── lock/                    # system unlock prompt and relock timeout
└── ui/                      # Compose screens, ViewModel, theme
```

Amounts are stored as whole numbers of the smallest currency unit (paise, cents) to avoid floating-point rounding errors.
