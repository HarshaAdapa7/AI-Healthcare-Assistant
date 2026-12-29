# Security Review

## Fixed Issues
1. **Legacy hardcoded database credentials removed** from repositories and initialized fresh git history with zero leaked secrets.
2. **Hardcoded Doctor Portal password (`"doc123"`) removed** from `AppViewModel.kt`; replaced with Supabase Auth (`signInWithEmailPassword`).
3. **Gemini API key moved off URL query string** to `x-goog-api-key` header in `GeminiApiClient.kt` and `AgenticAIEngine.kt`.
4. **Supabase publishable key header hygiene**: `sb_publishable_...` sent strictly in `apikey` header; `Authorization: Bearer <jwt>` used only for signed-in user sessions.
5. **Owner-only Row Level Security (RLS)** on all 5 user-owned tables (`patient_profiles`, `medications`, `appointments`, `checkups`, `medical_reports`) using `TO authenticated` and `(select auth.uid()) = user_id`. `get_advisors(type="security")` returned `0` lints.
6. **JSON injection prevented** in `OnDeviceHealthcareAgent.kt` via `escapeJson(...)`.
7. **Git hygiene**: `.env`, `local.properties`, and `debug.keystore` confirmed excluded by `.gitignore`.

## Remaining Security Risks (Prioritized)
1. **Medium — Server-side `GEMINI_API_KEY` secret in Supabase**: All 3 Edge Functions (`gemini-proxy`, `caregiver-alert`, `triage-audit`) are deployed with `verify_jwt: true` and return `HTTP 401` unauthenticated; the client prefers `gemini-proxy` when signed in. Before shipping a public release APK, save `GEMINI_API_KEY` in Supabase Edge Function Secrets and remove `GEMINI_API_KEY` from release `BuildConfig`.
2. **High — Unencrypted local Room/JSON PHI**: `medical_reports/*.json` and `healthassist_database.db` are now excluded from unencrypted cloud auto-backup (`backup_rules.xml` + `data_extraction_rules.xml`), but remain unencrypted inside app-private storage (consider SQLCipher for strict compliance).
3. **Resolved (Iter 2) — In-memory Supabase Auth session**: Replaced with Android Keystore AES-256-GCM encrypted `SecureSessionStore.kt` + automatic token refresh.
4. **Resolved (Iter 2) — Unencrypted cloud auto-backup**: Hardened `backup_rules.xml` and `data_extraction_rules.xml` to exclude PHI databases, scanned reports, and session prefs.
5. **Low — Explicit Room Migrations**: Replaced deprecated `fallbackToDestructiveMigration()` with `fallbackToDestructiveMigrationOnDowngrade(dropAllTables = false)`; add versioned `Migration` objects before bumping DB schema beyond v3.
