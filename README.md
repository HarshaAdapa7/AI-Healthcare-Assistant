# AarogyaSathi — AI Healthcare Assistant

An offline-first, trilingual (**English, Telugu, Hindi**) Android healthcare companion built with **Kotlin, Jetpack Compose, Material 3, Room SQLite, and Supabase**.

## Key Features
- **Emergency SOS (Offline-Ready)**: 1-tap `108` ambulance & `112` national emergency dialing, live GPS SMS alert to emergency contacts, nearest trauma hospital lookup, and offline first-aid guides with video tutorials.
- **Reliable Medication Reminders**: `AlarmManager.setExactAndAllowWhileIdle` + `BootReceiver` recovery, plus an **Alarm Reliability Guard** that checks `canScheduleExactAlarms()` and battery optimization exemptions so OEM battery killers don't silence doses.
- **Adherence Tracking & Caregiver Loop**: Pure-Kotlin compliance %, daily streak tracking, and 1-tap caregiver check-in SMS alerts.
- **Multilingual AI & Voice Assistant**: Offline rule-based reminder/first-aid agent and voice-driven agentic assistant with optional Gemini API integration.
- **Hospital Locator & Routing**: Filterable facility discovery (Government, Private, Emergency, High Rated, Nearest), distance/travel estimates, and Google Maps handoff.
- **Medical Reports Vault & Supabase Sync**: Local offline cache + bidirectional Supabase PostgreSQL sync (`patient_profiles`, `medications`, `appointments`, `checkups`, `medical_reports`) protected by owner-only Row Level Security (RLS) and **Android Keystore AES-256-GCM** encrypted session persistence.
- **Doctor Portal**: Authenticated Supabase Auth portal for reviewing and managing appointment requests.

## Tech Stack
- **Android**: Kotlin `2.2.10`, Jetpack Compose, Material 3, AGP `9.1.1`, `minSdk 24`, `targetSdk 36`, `compileSdk 36.1`
- **Local Data & Security**: Room `2.7.0`, SharedPreferences, Android Keystore AES-256-GCM
- **Backend**: Supabase (PostgreSQL + Auth + RLS + Edge Functions)
- **Networking**: OkHttp, Retrofit, Moshi
- **Testing**: JUnit 4, Kotlinx Coroutines Test, Robolectric

## Setup
1. Copy `.env.example` to `.env` and fill in your own values (`.env` is gitignored):
   ```properties
   GEMINI_API_KEY=your_gemini_key
   GOOGLE_MAPS_API_KEY=your_maps_key
   SUPABASE_URL=https://your-project.supabase.co
   SUPABASE_ANON_KEY=your_publishable_key
   ```
2. Run [`supabase/schema.sql`](supabase/schema.sql) in your Supabase SQL Editor to create all tables, indexes, and RLS policies.
3. Optional: Deploy [`supabase/functions/gemini-proxy/index.ts`](supabase/functions/gemini-proxy/index.ts) with `GEMINI_API_KEY` stored as a Supabase secret so no Gemini key ships in the APK.
4. Generate a local `debug.keystore` (gitignored):
   ```powershell
   keytool -genkeypair -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
   ```
5. Build & test:
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```

## Documentation
Architecture decisions, product research, security reviews, testing reports, and roadmap live in [`docs/`](docs/).

## Safety Disclaimer
AarogyaSathi is a non-diagnostic healthcare navigation and reminder assistant. It does not diagnose medical conditions or prescribe medications. In an emergency, dial **108** or **112** immediately.
