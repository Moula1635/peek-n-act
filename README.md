# Peek n Act

**Look, then act: quick actions from the notification shade.**
Research prototype for the HCI course project *Peek-and-Act: A Preview-Based Interaction Technique for Reducing Unnecessary Application Switching on Mobile Devices*.

![Peek n Act web prototype](docs/screenshots/web/overview.png)

Today's notification quick actions are at most three buttons, chosen by the app's developer, shown under a two-line preview, one notification at a time. Peek n Act changes four things:

1. **See everything, then act.** A long-press (or the ⋯ button) opens a *Peek card* with the full email, chat thread or event before you choose an action. A tap still opens the app, as on any phone.
2. **Your actions, not the developer's.** Each app type gets as many actions as the user wants, in the user's order (17 app types).
3. **Triage Deck.** "Peek all" turns every notification into a card stack: swipe right for your top action, left to skip.
4. **AI assistance with a human in the loop.** AI Brief summarizes and ranks notifications (Now, Today, Later, Noise); Autopilot runs plain-English rules that either ask first or act with Undo.

Every action can be undone.

## Repository layout

```
peek-n-act/
├── README.md                 ← this file
├── web/                      ← MAIN PROTOTYPE (used in the demo, slides and report)
│   ├── index.html            ← the whole app: HTML + CSS + vanilla JavaScript, no build step
│   └── README.md             ← feature list and AI engine setup
├── android/                  ← earlier native prototype (Kotlin + Jetpack Compose)
│   ├── app/src/main/java/com/peeknact/app/
│   │   ├── data/             ← categories, action catalog, sample inbox, study task sets, entity detection, settings
│   │   ├── ui/               ← AppController (gesture routing, Peek card, radial menu, undo), screens/, components/, theme/
│   │   ├── service/          ← NotificationListenerService, demo notifications, Quick Settings tile
│   │   └── study/            ← study conditions, Latin square, logging
│   ├── app/src/test/         ← JUnit logic tests + Paparazzi screenshot tests
│   └── README.md             ← build instructions
└── docs/
    ├── screenshots/web/      ← screenshots of the web prototype
    ├── screenshots/android/  ← screenshots rendered from the Android UI tests
    └── PeekNAct-demo-captions.srt
```

## Run it

**Web (main):** open `web/index.html` in Chrome, Edge, Safari or Firefox. No install and no server. On a wide screen a presenter rail on the left walks through a 10-step demo script; on a phone it fills the screen.

**Android (secondary):** requires JDK 17+ and the Android SDK (platform 35).
```
cd android
./gradlew assembleRelease        # APK in app/build/outputs/apk/release/
./gradlew testDebugUnitTest      # logic + screenshot tests
```
The web version is the reference implementation; the Android build was the first prototype and was not tested on a physical phone.

## How the web code is organized (`web/index.html`)

The file is one self-contained page. The `<style>` block defines the layout (presenter rail | phone | "why it's new" rail) and a Material 3 style token set that mirrors the Android theme. The `<script>` block is a single IIFE split into labelled sections, in this order:

| Section | What it does |
|---|---|
| Data | 17 app categories, the action catalog (`A`), default per-app action lists, and the 21 demo notifications |
| Entity detection | Finds dates, times, addresses, codes, links and tracking numbers in text and turns them into smart chips |
| Settings & state | `settings` (tap and long-press behavior, undo window, per-app action order) and the app state `S`, stored in `localStorage` |
| Navigation / Main render | Screen stack (shade, app, triage, customize, study, AI) and the `render()` function |
| Render: shade | Notification list, AI Brief card, taps-saved counter |
| Render: peek panel / Sheet | The Peek card body, shared by the bottom sheet and the Triage Deck |
| Actions + Undo | `runAction()` applies an action, logs it, and shows a snackbar with Undo |
| Chips | Options for each smart chip (for example, add to calendar and reply) |
| Gestures | Tap vs long-press (450 ms) detection with pointer events, routed by the current settings or study condition |
| Radial | Hold-and-drag radial menu |
| Triage deck | Card stack, swipe physics, skip, undo |
| In-app screens | Simulated app views opened by a tap |
| Customize | Gesture settings, undo slider, per-app action order and visibility |
| Study | Conditions A–D, Latin-square order, trap items, per-task logging, confidence rating, results table, CSV copy |
| AI: engines | Claude (inside claude.ai), Gemini (`gemini-3.5-flash-lite`, user's own API key), or the on-device fallback |
| AI: on-device fallback | Keyword rules for priority, reasons, suggested actions and Ask answers when no model is available |
| AI: features | AI Brief, Ask, Autopilot rules (ask first or automatic), Write with AI reply drafts |
| Incoming notifications | Compose a test notification and simulate realistic incoming ones |
| AI screen | Engine selection, Gemini key, Autopilot rule editor |
| Click delegation | One click handler that dispatches on `data-act` attributes |
| Presenter rail | The demo script buttons on the left |

## User study support

Study mode (flask icon) implements the within-subject design from the proposal:

| Condition | Interaction |
|---|---|
| A · Tap-to-open | Baseline. Tap opens the app; act there. |
| B · Long-press preview | Long-press shows the full item; the only action is Open app. |
| C · Peek-and-act | Long-press or ⋯ opens the Peek card with the full item and the user's actions. |
| D · Triage Deck | All notifications as a stack of Peek cards. |

Order is counterbalanced with a balanced Latin square by participant number. Each condition uses an equivalent set of notifications including trap items (where the preview is misleading). Each task is a set of 10 notifications to handle. Logged per task: completion time, taps, app opens, accidental opens (an app opened and left without acting), peeks, actions, undos, decision accuracy (correct/total, and on trap items separately) and a 1–5 confidence rating. Results appear in a table and can be copied as CSV (`participant, position, condition, …, confidence`). After the fourth task the app asks which condition the participant would want on their own phone. Usability questionnaires such as SUS are run on paper or a form.

## Privacy

No analytics. Settings, rules, the optional Gemini key and study data stay in the browser's `localStorage` (web) or on the phone (Android) until exported.
