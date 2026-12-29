<div align="center">

# AarogyaSathi — AI-Powered Smart Healthcare Assistant

**Offline-first, trilingual (English • తెలుగు • हिंदी) healthcare navigation, clinical safety, medication adherence, and Rural 2G Keypad AI Calling.**

*Built for **NEXRISE 2026 — Global AI & Innovation Hackathon** (Problem Statement #1: AI-Powered Smart Healthcare Assistant)*

![Tests](https://img.shields.io/badge/Unit%20%26%20UI%20Tests-34%2F34%20Passing-10B981?style=for-the-badge)
![Security](https://img.shields.io/badge/Supabase%20Security%20Lints-0-0D9488?style=for-the-badge)
![Languages](https://img.shields.io/badge/Languages-EN%20%7C%20TE%20%7C%20HI-2563EB?style=for-the-badge)
![Platform](https://img.shields.io/badge/Android-SDK%2024–36%20%7C%20Compose-1E293B?style=for-the-badge)

[**Live Interactive Showcase**](https://harshaadapa7.github.io/AI-Healthcare-Assistant/) · [**Pitch Deck (PDF)**](submission/AarogyaSathi_NEXRISE_2026_Deck.pdf) · [**Pitch Deck (PPTX)**](submission/AarogyaSathi_NEXRISE_2026_Deck.pptx) · [**Demo Video Script**](submission/DEMO_VIDEO_SCRIPT.md) · [**Submission Details**](submission/SUBMISSION_PACKAGE.md)

</div>

---

## Why AarogyaSathi Wins

Over **70% of India's rural population** faces language barriers, spotty mobile data, delayed hospital routing, and unsafe self-medication — and **hundreds of millions still rely on 2G keypad phones**. Existing healthcare apps assume smartphones, English literacy, and constant broadband.

**AarogyaSathi closes that gap with 5 genuinely differentiated pillars:**

1. **Gramin AI Keypad Call (Rural 2G IVR Showcase)** — Toll-free feature-phone concept inside the app (`1800-108-7284`, *Showcase Simulator*). Press DTMF digits (`1`–`9`, `*`, `0`, `#`) with audible tones or speak naturally in **EN / తెలుగు / हिंदी** to book real appointment slots (`AS-XXXX` token + shareable 2G SMS receipt), set daily medicine reminders, locate nearest government hospitals, or escalate to `108`.
2. **Offline Medication Safety Shield** — Deterministic clinical rule engine running 100% locally (zero API cost, zero latency): catches **allergy cross-reactivity** (e.g., Penicillin vs Amoxicillin), **duplicate active ingredients** (Dolo 650 + Crocin), **drug-drug interactions** (NSAIDs/Warfarin/duplicate ARBs), and **absorption spacing conflicts** (Levothyroxine + PPIs).
3. **Non-Diagnostic Red-Flag Emergency Triage** — WHO/ICMR-aligned 4-tier urgency classifier (`CRITICAL_CALL_108`, `URGENT_ER_NOW`, `SEE_DOCTOR_24H`, `SELF_CARE_FIRST_AID`) with instant 1-tap **Call 108**, **Live GPS SOS SMS**, and nearest trauma center routing — works 100% offline.
4. **Live Google Maps + Gemini Navigation Stack** — Powered by **Places API (New)** (`v1/places:searchNearby`), **Routes API (New)** (`directions/v2:computeRoutes`, `TRAFFIC_AWARE` ETA & polyline decoding), and **Gemini 3.5 Flash Lite → 3.5 Flash failover** grounded strictly in real nearby hospital data (no fabricated names or phone numbers).
5. **1-Tap Doctor Visit Brief & Caregiver Adherence Loop** — Exact-alarm reminders (`AlarmManager.setExactAndAllowWhileIdle` + `BootReceiver` + Alarm Reliability Guard), real adherence % & streak tracking, 1-tap caregiver SMS check-in, and a shareable structured clinical handoff brief.

---

## Verified Live Screenshots (Android Emulator • Visakhapatnam GPS)

| Home & Rural Keypad Card | Gramin IVR Booking + 2G SMS | Live Telugu IVR (`Key 9`) |
|---|---|---|
| <img src="docs/screenshots/01_home_rural_ivr.png" width="230" alt="Home screen with Rural Keypad AI Call card"/> | <img src="docs/screenshots/02_gramin_ivr_booked.png" width="230" alt="Rural IVR booking confirmation AS-2674 with SMS receipt"/> | <img src="docs/screenshots/03_gramin_ivr_telugu.png" width="230" alt="Rural IVR switched to Telugu"/> |

| Live Places API (New) Hospitals | Live Routes API (New) Traffic ETA | Live Gemini 3.5 Flash Lite AI |
|---|---|---|
| <img src="docs/screenshots/04_live_places_hospitals.png" width="230" alt="Live Google Places API (New) hospitals"/> | <img src="docs/screenshots/05_live_routes_eta.png" width="230" alt="Live traffic-aware ETA"/> | <img src="docs/screenshots/06_live_gemini_ai.png" width="230" alt="Live Gemini pediatric recommendations"/> |

| Emergency Triage (`Call 108`) | Medication Adherence & Guard | Supabase Auth & Cloud Sync |
|---|---|---|
| <img src="docs/screenshots/07_emergency_triage_108.png" width="230" alt="Critical Call 108 triage card"/> | <img src="docs/screenshots/08_medication_adherence.png" width="230" alt="Medication adherence and reliability guard"/> | <img src="docs/screenshots/09_supabase_cloud_sync.png" width="230" alt="Supabase Cloud Sync"/> |

| Voice-First Telugu Home (`🔊` Guide) | Voice-First AI Chat (Auto-Read & Mic) |
|---|---|
| <img src="docs/screenshots/10_voice_first_home.png" width="230" alt="Telugu Voice-First Home with Audio Guide and Speak AI"/> | <img src="docs/screenshots/11_voice_first_ai_chat.png" width="230" alt="Voice-First AI Chat with Auto-Read toggle, Listen chip, and inline Mic"/> |

---

## System Architecture

```mermaid
flowchart LR
    U["Patient / Rural Caller<br/>(EN • తెలుగు • हिंदी)"] --> UI["Jetpack Compose UI<br/>+ Gramin IVR Showcase"]
    UI --> LOCAL["Offline-First Core<br/>Room DB • Exact Alarms<br/>Safety Shield • Triage Engine"]
    UI --> GMAPS["Google Maps Platform<br/>Places API (New) • Routes API (New)"]
    UI --> AI["AI Orchestrator<br/>On-Device Agent • GeminiApiClient"]
    AI -->|"Signed-in (JWT)"| PROXY["Supabase Edge Function<br/>gemini-proxy (verify_jwt)"]
    PROXY --> GEM["Gemini 3.5 Flash Lite<br/>→ 3.5 Flash Failover"]
    LOCAL <-->|"AES-256-GCM Session<br/>Bidirectional Sync"| SB["Supabase Postgres 17<br/>8 RLS Tables • 0 Security Lints"]
    UI -.->|"Best-effort, Non-PHI"| AUDIT["Edge Functions<br/>triage-audit • caregiver-alert"]
    AUDIT --> SB
```

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Mobile App** | Kotlin `2.2.10`, Jetpack Compose, Material 3, AGP `9.1.1`, `minSdk 24` → `targetSdk 36` |
| **Offline Data & Alarms** | Room SQLite `2.7.0`, DataStore/SharedPreferences, `AlarmManager`, `BootReceiver`, `ToneGenerator`, Android TTS & SpeechRecognizer |
| **AI & Clinical Engines** | Gemini `3.5-flash-lite` → `3.5-flash`, deterministic `MedicationSafetyEngine`, WHO/ICMR `EmergencyTriageEngine`, `OnDeviceHealthcareAgent`, `RuralIvrEngine` |
| **Maps & Routing** | Google Places API (New) `v1/places:searchNearby`, Google Routes API (New) `directions/v2:computeRoutes` (`TRAFFIC_AWARE` + encoded polyline decoder) |
| **Backend & Security** | Supabase PostgreSQL 17 (8 tables, owner-only RLS, **0 security advisor lints**), Supabase Auth, 3 Deno Edge Functions (`verify_jwt: true`), Android Keystore **AES-256-GCM** session store, hardened cloud backup exclusions |
| **Networking & Testing** | OkHttp, Retrofit, Moshi, JUnit 4, Coroutines Test, Robolectric (`34/34` passing tests across 8 suites) |

---

## Security & Honest Prototype Disclosures

- **Zero Secrets in Git**: `.env`, `local.properties`, and `debug.keystore` are gitignored; API keys pass via headers (`x-goog-api-key`, `apikey`), never query strings.
- **Database Hardening**: All 7 patient/telemetry tables enforce owner-only Row Level Security (`TO authenticated`, `(select auth.uid()) = user_id`). All 3 Edge Functions enforce JWT auth (`HTTP 401` when unauthenticated).
- **Non-PHI Telemetry**: `triage-audit` stores only urgency tier, language code, and red-flag count — never raw symptom text or diagnoses.
- **Transparent Demo Boundaries**:
  - **Gramin AI Keypad Call (`1800-108-7284`)** is clearly labeled inside the app as an **Interactive Showcase Simulator** — it does not claim a live PSTN/telecom trunk. However, all bookings, reminders, hospital lookups, DTMF tones, TTS speech, and `108` escalations execute against the **real** Room DB, alarms, and live Places data. Replacing the simulator entry with an Exotel/Twilio webhook connects the exact same backend state machine to real 2G calls.
  - Production release hardening keeps `GEMINI_API_KEY` solely in Supabase Edge Function Secrets via `gemini-proxy` (debug builds include `.env` fallback for signed-out local demos).
  - Document upload prescription OCR is a roadmap item (current flow focuses on structured report caching, safety shielding, and doctor brief export).

---

## Quick Start

1. Clone the repo and copy `.env.example` → `.env` (never commit `.env`):
   ```properties
   GEMINI_API_KEY=your_gemini_key
   GOOGLE_MAPS_API_KEY=your_maps_key
   SUPABASE_URL=https://your-project.supabase.co
   SUPABASE_ANON_KEY=your_publishable_key
   ```
2. Apply [`supabase/schema.sql`](supabase/schema.sql) and [`supabase/migrations/20261228_safety_and_caregiver_tables.sql`](supabase/migrations/20261228_safety_and_caregiver_tables.sql) to your Supabase project.
3. Generate a local `debug.keystore` (gitignored):
   ```powershell
   keytool -genkeypair -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
   ```
4. Build & run all 34 tests:
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```

---

## Author & Safety Disclaimer

**Author**: Harsha Adapa · [GitHub Repository](https://github.com/HarshaAdapa7/AI-Healthcare-Assistant)

> **Clinical Safety Disclaimer**: AarogyaSathi is strictly a **non-diagnostic** healthcare navigation, adherence, and emergency-escalation assistant. It does not diagnose medical conditions or prescribe treatments. In any medical emergency, dial **108** (Ambulance) or **112** (National Emergency) immediately.
