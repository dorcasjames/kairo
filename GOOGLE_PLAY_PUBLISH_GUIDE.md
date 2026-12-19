# KAIRO — Google Play Store Public Release Guide & Launch Checklist

This document provides complete instructions for migrating **Kairo** (`com.global.kairo.assistant.kxyzpn`) from development to public distribution on the official Google Play Console.

---

## 1. Store Listing Metadata

### App Name
* **Kairo** (Max 30 characters, clean and professional).

### Short Description (Max 80 characters)
* Universal personal AI assistant, voice interaction, Web3 jobs & cyber bounties.

### Full Description (Max 4,000 characters)
**Kairo** is an advanced, universal personal AI digital assistant designed to help users learn, work, manage daily tasks, access career opportunities, and interact with their devices seamlessly.

#### Key Features:
* **Professional Voice & Speech AI**: Natural Text-to-Speech and speech recognition with support for global languages and regional accents (British, American, Nigerian, European, Asian, etc.).
* **Web3 Jobs & Cyber Security Bounties**: Live discovery of Web3 smart contract roles, security audit bounties (Immunefi, HackerOne), tech grants, and international scholarships.
* **Vision Eye Accessibility**: Real-time camera visual analysis, text reading, and accessibility guidance for low-vision users.
* **Financial Intelligence & Education**: Live crypto market data, FX rates, 12 education subjects, flashcards, quizzes, and personal career coaching.
* **Offline-First & Local Memory**: Secure local knowledge vault, offline tasks, reminders, alarms, and zero-financial-data privacy.
* **Device Control & Background Readiness**: Manage Wi-Fi, Bluetooth, flashlight, volume, storage cleaning, and status bar background execution.

---

## 2. Google Play Console Setup & Migration

1. **Create Developer Account**: Register at [Google Play Console](https://play.google.com/console) with your organization or developer identity ($25 one-time registration fee).
2. **Create New App**:
   * App name: **Kairo**
   * Default language: English (en-US)
   * App type: Apps
   * Pricing: Free (or Paid)
3. **Package Name**: Ensure `com.global.kairo.assistant.kxyzpn` is registered in your Play Console project.

---

## 3. Production Signing & Android App Bundle (AAB)

To generate a production-ready Android App Bundle (`.aab`) signed with your upload key:

1. **Generate Upload Keystore** (if not using Play App Signing):
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. **Configure Environment Variables** in your CI/CD or build environment:
   * `KEYSTORE_PATH=/path/to/my-upload-key.jks`
   * `STORE_PASSWORD=your_store_password`
   * `KEY_PASSWORD=your_key_password`
3. **Build Release AAB via Gradle**:
   ```bash
   ./gradlew bundleRelease
   ```
   The output AAB will be located at `app/build/outputs/bundle/release/app-release.aab`.

---

## 4. Privacy Policy & Data Safety Declarations

### Privacy Policy URL
* Must be hosted publicly (e.g., GitHub Pages or your website). State clearly:
  * Kairo collects only necessary user registration details (Name, Email).
  * **Zero Financial Records Policy**: Kairo explicitly does not collect, store, or process bank accounts, credit cards, or financial credentials.
  * Local memory and vault data remain private on the user's device.

### Data Safety Form Answers
* **Data Collection**: Personal info (Name, Email address).
* **Data Security**: Encrypted in transit via HTTPS / TLS. Account deletion mechanism provided in-app.
* **Permissions Used**:
  * `INTERNET`: Required for AI queries, Web3 jobs, and news/market feeds.
  * `RECORD_AUDIO`: Voice commands and speech-to-text.
  * `CAMERA`: Vision Eye visual analysis and flashlight control.
  * `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`: Emergency SOS location sharing (only when triggered by user).
  * `USE_BIOMETRIC`: Owner voice & biometric lock protection.
  * `POST_NOTIFICATIONS`: Background readiness and task reminders.

---

## 5. Testing & Rollout Strategy

1. **Internal Testing**: Upload `app-release.aab` to Play Console Internal Testing track and add tester emails.
2. **Closed Testing**: Expand to Beta testers to gather real-world telemetry and crash reports.
3. **Production Release**: Submit for Google Play review and publish to global production.
