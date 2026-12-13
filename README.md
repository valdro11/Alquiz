# Alquiz 🧠

An educational and fun **quiz game for Android**, built with **Kotlin** and **Jetpack Compose**.
Players pick a category, climb a path of levels, earn XP and compete on an online leaderboard, with no email or account needed.

> Albanian-first app (`com.alkostream.alquiz`). *Aplikacion kuizi edukativ në gjuhën shqipe me tabelë garash online.*

## 📥 Download

[![Download APK](https://img.shields.io/badge/Download-Alquiz_APK_(v1.0.0)-brightgreen?style=for-the-badge&logo=android)](https://github.com/valdro11/Alquiz/releases/download/v1.0.0/alquiz.apk)

Direct link: [Download Alquiz APK (v1.0.0)](https://github.com/valdro11/Alquiz/releases/download/v1.0.0/alquiz.apk)

<!-- Replace with your own screenshots (put files in docs/screenshots) -->
<p align="center">
  <img src="docs/screenshots/categories.jpeg" width="22%" />
  <img src="docs/screenshots/levels.png" width="22%" />
  <img src="docs/screenshots/quiz.png" width="22%" />
  <img src="docs/screenshots/leaderboard.jpeg" width="22%" />
</p>

## Features

- **8 categories**: Technology, Sport, History, Science, Geography, Culture & Mix, Albanian Language, Mathematics
- **6 levels per category**, locked until the previous one is passed
- **Quiz screen**: timer per question, 3 lives, XP with a speed bonus, shuffled answers
- **50/50 lifeline** (limited use per question)
- **"Why is that?" learning card** after every answer, plus a review of mistakes at the end of a level
- **XP rule against farming**: only the best result per level counts, so replaying a level cannot inflate your score
- **Online leaderboard** (overall and per category) with nicknames
- **Anonymous identity** with Firebase Authentication: no email, no password
- **Offline-first**: progress lives on the device; leaderboard syncs when a connection is available
- **Optional rewarded ads** (Google AdMob) with a consent flow (Google UMP) for users in Europe. A single flag turns ads off completely
- Dark, neon-style UI with animations (progress bars, confetti, animated stars)
- Questions are loaded from a local JSON file, so the app works fully offline

## Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin, Coroutines, Flow |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | MVVM (`ViewModel` + `StateFlow`), repository pattern |
| Local storage | Jetpack DataStore (Preferences) |
| Data | `kotlinx.serialization` (questions in `assets/questions.json`) |
| Backend | Firebase Authentication (anonymous), Cloud Firestore (with offline cache) |
| Ads | Google Mobile Ads SDK, User Messaging Platform (consent) |

## Project structure

app/src/main/java/com/alkostream/alquiz/
├── ads/            # AdMob wrapper, consent (UMP), ad IDs and on/off flag
├── data/
│   ├── auth/       # anonymous sign-in, nickname handling
│   ├── local/      # DataStore: progress and profile
│   ├── model/      # data classes, nickname rules
│   └── repository/ # quiz + leaderboard repositories
├── navigation/     # routes and app root
└── ui/             # theme and screens: categories, levels, quiz, summary, leaderboard, nickname

## How it works

- **Progress** (XP, unlocked levels, best XP per level) is stored in DataStore and is the source of truth.
- A sync collector watches local progress and writes the **total** XP (not increments) to `players/{uid}` in Firestore, so retries never double-count.
- **Firestore security rules** (see [`firestore.rules`](firestore.rules)) let a player write only their own document, validate the nickname and prevent XP from decreasing.

## Getting started

1. Clone the repo and open it in **Android Studio**.
2. Create a Firebase project and add an Android app with package `com.alkostream.alquiz`.
3. Download `google-services.json` and place it in `app/` (it is git-ignored on purpose).
4. In Firebase Console enable **Authentication → Anonymous** and create a **Firestore** database, then publish the rules from `firestore.rules`.
5. Run the app. Ads use Google's **test IDs** by default; set `AdIds.ADS_ENABLED = false` to disable ads entirely.

## Roadmap

- [ ] Full localization (Albanian / English / Macedonian): UI strings are prepared, question files are in progress
- [ ] Daily challenge and streaks
- [ ] Weekly leaderboard
- [ ] Sounds and haptics
- [ ] Unit tests for XP rules and nickname validation

## Privacy

The app stores an anonymous player id, a nickname and XP. It does not collect email, real name, location or age.

## License

Code is released under the MIT License (add a `LICENSE` file). Quiz content is © the author unless stated otherwise.
