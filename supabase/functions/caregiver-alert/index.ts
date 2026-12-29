// Supabase Edge Function: caregiver-alert
// Records authenticated missed-dose escalation alerts and optionally relays to a configured webhook/SMS provider.
// Deploy with: supabase functions deploy caregiver-alert

import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "jsr:@supabase/supabase-js@2";

interface CaregiverAlertBody {
  caregiver_phone: string;
  patient_name?: string;
  missed_count: number;
  compliance_percent: number;
  message: string;
}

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

  const body = (await req.json()) as CaregiverAlertBody;
  if (!body?.caregiver_phone || !body?.message) {
    return new Response(JSON.stringify({ error: "caregiver_phone and message are required" }), {
      status: 400,
      headers: { "Content-Type": "application/json" },
    });
  }

  const webhookUrl = Deno.env.get("CAREGIVER_WEBHOOK_URL") ?? "";
  let status = "RECORDED";
  let deliveryChannel = "CLOUD_LOG";

  if (webhookUrl) {
    try {
      const relay = await fetch(webhookUrl, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          to: body.caregiver_phone,
          message: body.message,
          missed_count: body.missed_count,
          compliance_percent: body.compliance_percent,
        }),
      });
      status = relay.ok ? "DISPATCHED" : "WEBHOOK_FAILED";
      deliveryChannel = "WEBHOOK";
    } catch {
      status = "WEBHOOK_FAILED";
    }
  }

  const { data, error } = await supabase
    .from("caregiver_alerts")
    .insert({
      user_id: userData.user.id,
      caregiver_phone: body.caregiver_phone,
      patient_name: body.patient_name ?? "Patient",
      missed_count: body.missed_count ?? 0,
      compliance_percent: body.compliance_percent ?? 0,
      message: body.message,
      delivery_channel: deliveryChannel,
      status,
    })
    .select("id, status, delivery_channel, created_at")
    .single();

  if (error) {
    return new Response(JSON.stringify({ error: error.message }), {
      status: 500,
      headers: { "Content-Type": "application/json" },
    });
  }

  return new Response(JSON.stringify({ ok: true, alert: data }), {
    status: 201,
    headers: { "Content-Type": "application/json" },
  });
});
