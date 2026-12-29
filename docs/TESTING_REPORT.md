# Testing Report

## Iteration 7 (Full Lint Bug Audit & Live Deployment) Verified Results
| Suite / Check | Result | Evidence |
|---|---|---|
| `:app:lintDebug` | **PASS (0 Errors)** | Caught & fixed `MissingPermission` (`SimCardManager.kt`) + `PermissionImpliesUnsupportedChromeOsHardware` (`AndroidManifest.xml`); replaced 3 `!!` assertions with null-safe checks |
| `:app:testDebugUnitTest` | **PASS (34/34)** | All 8 suites green, 0 failures, 0 errors |
| `:app:assembleDebug` | **PASS** | `app-debug.apk` (`24.13 MB`) |
| Supabase security advisor (`fxtidozakkhkgpjtlcbd`) | **PASS (0 Lints)** | 8 RLS tables, 3 ACTIVE JWT-verified Edge Functions |
| Live GitHub Pages showcase (`gh-pages`) | **PASS (HTTP 200)** | `https://harshaadapa7.github.io/AI-Healthcare-Assistant/` (`status: built`, PDF & MP4 verified `HTTP 200 OK`) |

## Iteration 5 (Gramin AI Keypad Call / Rural IVR Showcase) Verified Results
| Suite / Check | Result | Evidence |
|---|---|---|
| `com.example.RuralIvrEngineTest` | PASS | 6/6 tests, 0 failures, 0 errors |
| All other 7 suites | PASS | 28/28 tests, 0 failures, 0 errors |
| Total Automated Tests | **34/34 PASS** | 0 failures, 0 errors |
| `:app:assembleDebug` | PASS | `app-debug.apk` (24.13 MB), `BUILD SUCCESSFUL in 20s` |
| Live emulator E2E (`ArogyaSathi_API36`) | PASS | Home card → Call AI → `1` (Book Slot) → `2` (Pediatrics) → `1` (09:30 AM) saved real appointment (`Token AS-2674`, `Lotus Hospitals For Women And Children \| Visakhapatnam`) with 2G SMS receipt; `9` switched live to Telugu (`తెలుగు`); 0 crashes |

## Iteration 4 (Live APIs & Edge Functions) Verified Results
| Suite / Check | Result | Evidence |
|---|---|---|
| `com.example.AdherenceAndAgentTest` | PASS | 6/6 tests, 0 failures, 0 errors |
| `com.example.ClinicalSafetyEnginesTest` | PASS | 6/6 tests, 0 failures, 0 errors |
| `com.example.GoogleMapsApiHelperTest` | PASS | 4/4 tests, 0 failures, 0 errors |
| `com.example.SupabaseSyncMergeHelperTest` | PASS | 4/4 tests, 0 failures, 0 errors |
| `com.example.ExampleUnitTest` | PASS | 6/6 tests, 0 failures, 0 errors |
| `com.example.ExampleRobolectricTest` | PASS | 1/1 test, 0 failures, 0 errors |
| `com.example.GreetingScreenshotTest` | PASS | 1/1 test, 0 failures, 0 errors |
| Total Automated Tests | **28/28 PASS** | 0 failures, 0 errors |
| `:app:assembleDebug` | PASS | `app-debug.apk` (23.93 MB), `BUILD SUCCESSFUL in 26s` |
| `BuildConfig` & Manifest secret injection | PASS | `GEMINI_API_KEY`, `GOOGLE_MAPS_API_KEY`, `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `GEO_API_KEY_MANIFEST` all populated |
| Live Edge Function auth enforcement | PASS | `gemini-proxy`, `triage-audit`, `caregiver-alert` all `ACTIVE` (`verify_jwt: true`), all returned `HTTP 401` unauthenticated |
| Supabase security advisor (`fxtidozakkhkgpjtlcbd`) | PASS | `0` lints across 8 RLS-enabled tables |
| Live Places API (New) on emulator | PASS | `Loaded 15 live hospitals via Places API (New)` in Ram Nagar, Visakhapatnam (`Lotus Hospitals`, `Rainbow Children's Hospital`, etc.) |
| Live Routes API (New) on emulator | PASS | Real traffic-aware route distances: Car `0.5 km / 3 min`, Two-Wheeler `0.5 km / 2 min`, Walk `0.2 km / 3 min` |
| Live Gemini 3.5 Flash Lite on emulator | PASS | Returned accurate Vizag pediatric hospital recommendations grounded in real phone numbers & ratings |
| Minor visual polish noted | OPEN | `**bold**` Markdown asterisks shown verbatim in AI chat bubbles; `"RECOMMEN\nDED"` badge wraps in Route screen; SOS FAB overlaps `10km` chip at Home scroll y=0 |

## Iteration 0 Verified Results
| Suite / Check | Result | Evidence |
|---|---|---|
| `:app:assembleDebug` | PASS | `app-debug.apk` (23.53 MB), `BUILD SUCCESSFUL in 3m 12s` |
| `ExampleUnitTest` | PASS | Included in `:app:testDebugUnitTest`, `BUILD SUCCESSFUL in 6m 36s` |
| `ExampleRobolectricTest` | PASS | Verified `R.string.app_name == "AarogyaSathi"` on SDK 36 |
| Live emulator cold start (`ArogyaSathi_API36`) | PASS | PID `2283`, 0 `AndroidRuntime`/`FATAL` exceptions in logcat |
| Visual screenshot inspection | PASS (2 minor UX issues found) | `app_screen.png` (`HealthAssist` header), `home_screen.png` (FAB overlap on scroll), `profile_screen.png` (truncated subtitle) |
| Supabase security advisor | PASS | `0` lints on `fxtidozakkhkgpjtlcbd` |

## Iteration 3 (NEXRISE 2026 Release) Verified Results
| Suite / Check | Result | Evidence |
|---|---|---|
| `com.example.ClinicalSafetyEnginesTest` | PASS | 6/6 tests, 0 failures, 0 errors |
| `com.example.AdherenceAndAgentTest` | PASS | 6/6 tests, 0 failures, 0 errors |
| `com.example.SupabaseSyncMergeHelperTest` | PASS | 4/4 tests, 0 failures, 0 errors |
| `com.example.ExampleUnitTest` | PASS | 6/6 tests, 0 failures, 0 errors |
| `com.example.ExampleRobolectricTest` | PASS | 1/1 test, 0 failures, 0 errors |
| Total Automated Tests | **23/23 PASS** | 0 failures, 0 errors |
| Supabase live security advisor (`fxtidozakkhkgpjtlcbd`) | PASS | `0` lints across 8 RLS-enabled tables |
| Live emulator visual audit (`ArogyaSathi_API36`) | PASS | Caught & fixed floating SOS FAB overlapping AI Send button + `"Remainders"` typo + `"Personalized Health Ai"` casing; verified `AarogyaSathi` rebrand & `Patient` default profile |

## Iteration 2 Verified Results
| Suite / Check | Result | Evidence |
|---|---|---|
| `com.example.AdherenceAndAgentTest` | PASS | 6/6 tests, 0 failures, 0 errors |
| `com.example.SupabaseSyncMergeHelperTest` | PASS | 4/4 tests, 0 failures, 0 errors |
| `com.example.ExampleUnitTest` | PASS | 6/6 tests, 0 failures, 0 errors |
| `com.example.ExampleRobolectricTest` | PASS | 1/1 test, 0 failures, 0 errors |
| `:app:assembleDebug` | PASS | `BUILD SUCCESSFUL in 29s` |
| Emulator cold start (`ArogyaSathi_API36`) | PASS | PID `5886`, 0 crashes with `SecureSessionStore` (AndroidKeyStore) & hardened backup rules |
| Suite / Check | Result | Evidence |
|---|---|---|
| `com.example.AdherenceAndAgentTest` | PASS | 6/6 tests, 0 failures, 0 errors |
| `com.example.ExampleUnitTest` | PASS | 6/6 tests, 0 failures, 0 errors |
| `com.example.ExampleRobolectricTest` | PASS | 1/1 test, 0 failures, 0 errors |
| `:app:assembleDebug` (after `BackHandler` fix) | PASS | `BUILD SUCCESSFUL in 1m 9s` |
| Emulator cold start & Medication screen (`ArogyaSathi_API36`) | PASS | PID `5440`, 0 crashes; Alarm Reliability Guard rendered `Battery Settings` CTA dynamically |
| Android system Back navigation E2E | PASS | Caught bug (Back exited app), added `BackHandler`, verified `KEYCODE_BACK` returns cleanly to Home (`mCurrentFocus=MainActivity`) |
| Profile Cloud Sync subtitle truncation check | PASS | Verified `iter1_profile_fixed.png` (no mid-word truncation) |
