<div align="center">

<img src="app/src/main/res/drawable/ic_fluently_foreground_1796340475048.jpg" alt="Fluently AI App Icon" width="112" height="112" />

# Fluently AI

**Personal AI English Speaking Coach for Android**

[![Platform](https://img.shields.io/badge/Platform-Android%20(API%2024%E2%80%9336)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Material 3](https://img.shields.io/badge/UI-Material%20Design%203-7C6BFF?style=for-the-badge&logo=materialdesign&logoColor=white)](https://m3.material.io)
[![Firebase](https://img.shields.io/badge/Backend-Firebase%20AI%20Logic%20%26%20Firestore-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)](https://firebase.google.com)

*Speak English confidently, think directly in English, refine pronunciation and grammar in real time, and master natural native expressions through daily voice practice.*

<br />

<img src="app/src/main/res/drawable/img_hero_coach_1796340476088.jpg" alt="Fluently AI Hero Banner" width="100%" />

</div>

---

## Application Screenshots

<div align="center">
  <table>
    <tr>
      <th align="center">Home Dashboard</th>
      <th align="center">AI Voice Coach &amp; Instant Grammar</th>
      <th align="center">Think in English · Visual Studio</th>
    </tr>
    <tr>
      <td align="center" width="33%">
        <img src="app/src/main/res/drawable/screen_home_dashboard_1796345518452.jpg" alt="Fluently AI Home Dashboard" width="260" />
      </td>
      <td align="center" width="33%">
        <img src="app/src/main/res/drawable/screen_voice_coach_clean_1796345540895.jpg" alt="Fluently AI Voice Coach and Grammar Feedback" width="260" />
      </td>
      <td align="center" width="33%">
        <img src="app/src/main/res/drawable/screen_think_studio_1796345519860.jpg" alt="Fluently AI Think in English Visual Scene Studio" width="260" />
      </td>
    </tr>
    <tr>
      <td align="center"><sub>Daily goal ring, CEFR level &amp; streak header, Fluency/Grammar KPIs, quick launch CTAs, and personalized roadmap.</sub></td>
      <td align="center"><sub>Live mic &amp; TTS conversation, US/UK/AU accents, Gentle/Strict modes, and 3-version instant grammar polish.</sub></td>
      <td align="center"><sub>AI-generated visual scenes (1K/2K/4K, 8 aspect ratios) to practice describing situations directly in English.</sub></td>
    </tr>
  </table>
  <sub><i>UI preview renders depicting the Fluently AI Android dark Material 3 interface.</i></sub>
</div>

---

## Core Features

### 1. AI Voice Conversation Coach
- **Real-Time Voice Turn-Taking:** Push-to-talk and hands-free speaking flow powered by Android `SpeechRecognizer` and multi-accent `TextToSpeech` (**American**, **British**, and **Australian** English) with adjustable speaking speed (`0.75x`–`1.25x`) and one-tap reply replay.
- **Natural Conversation Persona:** Context-aware coaching that keeps dialogue flowing naturally instead of sounding like a textbook, with subtle next-step coaching hints when learners pause.
- **12 Real-Life Roleplay Scenarios:** Practice job interviews, café orders, international travel, workplace standups, small talk, customer support, networking, and more.

### 2. Three-Version Instant Grammar & Native Polish
- After each turn, Fluently AI analyzes grammar, prepositions, tense accuracy, and literal Indonesian-to-English translations and presents:
  1. **My Original Sentence**
  2. **Corrected English**
  3. **Natural Native-like Expression**
- Supports **Gentle** and **Strict** correction modes plus optional **Indonesian explanation notes** so beginners understand *why* a phrasing sounds unnatural while practicing primarily in English.

### 3. Think in English · Visual Scene Studio
- Breaks the habit of translating word-for-word by generating rich, immersive real-life scenes directly on demand using **Firebase AI Logic** image models:
  - **Models:** `gemini-nano-banana-2.1` (Fast) and `gemini-3-pro-image-preview` (Studio Pro)
  - **Resolutions:** `1K`, `2K`, `4K`
  - **Aspect Ratios:** `1:1`, `2:3`, `3:2`, `3:4`, `4:3`, `9:16`, `16:9`, `21:9`
- Learners describe the generated scene aloud in English and receive instant phrasing, fluency, and vocabulary coaching.

### 4. Pronunciation Coach (Estimated Coaching Feedback)
- Delivers clearly labeled **estimated pronunciation feedback** covering word stress, rhythm, connected speech, difficult sounds (including common challenges for Indonesian speakers), practice phrases, and native TTS playback in US/UK/AU accents.

### 5. Native Expression Trainer, SRS Vocabulary & Listening Lab
- **Native Expressions Library:** Everyday idioms, workplace phrases, small talk, and casual expressions with English definitions, Indonesian notes, IPA guides, and spoken audio playback.
- **Cloud-Synced Vocabulary Builder:** Save words directly from conversations or lessons and review them with spaced repetition (SM-2 style intervals).
- **AI Listening Lab:** Generates fresh spoken dialogues/passages tailored to the learner's CEFR level with comprehension questions and key phrases.
- **CEFR Assessment & Progress Analytics:** Tracks streaks, daily speaking minutes, fluency & grammar trends, saved vocabulary, and adaptive CEFR (`A1`–`C2`) progression.

---

## Architecture & Tech Stack

Fluently AI is built as a native Android application using **Clean MVVM Architecture**, **Jetpack Compose**, and **Firebase** cloud services—with zero hardcoded API keys in client code.

| Layer | Technology |
| :--- | :--- |
| **Language & UI** | Kotlin, Jetpack Compose, Material Design 3, Dynamic Light & Midnight-Navy Dark Themes, Edge-to-Edge WindowInsets |
| **Typography** | Bundled Google Fonts (`Plus Jakarta Sans`, `Inter`, `JetBrains Mono`) |
| **State & Concurrency** | `ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`, Kotlin Coroutines |
| **AI Coaching Engine** | Firebase AI Logic (`com.google.firebase:firebase-ai`) with `gemini-4-hydrogen` (`ThinkingLevel.LOW`) + automatic failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) and structured JSON schemas |
| **AI Image Generation** | Firebase AI Logic multimodal image generation (`gemini-nano-banana-2.1` & `gemini-3-pro-image-preview`) |
| **Authentication** | Firebase Auth + Google Sign-In via Jetpack `CredentialManager` |
| **Cloud Persistence** | Cloud Firestore (Enterprise named database) with real-time snapshot listeners and zero-trust security rules |
| **Security & Integrity** | Firebase App Check (`AppCheckHelper`) |
| **Speech I/O** | Android `SpeechRecognizer` (on-device audio capture) + `TextToSpeech` (US/UK/AU) |

### Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                      # Edge-to-edge Compose host, App Check init, 5-tab adaptive shell
├── auth/
│   └── GoogleAuthHelper.kt              # Jetpack Credential Manager Google Sign-In + Firebase Auth
├── core/
│   ├── AppCheckHelper.kt                # Firebase App Check provider setup
│   └── FirestoreErrorHandler.kt         # Structured Firestore error diagnostics
├── data/
│   ├── ai/
│   │   └── FluentlyAiService.kt         # Structured Gemini coaching, assessment, listening & scene generation
│   ├── catalog/
│   │   └── FluentlyCatalog.kt           # 12 roleplay scenarios, native expressions & pronunciation drills
│   ├── model/
│   │   └── FluentlyModels.kt            # Domain models, CEFR levels, accents, SRS & UI states
│   ├── repository/
│   │   └── FluentlyFirestoreRepository.kt # Real-time Firestore CRUD & user-scoped synchronization
│   └── speech/
│       └── SpeechCoachController.kt     # Android SpeechRecognizer & multi-accent TextToSpeech controller
└── ui/
    ├── components/
    │   └── FluentlyComponents.kt        # Reusable M3 cards, voice waveform, goal rings & badges
    ├── screens/
    │   ├── AuthAndOnboardingScreens.kt  # Google Sign-In & CEFR/goal onboarding flow
    │   ├── HomeScreen.kt                # Dashboard, streak ring, KPIs & learning roadmap
    │   ├── VoicePracticeScreen.kt       # Live AI tutor chat, voice controls & 3-version grammar card
    │   ├── ThinkAndPronunciationScreens.kt # Visual Scene Studio & Pronunciation Coach
    │   ├── LearnScreen.kt               # Native expressions, SRS vocabulary & AI Listening Lab
    │   └── ProgressAndProfileScreens.kt # Speaking analytics, CEFR assessment & accent/theme settings
    ├── theme/
    │   ├── Color.kt                     # Midnight Navy & Violet M3 palette (dark & light schemes)
    │   ├── Theme.kt                     # Centralized FluentlyTheme
    │   └── Type.kt                      # Custom typography scale
    └── viewmodel/
        └── FluentlyViewModel.kt         # Unidirectional state management & session orchestration
```

---

## Firestore Data Model & Security

All learner records are strictly isolated per authenticated user under `/users/{userId}` with schema validation enforced in [`firestore.rules`](firestore.rules) and documented in [`firebase-blueprint.json`](firebase-blueprint.json):

```text
/users/{userId}                          # Profile, CEFR level, accent, correction mode, daily goal, streak
├── /sessions/{sessionId}                # Conversation & roleplay sessions (scores, summary, mode)
│   └── /messages/{messageId}            # Turn transcripts, 3-version grammar feedback & coaching notes
├── /vocabulary/{vocabId}                # Saved native phrases with SRS mastery & next-review schedule
└── /daily_activity/{dateKey}            # Daily speaking minutes, sessions completed & average scores
```

### Running Firestore Rules Tests Locally

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

## Getting Started

### Prerequisites
- **Android Studio** (Ladybug or newer) with JDK 11+
- **Android SDK** (`compileSdk 36`, `minSdk 24`)
- A configured **Firebase project** with **Authentication (Google Sign-In)**, **Cloud Firestore**, **Firebase AI Logic**, and **App Check** enabled (`app/google-services.json` and `res/values/firebase_applet_config.xml`)

> **No client-side Gemini API key required:** Fluently AI routes all Gemini text and image requests securely through **Firebase AI Logic** with **App Check**, so no raw LLM API keys are embedded in the APK.

### Build & Run

```bash
# Build the debug APK
./gradlew :app:assembleDebug

# Run local JVM unit tests
./gradlew :app:testDebugUnitTest
```

---

## Privacy & Security

- **Zero-Trust User Isolation:** Firestore security rules verify `request.auth.uid == userId` on every read and write across all subcollections; unauthenticated and cross-user access are denied by default.
- **On-Device Voice Capture:** Microphone speech is transcribed via Android `SpeechRecognizer`; raw audio recordings are not uploaded or stored in cloud storage.
- **App Integrity:** Firebase App Check protects backend AI Logic and Firestore endpoints against unauthorized clients.
- **Least-Privilege Permissions:** Only `INTERNET` and runtime-requested `RECORD_AUDIO` (with graceful permission handling and full text-input fallback) are used.

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose, Material 3, and Firebase AI Logic.</sub>
</div>
