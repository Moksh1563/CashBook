# Cash Book Bixby capsule (private)

This capsule lets you say things like "In Cash Book, spent 120 on auto" to Bixby. It captures the
free-form part ("spent 120 on auto") as text, builds

    cashbook://add?text=<URL-encoded text>

and opens the Cash Book Android app (`app.cashbook`) with it. The app does all parsing and saving.
The capsule makes no HTTP calls and has no server.

**Status: written by hand and NOT yet compiled or tested in Bixby Developer Studio.** The syntax
was checked against the bixbydevelopers.com reference (December 2026), but expect to fix small
things Studio flags on first open. Training files in particular are meant to be made in Studio;
if they don't load, re-enter them from the table below.

**Check your phone first.** Bixby 4.0 (One UI 8.5, Galaxy S26 series, March 2026) is a
generative-AI assistant, and reports say the old Bixby Capsules have been phased out on it. The
developer docs and Studio are still online, but on One UI 8.5 or later this capsule may not run at
all. Check your version in Settings > About phone > Software information. If capsules don't work on
your phone, use the mic button in the app instead: it does the same thing.

## Files

| File | Purpose |
|---|---|
| `capsule.bxb` | Capsule id, runtime, targets (en-US, en-IN) |
| `models/concepts/EntryText.model.bxb` | `text` concept holding the spoken detail |
| `models/concepts/LaunchUri.model.bxb`, `CashEntryLaunch.model.bxb` | Action output (text + deep link) |
| `models/actions/AddCashEntry.model.bxb` | Action taking one `EntryText` input |
| `code/AddCashEntry.js` | Builds the URI with `encodeURIComponent` |
| `resources/base/endpoints.bxb` | Maps the action to the JS file |
| `resources/base/views/CashEntryLaunch_Result.view.bxb` | Result view with `app-launch { payload-uri }` |
| `resources/base/views/EntryText_Input.view.bxb` | Fallback form if no text was captured |
| `resources/base/dialogs/EntryText_Concept.dialog.bxb` | How Bixby names the concept in prompts |
| `resources/en/capsule-info.bxb` | Display name and dispatch name "Cash Book" |
| `resources/en/cashbook.hints.bxb` | Example hints |
| `resources/en/training/*.training.bxb` | Training examples (see below) |

`resources/en` covers both en-US and en-IN.

## Setup, step by step

1. **Install Bixby Developer Studio** from https://bixbydevelopers.com (Windows/macOS) and sign in
   with your Samsung account.
2. **Namespace.** Find your developer namespace in Studio or the Bixby Developer Center. In
   `capsule.bxb`, replace `yournamespace` in `id (yournamespace.cashbook)` with it. If you change
   the name part too, keep it lowercase.
3. **Open the folder.** In Studio, use File > Open Capsule (or Open Folder) and pick this
   `bixby-capsule` folder. Fix anything shown in the Problems/Warnings panel. Studio may ask for a
   newer `runtime-version` or warn that `capsule-info` has no icon. Add `icon-asset (...)` with a
   PNG under `assets/` if it does.
4. **Check training.** Open the Training tab for the `en` resource. Each example should show
   goal `CashEntryLaunch` with the detail span tagged as `EntryText`. If Studio rejects the
   hand-written files, delete `resources/en/training/*` and re-enter the utterances in the table
   below with Studio's training editor. To tag the span, select the words, choose **Value**, and
   pick `EntryText`. Then click **Compile/Learn** until every entry shows as learned.
5. **Test in the Simulator.** Type `spent 120 on auto` (no "Cash Book", because the simulator is
   already scoped to this capsule). The result should show the text. Use the debug console to
   confirm the URI is `cashbook://add?text=spent%20120%20on%20auto`. The simulator cannot launch
   the Android app.
6. **Enable Bixby developer options on the phone.** Open Bixby settings > About Bixby and tap the
   version number 5 times. Developer options then appear in Bixby settings.
7. **On-device test.** In Studio, use Device Simulator / "Load on device" (on-device testing). It
   shows a QR code. Scan it on the phone with Bixby/Camera while signed in to the same Samsung
   account. Or do a **Private Submission** from Studio's Submit menu and load that revision.
8. **Try it.** Say: "In Cash Book, spent 120 on auto", "Add 500 rupees expense for lunch in Cash
   Book", or "Ask Cash Book to add received 2000 salary".

**Caveat:** while a private or test revision is loaded on the device, Bixby routes **all**
utterances to it. Unload it from Bixby developer options, or let the test session expire, to get
normal Bixby back.

## Saying the capsule name

Bixby removes the dispatch phrase before the capsule sees the utterance. Supported English
patterns include "in Cash Book ...", "ask Cash Book to ...", "use Cash Book to ...",
"with Cash Book ...", and "... in Cash Book". The list is at
https://bixbydevelopers.com/dev/docs/reference/meta-commands/en-us.
**"Cash Book received 2000 salary" (name first, no "in"/"ask") is NOT a listed pattern** and
probably won't route here. Say "In Cash Book, received 2000 salary" instead. Never put "Cash Book"
inside training utterances, as the docs forbid it.

## Training utterances (re-enter in Studio if needed)

The goal for every row is `CashEntryLaunch`. The **bold** span is tagged as Value `EntryText`;
words that aren't bold are left untagged.

| Utterance |
|---|
| add **500 rupees expense for lunch** |
| add **200 for petrol** |
| add **expense of 350 for groceries** |
| add **income 1500 from freelance work** |
| add an entry **paid 80 for tea and snacks** |
| add entry **45 rupees bus ticket** |
| record **1200 electricity bill** |
| note **spent 60 on parking** |
| **spent 120 on auto** |
| **spent 2500 on rent** |
| **paid 999 for mobile recharge** |
| **received 2000 salary** |
| **received 750 from Rahul** |
| **got 300 cashback** |
| **gave 100 to the milkman** |
| **earned 5000 from tuition** |
| **lunch 250 rupees** |
| **40 dollars for dinner** |

Keep the verbs "spent", "paid", "received", and "got" inside the tagged span, because the app uses
them to tell expense from income. Add more varied examples if Bixby cuts spans short.

## Android side (outside this folder)

The app needs an activity with an intent-filter for `android.intent.action.VIEW`, categories
`DEFAULT` and `BROWSABLE`, and `<data android:scheme="cashbook" android:host="add" />`. It should
read `uri.getQueryParameter("text")`.
