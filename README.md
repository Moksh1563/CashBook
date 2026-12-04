# Cash Book

A simple Android app for keeping track of cash expenses. Record the cash you spend and the cash you receive, see how much cash you have in hand, and get a monthly breakdown of where it went.

Everything is stored on the phone. No account, no internet needed.

## Features

- **Cash in hand**: your running balance (cash in minus cash spent) across all entries.
- **Add entries**: mark each one as *Spent* or *Cash in*, with an amount, category, optional note and date.
- **Monthly list**: entries grouped by day; switch months with the arrows. Tap an entry to edit or delete it.
- **Summary**: cash in, spent and net for the month, plus spending by category with percentages.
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

Unit tests cover amount parsing and formatting and the monthly summary calculations.

## Tech stack

- Kotlin, Jetpack Compose, Material 3
- Room (SQLite) for storage
- ViewModel + Kotlin Flow for state

## Project structure

```
app/src/main/java/app/cashbook/
├── MainActivity.kt          # entry point
├── data/                    # Room entity, DAO, database
├── domain/                  # money parsing/formatting, monthly summary
└── ui/                      # Compose screens, ViewModel, theme
```

Amounts are stored as whole numbers of the smallest currency unit (paise, cents) to avoid floating-point rounding errors.
