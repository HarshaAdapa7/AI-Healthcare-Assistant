// Supabase Edge Function: triage-audit
// Logs anonymous non-PHI triage urgency events (never stores raw symptom text or diagnoses).
// Deploy with: supabase functions deploy triage-audit

import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "jsr:@supabase/supabase-js@2";

const VALID_LEVELS = new Set([
  "CRITICAL_CALL_108",
  "URGENT_ER_NOW",
  "SEE_DOCTOR_24H",
  "SELF_CARE_FIRST_AID",
]);

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), {
      status: 405,
      headers: { "Content-Type": "application/json" },
    });
  }

  const authHeader = req.headers.get("Authorization");
  if (!authHeader?.startsWith("Bearer ")) {
    return new Response(JSON.stringify({ error: "Missing Authorization Bearer token" }), {
      status: 401,
      headers: { "Content-Type": "application/json" },
    });
  }

  const supabase = createClient(
    Deno.env.get("SUPABASE_URL") ?? "",
    Deno.env.get("SUPABASE_ANON_KEY") ?? "",
    { global: { headers: { Authorization: authHeader } } },
  );

  const { data: userData, error: userError } = await supabase.auth.getUser();
  if (userError || !userData?.user) {
    return new Response(JSON.stringify({ error: "Unauthorized" }), {
      status: 401,
      headers: { "Content-Type": "application/json" },
    });
  }

  const body = await req.json();
  const level = String(body?.triage_level ?? "");
  if (!VALID_LEVELS.has(level)) {
    return new Response(JSON.stringify({ error: "Invalid triage_level" }), {
      status: 400,
      headers: { "Content-Type": "application/json" },
    });
  }

  const { data, error } = await supabase
    .from("triage_events")
    .insert({
      user_id: userData.user.id,
      triage_level: level,
      language_code: String(body?.language_code ?? "en").slice(0, 5),
      red_flag_count: Math.max(0, Number(body?.red_flag_count ?? 0) || 0),
    })
    .select("id, triage_level, created_at")
    .single();

  if (error) {
    return new Response(JSON.stringify({ error: error.message }), {
      status: 500,
      headers: { "Content-Type": "application/json" },
    });
  }

  return new Response(JSON.stringify({ ok: true, event: data }), {
    status: 201,
    headers: { "Content-Type": "application/json" },
  });
});
