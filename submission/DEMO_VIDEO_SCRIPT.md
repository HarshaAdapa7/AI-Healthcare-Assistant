# AarogyaSathi — Advanced Multi-Presenter Demo Video Script (NEXRISE 2026)

**Video File:** `submission/AarogyaSathi_NEXRISE_2026_Demo.mp4` (`1920×1080`, 30fps, H.264 + AAC Stereo, 3 neural presenter voices + ambient keynote score)  
**Hackathon:** **NEXRISE 2026 — Global AI & Innovation Hackathon** (Organized by Infinity Rise)  
**Problem Statement:** #1 — *AI-Powered Smart Healthcare Assistant*  
**Judging Alignment:** Innovation & Creativity (30%) • Technical Implementation (25%) • Real-World Impact (20%) • Feasibility & Scalability (15%) • Presentation & Demo (10%)

---

## Scene-by-Scene Script & Storyboard

### Scene 1 — Opening Keynote & Vision *(Presenter 1 — Team Lead)*
- **Visual:** Dark keynote hero backdrop, `NEXRISE 2026 • Global AI & Innovation Hackathon`, **AarogyaSathi** title, dual live phone frames (`Home` + `Gramin IVR Booking AS-2674`), **all 3 circular team portraits**.
- **Narration:**
  > "Welcome to NEXRISE 2026. Organized by Infinity Rise, this global challenge asks one bold question: how can AI deliver reliable healthcare to everyone? Meet AarogyaSathi — an offline-first, trilingual healthcare assistant built for smartphones, and for the hundreds of millions of rural citizens who still rely on basic 2G keypad phones."

### Scene 2 — The Real-World Crisis *(Presenter 2 — AI & Backend)*
- **Visual:** 4 stark pillar cards — *01 2G Keypad Phone Exclusion*, *02 Language & Literacy Gap*, *03 Connectivity & Emergency Delay*, *04 Preventable Medication Errors*.
- **Narration:**
  > "Today's healthcare apps silently leave rural families behind for four critical reasons. Basic 2G feature phones cannot install apps or browse data. English-only medical jargon alienates Telugu and Hindi speakers. Cloud-only tools stall during emergencies in low-signal villages. And preventable medication errors happen every day when patients mix brand names or lose alarms to aggressive battery savers."

### Scene 3 — Signature Innovation (30%): Gramin AI Keypad Call *(Presenter 1 — Team Lead)*
- **Visual:** `Home + Rural Keypad AI card` → `Confirmed Token AS-2674 + 2G SMS Receipt` for **Lotus Hospitals For Women & Children, Visakhapatnam**.
- **Narration:**
  > "Our flagship innovation for NEXRISE 2026 is Gramin AI Keypad Call — clearly labeled inside the app as an interactive showcase simulator. With real audible DTMF dial-pad tones and natural voice, a rural caller simply presses 1 to book a doctor slot, 2 for Pediatrics, and 1 for 9:30 AM. Our engine queries verified nearby hospitals, saves a real appointment into the local Room database with token AS-2674, and generates a compact 2G SMS receipt preview ready to share."

### Scene 4 — Instant Regional Access: Key [9] → తెలుగు *(Presenter 3 — Mobile & Rural UX)*
- **Visual:** Live Telugu IVR screen showing dynamic menu chips (`[1] స్లాట్ • [2] మందులు • [3] ఆసుపత్రి • [4] 108`) + path to Exotel/Twilio SIP webhook.
- **Narration:**
  > "Accessibility means meeting people in their own language. Mid-call, pressing key 9 switches the entire AI helpline instantly between English, Telugu, and Hindi — updating spoken voice prompts and interactive menu chips live, while preserving the patient's confirmed booking receipt. Replacing our simulator trigger with a single Exotel or Twilio SIP webhook connects this exact state machine to real 2G calls at national scale."

### Scene 5 — Voice-First Experience for Non-Literate & Elderly Users *(Presenter 3 — Mobile & Rural UX)*
- **Visual:** New verified screenshots — `Home` with **1-tap Audio Guide (`🔊`) & `మాట్లాడండి` Speak AI button**, and `AI Chat` with **`వినిపించు` Auto-Read-Aloud toggle**, **`వినండి` Listen chip**, and **inline `🎤 Mic` button**.
- **Narration:**
  > "For users who cannot read or type, AarogyaSathi is built Voice-First. On the Home screen, a one-tap Audio Guide speaks every button aloud, and Speak AI opens live voice control supporting 21 actions in English, Telugu, and Hindi. Inside AI Chat and Emergency Triage, an Auto-Read-Aloud toggle speaks every reply automatically, paired with a Listen button under every message and an inline microphone right beside the chat box — so nobody ever has to type during a health concern."

### Scene 6 — Live Google Maps & Grounded Gemini AI *(Presenter 2 — AI & Backend)*
- **Visual:** Triple live phone showcase — `15 Live Vizag Hospitals (Places New)`, `Traffic ETA (Routes v2)`, `Live Bold Telugu Gemini 3.5 Flash Lite`.
- **Narration:**
  > "For smartphone users, AarogyaSathi runs zero-hallucination live navigation. Google Places API New retrieves 15 verified hospitals around Visakhapatnam with ratings, 24-hour status, and phone numbers. Google Routes API version 2 calculates live traffic-aware Drive, Two-Wheeler, and Walking ETAs. And Gemini 3.5 Flash Lite — with automatic 3.5 Flash failover — responds in crisp native Telugu or English, grounded strictly in real nearby hospital data."

### Scene 7 — Offline Clinical Safety & 108 Triage *(Presenter 3 — Mobile & Rural UX)*
- **Visual:** `CRITICAL: Call 108 Immediately` live card + 4-tier WHO/ICMR urgency ladder + Medication Safety Shield (`$0/check`, 100% offline).
- **Narration:**
  > "In a medical emergency, every second counts. Our WHO and ICMR aligned Red-Flag Triage Engine runs completely offline with zero diagnosis claims — classifying symptoms into four urgency tiers and surfacing one-tap Call 108, live GPS SOS SMS, and the nearest emergency hospital. Alongside it, our deterministic Medication Safety Shield checks allergy cross-reactivity, duplicate active ingredients like Dolo 650 plus Crocin, drug interactions, and absorption timing — all at zero API cost."

### Scene 8 — Continuity of Care & Encrypted Sync *(Presenter 1 — Team Lead)*
- **Visual:** `Adherence + Alarm Reliability Guard` + clean `Patient Profile & Supabase Cloud Sync`.
- **Narration:**
  > "Beyond emergencies, AarogyaSathi protects daily continuity of care. Exact alarms with BootReceiver recovery are guarded by our Alarm Reliability Guard, which catches restricted battery settings before a dose is missed. Patients track real compliance percentages and streaks, send one-tap caregiver check-in messages, export a structured Doctor Visit Brief, and sync bidirectionally with Supabase using Android Keystore AES-256-GCM encrypted sessions."

### Scene 9 — Architecture, Security & Verified Proof *(Presenter 2 — AI & Backend)*
- **Visual:** 4 giant glowing KPI cards (`34/34 Tests`, `0 Security Lints`, `HTTP 401 Enforced`, `24.1 MB APK`) + 3-layer architecture flow.
- **Narration:**
  > "Every number in this demo is verified, never mocked. Under the hood: Kotlin and Jetpack Compose, Room SQLite, and Supabase Postgres 17 with 8 tables protected by owner-only Row Level Security and zero security advisor lints. Three JWT-verified Deno Edge Functions keep API keys server-side and reject unauthenticated calls with HTTP 401. Our compact 24 megabyte APK passes all 34 automated tests across 8 suites with zero failures."

### Scene 10 — Impact, Vision & Closing *(Presenter 1 — Team Lead)*
- **Visual:** Closing quote, **all 3 circular team portraits**, GitHub repository URL, non-diagnostic safety badge, *"Thank You, NEXRISE 2026 Judges!"*.
- **Narration:**
  > "Healthcare accessibility should never depend on owning a smartphone, speaking English, or having 5G. With zero-cost offline safety engines and a clear path to real telecom IVR and ABDM integration, AarogyaSathi is built for real lives and ready to scale. Thank you, NEXRISE 2026 judges!"
