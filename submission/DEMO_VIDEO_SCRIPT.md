# AarogyaSathi — 3-Minute Winning Demo Video Script (NEXRISE 2026)

**Target length:** `2:45 – 3:00`  
**Resolution:** `1080p` landscape (record emulator on left, pitch deck/title card optional intro)  
**GPS Tip:** Set emulator GPS to **Visakhapatnam (`lon=83.3150, lat=17.7214`)** before recording so live hospitals (`Lotus Hospitals`, `Rainbow Children's Hospital`, `King George Hospital`) display realistic distances!

---

## Scene 1 — Hook & Real-World Problem (`0:00 – 0:25`)
- **On Screen:** Slide 1 (`AarogyaSathi`) → cut immediately to live **Home Screen** (`Live GPS Active: Ram Nagar, Visakhapatnam`).
- **Voiceover:**
  > "Over 70% of rural India faces language barriers, unreliable internet, and unsafe self-medication — and hundreds of millions still carry basic 2G keypad phones that can't install any healthcare app. Meet **AarogyaSathi** — an offline-first, trilingual AI healthcare assistant built for smartphones **and** keypad phones."

## Scene 2 — Signature Innovation: Gramin AI Keypad Call / 2G IVR (`0:25 – 1:10`)
- **Tap Sequence:** Tap **Rural Keypad AI Call (`IVR DEMO`)** → Tap green **Call AI** → Press `1` (Book Slot) → Press `2` (Pediatrics) → Press `1` (Morning `09:30 AM`) → Show green banner **`Booked & Saved to App • Token AS-XXXX`** and **2G Keypad SMS Receipt** → Press `9` (instant switch to **తెలుగు**!).
- **Voiceover:**
  > "First, our flagship innovation for NEXRISE 2026: **Gramin AI Keypad Call**. Clearly labeled as an interactive showcase simulator, it models a toll-free 2G helpline with real audible DTMF tones and EN/Telugu/Hindi voice. Watch me press 1 to book a slot, 2 for Pediatrics, and 1 for 9:30 AM tomorrow. Behind the scenes, it queries our live hospital list, saves a **real** appointment into Room DB with token `AS-XXXX`, and builds a 2G SMS receipt for a basic keypad phone. Now watch me press **9** — the entire call switches instantly to **Telugu**. With one webhook adapter, this connects directly to Exotel or Twilio for real rural 2G calls."

## Scene 3 — Live Places API (New), Routes API v2 & Grounded Gemini (`1:10 – 1:50`)
- **Tap Sequence:** Back to Home → scroll to **Nearby Medical Services (15)** → tap **Directions** on `Rainbow Children's Hospital` (show live `DRIVE`, `TWO_WHEELER`, `WALK` traffic-aware ETAs) → tap **AI tab** → switch to **Hospital Guide** → ask `"Best hospital near me for child care"`.
- **Voiceover:**
  > "For smartphone users, AarogyaSathi runs live **Google Places API (New)** — pulling 15 real verified hospitals around Visakhapatnam with ratings and 24/7 status. Tapping Directions calls **Google Routes API v2** for live traffic-aware Drive, Two-Wheeler, and Walk ETAs. And in Hospital Guide, **Gemini 3.5 Flash Lite** — with automatic 3.5 Flash failover — answers strictly from real nearby hospital names, distances, and phone numbers, never hallucinating facilities."

## Scene 4 — Offline Clinical Safety: Emergency Triage & Medication Shield (`1:50 – 2:25`)
- **Tap Sequence:** Stay in **AI tab** → type `"chest pain and sweating"` → show immediate **CRITICAL: Call 108 Immediately** triage card with `Call 108` & `SOS SMS` buttons → open **Medications** (`+ Medicine` / Home card) → show **Adherence %**, **Alarm Reliability Guard**, and **Medication Safety Shield**.
- **Voiceover:**
  > "When lives are on the line, you can't wait on the cloud. Typing 'chest pain' triggers our offline, non-diagnostic **WHO/ICMR-aligned Emergency Triage Engine** with one-tap **Call 108**, live GPS SOS SMS, and the nearest emergency hospital. In Medications, our **Safety Shield** deterministically flags allergy conflicts, duplicate active ingredients like Dolo 650 plus Crocin, and drug interactions — all at zero API cost — while our **Alarm Reliability Guard** prevents Android battery savers from silently killing reminders."

## Scene 5 — Security, Verification & Closing Impact (`2:25 – 2:55`)
- **On Screen:** Open **Profile** (Supabase Cloud Sync) → quick cut to Slide 8 (Architecture) & Slide 10 (Verified Metrics: `34/34 tests`, `0 security lints`, `HTTP 401` on all Edge Functions) → Slide 12.
- **Voiceover:**
  > "Under the hood, AarogyaSathi syncs with **Supabase Postgres 17** across 8 tables protected by owner-only Row Level Security with **zero security advisor lints**, **3 JWT-verified Edge Functions**, **Android Keystore AES-256-GCM** encrypted sessions, and **34 out of 34 passing automated tests** in a compact 24 MB APK. Because healthcare accessibility should never depend on owning a smartphone, speaking English, or having 5G. Thank you, NEXRISE 2026 judges!"

---

### Quick Recording Checklist
- [ ] Phone/emulator Do Not Disturb ON (no stray pop-ups)
- [ ] GPS set to Visakhapatnam (`83.3150, 17.7214`)
- [ ] Audio level checked (speaker audio audible for DTMF beeps & TTS!)
- [ ] Upload as **Unlisted YouTube** or **Google Drive (Anyone with link can view)**
- [ ] Paste link into NEXRISE 2026 portal + `README.md`
