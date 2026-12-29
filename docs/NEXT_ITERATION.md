# Next Iteration Plan

## Immediate Actions
1. **Store `GEMINI_API_KEY` in Supabase Edge Function Secrets** (project `fxtidozakkhkgpjtlcbd`) so signed-in users execute all Gemini calls server-side via `gemini-proxy` with zero key exposure in release APKs.
2. **Visual Polish (Quick Win)**:
   - Render or strip Markdown `**bold**` formatting cleanly inside `AssistantScreen.kt` chat bubbles.
   - Fix `"RECOMMEN\nDED"` badge wrap next to `"Intelligent Transport Recommendation"` in `NavigationScreen.kt`.
   - Adjust Home screen bottom padding or hide floating SOS FAB near the `10km` filter chip.
3. **Real Prescription OCR**: Replace hardcoded stub in `AppViewModel.uploadPrescriptionDocument()` with ML Kit Text Recognition / Gemini Vision (via `gemini-proxy`).
4. **NEXRISE 2026 Final Submission Package**:
   - Slide deck (PPT/PDF) matching judging rubric (Innovation 30%, Tech 25%, Impact 20%, Scalability 15%, Demo 10%).
   - 3-minute live demo video script showcasing Vizag Places (New), Routes (New), Gemini 3.5 Flash Lite, Emergency Triage (`Call 108`), Medication Safety Shield, and trilingual EN/TE/HI support.
   - Final submission write-up & verified GitHub repository link.
