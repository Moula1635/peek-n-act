# Peek n Act

An Android prototype for the HCI project *Peek-and-Act: A Preview-Based Interaction Technique for Reducing Unnecessary Application Switching on Mobile Devices*.

Existing quick actions are buttons the app gives you, under a two-line preview, one notification at a time. Peek n Act lets you **look, then act**: see the whole item, act with **actions you choose**, and go through **every notification in one pass**.

## Features
- **Peek card** (long-press or ⋯): full email, last 5 chat messages, alarm details, with your actions, inline reply, emoji reactions and snooze choices. Open app is always one tap away; every action has Undo.
- **Gestures you control**: tap opens the app (unchanged); long-press can open the Peek card, run your top action, or show a **radial menu** (hold, drag, release).
- **Per-app customization**: choose, hide and reorder actions for Email, Chat, Alarm, Calendar, Delivery and Social.
- **Triage Deck** ("Peek all"): swipe right for your top action, left to skip, or tap any action. Ends with a summary.
- **Content-aware chips**: dates, addresses, codes, links and tracking numbers become one-tap cross-app actions (add to calendar + reply, open in Maps, copy code).
- **Study mode**: the four conditions (A tap-to-open, B long-press preview, C peek-and-act, D Triage Deck), balanced Latin square, four equivalent task sets with trap items, automatic logging (time, taps, app opens, accidental opens, accuracy, undos), confidence and preference ratings, CSV export.
- **Real phone path**: a NotificationListenerService mirrors real notifications and runs their own actions (PendingIntent / RemoteInput reply); demo notifications in the system shade carry a **Peek** button that opens the card over any app; a Quick Settings tile opens the Peek shade.

## Build
Requires JDK 17+ and the Android SDK (platform 35).
```
./gradlew assembleRelease      # app/build/outputs/apk/release/app-release.apk
./gradlew recordPaparazziDebug # renders screenshots into app/src/test/snapshots/images
./gradlew testDebugUnitTest    # logic + screenshot tests
```
Kotlin 2.0, Jetpack Compose (Material 3), minSdk 26, targetSdk 35. No network, no analytics; study data stays on the phone until exported.

## Code map
- `data/` categories, action catalog, sample inbox and study task sets, entity detection, settings, repository
- `ui/AppController.kt` gesture routing, Peek card, radial menu, undo
- `ui/screens/` Shade, Peek card host, Triage Deck, in-app views, Customize, Study, How it works
- `service/` notification listener, demo notifications, Quick Settings tile
- `study/` conditions, Latin square, logging and scoring
