# AarogyaSathi — AI Healthcare Assistant

An offline-first, trilingual (**English, Telugu, Hindi**) Android healthcare companion built with **Kotlin, Jetpack Compose, Material 3, Room SQLite, and Supabase**.

## Key Features
- **Medication Safety Shield (Offline Clinical Engine)**: Real-time detection of allergy cross-reactivity (e.g., Penicillin vs Amoxicillin), duplicate active ingredients (e.g., Dolo 650 + Crocin), drug-drug interactions (Aspirin/Warfarin/NSAIDs, duplicate ARBs), and absorption-timing conflicts (Levothyroxine + PPIs) in **English, Telugu, and Hindi**.
- **Red-Flag Emergency Triage Engine**: Non-diagnostic WHO/ICMR-aligned urgency classifier (`CRITICAL_CALL_108`, `URGENT_ER_NOW`, `SEE_DOCTOR_24H`, `SELF_CARE_FIRST_AID`) inside the AI Assistant with 1-tap **Call 108**, **GPS SOS SMS**, and nearest trauma center routing.
- **1-Tap Shareable Doctor Visit Brief**: Generates a structured clinical handoff summarizing demographics, allergies, active medications, live safety alerts, adherence %, flagged abnormal labs, and upcoming visits via Android's native Share Sheet.
- **Emergency SOS (Offline-Ready)**: 1-tap `108` ambulance & `112` national emergency dialing, live GPS SMS alert to emergency contacts, nearest trauma hospital lookup, and offline first-aid guides with video tutorials.
- **Reliable Medication Reminders & Adherence**: `AlarmManager.setExactAndAllowWhileIdle` + `BootReceiver` recovery, **Alarm Reliability Guard** (exact-alarm & battery-optimization checks), compliance %, daily streak tracking, and 1-tap caregiver check-in SMS.
- **Hospital Locator & Routing**: Filterable facility discovery (Government, Private, Emergency, High Rated, Nearest), distance/travel estimates, and Google Maps handoff.
- **Medical Reports Vault & Supabase Sync**: Local offline cache + bidirectional Supabase PostgreSQL sync (`patient_profiles`, `medications`, `appointments`, `checkups`, `medical_reports`) + `caregiver_alerts` & non-PHI `triage_events`, protected by owner-only RLS and **Android Keystore AES-256-GCM** encrypted session persistence.
- **Doctor Portal**: Authenticated Supabase Auth portal for reviewing and managing appointment requests.

## Backend Edge Functions (`supabase/functions/`)
- `gemini-proxy`: Server-side JWT-authenticated Gemini API proxy (keeps `GEMINI_API_KEY` off the APK).
- `caregiver-alert`: Records missed-dose escalations in `caregiver_alerts` and relays to optional webhook/SMS providers.
- `triage-audit`: Logs anonymous, non-PHI urgency tier telemetry (`triage_events`).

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
