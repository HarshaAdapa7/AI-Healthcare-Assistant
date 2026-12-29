# NEXRISE 2026 — Official Submission Package (Copy-Paste Ready)

## 1. Project Title
**AarogyaSathi — Offline-First Trilingual AI Healthcare Assistant & Rural 2G Keypad Calling**

## 2. Selected Problem Statement
**Problem Statement #1: AI-Powered Smart Healthcare Assistant**

## 3. GitHub Repository & Live Links
- **Live Interactive Web Showcase (with playable 2G IVR DTMF demo, 1080p video, screenshots & deck downloads):** https://harshaadapa7.github.io/AI-Healthcare-Assistant/
- **GitHub Repository:** https://github.com/HarshaAdapa7/AI-Healthcare-Assistant
- **Live Backend (Supabase Edge Functions, JWT-protected):** https://fxtidozakkhkgpjtlcbd.supabase.co

## 4. Short Pitch / Tagline (1–2 lines)
An offline-first, trilingual (**English, తెలుగు, हिंदी**) Android healthcare companion combining live hospital routing, grounded Gemini AI, offline medication safety checks, WHO/ICMR-aligned `108` emergency triage, and a **Rural 2G Keypad AI Call (IVR)** showcase so even citizens without smartphones can book slots and access safe care.

## 5. Full Project Description (Portal Body)
**The Problem:**
Rural and semi-urban families face four major barriers to timely healthcare: (1) hundreds of millions rely on **2G keypad phones** with no app or broadband access, (2) English-heavy health apps alienate regional-language users, (3) cloud-only tools fail during emergencies in low-connectivity zones, and (4) patients experience preventable medication errors from duplicate active ingredients, allergy conflicts, or missed doses.

**Our Solution — AarogyaSathi:**
AarogyaSathi is a production-minded, offline-first Android healthcare assistant engineered for genuine real-world impact across **English, Telugu (తెలుగు), and Hindi (हिंदी)**:

1. **Gramin AI Keypad Call (Rural 2G IVR Showcase):** Inside the app, judges can launch a toll-free feature-phone call showcase (`1800-108-7284`, *clearly labeled Interactive Showcase Simulator*). Using real audible **DTMF keypad tones (`1`–`9`, `*`, `0`, `#`)** or **natural voice commands**, callers book real doctor appointment slots (persisted to Room DB with `AS-XXXX` token and shareable **2G SMS receipt preview**), set daily medication reminders, find the nearest government hospital, switch languages mid-call (`Key 9`), or escalate emergencies to `108`.
2. **Offline Medication Safety Shield:** A deterministic local rule engine catches **allergy cross-reactivity** (e.g., Penicillin vs Amoxicillin), **duplicate active ingredients** (Dolo 650 + Crocin), **drug-drug interactions** (Aspirin/Warfarin/NSAIDs), and **absorption-timing conflicts** (Levothyroxine + PPIs) in EN/TE/HI — zero latency, \$0/call.
3. **Non-Diagnostic Red-Flag Emergency Triage Engine:** WHO/ICMR-aligned 4-tier urgency classifier (`CRITICAL_CALL_108`, `URGENT_ER_NOW`, `SEE_DOCTOR_24H`, `SELF_CARE_FIRST_AID`) with instant 1-tap **Call 108**, **Live GPS SOS SMS**, and nearest trauma center routing.
4. **Live Google Maps + Grounded Gemini AI:** Migrated to **Places API (New)** (`v1/places:searchNearby`) and **Routes API (New)** (`directions/v2:computeRoutes`, `TRAFFIC_AWARE` ETA + polyline decoding). **Gemini 3.5 Flash Lite → 3.5 Flash failover** answers strictly from real nearby hospital names, ratings, distances, and phone numbers — never fabricating facilities.
5. **Adherence, Caregiver Loop & 1-Tap Doctor Visit Brief:** Uses Android `AlarmManager.setExactAndAllowWhileIdle` + `BootReceiver`, an **Alarm Reliability Guard** (checks exact-alarm & battery-optimization permissions), real compliance % & streaks, 1-tap caregiver SMS check-in, and a shareable structured clinical handoff brief.
6. **Hardened Cloud Backend (Supabase Postgres 17):** 8 tables with strict **owner-only Row Level Security (0 security advisor lints)**, 3 JWT-verified Deno Edge Functions (`gemini-proxy`, `caregiver-alert`, `triage-audit`, all returning `HTTP 401` unauthenticated), Android Keystore **AES-256-GCM** encrypted session persistence, and hardened cloud auto-backup exclusions.

## 6. Technologies Used
- **Mobile:** Kotlin 2.2.10, Jetpack Compose, Material 3, AGP 9.1.1, Android SDK 24–36
- **Local Storage & Alarms:** Room SQLite 2.7.0, SharedPreferences/DataStore, `AlarmManager`, `BootReceiver`, `ToneGenerator`, Android Text-to-Speech & SpeechRecognizer
- **AI & Clinical Engines:** Google Gemini (`gemini-3.5-flash-lite` → `gemini-3.5-flash`), `RuralIvrEngine`, `MedicationSafetyEngine`, `EmergencyTriageEngine`, `OnDeviceHealthcareAgent`
- **Maps & Routing:** Google Places API (New), Google Routes API (New) with `TRAFFIC_AWARE` ETA and encoded polyline decoding
- **Backend & Security:** Supabase PostgreSQL 17 (8 RLS tables), Supabase Auth, Supabase Deno Edge Functions (`verify_jwt: true`), Android Keystore AES-256-GCM
- **Networking & Testing:** OkHttp, Retrofit, Moshi, JUnit 4, Kotlinx Coroutines Test, Robolectric (`34/34` passing tests across 8 suites)

## 7. Judging Criteria Self-Alignment
| Criterion (Weight) | How AarogyaSathi Delivers |
|---|---|
| **Innovation & Creativity (30%)** | Rural 2G Keypad AI Call (IVR Showcase) + offline deterministic Medication Safety Shield + non-diagnostic 4-tier `108` triage + 1-tap Doctor Visit Brief |
| **Technical Implementation (25%)** | Live Places (New), Routes (New), Gemini failover, 3 JWT-verified Edge Functions (`HTTP 401` unauth), 8 RLS tables (**0 security lints**), AES-256-GCM sessions, **34/34 tests passing** |
| **Real-World Impact (20%)** | Solves language (EN/TE/HI), low-connectivity, emergency delay, medication error, and **2G feature-phone exclusion** barriers across rural India |
| **Feasibility & Scalability (15%)** | \$0/call deterministic offline safety/triage/IVR logic, Flash Lite low token cost, 1-adapter path from IVR Showcase → Exotel/Twilio live SIP trunk, lightweight `24.13 MB` APK |
| **Presentation & Demo (10%)** | Widescreen `.pptx` & `.pdf` decks with **real verified emulator screenshots**, crisp README with architecture diagram, and timed 3-minute live demo script |

## 8. Submission Deliverables Checklist
- [x] Project title and description (this file)
- [x] Selected problem statement (#1: AI-Powered Smart Healthcare Assistant)
- [x] GitHub repository link (`https://github.com/HarshaAdapa7/AI-Healthcare-Assistant`)
- [x] Project presentation — **PPTX**: `submission/AarogyaSathi_NEXRISE_2026_Deck.pptx`
- [x] Project presentation — **PDF**: `submission/AarogyaSathi_NEXRISE_2026_Deck.pdf`
- [x] Working prototype (verified `app-debug.apk`, 24.13 MB, 34/34 tests passing, live emulator captures)
- [x] Project demonstration video — **MP4**: `submission/AarogyaSathi_NEXRISE_2026_Demo.mp4` (`1920×1080`, 30fps, multi-presenter neural narration + ambient score, 3 team portraits) & full script in `submission/DEMO_VIDEO_SCRIPT.md`
- [x] Technologies used (listed above)

## 9. Transparent Disclosures & Open-Source Acknowledgments
- **Gramin AI Keypad Call (`1800-108-7284`)** is honestly labeled inside the app and deck as an **Interactive Showcase Simulator** (no claimed active PSTN/telecom line). All bookings, reminders, hospital lookups, DTMF audio, TTS speech, and `108` actions execute against real Room DB records, alarms, and live Places data.
- **Clinical Safety:** Strictly non-diagnostic navigation and adherence tool; never replaces a licensed clinician.
- **Acknowledgments:** Open-source libraries (AndroidX, Jetpack Compose, Room, OkHttp, Retrofit, Moshi, JUnit, Robolectric), Google Maps Platform, Google Gemini API, and Supabase.
