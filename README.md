# Kairo

Kairo is a global, voice-first personal AI assistant with offline device controls, natural multilingual speech, and Vision Eye accessibility.
Built with Kotlin and Jetpack Compose, uniting learning, career and Web3 bounty discovery, market tracking, and privacy-first local memory.

---

## Vision

Kairo is designed to be a dependable, accessible digital companion for people worldwide—across devices, languages, professions, and connectivity levels. Rather than acting as a plain chatbot, it brings together voice interaction, camera accessibility, offline device control, personal memory, learning tools, opportunity discovery, and creative utilities inside one modular Android application.

---

## Features

### Voice-First Interaction & Multilingual Support
- Speech-to-text input via Android `SpeechRecognizer` with live partial transcripts, microphone amplitude feedback, and continuous conversation mode.
- Natural, concise Text-to-Speech (`TextToSpeech`) with markdown/URL cleanup, sentence chunking, speaking-rate and pitch tuning, stop-speaking control, and selectable device TTS voices.
- Global language selection (Auto-Detect plus major world languages and custom entries) and selectable regional English and international accents (changeable anytime from the Assistant header, Onboarding, or Hub).
- Direct translation mode engineered to return clear, direct meanings without filler.

### Vision Eye & Accessibility
- Real-time **CameraX** HD viewfinder with tap-to-focus, center auto-focus, front/rear camera switching, zoom and exposure sliders, flashlight toggle, and photo-picker fallback.
- Scene descriptions tailored for blind and low-vision users (hazards first, spatial orientation, verbatim text reading) with one-tap spoken replay.
- Adaptive layout supporting phones, foldables, tablets, and desktop-class screens (`NavigationBar` on compact widths, `NavigationRail` + desktop inspector pane on expanded widths).
- Adjustable text size, theme mode, accent colors, UI density, animation preferences, and `48dp`+ touch targets.

### Offline-First Capabilities & Personal Memory
- **Offline Command Router** for local device commands, reminders, alarms, timers, calculations, language/accent switching, and instant responses without requiring an active connection.
- **Local Room Database** storing conversations, knowledge notes, editable/deletable personal memory facts, tasks, alarms, emergency contacts, flashcards, learning progress, job applications, market watchlists, shopping cart items, offline contacts, and audit logs.
- **Explicit Online/Offline Mode**: Toggle Force Offline Mode or Battery Saver Mode at any time, keeping offline utilities clearly separated from cloud-powered features.

### Device Integration & Background Readiness
- Flashlight control, media volume adjustment, battery and storage usage inspection, and one-tap temporary cache cleanup.
- Direct shortcuts to Android system panels (Wi-Fi, Bluetooth, Display, Sound, Accessibility, TTS Settings, and more).
- Local music player routing via Android media intents, plus a zero-storage synthesized ambient focus soundscape.
- Boot-aware foreground background readiness service (`KairoBackgroundService`) with status-bar quick actions for Voice and Vision Eye, plus `AlarmManager`-backed reminders and alarms.
- Emergency SOS location sharing through user-confirmed Android location permissions.
- Voice-initiated contact resolution, dialer/SMS handoff intents, and shopping cart merchant links.

### Explore, Intelligence & Creative Tools
- **Specialist Personas**: 11 built-in roles (Core Assistant, Business Anchor, Vision Eye Guide, Ethical Cyber Analyst, Career & Job Strategist, Research Analyst, Brand Manager, Project Manager, Health & Wellness Guide, Graphic & Web Studio, Social Media Manager) plus custom user-created personas.
- **Career, Web3 & Opportunities**: Live remote job search (Remotive & Arbeitnow APIs) plus Web3 roles, cybersecurity bug bounties, grants, and scholarships, with transparent CV/skill match scoring.
- **Financial Intelligence**: Live cryptocurrency market feeds (CoinGecko) and foreign-exchange rates (Frankfurter) with offline JSON snapshot caching and watchlists—kept strictly read-only with no bank/card record storage.
- **Education & Research**: 12-subject tutoring support, flashcards, quizzes, live Wikipedia learning summaries, live news feeds, multi-source fact verification, and multilingual Bible reading (via `bible-api.com`).
- **Creative Studio**: Watermark-free graphic generation and responsive HTML website drafting, plus save-to-gallery support.
- **Social Media Manager**: AI-assisted post/DM drafting and engagement audits requiring explicit user confirmation before external dispatch.
- **Games Arena**: Built-in strategy games including Chess with an on-device engine.

### Security & Privacy
- **Zero Financial Records Policy**: Kairo does not collect, request, or store bank account numbers, card details, CVVs, PINs, seed phrases, or tax IDs.
- **Biometric & Voice Lock**: Native `BiometricPrompt` (face, fingerprint, or device credential) alongside an optional owner passphrase voice lock.
- **Google Sign-In & Cloud Profile Sync**: Powered by Jetpack Credential Manager, Firebase Auth, and owner-scoped Cloud Firestore security rules (`users/{userId}` and `users/{userId}/devices/{deviceId}`).
- **App Check Protection**: Firebase App Check integration protecting cloud AI requests.
- **Confirmation Code Onboarding**: 6-digit confirmation code verification step during sign-up onboarding.

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Language** | Kotlin `2.4.21` |
| **UI** | Jetpack Compose (BOM `2026.06.01`), Material 3, Material Icons Extended |
| **Architecture** | MVVM (`ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`) + Modular Engines |
| **Build System** | Gradle Kotlin DSL, AGP `9.1.1`, KSP `2.3.14` |
| **Local Persistence** | Room `2.7.0`, DataStore Preferences `1.1.7` |
| **Camera & Media** | CameraX `1.5.0` (Core, Camera2, Lifecycle, View), Android `MediaPlayer` & `AudioTrack` |
| **Voice** | Android `SpeechRecognizer`, Android `TextToSpeech` |
| **Cloud & Auth** | Firebase BOM `35.1.0` (AI Logic, Auth, Firestore, App Check), Credential Manager `1.5.0`, Google ID `1.1.1` |
| **Security** | AndroidX Biometric `1.1.0` |
| **Images** | Coil Compose `2.7.0` |
| **Async** | Kotlin Coroutines `1.10.2` |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2`, Compose UI Test |

---

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts              # Module build, signingConfigs, dependencies
│   ├── google-services.json          # Replace with your own Firebase config (see Setup)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   # Permissions, receivers, foreground service
│       │   ├── res/                  # Strings, themes, adaptive launcher icons, brand logo
│       │   └── java/com/example/
│       │       ├── MainActivity.kt   # FragmentActivity entry point (Biometric + App Check)
│       │       ├── ai/               # AppCheckInitializer, GeminiAssistantService, CreativeStudioService
│       │       ├── data/             # Room DB, Preferences, CloudAccountRepository, PersonaCatalog
│       │       ├── device/           # VoiceIoManager, OfflineCommandRouter, DeviceControl, Media/Storage, Background/Reminders, SocialDispatch
│       │       ├── engines/          # Modular engines (Architecture registry, Biometric, Finance, Education, Career, Contacts/Shopping)
│       │       ├── games/            # ChessEngine & GamesArenaScreen
│       │       ├── network/          # LiveExploreClient (jobs, news, wiki, verification, Bible)
│       │       └── ui/
│       │           ├── KairoApp.kt
│       │           ├── KairoViewModel.kt
│       │           ├── screens/      # Assistant, VisionEye, Explore, Hub, Controls, Settings, Studio, Social, Onboarding, Terms, Voice dialog
│       │           └── theme/        # Material 3 theming & appearance options
│       └── test/java/com/example/
│           ├── ExampleUnitTest.kt
│           ├── ExampleRobolectricTest.kt
│           └── OfflineCommandRouterTest.kt
├── gradle/
│   └── libs.versions.toml            # Version catalog
├── build.gradle.kts                  # Root Gradle build script
├── settings.gradle.kts               # Root project name ("Kairo") & :app include
├── firestore.rules                   # Zero-trust owner-scoped Firestore rules
├── firestore.test.js                 # Firestore security rules test script
├── firebase-blueprint.json           # Firestore schema blueprint
├── firebase.json                     # Firebase configuration
├── .env.example                      # Environment config template
└── GOOGLE_PLAY_PUBLISH_GUIDE.md      # Google Play Store release checklist
```

*Note: The Android `applicationId` is `com.global.kairo.assistant.kxyzpn`, while the internal Kotlin package/namespace remains `com.example`.*

---

## Modular Engine Registry

Kairo organizes core capabilities into 12 architectural modules (see `engines/KairoEngines.kt`):

1. **AI Intelligence Engine** — Streaming text, multimodal Vision Eye, and creative studio generation.
2. **Voice Recognition Engine** — Multilingual STT/TTS with accent cadence and voice controls.
3. **Offline Processing Engine** — Local command routing, cached market data, and study packs.
4. **Device Integration Engine** — Flashlight, volume, system panels, contacts, and dialer/SMS intents.
5. **Financial Intelligence Engine** — Live crypto/FX feeds, watchlists, and offline snapshot caching.
6. **Education Engine** — 12-subject tutor prompts, flashcards, and quiz parsing.
7. **Career Intelligence Engine** — Global opportunity discovery and transparent CV match scoring.
8. **Research Engine** — Multi-source live verification and structured summaries.
9. **Automation Engine** — Alarms, scheduled reminders, reboot recovery, and shopping cart handoff.
10. **Personal Memory Engine** — Editable/deletable Room memory facts and local notes vault.
11. **Security & Authentication Engine** — `BiometricPrompt`, owner voice lock, and audit logging.
12. **Cross-Platform Sync Engine** — Firebase Auth and Firestore profile/device registry.

---

## Getting Started

### Prerequisites
- **Android Studio** (latest stable supporting AGP `9.1.1`)
- **JDK 11+** (configured in `compileOptions`)
- **Android SDK** (`compileSdk 37`, `minSdk 24` / Android 7.0+, `targetSdk 37`)
- A **Firebase project** with Authentication (Google Sign-In), Cloud Firestore, App Check, and Firebase AI Logic enabled for cloud features.

### Clone & Open
```bash
git clone <your-repository-url>
cd Kairo
```
Open the folder in Android Studio and allow Gradle to sync.

### Environment & Firebase Configuration
1. Copy `.env.example` to `.env` if you add any optional environment values later. **Never commit `.env`, API keys, keystores, or private credentials.**
2. Replace `app/google-services.json` with the configuration file from your own Firebase project registered for package name `com.global.kairo.assistant.kxyzpn` (with your debug and release SHA-1/SHA-256 certificates added in Firebase Console).
3. Deploy the provided Firestore security rules:
   ```bash
   firebase deploy --only firestore:rules
   ```
4. Enable **Google Sign-In** in Firebase Authentication and **App Check** for your Android app before production use.

### Build Commands
```bash
# Build debug APK
./gradlew assembleDebug

# Build release Android App Bundle (AAB) for Google Play
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew bundleRelease
```
The release AAB is generated at `app/build/outputs/bundle/release/app-release.aab`.

---

## Voice Engine Configuration

Kairo uses the device's installed Android Speech Recognition and Text-to-Speech engines:
- Open **Assistant header → Voice/Accent badge** (or **Hub → Profile & Lock**) to switch languages, regional accents, installed TTS voices, speech rate, and pitch.
- Use **Open Device TTS Settings** inside the Voice dialog to download high-definition offline voice packs for any regional accent or language not yet installed on the device.
- Voice quality depends on the voices installed by the device's TTS provider (for example, Google Speech Services).

---

## Permissions Explained

| Permission | Purpose |
|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | Cloud AI queries, live jobs/bounties, news, market data, and Firebase sync. |
| `RECORD_AUDIO` | Voice commands and speech-to-text capture (user-initiated). |
| `CAMERA` | Vision Eye scene analysis, text reading, and photo capture. |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Emergency SOS location sharing when explicitly triggered by the user. |
| `POST_NOTIFICATIONS` | Task reminders, alarms, preference digests, and background service status. |
| `RECEIVE_BOOT_COMPLETED` | Rescheduling saved alarms/reminders after device reboot. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Persistent background readiness notification with quick Voice/Vision actions. |
| `SET_ALARM` | Creating system alarms through Android intents. |
| `USE_BIOMETRIC` | Locking and unlocking Kairo with face, fingerprint, or device credentials. |
| `READ_CONTACTS` | Resolving contact names for user-confirmed calling/SMS intents. |

---

## Testing

Run local JVM unit and Robolectric tests:
```bash
./gradlew :app:testDebugUnitTest
```
Test suites included in `app/src/test/java/com/example/`:
- `OfflineCommandRouterTest.kt` — Offline command parsing, safety filters, accent/settings routing.
- `ExampleRobolectricTest.kt` — Robolectric Android environment tests.
- `ExampleUnitTest.kt` — Basic unit test checks.

To verify Firestore security rules locally (with Firebase CLI installed):
```bash
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

---

## Security Before Pushing to a Public GitHub Repository

Before uploading or making a fork public, verify that none of the following are committed:
- `.env` or any private API keys / tokens
- `*.jks`, `*.keystore`, or `debug.keystore.base64`
- Production `app/google-services.json` (if keeping project credentials private)
- Personal machine paths, `local.properties`, or build logs (`firebase-debug.log`, `.build-outputs/`, `build/`)

Check `.gitignore` to ensure generated artifacts and secrets are excluded before your initial commit.

---

## Current Scope & Known Limitations

- **Android First**: This repository contains the native Android app (with adaptive tablet/desktop layouts on Android/ChromeOS). Separate native iOS, Windows, macOS, and Linux clients are not included in this repository.
- **Separate Admin Dashboard & Email Backend**: A standalone web-based Developer/Admin Dashboard and server-side transactional email delivery service (for real email verification links, password resets, and global user management) are not included in this Android repo and must be deployed separately.
- **Live Data Sources**: Remote jobs, news, Wikipedia summaries, crypto prices, FX rates, and Bible passages rely on public third-party APIs; availability and rate limits depend on those upstream services. Offline features continue to work without connectivity.
- **Voice Packs**: Regional accent synthesis requires matching voice packs installed on the user's Android TTS engine; otherwise Android falls back to the closest installed voice for that language.
- **Confirmation Code Onboarding**: The current in-app onboarding confirmation code flow verifies locally inside the app until connected to a live email delivery backend.

---

## Google Play Release

See [`GOOGLE_PLAY_PUBLISH_GUIDE.md`](GOOGLE_PLAY_PUBLISH_GUIDE.md) for store listing metadata, Data Safety answers, signing steps, and the Google Play Console rollout checklist.

---

## Contributing

1. Fork the repository and create a feature branch (`git checkout -b feature/your-feature`).
2. Follow Kotlin and Jetpack Compose best practices, keeping changes modular and respecting the privacy and permission rules above.
3. Run `./gradlew :app:testDebugUnitTest` and verify the app builds cleanly before opening a pull request.
4. Never commit secrets, keystores, or personal data.

---

## License

*Add your chosen license here (e.g., MIT, Apache 2.0, or Proprietary).*
