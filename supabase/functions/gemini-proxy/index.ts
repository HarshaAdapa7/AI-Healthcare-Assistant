// Supabase Edge Function: gemini-proxy
// Proxies Gemini API requests server-side so GEMINI_API_KEY never ships inside the Android APK.
// Deploy with: supabase secrets set GEMINI_API_KEY=<your-key> && supabase functions deploy gemini-proxy

import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "jsr:@supabase/supabase-js@2";

const GEMINI_MODELS = ["gemini-3.5-flash-lite", "gemini-3.5-flash"];

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: CORS_HEADERS });
  }
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), {
      status: 405,
      headers: { ...CORS_HEADERS, "Content-Type": "application/json" },
    });
  }

  // Require an authenticated Supabase user JWT before forwarding to Gemini.
  const authHeader = req.headers.get("Authorization");
  if (!authHeader?.startsWith("Bearer ")) {
    return new Response(JSON.stringify({ error: "Missing Authorization Bearer token" }), {
      status: 401,
      headers: { ...CORS_HEADERS, "Content-Type": "application/json" },
    });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
  const supabaseKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
  const geminiApiKey = Deno.env.get("GEMINI_API_KEY") ?? "";

  if (!geminiApiKey) {
    return new Response(JSON.stringify({ error: "Server GEMINI_API_KEY secret is not configured" }), {
      status: 500,
      headers: { ...CORS_HEADERS, "Content-Type": "application/json" },
    });
  }

  const supabase = createClient(supabaseUrl, supabaseKey, {
    global: { headers: { Authorization: authHeader } },
  });

  const { data: userData, error: userError } = await supabase.auth.getUser();
  if (userError || !userData?.user) {
    return new Response(JSON.stringify({ error: "Unauthorized session" }), {
      status: 401,
      headers: { ...CORS_HEADERS, "Content-Type": "application/json" },
    });
  }

  const payload = await req.text();
  let lastStatus = 502;
  let lastText = JSON.stringify({ error: "Upstream Gemini request failed" });

  for (const model of GEMINI_MODELS) {
    const upstream = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "x-goog-api-key": geminiApiKey,
        },
        body: payload,
      },
    );

    const responseText = await upstream.text();
    if (upstream.ok || ![404, 429, 500, 503, 504].includes(upstream.status)) {
      return new Response(responseText, {
        status: upstream.status,
        headers: { ...CORS_HEADERS, "Content-Type": "application/json" },
      });
    }
    lastStatus = upstream.status;
    lastText = responseText;
  }

  return new Response(lastText, {
    status: lastStatus,
    headers: { ...CORS_HEADERS, "Content-Type": "application/json" },
  });
});
